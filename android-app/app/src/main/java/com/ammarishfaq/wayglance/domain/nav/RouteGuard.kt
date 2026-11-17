package com.ammarishfaq.wayglance.domain.nav

import com.ammarishfaq.wayglance.domain.model.RoutePoint
import kotlin.math.cos
import kotlin.math.hypot

/**
 * Watches position fixes against the active route and says when to reroute or stop.
 *
 * - **Off route:** further than [offRouteM] from the route line for at least [offRouteForMs].
 *   The delay rides out GPS jumps and the moment of passing a junction.
 * - **Arrived:** within [arriveWithinM] of the route's last point.
 *
 * Distances use a flat local projection around the position, which is accurate to well under a
 * metre at the scale of a few hundred metres.
 */
class RouteGuard(
    private val offRouteM: Double = 40.0,
    private val offRouteForMs: Long = 6_000,
    private val arriveWithinM: Double = 25.0
) {
    enum class Verdict { ON_ROUTE, OFF_ROUTE, ARRIVED }

    private var offSince: Long? = null

    /** Forget any off-route streak, e.g. after a new route or when navigation restarts. */
    fun reset() {
        offSince = null
    }

    fun check(points: List<RoutePoint>, position: NavPosition, nowMs: Long): Verdict {
        val end = points.lastOrNull() ?: return Verdict.ON_ROUTE
        val project = LocalProjection(position.lat, position.lon)
        val (ex, ey) = project(end)
        if (hypot(ex, ey) <= arriveWithinM) return Verdict.ARRIVED

        if (distanceToLine(points, project) <= offRouteM) {
            offSince = null
            return Verdict.ON_ROUTE
        }
        val since = offSince ?: nowMs.also { offSince = it }
        return if (nowMs - since >= offRouteForMs) Verdict.OFF_ROUTE else Verdict.ON_ROUTE
    }

    /** Shortest distance in metres from the projection origin (the position) to the polyline. */
    private fun distanceToLine(points: List<RoutePoint>, project: LocalProjection): Double {
        if (points.size == 1) return project(points[0]).let { hypot(it.first, it.second) }
        var best = Double.MAX_VALUE
        var (ax, ay) = project(points[0])
        for (i in 1 until points.size) {
            val (bx, by) = project(points[i])
            best = minOf(best, distanceToSegment(ax, ay, bx, by))
            ax = bx
            ay = by
        }
        return best
    }

    /** Distance from the origin to segment AB. */
    private fun distanceToSegment(ax: Double, ay: Double, bx: Double, by: Double): Double {
        val dx = bx - ax
        val dy = by - ay
        val lengthSq = dx * dx + dy * dy
        val t = if (lengthSq == 0.0) 0.0 else (-(ax * dx + ay * dy) / lengthSq).coerceIn(0.0, 1.0)
        return hypot(ax + t * dx, ay + t * dy)
    }

    /** Metres east/north of an origin. */
    private class LocalProjection(private val lat0: Double, private val lon0: Double) {
        private val metresPerDegLat = 111_320.0
        private val metresPerDegLon = 111_320.0 * cos(Math.toRadians(lat0))
        operator fun invoke(p: RoutePoint): Pair<Double, Double> =
            (p.lon - lon0) * metresPerDegLon to (p.lat - lat0) * metresPerDegLat
    }
}
