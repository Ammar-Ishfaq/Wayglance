package com.ammarishfaq.wayglance.ui.screens.preview

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ammarishfaq.wayglance.data.remote.api.OsmApi
import com.ammarishfaq.wayglance.data.repository.RouteRepositoryImpl
import com.ammarishfaq.wayglance.domain.model.Place
import com.ammarishfaq.wayglance.domain.model.Route
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Polyline

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewScreenContent() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val repo = remember { RouteRepositoryImpl(OsmApi()) }
    
    val mapView = remember { 
        Configuration.getInstance().userAgentValue = context.packageName
        Configuration.getInstance().load(context, context.getSharedPreferences("osmdroid", 0))
        MapView(context) 
    }
    
    var showDirections by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var fromText by remember { mutableStateOf("Your location") }
    var toText by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<Place>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var currentLocation by remember { mutableStateOf<GeoPoint?>(null) }
    var route by remember { mutableStateOf<Route?>(null) }
    var routeLine by remember { mutableStateOf<Polyline?>(null) }
    var isRouting by remember { mutableStateOf(false) }
    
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
    
    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        ) {
            try {
                fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
                    location?.let {
                        val gp = GeoPoint(it.latitude, it.longitude)
                        currentLocation = gp
                        mapView.controller.setCenter(gp)
                        mapView.controller.setZoom(17.0)
                    }
                }
            } catch (e: Exception) {}
        }
    }
    
    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        AndroidView(
            factory = { ctx ->
                mapView.apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    isTilesScaledToDpi = true
                    controller.setZoom(16.0)
                    controller.setCenter(GeoPoint(31.5204, 74.3587))
                    minZoomLevel = 3.0
                    maxZoomLevel = 19.0
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(16.dp)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDirections = true },
                shape = RoundedCornerShape(24.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Search, contentDescription = null)
                    Spacer(modifier = Modifier.padding(8.dp))
                    Text(if (route == null) "Where to?" else "Route: ${(route!!.distance / 1000).toString().take(4)} km • ${(route!!.duration / 60).toInt()} min")
                }
            }
        }
        
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
        ) {
            Text("Map data: © OpenStreetMap contributors")
        }
    }
    
    if (showDirections) {
        ModalBottomSheet(
            onDismissRequest = { showDirections = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Directions", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = fromText,
                    onValueChange = { fromText = it },
                    label = { Text("From") },
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = true
                )
                OutlinedTextField(
                    value = toText,
                    onValueChange = { 
                        toText = it
                        if (it.length > 2) {
                            scope.launch {
                                isSearching = true
                                delay(300)
                                searchResults = repo.searchPlaces(it)
                                isSearching = false
                            }
                        } else {
                            searchResults = emptyList()
                        }
                    },
                    label = { Text("To") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (isSearching) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                }
                LazyColumn(modifier = Modifier.height(200.dp)) {
                    items(searchResults) { place ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    scope.launch {
                                        isRouting = true
                                        val start = currentLocation ?: GeoPoint(31.5204, 74.3587)
                                        route = repo.getRoute(start.latitude, start.longitude, place.lat, place.lon)
                                        route?.let { r ->
                                            routeLine?.let { mapView.overlays.remove(it) }
                                            routeLine = Polyline().apply {
                                                setPoints(r.points.map { GeoPoint(it.lat, it.lon) })
                                                outlinePaint.color = android.graphics.Color.BLUE
                                                outlinePaint.strokeWidth = 12f
                                            }
                                            mapView.overlays.add(routeLine)
                                            mapView.invalidate()
                                            if (r.points.isNotEmpty()) {
                                                mapView.controller.zoomToSpan(
                                                    (r.points.maxOf { it.lat } - r.points.minOf { it.lat }),
                                                    (r.points.maxOf { it.lon } - r.points.minOf { it.lon })
                                                )
                                                mapView.controller.animateTo(GeoPoint(r.points[r.points.size/2].lat, r.points[r.points.size/2].lon))
                                            }
                                        }
                                        isRouting = false
                                        showDirections = false
                                    }
                                }
                        ) {
                            Text(place.displayName, modifier = Modifier.padding(12.dp), maxLines = 2)
                        }
                    }
                }
                if (isRouting) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.padding(8.dp))
                        Text("Calculating route...")
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
