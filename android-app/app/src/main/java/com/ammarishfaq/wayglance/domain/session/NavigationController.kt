package com.ammarishfaq.wayglance.domain.session

import com.ammarishfaq.wayglance.domain.model.Place
import com.ammarishfaq.wayglance.domain.model.Route
import com.ammarishfaq.wayglance.domain.nav.NavInfo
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

    /**
     * The map view the user is looking at, translated into what the OLED should show: the centre of
     * the on-screen 2:1 frame and the zoom at which the frame's content fills 128x64 exactly.
     */
    private val _viewport = MutableStateFlow<CaptureViewport?>(null)
    val viewport: StateFlow<CaptureViewport?> = _viewport.asStateFlow()

    fun setViewport(viewport: CaptureViewport?) {
        _viewport.value = viewport
    }

    /** Live turn-by-turn state for the current route and position. */
    private val _navInfo = MutableStateFlow<NavInfo?>(null)
    val navInfo: StateFlow<NavInfo?> = _navInfo.asStateFlow()

    /** True while the user is actually navigating (camera follows, banner shows). */
    private val _navigating = MutableStateFlow(false)
    val navigating: StateFlow<Boolean> = _navigating.asStateFlow()

    /** True while a new route is being fetched after leaving the old one. */
    private val _rerouting = MutableStateFlow(false)
    val rerouting: StateFlow<Boolean> = _rerouting.asStateFlow()

    /** Set when navigation ended by reaching the destination; cleared when navigation starts. */
    private val _arrived = MutableStateFlow(false)
    val arrived: StateFlow<Boolean> = _arrived.asStateFlow()

    fun setNavInfo(info: NavInfo?) {
        _navInfo.value = info
    }

    fun setNavigating(navigating: Boolean) {
        if (navigating) _arrived.value = false
        _navigating.value = navigating
    }

    fun setRerouting(rerouting: Boolean) {
        _rerouting.value = rerouting
    }

    fun markArrived() {
        _navigating.value = false
        _arrived.value = true
    }

    fun clearArrived() {
        _arrived.value = false
    }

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
