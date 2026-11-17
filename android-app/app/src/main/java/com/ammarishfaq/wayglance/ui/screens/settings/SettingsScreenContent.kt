package com.ammarishfaq.wayglance.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ammarishfaq.wayglance.core.common.Constants
import com.ammarishfaq.wayglance.domain.model.PanelType
import com.ammarishfaq.wayglance.domain.model.ThemeMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreenContent(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var host by remember(settings.deviceHost) { mutableStateOf(settings.deviceHost) }
    var port by remember(settings.devicePort) { mutableStateOf(settings.devicePort.toString()) }
    var pairingCode by remember(settings.devicePairingCode) { mutableStateOf(settings.devicePairingCode) }
    var tileUrl by remember(settings.tileUrlTemplate) { mutableStateOf(settings.tileUrlTemplate) }
    var tileAttribution by remember(settings.tileAttribution) { mutableStateOf(settings.tileAttribution) }
    var geocodeUrl by remember(settings.geocodeBaseUrl) { mutableStateOf(settings.geocodeBaseUrl) }
    var routeUrl by remember(settings.routeBaseUrl) { mutableStateOf(settings.routeBaseUrl) }
    var userAgent by remember(settings.userAgent) { mutableStateOf(settings.userAgent) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitle("Appearance")
        Text("Theme", style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = settings.themeMode == mode,
                    onClick = { viewModel.setThemeMode(mode) },
                    label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                )
            }
        }

        HorizontalDivider()

        SectionTitle("Device")
        OutlinedTextField(
            value = host,
            onValueChange = { host = it },
            label = { Text("NodeMCU IP / host") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = port,
            onValueChange = { input -> port = input.filter { it.isDigit() } },
            label = { Text("WebSocket port") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = pairingCode,
            onValueChange = { input -> pairingCode = input.filter { it.isDigit() }.take(6) },
            label = { Text("Pairing code (on the OLED)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = {
            viewModel.setDevice(host.trim(), port.toIntOrNull() ?: Constants.DEFAULT_WS_PORT, pairingCode.trim())
        }) { Text("Save device") }

        HorizontalDivider()

        SectionTitle("Map & rendering")
        Text("OLED panel", style = MaterialTheme.typography.bodyMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PanelType.entries.forEach { panel ->
                FilterChip(
                    selected = settings.panelType == panel,
                    onClick = { viewModel.setPanelType(panel) },
                    label = { Text(panel.label) }
                )
            }
        }
        Text(
            "1-bit panels (0.96\" 128x64, 0.91\" 128x32) draw roads and the route as crisp lines " +
                "from vector tiles. 128x128 grey (SSD1327) shows the full map with 16 shades.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Invert for OLED", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Dark background, bright map lines (recommended for OLED).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = settings.invertDither, onCheckedChange = { viewModel.setInvertDither(it) })
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Dither map (detail)", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Off = crisp vector lines (recommended). On = dithered raster map: more tones but looks like dots.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = settings.ditherMap, onCheckedChange = { viewModel.setDitherMap(it) })
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Auto-send while navigating", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Keeps pushing frames to the OLED while the app is in the background.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = settings.autoSend, onCheckedChange = { viewModel.setAutoSend(it) })
        }

        HorizontalDivider()

        SectionTitle("Endpoints (commercial safety)")
        Text(
            "Defaults point at the public OpenStreetMap tile server, Nominatim and the OSRM demo server. " +
                "These are DEV-ONLY and not licensed for production or commercial traffic. " +
                "Configure your own self-hosted or licensed endpoints before shipping.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
        OutlinedTextField(
            value = tileUrl,
            onValueChange = { tileUrl = it },
            label = { Text("Tile URL template ({z}/{x}/{y})") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = tileAttribution,
            onValueChange = { tileAttribution = it },
            label = { Text("Tile attribution") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = geocodeUrl,
            onValueChange = { geocodeUrl = it },
            label = { Text("Geocoding base URL (Nominatim-compatible)") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = routeUrl,
            onValueChange = { routeUrl = it },
            label = { Text("Routing base URL (OSRM-compatible)") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = userAgent,
            onValueChange = { userAgent = it },
            label = { Text("HTTP User-Agent") },
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = {
            viewModel.setTileSource(tileUrl.trim(), tileAttribution.trim())
            viewModel.setGeocodeBaseUrl(geocodeUrl.trim())
            viewModel.setRouteBaseUrl(routeUrl.trim())
            viewModel.setUserAgent(userAgent.trim())
        }) { Text("Save endpoints") }

        HorizontalDivider()

        SectionTitle("Attribution & licence")
        Text(Constants.MAP_CREDITS)
        Text("No Google Maps SDK, tiles or MediaProjection is used.", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.width(8.dp))
    }
}
