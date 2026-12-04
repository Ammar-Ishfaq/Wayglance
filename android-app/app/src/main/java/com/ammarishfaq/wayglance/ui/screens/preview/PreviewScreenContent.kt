package com.ammarishfaq.wayglance.ui.screens.preview

import android.Manifest
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.Place
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.views.overlay.MapEventsOverlay
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.CenterFocusStrong
import com.ammarishfaq.wayglance.R
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.ScreenshotMonitor
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.StopScreenShare
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ammarishfaq.wayglance.data.remote.ws.ConnectionState
import com.ammarishfaq.wayglance.ui.components.ConnectionPill
import com.ammarishfaq.wayglance.ui.theme.MonoSmall
import com.ammarishfaq.wayglance.ui.theme.OledBezelShape
import com.ammarishfaq.wayglance.ui.theme.WayglanceTheme
import android.content.Context
import android.widget.Toast
import android.content.pm.PackageManager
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
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Straight
import androidx.compose.material.icons.filled.TurnLeft
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material.icons.filled.UTurnLeft
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import com.ammarishfaq.wayglance.domain.model.Place
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import com.ammarishfaq.wayglance.domain.nav.NavInfo
import com.ammarishfaq.wayglance.domain.nav.NavPosition
import com.ammarishfaq.wayglance.service.WayglanceService
import com.ammarishfaq.wayglance.ui.screens.oled.OledViewModel
import com.ammarishfaq.wayglance.ui.screens.oled.PanelOff
import com.ammarishfaq.wayglance.ui.screens.oled.frameToImageBitmap
import com.ammarishfaq.wayglance.ui.screens.settings.SettingsViewModel
import com.ammarishfaq.wayglance.data.location.DeviceLocation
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
    connection: ConnectionState,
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
    val rerouting by viewModel.rerouting.collectAsStateWithLifecycle()
    val arrived by viewModel.arrived.collectAsStateWithLifecycle()
    LaunchedEffect(arrived) {
        if (arrived) {
            Toast.makeText(context, "You have arrived", Toast.LENGTH_LONG).show()
            viewModel.acknowledgeArrival()
        }
    }
    val frame by oledViewModel.frame.collectAsStateWithLifecycle()
    val oledBitmap = remember(frame) { frame?.let { frameToImageBitmap(it) } }

    var showSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var target by remember { mutableStateOf(FieldTarget.END) }
    var query by remember { mutableStateOf("") }
    // Pick-on-map mode: a pin sits at the map centre and the user moves the map under it.
    var picking by remember { mutableStateOf(false) }
    BackHandler(enabled = picking) { picking = false }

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

    // Raster tiles are always light; in the dark theme dim them to match the rest of the UI.
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val tilesFilter = remember(darkTheme) { if (darkTheme) darkTilesFilter() else null }
    val currentTilesFilter by rememberUpdatedState(tilesFilter)
    LaunchedEffect(tilesFilter) {
        mapView.overlayManager.tilesOverlay.setColorFilter(tilesFilter)
        mapView.invalidate()
    }
    val routeColor = MaterialTheme.colorScheme.primary.toArgb()

    // Long-press anywhere on the map to make that spot the destination.
    DisposableEffect(mapView) {
        val events = MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean = false
            override fun longPressHelper(p: GeoPoint?): Boolean {
                if (p == null || viewModel.navigating.value) return false
                viewModel.choosePoint(asStart = false, lat = p.latitude, lon = p.longitude)
                picking = false
                return true
            }
        })
        mapView.overlays.add(0, events)
        onDispose { mapView.overlays.remove(events) }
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

    val deviceLocation = remember { DeviceLocation(context) }
    var centered by remember { mutableStateOf(false) }
    var myLocationMarker by remember { mutableStateOf<Marker?>(null) }
    var lastBearing by remember { mutableStateOf(0f) }
    val dotIcon = remember { ContextCompat.getDrawable(context, R.drawable.ic_marker_my_location) }
    val arrowIcon = remember { ContextCompat.getDrawable(context, R.drawable.ic_marker_nav_arrow) }
    // A dot while browsing; while navigating, an arrow lying flat on the map pointing the way
    // you're heading. osmdroid turns markers anticlockwise, hence the minus.
    val styleMyLocation = { marker: Marker, nav: Boolean ->
        marker.icon = if (nav) arrowIcon else dotIcon
        marker.isFlat = nav
        marker.rotation = if (nav) -lastBearing else 0f
    }
    LaunchedEffect(navigating) {
        myLocationMarker?.let {
            styleMyLocation(it, navigating)
            mapView.invalidate()
        }
    }
    DisposableEffect(granted) {
        if (!granted) {
            onDispose { }
        } else {
            // Returns false if permission was revoked between the check and the request.
            deviceLocation.start(2000L) { location ->
                if (location.hasBearing()) lastBearing = location.bearing
                viewModel.onLocation(location.latitude, location.longitude, location.speed * 3.6, lastBearing)
                val point = GeoPoint(location.latitude, location.longitude)
                val marker = myLocationMarker ?: Marker(mapView).apply {
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    title = "You"
                }.also {
                    mapView.overlays.add(it)
                    myLocationMarker = it
                }
                styleMyLocation(marker, viewModel.navigating.value)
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
            onDispose { deviceLocation.stop() }
        }
    }

    LaunchedEffect(viewModel.route, routeColor) {
        val route = viewModel.route
        routeLine?.let { mapView.overlays.remove(it) }
        markers.forEach { mapView.overlays.remove(it) }
        routeLine = null
        markers = emptyList()
        if (route == null || route.points.isEmpty()) mapView.invalidate()
        if (route != null && route.points.isNotEmpty()) {
            val line = Polyline().apply {
                setPoints(route.points.map { GeoPoint(it.lat, it.lon) })
                outlinePaint.color = routeColor
                outlinePaint.strokeWidth = 12f
                outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
                outlinePaint.strokeJoin = android.graphics.Paint.Join.ROUND
            }
            mapView.overlays.add(line)
            routeLine = line

            val startMarker = Marker(mapView).apply {
                position = GeoPoint(route.points.first().lat, route.points.first().lon)
                title = "Start"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = ContextCompat.getDrawable(context, R.drawable.ic_marker_start)
            }
            val endMarker = Marker(mapView).apply {
                position = GeoPoint(route.points.last().lat, route.points.last().lon)
                title = "Destination"
                // The flag's pole foot marks the point (see ic_marker_destination).
                setAnchor(9f / 40f, 38f / 40f)
                icon = ContextCompat.getDrawable(context, R.drawable.ic_marker_destination)
            }
            mapView.overlays.add(startMarker)
            mapView.overlays.add(endMarker)
            markers = listOf(startMarker, endMarker)

            // Fit a newly planned route; a reroute mid-navigation keeps the camera on you.
            if (!viewModel.navigating.value) {
                mapView.controller.zoomToSpan(
                    route.points.maxOf { it.lat } - route.points.minOf { it.lat },
                    route.points.maxOf { it.lon } - route.points.minOf { it.lon }
                )
                val mid = route.points[route.points.size / 2]
                mapView.controller.animateTo(GeoPoint(mid.lat, mid.lon))
            }
            mapView.invalidate()
        }
    }

    // The frame is fixed on screen, so the OLED follows whatever the map is showing: publish the
    // capture viewport whenever the camera moves or the frame is laid out.
    // The OLED frame is a crop of this exact map: hand the MapView and the box position to the renderer.
    DisposableEffect(mapView) {
        oledViewModel.attachLiveMap(mapView, boxProvider = { frameBox.value }, tilesFilter = { currentTilesFilter })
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

    var controlsShown by rememberSaveable { mutableStateOf(false) }

    // OLED tile position, as an offset from its home in the bottom-left corner (x >= 0, y <= 0),
    // kept inside the map area and below the status bar.
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var tileSize by remember { mutableStateOf(IntSize.Zero) }
    var tileX by rememberSaveable { mutableFloatStateOf(0f) }
    var tileY by rememberSaveable { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val edgePx = with(density) { 16.dp.toPx() }
    val topInsetPx = WindowInsets.statusBars.getTop(density)
    val moveTile = { delta: Offset ->
        val maxRight = (boxSize.width - tileSize.width - 2 * edgePx).coerceAtLeast(0f)
        val maxUp = (boxSize.height - tileSize.height - 2 * edgePx - topInsetPx).coerceAtLeast(0f)
        tileX = (tileX + delta.x).coerceIn(0f, maxRight)
        tileY = (tileY + delta.y).coerceIn(-maxUp, 0f)
    }
    // Re-clamp when the screen changes size (rotation, keyboard).
    LaunchedEffect(boxSize, tileSize) { moveTile(Offset.Zero) }

    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { boxSize = it }
    ) {
        AndroidView(
            factory = { _ ->
                mapView.apply {
                    setMultiTouchControls(true)
                    isTilesScaledToDpi = true
                    setUseDataConnection(true)
                    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                    controller.setZoom(15.0)
                    controller.setCenter(GeoPoint(Constants.FALLBACK_LAT, Constants.FALLBACK_LON))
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
        val accent = WayglanceTheme.colors.accent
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
                .drawBehind { drawCaptureBox(accent) }
        )
        Text(
            "OLED ${settings.panelType.width}×${settings.panelType.height}",
            style = MonoSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
            color = accent,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = -(frameHeightDp / 2 + 14).dp)
                .clip(RoundedCornerShape(4.dp))
                .background(WayglanceTheme.colors.onAccent)
                .padding(horizontal = 6.dp, vertical = 1.dp)
        )

        if (navigating) {
            NavigationBanner(
                info = navInfo,
                rerouting = rerouting,
                connection = connection,
                speedKmh = viewModel.speedKmh,
                onStop = {
                    viewModel.setNavigating(false)
                    WayglanceService.stop(context)
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .fillMaxWidth()
                    .padding(16.dp)
            )
        }
        AnimatedVisibility(
            visible = !navigating && !picking,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            RoutePlannerCard(
                modifier = Modifier.fillMaxWidth(),
                viewModel = viewModel,
                connection = connection,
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

        // The pin drops in at the map centre; its tip marks the exact point that will be chosen.
        AnimatedVisibility(
            visible = picking,
            enter = slideInVertically { -it * 2 } + fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = -(PIN_SIZE_DP * PIN_TIP_FRACTION - PIN_SIZE_DP / 2).dp)
        ) {
            Icon(
                Icons.Filled.Place,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(PIN_SIZE_DP.dp)
            )
        }
        AnimatedVisibility(
            visible = picking,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            PickOnMapCard(
                target = target,
                onCancel = { picking = false },
                onConfirm = {
                    val point = mapView.mapCenter
                    viewModel.choosePoint(target == FieldTarget.START, point.latitude, point.longitude)
                    picking = false
                }
            )
        }

        // Bottom-right corner, folded away behind one toggle by default so the map stays clear.
        if (!picking) Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = controlsShown,
                enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
                exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut()
            ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
            MapControl(Icons.Filled.Add, "Zoom in") { mapView.controller.zoomIn() }
            MapControl(Icons.Filled.Remove, "Zoom out") { mapView.controller.zoomOut() }
            MapControl(Icons.Filled.CenterFocusStrong, "Reset to default zoom", tint = MaterialTheme.colorScheme.primary) {
                mapView.controller.setZoom(Constants.MAP_DEFAULT_ZOOM)
                val resetPoint = mePoint(viewModel)
                    ?: viewModel.route?.points?.takeIf { it.isNotEmpty() }?.let { it[it.size / 2] }
                        ?.let { GeoPoint(it.lat, it.lon) }
                    ?: GeoPoint(Constants.FALLBACK_LAT, Constants.FALLBACK_LON)
                mapView.controller.animateTo(resetPoint)
            }
            MapControl(Icons.Filled.MyLocation, "Locate me", tint = MaterialTheme.colorScheme.primary) {
                mePoint(viewModel)?.let { mapView.controller.animateTo(it) }
            }
            }
            }
            val toggleTurn by animateFloatAsState(if (controlsShown) 180f else 0f, label = "controlsToggle")
            Surface(
                onClick = { controlsShown = !controlsShown },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.ExpandLess,
                        contentDescription = if (controlsShown) "Hide map controls" else "Show map controls",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.rotate(toggleTurn)
                    )
                }
            }
        }

        // Attribution sits between the OLED tile's home and the controls toggle, wrapping if tight.
        if (!picking) Text(
            "© OpenStreetMap contributors",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(start = OLED_TILE_WIDTH_DP.dp + 28.dp, bottom = 16.dp, end = 16.dp + 48.dp + 10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), CircleShape)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        )

        // The live OLED tile starts bottom-left and can be dragged anywhere on the map.
        if (!picking) OledPreviewTile(
            bitmap = oledBitmap,
            panel = settings.panelType,
            streaming = active,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
                .offset { IntOffset(tileX.roundToInt(), tileY.roundToInt()) }
                .onSizeChanged { tileSize = it }
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        moveTile(drag)
                    }
                }
        )
    }

    if (showSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = sheetState
        ) {
            // Focus the search field as soon as the sheet opens, so the keyboard comes up with it.
            val searchFocus = remember { FocusRequester() }
            val keyboard = LocalSoftwareKeyboardController.current
            LaunchedEffect(Unit) {
                withFrameNanos { }
                runCatching { searchFocus.requestFocus() }
                keyboard?.show()
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (target == FieldTarget.START) "Choose start" else "Choose destination",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { showSheet = false }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        viewModel.search(it)
                    },
                    placeholder = { Text("Search a street, place or landmark") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = {
                                query = ""
                                viewModel.search("")
                            }) { Icon(Icons.Filled.Cancel, contentDescription = "Clear") }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(searchFocus)
                )
                if (target == FieldTarget.START) {
                    SheetAction(Icons.Filled.MyLocation, "Use my location", "Start from where you are now") {
                        viewModel.useMyLocationAsStart()
                        showSheet = false
                    }
                }
                SheetAction(
                    Icons.Filled.Place,
                    "Choose on map",
                    if (target == FieldTarget.END) "Or long-press the map to drop a destination"
                    else "Drop a pin at the map centre"
                ) {
                    showSheet = false
                    picking = true
                }
                if (viewModel.searching) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                if (viewModel.results.isNotEmpty()) {
                    Text(
                        "Results",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(viewModel.results) { place ->
                        SearchResultCard(place) {
                            if (target == FieldTarget.START) viewModel.chooseStart(place)
                            else viewModel.chooseEnd(place)
                            showSheet = false
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

/** A tappable row in the place sheet: icon, title, hint and a chevron. */
@Composable
private fun SheetAction(icon: ImageVector, title: String, hint: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** A search result: the place name, with the rest of the address on a grey second line. */
@Composable
private fun SearchResultCard(place: Place, onClick: () -> Unit) {
    val name = place.displayName.substringBefore(',').trim()
    val address = place.displayName.substringAfter(',', "").trim()
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.Place,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (address.isNotEmpty()) {
                    Text(
                        address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
    connection: ConnectionState,
    active: Boolean,
    status: String,
    navigating: Boolean,
    onPickEnd: () -> Unit,
    onPickStart: () -> Unit,
    onStartNavigation: () -> Unit,
    onToggleStreaming: () -> Unit
) {
    // Collapsing hides the origin/destination fields so more of the map shows.
    var expanded by rememberSaveable { mutableStateOf(true) }
    val chevronTurn by animateFloatAsState(if (expanded) 0f else 180f, label = "plannerChevron")
    FloatingCard(modifier) {
        Column(
            modifier = Modifier
                .animateContentSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        Icons.Filled.Navigation,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text("Wayglance", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                ConnectionPill(connection)
                IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Filled.ExpandLess,
                        contentDescription = if (expanded) "Collapse route" else "Expand route",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.rotate(chevronTurn)
                    )
                }
            }

            // Both states live in one child so the column's spacing doesn't count the hidden one.
            Column {
            AnimatedVisibility(
                visible = !expanded,
                enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
            ) {
                CollapsedRoute(
                    origin = viewModel.start?.displayName ?: "Your location",
                    destination = viewModel.end?.displayName ?: "Where to?",
                    summary = viewModel.route?.let { routeSummary(it.distance, it.duration) },
                    onClick = { expanded = true }
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Origin and destination, joined by a dotted line like a route.
            Box {
                val connector = MaterialTheme.colorScheme.outlineVariant
                Canvas(
                    Modifier
                        .matchParentSize()
                        .padding(start = 25.dp, top = 30.dp, bottom = 30.dp)
                ) {
                    drawLine(
                        color = connector,
                        start = Offset(0f, 0f),
                        end = Offset(0f, size.height),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 5.dp.toPx()))
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlaceRow(
                        icon = Icons.Filled.MyLocation,
                        label = "Origin",
                        text = viewModel.start?.displayName ?: "Your location",
                        placeholder = false,
                        emphasised = false,
                        onClick = onPickStart
                    )
                    PlaceRow(
                        icon = Icons.Filled.Flag,
                        label = "Destination",
                        text = viewModel.end?.displayName ?: "Where to?",
                        placeholder = viewModel.end == null,
                        emphasised = true,
                        onClick = onPickEnd,
                        onClear = if (viewModel.end != null) viewModel::clearEnd else null
                    )
                }
            }

            viewModel.route?.let { route ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Route,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        routeSummary(route.distance, route.duration),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
            }
            }
            }

            if (viewModel.routing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            viewModel.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            // With no destination yet, the main action is choosing one.
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val buttonModifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                val buttonPadding = PaddingValues(horizontal = 12.dp)
                if (viewModel.route != null) {
                    Button(
                        onClick = onStartNavigation,
                        enabled = !navigating,
                        shape = MaterialTheme.shapes.small,
                        contentPadding = buttonPadding,
                        modifier = buttonModifier
                    ) { ButtonContent(Icons.Filled.Navigation, "Navigate") }
                } else {
                    Button(
                        onClick = onPickEnd,
                        shape = MaterialTheme.shapes.small,
                        contentPadding = buttonPadding,
                        modifier = buttonModifier
                    ) { ButtonContent(Icons.Filled.AltRoute, "Set route") }
                }
                OutlinedButton(
                    onClick = onToggleStreaming,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    contentPadding = buttonPadding,
                    modifier = buttonModifier
                ) {
                    ButtonContent(
                        if (active) Icons.Filled.StopScreenShare else Icons.Filled.ScreenshotMonitor,
                        if (active) "Stop OLED" else "Show on OLED",
                        iconTint = if (active) LocalContentColor.current else WayglanceTheme.colors.accent
                    )
                }
            }
            if (expanded && status.isNotBlank()) {
                Text(
                    status,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun routeSummary(distanceM: Double, durationS: Double): String =
    "${"%.1f".format(distanceM / 1000)} km · ${(durationS / 60).toInt()} min"

/** One-line origin → destination shown while the planner is collapsed; tap to expand. */
@Composable
private fun CollapsedRoute(origin: String, destination: String, summary: String?, onClick: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.MyLocation,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(6.dp))
            Text(
                origin,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                Icons.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .size(16.dp),
                tint = MaterialTheme.colorScheme.outline
            )
            Icon(
                Icons.Filled.Flag,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(6.dp))
            Text(
                destination,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        if (summary != null) {
            Text(summary, style = MonoSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Bottom card shown while picking a point on the map. */
@Composable
private fun PickOnMapCard(target: FieldTarget, onCancel: () -> Unit, onConfirm: () -> Unit) {
    FloatingCard(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (target == FieldTarget.START) "Choose origin" else "Choose destination",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                "Move the map until the pin sits on the place.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val buttonModifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                OutlinedButton(
                    onClick = onCancel,
                    shape = MaterialTheme.shapes.small,
                    modifier = buttonModifier
                ) { Text("Cancel") }
                Button(
                    onClick = onConfirm,
                    shape = MaterialTheme.shapes.small,
                    modifier = buttonModifier
                ) { ButtonContent(Icons.Filled.Check, "Set here") }
            }
        }
    }
}

/** Pick-on-map pin size, and where its tip sits as a fraction of the icon height. */
private const val PIN_SIZE_DP = 44f
private const val PIN_TIP_FRACTION = 0.92f

/** Translucent card floating over the map, with the design's soft shadow. */
@Composable
private fun FloatingCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
        content = content
    )
}

@Composable
private fun ButtonContent(icon: ImageVector, text: String, iconTint: Color = LocalContentColor.current) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = iconTint)
    Spacer(Modifier.width(8.dp))
    Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun PlaceRow(
    icon: ImageVector,
    label: String,
    text: String,
    placeholder: Boolean,
    emphasised: Boolean,
    onClick: () -> Unit,
    onClear: (() -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(
                    if (emphasised) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                )
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (emphasised) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (placeholder) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
            )
        }
        if (onClear != null) {
            IconButton(onClick = onClear) {
                Icon(Icons.Filled.Close, contentDescription = "Clear destination", tint = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

/** Round 48dp map button on a translucent surface. */
@Composable
private fun MapControl(
    icon: ImageVector,
    description: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
        modifier = Modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = tint)
        }
    }
}

/**
 * The live OLED frame in a bezel like the physical module. The image is the exact frame sent to
 * the board, scaled with no smoothing; labels sit in the header, never on the frame.
 */
@Composable
private fun OledPreviewTile(
    bitmap: ImageBitmap?,
    panel: PanelType,
    streaming: Boolean,
    modifier: Modifier = Modifier
) {
    val brand = WayglanceTheme.colors
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .width(OLED_TILE_WIDTH_DP.dp)
            .shadow(12.dp, OledBezelShape)
            .clip(OledBezelShape)
            .background(brand.oledScreen)
            .border(2.dp, brand.oledBezel, OledBezelShape)
            .padding(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val pulse = rememberInfiniteTransition(label = "oledPulse")
            val alpha by pulse.animateFloat(
                initialValue = 0.35f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(STREAM_PULSE_MS / 2), RepeatMode.Reverse),
                label = "oledPulseAlpha"
            )
            Box(
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(brand.accent.copy(alpha = if (streaming) alpha else 0.35f))
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "OLED view",
                style = MonoSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                color = brand.oledPixel,
                modifier = Modifier.weight(1f)
            )
            Text(
                "${panel.width}×${panel.height}",
                style = MonoSmall.copy(fontSize = 9.sp),
                color = brand.oledPixel.copy(alpha = 0.55f)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(panel.aspect)
                .clip(RoundedCornerShape(6.dp))
                .background(PanelOff)
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "OLED frame preview",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds,
                    filterQuality = FilterQuality.None
                )
            } else {
                Text(
                    "…",
                    modifier = Modifier.align(Alignment.Center),
                    color = brand.oledPixel.copy(alpha = 0.5f)
                )
            }
        }
    }
}

/** Capture box decoration: faint fill, thin outline, corner brackets and a centre mark. */
private fun DrawScope.drawCaptureBox(accent: Color) {
    val corner = CornerRadius(4.dp.toPx())
    drawRoundRect(accent.copy(alpha = 0.08f), cornerRadius = corner)
    drawRoundRect(accent.copy(alpha = 0.7f), cornerRadius = corner, style = Stroke(1.5.dp.toPx()))

    val bracket = 10.dp.toPx()
    val stroke = 3.dp.toPx()
    val w = size.width
    val h = size.height
    listOf(
        Offset(0f, 0f) to Offset(1f, 1f),
        Offset(w, 0f) to Offset(-1f, 1f),
        Offset(0f, h) to Offset(1f, -1f),
        Offset(w, h) to Offset(-1f, -1f)
    ).forEach { (corner, dir) ->
        drawLine(accent, corner, corner + Offset(dir.x * bracket, 0f), stroke, StrokeCap.Square)
        drawLine(accent, corner, corner + Offset(0f, dir.y * bracket), stroke, StrokeCap.Square)
    }

    val mark = 5.dp.toPx()
    val c = center
    drawLine(accent, c - Offset(mark, 0f), c + Offset(mark, 0f), 1.5.dp.toPx())
    drawLine(accent, c - Offset(0f, mark), c + Offset(0f, mark), 1.5.dp.toPx())
}

/**
 * Dark map tiles: invert brightness, rotate hue back so water stays blue and parks green, then dim
 * slightly so the map sits under the UI rather than glaring.
 */
private fun darkTilesFilter(): ColorMatrixColorFilter {
    val matrix = ColorMatrix(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    matrix.postConcat(
        ColorMatrix(
            floatArrayOf(
                -0.574f, 1.430f, 0.144f, 0f, 0f,
                0.426f, 0.430f, 0.144f, 0f, 0f,
                0.426f, 1.430f, -0.856f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    matrix.postConcat(ColorMatrix().apply { setScale(0.85f, 0.85f, 0.85f, 1f) })
    return ColorMatrixColorFilter(matrix)
}

private const val STREAM_PULSE_MS = 1600
private const val OLED_TILE_WIDTH_DP = 168

@Composable
private fun NavigationBanner(
    info: NavInfo?,
    rerouting: Boolean,
    connection: ConnectionState,
    speedKmh: Double,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    FloatingCard(modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ConnectionPill(connection)
                Spacer(Modifier.weight(1f))
                Icon(
                    Icons.Filled.Speed,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
                Spacer(Modifier.width(4.dp))
                Text("${speedKmh.toInt()} km/h", style = MonoSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        imageVector = turnIcon(info?.turn),
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (rerouting) "Rerouting" else info?.distText ?: "—",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        if (rerouting) "Off route, finding a new way…" else info?.instruction ?: "Following your route",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = onStop,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { ButtonContent(Icons.Filled.Close, "Stop") }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Timer,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "${formatDistance(info?.remainingM ?: 0.0)} remaining · ${info?.etaMin ?: 0} min",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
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
