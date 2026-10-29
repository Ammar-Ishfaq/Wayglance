package com.ammarishfaq.wayglance.data.remote.ws

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

sealed interface ConnectionState {
    data object Disconnected : ConnectionState
    data object Connecting : ConnectionState
    data class Connected(val host: String, val port: Int) : ConnectionState
    data class Error(val message: String) : ConnectionState
}

/**
 * WebSocket client to the NodeMCU. Keeps the connection open, sends text (nav JSON) and
 * binary (1-bit map frames) messages, and exposes connection state. Reconnection is driven
 * by the foreground service so it can back off while navigation is active.
 */
@Singleton
class DeviceSocket @Inject constructor() {

    private val client = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    private var webSocket: WebSocket? = null

    private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val state: StateFlow<ConnectionState> = _state.asStateFlow()

    private val _lastMessage = MutableStateFlow<String?>(null)
    val lastMessage: StateFlow<String?> = _lastMessage.asStateFlow()

    fun connect(host: String, port: Int) {
        disconnect()
        _state.value = ConnectionState.Connecting
        val request = Request.Builder().url("ws://$host:$port/").build()
        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _state.value = ConnectionState.Connected(host, port)
                webSocket.send("""{"type":"hello","device":"android","ver":1}""")
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                _lastMessage.value = text
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                _lastMessage.value = "binary:${bytes.size}"
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _state.value = ConnectionState.Error(t.message ?: "connection failed")
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                _state.value = ConnectionState.Disconnected
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                _state.value = ConnectionState.Disconnected
            }
        })
    }

    fun isConnected(): Boolean = _state.value is ConnectionState.Connected

    fun sendText(json: String): Boolean = webSocket?.send(json) ?: false

    fun sendBinary(bytes: ByteArray): Boolean = webSocket?.send(bytes.toByteString()) ?: false

    fun disconnect() {
        webSocket?.close(1000, null)
        webSocket = null
        _state.value = ConnectionState.Disconnected
    }
}
