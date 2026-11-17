package com.ammarishfaq.wayglance.domain.usecase

import com.ammarishfaq.wayglance.domain.model.Route
import com.ammarishfaq.wayglance.domain.repository.RouteRepository
import javax.inject.Inject

class GetRouteUseCase @Inject constructor(private val repo: RouteRepository) {
    suspend operator fun invoke(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double): Route? {
        return repo.getRoute(fromLat, fromLon, toLat, toLon)
    }
}

class SearchPlacesUseCase @Inject constructor(private val repo: RouteRepository) {
    suspend operator fun invoke(query: String) = repo.searchPlaces(query)
}

class ReverseGeocodeUseCase @Inject constructor(private val repo: RouteRepository) {
    suspend operator fun invoke(lat: Double, lon: Double) = repo.reverseGeocode(lat, lon)
}
