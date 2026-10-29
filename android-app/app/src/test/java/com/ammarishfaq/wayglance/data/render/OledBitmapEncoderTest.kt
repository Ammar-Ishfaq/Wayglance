package com.ammarishfaq.wayglance.data.render

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OledBitmapEncoderTest {

    private val width = 128
    private val height = 64

    private fun frame(pixels: IntArray, invert: Boolean = false): ByteArray =
        OledBitmapEncoder.encodeLuminance(OledBitmapEncoder.toLuminance(pixels), width, height, invert)

    @Test
    fun `frame is exactly 1024 bytes`() {
        val bytes = frame(IntArray(width * height))
        assertEquals(1024, bytes.size)
    }

    @Test
    fun `all black encodes to zero bytes`() {
        val bytes = frame(IntArray(width * height) { 0xFF000000.toInt() })
        assertTrue(bytes.all { it == 0.toByte() })
    }

    @Test
    fun `all white encodes to all ones`() {
        val bytes = frame(IntArray(width * height) { 0xFFFFFFFF.toInt() })
        assertTrue(bytes.all { it == 0xFF.toByte() })
    }

    @Test
    fun `top-left pixel sets bit zero of the first byte (LSB first)`() {
        val pixels = IntArray(width * height) { 0xFF000000.toInt() }
        pixels[0] = 0xFFFFFFFF.toInt()
        val bytes = frame(pixels)
        assertEquals(1, bytes[0].toInt() and 0xFF)
    }

    @Test
    fun `pixel at column eight lands in the second byte`() {
        val pixels = IntArray(width * height) { 0xFF000000.toInt() }
        pixels[8] = 0xFFFFFFFF.toInt()
        val bytes = frame(pixels)
        assertEquals(0, bytes[0].toInt())
        assertEquals(1, bytes[1].toInt() and 0xFF)
    }

    @Test
    fun `invert flips an all-white frame to black`() {
        val pixels = IntArray(width * height) { 0xFFFFFFFF.toInt() }
        val normal = frame(pixels, invert = false)
        val inverted = frame(pixels, invert = true)
        assertTrue(normal.all { it == 0xFF.toByte() })
        assertTrue(inverted.all { it == 0.toByte() })
    }
}
