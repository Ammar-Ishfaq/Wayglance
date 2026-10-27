package com.ammarishfaq.wayglance.ui.screens.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
    val tabs = listOf("Map", "OLED Demo", "Settings")
    
    Scaffold(
        topBar = { TopAppBar(title = { Text("Wayglance") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }
            Box(modifier = Modifier.fillMaxSize()) {
                when (selectedTab) {
                    0 -> PreviewScreenContent()
                    1 -> DemoScreenContent()
                    2 -> SettingsScreenContent()
                }
            }
        }
    }
}
