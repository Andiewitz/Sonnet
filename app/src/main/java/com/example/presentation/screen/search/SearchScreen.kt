package com.example.presentation.screen.search

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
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
import com.example.presentation.theme.CuratedTitleStyle
import com.example.presentation.theme.GlassBg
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
import com.example.presentation.theme.Surface2
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TextTertiary
import com.example.presentation.theme.TintBlue
import com.example.presentation.theme.animatedFocusBorder
import com.example.presentation.theme.asCuratedTitle
import com.example.presentation.theme.sonnetClickable
import com.example.presentation.theme.sonnetPressScale
import com.example.presentation.theme.staggeredEntrance

data class AlbumDisplayItem(
    val title: String,
    val artist: String,
    val trackCount: Int,
    val artworkUri: String?
)

@Composable
fun SearchScreen(
    navController: NavController,
    onTrackClick: (Track) -> Unit = {}
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val appContainer = (context.applicationContext as SonnetApplication).container
    val viewModel: SearchViewModel = viewModel(
        factory = SearchViewModel.provideFactory(
            appContainer.getAllTracksUseCase,
            appContainer.getMostPlayedTracksUseCase,
            appContainer.audioPlayer
        )
    )

    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val allAlbums by viewModel.allAlbums.collectAsStateWithLifecycle()
    val topAlbums by viewModel.topAlbums.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val currentTrack by appContainer.audioPlayer.currentTrack.collectAsStateWithLifecycle()
    val isPlaybackPlaying by appContainer.audioPlayer.isPlaying.collectAsStateWithLifecycle()

    val (filteredTracks, matchedAlbums, matchedArtists) = searchResults
    var actionTrack by remember { mutableStateOf<Track?>(null) }
    var trackToAddByDialog by remember { mutableStateOf<Track?>(null) }
    var isSearchFocused by remember { mutableStateOf(false) }

    val searchIconTint by animateColorAsState(
        targetValue = if (isSearchFocused) TintBlue else TextSecondary,
        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
        label = "search_leading_tint"
    )
    val searchIconScale by animateFloatAsState(
        targetValue = if (!reducedMotion && isSearchFocused) 1.08f else 1f,
        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.iconPopSpring(),
        label = "search_leading_scale"
    )

    Scaffold(
        containerColor = BgPrimary,
        contentWindowInsets = WindowInsets(0.dp)
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
            ) {
                // Left-aligned bold Search header + glass capsule search bar with animated focus ring
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 12.dp)
                ) {
                    Text(
                        text = "Search",
                        style = MaterialTheme.typography.displayMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    TextField(
                        value = searchQuery,
                        onValueChange = { viewModel.onSearchQueryChanged(it) },
                        placeholder = {
                            Text(
                                text = "Artists, songs, or albums",
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = SonnetIcons.SearchOutline,
                                contentDescription = "Search",
                                tint = searchIconTint,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer {
                                        scaleX = searchIconScale
                                        scaleY = searchIconScale
                                    }
                            )
                        },
                        trailingIcon = {
                            AnimatedVisibility(
                                visible = searchQuery.isNotEmpty(),
                                enter = if (reducedMotion) {
                                    fadeIn(SonnetMotion.reducedFadeTween())
                                } else {
                                    scaleIn(SonnetMotion.iconPopSpring()) + fadeIn(SonnetMotion.stateTween())
                                },
                                exit = scaleOut() + fadeOut()
                            ) {
                                val clearInteraction = remember { MutableInteractionSource() }
                                IconButton(
                                    onClick = {
                                        haptics.tap()
                                        viewModel.onSearchQueryChanged("")
                                        focusManager.clearFocus()
                                    },
                                    interactionSource = clearInteraction,
                                    modifier = Modifier
                                        .sonnetPressScale(clearInteraction, scaleDown = 0.88f)
                                        .testTag("search_clear_button")
                                ) {
                                    Icon(
                                        imageVector = SonnetIcons.Close,
                                        contentDescription = "Clear",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = GlassBg,
                            unfocusedContainerColor = GlassBg,
                            disabledContainerColor = Surface2,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = TintBlue
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        shape = PillShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .onFocusChanged { isSearchFocused = it.isFocused }
                            .animatedFocusBorder(isFocused = isSearchFocused, shape = PillShape)
                            .testTag("search_input")
                    )
                }

                AnimatedContent(
                    targetState = searchQuery.isNotBlank(),
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(SonnetMotion.reducedFadeTween()) togetherWith fadeOut(SonnetMotion.reducedFadeTween())
                        } else {
                            fadeIn(SonnetMotion.stateTween()) togetherWith fadeOut(SonnetMotion.stateTween())
                        }
                    },
                    label = "search_mode_transition"
                ) { isSearching ->
                    if (isSearching) {
                        if (filteredTracks.isEmpty() && matchedAlbums.isEmpty() && matchedArtists.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 32.dp, vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = SonnetIcons.SearchOff,
                                        contentDescription = null,
                                        tint = TextTertiary,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = "No results for \"$searchQuery\"",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = TextPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Check the spelling or try searching for another artist, album, or song.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            val resultsListState = rememberLazyListState()
                            LaunchedEffect(resultsListState.isScrollInProgress) {
                                if (resultsListState.isScrollInProgress) {
                                    focusManager.clearFocus()
                                }
                            }
                            LazyColumn(
                                state = resultsListState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .appleTopRubberBandOverscroll(),
                                contentPadding = PaddingValues(bottom = 164.dp)
                            ) {
                                if (matchedArtists.isNotEmpty()) {
                                    item {
                                        Text(
                                            text = "Artists",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = TextPrimary,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                        )
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            itemsIndexed(
                                                matchedArtists,
                                                key = { _, it -> "matched_artist_${it.name}_${it.tracks.firstOrNull()?.id}" },
                                                contentType = { _, _ -> "matched_artist" }
                                            ) { index, artist ->
                                                Column(
                                                    modifier = Modifier
                                                        .width(96.dp)
                                                        .staggeredEntrance(index)
                                                        .sonnetClickable(scaleDown = 0.96f) {
                                                            focusManager.clearFocus()
                                                            navController.navigate("artist/${Uri.encode(artist.name)}")
                                                        }
                                                        .clip(RoundedCornerShape(Radius3))
                                                        .padding(4.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(84.dp)
                                                            .clip(CircleShape)
                                                            .background(Surface2),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (artist.artworkUri != null) {
                                                            AlbumArt(uri = artist.artworkUri, modifier = Modifier.fillMaxSize())
                                                        } else {
                                                            Icon(
                                                                imageVector = SonnetIcons.Person,
                                                                contentDescription = null,
                                                                tint = TextSecondary,
                                                                modifier = Modifier.size(40.dp)
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                    Text(
                                                        text = artist.name,
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = TextPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(16.dp))
                                    }
                                }

                                if (matchedAlbums.isNotEmpty()) {
                                    item {
                                        Text(
                                            text = "Albums",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = TextPrimary,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                        )
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            itemsIndexed(
                                                matchedAlbums,
                                                key = { _, it -> "matched_album_${it.title}_${it.tracks.firstOrNull()?.id}" },
                                                contentType = { _, _ -> "matched_album" }
                                            ) { index, album ->
                                                Column(
                                                    modifier = Modifier
                                                        .width(140.dp)
                                                        .staggeredEntrance(index)
                                                        .sonnetClickable(scaleDown = 0.97f) {
                                                            focusManager.clearFocus()
                                                            navController.navigate("album/${Uri.encode(album.title)}")
                                                        }
                                                        .clip(RoundedCornerShape(Radius3))
                                                ) {
                                                    AlbumArt(
                                                        uri = album.artworkUri,
                                                        modifier = Modifier
                                                            .size(140.dp)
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
                                                        text = album.artist,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = TextSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(16.dp))
                                    }
                                }

                                if (filteredTracks.isNotEmpty()) {
                                    item {
                                        Text(
                                            text = "Songs",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = TextPrimary,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                        )
                                    }
                                    itemsIndexed(
                                        filteredTracks,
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
                                                onClick = {
                                                    focusManager.clearFocus()
                                                    viewModel.audioPlayer.setPlaylist(filteredTracks, index)
                                                    onTrackClick(track)
                                                },
                                                onMoreClick = {
                                                    focusManager.clearFocus()
                                                    actionTrack = track
                                                }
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
                    } else {
                        val browseListState = rememberLazyListState()
                        LaunchedEffect(browseListState.isScrollInProgress) {
                            if (browseListState.isScrollInProgress) {
                                focusManager.clearFocus()
                            }
                        }
                        LazyColumn(
                            state = browseListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .appleTopRubberBandOverscroll(),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 164.dp)
                        ) {
                            item {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Top Albums".asCuratedTitle(),
                                            style = CuratedTitleStyle,
                                            color = TextPrimary
                                        )
                                        if (topAlbums.isNotEmpty()) {
                                            Text(
                                                text = "Most played",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextSecondary
                                            )
                                        }
                                    }

                                    if (topAlbums.isEmpty()) {
                                        Text(
                                            text = "Play songs to view your top albums",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                        )
                                    } else {
                                        LazyRow(
                                            contentPadding = PaddingValues(start = 16.dp, end = 24.dp),
                                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            itemsIndexed(
                                                topAlbums,
                                                key = { _, it -> "top_${it.title}_${it.tracks.firstOrNull()?.id}" },
                                                contentType = { _, _ -> "top_album" }
                                            ) { index, album ->
                                                TopAlbumItem(
                                                    album = album,
                                                    modifier = Modifier.staggeredEntrance(index),
                                                    onClick = {
                                                        focusManager.clearFocus()
                                                        navController.navigate("album/${Uri.encode(album.title)}")
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "All Albums",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${allAlbums.size}",
                                        style = MonoTextStyle,
                                        color = TextSecondary
                                    )
                                }
                            }

                            if (allAlbums.isEmpty()) {
                                item {
                                    Text(
                                        text = "No albums found in library",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                                    )
                                }
                            } else {
                                itemsIndexed(
                                    allAlbums,
                                    key = { _, album -> "all_${album.title}_${album.tracks.firstOrNull()?.id}" },
                                    contentType = { _, _ -> "album_row" }
                                ) { index, album ->
                                    Column(modifier = Modifier.staggeredEntrance(index)) {
                                        AlbumRowItem(
                                            album = album,
                                            onClick = {
                                                focusManager.clearFocus()
                                                navController.navigate("album/${Uri.encode(album.title)}")
                                            }
                                        )
                                        if (index < allAlbums.size - 1) {
                                            HorizontalDivider(
                                                color = SeparatorColor,
                                                modifier = Modifier.padding(start = 74.dp, end = 16.dp)
                                            )
                                        }
                                    }
                                }
                            }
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
            onAddToPlaylist = { trackToAddByDialog = track },
            onGoToAlbum = { albumTitle ->
                navController.navigate("album/${Uri.encode(albumTitle)}")
            },
            onGoToArtist = { artistName ->
                navController.navigate("artist/${Uri.encode(artistName)}")
            }
        )
    }

    trackToAddByDialog?.let { track ->
        AddToPlaylistDialog(
            track = track,
            onDismiss = { trackToAddByDialog = null }
        )
    }
}

@Composable
fun TopAlbumItem(
    album: Album,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .width(156.dp)
            .sonnetClickable(scaleDown = 0.97f, hapticType = SonnetHapticType.TAP, onClick = onClick)
            .clip(RoundedCornerShape(Radius3))
            .padding(vertical = 4.dp)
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

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = album.artist,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = if (album.trackCount == 1) "1 song" else "${album.trackCount} songs",
            style = MonoTextStyle,
            color = TextTertiary
        )
    }
}

@Composable
fun AlbumRowItem(
    album: Album,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .sonnetClickable(scaleDown = 0.98f, hapticType = SonnetHapticType.TAP, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArt(
            uri = album.artworkUri,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(Radius2))
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = album.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = album.artist,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = "${album.trackCount}",
            style = MonoTextStyle,
            color = TextSecondary
        )
    }
}
