package com.example.presentation.screen.playlist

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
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
import com.example.R
import com.example.domain.model.Track
import com.example.presentation.component.AddToPlaylistDialog
import com.example.presentation.component.AlbumArt
import com.example.presentation.component.DeletePlaylistConfirmSheet
import com.example.presentation.component.PlaylistArtwork
import com.example.presentation.component.PlaylistCoverPresets
import com.example.presentation.component.PlaylistEditorModal
import com.example.presentation.component.SonnetBottomSheet
import com.example.presentation.component.SonnetFrostedMenu
import com.example.presentation.component.SonnetFrostedMenuOption
import com.example.presentation.component.SonnetSheetHeader
import com.example.presentation.component.TrackActionSheet
import com.example.presentation.component.TrackItem
import com.example.presentation.component.deleteInternalPlaylistCover
import com.example.presentation.theme.ArtShadow
import com.example.presentation.theme.BgPrimary
import com.example.presentation.theme.appleTopRubberBandOverscroll
import com.example.presentation.theme.GlassBg
import com.example.presentation.theme.LiquidGlassIconButton
import com.example.presentation.theme.LiquidGlassSurface
import com.example.presentation.theme.LocalMotionSettings
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.MonoTextStyle
import com.example.presentation.theme.PillShape
import com.example.presentation.theme.Radius2
import com.example.presentation.theme.Radius4
import com.example.presentation.theme.SeparatorColor
import com.example.presentation.theme.SonnetHapticType
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.SonnetMotion
import com.example.presentation.theme.Surface2
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TintBlue
import com.example.presentation.theme.animatedFocusBorder
import com.example.presentation.theme.rememberArtworkTint
import com.example.presentation.theme.sonnetClickable
import com.example.presentation.theme.sonnetPressScale
import com.example.presentation.theme.staggeredEntrance

@Composable
fun PlaylistDetailScreen(
    playlistId: Long,
    playlistName: String,
    navController: NavController
) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as SonnetApplication).container
    val viewModel: PlaylistDetailViewModel = viewModel(
        factory = PlaylistDetailViewModel.provideFactory(
            playlistId,
            appContainer.getAllTracksUseCase,
            appContainer.getTracksForPlaylistUseCase,
            appContainer.addToPlaylistUseCase,
            appContainer.removeFromPlaylistUseCase,
            appContainer.updatePlaylistUseCase,
            appContainer.deletePlaylistUseCase,
            appContainer.audioPlayer
        )
    )

    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val currentTrack by viewModel.audioPlayer.currentTrack.collectAsStateWithLifecycle()
    val isPlaybackPlaying by viewModel.audioPlayer.isPlaying.collectAsStateWithLifecycle()

    var actionTrack by remember { mutableStateOf<Track?>(null) }
    var trackToAdd by remember { mutableStateOf<Track?>(null) }
    var showAddSongsSheet by rememberSaveable { mutableStateOf(false) }
    var showPlaylistMenu by remember { mutableStateOf(false) }
    var showEditModal by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val playlistMeta by remember(playlistId) {
        appContainer.playlistRepository.getPlaylistById(playlistId)
    }.collectAsStateWithLifecycle(initialValue = null)

    val customCoverUri = playlistMeta?.customCoverUri?.takeIf { it.isNotBlank() }
    val presetCover = remember(customCoverUri) { PlaylistCoverPresets.fromUri(customCoverUri) }
    val playlistDescription = playlistMeta?.description?.takeIf { it.isNotBlank() }

    val artworkUris = remember(tracks, customCoverUri) {
        if (customCoverUri != null) {
            listOf(customCoverUri)
        } else {
            tracks.mapNotNull { it.albumArtUri }.take(4)
        }
    }
    val primaryArtworkUri = remember(artworkUris, presetCover) {
        if (presetCover != null) null else artworkUris.firstOrNull()
    }
    val totalDurationMs = remember(tracks) {
        tracks.sumOf { it.durationMs.coerceAtLeast(0L) }
    }
    val sampledTint by rememberArtworkTint(primaryArtworkUri)
    val artworkTint = presetCover?.ambientGlow?.copy(alpha = 0.28f) ?: sampledTint
    val haptics = LocalSonnetHaptics.current

    val resolvedName = playlistMeta?.name?.takeIf { it.isNotBlank() } ?: playlistName

    Scaffold(
        containerColor = BgPrimary,
        contentWindowInsets = WindowInsets(0.dp),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 148.dp)
            )
        }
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
                item(key = "playlist_top_bar") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 13.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidGlassIconButton(
                            onClick = { navController.popBackStack() },
                            modifier = Modifier.testTag("playlist_back_button")
                        ) {
                            Icon(
                                imageVector = SonnetIcons.ChevronLeft,
                                contentDescription = "Back",
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (playlistId > 0L) {
                            Box {
                                LiquidGlassIconButton(
                                    onClick = { showPlaylistMenu = true },
                                    modifier = Modifier.testTag("playlist_more_button")
                                ) {
                                    Icon(
                                        imageVector = SonnetIcons.Ellipsis,
                                        contentDescription = stringResource(R.string.playlist_more_options_cd),
                                        tint = TextPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                SonnetFrostedMenu(
                                    expanded = showPlaylistMenu,
                                    onDismissRequest = { showPlaylistMenu = false },
                                    options = listOf(
                                        SonnetFrostedMenuOption(
                                            label = stringResource(R.string.playlist_action_edit),
                                            leadingIcon = SonnetIcons.NoteEdit,
                                            testTag = "playlist_menu_edit",
                                            onClick = { showEditModal = true }
                                        ),
                                        SonnetFrostedMenuOption(
                                            label = stringResource(R.string.playlist_action_add_songs),
                                            leadingIcon = SonnetIcons.Plus,
                                            testTag = "playlist_menu_add_songs",
                                            onClick = { showAddSongsSheet = true }
                                        ),
                                        SonnetFrostedMenuOption(
                                            label = stringResource(R.string.playlist_action_delete),
                                            leadingIcon = SonnetIcons.Trash,
                                            isDestructive = true,
                                            testTag = "playlist_menu_delete",
                                            onClick = { showDeleteConfirm = true }
                                        )
                                    )
                                )
                            }
                        }
                    }
                }

                // Centered Playlist Header (Section 10)
                item(key = "playlist_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PlaylistArtwork(
                            artworkUris = artworkUris,
                            isAllSongs = (playlistId == -1L),
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .widthIn(max = 240.dp)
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
                            text = playlistMeta?.name?.takeIf { it.isNotBlank() } ?: playlistName,
                            style = MaterialTheme.typography.displaySmall,
                            color = TextPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (playlistDescription != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = playlistDescription,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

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

                        Spacer(modifier = Modifier.height(20.dp))

                        if (tracks.isNotEmpty()) {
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
                                        .testTag("playlist_play_button")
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
                                        .testTag("playlist_shuffle_button")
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

                        if (playlistId != -1L) {
                            if (tracks.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            val addSongsInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = {
                                    haptics.tap()
                                    showAddSongsSheet = true
                                },
                                interactionSource = addSongsInteraction,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Surface2,
                                    contentColor = TextPrimary
                                ),
                                shape = PillShape,
                                contentPadding = PaddingValues(horizontal = 24.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .sonnetPressScale(addSongsInteraction, scaleDown = 0.97f)
                                    .testTag("playlist_add_songs_button")
                            ) {
                                Icon(
                                    imageVector = SonnetIcons.Plus,
                                    contentDescription = null,
                                    tint = TintBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Add Songs",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }

                if (tracks.isEmpty()) {
                    item(key = "playlist_empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp, vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Playlist is empty",
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap Add Songs to start building this playlist.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
                        Column(
                            modifier = Modifier
                                .animateItem()
                                .staggeredEntrance(index)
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
            onGoToArtist = { artistName ->
                navController.navigate("artist/${Uri.encode(artistName)}")
            },
            onRemoveFromPlaylist = if (playlistId > 0L) {
                { viewModel.removeTrackFromPlaylist(track.id) }
            } else {
                null
            }
        )
    }

    trackToAdd?.let { track ->
        AddToPlaylistDialog(
            track = track,
            onDismiss = { trackToAdd = null }
        )
    }

    if (showAddSongsSheet) {
        AddSongsToPlaylistSheet(
            playlistName = resolvedName,
            existingTrackIds = tracks.map { it.id }.toSet(),
            allTracks = allTracks,
            onAddTrack = { trackId -> viewModel.addTrackToPlaylist(trackId) },
            onDismiss = { showAddSongsSheet = false }
        )
    }

    if (showEditModal && playlistId > 0L) {
        PlaylistEditorModal(
            isEditMode = true,
            initialName = resolvedName,
            initialDescription = playlistMeta?.description.orEmpty(),
            initialCustomCoverUri = customCoverUri,
            tracks = tracks,
            onDismiss = { showEditModal = false },
            onSave = { newName, newDesc, newCoverUri, removedIds ->
                viewModel.updatePlaylist(
                    name = newName,
                    description = newDesc,
                    customCoverUri = newCoverUri,
                    removedTrackIds = removedIds
                )
                scope.launch {
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.playlist_updated_snackbar, newName)
                    )
                }
            },
            onRequestDelete = { showDeleteConfirm = true }
        )
    }

    if (showDeleteConfirm && playlistId > 0L) {
        DeletePlaylistConfirmSheet(
            playlistName = resolvedName,
            trackCount = tracks.size,
            onDismiss = { showDeleteConfirm = false },
            onConfirmDelete = {
                val coverToClean = customCoverUri
                showEditModal = false
                viewModel.deletePlaylist {
                    scope.launch { deleteInternalPlaylistCover(context, coverToClean) }
                    navController.popBackStack()
                }
            }
        )
    }
}

@Composable
fun AddSongsToPlaylistSheet(
    playlistName: String,
    existingTrackIds: Set<Long>,
    allTracks: List<Track>,
    onAddTrack: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion

    val filteredTracks = remember(allTracks, searchQuery) {
        if (searchQuery.isBlank()) {
            allTracks
        } else {
            allTracks.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                    it.artist.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    SonnetBottomSheet(onDismiss = onDismiss) { requestDismiss ->
        SonnetSheetHeader(
            title = "Add to $playlistName",
            subtitle = if (allTracks.size == 1) "1 song in library" else "${allTracks.size} songs in library",
            onCloseClick = requestDismiss,
            closeButtonTestTag = "add_songs_close_button"
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .padding(bottom = 16.dp)
        ) {

            val searchIconTint by animateColorAsState(
                targetValue = if (isSearchFocused) TintBlue else TextSecondary,
                animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
                label = "sheet_search_icon_tint"
            )
            val searchIconScale by animateFloatAsState(
                targetValue = if (!reducedMotion && isSearchFocused) 1.08f else 1f,
                animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.iconPopSpring(),
                label = "sheet_search_icon_scale"
            )

            TextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Search songs or artists",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = SonnetIcons.SearchOutline,
                        contentDescription = null,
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
                        exit = if (reducedMotion) {
                            fadeOut(SonnetMotion.reducedFadeTween())
                        } else {
                            scaleOut(SonnetMotion.pressSpring()) + fadeOut(SonnetMotion.reducedFadeTween())
                        }
                    ) {
                        IconButton(onClick = {
                            haptics.tap()
                            searchQuery = ""
                        }) {
                            Icon(
                                imageVector = SonnetIcons.Close,
                                contentDescription = "Clear search",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                shape = PillShape,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = GlassBg,
                    unfocusedContainerColor = GlassBg,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = TintBlue
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .heightIn(min = 48.dp)
                    .onFocusChanged { isSearchFocused = it.isFocused }
                    .animatedFocusBorder(isFocused = isSearchFocused, shape = PillShape)
                    .testTag("add_songs_search_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredTracks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 120.dp, max = 200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No matching songs",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 380.dp)
                ) {
                    items(filteredTracks, key = { it.id }) { track ->
                        val isAlreadyAdded = existingTrackIds.contains(track.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .sonnetClickable(
                                    scaleDown = 0.98f,
                                    hapticType = if (isAlreadyAdded) SonnetHapticType.NONE else SonnetHapticType.CONFIRM,
                                    enabled = !isAlreadyAdded
                                ) {
                                    onAddTrack(track.id)
                                }
                                .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AlbumArt(
                                uri = track.albumArtUri,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(Radius2))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            val addBtnInteraction = remember { MutableInteractionSource() }
                            IconButton(
                                onClick = {
                                    if (!isAlreadyAdded) {
                                        haptics.confirm()
                                        onAddTrack(track.id)
                                    }
                                },
                                interactionSource = addBtnInteraction,
                                modifier = Modifier
                                    .size(48.dp)
                                    .sonnetPressScale(addBtnInteraction, scaleDown = 0.88f, enabled = !isAlreadyAdded)
                            ) {
                                AnimatedContent(
                                    targetState = isAlreadyAdded,
                                    transitionSpec = {
                                        if (reducedMotion) {
                                            fadeIn(SonnetMotion.reducedFadeTween()) togetherWith
                                                fadeOut(SonnetMotion.reducedFadeTween())
                                        } else {
                                            (scaleIn(SonnetMotion.iconPopSpring()) + fadeIn(SonnetMotion.stateTween())) togetherWith
                                                (scaleOut(SonnetMotion.pressSpring()) + fadeOut(SonnetMotion.reducedFadeTween()))
                                        }
                                    },
                                    label = "add_track_state_icon"
                                ) { added ->
                                    if (added) {
                                        Icon(
                                            imageVector = SonnetIcons.Check,
                                            contentDescription = "Added",
                                            tint = TintBlue
                                        )
                                    } else {
                                        Icon(
                                            imageVector = SonnetIcons.Plus,
                                            contentDescription = "Add",
                                            tint = TextPrimary
                                        )
                                    }
                                }
                            }
                        }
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
