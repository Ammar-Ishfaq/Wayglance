package com.ammarishfaq.wayglance.ui.screens.connection

import androidx.lifecycle.ViewModel
import com.ammarishfaq.wayglance.data.remote.ws.ConnectionState
import com.ammarishfaq.wayglance.data.remote.ws.DeviceSocket
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class ConnectionViewModel @Inject constructor(
    private val socket: DeviceSocket
) : ViewModel() {

    val state: StateFlow<ConnectionState> = socket.state

    fun connect(host: String, port: Int) = socket.connect(host, port)

    fun disconnect() = socket.disconnect()
}
