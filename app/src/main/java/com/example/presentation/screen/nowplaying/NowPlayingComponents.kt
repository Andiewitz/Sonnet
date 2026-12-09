package com.example.presentation.screen.nowplaying

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.example.domain.model.Track
import com.example.presentation.component.AlbumArt
import com.example.presentation.component.AnimatedEqualizerWaveIndicator
import com.example.presentation.component.EqualizerIcon
import com.example.presentation.component.formatTrackDuration
import com.example.presentation.theme.ArtShadow
import com.example.presentation.theme.LocalMotionSettings
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.MonoTextStyle
import com.example.presentation.theme.PillShape
import com.example.presentation.theme.Radius2
import com.example.presentation.theme.Radius4
import com.example.presentation.theme.SonnetHapticType
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.SonnetMotion
import androidx.compose.material3.Surface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.example.player.SpectrumFrame
import com.example.presentation.theme.Radius3
import com.example.presentation.theme.SeparatorColor
import com.example.presentation.theme.Surface1
import com.example.presentation.theme.Surface2
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TintBlue
import com.example.presentation.theme.appleTopRubberBandOverscroll
import com.example.presentation.theme.sonnetClickable
import com.example.presentation.theme.sonnetPressScale
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

internal enum class NowPlayingMode {
    ARTWORK,
    SPECTRUM,
    QUEUE
}

private val PlayerPillGlass = Color.White.copy(alpha = 0.16f)
private val PlayerPillActive = Color.White.copy(alpha = 0.90f)
private val PlayerOnActiveDark = Surface1

@Composable
internal fun ArtworkPlayerView(
    track: Track?,
    isPlaying: Boolean,
    isLiked: Boolean,
    skipDirection: Int,
    artworkTintState: State<Color>,
    onToggleLike: () -> Unit,
    onMoreClick: () -> Unit,
    onVerticalDrag: (Float) -> Unit,
    onVerticalDragEnd: () -> Unit,
    onVerticalDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    val artworkScaleState = animateFloatAsState(
        targetValue = if (reducedMotion || isPlaying) 1.0f else 0.85f,
        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.flexSpring(),
        label = "artwork_pause_scale"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        onVerticalDrag(dragAmount)
                    },
                    onDragEnd = onVerticalDragEnd,
                    onDragCancel = onVerticalDragCancel
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.weight(0.9f))

        // Large centered rounded artwork with ambient tint glow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .aspectRatio(1f)
                .graphicsLayer {
                    val s = artworkScaleState.value
                    scaleX = s
                    scaleY = s
                },
            contentAlignment = Alignment.Center
        ) {
            ArtworkAmbientGlow(
                artworkTintState = artworkTintState,
                isPlaying = isPlaying,
                reducedMotion = reducedMotion,
                modifier = Modifier.fillMaxSize()
            )

            AnimatedContent(
                targetState = track?.id to track?.albumArtUri,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(SonnetMotion.reducedFadeTween()) togetherWith
                            fadeOut(SonnetMotion.reducedFadeTween())
                    } else {
                        (slideInHorizontally(SonnetMotion.flexSpring()) { (it * 0.08f * skipDirection).roundToInt() } +
                            fadeIn(SonnetMotion.morphTween()))
                            .togetherWith(
                                slideOutHorizontally(SonnetMotion.stateTween()) { -(it * 0.08f * skipDirection).roundToInt() } +
                                    fadeOut(SonnetMotion.stateTween())
                            )
                    }
                },
                label = "artwork_skip_transition"
            ) { (_, uri) ->
                AlbumArt(
                    uri = uri,
                    maxSizePx = 768,
                    modifier = Modifier
                        .fillMaxSize()
                        .shadow(
                            elevation = 28.dp,
                            shape = RoundedCornerShape(Radius4),
                            ambientColor = ArtShadow,
                            spotColor = ArtShadow
                        )
                        .clip(RoundedCornerShape(Radius4))
                )
            }
        }

        Spacer(modifier = Modifier.weight(1.0f))

        // Track Title & Artist on left + circular Favorite & More pills on right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedContent(
                targetState = (track?.title ?: "Unknown Track") to (track?.artist ?: "Unknown Artist"),
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(SonnetMotion.reducedFadeTween()) togetherWith
                            fadeOut(SonnetMotion.reducedFadeTween())
                    } else {
                        (fadeIn(SonnetMotion.stateTween()) +
                            slideInHorizontally(SonnetMotion.flexSpring()) { (it * 0.14f * skipDirection).roundToInt() }) togetherWith
                            (fadeOut(tween(150)) +
                                slideOutHorizontally(SonnetMotion.stateTween()) { -(it * 0.14f * skipDirection).roundToInt() })
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                label = "track_title_artist"
            ) { (title, artist) ->
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            lineHeight = 28.sp
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = artist,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Normal,
                            fontSize = 18.sp
                        ),
                        color = TextPrimary.copy(alpha = 0.70f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            PlayerActionPills(
                isLiked = isLiked,
                hasTrack = track != null,
                onToggleLike = onToggleLike,
                onMoreClick = onMoreClick
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
    }
}

@Composable
private fun ArtworkAmbientGlow(
    artworkTintState: State<Color>,
    isPlaying: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val brushCache = remember {
        object {
            var tint: Color = Color.Unspecified
            var brush: Brush? = null
        }
    }

    val drawGlowModifier = Modifier.drawBehind {
        val tint = artworkTintState.value
        val brush = if (brushCache.tint == tint && brushCache.brush != null) {
            brushCache.brush!!
        } else {
            Brush.radialGradient(
                colors = listOf(tint.copy(alpha = 0.78f), Color.Transparent)
            ).also {
                brushCache.tint = tint
                brushCache.brush = it
            }
        }
        drawCircle(brush = brush)
    }

    val animsEnabled by com.example.debug.PerfDiagnostics.infiniteAnimsEnabled.collectAsStateWithLifecycle()
    if (reducedMotion || !isPlaying || !animsEnabled) {
        val staticAlpha = if (reducedMotion) 0.30f else 0.18f
        Box(
            modifier = modifier
                .graphicsLayer { alpha = staticAlpha }
                .then(drawGlowModifier)
        )
        return
    }

    val infiniteTransition = rememberInfiniteTransition(label = "ambient_glow_pulse")
    val glowAlphaState = infiniteTransition.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    Box(
        modifier = modifier
            .graphicsLayer { alpha = glowAlphaState.value }
            .then(drawGlowModifier)
    )
}

@Composable
internal fun LiveSpectrumPlayerView(
    track: Track?,
    spectrumFlow: StateFlow<SpectrumFrame>,
    isPlaying: Boolean,
    isLiked: Boolean,
    artworkTintState: State<Color>,
    onToggleLike: () -> Unit,
    onMoreClick: () -> Unit,
    onVerticalDrag: (Float) -> Unit,
    onVerticalDragEnd: () -> Unit,
    onVerticalDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        onVerticalDrag(dragAmount)
                    },
                    onDragEnd = onVerticalDragEnd,
                    onDragCancel = onVerticalDragCancel
                )
            }
    ) {
        // Compact Track Header matching QueuePlayerView
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AlbumArt(
                uri = track?.albumArtUri,
                maxSizePx = 192,
                modifier = Modifier
                    .size(48.dp)
                    .shadow(8.dp, RoundedCornerShape(Radius2), ambientColor = ArtShadow, spotColor = ArtShadow)
                    .clip(RoundedCornerShape(Radius2))
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = track?.title ?: "Unknown Track",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = track?.artist ?: "Unknown Artist",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary.copy(alpha = 0.70f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            PlayerActionPills(
                isLiked = isLiked,
                hasTrack = track != null,
                onToggleLike = onToggleLike,
                onMoreClick = onMoreClick
            )
        }

        Spacer(modifier = Modifier.weight(0.35f))

        // Live 24-Band Logarithmic PCM FFT Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .testTag("now_playing_spectrum_canvas"),
            color = Color.Black.copy(alpha = 0.28f),
            shape = RoundedCornerShape(Radius4),
            border = BorderStroke(1.dp, SeparatorColor)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                val spectrumState = spectrumFlow.collectAsStateWithLifecycle()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isPlaying) "LIVE PCM FFT" else "PAUSED",
                        style = MonoTextStyle.copy(fontSize = 11.sp, letterSpacing = 0.8.sp),
                        color = TextPrimary.copy(alpha = 0.68f)
                    )
                    SpectrumRmsReadout(
                        spectrumState = spectrumState,
                        isPlaying = isPlaying
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                val barBrushCache = remember {
                    object {
                        var height: Float = -1f
                        var brush: Brush? = null
                    }
                }
                val horizonColor = remember { Color.White.copy(alpha = 0.12f) }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .graphicsLayer {}
                ) {
                    val bands = spectrumState.value.bands
                    val count = bands.size.coerceAtLeast(1)
                    val gap = 4.dp.toPx()
                    val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
                    val corner = CornerRadius(barW / 2f, barW / 2f)
                    val midY = size.height * 0.66f
                    val maxUp = midY - 4.dp.toPx()
                    val maxDown = (size.height - midY - 4.dp.toPx()).coerceAtLeast(0f)
                    val minUpH = 3.dp.toPx()
                    val minDownH = 1.5.dp.toPx()
                    val reflectTop = midY + 2.dp.toPx()

                    val barBrush = if (barBrushCache.height == size.height && barBrushCache.brush != null) {
                        barBrushCache.brush!!
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.94f),
                                TintBlue.copy(alpha = 0.85f)
                            ),
                            startY = midY - maxUp,
                            endY = midY
                        ).also {
                            barBrushCache.height = size.height
                            barBrushCache.brush = it
                        }
                    }

                    // Subtle horizon line
                    drawLine(
                        color = horizonColor,
                        start = Offset(0f, midY),
                        end = Offset(size.width, midY),
                        strokeWidth = 1.dp.toPx()
                    )

                    for (i in 0 until count) {
                        val mag = bands[i].coerceIn(0f, 1f)
                        val x = i * (barW + gap)
                        val upH = (mag * maxUp).coerceAtLeast(minUpH)
                        val downH = (mag * maxDown * 0.55f).coerceAtLeast(minDownH)

                        // Primary upward magnitude bar (shared cached vertical shader)
                        drawRoundRect(
                            brush = barBrush,
                            topLeft = Offset(x, midY - upH),
                            size = Size(barW, upH),
                            cornerRadius = corner
                        )

                        // Soft mirrored reflection below horizon
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.14f + mag * 0.16f),
                            topLeft = Offset(x, reflectTop),
                            size = Size(barW, downH),
                            cornerRadius = corner
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf("40 Hz", "250 Hz", "1 kHz", "4 kHz", "16 kHz").forEach { tick ->
                        Text(
                            text = tick,
                            style = MonoTextStyle.copy(fontSize = 10.sp),
                            color = TextPrimary.copy(alpha = 0.48f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(0.65f))
    }
}

@Composable
internal fun QueuePlayerView(
    currentTrack: Track?,
    queueTracks: List<Track>,
    isPlaying: Boolean,
    isLiked: Boolean,
    shuffleModeEnabled: Boolean,
    repeatMode: Int,
    onToggleLike: () -> Unit,
    onMoreClick: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onSelectQueueTrack: (Int) -> Unit,
    onRemoveQueueTrack: (Int) -> Unit,
    onClearUpcoming: () -> Unit,
    onVerticalDrag: (Float) -> Unit,
    onVerticalDragEnd: () -> Unit,
    onVerticalDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion

    val activeIndex = remember(queueTracks, currentTrack?.id) {
        if (currentTrack == null) -1 else queueTracks.indexOfFirst { it.id == currentTrack.id }
    }
    val listState = rememberLazyListState()

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0 && activeIndex < queueTracks.size) {
            listState.animateScrollToItem(activeIndex)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Compact Track Header (gesture-dismissible)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            onVerticalDrag(dragAmount)
                        },
                        onDragEnd = onVerticalDragEnd,
                        onDragCancel = onVerticalDragCancel
                    )
                }
                .padding(top = 6.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AlbumArt(
                uri = currentTrack?.albumArtUri,
                maxSizePx = 192,
                modifier = Modifier
                    .size(48.dp)
                    .shadow(8.dp, RoundedCornerShape(Radius2), ambientColor = ArtShadow, spotColor = ArtShadow)
                    .clip(RoundedCornerShape(Radius2))
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = currentTrack?.title ?: "Unknown Track",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = currentTrack?.artist ?: "Unknown Artist",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary.copy(alpha = 0.70f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            PlayerActionPills(
                isLiked = isLiked,
                hasTrack = currentTrack != null,
                onToggleLike = onToggleLike,
                onMoreClick = onMoreClick
            )
        }

        // Wide Capsule Toggles: Shuffle & Repeat (only real player modes)
        val isLoopOnce = repeatMode == Player.REPEAT_MODE_ONE
        val isRepeatActive = repeatMode == Player.REPEAT_MODE_ONE || repeatMode == Player.REPEAT_MODE_ALL

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QueueModeTogglePill(
                active = shuffleModeEnabled,
                onClick = {
                    haptics.toggle(!shuffleModeEnabled)
                    onToggleShuffle()
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("now_playing_shuffle")
            ) { contentTint ->
                Icon(
                    imageVector = SonnetIcons.Shuffle,
                    contentDescription = "Shuffle",
                    tint = contentTint,
                    modifier = Modifier.size(20.dp)
                )
            }

            QueueModeTogglePill(
                active = isRepeatActive,
                onClick = {
                    haptics.toggle(!isLoopOnce)
                    onToggleRepeat()
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("now_playing_repeat")
            ) { contentTint ->
                Icon(
                    imageVector = if (isLoopOnce) SonnetIcons.RepeatOne else SonnetIcons.Repeat,
                    contentDescription = if (isLoopOnce) "Repeat One" else "Repeat All",
                    tint = contentTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Playing Next",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary
            )
            if (queueTracks.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (queueTracks.size == 1) "1 song" else "${queueTracks.size} songs",
                        style = MonoTextStyle,
                        color = TextPrimary.copy(alpha = 0.62f)
                    )
                    if (queueTracks.size > 1) {
                        val clearInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .size(width = 60.dp, height = 48.dp)
                                .sonnetPressScale(clearInteraction, scaleDown = 0.92f)
                                .clip(PillShape)
                                .clickable(
                                    interactionSource = clearInteraction,
                                    indication = ripple(bounded = true),
                                    onClick = {
                                        haptics.tap()
                                        onClearUpcoming()
                                    }
                                )
                                .testTag("queue_clear_upcoming_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(PillShape)
                                    .background(PlayerPillGlass)
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = androidx.compose.ui.res.stringResource(com.example.R.string.queue_clear_upcoming),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (queueTracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Queue is empty",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary.copy(alpha = 0.62f)
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .appleTopRubberBandOverscroll(),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                itemsIndexed(
                    items = queueTracks,
                    key = { index, item -> "${item.id}_$index" }
                ) { index, queueTrack ->
                    val isCurrent = currentTrack?.id == queueTrack.id && index == activeIndex
                    QueueTrackRow(
                        index = index,
                        track = queueTrack,
                        isCurrent = isCurrent,
                        isPlaybackPaused = !isPlaying,
                        reducedMotion = reducedMotion,
                        onClick = { onSelectQueueTrack(index) },
                        onRemoveClick = { onRemoveQueueTrack(index) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Composable
private fun QueueModeTogglePill(
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Color) -> Unit
) {
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor by animateColorAsState(
        targetValue = if (active) PlayerPillActive else PlayerPillGlass,
        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
        label = "queue_pill_bg"
    )
    val contentTint by animateColorAsState(
        targetValue = if (active) PlayerOnActiveDark else TextPrimary,
        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
        label = "queue_pill_tint"
    )

    Box(
        modifier = modifier
            .height(44.dp)
            .sonnetPressScale(interactionSource = interactionSource, scaleDown = 0.96f)
            .clip(PillShape)
            .background(bgColor)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content(contentTint)
    }
}

@Composable
private fun QueueTrackRow(
    index: Int,
    track: Track,
    isCurrent: Boolean,
    isPlaybackPaused: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalSonnetHaptics.current
    val rowBg by animateColorAsState(
        targetValue = if (isCurrent) Color.White.copy(alpha = 0.12f) else Color.Transparent,
        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
        label = "queue_row_bg"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius4))
            .background(rowBg)
            .sonnetClickable(
                scaleDown = 0.98f,
                hapticType = SonnetHapticType.TAP,
                onClick = onClick
            )
            .padding(start = 8.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(Radius2)),
            contentAlignment = Alignment.Center
        ) {
            AlbumArt(
                uri = track.albumArtUri,
                maxSizePx = 192,
                modifier = Modifier.fillMaxSize()
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.52f)),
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
            Text(
                text = track.title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                ),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary.copy(alpha = 0.66f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (track.durationMs > 0L) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formatTrackDuration(track.durationMs),
                style = MonoTextStyle,
                color = TextPrimary.copy(alpha = 0.60f)
            )
        }

        val removeInteraction = remember { MutableInteractionSource() }
        androidx.compose.material3.IconButton(
            onClick = {
                haptics.tap()
                onRemoveClick()
            },
            interactionSource = removeInteraction,
            modifier = Modifier
                .size(48.dp)
                .sonnetPressScale(removeInteraction, scaleDown = 0.88f)
                .testTag("queue_remove_$index")
        ) {
            Icon(
                imageVector = SonnetIcons.Close,
                contentDescription = androidx.compose.ui.res.stringResource(
                    com.example.R.string.queue_remove_track_cd,
                    track.title
                ),
                tint = TextPrimary.copy(alpha = 0.55f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
internal fun PlayerActionPills(
    isLiked: Boolean,
    hasTrack: Boolean,
    onToggleLike: () -> Unit,
    onMoreClick: () -> Unit
) {
    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Circular Favorite Heart Pill (44dp touch target, 34dp visual pill)
        val heartInteraction = remember { MutableInteractionSource() }
        val burstProgress = remember { Animatable(0f) }
        var previousLiked by remember { mutableStateOf(isLiked) }

        LaunchedEffect(isLiked) {
            if (isLiked && !previousLiked && !reducedMotion) {
                burstProgress.snapTo(0f)
                burstProgress.animateTo(1f, animationSpec = tween(360, easing = SonnetMotion.StandardEasing))
            }
            previousLiked = isLiked
        }

        val heartScale by animateFloatAsState(
            targetValue = if (!reducedMotion && isLiked) 1.15f else 1f,
            animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.iconPopSpring(),
            label = "heart_pop_scale"
        )

        Box(
            modifier = Modifier
                .size(44.dp)
                .sonnetPressScale(heartInteraction, scaleDown = 0.88f)
                .clip(CircleShape)
                .clickable(
                    interactionSource = heartInteraction,
                    indication = ripple(bounded = true),
                    onClick = {
                        if (!isLiked) haptics.confirm() else haptics.tap()
                        onToggleLike()
                    }
                )
                .drawBehind {
                    val p = burstProgress.value
                    if (!reducedMotion && p > 0f && p < 1f) {
                        val radius = (size.minDimension * 0.28f) + (size.minDimension * 0.26f * p)
                        drawCircle(
                            color = TextPrimary.copy(alpha = (1f - p) * 0.55f),
                            radius = radius,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }
                .testTag("now_playing_like_button"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(PlayerPillGlass),
                contentAlignment = Alignment.Center
            ) {
                Crossfade(
                    targetState = isLiked,
                    animationSpec = tween(if (reducedMotion) 120 else 180),
                    label = "favorite_heart_crossfade"
                ) { liked ->
                    Icon(
                        imageVector = if (liked) SonnetIcons.HeartFilled else SonnetIcons.HeartOutline,
                        contentDescription = if (liked) "Remove from favorites" else "Favorite",
                        tint = TextPrimary,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer {
                                scaleX = heartScale
                                scaleY = heartScale
                            }
                    )
                }
            }
        }

        // Circular More Pill opening the Track Action Sheet
        val moreInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .size(44.dp)
                .sonnetPressScale(moreInteraction, scaleDown = 0.88f)
                .clip(CircleShape)
                .clickable(
                    interactionSource = moreInteraction,
                    indication = ripple(bounded = true),
                    enabled = hasTrack,
                    onClick = {
                        haptics.tap()
                        onMoreClick()
                    }
                )
                .testTag("now_playing_more_button"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(PlayerPillGlass),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = SonnetIcons.Ellipsis,
                    contentDescription = "More options",
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SpectrumRmsReadout(
    spectrumState: State<SpectrumFrame>,
    isPlaying: Boolean
) {
    val rmsPct by remember(spectrumState) {
        derivedStateOf { (spectrumState.value.rms * 100f).roundToInt().coerceIn(0, 100) }
    }
    Text(
        text = "RMS ${rmsPct}%",
        style = MonoTextStyle.copy(fontSize = 11.sp),
        color = if (isPlaying) TextPrimary.copy(alpha = 0.85f) else TextPrimary.copy(alpha = 0.45f)
    )
}

@Composable
internal fun AppleMusicScrubber(
    duration: Long,
    viewModel: NowPlayingViewModel
) {
    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    val currentPositionState = viewModel.currentPosition.collectAsStateWithLifecycle()
    val safeDuration = duration.coerceAtLeast(1L)

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var lastHapticBucket by remember { mutableIntStateOf(-1) }

    val thumbSizeState = animateDpAsState(
        targetValue = if (isScrubbing) 14.dp else 0.dp,
        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.pressSpring(),
        label = "scrubber_thumb_size"
    )
    val haloSizeState = animateDpAsState(
        targetValue = if (!reducedMotion && isScrubbing) 26.dp else 0.dp,
        animationSpec = SonnetMotion.pressSpring(),
        label = "scrubber_halo_size"
    )
    val trackHeightState = animateDpAsState(
        targetValue = if (!reducedMotion && isScrubbing) 8.dp else 6.dp,
        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.pressSpring(),
        label = "scrubber_track_height"
    )

    val trackBgColor = remember { TextPrimary.copy(alpha = 0.24f) }
    val trackFillColor = remember { TextPrimary.copy(alpha = 0.88f) }
    val haloColor = remember { TextPrimary.copy(alpha = 0.22f) }

    fun handleScrubBucketHaptic(fraction: Float) {
        val bucket = (fraction * 20f).roundToInt().coerceIn(0, 20)
        if (bucket != lastHapticBucket) {
            if (lastHapticBucket != -1) {
                if (bucket == 0 || bucket == 20) {
                    haptics.confirm()
                } else {
                    haptics.tick()
                }
            }
            lastHapticBucket = bucket
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .pointerInput(safeDuration) {
                    detectTapGestures { offset ->
                        val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        haptics.tick()
                        viewModel.seekTo((fraction * safeDuration).toLong())
                    }
                }
                .pointerInput(safeDuration) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isScrubbing = true
                            val start = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            scrubFraction = start
                            lastHapticBucket = (start * 20f).roundToInt().coerceIn(0, 20)
                            haptics.gestureStart()
                        },
                        onDragEnd = {
                            viewModel.seekTo((scrubFraction * safeDuration).toLong())
                            isScrubbing = false
                            lastHapticBucket = -1
                        },
                        onDragCancel = {
                            isScrubbing = false
                            lastHapticBucket = -1
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val next = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            scrubFraction = next
                            handleScrubBucketHaptic(next)
                        }
                    )
                }
        ) {
            val widthPx = size.width
            val centerY = size.height / 2f
            val trackH = trackHeightState.value.toPx()
            val trackTop = centerY - trackH / 2f
            val corner = CornerRadius(trackH / 2f, trackH / 2f)
            val progress = if (isScrubbing) {
                scrubFraction.coerceIn(0f, 1f)
            } else {
                (currentPositionState.value.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
            }

            drawRoundRect(
                color = trackBgColor,
                topLeft = Offset(0f, trackTop),
                size = Size(widthPx, trackH),
                cornerRadius = corner
            )

            val fillW = widthPx * progress
            if (fillW > 0f) {
                drawRoundRect(
                    color = trackFillColor,
                    topLeft = Offset(0f, trackTop),
                    size = Size(fillW, trackH),
                    cornerRadius = corner
                )
            }

            val haloRadius = haloSizeState.value.toPx() / 2f
            if (haloRadius > 0f) {
                val cx = (progress * widthPx).coerceIn(haloRadius, (widthPx - haloRadius).coerceAtLeast(haloRadius))
                drawCircle(
                    color = haloColor,
                    radius = haloRadius,
                    center = Offset(cx, centerY)
                )
            }

            val thumbRadius = thumbSizeState.value.toPx() / 2f
            if (thumbRadius > 0f) {
                val cx = (progress * widthPx).coerceIn(thumbRadius, (widthPx - thumbRadius).coerceAtLeast(thumbRadius))
                drawCircle(
                    color = TextPrimary,
                    radius = thumbRadius,
                    center = Offset(cx, centerY)
                )
            }
        }

        val displaySeconds by remember(safeDuration, currentPositionState) {
            derivedStateOf {
                val ms = if (isScrubbing) (scrubFraction * safeDuration).toLong() else currentPositionState.value
                (ms.coerceIn(0L, safeDuration)) / 1000L
            }
        }
        val displayMs = displaySeconds * 1000L
        val remainingMs = (safeDuration - displayMs).coerceAtLeast(0L)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatTrackDuration(displayMs),
                style = MonoTextStyle,
                color = TextPrimary.copy(alpha = 0.60f)
            )
            Text(
                text = "-${formatTrackDuration(remainingMs)}",
                style = MonoTextStyle,
                color = TextPrimary.copy(alpha = 0.60f)
            )
        }
    }
}

@Composable
internal fun AppleMusicTransportRow(
    isPlaying: Boolean,
    onPreviousClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit
) {
    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val prevInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .size(64.dp)
                .sonnetPressScale(prevInteraction, scaleDown = 0.86f)
                .clip(CircleShape)
                .clickable(
                    interactionSource = prevInteraction,
                    indication = ripple(bounded = true),
                    onClick = {
                        haptics.tap()
                        onPreviousClick()
                    }
                )
                .testTag("now_playing_previous"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = SonnetIcons.RewindFilled,
                contentDescription = "Previous",
                tint = TextPrimary,
                modifier = Modifier.size(40.dp)
            )
        }

        val playInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .size(76.dp)
                .sonnetPressScale(playInteraction, scaleDown = 0.88f)
                .clip(CircleShape)
                .clickable(
                    interactionSource = playInteraction,
                    indication = ripple(bounded = true),
                    onClick = {
                        haptics.tap()
                        onPlayPauseClick()
                    }
                )
                .testTag("now_playing_play_pause"),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = isPlaying,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(SonnetMotion.reducedFadeTween()) togetherWith
                            fadeOut(SonnetMotion.reducedFadeTween())
                    } else {
                        (scaleIn(SonnetMotion.iconPopSpring()) + fadeIn(tween(140))) togetherWith
                            (scaleOut(tween(90)) + fadeOut(tween(90)))
                    }
                },
                label = "play_pause_glyph"
            ) { playing ->
                Icon(
                    imageVector = if (playing) SonnetIcons.PauseFilled else SonnetIcons.PlayFilled,
                    contentDescription = if (playing) "Pause" else "Play",
                    tint = TextPrimary,
                    modifier = Modifier.size(50.dp)
                )
            }
        }

        val nextInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .size(64.dp)
                .sonnetPressScale(nextInteraction, scaleDown = 0.86f)
                .clip(CircleShape)
                .clickable(
                    interactionSource = nextInteraction,
                    indication = ripple(bounded = true),
                    onClick = {
                        haptics.tap()
                        onNextClick()
                    }
                )
                .testTag("now_playing_next"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = SonnetIcons.FastForwardFilled,
                contentDescription = "Next",
                tint = TextPrimary,
                modifier = Modifier.size(40.dp)
            )
        }
    }
}

@Composable
internal fun BottomUtilityRow(
    isEqEnabled: Boolean,
    isSleepTimerActive: Boolean,
    activeMode: NowPlayingMode,
    onEqualizerClick: () -> Unit,
    onSpectrumToggleClick: () -> Unit,
    onSleepTimerClick: () -> Unit,
    onQueueToggleClick: () -> Unit
) {
    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion

    val eqInteraction = remember { MutableInteractionSource() }
    val spectrumInteraction = remember { MutableInteractionSource() }
    val sleepInteraction = remember { MutableInteractionSource() }
    val queueInteraction = remember { MutableInteractionSource() }

    val isSpectrumVisible = activeMode == NowPlayingMode.SPECTRUM
    val isQueueVisible = activeMode == NowPlayingMode.QUEUE

    val spectrumPillBg by animateColorAsState(
        targetValue = if (isSpectrumVisible) PlayerPillActive else Color.Transparent,
        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
        label = "spectrum_utility_bg"
    )
    val spectrumIconTint by animateColorAsState(
        targetValue = if (isSpectrumVisible) PlayerOnActiveDark else TextPrimary.copy(alpha = 0.72f),
        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
        label = "spectrum_utility_tint"
    )

    val queuePillBg by animateColorAsState(
        targetValue = if (isQueueVisible) PlayerPillActive else Color.Transparent,
        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
        label = "queue_utility_bg"
    )
    val queueIconTint by animateColorAsState(
        targetValue = if (isQueueVisible) PlayerOnActiveDark else TextPrimary.copy(alpha = 0.72f),
        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
        label = "queue_utility_tint"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. Equalizer utility icon + subtle active dot
        Box(
            modifier = Modifier
                .size(48.dp)
                .sonnetPressScale(eqInteraction, scaleDown = 0.88f)
                .clip(RoundedCornerShape(Radius3))
                .clickable(
                    interactionSource = eqInteraction,
                    indication = ripple(bounded = true),
                    onClick = {
                        haptics.tap()
                        onEqualizerClick()
                    }
                )
                .testTag("now_playing_eq_button"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.size(width = 40.dp, height = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                EqualizerIcon(
                    tint = if (isEqEnabled) TextPrimary else TextPrimary.copy(alpha = 0.72f),
                    size = 21.dp
                )
                if (isEqEnabled) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(TintBlue)
                    )
                }
            }
        }

        // 2. Live PCM FFT Spectrum mode toggle pill
        Box(
            modifier = Modifier
                .size(48.dp)
                .sonnetPressScale(spectrumInteraction, scaleDown = 0.88f)
                .clip(RoundedCornerShape(Radius3))
                .clickable(
                    interactionSource = spectrumInteraction,
                    indication = ripple(bounded = true),
                    onClick = {
                        haptics.tap()
                        onSpectrumToggleClick()
                    }
                )
                .testTag("now_playing_spectrum_toggle"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = 40.dp, height = 32.dp)
                    .clip(RoundedCornerShape(Radius3))
                    .background(spectrumPillBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = SonnetIcons.Waveform,
                    contentDescription = if (isSpectrumVisible) "Show Artwork" else "Show Live Spectrum",
                    tint = spectrumIconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        // 3. Sleep Timer utility icon + active dot
        Box(
            modifier = Modifier
                .size(48.dp)
                .sonnetPressScale(sleepInteraction, scaleDown = 0.88f)
                .clip(RoundedCornerShape(Radius3))
                .clickable(
                    interactionSource = sleepInteraction,
                    indication = ripple(bounded = true),
                    onClick = {
                        haptics.tap()
                        onSleepTimerClick()
                    }
                )
                .testTag("now_playing_sleep_timer_button"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.size(width = 40.dp, height = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = SonnetIcons.SleepTimer,
                    contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.sleep_timer_cd),
                    tint = if (isSleepTimerActive) TintBlue else TextPrimary.copy(alpha = 0.72f),
                    modifier = Modifier.size(20.dp)
                )
                if (isSleepTimerActive) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(TintBlue)
                    )
                }
            }
        }

        // 4. Queue mode toggle pill
        Box(
            modifier = Modifier
                .size(48.dp)
                .sonnetPressScale(queueInteraction, scaleDown = 0.88f)
                .clip(RoundedCornerShape(Radius3))
                .clickable(
                    interactionSource = queueInteraction,
                    indication = ripple(bounded = true),
                    onClick = {
                        haptics.tap()
                        onQueueToggleClick()
                    }
                )
                .testTag("now_playing_queue_toggle"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = 40.dp, height = 32.dp)
                    .clip(RoundedCornerShape(Radius3))
                    .background(queuePillBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = SonnetIcons.Queue,
                    contentDescription = if (isQueueVisible) "Show Artwork" else "Show Queue",
                    tint = queueIconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
