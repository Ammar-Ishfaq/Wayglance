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
import com.ammarishfaq.wayglance.data.render.OledFrameProducer
import com.ammarishfaq.wayglance.data.render.OledWire
import com.ammarishfaq.wayglance.data.render.OffscreenMapRenderer
import com.ammarishfaq.wayglance.domain.nav.NavFrameBuilder
import com.ammarishfaq.wayglance.domain.nav.NavPosition
import com.ammarishfaq.wayglance.domain.nav.RouteGuard
import com.ammarishfaq.wayglance.domain.usecase.GetRouteUseCase
import android.os.SystemClock
import com.ammarishfaq.wayglance.domain.repository.SettingsRepository
import com.ammarishfaq.wayglance.domain.session.NavigationController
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

@AndroidEntryPoint
class WayglanceService : Service() {

    @Inject lateinit var socket: DeviceSocket
    @Inject lateinit var controller: NavigationController
    @Inject lateinit var renderer: OffscreenMapRenderer
    @Inject lateinit var frameProducer: OledFrameProducer
    @Inject lateinit var navFrameBuilder: NavFrameBuilder
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var previewStore: OledPreviewStore
    @Inject lateinit var getRoute: GetRouteUseCase

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var loopJob: Job? = null
    private var guardJob: Job? = null
    private val routeGuard = RouteGuard()
    private var lastRerouteAt = Long.MIN_VALUE / 2
    private lateinit var fusedLocationClient: com.google.android.gms.location.FusedLocationProviderClient

    private var lastBearing = 0f

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location = result.lastLocation ?: return
            // Keep the last real heading when standing still, so the OLED arrow doesn't snap north.
            if (location.hasBearing()) lastBearing = location.bearing
            controller.updateLocation(
                NavPosition(
                    lat = location.latitude,
                    lon = location.longitude,
                    speedKmh = location.speed * 3.6,
                    heading = lastBearing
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
        if (guardJob == null) {
            guardJob = scope.launch { watchRoute() }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        loopJob = null
        guardJob = null
        scope.cancel()
        runCatching { fusedLocationClient.removeLocationUpdates(locationCallback) }
        socket.disconnect()
        renderer.release()
        controller.setActive(false)
        controller.setStatus("")
        super.onDestroy()
    }

    private suspend fun runLoop() {
        var reconnectDelay = Constants.RECONNECT_BASE_DELAY_MS
        while (scope.isActive) {
            val settings = settingsRepository.current()

            if (!socket.isConnected()) {
                controller.setStatus("Connecting to ${settings.deviceHost}:${settings.devicePort}…")
                socket.connect(settings.deviceHost, settings.devicePort, settings.devicePairingCode)
                // Wait for the device's pairing ack (or a failure) rather than a fixed sleep.
                withTimeoutOrNull(CONNECT_TIMEOUT_MS) {
                    socket.state.first { it is ConnectionState.Connected || it is ConnectionState.Error }
                }
                if (!socket.isConnected()) {
                    // Device unreachable: back off so a missing board doesn't drain the battery.
                    controller.setStatus(
                        when (val state = socket.state.value) {
                            is ConnectionState.Error -> "Device unreachable: ${state.message}"
                            else -> "Waiting for device…"
                        }
                    )
                    updateNotification(controller.statusText.value)
                    delay(reconnectDelay)
                    reconnectDelay = (reconnectDelay * 2).coerceAtMost(Constants.RECONNECT_MAX_DELAY_MS)
                    continue
                }
                reconnectDelay = Constants.RECONNECT_BASE_DELAY_MS
            }

            val route = controller.route.value
            val current = controller.currentLocation.value
            try {
                val frame = frameProducer.produce(
                    settings,
                    route,
                    current,
                    controller.viewport.value,
                    controller.navigating.value
                )
                if (frame != null) {
                    socket.sendBinary(OledWire.bytesFor(settings.panelType, frame.bytes))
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

            updateNotification(controller.statusText.value.ifBlank { "Sending map preview" })
            delay(Constants.MAP_UPDATE_THROTTLE_MS)
        }
    }

    /**
     * While navigating, checks every fix against the route: fetches a new route from here after
     * leaving the old one, and ends navigation on reaching the destination. Runs here rather than
     * in the UI so it keeps working with the screen off.
     */
    private suspend fun watchRoute() {
        controller.currentLocation.collect { position ->
            if (position == null || !controller.navigating.value) {
                routeGuard.reset()
                return@collect
            }
            val route = controller.route.value ?: return@collect
            if (controller.rerouting.value) return@collect
            val now = SystemClock.elapsedRealtime()
            when (routeGuard.check(route.points, position, now)) {
                RouteGuard.Verdict.ARRIVED -> arrive()
                RouteGuard.Verdict.OFF_ROUTE ->
                    if (now - lastRerouteAt >= REROUTE_COOLDOWN_MS) reroute(position, now)
                RouteGuard.Verdict.ON_ROUTE -> Unit
            }
        }
    }

    private suspend fun reroute(position: NavPosition, now: Long) {
        lastRerouteAt = now
        val destination = controller.end.value?.let { it.lat to it.lon }
            ?: controller.route.value?.points?.lastOrNull()?.let { it.lat to it.lon }
            ?: return
        controller.setRerouting(true)
        controller.setStatus("Off route, rerouting…")
        val fresh = runCatching {
            getRoute(position.lat, position.lon, destination.first, destination.second)
        }.getOrNull()
        // Navigation may have been stopped while the request was out.
        if (fresh != null && fresh.points.isNotEmpty() && controller.navigating.value) {
            controller.setRoute(fresh, controller.start.value, controller.end.value)
            controller.setNavInfo(navFrameBuilder.compute(fresh, position))
            routeGuard.reset()
        } else if (fresh == null) {
            // Keep the old route; the next off-route check after the cooldown tries again.
            controller.setStatus("Couldn't reroute, retrying…")
        }
        controller.setRerouting(false)
    }

    /** Ends navigation at the destination; the board keeps the arrival screen briefly first. */
    private fun arrive() {
        routeGuard.reset()
        controller.markArrived()
        controller.setStatus("You have arrived")
        updateNotification("You have arrived")
        scope.launch {
            delay(ARRIVAL_HOLD_MS)
            if (!controller.navigating.value) stopSelf()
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
                "Wayglance",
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
        private const val CHANNEL_ID = "wayglance"
        private const val NOTIFICATION_ID = 1
        private const val CONNECT_TIMEOUT_MS = 5000L
        /** Minimum gap between reroute requests, so a bad fix or a failing server isn't hammered. */
        private const val REROUTE_COOLDOWN_MS = 15_000L
        /** How long the board keeps showing the arrival before the service shuts down. */
        private const val ARRIVAL_HOLD_MS = 6_000L
        const val ACTION_STOP = "com.ammarishfaq.wayglance.STOP"

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, WayglanceService::class.java))
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, WayglanceService::class.java).setAction(ACTION_STOP)
            )
        }
    }
}
