package com.ammarishfaq.wayglance.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.ammarishfaq.wayglance.data.remote.ws.ConnectionState
import com.ammarishfaq.wayglance.ui.theme.WayglanceTheme

/** Board link status: a coloured dot that eases between states, a label and a WiFi glyph. */
@Composable
fun ConnectionPill(state: ConnectionState, modifier: Modifier = Modifier) {
    val brand = WayglanceTheme.colors
    val (target, label) = when (state) {
        is ConnectionState.Connected -> brand.success to "Connected"
        is ConnectionState.Connecting -> brand.warning to "Connecting…"
        is ConnectionState.Error -> MaterialTheme.colorScheme.error to "Error"
        ConnectionState.Disconnected -> MaterialTheme.colorScheme.outline to "Offline"
    }
    val dot by animateColorAsState(target, tween(STATE_CHANGE_MS), label = "connectionDot")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dot)
        )
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.width(4.dp))
        Icon(
            if (state is ConnectionState.Connected) Icons.Filled.Wifi else Icons.Filled.WifiOff,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = MaterialTheme.colorScheme.outline
        )
    }
}

private const val STATE_CHANGE_MS = 120
