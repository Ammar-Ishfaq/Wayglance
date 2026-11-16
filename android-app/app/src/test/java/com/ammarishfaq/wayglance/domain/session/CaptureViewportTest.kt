package com.ammarishfaq.wayglance.domain.session

import com.ammarishfaq.wayglance.data.render.OledFrameProducer
import com.ammarishfaq.wayglance.domain.nav.NavPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CaptureViewportTest {

    private fun lonPerPx(zoom: Double, tileSize: Double) = 360.0 / (tileSize * Math.pow(2.0, zoom))

    @Test
    fun `box drawn at panel size maps to the map's own 256px zoom`() {
        // Undensified map at z15, box 128px wide: the panel shows exactly the box at z15.
        val viewport = CaptureViewport.fromMap(lonPerPx(15.0, 256.0), 128, 128, 31.5, 74.3)!!
        assertEquals(15.0, viewport.zoom, 1e-9)
    }

    @Test
    fun `density-scaled tiles do not zoom the panel out`() {
        // osmdroid at 3x density draws 768px tiles. The box is ~129dp = 387px wide. Ground in the
        // box is the same as a 129px box on an undensified z15 map, so the panel stays near z15.
        val viewport = CaptureViewport.fromMap(lonPerPx(15.0, 768.0), 387, 128, 31.5, 74.3)!!
        assertEquals(15.0 + Math.log(128.0 / 129.0) / Math.log(2.0), viewport.zoom, 1e-9)
    }

    @Test
    fun `unlaid-out frame gives no viewport`() {
        assertNull(CaptureViewport.fromMap(lonPerPx(15.0, 256.0), 0, 128, 0.0, 0.0))
    }

    @Test
    fun `navigation keeps the panel on the GPS fix with the chosen zoom`() {
        val boxView = CaptureViewport(31.5, 74.3, 15.5)
        val gps = NavPosition(31.6, 74.4, 30.0, 90f)
        val viewport = OledFrameProducer.frameViewport(null, gps, boxView, navigating = true)
        assertEquals(CaptureViewport(31.6, 74.4, 15.5), viewport)

        // Not navigating: the panel mirrors the box.
        assertEquals(boxView, OledFrameProducer.frameViewport(null, gps, boxView, navigating = false))
    }
}
