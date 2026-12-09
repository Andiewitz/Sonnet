package com.example.presentation.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.launch

/**
 * Apple UIScrollView's rubber-band resistance constant (`c = 0.55`).
 */
internal const val IOS_RUBBER_BAND_COEFFICIENT = 0.55f

/**
 * Computes Apple's asymptotic UIScrollView rubber-band displacement:
 * `b = (x * d * c) / (d + c * x)`
 *
 * Returns 0 for non-positive overscroll or non-positive viewport dimensions,
 * grows smoothly with diminishing resistance, and never exceeds `dimensionPx`.
 */
internal fun computeRubberBandOffset(
    rawOverscrollPx: Float,
    dimensionPx: Float,
    coefficient: Float = IOS_RUBBER_BAND_COEFFICIENT
): Float {
    if (rawOverscrollPx <= 0f || dimensionPx <= 0f || coefficient <= 0f) return 0f
    return (rawOverscrollPx * dimensionPx * coefficient) / (dimensionPx + coefficient * rawOverscrollPx)
}

/**
 * Computes a subtle vertical rubber-band stretch factor (`1.0` at rest, capped at `1.045`)
 * anchored at the top edge so pulling past the top feels elastic without warping typography.
 */
internal fun computeRubberBandScaleY(
    rubberBandOffsetPx: Float,
    dimensionPx: Float,
    maxExtraScale: Float = 0.045f
): Float {
    if (rubberBandOffsetPx <= 0f || dimensionPx <= 0f) return 1f
    val ratio = (rubberBandOffsetPx / (dimensionPx * 0.35f)).coerceIn(0f, 1f)
    return 1f + ratio * maxExtraScale
}

/**
 * Adds iOS UIScrollView-style top rubber-band overscroll stretching and velocity-preserving
 * spring-back to any vertical scrollable container (e.g. `LazyColumn`).
 *
 * Respects [LocalMotionSettings.current.reducedMotion].
 */
fun Modifier.appleTopRubberBandOverscroll(
    enabled: Boolean = true
): Modifier = composed {
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    if (!enabled || reducedMotion) return@composed this

    val scope = rememberCoroutineScope()
    val offsetAnim = remember { Animatable(0f) }
    var rawPullPx by remember { mutableFloatStateOf(0f) }
    var viewportHeightPx by remember { mutableFloatStateOf(0f) }

    val bounceBackSpec = remember {
        spring<Float>(
            dampingRatio = 0.78f,
            stiffness = 360f
        )
    }
    val arrivalBounceSpec = remember {
        spring<Float>(
            dampingRatio = 0.72f,
            stiffness = 340f
        )
    }

    val nestedScrollConnection = remember(scope) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && rawPullPx > 0f && available.y < 0f) {
                    val prev = rawPullPx
                    val next = (prev + available.y).coerceAtLeast(0f)
                    val consumedY = next - prev
                    rawPullPx = next
                    val dim = viewportHeightPx.coerceAtLeast(1f)
                    val band = computeRubberBandOffset(next, dim)
                    scope.launch { offsetAnim.snapTo(band) }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    val dim = viewportHeightPx.coerceAtLeast(1f)
                    val nextRaw = (rawPullPx + available.y).coerceAtMost(dim * 1.5f)
                    rawPullPx = nextRaw
                    val band = computeRubberBandOffset(nextRaw, dim)
                    scope.launch { offsetAnim.snapTo(band) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (rawPullPx > 0f || offsetAnim.value > 0.5f) {
                    rawPullPx = 0f
                    val initialVel = (available.y * 0.25f).coerceIn(-1200f, 800f)
                    scope.launch {
                        offsetAnim.animateTo(
                            targetValue = 0f,
                            initialVelocity = initialVel,
                            animationSpec = bounceBackSpec
                        )
                    }
                    return Velocity(0f, available.y)
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (rawPullPx > 0f || offsetAnim.value > 0.5f) {
                    rawPullPx = 0f
                    scope.launch {
                        offsetAnim.animateTo(
                            targetValue = 0f,
                            animationSpec = bounceBackSpec
                        )
                    }
                } else if (available.y > 350f && viewportHeightPx > 0f) {
                    // Momentum arrival bounce when a fast fling hits the top edge
                    val impulseVel = (available.y * 0.22f).coerceAtMost(1400f)
                    scope.launch {
                        offsetAnim.animateTo(
                            targetValue = 0f,
                            initialVelocity = impulseVel,
                            animationSpec = arrivalBounceSpec
                        )
                    }
                    return Velocity(0f, available.y)
                }
                return Velocity.Zero
            }
        }
    }

    this
        .onSizeChanged { size ->
            if (size.height > 0) {
                viewportHeightPx = size.height.toFloat()
            }
        }
        .nestedScroll(nestedScrollConnection)
        .graphicsLayer {
            val dy = offsetAnim.value
            if (dy > 0.05f) {
                translationY = dy * 0.65f
                scaleY = computeRubberBandScaleY(dy, size.height)
                transformOrigin = TransformOrigin(0.5f, 0f)
            }
        }
}
