package com.ammarishfaq.wayglance.domain.session

import com.ammarishfaq.wayglance.core.common.Constants

/**
 * What the OLED should show, taken from the on-screen frame box.
 *
 * The OLED frame is a crop of the map inside the box. [zoom] is the map zoom at which the box's
 * pixels map 1:1 onto the OLED's 128x64 grid, so the panel shows the same ground the box covers.
 * Zooming the map changes [zoom] and therefore what the panel shows, while the box stays put.
 */
data class CaptureViewport(
    val centerLat: Double,
    val centerLon: Double,
    val zoom: Double
) {
    companion object {
        /**
         * @param mapZoom osmdroid's current zoom level
         * @param frameWidthPx width of the on-screen frame in pixels
         */
        fun fromMap(mapZoom: Double, frameWidthPx: Int, centerLat: Double, centerLon: Double): CaptureViewport {
            // Ground per OLED pixel must equal ground per box pixel. Each box pixel covers
            // Constants.OLED_WIDTH / frameWidthPx OLED pixels, so zoom the map in by log2 of that ratio.
            val ratio = if (frameWidthPx > 0) {
                Constants.OLED_WIDTH.toDouble() / frameWidthPx
            } else {
                1.0
            }
            return CaptureViewport(
                centerLat = centerLat,
                centerLon = centerLon,
                zoom = mapZoom + log2(ratio)
            )
        }

        private fun log2(value: Double): Double =
            if (value > 0) Math.log(value) / Math.log(2.0) else 0.0
    }
}
