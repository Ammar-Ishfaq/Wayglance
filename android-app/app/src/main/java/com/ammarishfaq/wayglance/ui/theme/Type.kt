package com.ammarishfaq.wayglance.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ammarishfaq.wayglance.R

// Inter for the UI, JetBrains Mono for telemetry and OLED frame details (bundled, see docs/ATTRIBUTION.md).

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

val JetBrainsMono = FontFamily(
    Font(R.font.jetbrainsmono_medium, FontWeight.Medium),
    Font(R.font.jetbrainsmono_semibold, FontWeight.SemiBold)
)

private fun inter(size: Int, line: Int, weight: FontWeight, spacing: Double = 0.0) = TextStyle(
    fontFamily = Inter,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing.sp
)

// Type scale from the design system; Material roles without a design token reuse the nearest one.
val WayglanceTypography = Typography(
    displayLarge = inter(40, 48, FontWeight.Bold, -0.5),
    displayMedium = inter(34, 42, FontWeight.Bold, -0.25),
    displaySmall = inter(30, 38, FontWeight.Bold, -0.25),
    headlineLarge = inter(32, 40, FontWeight.Bold, -0.2),
    headlineMedium = inter(24, 32, FontWeight.Bold, -0.1),
    headlineSmall = inter(22, 28, FontWeight.SemiBold),
    titleLarge = inter(18, 24, FontWeight.SemiBold),
    titleMedium = inter(16, 22, FontWeight.SemiBold),
    titleSmall = inter(14, 20, FontWeight.SemiBold, 0.1),
    bodyLarge = inter(16, 24, FontWeight.Normal),
    bodyMedium = inter(14, 20, FontWeight.Normal),
    bodySmall = inter(12, 16, FontWeight.Normal),
    labelLarge = inter(14, 20, FontWeight.SemiBold, 0.1),
    labelMedium = inter(12, 16, FontWeight.Medium, 0.2),
    labelSmall = inter(11, 14, FontWeight.Medium)
)

/** Monospaced style for coordinates, frame sizes and other telemetry. */
val MonoSmall = TextStyle(
    fontFamily = JetBrainsMono,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp
)
