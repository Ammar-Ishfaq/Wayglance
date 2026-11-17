package com.ammarishfaq.wayglance.data.remote.api

import com.ammarishfaq.wayglance.domain.repository.SettingsRepository
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Talks to OSM-based geocoding (Nominatim-compatible) and routing (OSRM-compatible) servers.
 * Base URLs come from settings so a self-hosted or licensed provider can be configured.
 */
class OsmApi(private val settingsRepository: SettingsRepository) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun search(query: String): String {
        val settings = settingsRepository.current()
        val base = settings.geocodeBaseUrl.trimEnd('/')
        val url = "$base/search?q=${URLEncoder.encode(query, "UTF-8")}&format=json&limit=5"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", settings.userAgent)
            .build()
        val response = client.newCall(request).execute()
        return response.body?.string() ?: "[]"
    }

    /** Nearest named place for a point (Nominatim /reverse). */
    suspend fun reverse(lat: Double, lon: Double): String {
        val settings = settingsRepository.current()
        val base = settings.geocodeBaseUrl.trimEnd('/')
        val url = "$base/reverse?lat=$lat&lon=$lon&format=json&zoom=18"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", settings.userAgent)
            .build()
        val response = client.newCall(request).execute()
        return response.body?.string() ?: "{}"
    }

    suspend fun route(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double): String {
        val settings = settingsRepository.current()
        val base = settings.routeBaseUrl.trimEnd('/')
        val url = "$base/route/v1/driving/$fromLon,$fromLat;$toLon,$toLat?overview=full&geometries=geojson&steps=true"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", settings.userAgent)
            .build()
        val response = client.newCall(request).execute()
        return response.body?.string() ?: "{}"
    }
}
