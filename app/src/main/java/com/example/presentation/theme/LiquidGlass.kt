package com.example.presentation.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Liquid Glass container reserved strictly for the floating control layer
 * (tab bar, search button, mini player, floating controls, menus).
 * Content surfaces (cards, tiles, rows) must use opaque Surface1 / Surface2.
 */
private val GlassSheenBrush = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.09f),
        Color.Transparent
    )
)
private val GlassBorderStroke = BorderStroke(1.dp, GlassBorder)
private val GlassOuterHaloColor = Color(0x66000000)

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = PillShape,
    elevation: Dp = 12.dp,
    reducedTransparency: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val containerColor = if (reducedTransparency) Surface2 else GlassBg

    // Avoid Modifier.shadow() on translucent pills: on mid-range GPUs (API 31) Skia disables
    // its opaque-occluder fast path and re-tessellates a full Gaussian spot+ambient shadow
    // every frame while lists scroll underneath. A crisp outer dark halo border + specular
    // inner rim keeps the exact floating Liquid Glass depth at a fraction of the GPU cost.
    val haloModifier = if (elevation > 0.dp) {
        Modifier.border(width = 1.dp, color = GlassOuterHaloColor, shape = shape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(haloModifier)
            .clip(shape)
            .background(color = containerColor)
            .background(brush = GlassSheenBrush)
            .border(border = GlassBorderStroke, shape = shape),
        content = content
    )
}

/**
 * Lime support badge (e.g. "EQ", "LOSSLESS", "LIVE") using Section 10 spec:
 * lime-400 text on lime-950 fill, 4dp vertical / 8dp horizontal padding, 4dp radius.
 */
@Composable
fun SupportBadge(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(Radius1),
        color = SupportBg,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SupportText,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
