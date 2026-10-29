package com.ammarishfaq.wayglance.data.local

import org.osmdroid.tileprovider.tilesource.ITileSource
import org.osmdroid.tileprovider.tilesource.XYTileSource

/**
 * Builds an osmdroid tile source from a configurable URL template so a self-hosted or
 * licensed tile provider can be dropped in without code changes.
 *
 * The default template points at the public OSM tile server, which is DEV-ONLY and not
 * licensed for production or commercial traffic.
 */
object TileSourceFactory {

    fun fromTemplate(
        urlTemplate: String,
        attribution: String,
        minZoom: Int = 0,
        maxZoom: Int = 19
    ): ITileSource {
        val template = if (urlTemplate.contains("{z}") && urlTemplate.contains("{x}") && urlTemplate.contains("{y}")) {
            urlTemplate
        } else {
            // Allow users to paste a base URL like https://tiles.example.com/ and expand it.
            urlTemplate.trimEnd('/') + "/{z}/{x}/{y}.png"
        }
        val name = "wayglance-custom"
        return XYTileSource(
            name,
            minZoom,
            maxZoom,
            256,
            ".png",
            arrayOf(template),
            attribution
        )
    }
}
