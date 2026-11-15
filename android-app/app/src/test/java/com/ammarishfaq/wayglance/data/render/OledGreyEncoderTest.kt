package com.ammarishfaq.wayglance.data.render

import com.ammarishfaq.wayglance.domain.model.PanelType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OledGreyEncoderTest {

    private val panel = PanelType.GREY_128x128
    private val width = panel.width
    private val height = panel.height

    private fun grey(luminance: FloatArray) = OledBitmapEncoder.toGreyFrame(luminance, width, height)

    private fun levelAt(bytes: ByteArray, x: Int, y: Int): Int {
        val packed = bytes[y * (width / 2) + x / 2].toInt() and 0xFF
        return if (x % 2 == 0) (packed shr 4) and 0x0F else packed and 0x0F
    }

    @Test
    fun `grey frame is 8192 bytes for 128x128`() {
        assertEquals(8192, grey(FloatArray(width * height)).size)
        assertEquals(8192, panel.frameBytes)
    }

    @Test
    fun `black and white map to the extreme levels`() {
        val white = grey(FloatArray(width * height) { 255f })
        val black = grey(FloatArray(width * height) { 0f })
        assertTrue("white should be full level", white.all { it == 0xFF.toByte() })
        assertTrue("black should be zero level", black.all { it == 0x00.toByte() })
    }

    @Test
    fun `two pixels pack high nibble first`() {
        val lum = FloatArray(width * height) { 255f }
        lum[0] = 0f       // left pixel of byte 0
        lum[1] = 255f     // right pixel of byte 0
        lum[2] = 255f     // left pixel of byte 1
        lum[3] = 0f       // right pixel of byte 1
        val bytes = grey(lum)
        assertEquals(0x0F, bytes[0].toInt() and 0xFF)
        assertEquals(0xF0, bytes[1].toInt() and 0xFF)
    }

    @Test
    fun `brightness ordering is preserved across the frame`() {
        val lum = FloatArray(width * height) { x -> (x % width) * 255f / (width - 1) }
        val bytes = grey(lum)
        val left = levelAt(bytes, 0, 0)
        val middle = levelAt(bytes, width / 2, 0)
        val right = levelAt(bytes, width - 1, 0)
        assertTrue("levels should rise: $left < $middle < $right", left < middle && middle < right)
    }

    @Test
    fun `wire framing announces a grey frame`() {
        val payload = ByteArray(panel.frameBytes)
        val wire = OledWire.bytesFor(panel, payload)
        assertEquals(payload.size + 6, wire.size)
        assertEquals('G'.code.toByte(), wire[0])
        assertEquals(0x00, wire[1].toInt() and 0xFF)
        assertEquals(0x80, wire[2].toInt() and 0xFF)
        assertEquals(0x00, wire[3].toInt() and 0xFF)
        assertEquals(0x80, wire[4].toInt() and 0xFF)
        assertEquals(4, wire[5].toInt())
    }

    @Test
    fun `mono frames are sent raw with no header`() {
        val payload = ByteArray(PanelType.MONO_128x64.frameBytes) { 1 }
        val wire = OledWire.bytesFor(PanelType.MONO_128x64, payload)
        assertEquals(1024, wire.size)
        assertTrue(wire.contentEquals(payload))
    }
}
