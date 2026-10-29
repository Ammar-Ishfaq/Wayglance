package com.ammarishfaq.wayglance.ui.screens.oled

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ammarishfaq.wayglance.core.common.Constants
import com.ammarishfaq.wayglance.data.remote.ws.ConnectionState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PanelOn = Color(0xFFBBDDFF)
private val PanelOff = Color(0xFF05070A)

@Composable
fun OledPreviewScreenContent(
    viewModel: OledViewModel = hiltViewModel()
) {
    val frame by viewModel.frame.collectAsStateWithLifecycle()
    val instruction by viewModel.instruction.collectAsStateWithLifecycle()
    val updatedAt by viewModel.updatedAt.collectAsStateWithLifecycle()
    val connection by viewModel.connection.collectAsStateWithLifecycle()
    val rendering by viewModel.rendering.collectAsStateWithLifecycle()

    val bitmap = remember(frame) { frame?.let { decodeFrame(it) } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("On the OLED", style = MaterialTheme.typography.titleMedium)
        Text(
            "Exactly the 128x64 1-bit frame being pushed to the NodeMCU.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f)
                .clip(RoundedCornerShape(14.dp))
                .background(PanelOff)
                .border(3.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "OLED frame preview",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds,
                    filterQuality = FilterQuality.None
                )
            } else {
                Text(
                    "Waiting for a frame…",
                    modifier = Modifier.align(Alignment.Center),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${Constants.OLED_WIDTH} x ${Constants.OLED_HEIGHT} • 1-bit • " +
                    (frame?.let { "${it.size} bytes" } ?: "no frame"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (instruction.isNotBlank()) {
            Text("Next: $instruction", style = MaterialTheme.typography.bodyMedium)
        }

        Text(
            connectionLabel(connection),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (updatedAt > 0) {
            Text(
                "Updated ${timeFormat.format(Date(updatedAt))}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        OutlinedButton(
            onClick = { viewModel.renderPreview() },
            enabled = !rendering
        ) {
            Text(if (rendering) "Rendering…" else "Render preview now")
        }
        Text(
            "Rendering locally shows the frame for the current route and settings, even before you connect.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.width(8.dp))
        Text(
            "Map data: © OpenStreetMap contributors",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

private fun decodeFrame(bytes: ByteArray): ImageBitmap? {
    val width = Constants.OLED_WIDTH
    val height = Constants.OLED_HEIGHT
    if (bytes.size < (width * height) / 8) return null
    val on = PanelOn.toArgb()
    val off = PanelOff.toArgb()
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
        for (x in 0 until width) {
            val index = y * width + x
            val lit = ((bytes[index / 8].toInt() shr (x % 8)) and 1) == 1
            pixels[index] = if (lit) on else off
        }
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
}

private fun connectionLabel(state: ConnectionState): String = when (state) {
    is ConnectionState.Connected -> "Device: connected to ${state.host}:${state.port}"
    is ConnectionState.Connecting -> "Device: connecting…"
    is ConnectionState.Error -> "Device: ${state.message}"
    else -> "Device: not connected (preview only)"
}
