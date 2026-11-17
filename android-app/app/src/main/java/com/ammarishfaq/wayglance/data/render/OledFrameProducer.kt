package com.ammarishfaq.wayglance.data.render

import android.util.Log
import com.ammarishfaq.wayglance.data.vector.VectorFrameRenderer
import com.ammarishfaq.wayglance.data.vector.VectorTileSource
import com.ammarishfaq.wayglance.domain.model.AppSettings
import com.ammarishfaq.wayglance.domain.model.Route
import com.ammarishfaq.wayglance.domain.nav.NavPosition
import com.ammarishfaq.wayglance.domain.session.CaptureViewport
import com.ammarishfaq.wayglance.domain.session.OledFrame
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Produces the frame for the panel. Shared by the foreground service (which sends it) and the
 * in-app preview (which shows it), so both always agree.
 *
 * 1-bit panels are drawn from vector tiles straight at panel resolution: roads become clean lines
 * instead of a dithered downscale of a raster map. If vector tiles can't be loaded the raster
 * pipeline is used, so a frame is still produced. Greyscale panels use the raster pipeline, which
 * already looks right with 16 shades.
 */
@Singleton
class OledFrameProducer @Inject constructor(
    private val vectorTiles: VectorTileSource,
    private val rasterRenderer: OffscreenMapRenderer
) {

    suspend fun produce(
        settings: AppSettings,
        route: Route?,
        current: NavPosition?,
        viewport: CaptureViewport?,
        navigating: Boolean
    ): OledFrame? {
        val panel = settings.panelType
        val frameViewport = frameViewport(route, current, viewport, navigating)
        if (!panel.grey && !settings.ditherMap) {
            vectorFrame(settings, route, current, frameViewport)?.let { return it }
        }
        val bitmap = rasterRenderer.render(route, current, frameViewport) ?: return null
        val payload = if (panel.grey) {
            OledBitmapEncoder.encodeGrey(bitmap, panel.width, panel.height)
        } else {
            val mode = if (settings.ditherMap) OledBitmapEncoder.Mode.DITHER else OledBitmapEncoder.Mode.ORDERED
            OledBitmapEncoder.encode(bitmap, settings.invertDither, mode, panel.width, panel.height)
        }
        return OledFrame(payload, panel.grey, panel.width, panel.height)
    }

    private suspend fun vectorFrame(
        settings: AppSettings,
        route: Route?,
        current: NavPosition?,
        viewport: CaptureViewport
    ): OledFrame? {
        val panel = settings.panelType
        val view = VectorFrameRenderer.Viewport(viewport.centerLat, viewport.centerLon, viewport.zoom)
        val tiles = vectorTiles.tilesFor(view, panel.width, panel.height) ?: return null
        val bytes = VectorFrameRenderer.render(
            tiles = tiles,
            viewport = view,
            width = panel.width,
            height = panel.height,
            invert = settings.invertDither,
            route = route?.points?.map { it.lat to it.lon }.orEmpty(),
            current = current?.let { it.lat to it.lon },
            heading = current?.heading ?: 0f
        )
        Log.d(TAG, "vector frame z=${"%.2f".format(viewport.zoom)} tiles=${tiles.size}")
        return OledFrame(bytes, grey = false, width = panel.width, height = panel.height)
    }

    companion object {
        private const val TAG = "OledFrame"

        /** Zoom used while navigating when the map screen hasn't published one yet. */
        const val NAV_ZOOM = 16.0

        /**
         * What the panel should show. While navigating the frame stays on the GPS fix even when the
         * map screen is closed (phone locked, app in background), keeping the user's chosen zoom.
         */
        fun frameViewport(
            route: Route?,
            current: NavPosition?,
            viewport: CaptureViewport?,
            navigating: Boolean
        ): CaptureViewport {
            if (navigating && current != null) {
                return CaptureViewport(current.lat, current.lon, viewport?.zoom ?: NAV_ZOOM)
            }
            if (viewport != null) return viewport
            val (lat, lon) = OledCapture.center(route, current)
            return CaptureViewport(lat, lon, OledCapture.zoom(route, current))
        }
    }
}
