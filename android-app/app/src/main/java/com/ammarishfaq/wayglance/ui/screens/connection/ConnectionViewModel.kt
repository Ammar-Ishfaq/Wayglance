package com.ammarishfaq.wayglance.ui.screens.connection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ammarishfaq.wayglance.data.remote.discovery.DeviceDiscovery
import com.ammarishfaq.wayglance.data.remote.discovery.FoundDevice
import com.ammarishfaq.wayglance.data.remote.ws.ConnectionState
import com.ammarishfaq.wayglance.data.remote.ws.DeviceSocket
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ConnectionViewModel @Inject constructor(
    private val socket: DeviceSocket,
    private val discovery: DeviceDiscovery
) : ViewModel() {

    val state: StateFlow<ConnectionState> = socket.state

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    /** Result of the last scan: null before any scan, empty if nothing was found. */
    private val _found = MutableStateFlow<List<FoundDevice>?>(null)
    val found: StateFlow<List<FoundDevice>?> = _found.asStateFlow()

    fun connect(host: String, port: Int, pairingCode: String) = socket.connect(host, port, pairingCode)

    fun disconnect() = socket.disconnect()

    fun findDevices() {
        if (_scanning.value) return
        viewModelScope.launch {
            _scanning.value = true
            try {
                _found.value = discovery.scan()
            } finally {
                _scanning.value = false
            }
        }
    }
}
