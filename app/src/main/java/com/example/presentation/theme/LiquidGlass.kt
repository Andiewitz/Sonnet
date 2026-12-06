package com.example.presentation.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Liquid Glass container reserved strictly for the floating control layer
 * (tab bar, search button, mini player, floating controls, menus).
 * Content surfaces (cards, tiles, rows) must use opaque Surface1 / Surface2.
 */
private val GlassSheenBrush = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.11f),
        Color.White.copy(alpha = 0.02f),
        Color.Transparent
    )
)
private val GlassDirectionalRimBrush = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.28f),
        Color.White.copy(alpha = 0.10f),
        Color.White.copy(alpha = 0.16f)
    )
)
private val GlassOuterHaloColor = Color(0x7A000000)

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
    // every frame while lists scroll underneath. A crisp outer dark halo border + directional
    // specular inner rim keeps the floating Liquid Glass depth at a fraction of the GPU cost.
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
            .border(width = 1.dp, brush = GlassDirectionalRimBrush, shape = shape),
        content = content
    )
}

/**
 * Circular Liquid Glass header action button with layered depth, directional specular rim,
 * subtle overhead light bloom, and fine frosted micro-grain texture.
 * Maintains a 48dp minimum touch target while rendering a crisp [visualSize] glass disc.
 */
@Composable
fun LiquidGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    visualSize: Dp = 42.dp,
    accented: Boolean = false,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable BoxScope.() -> Unit
) {
    val haptics = LocalSonnetHaptics.current

    Box(
        modifier = modifier
            .size(48.dp)
            .sonnetPressScale(interactionSource, scaleDown = 0.90f, enabled = enabled)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, radius = visualSize / 2f, color = Color.White),
                onClick = {
                    haptics.tap()
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(visualSize)
                .drawWithCache {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val strokePx = 1.dp.toPx()
                    val innerInset = strokePx * 1.4f

                    val baseFill = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to if (accented) Color(0xEB27384D) else Color(0xEB3B3B40),
                            0.48f to if (accented) Color(0xF01C2634) else Color(0xF0252528),
                            1.0f to if (accented) Color(0xF5151C26) else Color(0xF51A1A1D)
                        ),
                        startY = 0f,
                        endY = size.height
                    )

                    val overheadBloom = Brush.radialGradient(
                        colors = listOf(
                            if (accented) TintBlue.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.34f, size.height * 0.22f),
                        radius = radius * 1.15f
                    )

                    val bottomBounce = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (accented) 0.08f else 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.68f, size.height * 0.90f),
                        radius = radius * 0.75f
                    )

                    val rimBrush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to if (accented) TintBlue.copy(alpha = 0.52f) else Color.White.copy(alpha = 0.38f),
                            0.45f to Color.White.copy(alpha = 0.09f),
                            0.78f to Color.White.copy(alpha = 0.06f),
                            1.0f to if (accented) TintBlue.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.20f)
                        ),
                        start = Offset(size.width * 0.18f, 0f),
                        end = Offset(size.width * 0.85f, size.height)
                    )

                    val topCrescentBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (accented) 0.24f else 0.20f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.42f
                    )

                    onDrawBehind {
                        // Subtle outer dark halo for separation on dark backgrounds
                        drawCircle(
                            color = GlassOuterHaloColor,
                            radius = radius,
                            center = center,
                            style = Stroke(width = strokePx * 1.5f)
                        )
                        // Deep tonal vertical glass fill
                        drawCircle(
                            brush = baseFill,
                            radius = radius - strokePx * 0.5f,
                            center = center
                        )
                        // Soft upper-left specular light bloom
                        drawCircle(
                            brush = overheadBloom,
                            radius = radius - strokePx * 0.5f,
                            center = center
                        )
                        // Faint bottom rim reflection
                        drawCircle(
                            brush = bottomBounce,
                            radius = radius - strokePx * 0.5f,
                            center = center
                        )
                        // Inner top specular crescent arc
                        drawArc(
                            brush = topCrescentBrush,
                            startAngle = 205f,
                            sweepAngle = 130f,
                            useCenter = false,
                            topLeft = Offset(innerInset, innerInset),
                            size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
                            style = Stroke(width = 0.9.dp.toPx(), cap = StrokeCap.Round)
                        )
                        // Crisp directional glass rim border
                        drawCircle(
                            brush = rimBrush,
                            radius = radius - strokePx * 0.5f,
                            center = center,
                            style = Stroke(width = strokePx)
                        )
                    }
                },
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/**
 * Support badge (e.g. "EQ", "LOSSLESS", "LIVE") using Section 10 spec.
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
