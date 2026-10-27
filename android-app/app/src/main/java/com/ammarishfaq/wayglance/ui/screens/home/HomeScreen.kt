package com.ammarishfaq.wayglance.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onPreview: () -> Unit,
    onSettings: () -> Unit,
    onDemo: () -> Unit
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Wayglance") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(onClick = onPreview, modifier = Modifier.fillMaxWidth()) {
                Text("Map Preview (128x64)")
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = onDemo, modifier = Modifier.fillMaxWidth()) {
                Text("OLED Demo Mode")
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = onSettings, modifier = Modifier.fillMaxWidth()) {
                Text("Settings")
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text("© OpenStreetMap contributors")
        }
    }
}
