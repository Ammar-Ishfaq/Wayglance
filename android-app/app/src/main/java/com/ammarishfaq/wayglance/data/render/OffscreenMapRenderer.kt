package com.ammarishfaq.wayglance.data.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Point
import android.graphics.PointF
import android.graphics.Rect
import com.ammarishfaq.wayglance.core.common.Constants
import com.ammarishfaq.wayglance.data.local.TileSourceFactory
import com.ammarishfaq.wayglance.data.vector.PositionArrow
import com.ammarishfaq.wayglance.domain.model.AppSettings
import com.ammarishfaq.wayglance.domain.model.Route
import com.ammarishfaq.wayglance.domain.nav.NavPosition
import com.ammarishfaq.wayglance.domain.repository.SettingsRepository
import com.ammarishfaq.wayglance.domain.session.CaptureViewport
import dagger.hilt.android.qualifiers.ApplicationContext
import android.os.Handler
import android.util.Log
import android.os.Looper
import android.os.Message
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.Projection
import org.osmdroid.views.overlay.Overlay
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.sin

/**
 * Renders a "watch-style" map preview for the OLED without an on-screen MapView, so it can run
 * from the foreground service while the app is backgrounded.
 *
 * A single headless [MapView] is reused so its tile memory cache stays warm across frames; each
 * frame the view is drawn straight to a [Canvas]. If tile rendering fails for any reason a
 * synthetic route-only frame is produced so a preview is always sent.
 */
@Singleton
class OffscreenMapRenderer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository
) {

    private var mapView: MapView? = null
    private var tileKey: String? = null
    private var navOverlay: NavPreviewOverlay? = null

    /** The MapView and its overlays are shared with the UI preview, so serialize renders. */
    private val mutex = Mutex()

    suspend fun render(
        route: Route?,
        current: NavPosition?,
        viewport: CaptureViewport? = null
    ): Bitmap? = mutex.withLock {
        val settings = settingsRepository.current()
        withContext(Dispatchers.Main) {
            try {
                // Prefer the map the user is looking at: the frame is then exactly the box on screen.
                live?.let { source ->
                    captureLive(source, settings)?.let { return@withContext it }
                }
                val view = prepareView(route, current, settings, viewport)
                Log.d(
                    TAG,
                    "frame centre=${view.mapCenter.latitude},${view.mapCenter.longitude} " +
                        "zoom=${"%.2f".format(view.zoomLevelDouble)} source=${if (viewport != null) "box" else "route"}"
                )
                // First draw requests the tiles; wait for them to arrive, then draw the real frame.
                view.draw(Canvas(blankFrame(settings)))
                val tilesArrived = awaitTiles(view)
                Log.d(TAG, "tiles ${if (tilesArrived) "arrived" else "TIMED OUT after ${TILE_WAIT_MS}ms"}")
                drawFrame(view, settings)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                synthetic(route, current, settings)
            }
        }
    }

    /**
     * The on-screen map the user is viewing, a way to find the frame box inside it, and the colour
     * filter the screen applies to its tiles (dark theme), which the frame must not inherit.
     */
    private class LiveSource(val view: MapView, val boxProvider: () -> Rect?, val tilesFilter: () -> ColorFilter?)

    @Volatile
    private var live: LiveSource? = null

    /** Called by the map screen while it is visible, so the OLED mirrors the same map. */
    fun attachLive(view: MapView, boxProvider: () -> Rect?, tilesFilter: () -> ColorFilter? = { null }) {
        live = LiveSource(view, boxProvider, tilesFilter)
    }

    fun detachLive(view: MapView) {
        if (live?.view === view) live = null
    }

    /** Draws the on-screen map and crops the frame box out of it. Null if the box is not laid out. */
    private fun captureLive(source: LiveSource, settings: AppSettings): Bitmap? {
        val view = source.view
        val box = source.boxProvider() ?: return null
        if (view.width <= 0 || view.height <= 0) return null
        val full = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        // Draw the tiles in their natural light colours: a dimmed dark-theme map would turn into a
        // mostly lit 1-bit frame.
        val filter = source.tilesFilter()
        if (filter != null) view.overlayManager.tilesOverlay.setColorFilter(null)
        try {
            view.draw(Canvas(full))
        } finally {
            if (filter != null) view.overlayManager.tilesOverlay.setColorFilter(filter)
        }
        // The box is measured in window coordinates; the MapView's bitmap starts at its own origin,
        // so shift the box into view space before cropping. Otherwise the crop drifts off the box.
        val location = IntArray(2)
        view.getLocationInWindow(location)
        val crop = Rect(box)
        crop.offset(-location[0], -location[1])
        if (!crop.intersect(0, 0, full.width, full.height) || crop.width() <= 0 || crop.height() <= 0) return null
        Log.d(TAG, "live crop box=${crop.left},${crop.top},${crop.right},${crop.bottom} view=${view.width}x${view.height}")
        return Bitmap.createBitmap(full, crop.left, crop.top, crop.width(), crop.height())
    }

    private fun blankFrame(settings: AppSettings): Bitmap {
        val panel = settings.panelType
        // Greyscale keeps the map's natural light paper; only the 1-bit panel is inverted.
        val background = if (!panel.grey && settings.invertDither) Color.BLACK else Color.WHITE
        return Bitmap.createBitmap(panel.width, panel.height, Bitmap.Config.ARGB_8888)
            .apply { eraseColor(background) }
    }

    private fun drawFrame(view: MapView, settings: AppSettings): Bitmap {
        val bitmap = blankFrame(settings)
        view.draw(Canvas(bitmap))
        return bitmap
    }

    fun release() {
        mapView?.let { runCatching { it.onDetach() } }
        mapView = null
        navOverlay = null
        tileKey = null
    }

    /** Sizes, styles and positions the shared MapView for this frame. Does not draw. */
    private fun prepareView(
        route: Route?,
        current: NavPosition?,
        settings: AppSettings,
        viewport: CaptureViewport?
    ): MapView {
        // Render on the exact OLED grid so the frame is a 1:1 crop of the box, with no downscale.
        val width = settings.panelType.width
        val height = settings.panelType.height
        val view = obtainMapView(settings)
        view.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(width, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(height, android.view.View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, width, height)

        val ink = if (settings.invertDither) Color.WHITE else Color.BLACK
        navOverlay?.let { view.overlays.remove(it) }
        val overlay = NavPreviewOverlay(ink, route, current)
        navOverlay = overlay
        view.overlays.add(overlay)

        // The on-screen box is the source of truth: centre and zoom come from it when the map is
        // being viewed. Otherwise fall back to the route/GPS framing used for background streaming.
        if (viewport != null) {
            view.controller.setZoom(viewport.zoom)
            view.controller.setCenter(GeoPoint(viewport.centerLat, viewport.centerLon))
        } else {
            val (centerLat, centerLon) = OledCapture.center(route, current)
            view.controller.setZoom(OledCapture.zoom(route, current))
            view.controller.setCenter(GeoPoint(centerLat, centerLon))
        }

        return view
    }

    /**
     * osmdroid downloads tiles asynchronously. Draw once to request them, then wait (bounded) for a
     * download to finish and draw again, so the frame contains the map instead of an empty paper.
     */
    /** @return true if a tile finished downloading before the timeout, false otherwise. */
    private suspend fun awaitTiles(view: MapView, timeoutMs: Long = TILE_WAIT_MS): Boolean {
        val arrived = CompletableDeferred<Unit>()
        val handler = object : Handler(Looper.getMainLooper()) {
            override fun handleMessage(msg: Message) {
                if (!arrived.isCompleted) arrived.complete(Unit)
            }
        }
        view.tileProvider.tileRequestCompleteHandlers.add(handler)
        return try {
            withTimeoutOrNull(timeoutMs) { arrived.await() } != null
        } finally {
            view.tileProvider.tileRequestCompleteHandlers.remove(handler)
        }
    }

    private fun obtainMapView(settings: AppSettings): MapView {
        val existing = mapView
        if (existing != null && tileKey == settings.tileUrlTemplate) return existing
        existing?.let { runCatching { it.onDetach() } }
        val view = MapView(context).apply {
            setTileSource(TileSourceFactory.fromTemplate(settings.tileUrlTemplate, settings.tileAttribution))
            setMultiTouchControls(false)
            setUseDataConnection(true)
            setTilesScaledToDpi(false)
            minZoomLevel = 3.0
            maxZoomLevel = 19.0
        }
        mapView = view
        navOverlay = null
        tileKey = settings.tileUrlTemplate
        return view
    }

    /** Route-only fallback using a local Web-Mercator projection (no tiles). */
    private fun synthetic(route: Route?, current: NavPosition?, settings: AppSettings): Bitmap {
        val width = Constants.SNAPSHOT_WIDTH
        val height = Constants.SNAPSHOT_HEIGHT
        val ink = if (settings.invertDither) Color.WHITE else Color.BLACK
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(if (settings.invertDither) Color.BLACK else Color.WHITE)

        val points = route?.points.orEmpty()
        val centerLat = current?.lat ?: points.getOrNull(points.size / 2)?.lat ?: Constants.FALLBACK_LAT
        val centerLon = current?.lon ?: points.getOrNull(points.size / 2)?.lon ?: Constants.FALLBACK_LON
        val zoom = if (current != null) 16.5 else 13.5
        val center = mercator(centerLat, centerLon, zoom)

        fun screen(lat: Double, lon: Double): PointF {
            val m = mercator(lat, lon, zoom)
            return PointF(m.x - center.x + width / 2f, m.y - center.y + height / 2f)
        }

        if (points.size >= 2) {
            val path = Path()
            points.forEachIndexed { index, p ->
                val s = screen(p.lat, p.lon)
                if (index == 0) path.moveTo(s.x, s.y) else path.lineTo(s.x, s.y)
            }
            canvas.drawPath(path, Paint().apply {
                isAntiAlias = true
                style = Paint.Style.STROKE
                strokeWidth = 3.5f
                color = ink
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            })
        }

        val dot = Paint().apply { isAntiAlias = true; style = Paint.Style.FILL; color = ink }
        points.firstOrNull()?.let { canvas.drawCircle(screen(it.lat, it.lon).x, screen(it.lat, it.lon).y, 4f, dot) }
        points.lastOrNull()?.let { canvas.drawCircle(screen(it.lat, it.lon).x, screen(it.lat, it.lon).y, 4f, dot) }
        current?.let {
            val at = screen(it.lat, it.lon)
            drawPositionArrow(canvas, at.x, at.y, it.heading, scale = 0.8f, ink = ink)
        }
        return bitmap
    }

    private fun mercator(lat: Double, lon: Double, zoom: Double): PointF {
        val world = 256.0 * Math.pow(2.0, zoom)
        val x = (lon + 180.0) / 360.0 * world
        val sinLat = sin(Math.toRadians(lat)).coerceIn(-0.9999, 0.9999)
        val y = (0.5 - ln((1 + sinLat) / (1 - sinLat)) / (4 * PI)) * world
        return PointF(x.toFloat(), y.toFloat())
    }

    private class NavPreviewOverlay(
        private val inkColor: Int,
        private val route: Route?,
        private val current: NavPosition?
    ) : Overlay() {

        private val routePaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = inkColor
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val dotPaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.FILL
            color = inkColor
        }

        override fun draw(canvas: Canvas, projection: Projection) {
            val points = route?.points.orEmpty()
            if (points.size >= 2) {
                val path = Path()
                val reuse = Point()
                points.forEachIndexed { index, p ->
                    projection.toPixels(GeoPoint(p.lat, p.lon), reuse)
                    if (index == 0) path.moveTo(reuse.x.toFloat(), reuse.y.toFloat())
                    else path.lineTo(reuse.x.toFloat(), reuse.y.toFloat())
                }
                canvas.drawPath(path, routePaint)
            }

            val reuse = Point()
            route?.points?.firstOrNull()?.let {
                projection.toPixels(GeoPoint(it.lat, it.lon), reuse)
                canvas.drawCircle(reuse.x.toFloat(), reuse.y.toFloat(), 7f, dotPaint)
            }
            route?.points?.lastOrNull()?.let {
                projection.toPixels(GeoPoint(it.lat, it.lon), reuse)
                canvas.drawCircle(reuse.x.toFloat(), reuse.y.toFloat(), 7f, dotPaint)
            }
            current?.let {
                projection.toPixels(GeoPoint(it.lat, it.lon), reuse)
                drawPositionArrow(canvas, reuse.x.toFloat(), reuse.y.toFloat(), it.heading, scale = 1.6f, ink = inkColor)
            }
        }
    }

    private companion object {
        const val TAG = "OledRender"

        /** The position arrow (see [PositionArrow]) on a background-coloured halo. */
        fun drawPositionArrow(canvas: Canvas, x: Float, y: Float, heading: Float, scale: Float, ink: Int) {
            val background = if (ink == Color.WHITE) Color.BLACK else Color.WHITE
            val paint = Paint().apply { isAntiAlias = true; style = Paint.Style.FILL }
            fun path(polygon: Pair<FloatArray, FloatArray>) = Path().apply {
                val (xs, ys) = polygon
                moveTo(xs[0], ys[0])
                for (i in 1 until xs.size) lineTo(xs[i], ys[i])
                close()
            }
            paint.color = background
            canvas.drawPath(path(PositionArrow.polygon(x, y, heading, scale * PositionArrow.HALO_SCALE)), paint)
            paint.color = ink
            canvas.drawPath(path(PositionArrow.polygon(x, y, heading, scale)), paint)
        }
        const val TILE_WAIT_MS = 1500L
    }
}
