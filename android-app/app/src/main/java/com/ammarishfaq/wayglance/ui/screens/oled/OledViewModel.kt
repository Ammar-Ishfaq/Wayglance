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
import android.graphics.Rect
import org.osmdroid.views.MapView
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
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

    init {
        // Show something immediately rather than an empty panel.
        renderPreview()
    }

    /** Map screen hands over its live MapView so the OLED frame is a crop of the same map. */
    fun attachLiveMap(view: MapView, boxProvider: () -> Rect?) = renderer.attachLive(view, boxProvider)

    fun detachLiveMap(view: MapView) = renderer.detachLive(view)

    /** Renders locally (without a device) so the preview works even when not connected. */
    fun renderPreview() {
        if (_rendering.value) return
        viewModelScope.launch {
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
                _rendering.value = false
            }
        }
    }
}
