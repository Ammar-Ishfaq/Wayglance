package com.ammarishfaq.wayglance.data.remote.api

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class OsmApi {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    fun search(query: String): String {
        val url = "https://nominatim.openstreetmap.org/search?q=${java.net.URLEncoder.encode(query, "UTF-8")}&format=json&limit=5"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Wayglance/1.0")
            .build()
        val response = client.newCall(request).execute()
        return response.body?.string() ?: "[]"
    }

    fun route(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double): String {
        val url = "https://router.project-osrm.org/route/v1/driving/$fromLon,$fromLat;$toLon,$toLat?overview=full&geometries=geojson&steps=true"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Wayglance/1.0")
            .build()
        val response = client.newCall(request).execute()
        return response.body?.string() ?: "{}"
    }
}
