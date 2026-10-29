package com.ammarishfaq.wayglance.data.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import com.ammarishfaq.wayglance.core.common.Constants

/**
 * Converts a colour map bitmap into the 1024-byte, 1-bit XBM frame the NodeMCU expects
 * (`u8g2.drawXBM(0, 0, 128, 64, ...)`).
 *
 * Pipeline: center-crop to 2:1 -> scale to 128x64 -> luminance -> auto-levels (contrast
 * stretch) -> optional invert -> Floyd-Steinberg dither -> LSB-first row-major packing.
 *
 * The pixel-array helpers are pure so they can be unit tested on the JVM.
 */
object OledBitmapEncoder {

    fun encode(
        source: Bitmap,
        invert: Boolean = false,
        width: Int = Constants.OLED_WIDTH,
        height: Int = Constants.OLED_HEIGHT
    ): ByteArray {
        val cropped = centerCropScale(source, width, height)
        val pixels = IntArray(width * height)
        cropped.getPixels(pixels, 0, width, 0, 0, width, height)
        return encodeLuminance(toLuminance(pixels), width, height, invert)
    }

    fun toLuminance(pixels: IntArray): FloatArray {
        val out = FloatArray(pixels.size)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            out[i] = 0.299f * r + 0.587f * g + 0.114f * b
        }
        return out
    }

    fun encodeLuminance(luminance: FloatArray, width: Int, height: Int, invert: Boolean): ByteArray {
        val lum = luminance.copyOf()
        autoLevels(lum)
        if (invert) {
            for (i in lum.indices) lum[i] = 255f - lum[i]
        }
        return dither(lum, width, height)
    }

    /** Contrast stretch so subtle OSM tile differences survive the 1-bit threshold. */
    private fun autoLevels(lum: FloatArray) {
        if (lum.isEmpty()) return
        var min = Float.MAX_VALUE
        var max = -Float.MAX_VALUE
        for (v in lum) {
            if (v < min) min = v
            if (v > max) max = v
        }
        val range = max - min
        if (range < 1f) {
            // Uniform image: snap to a single tone so dithering stays clean.
            val tone = if (max >= 128f) 255f else 0f
            for (i in lum.indices) lum[i] = tone
            return
        }
        val scale = 255f / range
        for (i in lum.indices) lum[i] = (lum[i] - min) * scale
    }

    private fun dither(lum: FloatArray, width: Int, height: Int): ByteArray {
        val out = ByteArray((width * height) / 8)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val idx = y * width + x
                val old = lum[idx].coerceIn(0f, 255f)
                val newValue = if (old >= 128f) 255f else 0f
                if (newValue == 255f) {
                    val byteIndex = idx / 8
                    out[byteIndex] = (out[byteIndex].toInt() or (1 shl (x % 8))).toByte()
                }
                val error = old - newValue
                if (x + 1 < width) lum[idx + 1] += error * 7f / 16f
                if (y + 1 < height) {
                    if (x > 0) lum[idx + width - 1] += error * 3f / 16f
                    lum[idx + width] += error * 5f / 16f
                    if (x + 1 < width) lum[idx + width + 1] += error * 1f / 16f
                }
            }
        }
        return out
    }

    private fun centerCropScale(source: Bitmap, width: Int, height: Int): Bitmap {
        if (source.width == width && source.height == height) return source
        val dst = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(dst)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        val srcW = source.width.toFloat()
        val srcH = source.height.toFloat()
        val targetAspect = width.toFloat() / height.toFloat()
        val srcAspect = srcW / srcH
        val scale: Float
        val dx: Float
        val dy: Float
        if (srcAspect > targetAspect) {
            scale = height / srcH
            dx = (width - srcW * scale) / 2f
            dy = 0f
        } else {
            scale = width / srcW
            dx = 0f
            dy = (height - srcH * scale) / 2f
        }
        val destRect = Rect(
            dx.toInt(),
            dy.toInt(),
            (dx + srcW * scale).toInt(),
            (dy + srcH * scale).toInt()
        )
        canvas.drawBitmap(source, null, destRect, paint)
        dst.setDensity(source.density)
        return dst
    }
}
