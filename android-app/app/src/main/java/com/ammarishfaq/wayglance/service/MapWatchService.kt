package com.ammarishfaq.wayglance.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.ammarishfaq.wayglance.core.common.Constants
import com.ammarishfaq.wayglance.data.remote.ws.ConnectionState
import com.ammarishfaq.wayglance.data.remote.ws.DeviceSocket
import com.ammarishfaq.wayglance.data.render.OledBitmapEncoder
import com.ammarishfaq.wayglance.data.render.OledWire
import com.ammarishfaq.wayglance.data.render.OffscreenMapRenderer
import com.ammarishfaq.wayglance.domain.nav.NavFrameBuilder
import com.ammarishfaq.wayglance.domain.nav.NavPosition
import com.ammarishfaq.wayglance.domain.repository.SettingsRepository
import com.ammarishfaq.wayglance.domain.session.NavigationController
import com.ammarishfaq.wayglance.domain.session.OledFrame
import com.ammarishfaq.wayglance.domain.session.OledPreviewStore
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MapWatchService : Service() {

    @Inject lateinit var socket: DeviceSocket
    @Inject lateinit var controller: NavigationController
    @Inject lateinit var renderer: OffscreenMapRenderer
    @Inject lateinit var navFrameBuilder: NavFrameBuilder
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var previewStore: OledPreviewStore

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var loopJob: Job? = null
    private lateinit var fusedLocationClient: com.google.android.gms.location.FusedLocationProviderClient

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location = result.lastLocation ?: return
            controller.updateLocation(
                NavPosition(
                    lat = location.latitude,
                    lon = location.longitude,
                    speedKmh = location.speed * 3.6,
                    heading = location.bearing
                )
            )
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        startForegroundCompat(buildNotification("Starting…"))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        controller.setActive(true)
        startLocationUpdates()
        if (loopJob == null) {
            loopJob = scope.launch { runLoop() }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        loopJob = null
        scope.cancel()
        runCatching { fusedLocationClient.removeLocationUpdates(locationCallback) }
        socket.disconnect()
        renderer.release()
        controller.setActive(false)
        controller.setStatus("")
        super.onDestroy()
    }

    private suspend fun runLoop() {
        while (scope.isActive) {
            val settings = settingsRepository.current()

            if (!socket.isConnected()) {
                controller.setStatus("Connecting to ${settings.deviceHost}:${settings.devicePort}…")
                socket.connect(settings.deviceHost, settings.devicePort)
                delay(1500)
            }

            if (socket.isConnected()) {
                val route = controller.route.value
                val current = controller.currentLocation.value
                try {
                    val panel = settings.panelType
                    val bitmap = renderer.render(route, current, controller.viewport.value)
                    var frame: OledFrame? = null
                    if (bitmap != null) {
                        val payload = if (panel.grey) {
                            OledBitmapEncoder.encodeGrey(bitmap, panel.width, panel.height)
                        } else {
                            val mode = if (settings.ditherMap) {
                                OledBitmapEncoder.Mode.DITHER
                            } else {
                                OledBitmapEncoder.Mode.ORDERED
                            }
                            OledBitmapEncoder.encode(
                                bitmap, settings.invertDither, mode, panel.width, panel.height
                            )
                        }
                        socket.sendBinary(OledWire.bytesFor(panel, payload))
                        frame = OledFrame(payload, panel.grey, panel.width, panel.height)
                    }
                    var instruction = ""
                    if (route != null) {
                        navFrameBuilder.compute(route, current)?.let { info ->
                            socket.sendText(navFrameBuilder.toJson(info, current))
                            controller.setStatus(info.instruction)
                            instruction = info.instruction
                        }
                    } else {
                        controller.setStatus("Set a route to send navigation info")
                    }
                    if (frame != null) {
                        previewStore.publish(frame, instruction)
                    }
                } catch (t: Throwable) {
                    controller.setStatus("Render failed: ${t.message}")
                }
            } else {
                controller.setStatus(
                    when (val state = socket.state.value) {
                        is ConnectionState.Error -> "Device unreachable: ${state.message}"
                        else -> "Waiting for device…"
                    }
                )
            }

            updateNotification(controller.statusText.value.ifBlank { "Sending map preview" })
            delay(Constants.MAP_UPDATE_THROTTLE_MS)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000L)
            .setMinUpdateIntervalMillis(1000L)
            .build()
        try {
            fusedLocationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
        } catch (e: SecurityException) {
            controller.setStatus("Location permission required")
        }
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(text: String) {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification(text))
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Map Watch",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Wayglance navigation")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_dialog_map)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()

    companion object {
        private const val CHANNEL_ID = "mapwatch"
        private const val NOTIFICATION_ID = 1
        const val ACTION_STOP = "com.ammarishfaq.wayglance.STOP"

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, MapWatchService::class.java))
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, MapWatchService::class.java).setAction(ACTION_STOP)
            )
        }
    }
}
