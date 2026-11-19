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
import org.json.JSONObject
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
 * by the foreground service so it can back off while the device is unreachable.
 *
 * The device only accepts frames after a hello carrying its pairing code, so the state becomes
 * [ConnectionState.Connected] on the device's ack, not when the socket opens.
 */
@Singleton
class DeviceSocket @Inject constructor() {

    private val client = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    private var webSocket: WebSocket? = null

    /** Bumped on every connect/disconnect so stale socket callbacks can be ignored. */
    @Volatile
    private var generation = 0

    private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val state: StateFlow<ConnectionState> = _state.asStateFlow()

    private val _lastMessage = MutableStateFlow<String?>(null)
    val lastMessage: StateFlow<String?> = _lastMessage.asStateFlow()

    fun connect(host: String, port: Int, pairingCode: String) {
        disconnect()
        _state.value = ConnectionState.Connecting
        val request = Request.Builder().url("ws://$host:$port/").build()
        val connection = ++generation
        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            // Callbacks from a socket that has since been replaced must not touch the state.
            private fun stale() = connection != generation

            override fun onOpen(webSocket: WebSocket, response: Response) {
                if (stale()) return
                webSocket.send(helloJson(pairingCode))
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (stale()) return
                _lastMessage.value = text
                when (ackStatus(text)) {
                    "ok" -> _state.value = ConnectionState.Connected(host, port)
                    "unauthorized" -> _state.value = ConnectionState.Error(WRONG_CODE)
                    "locked" -> _state.value = ConnectionState.Error(LOCKED)
                }
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                if (stale()) return
                _lastMessage.value = "binary:${bytes.size}"
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (stale()) return
                _state.value = ConnectionState.Error(t.message ?: "connection failed")
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                if (stale()) return
                // Keep a pairing error visible instead of overwriting it with "disconnected".
                val state = _state.value
                if (state != ConnectionState.Error(WRONG_CODE) && state != ConnectionState.Error(LOCKED)) {
                    _state.value = ConnectionState.Disconnected
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                onClosing(webSocket, code, reason)
            }
        })
    }

    fun isConnected(): Boolean = _state.value is ConnectionState.Connected

    fun sendText(json: String): Boolean = webSocket?.send(json) ?: false

    fun sendBinary(bytes: ByteArray): Boolean = webSocket?.send(bytes.toByteString()) ?: false

    fun disconnect() {
        generation++
        webSocket?.close(1000, null)
        webSocket = null
        _state.value = ConnectionState.Disconnected
    }

    companion object {
        const val WRONG_CODE = "Wrong pairing code (shown on the OLED)"
        const val LOCKED = "Too many wrong codes. Wait a minute and try again"

        fun helloJson(pairingCode: String): String =
            JSONObject()
                .put("type", "hello")
                .put("device", "android")
                .put("ver", 2)
                .put("key", pairingCode.trim())
                .toString()

        /** The `status` of an `ack` message, or null for anything else. */
        fun ackStatus(text: String): String? = runCatching {
            val json = JSONObject(text)
            if (json.optString("type") == "ack") json.optString("status") else null
        }.getOrNull()
    }
}
