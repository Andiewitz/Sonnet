package com.example.presentation.screen.nowplaying

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.SonnetApplication
import com.example.presentation.component.AddToPlaylistDialog
import com.example.presentation.component.EqualizerBottomSheet
import com.example.presentation.component.SleepTimerBottomSheet
import com.example.presentation.component.TrackActionSheet
import com.example.presentation.theme.BgPrimary
import com.example.presentation.theme.LocalMotionSettings
import com.example.presentation.theme.Radius5
import com.example.presentation.theme.SonnetMotion
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.rememberArtworkTint
import com.example.presentation.theme.sonnetClickable
import kotlinx.coroutines.launch

@Composable
fun NowPlayingScreen(
    trackId: Long,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToAlbum: (String) -> Unit = {},
    onNavigateToArtist: (String) -> Unit = {},
    onVerticalDrag: (Float) -> Unit = {},
    onVerticalDragEnd: () -> Unit = {},
    onVerticalDragCancel: () -> Unit = {}
) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as SonnetApplication).container
    val viewModel: NowPlayingViewModel = viewModel(
        factory = NowPlayingViewModel.provideFactory(appContainer.getTrackByIdUseCase, appContainer.audioPlayer)
    )

    val reducedMotion = LocalMotionSettings.current.reducedMotion

    LaunchedEffect(trackId) {
        if (trackId != -1L && viewModel.currentTrack.value?.id != trackId) {
            viewModel.loadTrack(trackId)
        }
    }

    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val track by viewModel.currentTrack.collectAsStateWithLifecycle()
    val shuffleModeEnabled by viewModel.shuffleModeEnabled.collectAsStateWithLifecycle()
    val repeatMode by viewModel.repeatMode.collectAsStateWithLifecycle()
    val queueTracks by viewModel.queueTracks.collectAsStateWithLifecycle()
    val sleepTimerRemainingMs by viewModel.sleepTimerRemainingMs.collectAsStateWithLifecycle()
    val sleepTimerEndOfTrack by viewModel.sleepTimerEndOfTrack.collectAsStateWithLifecycle()
    val isEqEnabled by appContainer.audioPlayer.equalizerManager.isEnabled.collectAsStateWithLifecycle()
    val favoriteTrackIds by appContainer.userPreferencesDataStore.favoriteTrackIds
        .collectAsStateWithLifecycle(initialValue = emptySet())
    val coroutineScope = rememberCoroutineScope()

    var activeMode by rememberSaveable { mutableStateOf(NowPlayingMode.ARTWORK) }
    val isLiked = track?.id?.let { favoriteTrackIds.contains(it) } == true
    var skipDirection by remember { mutableIntStateOf(1) }
    var showTrackActions by remember { mutableStateOf(false) }
    var showAddToPlaylistDialog by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var showSleepTimer by remember { mutableStateOf(false) }

    BackHandler(enabled = activeMode != NowPlayingMode.ARTWORK) {
        activeMode = NowPlayingMode.ARTWORK
    }

    val duration = track?.durationMs ?: 1L
    val artworkTintState = rememberArtworkTint(track?.albumArtUri, animationDurationMs = 600)

    val toggleFavorite: () -> Unit = {
        track?.id?.let { id ->
            coroutineScope.launch {
                appContainer.userPreferencesDataStore.toggleFavoriteTrack(id)
            }
        }
    }

    val backdropCache = remember {
        object {
            var tint: Color = Color.Unspecified
            var brush: Brush? = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(topStart = Radius5, topEnd = Radius5))
            .background(BgPrimary)
            .drawBehind {
                val tint = artworkTintState.value
                val brush = if (backdropCache.tint == tint && backdropCache.brush != null) {
                    backdropCache.brush!!
                } else {
                    val topBackdropColor = lerp(tint, Color.White, 0.06f)
                    val bottomBackdropColor = lerp(tint, BgPrimary, 0.42f)
                    Brush.verticalGradient(
                        0.0f to topBackdropColor,
                        0.55f to tint,
                        1.0f to bottomBackdropColor
                    ).also {
                        backdropCache.tint = tint
                        backdropCache.brush = it
                    }
                }
                drawRect(brush = brush)
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Subtle Top Drag Handle + Swipe-Down Gesture Zone (no top bar icons)
            Box(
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
                    .padding(top = 8.dp, bottom = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(TextPrimary.copy(alpha = 0.28f))
                        .sonnetClickable(scaleDown = 0.92f) { onBackClick() }
                )
            }

            // Switchable Upper Region: Artwork <-> Live PCM FFT <-> Queue
            AnimatedContent(
                targetState = activeMode,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(SonnetMotion.reducedFadeTween()) togetherWith
                            fadeOut(SonnetMotion.reducedFadeTween())
                    } else {
                        (fadeIn(SonnetMotion.morphTween()) +
                            scaleIn(initialScale = 0.96f, animationSpec = SonnetMotion.flexSpring()))
                            .togetherWith(
                                fadeOut(SonnetMotion.stateTween()) +
                                    scaleOut(targetScale = 0.96f, animationSpec = SonnetMotion.stateTween())
                            )
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "player_mode_transition"
            ) { mode ->
                when (mode) {
                    NowPlayingMode.QUEUE -> {
                        QueuePlayerView(
                            currentTrack = track,
                            queueTracks = queueTracks,
                            isPlaying = isPlaying,
                            isLiked = isLiked,
                            shuffleModeEnabled = shuffleModeEnabled,
                            repeatMode = repeatMode,
                            onToggleLike = toggleFavorite,
                            onMoreClick = { showTrackActions = true },
                            onToggleShuffle = { viewModel.toggleShuffle() },
                            onToggleRepeat = { viewModel.toggleRepeat() },
                            onSelectQueueTrack = { index ->
                                skipDirection = 1
                                viewModel.playQueueTrack(index)
                            },
                            onRemoveQueueTrack = { index -> viewModel.removeQueueTrack(index) },
                            onClearUpcoming = { viewModel.clearUpcomingQueue() },
                            onVerticalDrag = onVerticalDrag,
                            onVerticalDragEnd = onVerticalDragEnd,
                            onVerticalDragCancel = onVerticalDragCancel
                        )
                    }
                    NowPlayingMode.SPECTRUM -> {
                        LiveSpectrumPlayerView(
                            track = track,
                            spectrumFlow = appContainer.audioPlayer.spectrumFlow,
                            isPlaying = isPlaying,
                            isLiked = isLiked,
                            artworkTintState = artworkTintState,
                            onToggleLike = toggleFavorite,
                            onMoreClick = { showTrackActions = true },
                            onVerticalDrag = onVerticalDrag,
                            onVerticalDragEnd = onVerticalDragEnd,
                            onVerticalDragCancel = onVerticalDragCancel
                        )
                    }
                    NowPlayingMode.ARTWORK -> {
                        ArtworkPlayerView(
                            track = track,
                            isPlaying = isPlaying,
                            isLiked = isLiked,
                            skipDirection = skipDirection,
                            artworkTintState = artworkTintState,
                            onToggleLike = toggleFavorite,
                            onMoreClick = { showTrackActions = true },
                            onVerticalDrag = onVerticalDrag,
                            onVerticalDragEnd = onVerticalDragEnd,
                            onVerticalDragCancel = onVerticalDragCancel
                        )
                    }
                }
            }

            // Persistent Lower Dock: Scrubber + 3-Button Transport + Bottom Utility Bar
            AppleMusicScrubber(
                duration = duration,
                viewModel = viewModel
            )

            Spacer(modifier = Modifier.height(18.dp))

            AppleMusicTransportRow(
                isPlaying = isPlaying,
                onPreviousClick = {
                    skipDirection = -1
                    viewModel.skipToPrevious()
                },
                onPlayPauseClick = { viewModel.togglePlayPause() },
                onNextClick = {
                    skipDirection = 1
                    viewModel.skipToNext()
                }
            )

            Spacer(modifier = Modifier.height(20.dp))

            BottomUtilityRow(
                isEqEnabled = isEqEnabled,
                activeMode = activeMode,
                onEqualizerClick = { showEqualizer = true },
                onSpectrumToggleClick = {
                    activeMode = if (activeMode == NowPlayingMode.SPECTRUM) {
                        NowPlayingMode.ARTWORK
                    } else {
                        NowPlayingMode.SPECTRUM
                    }
                },
                onQueueToggleClick = {
                    activeMode = if (activeMode == NowPlayingMode.QUEUE) {
                        NowPlayingMode.ARTWORK
                    } else {
                        NowPlayingMode.QUEUE
                    }
                }
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showTrackActions && track != null) {
        TrackActionSheet(
            track = track!!,
            showQueueActions = false,
            onDismiss = { showTrackActions = false },
            onAddToPlaylist = { showAddToPlaylistDialog = true },
            onGoToAlbum = onNavigateToAlbum,
            onGoToArtist = onNavigateToArtist,
            sleepTimerRemainingMs = sleepTimerRemainingMs,
            sleepTimerEndOfTrack = sleepTimerEndOfTrack,
            onOpenSleepTimer = { showSleepTimer = true }
        )
    }

    if (showAddToPlaylistDialog && track != null) {
        AddToPlaylistDialog(
            track = track!!,
            onDismiss = { showAddToPlaylistDialog = false }
        )
    }

    if (showEqualizer) {
        EqualizerBottomSheet(
            equalizerManager = appContainer.audioPlayer.equalizerManager,
            onDismiss = { showEqualizer = false },
            spectrumFlow = appContainer.audioPlayer.spectrumFlow
        )
    }

    if (showSleepTimer) {
        SleepTimerBottomSheet(
            remainingMs = sleepTimerRemainingMs,
            isEndOfTrack = sleepTimerEndOfTrack,
            onSelectMinutes = { minutes -> viewModel.startSleepTimer(minutes) },
            onSelectEndOfTrack = { viewModel.startSleepTimerEndOfTrack() },
            onCancelTimer = { viewModel.cancelSleepTimer() },
            onDismiss = { showSleepTimer = false }
        )
    }
}
