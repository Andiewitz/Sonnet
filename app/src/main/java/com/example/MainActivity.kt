package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.presentation.screen.album.AlbumDetailScreen
import com.example.presentation.screen.artist.ArtistDetailScreen
import com.example.presentation.screen.home.HomeScreen
import com.example.presentation.screen.insights.InsightsScreen
import com.example.presentation.screen.library.LibraryScreen
import com.example.presentation.screen.nowplaying.NowPlayingScreen
import com.example.presentation.screen.playlist.PlaylistDetailScreen
import com.example.presentation.screen.search.SearchScreen
import com.example.presentation.screen.settings.PatchNotesScreen
import com.example.presentation.screen.settings.ROUTE_PATCH_NOTES
import com.example.presentation.screen.settings.SettingsScreen
import com.example.presentation.component.LocalSonnetOverlayHost
import com.example.presentation.component.SonnetOverlayHostContainer
import com.example.presentation.component.SonnetOverlayHostState
import com.example.presentation.theme.AppTheme
import com.example.presentation.theme.BgPrimary
import com.example.presentation.theme.SonnetMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (permissions[audioPermission] == true) {
            triggerMediaScan(force = true)
        }
    }

    private fun triggerMediaScan(force: Boolean = false) {
        val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (ContextCompat.checkSelfPermission(this, audioPermission) == PackageManager.PERMISSION_GRANTED) {
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    val appContainer = (applicationContext as SonnetApplication).container
                    appContainer.trackRepository.scanDeviceForTracks(force = force)
                } catch (e: Exception) {
                    android.util.Log.e("MainActivity", "Error auto-scanning songs: ${e.message}")
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)

        val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        val neededPermissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                neededPermissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (ContextCompat.checkSelfPermission(this, audioPermission) != PackageManager.PERMISSION_GRANTED) {
            neededPermissions.add(audioPermission)
        }

        if (neededPermissions.isNotEmpty()) {
            permissionLauncher.launch(neededPermissions.toTypedArray())
        } else {
            triggerMediaScan()
        }

        enableEdgeToEdge()
        setContent {
            AppTheme {
                val navController = rememberNavController()

                val appContainer = (applicationContext as SonnetApplication).container
                val audioPlayer = appContainer.audioPlayer
                val rootSnackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(audioPlayer) {
                    audioPlayer.playbackErrorEvents.collect { notice ->
                        val message = if (notice.skippedToNext) {
                            getString(R.string.playback_error_skipped, notice.trackTitle)
                        } else {
                            getString(R.string.playback_error_stopped, notice.trackTitle)
                        }
                        rootSnackbarHostState.currentSnackbarData?.dismiss()
                        rootSnackbarHostState.showSnackbar(
                            message = message,
                            duration = SnackbarDuration.Short
                        )
                    }
                }

                var isNowPlayingOpen by rememberSaveable { mutableStateOf(false) }

                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                val isNowPlaying = isNowPlayingOpen
                val showBottomBar = !isNowPlaying && (currentRoute == "home" || currentRoute == "library" || currentRoute == "search" || currentRoute == "settings")

                BackHandler(enabled = isNowPlayingOpen) {
                    isNowPlayingOpen = false
                }

                val SnappyDecelerateEasing = SonnetMotion.StandardEasing
                val SnappyAccelerateEasing = remember { CubicBezierEasing(0.4f, 0.0f, 1.0f, 1.0f) }
                val reducedMotion = com.example.presentation.theme.LocalMotionSettings.current.reducedMotion
                val haptics = com.example.presentation.theme.LocalSonnetHaptics.current

                var nowPlayingDragOffsetY by remember { mutableFloatStateOf(0f) }
                var isDraggingNowPlaying by remember { mutableStateOf(false) }
                var hasCrossedDismissThreshold by remember { mutableStateOf(false) }

                val density = androidx.compose.ui.platform.LocalDensity.current
                val dismissThresholdPx = with(density) { 140.dp.toPx() }
                val maxDragRangePx = with(density) { 520.dp.toPx() }

                val effectiveDragOffsetYState = animateFloatAsState(
                    targetValue = if (isDraggingNowPlaying || !isNowPlayingOpen) nowPlayingDragOffsetY else 0f,
                    animationSpec = if (isDraggingNowPlaying || !isNowPlayingOpen || reducedMotion) {
                        androidx.compose.animation.core.snap()
                    } else {
                        SonnetMotion.appleSheetExitTween()
                    },
                    label = "now_playing_drag_y"
                )

                val baseBackgroundScaleState = animateFloatAsState(
                    targetValue = if (isNowPlayingOpen) 0.96f else 1.0f,
                    animationSpec = if (reducedMotion) {
                        SonnetMotion.reducedFadeTween()
                    } else if (isNowPlayingOpen) {
                        SonnetMotion.appleSheetEnterTween()
                    } else {
                        SonnetMotion.appleSheetExitTween()
                    },
                    label = "background_scale"
                )

                val baseScrimAlphaState = animateFloatAsState(
                    targetValue = if (isNowPlayingOpen) 0.45f else 0.0f,
                    animationSpec = if (reducedMotion) {
                        SonnetMotion.reducedFadeTween()
                    } else if (isNowPlayingOpen) {
                        SonnetMotion.appleSheetEnterTween()
                    } else {
                        SonnetMotion.appleSheetExitTween()
                    },
                    label = "scrim_alpha"
                )
                val showScrim by remember {
                    derivedStateOf { baseScrimAlphaState.value > 0.001f }
                }

                LaunchedEffect(isNowPlayingOpen) {
                    if (isNowPlayingOpen) {
                        nowPlayingDragOffsetY = 0f
                        isDraggingNowPlaying = false
                        hasCrossedDismissThreshold = false
                    }
                }
                LaunchedEffect(isNowPlayingOpen, showScrim) {
                    if (!isNowPlayingOpen && !showScrim) {
                        nowPlayingDragOffsetY = 0f
                        isDraggingNowPlaying = false
                        hasCrossedDismissThreshold = false
                    }
                }
                val isBackgroundOccluded by remember(isNowPlayingOpen, isDraggingNowPlaying) {
                    derivedStateOf {
                        isNowPlayingOpen &&
                            !isDraggingNowPlaying &&
                            baseScrimAlphaState.value >= 0.449f &&
                            effectiveDragOffsetYState.value <= 0.5f
                    }
                }

                val sheetOverlayHostState = remember { SonnetOverlayHostState() }

                CompositionLocalProvider(LocalSonnetOverlayHost provides sheetOverlayHostState) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BgPrimary)
                ) {
                    // Main Navigation Content (subtly scales back with 0-cost GPU matrix transform;
                    // culled and paused when completely occluded by settled fullscreen Now Playing)
                    CompositionLocalProvider(
                        com.example.presentation.theme.LocalIsBackgroundOccluded provides isBackgroundOccluded
                    ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                if (isBackgroundOccluded) {
                                    alpha = 0f
                                } else {
                                    alpha = 1f
                                    val scale = if (reducedMotion) {
                                        1.0f
                                    } else {
                                        val dragProgress = if (isNowPlayingOpen) {
                                            (effectiveDragOffsetYState.value / maxDragRangePx).coerceIn(0f, 1f)
                                        } else {
                                            0f
                                        }
                                        androidx.compose.ui.util.lerp(baseBackgroundScaleState.value, 1.0f, dragProgress)
                                    }
                                    scaleX = scale
                                    scaleY = scale
                                }
                            }
                    ) {
                        val tabOrder = remember {
                            mapOf(
                                "home" to 0,
                                "library" to 1,
                                "settings" to 2,
                                "search" to 3
                            )
                        }
                        NavHost(
                        navController = navController,
                        startDestination = "home",
                        enterTransition = {
                            if (reducedMotion) {
                                fadeIn(animationSpec = SonnetMotion.reducedFadeTween())
                            } else {
                                val targetRoute = targetState.destination.route ?: ""
                                val initialRoute = initialState.destination.route ?: ""
                                val initialIdx = tabOrder[initialRoute]
                                val targetIdx = tabOrder[targetRoute]

                                if (initialIdx != null && targetIdx != null) {
                                    val direction = if (targetIdx >= initialIdx) 1 else -1
                                    fadeIn(animationSpec = tween(240, easing = LinearOutSlowInEasing)) +
                                        slideInHorizontally(
                                            initialOffsetX = { fullWidth -> direction * fullWidth },
                                            animationSpec = tween(300, easing = SnappyDecelerateEasing)
                                        )
                                } else {
                                    fadeIn(animationSpec = tween(240, easing = LinearOutSlowInEasing)) +
                                        slideInHorizontally(
                                            initialOffsetX = { fullWidth -> fullWidth },
                                            animationSpec = tween(300, easing = SnappyDecelerateEasing)
                                        )
                                }
                            }
                        },
                        exitTransition = {
                            if (reducedMotion) {
                                fadeOut(animationSpec = SonnetMotion.reducedFadeTween())
                            } else {
                                val targetRoute = targetState.destination.route ?: ""
                                val initialRoute = initialState.destination.route ?: ""
                                val initialIdx = tabOrder[initialRoute]
                                val targetIdx = tabOrder[targetRoute]

                                if (initialIdx != null && targetIdx != null) {
                                    val direction = if (targetIdx >= initialIdx) -1 else 1
                                    fadeOut(animationSpec = tween(220, easing = FastOutLinearInEasing)) +
                                        slideOutHorizontally(
                                            targetOffsetX = { fullWidth -> direction * fullWidth },
                                            animationSpec = tween(300, easing = SnappyDecelerateEasing)
                                        )
                                } else {
                                    fadeOut(animationSpec = tween(260, easing = FastOutLinearInEasing)) +
                                        slideOutHorizontally(
                                            targetOffsetX = { fullWidth -> -(fullWidth * 0.25f).toInt() },
                                            animationSpec = tween(300, easing = SnappyDecelerateEasing)
                                        )
                                }
                            }
                        },
                        popEnterTransition = {
                            if (reducedMotion) {
                                fadeIn(animationSpec = SonnetMotion.reducedFadeTween())
                            } else {
                                val initialRoute = initialState.destination.route ?: ""
                                val targetRoute = targetState.destination.route ?: ""
                                val initialIdx = tabOrder[initialRoute]
                                val targetIdx = tabOrder[targetRoute]

                                if (initialIdx != null && targetIdx != null) {
                                    val direction = if (targetIdx >= initialIdx) 1 else -1
                                    fadeIn(animationSpec = tween(240, easing = LinearOutSlowInEasing)) +
                                        slideInHorizontally(
                                            initialOffsetX = { fullWidth -> direction * fullWidth },
                                            animationSpec = tween(300, easing = SnappyDecelerateEasing)
                                        )
                                } else {
                                    fadeIn(animationSpec = tween(260, easing = LinearOutSlowInEasing)) +
                                        slideInHorizontally(
                                            initialOffsetX = { fullWidth -> -(fullWidth * 0.25f).toInt() },
                                            animationSpec = tween(300, easing = SnappyDecelerateEasing)
                                        )
                                }
                            }
                        },
                        popExitTransition = {
                            if (reducedMotion) {
                                fadeOut(animationSpec = SonnetMotion.reducedFadeTween())
                            } else {
                                val initialRoute = initialState.destination.route ?: ""
                                val targetRoute = targetState.destination.route ?: ""
                                val initialIdx = tabOrder[initialRoute]
                                val targetIdx = tabOrder[targetRoute]

                                if (initialIdx != null && targetIdx != null) {
                                    val direction = if (targetIdx >= initialIdx) -1 else 1
                                    fadeOut(animationSpec = tween(220, easing = FastOutLinearInEasing)) +
                                        slideOutHorizontally(
                                            targetOffsetX = { fullWidth -> direction * fullWidth },
                                            animationSpec = tween(300, easing = SnappyDecelerateEasing)
                                        )
                                } else {
                                    fadeOut(animationSpec = tween(240, easing = FastOutLinearInEasing)) +
                                        slideOutHorizontally(
                                            targetOffsetX = { fullWidth -> fullWidth },
                                            animationSpec = tween(300, easing = SnappyDecelerateEasing)
                                        )
                                }
                            }
                        }
                    ) {
                        composable("home") {
                            HomeScreen(navController = navController)
                        }
                        composable("library") {
                            LibraryScreen(
                                onTrackClick = { isNowPlayingOpen = true },
                                navController = navController
                            )
                        }
                        composable("search") {
                            SearchScreen(
                                navController = navController,
                                onTrackClick = { isNowPlayingOpen = true }
                            )
                        }
                        composable("settings") {
                            SettingsScreen(navController = navController)
                        }
                        composable(ROUTE_PATCH_NOTES) {
                            PatchNotesScreen(navController = navController)
                        }
                        composable("insights") {
                            InsightsScreen(navController = navController)
                        }
                        composable(
                            route = "playlist/{playlistId}?name={name}",
                            arguments = listOf(
                                androidx.navigation.navArgument("playlistId") { type = androidx.navigation.NavType.LongType },
                                androidx.navigation.navArgument("name") { type = androidx.navigation.NavType.StringType; defaultValue = "Playlist" }
                            )
                        ) { backStackEntry ->
                            val playlistId = backStackEntry.arguments?.getLong("playlistId") ?: -1L
                            val name = backStackEntry.arguments?.getString("name") ?: "Playlist"
                            PlaylistDetailScreen(
                                playlistId = playlistId,
                                playlistName = name,
                                navController = navController
                            )
                        }
                        composable(
                            route = "album/{albumTitle}",
                            arguments = listOf(
                                androidx.navigation.navArgument("albumTitle") { type = androidx.navigation.NavType.StringType }
                            )
                        ) { backStackEntry ->
                            val albumTitle = backStackEntry.arguments?.getString("albumTitle") ?: ""
                            AlbumDetailScreen(
                                albumTitle = albumTitle,
                                navController = navController
                            )
                        }
                        composable(
                            route = "artist/{artistName}",
                            arguments = listOf(
                                androidx.navigation.navArgument("artistName") { type = androidx.navigation.NavType.StringType }
                            )
                        ) { backStackEntry ->
                            val artistName = backStackEntry.arguments?.getString("artistName") ?: ""
                            ArtistDetailScreen(
                                artistName = artistName,
                                navController = navController
                            )
                        }
                        composable(
                            route = "now_playing/{trackId}"
                        ) {
                            LaunchedEffect(Unit) {
                                navController.popBackStack()
                                isNowPlayingOpen = true
                            }
                        }
                    }
                    }
                    }

                    // Scrim overlay over recessed background
                    if (isNowPlayingOpen || showScrim) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val dragProgress = if (isNowPlayingOpen) {
                                        (effectiveDragOffsetYState.value / maxDragRangePx).coerceIn(0f, 1f)
                                    } else {
                                        0f
                                    }
                                    alpha = androidx.compose.ui.util.lerp(baseScrimAlphaState.value, 0f, dragProgress)
                                }
                                .background(Color.Black)
                        )
                    }

                    // Bottom UI Overlay (MiniPlayer + NavigationBar)
                    AnimatedVisibility(
                        visible = !isNowPlaying,
                        enter = fadeIn(tween(160, delayMillis = 40)),
                        exit = fadeOut(tween(100)),
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        val bottomScrimBrush = remember {
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0xCC000000))
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(bottomScrimBrush)
                        ) {
                            MainMiniPlayer(
                                audioPlayer = audioPlayer,
                                onOpenNowPlaying = { isNowPlayingOpen = true },
                                modifier = if (!showBottomBar) {
                                    Modifier
                                        .navigationBarsPadding()
                                        .padding(bottom = 8.dp)
                                } else {
                                    Modifier
                                }
                            )

                            AnimatedVisibility(
                                visible = showBottomBar,
                                enter = expandVertically(
                                    animationSpec = tween(220, easing = SnappyDecelerateEasing)
                                ) + fadeIn(tween(160)),
                                exit = shrinkVertically(
                                    animationSpec = tween(180, easing = SnappyAccelerateEasing)
                                ) + fadeOut(tween(120))
                            ) {
                                com.example.presentation.component.AppBottomNavigationBar(navController = navController)
                            }
                        }
                    }

                    // Fullscreen Now Playing Overlay scoped in its own composable so track changes
                    // never recompose the root NavHost shell or floating bottom navigation bar.
                    NowPlayingOverlayHost(
                        audioPlayer = audioPlayer,
                        isNowPlayingOpen = isNowPlayingOpen,
                        reducedMotion = reducedMotion,
                        effectiveDragOffsetYState = effectiveDragOffsetYState,
                        onClose = { isNowPlayingOpen = false },
                        onNavigateToAlbum = { albumTitle ->
                            isNowPlayingOpen = false
                            navController.navigate("album/${Uri.encode(albumTitle)}")
                        },
                        onNavigateToArtist = { artistName ->
                            isNowPlayingOpen = false
                            navController.navigate("artist/${Uri.encode(artistName)}")
                        },
                        onVerticalDrag = { delta ->
                            isDraggingNowPlaying = true
                            val next = (nowPlayingDragOffsetY + delta).coerceAtLeast(0f)
                            nowPlayingDragOffsetY = next
                            if (next >= dismissThresholdPx && !hasCrossedDismissThreshold) {
                                hasCrossedDismissThreshold = true
                                haptics.gestureStart()
                            } else if (next < dismissThresholdPx && hasCrossedDismissThreshold) {
                                hasCrossedDismissThreshold = false
                            }
                        },
                        onVerticalDragEnd = {
                            if (nowPlayingDragOffsetY >= dismissThresholdPx) {
                                isDraggingNowPlaying = false
                                isNowPlayingOpen = false
                            } else {
                                isDraggingNowPlaying = false
                                nowPlayingDragOffsetY = 0f
                                hasCrossedDismissThreshold = false
                            }
                        },
                        onVerticalDragCancel = {
                            isDraggingNowPlaying = false
                            nowPlayingDragOffsetY = 0f
                            hasCrossedDismissThreshold = false
                        }
                    )

                    SonnetOverlayHostContainer(
                        hostState = sheetOverlayHostState,
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(92f)
                    )

                    SnackbarHost(
                        hostState = rootSnackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                bottom = if (isNowPlayingOpen) 24.dp else if (showBottomBar) 144.dp else 88.dp
                            )
                            .zIndex(98f)
                    )

                    PerfHudHost(
                        audioPlayer = audioPlayer,
                        perfHudEnabledFlow = appContainer.userPreferencesDataStore.perfHudEnabled,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .zIndex(99f)
                    )
                }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        triggerMediaScan()
    }
}

@Composable
fun MainMiniPlayer(
    audioPlayer: com.example.player.AudioPlayer,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentTrack by audioPlayer.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by audioPlayer.isPlaying.collectAsStateWithLifecycle()

    val EmphasizedDecelerateEasing = remember { CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f) }
    val EmphasizedAccelerateEasing = remember { CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f) }

    AnimatedVisibility(
        visible = currentTrack != null,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        enter = expandVertically(
            animationSpec = tween(280, easing = EmphasizedDecelerateEasing)
        ) + fadeIn(tween(200)),
        exit = shrinkVertically(
            animationSpec = tween(240, easing = EmphasizedAccelerateEasing)
        ) + fadeOut(tween(160))
    ) {
        currentTrack?.let { track ->
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                com.example.presentation.component.MiniPlayer(
                    track = track,
                    isPlaying = isPlaying,
                    positionFlow = audioPlayer.currentPosition,
                    onPlayPauseClick = { audioPlayer.togglePlayPause() },
                    onNextClick = { audioPlayer.skipToNext() },
                    onClick = onOpenNowPlaying,
                    modifier = Modifier.widthIn(max = 576.dp)
                )
            }
        }
    }
}

@Composable
private fun NowPlayingOverlayHost(
    audioPlayer: com.example.player.AudioPlayer,
    isNowPlayingOpen: Boolean,
    reducedMotion: Boolean,
    effectiveDragOffsetYState: State<Float>,
    onClose: () -> Unit,
    onNavigateToAlbum: (String) -> Unit,
    onNavigateToArtist: (String) -> Unit,
    onVerticalDrag: (Float) -> Unit,
    onVerticalDragEnd: () -> Unit,
    onVerticalDragCancel: () -> Unit
) {
    val currentTrack by audioPlayer.currentTrack.collectAsStateWithLifecycle()

    AnimatedVisibility(
        visible = isNowPlayingOpen && currentTrack != null,
        enter = if (reducedMotion) {
            fadeIn(SonnetMotion.reducedFadeTween())
        } else {
            slideInVertically(
                initialOffsetY = { fullHeight -> fullHeight },
                animationSpec = SonnetMotion.appleSheetEnterTween()
            )
        },
        exit = if (reducedMotion) {
            fadeOut(SonnetMotion.reducedFadeTween())
        } else {
            slideOutVertically(
                targetOffsetY = { fullHeight -> fullHeight },
                animationSpec = SonnetMotion.appleSheetExitTween()
            )
        },
        modifier = Modifier.fillMaxSize()
    ) {
        currentTrack?.let { track ->
            NowPlayingScreen(
                trackId = track.id,
                onBackClick = onClose,
                onNavigateToAlbum = onNavigateToAlbum,
                onNavigateToArtist = onNavigateToArtist,
                onVerticalDrag = onVerticalDrag,
                onVerticalDragEnd = onVerticalDragEnd,
                onVerticalDragCancel = onVerticalDragCancel,
                modifier = Modifier.graphicsLayer {
                    translationY = if (reducedMotion) 0f else effectiveDragOffsetYState.value
                }
            )
        }
    }
}

@Composable
private fun PerfHudHost(
    audioPlayer: com.example.player.AudioPlayer,
    perfHudEnabledFlow: kotlinx.coroutines.flow.Flow<Boolean>,
    modifier: Modifier = Modifier
) {
    val enabled by perfHudEnabledFlow.collectAsStateWithLifecycle(initialValue = false)
    if (enabled) {
        com.example.debug.PerfDiagnosticOverlay(
            audioPlayer = audioPlayer,
            modifier = modifier
        )
    }
}
