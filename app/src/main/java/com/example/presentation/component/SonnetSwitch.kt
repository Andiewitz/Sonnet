package com.example.presentation.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.example.presentation.theme.LocalMotionSettings
import com.example.presentation.theme.OnTintSolid
import com.example.presentation.theme.SonnetMotion
import com.example.presentation.theme.Surface3
import com.example.presentation.theme.TintSolid
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow

internal const val SWITCH_TRACK_WIDTH_DP = 51f
internal const val SWITCH_TRACK_HEIGHT_DP = 31f
internal const val SWITCH_THUMB_SIZE_DP = 27f
internal const val SWITCH_INSET_DP = 2f

internal data class SwitchThumbGeometry(
    val widthDp: Float,
    val heightDp: Float,
    val offsetXDp: Float
)

/**
 * Normalized Gaussian bell curve centered at progress = 0.5.
 * Returns exact 0f at progress <= 0f and >= 1f, and exact 1f at midpoint 0.5f.
 */
internal fun bellCurveStretch(progress: Float, sigma: Float = 0.22f): Float {
    val p = progress.coerceIn(0f, 1f)
    if (p == 0f || p == 1f) return 0f
    val edge = exp(-((0.5f / sigma).pow(2)))
    val raw = exp(-(((p - 0.5f) / sigma).pow(2)))
    return ((raw - edge) / (1f - edge)).coerceIn(0f, 1f)
}

/**
 * Computes iOS-style switch thumb width, height, and horizontal offset combining:
 * - press-and-hold widening anchored inward,
 * - Gaussian bell-curve squash-and-stretch during mid-travel, and
 * - subtle boundary overshoot cushion when the underdamped spring crosses 0 or 1.
 */
internal fun computeSwitchThumbGeometry(
    progress: Float,
    holdStretch: Float,
    reducedMotion: Boolean = false
): SwitchThumbGeometry {
    val clamped = progress.coerceIn(0f, 1f)
    if (reducedMotion) {
        val travel = SWITCH_TRACK_WIDTH_DP - (SWITCH_INSET_DP * 2f) - SWITCH_THUMB_SIZE_DP
        return SwitchThumbGeometry(
            widthDp = SWITCH_THUMB_SIZE_DP,
            heightDp = SWITCH_THUMB_SIZE_DP,
            offsetXDp = SWITCH_INSET_DP + clamped * travel
        )
    }

    val travelStretch = bellCurveStretch(clamped)
    val stretch = maxOf(holdStretch.coerceIn(0f, 1f) * 0.74f, travelStretch)
    val overshootDelta = (progress - clamped).coerceIn(-0.18f, 0.18f)
    val overshootMag = abs(overshootDelta)

    val widthDp = (SWITCH_THUMB_SIZE_DP + stretch * 8.5f - overshootMag * 12f)
        .coerceIn(SWITCH_THUMB_SIZE_DP - 2.2f, SWITCH_THUMB_SIZE_DP + 8.5f)
    val heightDp = (SWITCH_THUMB_SIZE_DP - stretch * 2.4f + overshootMag * 5.5f)
        .coerceIn(SWITCH_THUMB_SIZE_DP - 2.4f, SWITCH_THUMB_SIZE_DP + 1.2f)

    val availableTravel = (SWITCH_TRACK_WIDTH_DP - (SWITCH_INSET_DP * 2f) - widthDp).coerceAtLeast(0f)
    val offsetXDp = SWITCH_INSET_DP + (clamped * availableTravel) + (overshootDelta * 10f)

    return SwitchThumbGeometry(
        widthDp = widthDp,
        heightDp = heightDp,
        offsetXDp = offsetXDp
    )
}

/**
 * Apple-style elastic switch (`51×31dp` track, `27dp` resting thumb, `2dp` inset) driven by
 * an underdamped spring with Gaussian bell-curve squash-and-stretch, hold widening,
 * overshoot settle, and tap + horizontal drag gestures.
 */
@Composable
fun SonnetSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    checkedTrackColor: Color = TintSolid,
    uncheckedTrackColor: Color = Surface3,
    thumbColor: Color = OnTintSolid
) {
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentChecked by rememberUpdatedState(checked)
    val currentOnCheckedChange by rememberUpdatedState(onCheckedChange)
    val currentEnabled by rememberUpdatedState(enabled)

    val progress = remember { Animatable(if (checked) 1f else 0f) }
    val holdStretch = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(checked, reducedMotion) {
        if (!isDragging) {
            val target = if (checked) 1f else 0f
            if (reducedMotion) {
                progress.snapTo(target)
            } else {
                progress.animateTo(
                    targetValue = target,
                    animationSpec = SonnetMotion.switchTravelSpring()
                )
            }
        }
    }

    val trackTravelPx = with(density) {
        (SWITCH_TRACK_WIDTH_DP - (SWITCH_INSET_DP * 2f) - SWITCH_THUMB_SIZE_DP).dp.toPx()
    }.coerceAtLeast(1f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {
                role = Role.Switch
                toggleableState = ToggleableState(checked)
                stateDescription = if (checked) "On" else "Off"
            }
            .pointerInput(reducedMotion) {
                detectTapGestures(
                    onPress = {
                        if (!currentEnabled) return@detectTapGestures
                        if (!reducedMotion) {
                            scope.launch {
                                holdStretch.animateTo(1f, SonnetMotion.switchHoldSpring())
                            }
                        }
                        try {
                            val released = tryAwaitRelease()
                            if (released && currentEnabled && !isDragging) {
                                currentOnCheckedChange(!currentChecked)
                            }
                        } finally {
                            scope.launch {
                                if (reducedMotion) {
                                    holdStretch.snapTo(0f)
                                } else {
                                    holdStretch.animateTo(0f, SonnetMotion.switchHoldSpring())
                                }
                            }
                        }
                    }
                )
            }
            .pointerInput(trackTravelPx, reducedMotion) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        if (!currentEnabled) return@detectHorizontalDragGestures
                        isDragging = true
                        if (!reducedMotion) {
                            scope.launch {
                                holdStretch.animateTo(1f, SonnetMotion.switchHoldSpring())
                            }
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (!currentEnabled) return@detectHorizontalDragGestures
                        change.consume()
                        scope.launch {
                            val next = (progress.value + dragAmount / trackTravelPx).coerceIn(-0.08f, 1.08f)
                            progress.snapTo(next)
                        }
                    },
                    onDragEnd = {
                        if (!isDragging) return@detectHorizontalDragGestures
                        isDragging = false
                        val nextChecked = progress.value >= 0.5f
                        scope.launch {
                            if (reducedMotion) {
                                holdStretch.snapTo(0f)
                                progress.snapTo(if (nextChecked) 1f else 0f)
                            } else {
                                launch { holdStretch.animateTo(0f, SonnetMotion.switchHoldSpring()) }
                                progress.animateTo(
                                    targetValue = if (nextChecked) 1f else 0f,
                                    animationSpec = SonnetMotion.switchTravelSpring()
                                )
                            }
                        }
                        if (nextChecked != currentChecked && currentEnabled) {
                            currentOnCheckedChange(nextChecked)
                        }
                    },
                    onDragCancel = {
                        if (!isDragging) return@detectHorizontalDragGestures
                        isDragging = false
                        val target = if (currentChecked) 1f else 0f
                        scope.launch {
                            if (reducedMotion) {
                                holdStretch.snapTo(0f)
                                progress.snapTo(target)
                            } else {
                                launch { holdStretch.animateTo(0f, SonnetMotion.switchHoldSpring()) }
                                progress.animateTo(target, SonnetMotion.switchTravelSpring())
                            }
                        }
                    }
                )
            }
    ) {
        Canvas(
            modifier = Modifier.size(
                width = SWITCH_TRACK_WIDTH_DP.dp,
                height = SWITCH_TRACK_HEIGHT_DP.dp
            )
        ) {
            val alphaMultiplier = if (enabled) 1f else 0.45f
            val p = progress.value
            val colorFraction = p.coerceIn(0f, 1f)
            val trackColor = lerp(uncheckedTrackColor, checkedTrackColor, colorFraction)
                .copy(alpha = alphaMultiplier)

            val trackCorner = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = trackColor,
                size = size,
                cornerRadius = trackCorner
            )

            // Subtle inner hairline border when off for crisp edge separation on dark surfaces
            if (colorFraction < 0.99f) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.08f * (1f - colorFraction) * alphaMultiplier),
                    size = size,
                    cornerRadius = trackCorner,
                    style = Stroke(width = 0.75.dp.toPx())
                )
            }

            val geom = computeSwitchThumbGeometry(
                progress = p,
                holdStretch = holdStretch.value,
                reducedMotion = reducedMotion
            )
            val thumbW = geom.widthDp.dp.toPx()
            val thumbH = geom.heightDp.dp.toPx()
            val thumbX = geom.offsetXDp.dp.toPx()
            val thumbY = (size.height - thumbH) / 2f
            val thumbCorner = CornerRadius(thumbH / 2f, thumbH / 2f)

            // Soft layered drop shadow beneath the thumb
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.22f * alphaMultiplier),
                topLeft = Offset(thumbX, thumbY + 1.5.dp.toPx()),
                size = Size(thumbW, thumbH),
                cornerRadius = thumbCorner
            )
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.10f * alphaMultiplier),
                topLeft = Offset(thumbX, thumbY + 0.5.dp.toPx()),
                size = Size(thumbW, thumbH),
                cornerRadius = thumbCorner
            )

            // Main thumb capsule
            drawRoundRect(
                color = thumbColor.copy(alpha = alphaMultiplier),
                topLeft = Offset(thumbX, thumbY),
                size = Size(thumbW, thumbH),
                cornerRadius = thumbCorner
            )
        }
    }
}
