package com.ammarishfaq.wayglance.data.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import com.ammarishfaq.wayglance.core.common.Constants
import kotlin.math.roundToInt

/**
 * Converts a colour map bitmap into the 1024-byte, 1-bit XBM frame the NodeMCU expects
 * (`u8g2.drawXBM(0, 0, 128, 64, ...)`).
 *
 * Steps: center-crop to 2:1 -> scale to 128x64 -> luminance -> contrast stretch -> optional invert
 * -> dither.
 *
 * Modes:
 *  - [Mode.ORDERED] (default): 8x8 ordered (Bayer) dithering. Represents the whole map — every tone
 *    survives — with a stable regular pattern instead of random speckle.
 *  - [Mode.DITHER]: Floyd-Steinberg error diffusion. Same detail, grainier output.
 *
 * The pixel-array helpers are pure so they can be unit tested on the JVM.
 */
object OledBitmapEncoder {

    enum class Mode { ORDERED, DITHER }

    /** 8x8 Bayer matrix, values 0..63. */
    private val BAYER = arrayOf(
        intArrayOf(0, 32, 8, 40, 2, 34, 10, 42),
        intArrayOf(48, 16, 56, 24, 50, 18, 58, 26),
        intArrayOf(12, 44, 4, 36, 14, 46, 6, 38),
        intArrayOf(60, 28, 52, 20, 62, 30, 54, 22),
        intArrayOf(3, 35, 11, 43, 1, 33, 9, 41),
        intArrayOf(51, 19, 59, 27, 49, 17, 57, 25),
        intArrayOf(15, 47, 7, 39, 13, 45, 5, 37),
        intArrayOf(63, 31, 55, 23, 61, 29, 53, 21)
    )

    fun encode(
        source: Bitmap,
        invert: Boolean = false,
        mode: Mode = Mode.ORDERED,
        width: Int = Constants.OLED_WIDTH,
        height: Int = Constants.OLED_HEIGHT
    ): ByteArray {
        val cropped = centerCropScale(source, width, height)
        val pixels = IntArray(width * height)
        cropped.getPixels(pixels, 0, width, 0, 0, width, height)
        return encodeLuminance(toLuminance(pixels), width, height, invert, mode)
    }

    /**
     * 4-bit greyscale frame for an SSD1327-style panel: 16 real shades, no dithering.
     * Two pixels per byte, high nibble = left (even x) pixel, matching the SSD1327 GRAM.
     */
    fun encodeGrey(
        source: Bitmap,
        width: Int = 128,
        height: Int = 128
    ): ByteArray {
        val cropped = centerCropScale(source, width, height)
        val pixels = IntArray(width * height)
        cropped.getPixels(pixels, 0, width, 0, 0, width, height)
        return toGreyFrame(toLuminance(pixels), width, height)
    }

    fun toGreyFrame(luminance: FloatArray, width: Int, height: Int): ByteArray {
        val lum = luminance.copyOf()
        percentileStretch(lum, lowPercentile = 0.02f, highPercentile = 0.98f)
        val out = ByteArray(width * height / 2)
        for (y in 0 until height) {
            for (x in 0 until width step 2) {
                val left = quantize(lum[y * width + x])
                val right = quantize(lum[y * width + x + 1])
                out[y * (width / 2) + x / 2] = ((left shl 4) or right).toByte()
            }
        }
        return out
    }

    private fun quantize(value: Float): Int =
        (value.coerceIn(0f, 255f) / 255f * 15f).roundToInt().coerceIn(0, 15)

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

    fun encodeLuminance(
        luminance: FloatArray,
        width: Int,
        height: Int,
        invert: Boolean,
        mode: Mode = Mode.ORDERED,
        denoise: Boolean = false
    ): ByteArray {
        val lum = luminance.copyOf()
        if (denoise) blur3x3(lum, width, height)

        // A frame with no contrast has nothing to show; a pattern would only be noise.
        var min = Float.MAX_VALUE
        var max = -Float.MAX_VALUE
        for (v in lum) {
            if (v < min) min = v
            if (v > max) max = v
        }
        if (max - min < 1f) return ByteArray((width * height) / 8)

        percentileStretch(lum, lowPercentile = 0.02f, highPercentile = 0.98f)
        if (invert) {
            for (i in lum.indices) lum[i] = 255f - lum[i]
        }
        return when (mode) {
            Mode.ORDERED -> ordered(lum, width, height)
            Mode.DITHER -> floydSteinberg(lum, width, height)
        }
    }

    /** 8x8 ordered dither: one threshold per cell from the Bayer matrix, so every tone survives. */
    private fun ordered(lum: FloatArray, width: Int, height: Int): ByteArray {
        val out = ByteArray((width * height) / 8)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val index = y * width + x
                val threshold = (BAYER[y % 8][x % 8] + 0.5f) * 255f / 64f
                if (lum[index] > threshold) {
                    out[index / 8] = (out[index / 8].toInt() or (1 shl (x % 8))).toByte()
                }
            }
        }
        return out
    }

    private fun floydSteinberg(lumIn: FloatArray, width: Int, height: Int): ByteArray {
        val lum = lumIn.copyOf()
        val out = ByteArray((width * height) / 8)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val idx = y * width + x
                val old = lum[idx].coerceIn(0f, 255f)
                val newValue = if (old >= 128f) 255f else 0f
                if (newValue == 255f) {
                    out[idx / 8] = (out[idx / 8].toInt() or (1 shl (x % 8))).toByte()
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

    /** 3x3 gaussian (1-2-1) smoothing. Optional: the downscale already averages heavily. */
    private fun blur3x3(lum: FloatArray, width: Int, height: Int) {
        val src = lum.copyOf()
        for (y in 0 until height) {
            for (x in 0 until width) {
                var acc = 0f
                var weight = 0f
                for (dy in -1..1) {
                    val ny = y + dy
                    if (ny !in 0 until height) continue
                    for (dx in -1..1) {
                        val nx = x + dx
                        if (nx !in 0 until width) continue
                        val w = when {
                            dx == 0 && dy == 0 -> 4f
                            dx == 0 || dy == 0 -> 2f
                            else -> 1f
                        }
                        acc += src[ny * width + nx] * w
                        weight += w
                    }
                }
                lum[y * width + x] = acc / weight
            }
        }
    }

    /** Contrast stretch using percentiles so a few stray pixels can't flatten the whole frame. */
    private fun percentileStretch(lum: FloatArray, lowPercentile: Float, highPercentile: Float) {
        if (lum.isEmpty()) return
        val histogram = IntArray(256)
        for (v in lum) histogram[v.coerceIn(0f, 255f).toInt()]++
        val total = lum.size

        var low = 0
        var accumulated = 0
        val lowTarget = (total * lowPercentile).toInt()
        for (i in 0..255) {
            accumulated += histogram[i]
            if (accumulated >= lowTarget) {
                low = i
                break
            }
        }
        var high = 255
        accumulated = 0
        val highTarget = (total * highPercentile).toInt()
        for (i in 255 downTo 0) {
            accumulated += histogram[i]
            if (accumulated >= highTarget) {
                high = i
                break
            }
        }
        if (high <= low) {
            // Percentiles collapsed (very sparse features): fall back to the true range.
            low = histogram.indexOfFirst { it > 0 }.coerceAtLeast(0)
            high = histogram.indexOfLast { it > 0 }.coerceAtLeast(0)
        }
        if (high <= low) return

        val scale = 255f / (high - low)
        for (i in lum.indices) lum[i] = ((lum[i] - low) * scale).coerceIn(0f, 255f)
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
