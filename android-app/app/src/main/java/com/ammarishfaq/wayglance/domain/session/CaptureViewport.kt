package com.ammarishfaq.wayglance.domain.session

import com.ammarishfaq.wayglance.core.common.Constants

/**
 * What the OLED should show, derived from the map the user is looking at.
 *
 * The on-screen frame is a fixed centred 2:1 box. [zoom] is the vector/raster zoom at which the
 * ground covered by that box fills [Constants.OLED_WIDTH] x [Constants.OLED_HEIGHT] exactly, so
 * zooming the map changes what lands on the OLED without moving the frame.
 */
data class CaptureViewport(
    val centerLat: Double,
    val centerLon: Double,
    val zoom: Double
) {
    companion object {
        /**
         * @param mapZoom the osmdroid map's zoom level
         * @param frameWidthPx width of the on-screen frame in pixels
         */
        fun fromMap(mapZoom: Double, frameWidthPx: Int, centerLat: Double, centerLon: Double): CaptureViewport {
            val scale = if (frameWidthPx > 0) {
                frameWidthPx.toDouble() / Constants.OLED_WIDTH
            } else {
                1.0
            }
            return CaptureViewport(
                centerLat = centerLat,
                centerLon = centerLon,
                zoom = mapZoom + log2(scale)
            )
        }

        private fun log2(value: Double): Double =
            if (value > 0) Math.log(value) / Math.log(2.0) else 0.0
    }
}
