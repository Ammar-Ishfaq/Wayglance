package com.ammarishfaq.wayglance.ui.screens.connection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectionScreen(
    onConnected: () -> Unit,
    onSettings: () -> Unit
) {
    val ip = remember { mutableStateOf("192.168.1.100") }
    Scaffold(
        topBar = { TopAppBar(title = { Text("Map Watch - Connect") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Connect to NodeMCU (ws://IP:81)")
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = ip.value,
                onValueChange = { ip.value = it },
                label = { Text("NodeMCU IP") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onConnected, modifier = Modifier.fillMaxWidth()) {
                Text("Connect")
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = onSettings, modifier = Modifier.fillMaxWidth()) {
                Text("Settings & Attribution")
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text("© OpenStreetMap contributors", modifier = Modifier.padding(8.dp))
        }
    }
}
