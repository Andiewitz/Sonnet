package com.example.presentation.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Parametric EQ frequency-response curve glyph.
 * Renders a subtle 0 dB reference baseline, a smooth S-curve EQ response path,
 * and two circular control nodes anchored on the boost peak and cut trough.
 */
@Composable
fun EqualizerIcon(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val baselineStroke = (w * 0.065f).coerceAtLeast(1.1f)
        val curveStroke = (w * 0.095f).coerceAtLeast(1.6f)
        val nodeRadius = (w * 0.115f).coerceAtLeast(2.0f)

        // Subtle 0 dB reference line
        drawLine(
            color = tint.copy(alpha = 0.28f),
            start = Offset(w * 0.10f, h * 0.50f),
            end = Offset(w * 0.90f, h * 0.50f),
            strokeWidth = baselineStroke,
            cap = StrokeCap.Round
        )

        val peak = Offset(w * 0.34f, h * 0.27f)
        val trough = Offset(w * 0.66f, h * 0.73f)

        val curvePath = Path().apply {
            moveTo(w * 0.10f, h * 0.58f)
            cubicTo(
                w * 0.20f, h * 0.58f,
                w * 0.23f, peak.y,
                peak.x, peak.y
            )
            cubicTo(
                w * 0.47f, peak.y,
                w * 0.53f, trough.y,
                trough.x, trough.y
            )
            cubicTo(
                w * 0.77f, trough.y,
                w * 0.80f, h * 0.42f,
                w * 0.90f, h * 0.42f
            )
        }

        drawPath(
            path = curvePath,
            color = tint,
            style = Stroke(
                width = curveStroke,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        drawCircle(
            color = tint,
            radius = nodeRadius,
            center = peak
        )
        drawCircle(
            color = tint,
            radius = nodeRadius,
            center = trough
        )
    }
}
