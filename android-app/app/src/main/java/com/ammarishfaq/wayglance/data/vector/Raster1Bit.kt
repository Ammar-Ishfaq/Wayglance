package com.ammarishfaq.wayglance.data.vector

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * A tiny 1-bit drawing surface. Everything is drawn directly at the final OLED resolution, so
 * there is no downscaling or dithering step to lose information. Bit layout matches XBM / U8g2
 * `drawXBM`: LSB-first within each byte, row-major, where a set bit means a lit (white) pixel.
 */
class Raster1Bit(val width: Int, val height: Int) {

    private val bits = ByteArray((width * height) / 8)

    fun set(x: Int, y: Int, ink: Boolean = true) {
        if (x < 0 || y < 0 || x >= width || y >= height) return
        val index = y * width + x
        val mask = 1 shl (x % 8)
        val current = bits[index / 8].toInt()
        bits[index / 8] = (if (ink) current or mask else current and mask.inv()).toByte()
    }

    fun get(x: Int, y: Int): Boolean {
        if (x < 0 || y < 0 || x >= width || y >= height) return false
        val index = y * width + x
        return ((bits[index / 8].toInt() shr (x % 8)) and 1) == 1
    }

    fun fill(value: Boolean) {
        val byte = if (value) 0xFF.toByte() else 0
        for (i in bits.indices) bits[i] = byte
    }

    /**
     * Bresenham line stamped with a square brush of [thickness], so steep and shallow lines come out
     * equally wide. Segments wholly outside the raster are skipped, which matters when overzoomed
     * tiles put most of their geometry far off-frame.
     */
    fun line(x0f: Float, y0f: Float, x1f: Float, y1f: Float, thickness: Int = 1, ink: Boolean = true) {
        val margin = thickness.toFloat()
        if (maxOf(x0f, x1f) < -margin || minOf(x0f, x1f) > width + margin) return
        if (maxOf(y0f, y1f) < -margin || minOf(y0f, y1f) > height + margin) return
        var x0 = x0f.roundToInt()
        var y0 = y0f.roundToInt()
        val x1 = x1f.roundToInt()
        val y1 = y1f.roundToInt()
        val dx = abs(x1 - x0)
        val dy = -abs(y1 - y0)
        val sx = if (x0 < x1) 1 else -1
        val sy = if (y0 < y1) 1 else -1
        var err = dx + dy
        val half = (thickness - 1) / 2
        val brush = -half..(thickness - 1 - half)
        while (true) {
            for (oy in brush) for (ox in brush) set(x0 + ox, y0 + oy, ink)
            if (x0 == x1 && y0 == y1) break
            val e2 = 2 * err
            if (e2 >= dy) { err += dy; x0 += sx }
            if (e2 <= dx) { err += dx; y0 += sy }
        }
    }

    /** Scanline polygon fill. */
    fun fillPolygon(xs: FloatArray, ys: FloatArray, ink: Boolean = true) {
        if (xs.size < 3) return
        val minY = ys.min().roundToInt().coerceAtLeast(0)
        val maxY = ys.max().roundToInt().coerceAtMost(height - 1)
        val intersections = ArrayList<Float>()
        for (y in minY..maxY) {
            intersections.clear()
            val scanY = y + 0.5f
            for (i in xs.indices) {
                val j = (i + 1) % xs.size
                val y1 = ys[i]
                val y2 = ys[j]
                if ((y1 <= scanY && y2 > scanY) || (y2 <= scanY && y1 > scanY)) {
                    val t = (scanY - y1) / (y2 - y1)
                    intersections.add(xs[i] + t * (xs[j] - xs[i]))
                }
            }
            if (intersections.size < 2) continue
            intersections.sort()
            var k = 0
            while (k + 1 < intersections.size) {
                val startX = intersections[k].roundToInt()
                val endX = intersections[k + 1].roundToInt()
                for (x in startX..endX) set(x, y, ink)
                k += 2
            }
        }
    }

    fun toXbm(): ByteArray = bits.copyOf()
}
