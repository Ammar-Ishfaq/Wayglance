package com.ammarishfaq.wayglance.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Corner radii from the design system: cards 20-24, buttons and fields 12-16.
val WayglanceShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

/** The OLED preview bezel, shaped like the physical module. */
val OledBezelShape = RoundedCornerShape(14.dp)
