package com.ammarishfaq.wayglance.data.location

import com.ammarishfaq.wayglance.data.location.DeviceLocation.Companion.GPS_PRIORITY_MS
import com.ammarishfaq.wayglance.data.location.DeviceLocation.Companion.acceptFix
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceLocationTest {

    @Test
    fun gpsFixIsAlwaysAccepted() {
        assertTrue(acceptFix(isGps = true, nowMs = 1_000, lastGpsAtMs = 1_000))
    }

    @Test
    fun networkFixIsUsedBeforeGpsHasAFix() {
        assertTrue(acceptFix(isGps = false, nowMs = 5_000, lastGpsAtMs = Long.MIN_VALUE / 2))
    }

    @Test
    fun networkFixIsIgnoredWhileGpsIsFresh() {
        assertFalse(acceptFix(isGps = false, nowMs = 50_000, lastGpsAtMs = 50_000 - GPS_PRIORITY_MS + 1))
    }

    @Test
    fun networkFixIsUsedAgainOnceGpsGoesQuiet() {
        assertTrue(acceptFix(isGps = false, nowMs = 50_000, lastGpsAtMs = 50_000 - GPS_PRIORITY_MS - 1))
    }
}
