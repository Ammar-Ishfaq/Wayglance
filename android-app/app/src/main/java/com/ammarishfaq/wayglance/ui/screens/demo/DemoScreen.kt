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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DemoScreen(onBack: () -> Unit) {
    var step by remember { mutableStateOf(0) }
    
    LaunchedEffect(Unit) {
        while (true) {
            delay(2500)
            step = (step + 1) % 3
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("OLED Demo (128x64)") },
                navigationIcon = { IconButton(onClick = onBack) { Text("<") } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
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
}

@Composable
fun MapViewDemo() {
    Box(
        modifier = Modifier
            .size(504.dp, 248.dp)
            .drawBehind {
                val gridColor = Color(0xFF00FF00)
                drawLine(gridColor, Offset(0f, 124f), Offset(504f, 124f), strokeWidth = 3f)
                drawLine(gridColor, Offset(252f, 0f), Offset(252f, 248f), strokeWidth = 3f)
                drawLine(gridColor, Offset(100f, 60f), Offset(400f, 180f), strokeWidth = 2f)
                drawRect(Color(0xFF00FF00).copy(alpha = 0.3f), Offset(50f, 30f), Size(60f, 40f))
                drawRect(Color(0xFF00FF00).copy(alpha = 0.3f), Offset(350f, 150f), Size(80f, 60f))
                drawCircle(Color(0xFF00FF00), radius = 6f, center = Offset(252f, 124f))
            }
    )
}

@Composable
fun TextNavDemo() {
    Column(
        modifier = Modifier
            .size(504.dp, 248.dp)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.width(488.dp)) {
            Text("52 km/h", color = Color(0xFF00FF00), fontFamily = FontFamily.Monospace, fontSize = 20.sp)
            Text("87° NE", color = Color(0xFF00FF00), fontFamily = FontFamily.Monospace, fontSize = 20.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Text("150 m", color = Color(0xFF00FF00), fontFamily = FontFamily.Monospace, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("← LEFT", color = Color(0xFF00FF00), fontFamily = FontFamily.Monospace, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text("Main Street", color = Color(0xFF00FF00), fontFamily = FontFamily.Monospace, fontSize = 24.sp)
        Text("Next: Oak Avenue", color = Color(0xFF00FF00), fontFamily = FontFamily.Monospace, fontSize = 18.sp)
    }
}

@Composable
fun MapWithOverlayDemo() {
    Box(
        modifier = Modifier
            .size(504.dp, 248.dp)
            .drawBehind {
                val gridColor = Color(0xFF00FF00)
                drawLine(gridColor, Offset(0f, 124f), Offset(504f, 124f), strokeWidth = 3f)
                drawLine(gridColor, Offset(252f, 0f), Offset(350f, 124f), strokeWidth = 3f)
                drawCircle(Color(0xFF00FF00), radius = 6f, center = Offset(252f, 124f))
            }
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text("← 150m", color = Color(0xFF00FF00), fontFamily = FontFamily.Monospace, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(160.dp))
            Text("Main St", color = Color(0xFF00FF00), fontFamily = FontFamily.Monospace, fontSize = 18.sp)
            Text("52 km/h", color = Color(0xFF00FF00), fontFamily = FontFamily.Monospace, fontSize = 16.sp)
        }
    }
}
