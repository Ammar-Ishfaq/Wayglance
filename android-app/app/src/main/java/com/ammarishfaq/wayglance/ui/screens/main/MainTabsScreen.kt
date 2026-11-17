package com.ammarishfaq.wayglance.ui.screens.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.ScreenshotMonitor
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ammarishfaq.wayglance.ui.components.ConnectionPill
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
        "Map" to Icons.Filled.Map,
        "OLED" to Icons.Filled.ScreenshotMonitor,
        "Settings" to Icons.Filled.Tune
    )

    Scaffold(
        topBar = {
            // The map runs edge to edge with its own header in the route card.
            if (selectedTab != MAP_TAB) {
                TopAppBar(
                    title = { Text("Wayglance") },
                    actions = { ConnectionPill(state, Modifier.padding(end = 16.dp)) }
                )
            }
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
                .then(
                    if (selectedTab == MAP_TAB) Modifier.padding(bottom = padding.calculateBottomPadding())
                    else Modifier.padding(padding)
                )
        ) {
            when (selectedTab) {
                MAP_TAB -> PreviewScreenContent(connection = state)
                1 -> OledPreviewScreenContent()
                2 -> SettingsScreenContent()
            }
        }
    }
}

private const val MAP_TAB = 0
