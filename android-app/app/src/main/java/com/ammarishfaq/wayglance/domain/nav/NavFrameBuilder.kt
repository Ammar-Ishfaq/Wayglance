package com.ammarishfaq.wayglance.domain.nav

import com.ammarishfaq.wayglance.domain.model.Route
import com.ammarishfaq.wayglance.domain.model.RoutePoint
import com.ammarishfaq.wayglance.domain.model.RouteStep
import com.google.gson.JsonObject
import javax.inject.Inject
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class NavPosition(
    val lat: Double,
    val lon: Double,
    val speedKmh: Double,
    val heading: Float
)

data class NavInfo(
    val road: String,
    val turn: String,
    val distM: Double,
    val distText: String,
    val instruction: String,
    val nextRoad: String,
    val remainingM: Double,
    val etaMin: Int,
    val progress: Double
)

/**
 * Turns a [Route] plus the current position into the `nav` JSON the firmware renders as its
 * text fallback, and into the fields the app itself shows (instruction / distance / ETA).
 *
 * OSRM does not return human-readable instructions, so the text is generated from the
 * maneuver type + modifier + road name.
 */
class NavFrameBuilder @Inject constructor() {

    fun compute(route: Route, position: NavPosition?): NavInfo? {
        if (route.points.isEmpty()) return null

        val cumulative = DoubleArray(route.points.size)
        var acc = 0.0
        for (i in route.points.indices) {
            if (i > 0) acc += haversine(route.points[i - 1], route.points[i])
            cumulative[i] = acc
        }
        val total = if (acc > 0) acc else route.distance

        var nearestIdx = 0
        if (position != null) {
            var nearest = Double.MAX_VALUE
            for (i in route.points.indices) {
                val d = haversine(position.lat, position.lon, route.points[i].lat, route.points[i].lon)
                if (d < nearest) {
                    nearest = d
                    nearestIdx = i
                }
            }
        }
        val traveled = cumulative[nearestIdx]

        val stepEnd = DoubleArray(route.steps.size)
        var stepAcc = 0.0
        for (i in route.steps.indices) {
            stepAcc += route.steps[i].distance
            stepEnd[i] = stepAcc
        }
        val stepScale = if (stepAcc > 0) total / stepAcc else 1.0
        for (i in stepEnd.indices) stepEnd[i] *= stepScale

        var nextIdx = route.steps.indices.firstOrNull { stepEnd[it] > traveled + 1.0 } ?: -1
        if (nextIdx == -1) nextIdx = route.steps.lastIndex
        val step = route.steps.getOrNull(nextIdx)
        val distToNext = if (step != null) (stepEnd[nextIdx] - traveled).coerceAtLeast(0.0) else 0.0

        val road = step?.name?.takeIf { it.isNotBlank() } ?: "the road"
        val nextRoad = route.steps.getOrNull(nextIdx + 1)?.name ?: ""
        val remaining = (total - traveled).coerceAtLeast(0.0)
        val etaMin = if (total > 0) ((route.duration / 60.0) * (remaining / total)).roundToInt() else 0

        return NavInfo(
            road = road,
            turn = turnOf(step),
            distM = distToNext,
            distText = formatDistance(distToNext),
            instruction = instructionOf(step, road, nextRoad),
            nextRoad = nextRoad,
            remainingM = remaining,
            etaMin = etaMin,
            progress = if (total > 0) (traveled / total).coerceIn(0.0, 1.0) else 0.0
        )
    }

    fun toJson(info: NavInfo, position: NavPosition?): String {
        val json = JsonObject()
        json.addProperty("type", "nav")
        json.addProperty("road", info.road)
        json.addProperty("turn", info.turn)
        json.addProperty("dist_m", info.distM.roundToInt())
        json.addProperty("dist_text", info.distText)
        json.addProperty("speed_kmh", position?.speedKmh ?: 0.0)
        json.addProperty("heading", (position?.heading ?: 0f).roundToInt())
        json.addProperty("eta_min", info.etaMin)
        json.addProperty("next_road", info.nextRoad)
        json.addProperty("instruction", info.instruction)
        json.addProperty("compass", compassOf(position?.heading ?: 0f))
        json.addProperty("ts", System.currentTimeMillis() / 1000)
        return json.toString()
    }

    private fun turnOf(step: RouteStep?): String {
        if (step == null) return "none"
        val type = step.maneuver.lowercase()
        val modifier = step.maneuverModifier.lowercase()
        return when {
            type.contains("arrive") -> "arrive"
            type.contains("depart") -> "straight"
            type.contains("roundabout") || type.contains("rotary") -> "exit"
            modifier.contains("uturn") || modifier.contains("u-turn") -> "uturn"
            modifier.contains("slight left") -> "slight_left"
            modifier.contains("slight right") -> "slight_right"
            modifier.contains("sharp left") || modifier.contains("left") -> "left"
            modifier.contains("sharp right") || modifier.contains("right") -> "right"
            modifier.contains("straight") -> "straight"
            else -> "none"
        }
    }

    private fun instructionOf(step: RouteStep?, road: String, nextRoad: String): String {
        if (step == null) return "Continue on $road"
        val type = step.maneuver.lowercase()
        val modifier = step.maneuverModifier.lowercase()
        val target = (nextRoad.takeIf { it.isNotBlank() } ?: road)
        return when {
            type.contains("arrive") -> "Arrive at your destination"
            type.contains("depart") -> "Head out on $road"
            type.contains("roundabout") || type.contains("rotary") -> "Take the roundabout onto $target"
            modifier.contains("uturn") || modifier.contains("u-turn") -> "Make a U-turn onto $target"
            modifier.contains("slight left") -> "Slight left onto $target"
            modifier.contains("slight right") -> "Slight right onto $target"
            modifier.contains("sharp left") -> "Sharp left onto $target"
            modifier.contains("sharp right") -> "Sharp right onto $target"
            modifier.contains("left") -> "Turn left onto $target"
            modifier.contains("right") -> "Turn right onto $target"
            modifier.contains("straight") -> "Continue straight on $target"
            else -> "Continue on $target"
        }
    }

    private fun formatDistance(meters: Double): String =
        if (meters < 1000) "${meters.roundToInt()} m" else String.format("%.1f km", meters / 1000.0)

    private fun compassOf(heading: Float): String {
        val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val idx = (((heading % 360) + 360) % 360 / 45f).roundToInt() % 8
        return dirs[idx]
    }

    private fun haversine(a: RoutePoint, b: RoutePoint): Double =
        haversine(a.lat, a.lon, b.lat, b.lon)

    private fun haversine(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val h = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * kotlin.math.asin(sqrt(h))
    }
}
