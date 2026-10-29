package com.ammarishfaq.wayglance.data.render

import android.util.Log

/**
 * Debug helper: renders a 1-bit frame as ASCII so the exact content sent to the OLED can be
 * inspected in logcat without a device attached.
 */
object OledFrameDebug {

    private const val TAG = "OledFrame"

    fun toAscii(bytes: ByteArray, width: Int, height: Int, cellSize: Int = 2): String {
        val sb = StringBuilder()
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                var lit = 0
                var total = 0
                for (dy in 0 until cellSize) {
                    for (dx in 0 until cellSize) {
                        val px = x + dx
                        val py = y + dy
                        if (px >= width || py >= height) continue
                        val index = py * width + px
                        if (((bytes[index / 8].toInt() shr (px % 8)) and 1) == 1) lit++
                        total++
                    }
                }
                sb.append(if (lit * 2 >= total) '#' else '.')
                x += cellSize
            }
            sb.append('\n')
            y += cellSize
        }
        return sb.toString()
    }

    /** Logs one line per ASCII row so long frames are not truncated by logcat. */
    fun log(bytes: ByteArray, width: Int, height: Int) {
        val rows = toAscii(bytes, width, height).trimEnd('\n').split('\n')
        Log.d(TAG, "frame ${bytes.size} bytes, ${width}x$height")
        rows.forEach { Log.d(TAG, it) }
    }

    /** Fraction of lit pixels, useful as a quick "how busy is it" metric. */
    fun litRatio(bytes: ByteArray, width: Int, height: Int): Float {
        var lit = 0
        for (y in 0 until height) {
            for (x in 0 until width) {
                val index = y * width + x
                if (((bytes[index / 8].toInt() shr (x % 8)) and 1) == 1) lit++
            }
        }
        return lit.toFloat() / (width * height)
    }
}
