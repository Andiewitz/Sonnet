package com.example.presentation.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun buildSonnetIcon(
    name: String,
    autoMirror: Boolean = false,
    block: ImageVector.Builder.() -> Unit
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
    autoMirror = autoMirror
).apply(block).build()

internal fun ImageVector.Builder.strokePath(
    strokeWidth: Float = 1.9f,
    block: PathBuilder.() -> Unit
) {
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = strokeWidth,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = block
    )
}

internal fun ImageVector.Builder.fillPath(
    fillType: PathFillType = PathFillType.NonZero,
    block: PathBuilder.() -> Unit
) {
    path(
        fill = SolidColor(Color.Black),
        pathFillType = fillType,
        pathBuilder = block
    )
}

internal fun PathBuilder.circleSubpath(cx: Float, cy: Float, r: Float) {
    moveTo(cx + r, cy)
    arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, cx - r, cy)
    arcTo(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, cx + r, cy)
    close()
}

internal fun PathBuilder.roundedRectSubpath(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    r: Float
) {
    val cr = r.coerceAtMost(((right - left) / 2f).coerceAtMost((bottom - top) / 2f))
    moveTo(left + cr, top)
    lineTo(right - cr, top)
    quadTo(right, top, right, top + cr)
    lineTo(right, bottom - cr)
    quadTo(right, bottom, right - cr, bottom)
    lineTo(left + cr, bottom)
    quadTo(left, bottom, left, bottom - cr)
    lineTo(left, top + cr)
    quadTo(left, top, left + cr, top)
    close()
}

internal fun PathBuilder.gearPerimeterSubpath(
    cx: Float = 12f,
    cy: Float = 12f,
    teeth: Int = 8,
    outerR: Float = 9.4f,
    innerR: Float = 7.0f
) {
    val steps = teeth * 4
    val angleStep = (2.0 * PI) / steps
    val pts = Array(steps) { i ->
        val phase = i % 4
        val radius = if (phase == 0 || phase == 1) outerR else innerR
        val angle = i * angleStep - PI / 2.0
        Pair(
            cx + (radius * cos(angle)).toFloat(),
            cy + (radius * sin(angle)).toFloat()
        )
    }
    val last = pts[steps - 1]
    val first = pts[0]
    moveTo((last.first + first.first) / 2f, (last.second + first.second) / 2f)
    for (i in 0 until steps) {
        val curr = pts[i]
        val next = pts[(i + 1) % steps]
        quadTo(
            curr.first,
            curr.second,
            (curr.first + next.first) / 2f,
            (curr.second + next.second) / 2f
        )
    }
    close()
}
