package com.example.presentation.screen.home

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.R
import com.example.SonnetApplication
import com.example.domain.model.ALL_SONGS_PLAYLIST_ID
import com.example.domain.model.ALL_SONGS_TITLE
import com.example.domain.model.HomeEmptyState
import com.example.domain.model.Playlist
import com.example.domain.model.Track
import com.example.domain.model.resolveHomeEmptyState
import com.example.presentation.component.AddToPlaylistDialog
import com.example.presentation.component.AlbumArt
import com.example.presentation.component.AnimatedEqualizerWaveIndicator
import com.example.presentation.component.EqualizerBottomSheet
import com.example.presentation.component.EqualizerIcon
import com.example.presentation.component.PlaylistArtwork
import com.example.presentation.component.PlaylistCardSkeleton
import com.example.presentation.component.ProvideShimmer
import com.example.presentation.component.RecentTrackCardSkeleton
import com.example.presentation.component.TrackActionSheet
import com.example.presentation.component.TrackItem
import com.example.presentation.component.TrackItemSkeleton
import com.example.presentation.theme.BgPrimary
import com.example.presentation.theme.appleTopRubberBandOverscroll
import com.example.presentation.theme.CuratedTitleStyle
import com.example.presentation.theme.LiquidGlassIconButton
import com.example.presentation.theme.LocalMotionSettings
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.MonoTextStyle
import com.example.presentation.theme.PillShape
import com.example.presentation.theme.Radius2
import com.example.presentation.theme.Radius3
import com.example.presentation.theme.SeparatorColor
import com.example.presentation.theme.SonnetHapticType
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.SonnetMotion
import java.util.Calendar
import com.example.presentation.theme.Surface1
import com.example.presentation.theme.Surface2
import com.example.presentation.theme.OnTintSolid
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TintBlue
import com.example.presentation.theme.TintSolid
import com.example.presentation.theme.asCuratedTitle
import com.example.presentation.theme.sonnetClickable
import com.example.presentation.theme.sonnetPressScale
import com.example.presentation.theme.staggeredEntrance

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun HomeScreen(navController: NavController) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as SonnetApplication).container
    val viewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.provideFactory(
            appContainer.getAllTracksUseCase,
            appContainer.getPlaylistsUseCase,
            appContainer.getLeastPlayedTracksUseCase,
            appContainer.getRecentTracksUseCase,
            appContainer.getMostPlayedTracksUseCase,
            appContainer.audioPlayer
        )
    )

    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedAfterPrompt by remember { mutableStateOf(false) }
    var isScanningLibrary by remember { mutableStateOf(false) }

    val isLoaded by viewModel.isLoaded.collectAsStateWithLifecycle()
    val allTracksCount by viewModel.allTracksCount.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val recentTracks by viewModel.recentTracks.collectAsStateWithLifecycle()
    val mostPlayedTracks by viewModel.mostPlayedTracks.collectAsStateWithLifecycle()
    val currentTrack by appContainer.audioPlayer.currentTrack.collectAsStateWithLifecycle()
    val isPlaybackPlaying by appContainer.audioPlayer.isPlaying.collectAsStateWithLifecycle()
    val isEqEnabled by appContainer.audioPlayer.equalizerManager.isEnabled.collectAsStateWithLifecycle()
    val userName by appContainer.userPreferencesDataStore.userName
        .collectAsStateWithLifecycle(initialValue = "Andrei")

    val scanLibrary: () -> Unit = {
        if (!isScanningLibrary) {
            coroutineScope.launch {
                isScanningLibrary = true
                try {
                    withContext(Dispatchers.IO) {
                        appContainer.trackRepository.scanDeviceForTracks(force = true)
                    }
                } finally {
                    isScanningLibrary = false
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            permissionDeniedAfterPrompt = false
            scanLibrary()
        } else {
            val activity = context.findActivity()
            permissionDeniedAfterPrompt = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, audioPermission)
        }
    }

    DisposableEffect(lifecycleOwner, audioPermission) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    audioPermission
                ) == PackageManager.PERMISSION_GRANTED
                if (granted && !hasAudioPermission) {
                    hasAudioPermission = true
                    permissionDeniedAfterPrompt = false
                    scanLibrary()
                } else {
                    hasAudioPermission = granted
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val homeEmptyState = resolveHomeEmptyState(
        hasAudioPermission = hasAudioPermission,
        isLoaded = isLoaded,
        allTracksCount = allTracksCount,
        recentTracksCount = recentTracks.size,
        mostPlayedTracksCount = mostPlayedTracks.size
    )

    var actionTrack by remember { mutableStateOf<Track?>(null) }
    var trackToAdd by remember { mutableStateOf<Track?>(null) }
    var showEqualizer by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = BgPrimary,
        contentWindowInsets = WindowInsets(0.dp)
    ) { padding ->
        val hasSkeletons = homeEmptyState == HomeEmptyState.NONE &&
            !isLoaded &&
            (playlists.isEmpty() || recentTracks.isEmpty() || mostPlayedTracks.isEmpty())
        ProvideShimmer(enabled = hasSkeletons) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .statusBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                val recentChunks = remember(recentTracks) { recentTracks.take(6).chunked(2) }
                val topPicks = remember(mostPlayedTracks) { mostPlayedTracks.take(10) }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .appleTopRubberBandOverscroll(),
                    contentPadding = PaddingValues(top = 24.dp, bottom = 164.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 13.dp, top = 12.dp, bottom = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                val greeting = remember {
                                    when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
                                        in 5..11 -> "Good morning,"
                                        in 12..16 -> "Good afternoon,"
                                        else -> "Good evening,"
                                    }
                                }
                                Text(
                                    text = greeting,
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = userName,
                                    color = TextPrimary,
                                    style = MaterialTheme.typography.displayMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LiquidGlassIconButton(
                                    onClick = { navController.navigate("insights") },
                                    modifier = Modifier.testTag("home_insights_button")
                                ) {
                                    Icon(
                                        imageVector = SonnetIcons.ChartBar,
                                        contentDescription = "Listening insights and journal",
                                        tint = TextPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }

                                Box(contentAlignment = Alignment.TopEnd) {
                                    LiquidGlassIconButton(
                                        onClick = { showEqualizer = true },
                                        accented = isEqEnabled,
                                        modifier = Modifier.testTag("home_equalizer_button")
                                    ) {
                                        EqualizerIcon(
                                            tint = if (isEqEnabled) TintBlue else TextPrimary,
                                            size = 20.dp
                                        )
                                    }
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = isEqEnabled,
                                        enter = if (reducedMotion) {
                                            fadeIn(SonnetMotion.reducedFadeTween())
                                        } else {
                                            scaleIn(SonnetMotion.iconPopSpring()) + fadeIn(SonnetMotion.stateTween())
                                        },
                                        exit = scaleOut() + fadeOut()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 4.dp, end = 4.dp)
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(TintBlue)
                                                .border(1.dp, BgPrimary, CircleShape)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (homeEmptyState != HomeEmptyState.NONE) {
                        item(key = "home_empty_recovery_state") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillParentMaxHeight(0.74f)
                                    .padding(horizontal = 32.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                when (homeEmptyState) {
                                    HomeEmptyState.NEEDS_PERMISSION -> {
                                        val isPermanentlyDenied = permissionDeniedAfterPrompt &&
                                            context.findActivity()?.let {
                                                !ActivityCompat.shouldShowRequestPermissionRationale(it, audioPermission)
                                            } == true
                                        Icon(
                                            imageVector = SonnetIcons.MusicLibrary,
                                            contentDescription = null,
                                            tint = TextSecondary,
                                            modifier = Modifier.size(116.dp)
                                        )
                                        Spacer(modifier = Modifier.height(24.dp))
                                        Text(
                                            text = stringResource(R.string.home_permission_title),
                                            color = TextPrimary,
                                            style = MaterialTheme.typography.headlineLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = (-0.5).sp
                                            ),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.testTag("home_permission_title_text")
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = stringResource(R.string.home_permission_subtitle),
                                            color = TextSecondary,
                                            style = MaterialTheme.typography.bodyLarge,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.widthIn(max = 280.dp)
                                        )
                                        Spacer(modifier = Modifier.height(28.dp))
                                        val permInteraction = remember { MutableInteractionSource() }
                                        Button(
                                            onClick = {
                                                haptics.perform(SonnetHapticType.TAP)
                                                if (isPermanentlyDenied) {
                                                    val intent = Intent(
                                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                        Uri.fromParts("package", context.packageName, null)
                                                    )
                                                    context.startActivity(intent)
                                                } else {
                                                    permissionLauncher.launch(audioPermission)
                                                }
                                            },
                                            interactionSource = permInteraction,
                                            shape = PillShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = TintSolid,
                                                contentColor = OnTintSolid
                                            ),
                                            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                                            modifier = Modifier
                                                .heightIn(min = 52.dp)
                                                .sonnetPressScale(permInteraction, scaleDown = 0.92f)
                                                .testTag("home_grant_permission_button")
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    if (isPermanentlyDenied) {
                                                        R.string.home_permission_settings_button
                                                    } else {
                                                        R.string.home_permission_button
                                                    }
                                                ),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            )
                                        }
                                    }

                                    HomeEmptyState.NO_SONGS_ON_DEVICE -> {
                                        Icon(
                                            imageVector = SonnetIcons.MusicLibrary,
                                            contentDescription = null,
                                            tint = TextSecondary,
                                            modifier = Modifier.size(116.dp)
                                        )
                                        Spacer(modifier = Modifier.height(24.dp))
                                        Text(
                                            text = stringResource(R.string.home_empty_library_title),
                                            color = TextPrimary,
                                            style = MaterialTheme.typography.headlineLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = (-0.5).sp
                                            ),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.testTag("home_empty_library_title_text")
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = stringResource(R.string.home_empty_library_subtitle),
                                            color = TextSecondary,
                                            style = MaterialTheme.typography.bodyLarge,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.widthIn(max = 280.dp)
                                        )
                                        Spacer(modifier = Modifier.height(28.dp))
                                        val scanInteraction = remember { MutableInteractionSource() }
                                        Button(
                                            onClick = {
                                                haptics.perform(SonnetHapticType.TAP)
                                                scanLibrary()
                                            },
                                            enabled = !isScanningLibrary,
                                            interactionSource = scanInteraction,
                                            shape = PillShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = TintSolid,
                                                contentColor = OnTintSolid
                                            ),
                                            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                                            modifier = Modifier
                                                .heightIn(min = 52.dp)
                                                .sonnetPressScale(
                                                    scanInteraction,
                                                    scaleDown = 0.92f,
                                                    enabled = !isScanningLibrary
                                                )
                                                .testTag("home_scan_library_button")
                                        ) {
                                            if (isScanningLibrary) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    strokeWidth = 2.dp,
                                                    color = OnTintSolid
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = stringResource(R.string.library_scanning),
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = SonnetIcons.Refresh,
                                                    contentDescription = null,
                                                    tint = OnTintSolid,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = stringResource(R.string.home_scan_library_button),
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                )
                                            }
                                        }
                                    }

                                    HomeEmptyState.READY_TO_PLAY, HomeEmptyState.NONE -> {
                                        Icon(
                                            imageVector = SonnetIcons.MusicNote,
                                            contentDescription = null,
                                            tint = TextSecondary,
                                            modifier = Modifier.size(116.dp)
                                        )
                                        Spacer(modifier = Modifier.height(24.dp))
                                        Text(
                                            text = stringResource(R.string.home_play_first_song),
                                            color = TextPrimary,
                                            style = MaterialTheme.typography.headlineLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = (-0.5).sp
                                            ),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.testTag("home_play_first_song_text")
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = stringResource(R.string.home_play_first_song_subtitle),
                                            color = TextSecondary,
                                            style = MaterialTheme.typography.bodyLarge,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.widthIn(max = 280.dp)
                                        )
                                        Spacer(modifier = Modifier.height(28.dp))
                                        val browseInteraction = remember { MutableInteractionSource() }
                                        Button(
                                            onClick = {
                                                haptics.perform(SonnetHapticType.TAP)
                                                navController.navigate(
                                                    "playlist/$ALL_SONGS_PLAYLIST_ID?name=${Uri.encode(ALL_SONGS_TITLE)}"
                                                )
                                            },
                                            interactionSource = browseInteraction,
                                            shape = PillShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = TintSolid,
                                                contentColor = OnTintSolid
                                            ),
                                            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                                            modifier = Modifier
                                                .heightIn(min = 52.dp)
                                                .sonnetPressScale(browseInteraction, scaleDown = 0.92f)
                                                .testTag("home_play_first_song_button")
                                        ) {
                                            Icon(
                                                imageVector = SonnetIcons.PlayFilled,
                                                contentDescription = null,
                                                tint = OnTintSolid,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = stringResource(R.string.home_all_songs_button),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                    // Curated Shelf: your top playlists (Skeleton dissolve + staggered reveal)
                    item {
                        Spacer(modifier = Modifier.height(12.dp))
                        SectionTitle(
                            title = "Your Top Playlists".asCuratedTitle(),
                            isCurated = true,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                        AnimatedContent(
                            targetState = playlists.isEmpty(),
                            transitionSpec = {
                                fadeIn(SonnetMotion.stateTween()) togetherWith fadeOut(SonnetMotion.stateTween())
                            },
                            label = "playlists_skeleton_crossfade"
                        ) { isLoading ->
                            if (isLoading) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    items(4) {
                                        PlaylistCardSkeleton()
                                    }
                                }
                            } else {
                                LazyRow(
                                    contentPadding = PaddingValues(start = 16.dp, end = 24.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    itemsIndexed(playlists, key = { _, p -> p.id }) { index, playlist ->
                                        PlaylistCard(
                                            playlist = playlist,
                                            modifier = Modifier
                                                .animateItem()
                                                .staggeredEntrance(index),
                                            onClick = {
                                                navController.navigate(
                                                    "playlist/${playlist.id}?name=${Uri.encode(playlist.name)}"
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    // Curated Shelf: recent songs
                    item {
                        SectionTitle(
                            title = "Recent Songs".asCuratedTitle(),
                            isCurated = true,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                    if (!isLoaded && recentTracks.isEmpty()) {
                        val skeletonChunks = listOf(listOf(1, 2), listOf(3, 4), listOf(5, 6))
                        itemsIndexed(skeletonChunks, key = { _, chunk -> chunk.first() }) { _, chunk ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                chunk.forEach { _ ->
                                    RecentTrackCardSkeleton(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            recentChunks,
                            key = { _, chunk -> "rec_${chunk.first().id}_${chunk.last().id}" },
                            contentType = { _, _ -> "recent_chunk" }
                        ) { rowIndex, chunk ->
                            Row(
                                modifier = Modifier
                                    .animateItem()
                                    .staggeredEntrance(rowIndex)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                chunk.forEach { track ->
                                    RecentTrackCard(
                                        track = track,
                                        isActive = currentTrack?.id == track.id,
                                        isPaused = !isPlaybackPlaying,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.playRecentTrack(track) }
                                    )
                                }
                                if (chunk.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(20.dp)) }

                    // Curated Shelf: your top picks
                    item {
                        SectionTitle(
                            title = "Your Top Picks".asCuratedTitle(),
                            isCurated = true,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                    if (!isLoaded && mostPlayedTracks.isEmpty()) {
                        items(5) {
                            TrackItemSkeleton()
                        }
                    } else {
                        itemsIndexed(
                            topPicks,
                            key = { _, track -> track.id },
                            contentType = { _, _ -> "track_row" }
                        ) { index, track ->
                            Column(
                                modifier = Modifier
                                    .animateItem()
                                    .staggeredEntrance(index)
                            ) {
                                TrackItem(
                                    track = track,
                                    isPlaying = currentTrack?.id == track.id,
                                    isPlaybackPaused = !isPlaybackPlaying,
                                    onClick = { viewModel.playTopPickTrack(track) },
                                    onMoreClick = { actionTrack = track }
                                )
                                HorizontalDivider(
                                    color = SeparatorColor,
                                    modifier = Modifier.padding(start = 72.dp, end = 16.dp)
                                )
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }

    actionTrack?.let { track ->
        TrackActionSheet(
            track = track,
            onDismiss = { actionTrack = null },
            onAddToPlaylist = { trackToAdd = track },
            onGoToAlbum = { albumTitle ->
                navController.navigate("album/${Uri.encode(albumTitle)}")
            },
            onGoToArtist = { artistName ->
                navController.navigate("artist/${Uri.encode(artistName)}")
            }
        )
    }

    trackToAdd?.let { track ->
        AddToPlaylistDialog(
            track = track,
            onDismiss = { trackToAdd = null }
        )
    }

    if (showEqualizer) {
        EqualizerBottomSheet(
            equalizerManager = appContainer.audioPlayer.equalizerManager,
            onDismiss = { showEqualizer = false }
        )
    }
}

@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    isCurated: Boolean = false
) {
    Text(
        text = title,
        style = if (isCurated) CuratedTitleStyle else MaterialTheme.typography.titleLarge,
        color = TextPrimary,
        modifier = modifier
    )
}

@Composable
fun PlaylistCard(
    playlist: Playlist,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .width(156.dp)
            .sonnetClickable(scaleDown = 0.97f, hapticType = SonnetHapticType.TAP, onClick = onClick)
            .clip(RoundedCornerShape(Radius3))
    ) {
        PlaylistArtwork(
            artworkUris = playlist.artworkUris,
            modifier = Modifier
                .size(156.dp)
                .clip(RoundedCornerShape(Radius3))
                .border(1.dp, SeparatorColor, RoundedCornerShape(Radius3))
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = playlist.name,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (playlist.trackCount == 1) "1 song" else "${playlist.trackCount} songs",
            style = MonoTextStyle,
            color = TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
fun RecentTrackCard(
    track: Track,
    isActive: Boolean = false,
    isPaused: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(56.dp)
            .sonnetClickable(scaleDown = 0.97f, hapticType = SonnetHapticType.TAP, onClick = onClick)
            .clip(RoundedCornerShape(Radius3))
            .background(Surface1)
            .padding(6.dp),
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
                modifier = Modifier.fillMaxSize()
            )
            if (isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.56f)),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedEqualizerWaveIndicator(
                        color = TintBlue,
                        isPaused = isPaused
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 4.dp)
        )
    }
}
