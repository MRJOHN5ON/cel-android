package com.cel.bg.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val CelShapes = Shapes(
    extraSmall = RoundedCornerShape(CelRadius.sm),
    small = RoundedCornerShape(CelRadius.md),
    medium = RoundedCornerShape(CelRadius.card),
    large = RoundedCornerShape(CelRadius.card),
    extraLarge = RoundedCornerShape(CelRadius.pill),
)
