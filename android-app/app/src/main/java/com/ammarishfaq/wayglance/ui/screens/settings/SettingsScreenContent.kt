package com.ammarishfaq.wayglance.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreenContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text("Wayglance - OSM Based")
        Text("Commercial Safe: OpenStreetMap only")
        Text("Map data: © OpenStreetMap contributors (ODbL)")
        Text("Routing: Use OSM-based routing (OSRM/Valhalla/self-hosted)")
        Text("No Google Maps SDK/tiles/MediaProjection")
        Text("Board: NodeMCU first, ESP32 later")
    }
}
