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
 * Common steps: center-crop to 2:1 -> scale to 128x64 -> luminance -> optional invert ->
 * 3x3 denoise -> percentile contrast stretch.
 *
 * Two output modes:
 *  - [Mode.CRISP] (default): Otsu threshold. Produces solid land/water masses and thin
 *    linework — no halftone speckle. Best for a map on a small mono OLED.
 *  - [Mode.DETAIL]: Floyd-Steinberg dither. Keeps more tonal detail but looks like dots.
 *
 * The pixel-array helpers are pure so they can be unit tested on the JVM.
 */
object OledBitmapEncoder {

    enum class Mode { CRISP, DETAIL }

    fun encode(
        source: Bitmap,
        invert: Boolean = false,
        mode: Mode = Mode.CRISP,
        width: Int = Constants.OLED_WIDTH,
        height: Int = Constants.OLED_HEIGHT
    ): ByteArray {
        val cropped = centerCropScale(source, width, height)
        val pixels = IntArray(width * height)
        cropped.getPixels(pixels, 0, width, 0, 0, width, height)
        return encodeLuminance(toLuminance(pixels), width, height, invert, mode)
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

    fun encodeLuminance(
        luminance: FloatArray,
        width: Int,
        height: Int,
        invert: Boolean,
        mode: Mode = Mode.CRISP,
        denoise: Boolean = true
    ): ByteArray {
        val lum = luminance.copyOf()
        if (invert) {
            for (i in lum.indices) lum[i] = 255f - lum[i]
        }
        if (denoise) {
            // Two passes: one pass leaves 1px urban texture that reads as speckle at 128x64.
            blur3x3(lum, width, height)
            blur3x3(lum, width, height)
        }
        percentileStretch(lum, lowPercentile = 0.05f, highPercentile = 0.95f)
        return when (mode) {
            Mode.CRISP -> threshold(lum, width, height)
            Mode.DETAIL -> dither(lum, width, height)
        }
    }

    /** 3x3 gaussian (1-2-1) smoothing. Suppresses tile noise that turns into speckle. */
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

    /**
     * Contrast stretch using percentiles rather than min/max, so a single stray black or
     * white pixel (e.g. the route line) can't flatten the whole range.
     */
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
            low = histogram.indexOfFirst { it > 0 }.coerceAtLeast(0)
            high = histogram.indexOfLast { it > 0 }.coerceAtLeast(0)
        }
        if (high <= low) {
            val tone = if (high >= 128) 255f else 0f
            for (i in lum.indices) lum[i] = tone
            return
        }

        val scale = 255f / (high - low)
        for (i in lum.indices) lum[i] = ((lum[i] - low) * scale).coerceIn(0f, 255f)
    }

    /** Otsu's method: picks the threshold that best separates the two tone clusters. */
    private fun otsuThreshold(lum: FloatArray): Float {
        val histogram = IntArray(256)
        for (v in lum) histogram[v.coerceIn(0f, 255f).toInt()]++
        val total = lum.size

        var totalSum = 0.0
        for (i in 0..255) totalSum += i.toDouble() * histogram[i]

        var backgroundWeight = 0
        var backgroundSum = 0.0
        var bestVariance = -1.0
        var threshold = 0

        for (t in 0..255) {
            backgroundWeight += histogram[t]
            if (backgroundWeight == 0) continue
            val foregroundWeight = total - backgroundWeight
            if (foregroundWeight == 0) break
            backgroundSum += t.toDouble() * histogram[t]
            val backgroundMean = backgroundSum / backgroundWeight
            val foregroundMean = (totalSum - backgroundSum) / foregroundWeight
            val diff = backgroundMean - foregroundMean
            val variance = backgroundWeight.toDouble() * foregroundWeight * diff * diff
            if (variance > bestVariance) {
                bestVariance = variance
                threshold = t
            }
        }
        return threshold.toFloat()
    }

    private fun threshold(lum: FloatArray, width: Int, height: Int): ByteArray {
        val out = ByteArray((width * height) / 8)
        var min = Float.MAX_VALUE
        var max = -Float.MAX_VALUE
        for (v in lum) {
            if (v < min) min = v
            if (v > max) max = v
        }
        if (max - min < 1f) {
            if (max >= 128f) {
                for (i in out.indices) out[i] = 0xFF.toByte()
            }
            return out
        }

        val threshold = otsuThreshold(lum)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val index = y * width + x
                if (lum[index] > threshold) {
                    out[index / 8] = (out[index / 8].toInt() or (1 shl (x % 8))).toByte()
                }
            }
        }
        return out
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
