package com.ammarishfaq.wayglance.data.vector

import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.sin

/**
 * Draws a 1-bit map straight at the OLED resolution from decoded vector tiles. No raster
 * downscaling and no dithering: linework is drawn as linework, which is what a 128x64 mono panel
 * can actually show legibly.
 */
object VectorFrameRenderer {

    private const val TILE_SIZE = 256.0

    /** Major-road classes worth showing at this size, keyed by the `class`/`type` tag. */
    private val ROAD_WIDTHS = mapOf(
        "motorway" to 2,
        "trunk" to 2,
        "primary" to 2,
        "motorway_link" to 1,
        "trunk_link" to 1,
        "primary_link" to 1,
        "secondary" to 1,
        "tertiary" to 1
    )

    data class TileAt(val zoom: Int, val x: Int, val y: Int, val tile: Mvt.Tile)

    data class Viewport(val centerLat: Double, val centerLon: Double, val zoom: Double)

    /**
     * @param lineLayers extra layer-name to thickness rules, for schemas that are not OpenMapTiles.
     * @param fillLayers layer names whose polygons are filled.
     */
    fun render(
        tiles: List<TileAt>,
        viewport: Viewport,
        width: Int,
        height: Int,
        invert: Boolean,
        route: List<Pair<Double, Double>> = emptyList(),
        current: Pair<Double, Double>? = null,
        lineLayers: Map<String, Int> = emptyMap(),
        fillLayers: Set<String> = emptySet()
    ): ByteArray {
        // invert = dark panel: black background, lit features. Otherwise white background.
        val ink = invert
        val raster = Raster1Bit(width, height)
        raster.fill(!ink)

        val worldSize = TILE_SIZE * Math.pow(2.0, viewport.zoom)
        val originX = longitudeToWorldX(viewport.centerLon, worldSize) - width / 2.0
        val originY = latitudeToWorldY(viewport.centerLat, worldSize) - height / 2.0

        fun sx(worldX: Double) = (worldX - originX).toFloat()
        fun sy(worldY: Double) = (worldY - originY).toFloat()

        for (tileAt in tiles) {
            val originTileX = tileAt.x * TILE_SIZE
            val originTileY = tileAt.y * TILE_SIZE
            for (layer in tileAt.tile.layers) {
                for (feature in layer.features) {
                    when (feature.type) {
                        Mvt.GeomType.LINESTRING -> {
                            val thickness = thicknessFor(layer.name, feature, lineLayers) ?: continue
                            for (path in feature.geometry) {
                                for (i in 0 until path.size - 1) {
                                    val a = path[i]
                                    val b = path[i + 1]
                                    raster.line(
                                        sx(originTileX + a.x * TILE_SIZE),
                                        sy(originTileY + a.y * TILE_SIZE),
                                        sx(originTileX + b.x * TILE_SIZE),
                                        sy(originTileY + b.y * TILE_SIZE),
                                        thickness,
                                        ink
                                    )
                                }
                            }
                        }
                        Mvt.GeomType.POLYGON -> {
                            if (layer.name !in fillLayers) continue
                            for (path in feature.geometry) {
                                val xs = FloatArray(path.size)
                                val ys = FloatArray(path.size)
                                path.forEachIndexed { index, pt ->
                                    xs[index] = sx(originTileX + pt.x * TILE_SIZE)
                                    ys[index] = sy(originTileY + pt.y * TILE_SIZE)
                                }
                                raster.fillPolygon(xs, ys, ink)
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }

        // Route on top, always the boldest element.
        if (route.size >= 2) {
            for (i in 0 until route.size - 1) {
                val a = route[i]
                val b = route[i + 1]
                raster.line(
                    sx(longitudeToWorldX(a.second, worldSize)),
                    sy(latitudeToWorldY(a.first, worldSize)),
                    sx(longitudeToWorldX(b.second, worldSize)),
                    sy(latitudeToWorldY(b.first, worldSize)),
                    3,
                    ink
                )
            }
        }

        current?.let {
            val cx = sx(longitudeToWorldX(it.second, worldSize)).toInt()
            val cy = sy(latitudeToWorldY(it.first, worldSize)).toInt()
            for (dy in -2..2) for (dx in -2..2) raster.set(cx + dx, cy + dy, ink)
        }

        return raster.toXbm()
    }

    private fun thicknessFor(layerName: String, feature: Mvt.Feature, lineLayers: Map<String, Int>): Int? {
        if (layerName == "transportation") {
            val roadClass = feature.tag("class") ?: feature.tag("type") ?: return null
            return ROAD_WIDTHS[roadClass]
        }
        return lineLayers[layerName]
    }

    private fun longitudeToWorldX(lon: Double, worldSize: Double): Double =
        (lon + 180.0) / 360.0 * worldSize

    private fun latitudeToWorldY(lat: Double, worldSize: Double): Double {
        val s = sin(Math.toRadians(lat)).coerceIn(-0.9999, 0.9999)
        return (0.5 - ln((1 + s) / (1 - s)) / (4 * PI)) * worldSize
    }
}
