package com.ammarishfaq.wayglance.ui.screens.oled

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ammarishfaq.wayglance.data.remote.ws.ConnectionState
import com.ammarishfaq.wayglance.data.remote.ws.DeviceSocket
import com.ammarishfaq.wayglance.data.render.OledFrameProducer
import com.ammarishfaq.wayglance.data.render.OffscreenMapRenderer
import com.ammarishfaq.wayglance.domain.repository.SettingsRepository
import com.ammarishfaq.wayglance.domain.session.NavigationController
import com.ammarishfaq.wayglance.domain.session.OledFrame
import com.ammarishfaq.wayglance.domain.session.OledPreviewStore
import android.graphics.ColorFilter
import android.graphics.Rect
import org.osmdroid.views.MapView
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OledViewModel @Inject constructor(
    private val previewStore: OledPreviewStore,
    private val renderer: OffscreenMapRenderer,
    private val frameProducer: OledFrameProducer,
    private val settingsRepository: SettingsRepository,
    private val controller: NavigationController,
    socket: DeviceSocket
) : ViewModel() {

    val frame: StateFlow<OledFrame?> = previewStore.frame
    val instruction: StateFlow<String> = previewStore.instruction
    val updatedAt: StateFlow<Long> = previewStore.updatedAt
    val connection: StateFlow<ConnectionState> = socket.state

    private val _rendering = MutableStateFlow(false)
    val rendering: StateFlow<Boolean> = _rendering.asStateFlow()

    private var renderJob: Job? = null

    init {
        // Re-render whenever anything that changes the frame changes, including panning or zooming
        // the map, so the preview stays right even with no device connected (the service only
        // renders while it is sending). Bursts of camera moves settle into one render.
        viewModelScope.launch {
            combine(
                settingsRepository.settings,
                controller.route,
                controller.currentLocation,
                controller.viewport,
                controller.navigating
            ) { _, _, _, _, _ -> Unit }
                .collectLatest {
                    delay(PREVIEW_SETTLE_MS)
                    renderPreview()
                }
        }
    }

    /** Map screen hands over its live MapView so the OLED frame is a crop of the same map. */
    fun attachLiveMap(view: MapView, boxProvider: () -> Rect?, tilesFilter: () -> ColorFilter?) =
        renderer.attachLive(view, boxProvider, tilesFilter)

    fun detachLiveMap(view: MapView) = renderer.detachLive(view)

    /** Renders locally (without a device) so the preview works even when not connected. */
    fun renderPreview() {
        // The newest request wins: a render for a view that has since moved is dropped.
        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            val self = coroutineContext[Job]
            _rendering.value = true
            try {
                val frame = frameProducer.produce(
                    settingsRepository.current(),
                    controller.route.value,
                    controller.currentLocation.value,
                    controller.viewport.value,
                    controller.navigating.value
                )
                if (frame != null) previewStore.publish(frame, controller.statusText.value)
            } finally {
                if (renderJob === self) _rendering.value = false
            }
        }
    }

    private companion object {
        const val PREVIEW_SETTLE_MS = 250L
    }
}
