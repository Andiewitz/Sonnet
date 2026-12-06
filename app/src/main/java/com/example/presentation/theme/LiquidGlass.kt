package com.example.presentation.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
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

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = PillShape,
    elevation: Dp = 12.dp,
    reducedTransparency: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val containerColor = if (reducedTransparency) Surface2 else GlassBg

    Surface(
        modifier = modifier
            .graphicsLayer {}
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = GlassShadow,
                spotColor = GlassShadow
            ),
        shape = shape,
        color = containerColor,
        border = GlassBorderStroke
    ) {
        Box(
            modifier = Modifier.background(brush = GlassSheenBrush),
            content = content
        )
    }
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
