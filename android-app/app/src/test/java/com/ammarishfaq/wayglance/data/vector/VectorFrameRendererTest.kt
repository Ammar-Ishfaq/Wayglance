package com.ammarishfaq.wayglance.data.vector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Renders a real OpenFreeMap z14 tile (Lahore) the way the app does for the 1-bit panels. */
class VectorFrameRendererTest {

    private val tile: Mvt.Tile by lazy {
        val bytes = javaClass.getResourceAsStream("/openfreemap_14_11576_6679.pbf")!!.readBytes()
        Mvt.decode(bytes)
    }

    private val tileAt get() = VectorFrameRenderer.TileAt(14, 11576, 6679, tile)

    /** Centre of tile 14/11576/6679. */
    private val centerLat = 31.5132
    private val centerLon = 74.3664

    private fun lit(frame: ByteArray, width: Int, height: Int): Int =
        (0 until width * height).count { i -> ((frame[i / 8].toInt() shr (i % 8)) and 1) == 1 }

    @Test
    fun `openfreemap tile carries an OpenMapTiles transportation layer`() {
        val transportation = tile.layers.firstOrNull { it.name == "transportation" }
        assertTrue("layers: ${tile.layers.map { it.name }}", transportation != null)
        val classes = transportation!!.features.mapNotNull { it.tag("class") }.toSet()
        assertTrue("classes: $classes", classes.any { it in setOf("primary", "secondary", "tertiary", "minor") })
    }

    @Test
    fun `draws roads at the tile's own zoom`() {
        val view = VectorFrameRenderer.Viewport(centerLat, centerLon, 14.0)
        val frame = VectorFrameRenderer.render(listOf(tileAt), view, 128, 64, invert = true)
        assertEquals(1024, frame.size)
        val lit = lit(frame, 128, 64)
        // Roads only: some linework, but nowhere near a filled frame.
        assertTrue("lit=$lit", lit in 100..(128 * 64 / 2))
    }

    @Test
    fun `overzoomed tile still lands on the frame`() {
        // z16 view from a z14 tile: geometry must be scaled 4x, not drawn at tile scale.
        val view = VectorFrameRenderer.Viewport(centerLat, centerLon, 16.0)
        val frame = VectorFrameRenderer.render(listOf(tileAt), view, 128, 64, invert = true)
        assertTrue("lit=${lit(frame, 128, 64)}", lit(frame, 128, 64) > 50)
    }

    @Test
    fun `renders the 128x32 strip`() {
        val view = VectorFrameRenderer.Viewport(centerLat, centerLon, 15.0)
        val frame = VectorFrameRenderer.render(listOf(tileAt), view, 128, 32, invert = true)
        assertEquals(512, frame.size)
        assertTrue(lit(frame, 128, 32) > 50)
    }

    @Test
    fun `route is drawn over an empty map`() {
        val view = VectorFrameRenderer.Viewport(centerLat, centerLon, 16.0)
        val route = listOf(centerLat to centerLon - 0.002, centerLat to centerLon + 0.002)
        val frame = VectorFrameRenderer.render(emptyList(), view, 128, 64, invert = true, route = route)
        // A horizontal 3px route across the frame.
        assertTrue("lit=${lit(frame, 128, 64)}", lit(frame, 128, 64) >= 128 * 3 - 10)
    }

    @Test
    fun `covering tiles match the frame footprint`() {
        // Centre of a tile at its own zoom: a 128x64 frame fits inside that one tile.
        val single = VectorFrameRenderer.tilesCovering(VectorFrameRenderer.Viewport(centerLat, centerLon, 14.0), 128, 64)
        assertEquals(listOf(VectorFrameRenderer.TileId(14, 11576, 6679)), single)

        // Zoomed out to 12.5, tiles come from z12 and the frame still fits in one or a few.
        val out = VectorFrameRenderer.tilesCovering(VectorFrameRenderer.Viewport(centerLat, centerLon, 12.5), 128, 64)
        assertTrue(out.all { it.zoom == 12 })
        assertTrue(out.size in 1..4)

        // Past z14 the source is overzoomed: tile zoom is capped.
        val deep = VectorFrameRenderer.tilesCovering(VectorFrameRenderer.Viewport(centerLat, centerLon, 18.0), 128, 64)
        assertEquals(listOf(VectorFrameRenderer.TileId(14, 11576, 6679)), deep)
    }

    @Test
    fun `tile template is read from TileJSON`() {
        val json = """{"tilejson":"3.0.0","tiles":["https:\/\/tiles.openfreemap.org\/planet\/20261101_080013_pt\/{z}\/{x}\/{y}.pbf"],"maxzoom":14}"""
        assertEquals(
            "https://tiles.openfreemap.org/planet/20261101_080013_pt/{z}/{x}/{y}.pbf",
            VectorTileSource.tileTemplateFrom(json)
        )
        assertEquals(null, VectorTileSource.tileTemplateFrom("{}"))
    }

    @Test
    fun `thick lines keep their width when steep`() {
        val raster = Raster1Bit(16, 16)
        raster.line(8f, 0f, 8f, 15f, thickness = 3)
        // A vertical line drawn 3px wide must cover three columns, not one.
        assertTrue(raster.get(7, 8) && raster.get(8, 8) && raster.get(9, 8))
    }

    @Test
    fun `position arrow points along the heading`() {
        val view = VectorFrameRenderer.Viewport(centerLat, centerLon, 16.0)
        fun litRows(heading: Float): Pair<Int, Int> {
            val frame = VectorFrameRenderer.render(
                emptyList(), view, 128, 64, invert = true,
                current = centerLat to centerLon, heading = heading
            )
            val lit = { x: Int, y: Int -> val i = y * 128 + x; ((frame[i / 8].toInt() shr (i % 8)) and 1) == 1 }
            // Count lit pixels in the arrow's front and back thirds along the vertical axis.
            val above = (20..29).sumOf { y -> (54..74).count { x -> lit(x, y) } }
            val below = (34..43).sumOf { y -> (54..74).count { x -> lit(x, y) } }
            return above to below
        }
        val (northAbove, northBelow) = litRows(0f)
        val (southAbove, southBelow) = litRows(180f)
        // Heading north the tip is above centre; the wide wings are below. South mirrors that.
        assertTrue("north above=$northAbove below=$northBelow", northBelow > northAbove)
        assertTrue("south above=$southAbove below=$southBelow", southAbove > southBelow)
        assertTrue(northAbove > 0 && southBelow > 0)
    }
}
