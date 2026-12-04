package com.ammarishfaq.wayglance.ui.screens.preview

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ammarishfaq.wayglance.domain.model.Place
import com.ammarishfaq.wayglance.domain.model.Route
import com.ammarishfaq.wayglance.domain.nav.NavFrameBuilder
import com.ammarishfaq.wayglance.domain.nav.NavInfo
import com.ammarishfaq.wayglance.domain.nav.NavPosition
import com.ammarishfaq.wayglance.domain.session.CaptureViewport
import com.ammarishfaq.wayglance.domain.session.NavigationController
import com.ammarishfaq.wayglance.domain.usecase.GetRouteUseCase
import com.ammarishfaq.wayglance.domain.usecase.ReverseGeocodeUseCase
import com.ammarishfaq.wayglance.domain.usecase.SearchPlacesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MapViewModel @Inject constructor(
    private val getRoute: GetRouteUseCase,
    private val searchPlaces: SearchPlacesUseCase,
    private val reverseGeocode: ReverseGeocodeUseCase,
    private val navFrameBuilder: NavFrameBuilder,
    private val controller: NavigationController
) : ViewModel() {

    var start by mutableStateOf<Place?>(null)
        private set
    var end by mutableStateOf<Place?>(null)
        private set
    var route by mutableStateOf<Route?>(null)
        private set
    var results by mutableStateOf<List<Place>>(emptyList())
        private set
    var searching by mutableStateOf(false)
        private set
    var routing by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var currentLat by mutableStateOf<Double?>(null)
        private set
    var currentLon by mutableStateOf<Double?>(null)
        private set
    var speedKmh by mutableStateOf(0.0)
        private set

    val active: StateFlow<Boolean> = controller.active
    val status: StateFlow<String> = controller.statusText
    val navInfo: StateFlow<NavInfo?> = controller.navInfo
    val navigating: StateFlow<Boolean> = controller.navigating
    val rerouting: StateFlow<Boolean> = controller.rerouting
    val arrived: StateFlow<Boolean> = controller.arrived

    init {
        // The service replaces the route when rerouting; follow it so the map line updates.
        viewModelScope.launch {
            controller.route.collect { if (it != null && it !== route) route = it }
        }
    }

    fun acknowledgeArrival() = controller.clearArrived()

    fun onLocation(lat: Double, lon: Double, speedKmh: Double, heading: Float) {
        currentLat = lat
        currentLon = lon
        this.speedKmh = speedKmh
        val position = NavPosition(lat, lon, speedKmh, heading)
        controller.updateLocation(position)
        route?.let { controller.setNavInfo(navFrameBuilder.compute(it, position)) }
    }

    fun setNavigating(navigating: Boolean) {
        controller.setNavigating(navigating)
    }

    /** Publishes what the OLED should show, derived from the on-screen map. */
    fun updateViewport(lonPerScreenPx: Double, frameWidthPx: Int, panelWidth: Int, lat: Double, lon: Double) {
        CaptureViewport.fromMap(
            lonPerScreenPx = lonPerScreenPx,
            frameWidthPx = frameWidthPx,
            panelWidth = panelWidth,
            centerLat = lat,
            centerLon = lon
        )?.let { controller.setViewport(it) }
    }

    private var searchJob: Job? = null

    /**
     * Debounced so typing doesn't fire a request per keystroke. The public Nominatim server allows
     * at most one request per second, and only the last query matters anyway.
     */
    fun search(query: String) {
        searchJob?.cancel()
        if (query.length < 3) {
            results = emptyList()
            searching = false
            return
        }
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            searching = true
            results = runCatching { searchPlaces(query) }.getOrDefault(emptyList())
            searching = false
        }
    }

    fun chooseStart(place: Place) {
        start = place
        recompute()
    }

    fun chooseEnd(place: Place) {
        end = place
        recompute()
    }

    /**
     * Uses a point picked on the map. Routing starts straight away with the coordinates; the
     * place name follows once the geocoder answers.
     */
    fun choosePoint(asStart: Boolean, lat: Double, lon: Double) {
        val pin = Place("Dropped pin · ${"%.5f".format(lat)}, ${"%.5f".format(lon)}", lat, lon)
        if (asStart) chooseStart(pin) else chooseEnd(pin)
        viewModelScope.launch {
            val name = runCatching { reverseGeocode(lat, lon) }.getOrNull() ?: return@launch
            val named = pin.copy(displayName = name)
            // Only rename if the user hasn't picked something else meanwhile.
            if (asStart && start === pin) start = named
            if (!asStart && end === pin) end = named
        }
    }

    fun clearEnd() {
        end = null
        route = null
        error = null
        controller.setRoute(null, start, null)
        controller.setNavInfo(null)
    }

    fun useMyLocationAsStart() {
        start = null
        recompute()
    }

    fun recompute() {
        val from = startPoint() ?: return
        val to = end ?: return
        viewModelScope.launch {
            routing = true
            error = null
            val result = runCatching { getRoute(from.first, from.second, to.lat, to.lon) }.getOrNull()
            route = result
            if (result == null) error = "Could not calculate a route"
            controller.setRoute(result, start, to)
            controller.setNavInfo(result?.let { computed -> currentPosition()?.let { navFrameBuilder.compute(computed, it) } })
            routing = false
        }
    }

    private fun currentPosition(): NavPosition? =
        currentLat?.let { lat -> currentLon?.let { lon -> NavPosition(lat, lon, 0.0, 0f) } }

    private fun startPoint(): Pair<Double, Double>? =
        start?.let { it.lat to it.lon } ?: currentLat?.let { lat -> currentLon?.let { lon -> lat to lon } }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 400L
    }
}
