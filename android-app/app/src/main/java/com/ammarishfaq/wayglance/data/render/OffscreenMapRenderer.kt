package com.ammarishfaq.wayglance.data.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Point
import android.graphics.PointF
import com.ammarishfaq.wayglance.core.common.Constants
import com.ammarishfaq.wayglance.data.local.TileSourceFactory
import com.ammarishfaq.wayglance.domain.model.AppSettings
import com.ammarishfaq.wayglance.domain.model.Route
import com.ammarishfaq.wayglance.domain.nav.NavPosition
import com.ammarishfaq.wayglance.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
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

    suspend fun render(route: Route?, current: NavPosition?): Bitmap? = mutex.withLock {
        val settings = settingsRepository.current()
        withContext(Dispatchers.Main) {
            try {
                renderMapView(route, current, settings)
            } catch (t: Throwable) {
                synthetic(route, current, settings)
            }
        }
    }

    fun release() {
        mapView?.let { runCatching { it.onDetach() } }
        mapView = null
        navOverlay = null
        tileKey = null
    }

    private fun renderMapView(route: Route?, current: NavPosition?, settings: AppSettings): Bitmap {
        val width = Constants.SNAPSHOT_WIDTH
        val height = Constants.SNAPSHOT_HEIGHT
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

        val center = when {
            current != null -> GeoPoint(current.lat, current.lon)
            route?.points?.isNotEmpty() == true -> {
                val mid = route.points[route.points.size / 2]
                GeoPoint(mid.lat, mid.lon)
            }
            else -> GeoPoint(31.5204, 74.3587)
        }
        val zoom = when {
            current != null -> 16.5
            route != null -> 13.5
            else -> 15.0
        }
        view.controller.setZoom(zoom)
        view.controller.setCenter(center)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(if (settings.invertDither) Color.BLACK else Color.WHITE)
        view.draw(Canvas(bitmap))
        return bitmap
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
        val centerLat = current?.lat ?: points.getOrNull(points.size / 2)?.lat ?: 31.5204
        val centerLon = current?.lon ?: points.getOrNull(points.size / 2)?.lon ?: 74.3587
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
        current?.let { canvas.drawCircle(screen(it.lat, it.lon).x, screen(it.lat, it.lon).y, 4f, dot) }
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
            strokeWidth = 3.5f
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
                canvas.drawCircle(reuse.x.toFloat(), reuse.y.toFloat(), 4f, dotPaint)
            }
            route?.points?.lastOrNull()?.let {
                projection.toPixels(GeoPoint(it.lat, it.lon), reuse)
                canvas.drawCircle(reuse.x.toFloat(), reuse.y.toFloat(), 4f, dotPaint)
            }
            current?.let {
                projection.toPixels(GeoPoint(it.lat, it.lon), reuse)
                canvas.drawCircle(reuse.x.toFloat(), reuse.y.toFloat(), 4f, dotPaint)
            }
        }
    }
}
