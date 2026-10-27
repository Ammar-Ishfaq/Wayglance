package com.ammarishfaq.wayglance.ui.screens.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Info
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
import com.ammarishfaq.wayglance.ui.screens.demo.DemoScreenContent
import com.ammarishfaq.wayglance.ui.screens.preview.PreviewScreenContent
import com.ammarishfaq.wayglance.ui.screens.settings.SettingsScreenContent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainTabsScreen() {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf(
        "Map" to Icons.Default.Home,
        "OLED Demo" to Icons.Default.Info,
        "Settings" to Icons.Default.Settings
    )
    
    Scaffold(
        topBar = { TopAppBar(title = { Text("Wayglance") }) },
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
                1 -> DemoScreenContent()
                2 -> SettingsScreenContent()
            }
        }
    }
}
