package com.ammarishfaq.wayglance.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.ScreenshotMonitor
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ammarishfaq.wayglance.core.common.Constants
import com.ammarishfaq.wayglance.domain.model.PanelType
import com.ammarishfaq.wayglance.domain.model.ThemeMode
import com.ammarishfaq.wayglance.ui.components.FieldLabel
import com.ammarishfaq.wayglance.ui.components.PairingCodeField
import com.ammarishfaq.wayglance.ui.components.SectionCard
import com.ammarishfaq.wayglance.ui.components.SettingRow
import com.ammarishfaq.wayglance.ui.theme.MonoSmall
import com.ammarishfaq.wayglance.ui.theme.WayglanceTheme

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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionCard(Icons.Filled.Palette, "Appearance") {
            FieldLabel("Theme")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    ChoiceChip(
                        icon = themeIcon(mode),
                        label = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                        selected = settings.themeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        SectionCard(Icons.Filled.DeveloperBoard, "Device") {
            Column {
                FieldLabel("Host / IP")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = port,
                        onValueChange = { input -> port = input.filter { it.isDigit() } },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(88.dp)
                    )
                }
            }
            Column {
                FieldLabel("6-digit pairing code (on the OLED)")
                PairingCodeField(
                    code = pairingCode,
                    onCodeChange = { pairingCode = it },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            SaveButton("Save device") {
                viewModel.setDevice(host.trim(), port.toIntOrNull() ?: Constants.DEFAULT_WS_PORT, pairingCode.trim())
            }
        }

        SectionCard(Icons.Filled.ScreenshotMonitor, "OLED panel") {
            FieldLabel("Panel you flashed the firmware for")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PanelType.entries.forEach { panel ->
                    PanelOption(
                        panel = panel,
                        selected = settings.panelType == panel,
                        onClick = { viewModel.setPanelType(panel) }
                    )
                }
            }
            Text(
                "1-bit panels draw roads and the route as crisp lines from vector tiles. " +
                    "128x128 grey (SSD1327) shows the full map with 16 shades.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider()
            SettingRow("Invert for OLED", "Dark background, bright map lines (recommended for OLED).") {
                Switch(checked = settings.invertDither, onCheckedChange = { viewModel.setInvertDither(it) })
            }
            SettingRow(
                "Dither map",
                "Off = crisp vector lines (recommended). On = dithered raster map: more tones but looks like dots."
            ) {
                Switch(checked = settings.ditherMap, onCheckedChange = { viewModel.setDitherMap(it) })
            }
            SettingRow(
                "Auto-send while navigating",
                "Off = only send when you tap Send to OLED. On = keep pushing frames while the app is in the background."
            ) {
                Switch(checked = settings.autoSend, onCheckedChange = { viewModel.setAutoSend(it) })
            }
        }

        SectionCard(Icons.Filled.Dns, "Map servers") {
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    Icons.Filled.WarningAmber,
                    contentDescription = null,
                    tint = WayglanceTheme.colors.warning,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "The defaults are free public demo servers, not meant for heavy or commercial use. " +
                        "Point these at your own or a licensed service before distributing the app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            UrlField("Tile URL template ({z}/{x}/{y})", tileUrl) { tileUrl = it }
            UrlField("Tile attribution", tileAttribution) { tileAttribution = it }
            UrlField("Search (Nominatim-compatible)", geocodeUrl) { geocodeUrl = it }
            UrlField("Routing (OSRM-compatible)", routeUrl) { routeUrl = it }
            UrlField("HTTP User-Agent", userAgent) { userAgent = it }
            SaveButton("Save servers") {
                viewModel.setTileSource(tileUrl.trim(), tileAttribution.trim())
                viewModel.setGeocodeBaseUrl(geocodeUrl.trim())
                viewModel.setRouteBaseUrl(routeUrl.trim())
                viewModel.setUserAgent(userAgent.trim())
            }
        }

        SectionCard(Icons.Filled.Info, "About") {
            AboutRow("Version", appVersion())
            AboutRow("Licence", "GPL-3.0 (app and firmware)")
            Column {
                Text("Map data", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(2.dp))
                Text(
                    Constants.MAP_CREDITS,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "No Google Maps SDK, tiles, Play Services or screen capture is used.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

private fun themeIcon(mode: ThemeMode): ImageVector = when (mode) {
    ThemeMode.SYSTEM -> Icons.Filled.BrightnessAuto
    ThemeMode.LIGHT -> Icons.Filled.LightMode
    ThemeMode.DARK -> Icons.Filled.DarkMode
}

/** A pill-shaped single-choice button with an icon. */
@Composable
private fun ChoiceChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        selected = selected,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** One selectable panel: icon, resolution and the physical module it matches. */
@Composable
private fun PanelOption(panel: PanelType, selected: Boolean, onClick: () -> Unit) {
    val (icon, detail) = when (panel) {
        PanelType.MONO_128x64 -> Icons.Filled.Tv to "0.96\" SSD1306 / SH1106 (default)"
        PanelType.MONO_128x32 -> Icons.Filled.AspectRatio to "0.91\" SSD1306 strip"
        PanelType.GREY_128x128 -> Icons.Filled.CropSquare to "1.5\" SSD1327, 16 grey levels"
    }
    Surface(
        onClick = onClick,
        selected = selected,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(panel.label, style = MaterialTheme.typography.titleSmall)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (selected) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun UrlField(label: String, value: String, onChange: (String) -> Unit) {
    Column {
        FieldLabel(label)
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            textStyle = MonoSmall,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SaveButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = CircleShape,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text)
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(value, style = MonoSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun appVersion(): String {
    val context = LocalContext.current
    return remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull() ?: "-"
    }
}
