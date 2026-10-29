package com.ammarishfaq.wayglance.ui.screens.oled

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import com.ammarishfaq.wayglance.core.common.Constants

internal val PanelOn = Color(0xFFBBDDFF)
internal val PanelOff = Color(0xFF05070A)

/** Decodes a raw 1-bit XBM frame back into an image, exactly as the OLED lights it. */
internal fun frameToImageBitmap(bytes: ByteArray): ImageBitmap? {
    val width = Constants.OLED_WIDTH
    val height = Constants.OLED_HEIGHT
    if (bytes.size < (width * height) / 8) return null
    val on = PanelOn.toArgb()
    val off = PanelOff.toArgb()
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
        for (x in 0 until width) {
            val index = y * width + x
            val lit = ((bytes[index / 8].toInt() shr (x % 8)) and 1) == 1
            pixels[index] = if (lit) on else off
        }
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
}
