package com.ammarishfaq.wayglance.domain.session

/**
 * What the OLED should show, taken from the on-screen frame box.
 *
 * The OLED frame is a crop of the map inside the box. [zoom] is the Web-Mercator zoom (256px
 * tiles) at which the box's ground maps 1:1 onto the panel's pixel grid, so the panel shows the
 * same ground the box covers. Zooming the map changes [zoom] and therefore what the panel shows,
 * while the box stays put.
 */
data class CaptureViewport(
    val centerLat: Double,
    val centerLon: Double,
    val zoom: Double
) {
    companion object {
        /**
         * Derived from the map's measured scale rather than its zoom level: osmdroid scales tiles
         * to screen density, so its zoom level alone does not say how much ground a pixel covers.
         *
         * @param lonPerScreenPx degrees of longitude per on-screen map pixel
         * @param frameWidthPx width of the on-screen frame in pixels
         * @param panelWidth width of the OLED in pixels
         */
        fun fromMap(
            lonPerScreenPx: Double,
            frameWidthPx: Int,
            panelWidth: Int,
            centerLat: Double,
            centerLon: Double
        ): CaptureViewport? {
            if (lonPerScreenPx <= 0.0 || frameWidthPx <= 0 || panelWidth <= 0) return null
            // The panel's width must span the same longitude as the box.
            val lonPerPanelPx = lonPerScreenPx * frameWidthPx / panelWidth
            // At zoom z one 256px-tile pixel spans 360 / (256 * 2^z) degrees of longitude.
            val zoom = log2(360.0 / (256.0 * lonPerPanelPx))
            return CaptureViewport(centerLat, centerLon, zoom)
        }

        private fun log2(value: Double): Double = Math.log(value) / Math.log(2.0)
    }
}
