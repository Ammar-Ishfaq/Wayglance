package com.ammarishfaq.wayglance.data.vector

import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin

/**
 * Draws a 1-bit map straight at the OLED resolution from decoded vector tiles. No raster
 * downscaling and no dithering: linework is drawn as linework, which is what a 128x64 mono panel
 * can actually show legibly.
 */
object VectorFrameRenderer {

    private const val TILE_SIZE = 256.0

    /** Deepest zoom the vector source serves; deeper views overzoom these tiles. */
    const val MAX_TILE_ZOOM = 14

    data class TileAt(val zoom: Int, val x: Int, val y: Int, val tile: Mvt.Tile)

    data class Viewport(val centerLat: Double, val centerLon: Double, val zoom: Double)

    data class TileId(val zoom: Int, val x: Int, val y: Int)

    /** The tiles at [tileZoom] that cover a [width]x[height] frame centred on [viewport]. */
    fun tilesCovering(viewport: Viewport, width: Int, height: Int): List<TileId> {
        val tileZoom = tileZoomFor(viewport.zoom)
        val tileWorld = TILE_SIZE * 2.0.pow(tileZoom)
        // One frame pixel covers this many pixels of the tile grid.
        val perFramePixel = 2.0.pow(tileZoom - viewport.zoom)
        val cx = longitudeToWorldX(viewport.centerLon, tileWorld)
        val cy = latitudeToWorldY(viewport.centerLat, tileWorld)
        val halfW = width / 2.0 * perFramePixel
        val halfH = height / 2.0 * perFramePixel
        val count = 1 shl tileZoom
        val minX = floor((cx - halfW) / TILE_SIZE).toInt()
        val maxX = floor((cx + halfW) / TILE_SIZE).toInt()
        val minY = floor((cy - halfH) / TILE_SIZE).toInt().coerceAtLeast(0)
        val maxY = floor((cy + halfH) / TILE_SIZE).toInt().coerceAtMost(count - 1)
        val out = ArrayList<TileId>()
        for (x in minX..maxX) {
            for (y in minY..maxY) out.add(TileId(tileZoom, Math.floorMod(x, count), y))
        }
        return out
    }

    fun tileZoomFor(viewZoom: Double): Int = floor(viewZoom).toInt().coerceIn(0, MAX_TILE_ZOOM)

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
        heading: Float = 0f,
        lineLayers: Map<String, Int> = emptyMap(),
        fillLayers: Set<String> = emptySet()
    ): ByteArray {
        // invert = dark panel: black background, lit features. Otherwise white background.
        val ink = invert
        val raster = Raster1Bit(width, height)
        raster.fill(!ink)

        val worldSize = TILE_SIZE * 2.0.pow(viewport.zoom)
        val originX = longitudeToWorldX(viewport.centerLon, worldSize) - width / 2.0
        val originY = latitudeToWorldY(viewport.centerLat, worldSize) - height / 2.0

        fun sx(worldX: Double) = (worldX - originX).toFloat()
        fun sy(worldY: Double) = (worldY - originY).toFloat()

        for (tileAt in tiles) {
            // A tile from a shallower zoom covers proportionally more frame pixels (overzoom).
            val tileSpan = TILE_SIZE * 2.0.pow(viewport.zoom - tileAt.zoom)
            val originTileX = tileAt.x * tileSpan
            val originTileY = tileAt.y * tileSpan
            for (layer in tileAt.tile.layers) {
                for (feature in layer.features) {
                    when (feature.type) {
                        Mvt.GeomType.LINESTRING -> {
                            val thickness = thicknessFor(layer.name, feature, viewport.zoom, lineLayers) ?: continue
                            for (path in feature.geometry) {
                                for (i in 0 until path.size - 1) {
                                    val a = path[i]
                                    val b = path[i + 1]
                                    raster.line(
                                        sx(originTileX + a.x * tileSpan),
                                        sy(originTileY + a.y * tileSpan),
                                        sx(originTileX + b.x * tileSpan),
                                        sy(originTileY + b.y * tileSpan),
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
                                    xs[index] = sx(originTileX + pt.x * tileSpan)
                                    ys[index] = sy(originTileY + pt.y * tileSpan)
                                }
                                raster.fillPolygon(xs, ys, ink)
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }

        // Route on top, always the boldest element. A background-coloured halo is cleared first so
        // the route reads as its own line instead of merging into the roads it follows.
        if (route.size >= 2) {
            val xs = FloatArray(route.size) { sx(longitudeToWorldX(route[it].second, worldSize)) }
            val ys = FloatArray(route.size) { sy(latitudeToWorldY(route[it].first, worldSize)) }
            for (i in 0 until route.size - 1) raster.line(xs[i], ys[i], xs[i + 1], ys[i + 1], ROUTE_HALO, !ink)
            for (i in 0 until route.size - 1) raster.line(xs[i], ys[i], xs[i + 1], ys[i + 1], ROUTE_WIDTH, ink)
        }

        // Current position: an arrow along the heading, on a cleared halo so it stands off the
        // route line and the roads under it.
        current?.let {
            val cx = sx(longitudeToWorldX(it.second, worldSize))
            val cy = sy(latitudeToWorldY(it.first, worldSize))
            val (haloXs, haloYs) = PositionArrow.polygon(cx, cy, heading, PositionArrow.HALO_SCALE)
            raster.fillPolygon(haloXs, haloYs, !ink)
            val (xs, ys) = PositionArrow.polygon(cx, cy, heading)
            raster.fillPolygon(xs, ys, ink)
        }

        return raster.toXbm()
    }

    private const val ROUTE_WIDTH = 3
    private const val ROUTE_HALO = 5

    /**
     * Stroke width for an OpenMapTiles `transportation` feature, or null to skip it. Smaller
     * streets only appear once zoomed in far enough that they don't turn the frame into a mesh.
     */
    private fun thicknessFor(
        layerName: String,
        feature: Mvt.Feature,
        zoom: Double,
        lineLayers: Map<String, Int>
    ): Int? {
        if (layerName == "transportation") {
            val roadClass = feature.tag("class") ?: feature.tag("type") ?: return null
            return when (roadClass) {
                "motorway", "trunk", "primary" -> 2
                "secondary" -> if (zoom >= 14.0) 2 else 1
                "motorway_link", "trunk_link", "primary_link", "tertiary" -> 1
                "minor", "residential", "unclassified" -> if (zoom >= 14.0) 1 else null
                "service" -> if (zoom >= 16.0) 1 else null
                else -> null
            }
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
