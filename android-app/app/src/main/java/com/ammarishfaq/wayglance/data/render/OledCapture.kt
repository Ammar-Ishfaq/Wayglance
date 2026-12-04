package com.ammarishfaq.wayglance.data.render

import com.ammarishfaq.wayglance.core.common.Constants
import com.ammarishfaq.wayglance.domain.model.Route
import com.ammarishfaq.wayglance.domain.nav.NavPosition
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sinh

data class LatLonBounds(
    val north: Double,
    val south: Double,
    val east: Double,
    val west: Double
)

/**
 * Single source of truth for the geographic area captured for the OLED, so the offscreen renderer
 * and the on-screen viewport overlay always agree.
 */
object OledCapture {

    const val WIDTH_PX = Constants.SNAPSHOT_WIDTH
    const val HEIGHT_PX = Constants.SNAPSHOT_HEIGHT
    private const val TILE_SIZE = 256.0

    /** Coarser capture => chunkier features that survive 1-bit rendering on a 128x64 panel. */
    fun zoom(route: Route?, current: NavPosition?): Double = when {
        current != null -> 15.0
        route != null -> 12.5
        else -> 14.0
    }

    fun center(route: Route?, current: NavPosition?): Pair<Double, Double> = when {
        current != null -> current.lat to current.lon
        route?.points?.isNotEmpty() == true -> {
            val mid = route.points[route.points.size / 2]
            mid.lat to mid.lon
        }
        else -> Constants.FALLBACK_LAT to Constants.FALLBACK_LON
    }

    fun bounds(centerLat: Double, centerLon: Double, zoom: Double): LatLonBounds {
        val scale = TILE_SIZE * Math.pow(2.0, zoom)
        val worldX = (centerLon + 180.0) / 360.0 * scale
        val worldY = mercatorY(centerLat, scale)
        val halfW = WIDTH_PX / 2.0
        val halfH = HEIGHT_PX / 2.0
        return LatLonBounds(
            north = inverseMercatorY(worldY - halfH, scale),
            south = inverseMercatorY(worldY + halfH, scale),
            east = (worldX + halfW) / scale * 360.0 - 180.0,
            west = (worldX - halfW) / scale * 360.0 - 180.0
        )
    }

    private fun mercatorY(latDeg: Double, scale: Double): Double {
        val s = sin(Math.toRadians(latDeg)).coerceIn(-0.9999, 0.9999)
        return (0.5 - ln((1 + s) / (1 - s)) / (4 * PI)) * scale
    }

    private fun inverseMercatorY(y: Double, scale: Double): Double {
        val n = PI * (1.0 - 2.0 * y / scale)
        return Math.toDegrees(atan(sinh(n)))
    }
}
