package com.example.iris.app.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Iris Design System — Shape Tokens
 *
 * Corner radii follow the 8 dp base grid:
 * • Cards / Surfaces → 16 dp
 * • Buttons / Inputs  → 8 dp (extraSmall)
 * • Chips / Badges    → 20 dp (full pill)
 */
val IrisShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),       // Buttons, text fields
    medium = RoundedCornerShape(16.dp),     // Cards, dialogs
    large = RoundedCornerShape(20.dp),      // Pill chips, FABs
    extraLarge = RoundedCornerShape(28.dp), // Bottom sheets
)

/** Convenience tokens for direct usage outside Material components. */
object IrisCorners {
    val Card = RoundedCornerShape(16.dp)
    val Button = RoundedCornerShape(8.dp)
    val Chip = RoundedCornerShape(20.dp)
    val Thumbnail = RoundedCornerShape(8.dp)
    val Badge = RoundedCornerShape(6.dp)
    val BottomSheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val SearchBar = RoundedCornerShape(16.dp)
}
