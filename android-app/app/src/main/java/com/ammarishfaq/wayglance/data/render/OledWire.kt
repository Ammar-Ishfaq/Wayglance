package com.ammarishfaq.wayglance.data.render

import com.ammarishfaq.wayglance.domain.model.PanelType

/**
 * Binary frame framing understood by the firmware.
 *
 * - Mono: raw 1024-byte XBM (the firmware also accepts an 'M' header, but raw is simplest).
 * - Grey: `'G'`, width BE, height BE, bpp (4), then width*height/2 raw 4bpp bytes.
 */
object OledWire {

    fun bytesFor(panel: PanelType, payload: ByteArray): ByteArray {
        if (!panel.grey) return payload
        val header = byteArrayOf(
            'G'.code.toByte(),
            (panel.width shr 8).toByte(),
            (panel.width and 0xFF).toByte(),
            (panel.height shr 8).toByte(),
            (panel.height and 0xFF).toByte(),
            4
        )
        return header + payload
    }
}
