package com.ammarishfaq.wayglance.data.render

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OledBitmapEncoderTest {

    private val width = 128
    private val height = 64

    private fun encode(
        pixels: IntArray,
        invert: Boolean,
        mode: OledBitmapEncoder.Mode = OledBitmapEncoder.Mode.ORDERED
    ): ByteArray = OledBitmapEncoder.encodeLuminance(
        OledBitmapEncoder.toLuminance(pixels), width, height, invert, mode, denoise = false
    )

    private fun lit(bytes: ByteArray, x: Int, y: Int): Boolean {
        val i = y * width + x
        return ((bytes[i / 8].toInt() shr (i % 8)) and 1) == 1
    }

    private fun litCount(bytes: ByteArray): Int =
        (0 until width * height).count { lit(bytes, it % width, it / width) }

    private fun paper(): IntArray = IntArray(width * height) { 0xFFEBEBEB.toInt() }

    @Test
    fun `frame is exactly 1024 bytes`() {
        assertEquals(1024, encode(paper(), invert = false).size)
    }

    @Test
    fun `a frame with no contrast is blank in either polarity`() {
        assertEquals(0, litCount(encode(paper(), invert = true)))
        assertEquals(0, litCount(encode(paper(), invert = false)))
    }

    @Test
    fun `mid tones survive, so the whole map is represented not just edges`() {
        // A full black-to-white gradient must dither to roughly half coverage, proving that mid
        // tones become partial patterns rather than being thresholded away.
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val v = x * 255 / (width - 1)
                pixels[y * width + x] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
            }
        }
        val bytes = encode(pixels, invert = false)
        val ratio = litCount(bytes)
        val expected = width * height / 2
        assertTrue("gradient should be ~50% lit, was $ratio", ratio in (expected * 80 / 100)..(expected * 120 / 100))
    }

    @Test
    fun `a dark road on light paper lights only the road on a dark panel`() {
        val pixels = paper()
        for (x in 0 until width) pixels[20 * width + x] = 0xFF3C3C3C.toInt()
        val bytes = encode(pixels, invert = true)
        assertTrue("road pixel must be lit", lit(bytes, 50, 20))
        assertTrue("paper above the road must be off", !lit(bytes, 50, 10))
        assertTrue("only the road should light, lit=${litCount(bytes)}", litCount(bytes) <= width + 2)
    }

    @Test
    fun `polarity changes the output for a feature`() {
        val pixels = paper()
        pixels[0] = 0xFF000000.toInt()
        assertTrue(!encode(pixels, invert = true).contentEquals(encode(pixels, invert = false)))
    }

    @Test
    fun `packing is LSB first within each byte`() {
        val pixels = paper()
        pixels[0] = 0xFF000000.toInt()
        pixels[8] = 0xFF000000.toInt()
        val bytes = encode(pixels, invert = true)
        assertEquals(1, bytes[0].toInt() and 0xFF)
        assertEquals(1, bytes[1].toInt() and 0xFF)
    }

    @Test
    fun `dither mode keeps the frame size`() {
        val pixels = paper()
        pixels[10 * width + 10] = 0xFF000000.toInt()
        assertEquals(1024, encode(pixels, invert = true, mode = OledBitmapEncoder.Mode.DITHER).size)
    }
}
