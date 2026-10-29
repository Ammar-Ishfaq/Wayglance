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
        mode: OledBitmapEncoder.Mode = OledBitmapEncoder.Mode.CRISP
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
    fun `flat paper is off on a dark panel and on for a light panel`() {
        assertEquals(0, litCount(encode(paper(), invert = true)))
        assertEquals(width * height, litCount(encode(paper(), invert = false)))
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
        assertEquals(1024, encode(pixels, invert = true, mode = OledBitmapEncoder.Mode.DETAIL).size)
    }
}
