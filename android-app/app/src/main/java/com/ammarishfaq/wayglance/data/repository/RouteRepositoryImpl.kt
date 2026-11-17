package com.ammarishfaq.wayglance.data.repository

import com.ammarishfaq.wayglance.data.remote.api.OsmApi
import com.ammarishfaq.wayglance.domain.model.Place
import com.ammarishfaq.wayglance.domain.model.Route
import com.ammarishfaq.wayglance.domain.model.RoutePoint
import com.ammarishfaq.wayglance.domain.model.RouteStep
import com.ammarishfaq.wayglance.domain.repository.RouteRepository
import android.util.Log
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RouteRepositoryImpl(private val api: OsmApi) : RouteRepository {
    override suspend fun searchPlaces(query: String): List<Place> = withContext(Dispatchers.IO) {
        try {
            val json = api.search(query)
            val arr = JsonParser.parseString(json).asJsonArray
            arr.map { elem ->
                val obj = elem.asJsonObject
                Place(
                    displayName = obj.get("display_name").asString,
                    lat = obj.get("lat").asDouble,
                    lon = obj.get("lon").asDouble
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "place search failed", e)
            emptyList()
        }
    }

    override suspend fun reverseGeocode(lat: Double, lon: Double): String? = withContext(Dispatchers.IO) {
        try {
            val root = JsonParser.parseString(api.reverse(lat, lon)).asJsonObject
            root.get("display_name")?.asString
        } catch (e: Exception) {
            Log.w(TAG, "reverse geocode failed", e)
            null
        }
    }

    override suspend fun getRoute(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double): Route? = withContext(Dispatchers.IO) {
        try {
            val json = api.route(fromLat, fromLon, toLat, toLon)
            val root = JsonParser.parseString(json).asJsonObject
            val code = root.get("code")?.asString
            if (code != "Ok") {
                Log.w(TAG, "routing server answered code=$code message=${root.get("message")?.asString}")
                return@withContext null
            }
            val routes = root.getAsJsonArray("routes")
            val route = routes[0].asJsonObject
            val geometry = route.getAsJsonObject("geometry")
            val coords = geometry.getAsJsonArray("coordinates")
            val points = coords.map { c ->
                val arr = c.asJsonArray
                RoutePoint(lat = arr[1].asDouble, lon = arr[0].asDouble)
            }
            val legs = route.getAsJsonArray("legs")
            val steps = mutableListOf<RouteStep>()
            if (legs.size() > 0) {
                val leg = legs[0].asJsonObject
                val stepsArr = leg.getAsJsonArray("steps")
                stepsArr.forEach { s ->
                    val step = s.asJsonObject
                    val maneuver = step.getAsJsonObject("maneuver")
                    steps.add(
                        RouteStep(
                            instruction = maneuver.get("instruction")?.asString ?: "",
                            distance = step.get("distance").asDouble,
                            duration = step.get("duration").asDouble,
                            name = step.get("name")?.asString ?: "",
                            maneuver = maneuver.get("type")?.asString ?: "",
                            maneuverModifier = maneuver.get("modifier")?.asString ?: ""
                        )
                    )
                }
            }
            Route(
                points = points,
                distance = route.get("distance").asDouble,
                duration = route.get("duration").asDouble,
                steps = steps
            )
        } catch (e: Exception) {
            Log.w(TAG, "route request failed", e)
            null
        }
    }

    private companion object {
        const val TAG = "Routing"
    }
}
