package com.ammarishfaq.wayglance.domain.model

/**
 * The physical OLED the app is driving. The panel decides both the frame size and the bit depth,
 * so it drives rendering, encoding and the on-screen frame box.
 *
 * @param grey true for 4-bit greyscale (two pixels per byte), false for 1-bit mono.
 */
enum class PanelType(val width: Int, val height: Int, val grey: Boolean) {
    MONO_128x64(128, 64, false),
    GREY_128x128(128, 128, true);

    val frameBytes: Int get() = if (grey) width * height / 2 else width * height / 8

    val aspect: Float get() = width.toFloat() / height.toFloat()

    val label: String get() = if (grey) "Grey 128x128" else "1-bit 128x64"
}
