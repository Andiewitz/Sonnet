package com.example.presentation.screen.artist

import android.net.Uri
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.SonnetApplication
import com.example.domain.model.Album
import com.example.domain.model.Track
import com.example.presentation.component.AddToPlaylistDialog
import com.example.presentation.component.AlbumArt
import com.example.presentation.component.TrackActionSheet
import com.example.presentation.component.TrackItem
import com.example.presentation.theme.BgPrimary
import com.example.presentation.theme.appleTopRubberBandOverscroll
import com.example.presentation.theme.LiquidGlassSurface
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.MonoTextStyle
import com.example.presentation.theme.PillShape
import com.example.presentation.theme.Radius3
import com.example.presentation.theme.SeparatorColor
import com.example.presentation.theme.SonnetHapticType
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.Surface1
import com.example.presentation.theme.Surface2
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.rememberArtworkTint
import com.example.presentation.theme.sonnetClickable
import com.example.presentation.theme.sonnetPressScale
import com.example.presentation.theme.staggeredEntrance

@Composable
fun ArtistDetailScreen(
    artistName: String,
    navController: NavController
) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as SonnetApplication).container
    val viewModel: ArtistDetailViewModel = viewModel(
        factory = ArtistDetailViewModel.provideFactory(
            artistName,
            appContainer.getAllTracksUseCase,
            appContainer.audioPlayer
        )
    )

    val tracks by viewModel.artistTracks.collectAsStateWithLifecycle()
    val albums by viewModel.artistAlbums.collectAsStateWithLifecycle()
    val currentTrack by viewModel.audioPlayer.currentTrack.collectAsStateWithLifecycle()
    val isPlaybackPlaying by viewModel.audioPlayer.isPlaying.collectAsStateWithLifecycle()
    var actionTrack by remember { mutableStateOf<Track?>(null) }
    var trackToAdd by remember { mutableStateOf<Track?>(null) }

    val artistArtUri = remember(tracks) {
        tracks.firstOrNull { it.albumArtUri != null }?.albumArtUri
    }
    val artworkTint by rememberArtworkTint(artistArtUri)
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
                            endY = (size.height * 0.75f).coerceAtLeast(1f)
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
                contentPadding = PaddingValues(bottom = 128.dp)
            ) {
                // Full-bleed Artist Hero fading seamlessly into the page tint (Section 10)
                item(key = "artist_hero") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                    ) {
                        if (artistArtUri != null) {
                            AlbumArt(
                                uri = artistArtUri,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Surface1),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = SonnetIcons.Person,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(96.dp)
                                )
                            }
                        }

                        // Seamless fade into artworkTint (no hard edge)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Black.copy(alpha = 0.28f),
                                        0.42f to Color.Transparent,
                                        0.78f to artworkTint.copy(alpha = 0.78f),
                                        1.0f to artworkTint
                                    )
                                )
                        )

                        val backInteraction = remember { MutableInteractionSource() }
                        LiquidGlassSurface(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .size(48.dp)
                                .sonnetPressScale(backInteraction, scaleDown = 0.90f)
                                .testTag("artist_back_button"),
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

                        // Left-aligned display artist name (lowercase NEVER applied to artist names)
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                        ) {
                            Text(
                                text = artistName,
                                style = MaterialTheme.typography.displayLarge,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            val songLabel = if (tracks.size == 1) "1 song" else "${tracks.size} songs"
                            val albumLabel = if (albums.size == 1) "1 album" else "${albums.size} albums"
                            Text(
                                text = "$songLabel • $albumLabel",
                                style = MonoTextStyle,
                                color = TextSecondary
                            )
                        }
                    }
                }

                // Action Row: Neutral Play & Shuffle 50dp Pills
                if (tracks.isNotEmpty()) {
                    item(key = "artist_actions") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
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
                                    .testTag("artist_play_button")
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
                                    .testTag("artist_shuffle_button")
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
                }

                // Albums & Singles Shelf (156dp tiles, 10dp radius, 24dp peek)
                if (albums.isNotEmpty()) {
                    item(key = "artist_albums_shelf") {
                        Text(
                            text = "Albums & Singles",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(start = 16.dp, end = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            itemsIndexed(
                                albums,
                                key = { _, album -> album.title },
                                contentType = { _, _ -> "artist_album_card" }
                            ) { index, album ->
                                ArtistAlbumCard(
                                    album = album,
                                    modifier = Modifier.staggeredEntrance(index),
                                    onClick = {
                                        navController.navigate("album/${Uri.encode(album.title)}")
                                    }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }

                // Songs Header
                item(key = "artist_songs_header") {
                    Text(
                        text = "Songs",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }

                if (tracks.isEmpty()) {
                    item(key = "artist_songs_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No songs found for this artist.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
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
            onGoToAlbum = { albumTitle ->
                navController.navigate("album/${Uri.encode(albumTitle)}")
            },
            onGoToArtist = null
        )
    }

    trackToAdd?.let { track ->
        AddToPlaylistDialog(
            track = track,
            onDismiss = { trackToAdd = null }
        )
    }
}

@Composable
fun ArtistAlbumCard(
    album: Album,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .width(156.dp)
            .clip(RoundedCornerShape(Radius3))
            .sonnetClickable(
                scaleDown = 0.96f,
                hapticType = SonnetHapticType.TAP,
                onClick = onClick
            )
    ) {
        AlbumArt(
            uri = album.artworkUri,
            modifier = Modifier
                .size(156.dp)
                .clip(RoundedCornerShape(Radius3))
                .border(1.dp, SeparatorColor, RoundedCornerShape(Radius3))
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = album.title,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (album.trackCount == 1) "1 song" else "${album.trackCount} songs",
            style = MonoTextStyle,
            color = TextSecondary,
            maxLines = 1
        )
    }
}
