package com.lpginventory.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val LpgShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),   // Chips, small badges
    small = RoundedCornerShape(8.dp),        // Buttons, text fields
    medium = RoundedCornerShape(12.dp),      // Cards, dialogs
    large = RoundedCornerShape(16.dp),       // Bottom sheets, large cards
    extraLarge = RoundedCornerShape(24.dp),  // FABs, modal containers
)

// Extended shape tokens for direct use
val ShapePill = RoundedCornerShape(999.dp)   // Status badges, pills
val ShapeCircle = RoundedCornerShape(50)     // Avatars, circular icons
