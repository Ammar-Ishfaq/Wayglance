package com.ammarishfaq.wayglance.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Brand palette — a calm navigation blue/teal that reads well on the OSM map and on OLED.
private val Blue40 = Color(0xFF0B6E99)
private val Blue80 = Color(0xFF8ACEFF)
private val BlueContainerLight = Color(0xFFC9E6FF)
private val BlueContainerDark = Color(0xFF004C6B)
private val OnBlueContainerLight = Color(0xFF001E2E)
private val OnBlueContainerDark = Color(0xFFC9E6FF)

private val Teal40 = Color(0xFF4C6358)
private val Teal80 = Color(0xFFB3CCBE)
private val TealContainerLight = Color(0xFFCFE9DA)
private val TealContainerDark = Color(0xFF354B41)
private val OnTealContainerLight = Color(0xFF0A1F16)
private val OnTealContainerDark = Color(0xFFCFE9DA)

private val Amber40 = Color(0xFF7A5900)
private val Amber80 = Color(0xFFF2C24C)
private val AmberContainerLight = Color(0xFFFFDF9A)
private val AmberContainerDark = Color(0xFF5C4300)
private val OnAmberContainerLight = Color(0xFF261A00)
private val OnAmberContainerDark = Color(0xFFFFDF9A)

private val SurfaceLight = Color(0xFFFBFCFE)
private val SurfaceDark = Color(0xFF101418)
private val SurfaceVariantLight = Color(0xFFDDE3EA)
private val SurfaceVariantDark = Color(0xFF41474D)
private val OnSurfaceLight = Color(0xFF191C20)
private val OnSurfaceDark = Color(0xFFE1E2E8)
private val OutlineLight = Color(0xFF72777F)
private val OutlineDark = Color(0xFF8C9199)
private val ErrorLight = Color(0xFFBA1A1A)
private val ErrorDark = Color(0xFFFFB4AB)

val LightColorScheme = lightColorScheme(
    primary = Blue40,
    onPrimary = Color.White,
    primaryContainer = BlueContainerLight,
    onPrimaryContainer = OnBlueContainerLight,
    secondary = Teal40,
    onSecondary = Color.White,
    secondaryContainer = TealContainerLight,
    onSecondaryContainer = OnTealContainerLight,
    tertiary = Amber40,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = OnAmberContainerLight,
    error = ErrorLight,
    onError = Color.White,
    background = SurfaceLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = Color(0xFF42474E),
    outline = OutlineLight
)

val DarkColorScheme = darkColorScheme(
    primary = Blue80,
    onPrimary = Color(0xFF00344D),
    primaryContainer = BlueContainerDark,
    onPrimaryContainer = OnBlueContainerDark,
    secondary = Teal80,
    onSecondary = Color(0xFF1E352B),
    secondaryContainer = TealContainerDark,
    onSecondaryContainer = OnTealContainerDark,
    tertiary = Amber80,
    onTertiary = Color(0xFF3F2E00),
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = OnAmberContainerDark,
    error = ErrorDark,
    onError = Color(0xFF690005),
    background = SurfaceDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = Color(0xFFC1C7CE),
    outline = OutlineDark
)
