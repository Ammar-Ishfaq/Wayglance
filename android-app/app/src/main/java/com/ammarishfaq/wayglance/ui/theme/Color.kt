package com.ammarishfaq.wayglance.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Palette from the Wayglance design system.

val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0B6E99),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE1F3FB),
    onPrimaryContainer = Color(0xFF042D40),
    secondary = Color(0xFF4C6358),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFE9DA),
    onSecondaryContainer = Color(0xFF0A1F16),
    tertiary = Color(0xFF7A5900),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDF9A),
    onTertiaryContainer = Color(0xFF261A00),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    background = Color.White,
    onBackground = Color(0xFF191C1E),
    surface = Color.White,
    onSurface = Color(0xFF191C1E),
    surfaceVariant = Color(0xFFF0F4F7),
    onSurfaceVariant = Color(0xFF40484C),
    outline = Color(0xFF70787D),
    outlineVariant = Color(0xFFC0C8CD),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFB),
    surfaceContainer = Color(0xFFF5F8FA),
    surfaceContainerHigh = Color(0xFFEAEFF2),
    surfaceContainerHighest = Color(0xFFE2E8EC)
)

val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF56C0E8),
    onPrimary = Color(0xFF00354C),
    primaryContainer = Color(0xFF074E6F),
    onPrimaryContainer = Color(0xFFBEE8FA),
    secondary = Color(0xFFB3CCBE),
    onSecondary = Color(0xFF1E352B),
    secondaryContainer = Color(0xFF354B41),
    onSecondaryContainer = Color(0xFFCFE9DA),
    tertiary = Color(0xFFF2C24C),
    onTertiary = Color(0xFF3F2E00),
    tertiaryContainer = Color(0xFF5C4300),
    onTertiaryContainer = Color(0xFFFFDF9A),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    background = Color(0xFF101416),
    onBackground = Color(0xFFE1E3E5),
    surface = Color(0xFF101416),
    onSurface = Color(0xFFE1E3E5),
    surfaceVariant = Color(0xFF1E2428),
    onSurfaceVariant = Color(0xFFBFC8CD),
    outline = Color(0xFF899297),
    outlineVariant = Color(0xFF3F484C),
    surfaceContainerLowest = Color(0xFF0B0F11),
    surfaceContainerLow = Color(0xFF151A1C),
    surfaceContainer = Color(0xFF191E21),
    surfaceContainerHigh = Color(0xFF23292D),
    surfaceContainerHighest = Color(0xFF2D3438)
)

/** Brand colours outside the Material roles: the OLED capture accent, the panel itself and status dots. */
@Immutable
data class WayglanceColors(
    val accent: Color = Color(0xFF00C8FF),
    val onAccent: Color = Color(0xFF003547),
    val oledScreen: Color = Color(0xFF05080A),
    val oledBezel: Color = Color(0xFF1E262C),
    val oledPixel: Color = Color.White,
    val success: Color = Color(0xFF10B981),
    val warning: Color = Color(0xFFF59E0B)
)

val LocalWayglanceColors = staticCompositionLocalOf { WayglanceColors() }
