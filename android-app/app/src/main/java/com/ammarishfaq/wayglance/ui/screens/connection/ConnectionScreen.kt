package com.ammarishfaq.wayglance.ui.screens.connection

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Router
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import com.ammarishfaq.wayglance.data.remote.ws.ConnectionState
import com.ammarishfaq.wayglance.ui.screens.settings.SettingsViewModel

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

    Scaffold(
        topBar = { TopAppBar(title = { Text("Connect to device") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Filled.Router,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "Power on the Wayglance board on the same WiFi. Its IP and 6-digit pairing code " +
                    "are shown on the OLED.",
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = { connectionViewModel.findDevices() },
                enabled = !scanning,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (scanning) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.size(8.dp))
                }
                Text(if (scanning) "Searching…" else "Find device on WiFi")
            }
            found?.let { devices ->
                if (devices.isEmpty()) {
                    Text(
                        "No board found. Check it is on the same WiFi, or type the IP from the OLED.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                } else if (devices.size > 1) {
                    devices.forEach { device ->
                        TextButton(onClick = {
                            host = device.host
                            port = device.port.toString()
                        }) { Text("${device.name} · ${device.host}") }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("Device IP / host") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = port,
                    onValueChange = { input -> port = input.filter { it.isDigit() } },
                    label = { Text("Port") },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(96.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = code,
                onValueChange = { input -> code = input.filter { it.isDigit() }.take(6) },
                label = { Text("Pairing code (on the OLED)") },
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    connectionViewModel.connect(
                        host.trim(),
                        port.toIntOrNull() ?: Constants.DEFAULT_WS_PORT,
                        code.trim()
                    )
                },
                enabled = host.isNotBlank() && code.length == 6 && !connecting,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (connecting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.size(8.dp))
                }
                Text(if (connecting) "Connecting…" else "Connect")
            }
            // Only failures need saying here; progress is on the button.
            (state as? ConnectionState.Error)?.let { error ->
                Spacer(Modifier.height(8.dp))
                Text(
                    "Couldn't connect: ${error.message}",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onEnter, modifier = Modifier.fillMaxWidth()) {
                Text("Skip for now")
            }
            Spacer(Modifier.height(24.dp))
            Text(
                Constants.MAP_CREDITS,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
