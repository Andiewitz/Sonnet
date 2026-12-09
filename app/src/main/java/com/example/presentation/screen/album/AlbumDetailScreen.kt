package com.example.presentation.screen.album

import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.SonnetApplication
import com.example.domain.model.Track
import com.example.presentation.component.AddToPlaylistDialog
import com.example.presentation.component.AlbumArt
import com.example.presentation.component.TrackActionSheet
import com.example.presentation.component.TrackItem
import com.example.presentation.theme.ArtShadow
import com.example.presentation.theme.BgPrimary
import com.example.presentation.theme.appleTopRubberBandOverscroll
import com.example.presentation.theme.LiquidGlassSurface
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.MonoTextStyle
import com.example.presentation.theme.PillShape
import com.example.presentation.theme.Radius4
import com.example.presentation.theme.SeparatorColor
import com.example.presentation.theme.SonnetHapticType
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.Surface2
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TintBlue
import com.example.presentation.theme.rememberArtworkTint
import com.example.presentation.theme.sonnetClickable
import com.example.presentation.theme.sonnetPressScale
import com.example.presentation.theme.staggeredEntrance

@Composable
fun AlbumDetailScreen(
    albumTitle: String,
    navController: NavController
) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as SonnetApplication).container
    val viewModel: AlbumDetailViewModel = viewModel(
        factory = AlbumDetailViewModel.provideFactory(
            albumTitle,
            appContainer.getAllTracksUseCase,
            appContainer.audioPlayer
        )
    )

    val tracks by viewModel.albumTracks.collectAsStateWithLifecycle()
    val currentTrack by viewModel.audioPlayer.currentTrack.collectAsStateWithLifecycle()
    val isPlaybackPlaying by viewModel.audioPlayer.isPlaying.collectAsStateWithLifecycle()
    var actionTrack by remember { mutableStateOf<Track?>(null) }
    var trackToAdd by remember { mutableStateOf<Track?>(null) }

    val albumArtUri = remember(tracks) {
        tracks.firstOrNull { it.albumArtUri != null }?.albumArtUri
    }
    val artistName = remember(tracks) {
        tracks.firstOrNull()?.artist ?: "Unknown Artist"
    }
    val totalDurationMs = remember(tracks) {
        tracks.sumOf { it.durationMs.coerceAtLeast(0L) }
    }
    val artworkTint by rememberArtworkTint(albumArtUri)
    val haptics = LocalSonnetHaptics.current

    Scaffold(
        containerColor = BgPrimary,
        contentWindowInsets = WindowInsets(0.dp)
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BgPrimary)
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(artworkTint, BgPrimary),
                            startY = 0f,
                            endY = (size.height * 0.72f).coerceAtLeast(1f)
                        )
                    )
                }
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .appleTopRubberBandOverscroll(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 128.dp)
            ) {
                item(key = "album_top_bar") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val backInteraction = remember { MutableInteractionSource() }
                        LiquidGlassSurface(
                            modifier = Modifier
                                .size(48.dp)
                                .sonnetPressScale(backInteraction, scaleDown = 0.90f)
                                .testTag("album_back_button"),
                            shape = CircleShape,
                            elevation = 8.dp
                        ) {
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    navController.popBackStack()
                                },
                                interactionSource = backInteraction,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = SonnetIcons.ChevronLeft,
                                    contentDescription = "Back",
                                    tint = TextPrimary
                                )
                            }
                        }
                    }
                }

                // Centered Album Header (Section 10)
                item(key = "album_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AlbumArt(
                            uri = albumArtUri,
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .widthIn(max = 260.dp)
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .shadow(
                                    elevation = 20.dp,
                                    shape = RoundedCornerShape(Radius4),
                                    ambientColor = ArtShadow,
                                    spotColor = ArtShadow
                                )
                                .clip(RoundedCornerShape(Radius4))
                                .border(1.dp, SeparatorColor, RoundedCornerShape(Radius4))
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = albumTitle,
                            style = MaterialTheme.typography.displaySmall,
                            color = TextPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = artistName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TintBlue,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(PillShape)
                                .sonnetClickable(
                                    scaleDown = 0.96f,
                                    hapticType = SonnetHapticType.TAP,
                                    enabled = artistName != "Unknown Artist"
                                ) {
                                    navController.navigate("artist/${Uri.encode(artistName)}")
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        val songCountLabel = if (tracks.size == 1) "1 song" else "${tracks.size} songs"
                        val durationMinutes = (totalDurationMs / 60_000L).coerceAtLeast(0L)
                        val metaText = if (durationMinutes > 0L) {
                            "$songCountLabel • ${durationMinutes}m"
                        } else {
                            songCountLabel
                        }
                        Text(
                            text = metaText,
                            style = MonoTextStyle,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )

                        if (tracks.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(20.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val playInteraction = remember { MutableInteractionSource() }
                                val shuffleInteraction = remember { MutableInteractionSource() }

                                Button(
                                    onClick = {
                                        haptics.tap()
                                        viewModel.audioPlayer.setPlaylist(tracks, 0)
                                    },
                                    interactionSource = playInteraction,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TextPrimary,
                                        contentColor = BgPrimary
                                    ),
                                    shape = PillShape,
                                    contentPadding = PaddingValues(horizontal = 24.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .sonnetPressScale(playInteraction, scaleDown = 0.96f)
                                        .testTag("album_play_button")
                                ) {
                                    Icon(
                                        imageVector = SonnetIcons.PlayFilled,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Play",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }

                                Button(
                                    onClick = {
                                        haptics.tap()
                                        viewModel.audioPlayer.setPlaylist(tracks.shuffled(), 0)
                                    },
                                    interactionSource = shuffleInteraction,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Surface2,
                                        contentColor = TextPrimary
                                    ),
                                    shape = PillShape,
                                    contentPadding = PaddingValues(horizontal = 24.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .sonnetPressScale(shuffleInteraction, scaleDown = 0.96f)
                                        .testTag("album_shuffle_button")
                                ) {
                                    Icon(
                                        imageVector = SonnetIcons.Shuffle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Shuffle",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }

                if (tracks.isEmpty()) {
                    item(key = "album_empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp, vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No tracks found",
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "This album currently has no playable songs in your library.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    itemsIndexed(
                        tracks,
                        key = { _, track -> track.id },
                        contentType = { _, _ -> "track_row" }
                    ) { index, track ->
                        Column(
                            modifier = Modifier.staggeredEntrance(index)
                        ) {
                            TrackItem(
                                track = track,
                                isPlaying = currentTrack?.id == track.id,
                                isPlaybackPaused = !isPlaybackPlaying,
                                onClick = { viewModel.audioPlayer.setPlaylist(tracks, index) },
                                onMoreClick = { actionTrack = track }
                            )
                            HorizontalDivider(
                                color = SeparatorColor,
                                modifier = Modifier.padding(start = 72.dp, end = 16.dp)
                            )
                        }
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
            onGoToAlbum = null,
            onGoToArtist = { artist ->
                navController.navigate("artist/${Uri.encode(artist)}")
            }
        )
    }

    trackToAdd?.let { track ->
        AddToPlaylistDialog(
            track = track,
            onDismiss = { trackToAdd = null }
        )
    }
}
