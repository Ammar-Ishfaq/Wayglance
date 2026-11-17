package com.ammarishfaq.wayglance.data.vector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MvtDecoderTest {

    private val tile: Mvt.Tile by lazy {
        val bytes = javaClass.getResourceAsStream("/demotiles_5_16_11.pbf")!!.readBytes()
        Mvt.decode(bytes)
    }

    @Test
    fun `decodes real vector tile into layers and features`() {
        assertTrue("expected layers, got ${tile.layers.map { it.name }}", tile.layers.isNotEmpty())
        val total = tile.layers.sumOf { it.features.size }
        assertTrue("expected features, got $total", total > 0)
        assertTrue(
            "expected countries layer, got ${tile.layers.map { it.name }}",
            tile.layers.any { it.name == "countries" }
        )
    }

    @Test
    fun `every layer declares a sane extent`() {
        tile.layers.forEach { layer ->
            assertTrue("layer ${layer.name} extent=${layer.extent}", layer.extent in 1..65536)
        }
    }

    @Test
    fun `geometry is normalised into the unit square`() {
        val points = tile.layers.flatMap { layer ->
            layer.features.flatMap { it.geometry.flatten() }
        }
        assertTrue("no geometry decoded", points.isNotEmpty())
        points.forEach { pt ->
            assertTrue("x out of range: ${pt.x}", pt.x > -0.5f && pt.x < 1.5f)
            assertTrue("y out of range: ${pt.y}", pt.y > -0.5f && pt.y < 1.5f)
        }
    }

    @Test
    fun `features carry usable geometry types`() {
        val types = tile.layers.flatMap { it.features }.map { it.type }.toSet()
        assertFalse("all features unknown: $types", types == setOf(Mvt.GeomType.UNKNOWN))
        assertTrue(
            "expected line or polygon geometry, got $types",
            types.contains(Mvt.GeomType.LINESTRING) || types.contains(Mvt.GeomType.POLYGON)
        )
    }

    @Test
    fun `renderer draws the tile into a 1024 byte frame with lit pixels`() {
        val frame = VectorFrameRenderer.render(
            tiles = listOf(VectorFrameRenderer.TileAt(5, 16, 11, tile)),
            viewport = VectorFrameRenderer.Viewport(centerLat = 48.95, centerLon = 0.0, zoom = 5.0),
            width = 128,
            height = 64,
            invert = true,
            lineLayers = mapOf("countries" to 1),
            fillLayers = setOf("countries")
        )
        assertEquals(1024, frame.size)
        val lit = (0 until 128 * 64).count { i ->
            ((frame[i / 8].toInt() shr (i % 8)) and 1) == 1
        }
        assertTrue("expected the country outline to draw something, lit=$lit", lit > 100)
    }

    @Test
    fun `renders in both polarities`() {
        val dark = VectorFrameRenderer.render(
            listOf(VectorFrameRenderer.TileAt(5, 16, 11, tile)),
            VectorFrameRenderer.Viewport(48.95, 0.0, 5.0),
            128, 64, invert = true, lineLayers = mapOf("countries" to 1), fillLayers = setOf("countries")
        )
        val light = VectorFrameRenderer.render(
            listOf(VectorFrameRenderer.TileAt(5, 16, 11, tile)),
            VectorFrameRenderer.Viewport(48.95, 0.0, 5.0),
            128, 64, invert = false, lineLayers = mapOf("countries" to 1), fillLayers = setOf("countries")
        )
        assertNotNull(dark)
        assertNotNull(light)
        assertFalse("polarities should differ", dark.contentEquals(light))
    }
}
