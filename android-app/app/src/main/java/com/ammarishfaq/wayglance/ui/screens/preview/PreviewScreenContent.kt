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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Straight
import androidx.compose.material.icons.filled.TurnLeft
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material.icons.filled.UTurnLeft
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import android.graphics.Rect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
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
import com.ammarishfaq.wayglance.domain.model.PanelType
import com.ammarishfaq.wayglance.domain.nav.NavInfo
import com.ammarishfaq.wayglance.domain.nav.NavPosition
import com.ammarishfaq.wayglance.service.WayglanceService
import com.ammarishfaq.wayglance.ui.screens.oled.OledViewModel
import com.ammarishfaq.wayglance.ui.screens.oled.PanelOff
import com.ammarishfaq.wayglance.ui.screens.oled.frameToImageBitmap
import com.ammarishfaq.wayglance.ui.screens.settings.SettingsViewModel
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlin.math.hypot
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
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
    val navInfo by viewModel.navInfo.collectAsStateWithLifecycle()
    val navigating by viewModel.navigating.collectAsStateWithLifecycle()
    val frame by oledViewModel.frame.collectAsStateWithLifecycle()
    val oledBitmap = remember(frame) { frame?.let { frameToImageBitmap(it) } }

    var showSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var target by remember { mutableStateOf(FieldTarget.END) }
    var query by remember { mutableStateOf("") }

    val mapView = remember { MapView(context) }
    var routeLine by remember { mutableStateOf<Polyline?>(null) }
    var markers by remember { mutableStateOf<List<Marker>>(emptyList()) }
    var frameWidthPx by remember { mutableStateOf(0) }
    val frameBox = remember { mutableStateOf<Rect?>(null) }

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
    var myLocationMarker by remember { mutableStateOf<Marker?>(null) }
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
                    val point = GeoPoint(location.latitude, location.longitude)
                    val marker = myLocationMarker ?: Marker(mapView).apply {
                        icon = ContextCompat.getDrawable(context, android.R.drawable.ic_menu_mylocation)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        title = "You"
                    }.also {
                        mapView.overlays.add(it)
                        myLocationMarker = it
                    }
                    marker.position = point
                    mapView.invalidate()
                    if (viewModel.navigating.value) {
                        mapView.controller.animateTo(point)
                    } else if (!centered) {
                        mapView.controller.setZoom(16.0)
                        mapView.controller.setCenter(point)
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

    // The frame is fixed on screen, so the OLED follows whatever the map is showing: publish the
    // capture viewport whenever the camera moves or the frame is laid out.
    // The OLED frame is a crop of this exact map: hand the MapView and the box position to the renderer.
    DisposableEffect(mapView) {
        oledViewModel.attachLiveMap(mapView) { frameBox.value }
        onDispose { oledViewModel.detachLiveMap(mapView) }
    }

    DisposableEffect(mapView, frameWidthPx, settings.panelType) {
        val publish = {
            if (mapView.width > 0) {
                // Measure the map's real scale across its width; the box is centred on the map.
                val projection = mapView.projection
                val midY = mapView.height / 2
                val west = projection.fromPixels(0, midY).longitude
                val east = projection.fromPixels(mapView.width, midY).longitude
                val center = mapView.mapCenter
                viewModel.updateViewport(
                    lonPerScreenPx = (east - west) / mapView.width,
                    frameWidthPx = frameWidthPx,
                    panelWidth = settings.panelType.width,
                    lat = center.latitude,
                    lon = center.longitude
                )
            }
        }
        val listener = object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean { publish(); return false }
            override fun onZoom(event: ZoomEvent?): Boolean { publish(); return false }
        }
        mapView.addMapListener(listener)
        publish()
        onDispose { mapView.removeMapListener(listener) }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { _ ->
                mapView.apply {
                    setMultiTouchControls(true)
                    isTilesScaledToDpi = true
                    setUseDataConnection(true)
                    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                    controller.setZoom(15.0)
                    controller.setCenter(GeoPoint(31.5204, 74.3587))
                    minZoomLevel = 3.0
                    maxZoomLevel = 19.0
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Frame sized to the real panel: a 0.9" diagonal on screen, so the map inside it is shown
        // at the same physical scale as the OLED. Whatever the map shows in this box is what the
        // OLED displays.
        val frameWidthDp = oledFrameWidthDp(settings.panelType)
        val frameHeightDp = oledFrameHeightDp(settings.panelType)
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(width = frameWidthDp.dp, height = frameHeightDp.dp)
                .onGloballyPositioned { coords ->
                    frameWidthPx = coords.size.width
                    val origin = coords.localToRoot(Offset.Zero)
                    frameBox.value = Rect(
                        origin.x.toInt(),
                        origin.y.toInt(),
                        (origin.x + coords.size.width).toInt(),
                        (origin.y + coords.size.height).toInt()
                    )
                }
                .border(2.dp, Color(0xFF00C8FF), RoundedCornerShape(4.dp))
        )

        if (navigating) {
            NavigationBanner(
                info = navInfo,
                onStop = {
                    viewModel.setNavigating(false)
                    WayglanceService.stop(context)
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(16.dp)
            )
        } else {
            RoutePlannerCard(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(16.dp),
                viewModel = viewModel,
                active = active,
                status = status,
                navigating = navigating,
                onPickEnd = {
                    target = FieldTarget.END
                    query = ""
                    showSheet = true
                },
                onPickStart = {
                    target = FieldTarget.START
                    query = ""
                    showSheet = true
                },
                onStartNavigation = {
                    viewModel.setNavigating(true)
                    WayglanceService.start(context)
                },
                onToggleStreaming = {
                    if (active) WayglanceService.stop(context) else WayglanceService.start(context)
                }
            )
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
                    .aspectRatio(settings.panelType.aspect)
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

        // Kept clear of the OLED inset and on a light backing so it stays readable over any map.
        Text(
            "© OpenStreetMap contributors",
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 8.dp, bottom = 8.dp, end = 200.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.75f))
                .padding(horizontal = 4.dp, vertical = 2.dp),
            color = Color.Black,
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

/** Physical diagonal of the OLED shown on screen, in inches. */
private const val OLED_DIAGONAL_INCHES = 0.9f

/** Android's density-independent pixel is 1/160 inch, so this converts inches to dp. */
private const val DP_PER_INCH = 160f

private fun oledFrameWidthDp(panel: PanelType): Float {
    val aspect = panel.aspect
    return OLED_DIAGONAL_INCHES * DP_PER_INCH * aspect / hypot(aspect, 1f)
}

private fun oledFrameHeightDp(panel: PanelType): Float {
    val aspect = panel.aspect
    return OLED_DIAGONAL_INCHES * DP_PER_INCH / hypot(aspect, 1f)
}

private fun mePoint(viewModel: MapViewModel): GeoPoint? {
    val lat = viewModel.currentLat
    val lon = viewModel.currentLon
    return if (lat != null && lon != null) GeoPoint(lat, lon) else null
}

@Composable
private fun RoutePlannerCard(
    modifier: Modifier = Modifier,
    viewModel: MapViewModel,
    active: Boolean,
    status: String,
    navigating: Boolean,
    onPickEnd: () -> Unit,
    onPickStart: () -> Unit,
    onStartNavigation: () -> Unit,
    onToggleStreaming: () -> Unit
) {
    Card(modifier = modifier, shape = RoundedCornerShape(20.dp)) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PlaceRow(
                icon = Icons.Filled.MyLocation,
                text = viewModel.start?.displayName ?: "Your location",
                placeholder = false,
                onClick = onPickStart
            )
            PlaceRow(
                icon = Icons.Filled.Flag,
                text = viewModel.end?.displayName ?: "Where to?",
                placeholder = viewModel.end == null,
                onClick = onPickEnd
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
            // With no destination yet, the main action is choosing one.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (viewModel.route != null) {
                    Button(
                        onClick = onStartNavigation,
                        enabled = !navigating,
                        modifier = Modifier.weight(1f)
                    ) { Text("Navigate") }
                } else {
                    Button(onClick = onPickEnd, modifier = Modifier.weight(1f)) { Text("Set route") }
                }
                OutlinedButton(onClick = onToggleStreaming, modifier = Modifier.weight(1f)) {
                    Text(if (active) "Stop OLED" else "Show on OLED")
                }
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
}

@Composable
private fun PlaceRow(icon: ImageVector, text: String, placeholder: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = if (placeholder) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun NavigationBanner(
    info: NavInfo?,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier, shape = RoundedCornerShape(20.dp)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = turnIcon(info?.turn),
                    contentDescription = null,
                    modifier = Modifier.size(44.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        info?.distText ?: "—",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        info?.instruction ?: "Following your route",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Text(
                "${formatDistance(info?.remainingM ?: 0.0)} remaining • ${info?.etaMin ?: 0} min",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onStop) { Text("Stop navigation") }
        }
    }
}

private fun turnIcon(turn: String?): ImageVector = when (turn) {
    "left", "slight_left" -> Icons.Filled.TurnLeft
    "right", "slight_right" -> Icons.Filled.TurnRight
    "uturn" -> Icons.Filled.UTurnLeft
    "arrive" -> Icons.Filled.Flag
    else -> Icons.Filled.Straight
}

private fun formatDistance(meters: Double): String =
    if (meters < 1000) "${meters.toInt()} m" else "${"%.1f".format(meters / 1000)} km"

private fun hasLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
