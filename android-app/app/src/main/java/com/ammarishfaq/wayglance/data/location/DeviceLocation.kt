package com.ammarishfaq.wayglance.data.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.location.LocationRequestCompat

/**
 * Location updates from the platform [LocationManager], with no Google Play Services dependency,
 * so the app also works on phones without Google services (and can be built for F-Droid).
 *
 * GPS is the main source. The network provider, when the phone has one, only fills in until GPS
 * has a fix (quick first position indoors or on a cold start); once GPS is fresh, network fixes
 * are ignored so they can't pull the position or heading around.
 */
class DeviceLocation(context: Context) {

    private val appContext = context.applicationContext
    private val manager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val listeners = mutableListOf<LocationListenerCompat>()
    private var lastGpsAtMs = Long.MIN_VALUE / 2

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Starts updates every [intervalMs] on the main thread. Returns false when location permission
     * is missing. A recent last-known position is delivered first so the map can centre at once.
     */
    fun start(intervalMs: Long, onLocation: (Location) -> Unit): Boolean {
        stop()
        if (!hasPermission()) return false
        val deliver = { location: Location ->
            val now = SystemClock.elapsedRealtime()
            val isGps = location.provider == LocationManager.GPS_PROVIDER
            if (isGps) lastGpsAtMs = now
            if (acceptFix(isGps, now, lastGpsAtMs)) onLocation(location)
        }
        try {
            lastKnown()?.let(onLocation)
            val request = LocationRequestCompat.Builder(intervalMs)
                .setQuality(LocationRequestCompat.QUALITY_HIGH_ACCURACY)
                .setMinUpdateIntervalMillis(intervalMs.coerceAtMost(1000L))
                .build()
            for (provider in PROVIDERS) {
                if (!manager.allProviders.contains(provider)) continue
                val listener = LocationListenerCompat { deliver(it) }
                LocationManagerCompat.requestLocationUpdates(
                    manager, provider, request, listener, Looper.getMainLooper()
                )
                listeners += listener
            }
        } catch (e: SecurityException) {
            stop()
            return false
        }
        return listeners.isNotEmpty()
    }

    fun stop() {
        listeners.forEach { runCatching { LocationManagerCompat.removeUpdates(manager, it) } }
        listeners.clear()
    }

    private fun lastKnown(): Location? {
        val now = SystemClock.elapsedRealtimeNanos()
        return PROVIDERS
            .filter { manager.allProviders.contains(it) }
            .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .filter { now - it.elapsedRealtimeNanos < MAX_LAST_KNOWN_AGE_NANOS }
            .maxByOrNull { it.elapsedRealtimeNanos }
    }

    companion object {
        private val PROVIDERS = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        private const val MAX_LAST_KNOWN_AGE_NANOS = 2L * 60 * 1_000_000_000

        /** How long a GPS fix keeps network fixes out. */
        const val GPS_PRIORITY_MS = 10_000L

        /** GPS fixes always pass; network fixes only while GPS has been silent for [GPS_PRIORITY_MS]. */
        fun acceptFix(isGps: Boolean, nowMs: Long, lastGpsAtMs: Long): Boolean =
            isGps || nowMs - lastGpsAtMs > GPS_PRIORITY_MS
    }
}
