package com.ammarishfaq.wayglance.data.local

import com.ammarishfaq.wayglance.core.common.Constants
import org.osmdroid.tileprovider.tilesource.ITileSource
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.MapTileIndex
import kotlin.math.abs

/**
 * osmdroid's [org.osmdroid.tileprovider.tilesource.XYTileSource] builds URLs as
 * `baseUrl + z + "/" + x + "/" + y + ending` and does **not** understand `{z}/{x}/{y}`
 * placeholders. This source expands the template itself, so any provider style works —
 * including keyed URLs with query strings, e.g.
 * `https://api.maptiler.com/maps/streets/{z}/{x}/{y}.png?key=...`.
 */
private class TemplateTileSource(
    name: String,
    private val templateUrl: String,
    attribution: String,
    minZoom: Int,
    maxZoom: Int
) : OnlineTileSourceBase(name, minZoom, maxZoom, 256, "", arrayOf(""), attribution) {

    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return templateUrl
            .replace("{z}", z.toString())
            .replace("{x}", x.toString())
            .replace("{y}", y.toString())
    }
}

object TileSourceFactory {

    fun fromTemplate(
        urlTemplate: String,
        attribution: String,
        minZoom: Int = 0,
        maxZoom: Int = 19
    ): ITileSource {
        val template = normalize(urlTemplate)
        // Name drives the on-disk tile cache dir, so keep it unique per template.
        val name = "wayglance_" + abs(template.hashCode())
        return TemplateTileSource(
            name = name,
            templateUrl = template,
            attribution = attribution.ifBlank { Constants.ATTRIBUTION },
            minZoom = minZoom,
            maxZoom = maxZoom
        )
    }

    private fun normalize(urlTemplate: String): String {
        val template = urlTemplate.trim()
        if (template.contains("{z}") && template.contains("{x}") && template.contains("{y}")) {
            return template
        }
        // Allow a bare base URL like https://tiles.example.com/ to be expanded.
        return template.trimEnd('/') + "/{z}/{x}/{y}.png"
    }
}
