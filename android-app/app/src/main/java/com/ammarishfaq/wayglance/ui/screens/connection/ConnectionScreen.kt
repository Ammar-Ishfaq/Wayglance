package com.ammarishfaq.wayglance.ui.screens.connection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ammarishfaq.wayglance.core.common.Constants
import com.ammarishfaq.wayglance.data.remote.discovery.FoundDevice
import com.ammarishfaq.wayglance.data.remote.ws.ConnectionState
import com.ammarishfaq.wayglance.data.remote.ws.DeviceSocket
import com.ammarishfaq.wayglance.ui.components.ErrorNote
import com.ammarishfaq.wayglance.ui.components.FieldLabel
import com.ammarishfaq.wayglance.ui.components.PairingCodeField
import com.ammarishfaq.wayglance.ui.screens.settings.SettingsViewModel
import com.ammarishfaq.wayglance.ui.theme.MonoSmall
import com.ammarishfaq.wayglance.ui.theme.WayglanceTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectionScreen(
    onEnter: () -> Unit,
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    connectionViewModel: ConnectionViewModel = hiltViewModel()
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val state by connectionViewModel.state.collectAsStateWithLifecycle()
    val scanning by connectionViewModel.scanning.collectAsStateWithLifecycle()
    val found by connectionViewModel.found.collectAsStateWithLifecycle()

    // Seed from the saved settings; re-seeds once DataStore delivers the persisted value.
    var host by remember(settings.deviceHost) { mutableStateOf(settings.deviceHost) }
    var port by remember(settings.devicePort) { mutableStateOf(settings.devicePort.toString()) }
    var code by remember(settings.devicePairingCode) { mutableStateOf(settings.devicePairingCode) }

    LaunchedEffect(state) {
        if (state is ConnectionState.Connected) {
            settingsViewModel.setDevice(host.trim(), port.toIntOrNull() ?: Constants.DEFAULT_WS_PORT, code.trim())
            onEnter()
        }
    }

    // A single board found: fill it in so the user only has to type the code.
    LaunchedEffect(found) {
        found?.singleOrNull()?.let {
            host = it.host
            port = it.port.toString()
        }
    }

    val connecting = state is ConnectionState.Connecting
    val error = (state as? ConnectionState.Error)?.message
    val codeError = error == DeviceSocket.WRONG_CODE || error == DeviceSocket.LOCKED

    Scaffold(
        topBar = { TopAppBar(title = { Text("Connect board") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BoardHero()
            Spacer(Modifier.height(16.dp))
            Text(
                "Power on the Wayglance board on the same WiFi. Its IP and 6-digit pairing code " +
                    "are shown on the OLED.",
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(20.dp))

            OutlinedButton(
                onClick = { connectionViewModel.findDevices() },
                enabled = !scanning,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                if (scanning) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.Radar, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(if (scanning) "Searching…" else "Find device on WiFi")
            }
            found?.let { devices ->
                Spacer(Modifier.height(12.dp))
                if (devices.isEmpty()) {
                    Text(
                        "No board found. Check it is on the same WiFi, or type the IP from the OLED.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                } else if (devices.size > 1) {
                    FoundDevices(devices) { device ->
                        host = device.host
                        port = device.port.toString()
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                FieldLabel("Device IP or hostname")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it },
                        placeholder = { Text("e.g. 192.168.1.42") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = port,
                        onValueChange = { input -> port = input.filter { it.isDigit() } },
                        placeholder = { Text("81") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(88.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FieldLabel("6-digit pairing code", Modifier.weight(1f))
                    Text(
                        "Shown on the OLED",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
                PairingCodeField(
                    code = code,
                    onCodeChange = { code = it },
                    isError = codeError,
                    modifier = Modifier.fillMaxWidth()
                )
                // Only failures need saying here; progress is on the button.
                error?.let {
                    Spacer(Modifier.height(12.dp))
                    ErrorNote(
                        if (codeError) it else "Couldn't connect: $it",
                        Icons.Filled.ErrorOutline
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    connectionViewModel.connect(
                        host.trim(),
                        port.toIntOrNull() ?: Constants.DEFAULT_WS_PORT,
                        code.trim()
                    )
                },
                enabled = host.isNotBlank() && code.length == 6 && !connecting,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
            ) {
                if (connecting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(if (connecting) "Connecting…" else "Connect")
            }
            TextButton(onClick = onEnter, modifier = Modifier.fillMaxWidth()) {
                Text("Skip for now")
            }
            Spacer(Modifier.height(16.dp))
            Text(
                Constants.MAP_CREDITS,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** Board icon on a tinted tile with a small WiFi badge. */
@Composable
private fun BoardHero() {
    Box {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(80.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Filled.DeveloperBoard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                )
            }
        }
        Surface(
            shape = CircleShape,
            color = WayglanceTheme.colors.accent,
            modifier = Modifier
                .size(28.dp)
                .align(Alignment.BottomEnd)
                .offset(x = 6.dp, y = 6.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Filled.Wifi,
                    contentDescription = null,
                    tint = WayglanceTheme.colors.onAccent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/** Boards found on the network, each with a "Use" action that fills in the fields. */
@Composable
private fun FoundDevices(devices: List<FoundDevice>, onUse: (FoundDevice) -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Text(
                "Nearby boards (${devices.size} found)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            devices.forEachIndexed { index, device ->
                if (index > 0) HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Router,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(device.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "${device.host}:${device.port}",
                            style = MonoSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { onUse(device) }) { Text("Use") }
                }
            }
        }
    }
}
