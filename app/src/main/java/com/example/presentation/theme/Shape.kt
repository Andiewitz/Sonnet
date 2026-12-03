package com.example.presentation.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Concentric Radius Scale (Section 6)
val Radius1 = 4.dp      // Micro badges, thumbs <= 32dp
val Radius2 = 6.dp      // List thumbnails (40-56dp)
val Radius3 = 10.dp     // Album tiles and cards
val Radius4 = 16.dp     // Hero artwork, grouped panels, glass menus
val Radius5 = 24.dp     // Sheets, Now Playing top corners
val PillShape = CircleShape

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(Radius1),
    small = RoundedCornerShape(Radius2),
    medium = RoundedCornerShape(Radius3),
    large = RoundedCornerShape(Radius4),
    extraLarge = RoundedCornerShape(Radius5)
)
