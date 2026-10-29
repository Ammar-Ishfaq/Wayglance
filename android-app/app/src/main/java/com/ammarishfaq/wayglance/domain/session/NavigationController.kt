package com.ammarishfaq.wayglance.domain.session

import com.ammarishfaq.wayglance.domain.model.Place
import com.ammarishfaq.wayglance.domain.model.Route
import com.ammarishfaq.wayglance.domain.nav.NavPosition
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single source of truth shared between the UI (which plans the route) and the foreground
 * service (which renders and sends to the device).
 */
@Singleton
class NavigationController @Inject constructor() {

    private val _route = MutableStateFlow<Route?>(null)
    val route: StateFlow<Route?> = _route.asStateFlow()

    private val _start = MutableStateFlow<Place?>(null)
    val start: StateFlow<Place?> = _start.asStateFlow()

    private val _end = MutableStateFlow<Place?>(null)
    val end: StateFlow<Place?> = _end.asStateFlow()

    private val _currentLocation = MutableStateFlow<NavPosition?>(null)
    val currentLocation: StateFlow<NavPosition?> = _currentLocation.asStateFlow()

    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active.asStateFlow()

    private val _statusText = MutableStateFlow("")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    fun setRoute(route: Route?, start: Place?, end: Place?) {
        _route.value = route
        _start.value = start
        _end.value = end
    }

    fun updateLocation(position: NavPosition) {
        _currentLocation.value = position
    }

    fun setActive(active: Boolean) {
        _active.value = active
    }

    fun setStatus(text: String) {
        _statusText.value = text
    }
}
