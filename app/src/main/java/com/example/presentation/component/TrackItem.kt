package com.example.presentation.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.debug.PerfDiagnostics
import com.example.domain.model.Track
import com.example.presentation.theme.LocalIsBackgroundOccluded
import com.example.presentation.theme.LocalMotionSettings
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.MonoTextStyle
import com.example.presentation.theme.PlusJakartaFontFamily
import com.example.presentation.theme.Radius2
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TintBlue
import com.example.presentation.theme.sonnetPressScale

private val TrackArtShape = RoundedCornerShape(Radius2)
private val PlayingOverlayScrim = Color.Black.copy(alpha = 0.56f)
private val TrackTitleStyle = TextStyle(
    fontFamily = PlusJakartaFontFamily,
    fontWeight = FontWeight.W600,
    fontSize = 17.sp,
    lineHeight = 22.sp,
    letterSpacing = 0.sp,
    color = TextPrimary
)
private val TrackSubtitleStyle = TextStyle(
    fontFamily = PlusJakartaFontFamily,
    fontWeight = FontWeight.W500,
    fontSize = 15.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.sp,
    color = TextSecondary
)
private val TrackDurationStyle = MonoTextStyle.copy(color = TextSecondary)

/**
 * 3-bar lime equalizer indicator per Section 8:
 * - 900ms loop staggered by 150ms
 * - Freezes at mid-height when paused or when OS reduced-motion is active
 */
@Composable
fun AnimatedEqualizerWaveIndicator(
    modifier: Modifier = Modifier,
    color: Color = TintBlue,
    isPaused: Boolean = false
) {
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    val isOccluded = LocalIsBackgroundOccluded.current
    val animsEnabled by PerfDiagnostics.infiniteAnimsEnabled.collectAsStateWithLifecycle()
    val freezeBars = isPaused || reducedMotion || isOccluded || !animsEnabled

    if (freezeBars) {
        Canvas(modifier = modifier.size(width = 16.dp, height = 16.dp)) {
            drawEqBars(color = color, b1 = 0.48f, b2 = 0.65f, b3 = 0.42f)
        }
        return
    }

    val transition = rememberInfiniteTransition(label = "eq_wave")
    val bar1State = transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(0)
        ),
        label = "h1"
    )
    val bar2State = transition.animateFloat(
        initialValue = 0.30f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(150)
        ),
        label = "h2"
    )
    val bar3State = transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(300)
        ),
        label = "h3"
    )

    Canvas(
        modifier = modifier
            .size(width = 16.dp, height = 16.dp)
            .graphicsLayer {}
    ) {
        drawEqBars(
            color = color,
            b1 = bar1State.value,
            b2 = bar2State.value,
            b3 = bar3State.value
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawEqBars(
    color: Color,
    b1: Float,
    b2: Float,
    b3: Float
) {
    val barWidth = 3.dp.toPx()
    val gap = 2.dp.toPx()
    val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
    val totalHeight = size.height

    val h1 = (totalHeight * b1).coerceAtLeast(barWidth)
    val h2 = (totalHeight * b2).coerceAtLeast(barWidth)
    val h3 = (totalHeight * b3).coerceAtLeast(barWidth)

    drawRoundRect(
        color = color,
        topLeft = Offset(0f, totalHeight - h1),
        size = Size(barWidth, h1),
        cornerRadius = radius
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(barWidth + gap, totalHeight - h2),
        size = Size(barWidth, h2),
        cornerRadius = radius
    )
    drawRoundRect(
        color = color,
        topLeft = Offset((barWidth + gap) * 2f, totalHeight - h3),
        size = Size(barWidth, h3),
        cornerRadius = radius
    )
}

/**
 * Track row per Section 10:
 * - >= 56dp tall, 16dp side padding, 12dp gap
 * - Crisp Liquid Glass press spring + tap haptics
 */
@Composable
fun TrackItem(
    track: Track,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
    isPlaybackPaused: Boolean = false,
    onClick: () -> Unit,
    onMoreClick: (() -> Unit)? = null
) {
    val haptics = LocalSonnetHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val subtitleText = remember(track.artist, track.album) { "${track.artist} • ${track.album}" }
    val durationText = remember(track.durationMs) {
        if (track.durationMs > 0L) formatTrackDuration(track.durationMs) else null
    }

    val playingSemantics = if (isPlaying) {
        Modifier.semantics {
            contentDescription = "Now playing: ${track.title} by ${track.artist}"
        }
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .sonnetPressScale(interactionSource = interactionSource, scaleDown = 0.97f)
            .then(playingSemantics)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = {
                    haptics.tap()
                    onClick()
                }
            )
            .padding(start = 16.dp, end = if (onMoreClick != null) 4.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(TrackArtShape),
            contentAlignment = Alignment.Center
        ) {
            AlbumArt(
                uri = track.albumArtUri,
                modifier = Modifier.fillMaxSize(),
                maxSizePx = 144
            )
            if (isPlaying) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PlayingOverlayScrim),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedEqualizerWaveIndicator(
                        color = TintBlue,
                        isPaused = isPlaybackPaused
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = track.title,
                style = TrackTitleStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            BasicText(
                text = subtitleText,
                style = TrackSubtitleStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (durationText != null) {
            Spacer(modifier = Modifier.width(10.dp))
            BasicText(
                text = durationText,
                style = TrackDurationStyle,
                maxLines = 1
            )
        }

        if (onMoreClick != null) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClick = {
                            haptics.tap()
                            onMoreClick()
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = SonnetIcons.MoreVertical,
                    contentDescription = "More Options",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

internal fun formatTrackDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return if (seconds < 10L) "$minutes:0$seconds" else "$minutes:$seconds"
}
