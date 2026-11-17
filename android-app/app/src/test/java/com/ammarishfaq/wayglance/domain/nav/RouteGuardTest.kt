package com.ammarishfaq.wayglance.domain.nav

import com.ammarishfaq.wayglance.domain.model.RoutePoint
import com.ammarishfaq.wayglance.domain.nav.RouteGuard.Verdict
import org.junit.Assert.assertEquals
import org.junit.Test

class RouteGuardTest {

    // A straight 1 km road running east along latitude 31.5 (Lahore), sparse vertices on purpose:
    // the check must measure to the line, not to the nearest vertex.
    private val route = listOf(RoutePoint(31.5, 74.30), RoutePoint(31.5, 74.3105))

    /** About 1 m of latitude. */
    private val metreLat = 1.0 / 111_320.0

    private fun at(lon: Double, metresNorth: Double = 0.0) =
        NavPosition(31.5 + metresNorth * metreLat, lon, speedKmh = 20.0, heading = 90f)

    @Test
    fun `on the line between distant vertices is on route`() {
        val guard = RouteGuard()
        assertEquals(Verdict.ON_ROUTE, guard.check(route, at(74.305, metresNorth = 10.0), 0))
    }

    @Test
    fun `off route only after staying away long enough`() {
        val guard = RouteGuard(offRouteM = 40.0, offRouteForMs = 6_000)
        val away = at(74.305, metresNorth = 80.0)
        assertEquals(Verdict.ON_ROUTE, guard.check(route, away, 0))
        assertEquals(Verdict.ON_ROUTE, guard.check(route, away, 3_000))
        assertEquals(Verdict.OFF_ROUTE, guard.check(route, away, 6_000))
    }

    @Test
    fun `coming back resets the off-route streak`() {
        val guard = RouteGuard(offRouteM = 40.0, offRouteForMs = 6_000)
        guard.check(route, at(74.305, metresNorth = 80.0), 0)
        guard.check(route, at(74.306), 4_000)
        assertEquals(Verdict.ON_ROUTE, guard.check(route, at(74.307, metresNorth = 80.0), 8_000))
        assertEquals(Verdict.OFF_ROUTE, guard.check(route, at(74.307, metresNorth = 80.0), 14_000))
    }

    @Test
    fun `near the last point is arrival`() {
        val guard = RouteGuard(arriveWithinM = 25.0)
        assertEquals(Verdict.ARRIVED, guard.check(route, at(74.3104, metresNorth = 5.0), 0))
        assertEquals(Verdict.ON_ROUTE, guard.check(route, at(74.309), 0))
    }
}
