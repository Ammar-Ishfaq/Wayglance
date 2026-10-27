package com.ammarishfaq.wayglance.ui.screens.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun DemoScreenContent() {
    var step by remember { mutableStateOf(0) }
    
    LaunchedEffect(Unit) {
        while (true) {
            delay(2500)
            step = (step + 1) % 3
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Mimics 128x64 monochrome OLED", color = Color.Gray)
        
        Box(
            modifier = Modifier
                .size(width = 512.dp, height = 256.dp)
                .background(Color(0xFF001100))
                .border(4.dp, Color(0xFF333333))
                .padding(4.dp)
        ) {
            when (step) {
                0 -> MapViewDemo()
                1 -> TextNavDemo()
                2 -> MapWithOverlayDemo()
            }
        }
        
        Text(
            when (step) {
                0 -> "Map Preview (OSM rendered)"
                1 -> "Text Navigation Fallback"
                2 -> "Map + Turn Overlay"
                else -> ""
            },
            fontWeight = FontWeight.Bold
        )
        
        Button(onClick = { step = (step + 1) % 3 }) {
            Text("Next Demo")
        }
        
        Text("© OpenStreetMap contributors", fontSize = 10.sp, color = Color.Gray)
    }
}
