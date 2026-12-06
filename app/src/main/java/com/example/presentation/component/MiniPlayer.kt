package com.example.presentation.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.Track
import com.example.presentation.theme.LiquidGlassSurface
import com.example.presentation.theme.LocalMotionSettings
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.PillShape
import com.example.presentation.theme.Radius2
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.SonnetMotion
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.sonnetPressScale
import kotlinx.coroutines.flow.StateFlow

/**
 * Floating Liquid Glass Mini Player capsule per Sections 5.4 & 10:
 * - 64dp height, glass capsule, 44dp artwork (6dp radius)
 * - Fixed cardInteractionSource wiring so tapping the capsule flexes cleanly to 0.97f with haptics
 * - Trailing Play/Pause and Next buttons with crisp press springs and haptics
 */
@Composable
fun MiniPlayer(
    track: Track,
    isPlaying: Boolean,
    positionFlow: StateFlow<Long>,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit = {},
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    val cardInteractionSource = remember { MutableInteractionSource() }
    val playInteractionSource = remember { MutableInteractionSource() }
    val nextInteractionSource = remember { MutableInteractionSource() }

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .sonnetPressScale(interactionSource = cardInteractionSource, scaleDown = 0.97f)
            .clip(PillShape)
            .clickable(
                interactionSource = cardInteractionSource,
                indication = ripple(bounded = true),
                onClick = {
                    haptics.tap()
                    onClick()
                }
            )
            .testTag("mini_player"),
        shape = PillShape,
        elevation = 12.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 10.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Crossfade(
                    targetState = track.albumArtUri,
                    animationSpec = tween(if (reducedMotion) 120 else 280),
                    label = "mini_art_crossfade"
                ) { uri ->
                    AlbumArt(
                        uri = uri,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(Radius2)),
                        maxSizePx = 192
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = track.title to track.artist,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                            } else {
                                (fadeIn(tween(200)) + slideInVertically { it / 3 }) togetherWith
                                    (fadeOut(tween(160)) + slideOutVertically { -it / 3 })
                            }
                        },
                        label = "mini_player_text_anim"
                    ) { (title, artist) ->
                        Column {
                            Text(
                                text = title,
                                color = TextPrimary,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = artist,
                                color = TextSecondary,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        haptics.tap()
                        onPlayPauseClick()
                    },
                    interactionSource = playInteractionSource,
                    modifier = Modifier
                        .size(48.dp)
                        .sonnetPressScale(interactionSource = playInteractionSource, scaleDown = 0.88f)
                        .testTag("mini_player_play_pause")
                ) {
                    AnimatedContent(
                        targetState = isPlaying,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                            } else {
                                (fadeIn(tween(140)) + scaleIn(initialScale = 0.8f)) togetherWith
                                    (fadeOut(tween(90)) + scaleOut(targetScale = 0.8f))
                            }
                        },
                        label = "play_pause_icon"
                    ) { playing ->
                        Icon(
                            imageVector = if (playing) SonnetIcons.PauseFilled else SonnetIcons.PlayFilled,
                            contentDescription = if (playing) "Pause" else "Play",
                            tint = TextPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        haptics.tap()
                        onNextClick()
                    },
                    interactionSource = nextInteractionSource,
                    modifier = Modifier
                        .size(48.dp)
                        .sonnetPressScale(interactionSource = nextInteractionSource, scaleDown = 0.88f)
                        .testTag("mini_player_next")
                ) {
                    Icon(
                        imageVector = SonnetIcons.SkipNextFilled,
                        contentDescription = "Next track",
                        tint = TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            MiniPlayerStateFlowProgressBar(
                durationMs = track.durationMs,
                positionFlow = positionFlow,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp)
            )
        }
    }
}

@Composable
private fun MiniPlayerStateFlowProgressBar(
    durationMs: Long,
    positionFlow: StateFlow<Long>,
    modifier: Modifier = Modifier
) {
    val currentPositionState = positionFlow.collectAsStateWithLifecycle()
    val trackColor = remember { Color.White.copy(alpha = 0.14f) }
    val fillColor = remember { TextPrimary.copy(alpha = 0.60f) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
            .graphicsLayer {}
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = trackColor, cornerRadius = radius)
        val fraction = if (durationMs > 0L) {
            (currentPositionState.value.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        if (fraction > 0f) {
            drawRoundRect(
                color = fillColor,
                size = Size(width = size.width * fraction, height = size.height),
                cornerRadius = radius
            )
        }
    }
}
