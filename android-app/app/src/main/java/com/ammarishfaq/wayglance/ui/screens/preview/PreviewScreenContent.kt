package com.ammarishfaq.wayglance.ui.screens.preview

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ammarishfaq.wayglance.core.common.Constants
import com.ammarishfaq.wayglance.data.local.TileSourceFactory
import com.ammarishfaq.wayglance.data.render.OledCapture
import com.ammarishfaq.wayglance.domain.nav.NavPosition
import com.ammarishfaq.wayglance.service.MapWatchService
import com.ammarishfaq.wayglance.ui.screens.oled.OledViewModel
import com.ammarishfaq.wayglance.ui.screens.oled.PanelOff
import com.ammarishfaq.wayglance.ui.screens.oled.frameToImageBitmap
import com.ammarishfaq.wayglance.ui.screens.settings.SettingsViewModel
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline

private enum class FieldTarget { START, END }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewScreenContent(
    viewModel: MapViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    oledViewModel: OledViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val active by viewModel.active.collectAsStateWithLifecycle()
    val status by viewModel.status.collectAsStateWithLifecycle()
    val frame by oledViewModel.frame.collectAsStateWithLifecycle()
    val oledBitmap = remember(frame) { frame?.let { frameToImageBitmap(it) } }

    var showSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var target by remember { mutableStateOf(FieldTarget.END) }
    var query by remember { mutableStateOf("") }

    val mapView = remember { MapView(context) }
    var routeLine by remember { mutableStateOf<Polyline?>(null) }
    var markers by remember { mutableStateOf<List<Marker>>(emptyList()) }
    var captureRect by remember { mutableStateOf<Polygon?>(null) }

    LaunchedEffect(settings.tileUrlTemplate, settings.tileAttribution) {
        mapView.setTileSource(
            TileSourceFactory.fromTemplate(settings.tileUrlTemplate, settings.tileAttribution)
        )
        mapView.invalidate()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    var granted by remember { mutableStateOf(hasLocationPermission(context)) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted = hasLocationPermission(context) }

    LaunchedEffect(Unit) {
        if (!granted) {
            launcher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val fused = remember { LocationServices.getFusedLocationProviderClient(context) }
    var centered by remember { mutableStateOf(false) }
    DisposableEffect(granted) {
        if (!granted) {
            onDispose { }
        } else {
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
                .setMinUpdateIntervalMillis(1000L)
                .build()
            val callback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    val location = result.lastLocation ?: return
                    viewModel.onLocation(location.latitude, location.longitude, location.speed * 3.6, location.bearing)
                    if (!centered) {
                        mapView.controller.setZoom(16.0)
                        mapView.controller.setCenter(GeoPoint(location.latitude, location.longitude))
                        centered = true
                    }
                }
            }
            try {
                fused.requestLocationUpdates(request, callback, Looper.getMainLooper())
            } catch (e: SecurityException) {
                // Permission was revoked between check and request.
            }
            onDispose { fused.removeLocationUpdates(callback) }
        }
    }

    LaunchedEffect(viewModel.route) {
        val route = viewModel.route
        routeLine?.let { mapView.overlays.remove(it) }
        markers.forEach { mapView.overlays.remove(it) }
        routeLine = null
        markers = emptyList()
        if (route != null && route.points.isNotEmpty()) {
            val line = Polyline().apply {
                setPoints(route.points.map { GeoPoint(it.lat, it.lon) })
                outlinePaint.color = android.graphics.Color.BLUE
                outlinePaint.strokeWidth = 12f
            }
            mapView.overlays.add(line)
            routeLine = line

            val icon = ContextCompat.getDrawable(context, android.R.drawable.ic_menu_mylocation)
            val startMarker = Marker(mapView).apply {
                position = GeoPoint(route.points.first().lat, route.points.first().lon)
                title = "Start"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                this.icon = icon
            }
            val endMarker = Marker(mapView).apply {
                position = GeoPoint(route.points.last().lat, route.points.last().lon)
                title = "Destination"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                this.icon = icon
            }
            mapView.overlays.add(startMarker)
            mapView.overlays.add(endMarker)
            markers = listOf(startMarker, endMarker)

            mapView.controller.zoomToSpan(
                route.points.maxOf { it.lat } - route.points.minOf { it.lat },
                route.points.maxOf { it.lon } - route.points.minOf { it.lon }
            )
            val mid = route.points[route.points.size / 2]
            mapView.controller.animateTo(GeoPoint(mid.lat, mid.lon))
            mapView.invalidate()
        }
    }

    // Show which slice of the map is captured for the OLED, and keep the inset frame in sync.
    LaunchedEffect(viewModel.route, viewModel.currentLat, viewModel.currentLon) {
        val route = viewModel.route
        val position = viewModel.currentLat?.let { lat ->
            viewModel.currentLon?.let { lon -> NavPosition(lat, lon, 0.0, 0f) }
        }
        val (centerLat, centerLon) = OledCapture.center(route, position)
        val bounds = OledCapture.bounds(centerLat, centerLon, OledCapture.zoom(route, position))

        captureRect?.let { mapView.overlays.remove(it) }
        val rect = Polygon().apply {
            setPoints(
                listOf(
                    GeoPoint(bounds.north, bounds.west),
                    GeoPoint(bounds.north, bounds.east),
                    GeoPoint(bounds.south, bounds.east),
                    GeoPoint(bounds.south, bounds.west)
                )
            )
            fillPaint.color = 0x2200C8FF
            outlinePaint.color = 0xFF00C8FF.toInt()
            outlinePaint.strokeWidth = 6f
            title = "OLED capture area"
        }
        mapView.overlays.add(rect)
        captureRect = rect
        mapView.invalidate()

        oledViewModel.renderPreview()
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { _ ->
                mapView.apply {
                    setMultiTouchControls(true)
                    isTilesScaledToDpi = true
                    setUseDataConnection(true)
                    controller.setZoom(15.0)
                    controller.setCenter(GeoPoint(31.5204, 74.3587))
                    minZoomLevel = 3.0
                    maxZoomLevel = 19.0
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        Card(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            target = FieldTarget.START
                            query = ""
                            showSheet = true
                        }
                ) {
                    Icon(Icons.Default.Search, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("From: " + (viewModel.start?.displayName?.take(36) ?: "Your location"))
                }
                Text(
                    "To: " + (viewModel.end?.displayName?.take(36) ?: "Tap to choose destination"),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            target = FieldTarget.END
                            query = ""
                            showSheet = true
                        }
                )
                if (viewModel.routing) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                viewModel.route?.let { route ->
                    Text(
                        "${"%.1f".format(route.distance / 1000)} km • ${(route.duration / 60).toInt()} min",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                viewModel.error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        target = FieldTarget.END
                        query = ""
                        showSheet = true
                    }) { Text("Set route") }
                    Button(onClick = {
                        if (active) MapWatchService.stop(context) else MapWatchService.start(context)
                    }) { Text(if (active) "Stop sending" else "Send to OLED") }
                }
                if (status.isNotBlank()) {
                    Text(
                        status,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SmallFloatingActionButton(onClick = { mapView.controller.zoomIn() }) {
                Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom in")
            }
            SmallFloatingActionButton(onClick = { mapView.controller.zoomOut() }) {
                Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom out")
            }
            SmallFloatingActionButton(onClick = {
                mapView.controller.setZoom(Constants.MAP_DEFAULT_ZOOM)
                val resetPoint = mePoint(viewModel)
                    ?: viewModel.route?.points?.takeIf { it.isNotEmpty() }?.let { it[it.size / 2] }
                        ?.let { GeoPoint(it.lat, it.lon) }
                    ?: GeoPoint(31.5204, 74.3587)
                mapView.controller.animateTo(resetPoint)
            }) {
                Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Default zoom")
            }
            SmallFloatingActionButton(
                onClick = { mePoint(viewModel)?.let { mapView.controller.animateTo(it) } }
            ) {
                Icon(Icons.Filled.MyLocation, contentDescription = "Locate me")
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text("OLED view", style = MaterialTheme.typography.labelSmall)
            Box(
                modifier = Modifier
                    .width(168.dp)
                    .aspectRatio(2f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(PanelOff)
                    .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
            ) {
                val preview = oledBitmap
                if (preview != null) {
                    Image(
                        bitmap = preview,
                        contentDescription = "OLED frame preview",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.FillBounds,
                        filterQuality = FilterQuality.None
                    )
                } else {
                    Text(
                        "…",
                        modifier = Modifier.align(Alignment.Center),
                        color = Color.Gray
                    )
                }
            }
        }

        Text(
            "Map data: © OpenStreetMap contributors",
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp),
            style = MaterialTheme.typography.labelSmall
        )
    }

    if (showSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    if (target == FieldTarget.START) "Choose start" else "Choose destination",
                    style = MaterialTheme.typography.titleLarge
                )
                if (target == FieldTarget.START) {
                    OutlinedButton(
                        onClick = {
                            viewModel.useMyLocationAsStart()
                            showSheet = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Use my location") }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        viewModel.search(it)
                    },
                    label = { Text("Search a place") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (viewModel.searching) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                LazyColumn(modifier = Modifier.height(240.dp)) {
                    items(viewModel.results) { place ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    if (target == FieldTarget.START) viewModel.chooseStart(place)
                                    else viewModel.chooseEnd(place)
                                    showSheet = false
                                }
                        ) {
                            Text(place.displayName, modifier = Modifier.padding(12.dp), maxLines = 2)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

private fun mePoint(viewModel: MapViewModel): GeoPoint? {
    val lat = viewModel.currentLat
    val lon = viewModel.currentLon
    return if (lat != null && lon != null) GeoPoint(lat, lon) else null
}

private fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
