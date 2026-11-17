package com.ammarishfaq.wayglance.domain.repository

import com.ammarishfaq.wayglance.domain.model.Place
import com.ammarishfaq.wayglance.domain.model.Route

interface RouteRepository {
    suspend fun searchPlaces(query: String): List<Place>
    suspend fun reverseGeocode(lat: Double, lon: Double): String?
    suspend fun getRoute(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double): Route?
}
