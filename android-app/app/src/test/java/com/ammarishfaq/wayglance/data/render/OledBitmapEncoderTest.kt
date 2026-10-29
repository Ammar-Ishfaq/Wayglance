package com.ammarishfaq.wayglance.data.render

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OledBitmapEncoderTest {

    private val width = 128
    private val height = 64

    private fun frame(
        pixels: IntArray,
        invert: Boolean = false,
        mode: OledBitmapEncoder.Mode = OledBitmapEncoder.Mode.CRISP,
        denoise: Boolean = false
    ): ByteArray = OledBitmapEncoder.encodeLuminance(
        OledBitmapEncoder.toLuminance(pixels),
        width,
        height,
        invert,
        mode,
        denoise
    )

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

    @Test
    fun `denoise is on by default and still yields a full frame`() {
        val bytes = OledBitmapEncoder.encodeLuminance(
            OledBitmapEncoder.toLuminance(syntheticMap()),
            width,
            height,
            invert = true
        )
        assertEquals(1024, bytes.size)
    }

    @Test
    fun `crisp mode is far less speckled than dither mode`() {
        val luminance = OledBitmapEncoder.toLuminance(syntheticMap())
        val crisp = OledBitmapEncoder.encodeLuminance(
            luminance.copyOf(), width, height, false, OledBitmapEncoder.Mode.CRISP, denoise = true
        )
        val detail = OledBitmapEncoder.encodeLuminance(
            luminance.copyOf(), width, height, false, OledBitmapEncoder.Mode.DETAIL, denoise = true
        )

        val crispTransitions = horizontalTransitions(crisp)
        val detailTransitions = horizontalTransitions(detail)

        assertTrue(
            "crisp=$crispTransitions detail=$detailTransitions",
            crispTransitions < detailTransitions / 2
        )
    }

    /** A light map with roads, a water mass, text blobs and mild noise — roughly an OSM tile. */
    private fun syntheticMap(): IntArray {
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                var value = 232f - (x.toFloat() / width) * 10f
                if (y == 20 || y == 44 || x == 90) value = 205f
                if (x < 30 && y > 40) value = 198f
                if (x > 60 && (x / 7 + y / 7) % 5 == 0) value -= 12f
                value += (((x * 7 + y * 13) % 5) - 2)
                val v = value.coerceIn(0f, 255f).toInt()
                pixels[y * width + x] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
            }
        }
        return pixels
    }

    private fun horizontalTransitions(bytes: ByteArray): Int {
        var transitions = 0
        for (y in 0 until height) {
            var previous = false
            for (x in 0 until width) {
                val idx = y * width + x
                val on = ((bytes[idx / 8].toInt() shr (x % 8)) and 1) == 1
                if (x > 0 && on != previous) transitions++
                previous = on
            }
        }
        return transitions
    }
}
