package com.example.presentation.theme

import android.provider.Settings
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Immutable
data class MotionSettings(
    val reducedMotion: Boolean = false
)

val LocalMotionSettings = staticCompositionLocalOf { MotionSettings() }

/**
 * True while a fullscreen overlay (e.g. Now Playing) completely covers the background NavHost
 * and is not currently being dragged/transitioned, allowing hidden infinite animations to pause.
 */
val LocalIsBackgroundOccluded = staticCompositionLocalOf { false }

@Composable
fun rememberSystemMotionSettings(): MotionSettings {
    val context = LocalContext.current
    return remember(context) {
        val animatorScale = try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        } catch (_: Exception) {
            1f
        }
        MotionSettings(reducedMotion = animatorScale == 0f)
    }
}

/**
 * Centralized Sonnet Motion Library tuned for Crisp Liquid Glass flex with tight settle:
 * - Press: 120ms high-stiffness spring down to 0.97 (surfaces) / 0.90 (icon glyphs)
 * - State: 220ms standard decelerate curve
 * - Morph: 360ms flex spring / curve for sheet & capsule transitions
 * - Reduced motion fallback: 120ms calm opacity fades, no scale/translation bounce
 */
object SonnetMotion {
    const val DurationPressMs = 120
    const val DurationStateMs = 220
    const val DurationMorphMs = 360
    const val DurationSheetMs = 500
    const val DurationAppleSheetInMs = 380
    const val DurationAppleSheetOutMs = 320
    const val DurationArtworkTintMs = 600
    const val DurationReducedMs = 120

    val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val FlexEasing = CubicBezierEasing(0.34f, 1.3f, 0.64f, 1.0f)

    /**
     * Apple iOS UISheetPresentationController timing curve (0.32, 0.72, 0, 1):
     * smooth velocity ramp followed by a long, silky decelerate with zero bounce twitch.
     */
    val AppleSheetEasing = CubicBezierEasing(0.32f, 0.72f, 0.0f, 1.0f)

    fun <T> appleSheetEnterTween(): TweenSpec<T> = tween(
        durationMillis = DurationAppleSheetInMs,
        easing = AppleSheetEasing
    )

    fun <T> appleSheetExitTween(): TweenSpec<T> = tween(
        durationMillis = DurationAppleSheetOutMs,
        easing = AppleSheetEasing
    )

    fun <T> pressSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.85f,
        stiffness = 950f
    )

    /**
     * WWDC23-calibrated release rebound spring (response ≈ 0.28s, dampingFraction = 0.54)
     * that softly overshoots past 1.0x before settling for physical tactile feedback.
     */
    fun <T> buttonReleaseSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.54f,
        stiffness = 500f
    )

    /**
     * Underdamped iOS-style switch travel spring (response ≈ 0.34s, dampingFraction = 0.56)
     * producing a natural overshoot cushion at the track boundary.
     */
    fun <T> switchTravelSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.56f,
        stiffness = 340f
    )

    /**
     * Crisp spring for thumb press-and-hold widening before a switch slides.
     */
    fun <T> switchHoldSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.72f,
        stiffness = 750f
    )

    fun <T> flexSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.82f,
        stiffness = 420f
    )

    fun <T> iconPopSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.70f,
        stiffness = 550f
    )

    fun <T> stateTween(): TweenSpec<T> = tween(
        durationMillis = DurationStateMs,
        easing = StandardEasing
    )

    fun <T> morphTween(): TweenSpec<T> = tween(
        durationMillis = DurationMorphMs,
        easing = FlexEasing
    )

    fun <T> reducedFadeTween(): TweenSpec<T> = tween(
        durationMillis = DurationReducedMs,
        easing = LinearOutSlowInEasing
    )
}

/**
 * Applies physical Apple-style spring press compression & overshoot rebound.
 */
fun Modifier.sonnetPressScale(
    interactionSource: MutableInteractionSource,
    scaleDown: Float = 0.96f,
    enabled: Boolean = true,
    bounceOnRelease: Boolean = true
): Modifier = this then PressScaleElement(
    interactionSource = interactionSource,
    scaleDown = scaleDown,
    enabled = enabled,
    bounceOnRelease = bounceOnRelease
)

private data class PressScaleElement(
    val interactionSource: MutableInteractionSource,
    val scaleDown: Float,
    val enabled: Boolean,
    val bounceOnRelease: Boolean
) : ModifierNodeElement<PressScaleNode>() {
    override fun create(): PressScaleNode = PressScaleNode(
        interactionSource = interactionSource,
        scaleDown = scaleDown,
        enabled = enabled,
        bounceOnRelease = bounceOnRelease
    )

    override fun update(node: PressScaleNode) {
        node.updateParams(interactionSource, scaleDown, enabled, bounceOnRelease)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "sonnetPressScale"
        properties["scaleDown"] = scaleDown
        properties["enabled"] = enabled
        properties["bounceOnRelease"] = bounceOnRelease
    }
}

private class PressScaleNode(
    var interactionSource: MutableInteractionSource,
    var scaleDown: Float,
    var enabled: Boolean,
    var bounceOnRelease: Boolean
) : Modifier.Node(), DrawModifierNode, PointerInputModifierNode, CompositionLocalConsumerModifierNode {

    private var scaleAnim: Animatable<Float, AnimationVector1D>? = null
    private var isPressed = false
    private var pressStartNanos = 0L
    private var animJob: Job? = null

    override fun onDetach() {
        animJob?.cancel()
        animJob = null
        scaleAnim = null
        isPressed = false
        pressStartNanos = 0L
    }

    fun updateParams(
        newSource: MutableInteractionSource,
        newScaleDown: Float,
        newEnabled: Boolean,
        newBounceOnRelease: Boolean
    ) {
        val enabledChanged = enabled != newEnabled
        val scaleChanged = scaleDown != newScaleDown
        interactionSource = newSource
        scaleDown = newScaleDown
        enabled = newEnabled
        bounceOnRelease = newBounceOnRelease

        if (!isAttached) return
        if (enabledChanged || (scaleChanged && isPressed)) {
            if (!enabled) isPressed = false
            if (isPressed || scaleAnim != null) animateToTarget()
        }
    }

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize
    ) {
        if (pass != PointerEventPass.Initial && pass != PointerEventPass.Main) return
        if (!enabled) {
            if (isPressed) {
                isPressed = false
                animateToTarget()
            }
            return
        }
        if (pass == PointerEventPass.Initial) {
            when (pointerEvent.type) {
                PointerEventType.Press -> {
                    if (!isPressed && pointerEvent.changes.any { it.pressed }) {
                        isPressed = true
                        pressStartNanos = System.nanoTime()
                        animateToTarget()
                    }
                }
                PointerEventType.Release, PointerEventType.Exit -> {
                    if (isPressed && pointerEvent.changes.none { it.pressed }) {
                        isPressed = false
                        animateToTarget()
                    }
                }
            }
        } else if (pointerEvent.type == PointerEventType.Move) {
            // If a parent scroll container consumed the drag gesture, release immediately.
            if (isPressed && pointerEvent.changes.any { it.isConsumed }) {
                isPressed = false
                pressStartNanos = 0L
                animateToTarget()
            }
        }
    }

    override fun onCancelPointerInput() {
        if (isPressed) {
            isPressed = false
            pressStartNanos = 0L
            animateToTarget()
        }
    }

    private fun animateToTarget() {
        val reducedMotion = currentValueOf(LocalMotionSettings).reducedMotion
        val target = if (!reducedMotion && enabled && isPressed) scaleDown else 1f
        if (target == 1f && scaleAnim == null) return

        animJob?.cancel()
        if (reducedMotion) {
            scaleAnim = null
            invalidateDraw()
            return
        }

        val anim = scaleAnim ?: Animatable(1f).also {
            scaleAnim = it
            invalidateDraw()
        }
        val minPressMs = 55L
        val elapsedMs = if (pressStartNanos > 0L) (System.nanoTime() - pressStartNanos) / 1_000_000L else minPressMs
        val shouldDipFirst = target == 1f && pressStartNanos > 0L && elapsedMs < minPressMs
        val releaseSpec = if (bounceOnRelease) SonnetMotion.buttonReleaseSpring() else SonnetMotion.pressSpring<Float>()

        animJob = coroutineScope.launch {
            if (target < 1f) {
                anim.animateTo(targetValue = target, animationSpec = SonnetMotion.pressSpring())
            } else {
                if (shouldDipFirst) {
                    val remaining = (minPressMs - elapsedMs).coerceIn(12L, minPressMs)
                    val dipJob = launch {
                        anim.animateTo(targetValue = scaleDown, animationSpec = SonnetMotion.pressSpring())
                    }
                    delay(remaining)
                    dipJob.cancel()
                }
                anim.animateTo(targetValue = 1f, animationSpec = releaseSpec)
                if (!isPressed) {
                    scaleAnim = null
                    pressStartNanos = 0L
                    invalidateDraw()
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        val anim = scaleAnim
        if (anim == null) {
            drawContent()
            return
        }
        val s = anim.value
        if (s != 1f) {
            scale(scaleX = s, scaleY = s) {
                this@draw.drawContent()
            }
        } else {
            drawContent()
        }
    }
}

/**
 * Unified clickable modifier providing Material ripple, crisp spring press compression,
 * and zero-permission tactile haptic feedback.
 */
@Composable
fun Modifier.sonnetClickable(
    scaleDown: Float = 0.97f,
    hapticType: SonnetHapticType = SonnetHapticType.TAP,
    enabled: Boolean = true,
    role: Role? = null,
    boundedRipple: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val haptics = LocalSonnetHaptics.current

    return this
        .sonnetPressScale(
            interactionSource = interactionSource,
            scaleDown = scaleDown,
            enabled = enabled
        )
        .clickable(
            interactionSource = interactionSource,
            indication = ripple(bounded = boundedRipple),
            enabled = enabled,
            role = role,
            onClick = {
                if (hapticType != SonnetHapticType.NONE) {
                    haptics.perform(hapticType)
                }
                onClick()
            }
        )
}

/**
 * Capped first-paint staggered reveal for shelves, grids, and initial rows.
 * Only animates items within [0..maxAnimatedIndex] once per screen instance so scrolling remains instant.
 */
@Composable
fun Modifier.staggeredEntrance(
    index: Int,
    maxAnimatedIndex: Int = 5,
    stepDelayMs: Int = 35,
    initialOffsetDp: Dp = 12.dp
): Modifier {
    if (index > maxAnimatedIndex) return this
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    var hasRevealed by remember { mutableStateOf(false) }

    if (reducedMotion || hasRevealed) {
        return this
    }

    val density = LocalDensity.current
    val initialOffsetPx = with(density) { initialOffsetDp.toPx() }
    val alphaAnim = remember { Animatable(0f) }
    val offsetAnim = remember { Animatable(initialOffsetPx) }

    LaunchedEffect(Unit) {
        val delayMs = (index.coerceAtLeast(0) * stepDelayMs).coerceAtMost(200)
        if (delayMs > 0) delay(delayMs.toLong())
        coroutineScope {
            launch {
                alphaAnim.animateTo(1f, animationSpec = SonnetMotion.stateTween())
            }
            launch {
                offsetAnim.animateTo(0f, animationSpec = SonnetMotion.flexSpring())
            }
        }
        hasRevealed = true
    }

    return this.graphicsLayer {
        alpha = alphaAnim.value
        translationY = offsetAnim.value
    }
}

/**
 * Animated focus ring for Search and Library glass input pills (1dp separator -> 2dp TintBlue).
 */
@Composable
fun Modifier.animatedFocusBorder(
    isFocused: Boolean,
    unfocusedColor: Color = GlassBorder,
    focusedColor: Color = TintBlue,
    unfocusedWidth: Dp = 1.dp,
    focusedWidth: Dp = 2.dp,
    shape: Shape = PillShape
): Modifier {
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    val colorSpec = if (reducedMotion) SonnetMotion.reducedFadeTween<Color>() else SonnetMotion.stateTween()
    val dpSpec = if (reducedMotion) SonnetMotion.reducedFadeTween<Dp>() else SonnetMotion.stateTween()

    val borderColor by animateColorAsState(
        targetValue = if (isFocused) focusedColor else unfocusedColor,
        animationSpec = colorSpec,
        label = "focus_ring_color"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isFocused) focusedWidth else unfocusedWidth,
        animationSpec = dpSpec,
        label = "focus_ring_width"
    )

    return this.border(width = borderWidth, color = borderColor, shape = shape)
}

/**
 * Tactile Favorite heart button with spring pop, subtle concentric halo burst on like, and confirm haptic.
 */
@Composable
fun AnimatedLikeBurst(
    isLiked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    likedTint: Color = TintBlue,
    unlikedTint: Color = TextPrimary,
    iconSize: Dp = 24.dp
) {
    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    val interactionSource = remember { MutableInteractionSource() }

    val burstProgress = remember { Animatable(0f) }
    var previousLiked by remember { mutableStateOf(isLiked) }

    LaunchedEffect(isLiked) {
        if (isLiked && !previousLiked && !reducedMotion) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(1f, animationSpec = tween(380, easing = SonnetMotion.StandardEasing))
        }
        previousLiked = isLiked
    }

    val iconScale by animateFloatAsState(
        targetValue = if (!reducedMotion && isLiked) 1.15f else 1f,
        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.iconPopSpring(),
        label = "like_icon_scale"
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .sonnetPressScale(interactionSource = interactionSource, scaleDown = 0.88f)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = {
                    if (!isLiked) {
                        haptics.confirm()
                    } else {
                        haptics.tap()
                    }
                    onToggle()
                }
            )
            .drawBehind {
                val p = burstProgress.value
                if (!reducedMotion && p > 0f && p < 1f) {
                    val radius = (size.minDimension * 0.28f) + (size.minDimension * 0.28f * p)
                    val ringAlpha = (1f - p) * 0.65f
                    drawCircle(
                        color = likedTint.copy(alpha = ringAlpha),
                        radius = radius,
                        style = Stroke(width = 2.dp.toPx() * (1f - p * 0.5f))
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Crossfade(
            targetState = isLiked,
            animationSpec = tween(if (reducedMotion) 120 else 180),
            label = "like_icon_crossfade"
        ) { liked ->
            Icon(
                imageVector = if (liked) SonnetIcons.HeartFilled else SonnetIcons.HeartOutline,
                contentDescription = if (liked) "Remove from favorites" else "Favorite",
                tint = if (liked) likedTint else unlikedTint,
                modifier = Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
        }
    }
}
