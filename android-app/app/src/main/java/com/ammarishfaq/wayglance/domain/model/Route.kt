package com.ammarishfaq.wayglance.domain.model

data class RoutePoint(
    val lat: Double,
    val lon: Double
)

data class RouteStep(
    val instruction: String,
    val distance: Double,
    val duration: Double,
    val name: String,
    val maneuver: String,
    val maneuverModifier: String
)

data class Route(
    val points: List<RoutePoint>,
    val distance: Double,
    val duration: Double,
    val steps: List<RouteStep>
)

data class Place(
    val displayName: String,
    val lat: Double,
    val lon: Double
)
