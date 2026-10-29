package com.ammarishfaq.wayglance.ui.screens.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ammarishfaq.wayglance.data.remote.ws.ConnectionState
import com.ammarishfaq.wayglance.ui.screens.connection.ConnectionViewModel
import com.ammarishfaq.wayglance.ui.screens.oled.OledPreviewScreenContent
import com.ammarishfaq.wayglance.ui.screens.preview.PreviewScreenContent
import com.ammarishfaq.wayglance.ui.screens.settings.SettingsScreenContent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainTabsScreen(
    connectionViewModel: ConnectionViewModel = hiltViewModel()
) {
    var selectedTab by remember { mutableStateOf(0) }
    val state by connectionViewModel.state.collectAsStateWithLifecycle()
    val tabs = listOf(
        "Map" to Icons.Default.Home,
        "OLED" to Icons.Default.Info,
        "Settings" to Icons.Default.Settings
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Wayglance") },
                actions = { ConnectionStatus(state) }
            )
        },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, (title, icon) ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, contentDescription = title) },
                        label = { Text(title) }
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> PreviewScreenContent()
                1 -> OledPreviewScreenContent()
                2 -> SettingsScreenContent()
            }
        }
    }
}

@Composable
private fun ConnectionStatus(state: ConnectionState) {
    val (color, label) = when (state) {
        is ConnectionState.Connected -> MaterialTheme.colorScheme.primary to "Connected"
        is ConnectionState.Connecting -> MaterialTheme.colorScheme.tertiary to "Connecting"
        is ConnectionState.Error -> MaterialTheme.colorScheme.error to "Error"
        else -> MaterialTheme.colorScheme.outline to "Offline"
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(end = 16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color.Unspecified)
    }
}
