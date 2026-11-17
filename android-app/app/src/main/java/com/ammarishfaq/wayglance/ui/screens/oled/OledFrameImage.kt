package com.ammarishfaq.wayglance.ui.screens.oled

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import com.ammarishfaq.wayglance.domain.session.OledFrame

internal val PanelOn = Color(0xFFBBDDFF)
internal val PanelOff = Color(0xFF05070A)

/** Decodes a frame exactly as the panel lights it: 1-bit mono or 4-bit greyscale. */
internal fun frameToImageBitmap(frame: OledFrame): ImageBitmap? =
    if (frame.grey) decodeGrey(frame) else decodeMono(frame)

private fun decodeMono(frame: OledFrame): ImageBitmap? {
    val width = frame.width
    val height = frame.height
    if (frame.bytes.size < (width * height) / 8) return null
    val on = PanelOn.toArgb()
    val off = PanelOff.toArgb()
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
        for (x in 0 until width) {
            val index = y * width + x
            val lit = ((frame.bytes[index / 8].toInt() shr (x % 8)) and 1) == 1
            pixels[index] = if (lit) on else off
        }
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
}

private fun decodeGrey(frame: OledFrame): ImageBitmap? {
    val width = frame.width
    val height = frame.height
    if (frame.bytes.size < (width * height) / 2) return null
    val on = PanelOn
    val off = PanelOff
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
        for (x in 0 until width step 2) {
            val packed = frame.bytes[y * (width / 2) + x / 2].toInt() and 0xFF
            val left = (packed shr 4) and 0x0F
            val right = packed and 0x0F
            pixels[y * width + x] = blend(off, on, left).toArgb()
            pixels[y * width + x + 1] = blend(off, on, right).toArgb()
        }
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/** level 0..15 mapped between the panel's off and on colours. */
private fun blend(off: Color, on: Color, level: Int): Color {
    val t = level.coerceIn(0, 15) / 15f
    return Color(
        red = off.red + (on.red - off.red) * t,
        green = off.green + (on.green - off.green) * t,
        blue = off.blue + (on.blue - off.blue) * t,
        alpha = 1f
    )
}
