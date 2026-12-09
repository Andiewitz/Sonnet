package com.example.presentation.screen.library

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.R
import com.example.SonnetApplication
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.Playlist
import com.example.domain.model.Track
import com.example.presentation.component.AddToPlaylistDialog
import com.example.presentation.component.AiMoodPlaylistSheet
import com.example.presentation.component.CreatePlaylistSheet
import com.example.presentation.component.DeletePlaylistConfirmSheet
import com.example.presentation.component.PlaylistEditorModal
import com.example.presentation.component.SonnetFrostedMenu
import com.example.presentation.component.SonnetFrostedMenuOption
import com.example.presentation.component.TrackActionSheet
import com.example.presentation.component.TrackItem
import com.example.presentation.component.deleteInternalPlaylistCover
import com.example.presentation.theme.BgPrimary
import com.example.presentation.theme.appleTopRubberBandOverscroll
import com.example.presentation.theme.LiquidGlassIconButton
import com.example.presentation.theme.LocalMotionSettings
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.SonnetMotion
import com.example.presentation.theme.Surface2
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TintBlue
import com.example.presentation.theme.sonnetPressScale
import com.example.presentation.theme.staggeredEntrance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private tailrec fun findActivity(context: Context): Activity? = when (context) {
    is Activity -> context
    is ContextWrapper -> findActivity(context.baseContext)
    else -> null
}

@Composable
fun LibraryScreen(
    onTrackClick: (Long) -> Unit,
    navController: NavController
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val appContainer = (context.applicationContext as SonnetApplication).container
    val viewModel: LibraryViewModel = viewModel(
        factory = LibraryViewModel.provideFactory(
            appContainer.getAllTracksUseCase,
            appContainer.getPlaylistsUseCase,
            appContainer.createPlaylistUseCase,
            appContainer.updatePlaylistUseCase,
            appContainer.deletePlaylistUseCase,
            appContainer.audioPlayer
        )
    )

    var activeCategory by rememberSaveable { mutableStateOf<LibraryCategory?>(null) }
    var filterQuery by rememberSaveable { mutableStateOf("") }
    var isGridView by rememberSaveable { mutableStateOf(false) }
    var sortOption by rememberSaveable { mutableStateOf(LibrarySortOption.RECENT) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showAiPlaylistSheet by remember { mutableStateOf(false) }
    var playlistToEdit by remember { mutableStateOf<Playlist?>(null) }
    var playlistToDelete by remember { mutableStateOf<Playlist?>(null) }
    var actionTrack by remember { mutableStateOf<Track?>(null) }
    var trackToAdd by remember { mutableStateOf<Track?>(null) }
    var isScanningMedia by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val scanSuccessMsg = stringResource(R.string.library_scan_success)
    val scanErrorMsg = stringResource(R.string.library_scan_error)

    BackHandler(enabled = activeCategory != null) {
        activeCategory = null
        filterQuery = ""
    }

    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedAfterPrompt by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        hasAudioPermission = isGranted
        if (isGranted) {
            permissionDeniedAfterPrompt = false
            coroutineScope.launch {
                withContext(Dispatchers.IO) {
                    appContainer.trackRepository.scanDeviceForTracks(force = true)
                }
            }
        } else {
            val activity = findActivity(context)
            permissionDeniedAfterPrompt = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
        }
    }

    DisposableEffect(lifecycleOwner, permission) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    permission
                ) == PackageManager.PERMISSION_GRANTED
                if (granted && !hasAudioPermission) {
                    hasAudioPermission = true
                    permissionDeniedAfterPrompt = false
                    coroutineScope.launch {
                        withContext(Dispatchers.IO) {
                            appContainer.trackRepository.scanDeviceForTracks(force = true)
                        }
                    }
                } else {
                    hasAudioPermission = granted
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
            hasAudioPermission = true
            withContext(Dispatchers.IO) {
                appContainer.trackRepository.scanDeviceForTracks()
            }
        } else {
            launcher.launch(permission)
        }
    }

    val currentTrack by viewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaybackPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()

    val triggerManualScan: () -> Unit = {
        if (!isScanningMedia) {
            coroutineScope.launch {
                isScanningMedia = true
                try {
                    withContext(Dispatchers.IO) {
                        appContainer.trackRepository.scanDeviceForTracks(force = true)
                    }
                    snackbarHostState.showSnackbar(scanSuccessMsg)
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar(
                        e.message?.let { "$scanErrorMsg: $it" } ?: scanErrorMsg
                    )
                } finally {
                    isScanningMedia = false
                }
            }
        }
    }

    val decelerateEasing = SonnetMotion.StandardEasing
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    val haptics = LocalSonnetHaptics.current

    Scaffold(
        containerColor = BgPrimary,
        contentWindowInsets = WindowInsets(0.dp),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 152.dp)
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedContent(
                targetState = activeCategory,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(SonnetMotion.reducedFadeTween()) togetherWith fadeOut(SonnetMotion.reducedFadeTween())
                    } else if (targetState != null && initialState == null) {
                        (slideInHorizontally(tween(300, easing = decelerateEasing)) { it } +
                            fadeIn(tween(240)))
                            .togetherWith(
                                slideOutHorizontally(tween(300, easing = decelerateEasing)) { -(it * 0.25f).toInt() } +
                                    fadeOut(tween(240))
                            )
                    } else if (targetState == null && initialState != null) {
                        (slideInHorizontally(tween(300, easing = decelerateEasing)) { -(it * 0.25f).toInt() } +
                            fadeIn(tween(240)))
                            .togetherWith(
                                slideOutHorizontally(tween(300, easing = decelerateEasing)) { it } +
                                    fadeOut(tween(240))
                            )
                    } else {
                        fadeIn(tween(240)).togetherWith(fadeOut(tween(200)))
                    }
                },
                label = "library_navigation"
            ) { category ->
                if (category == null) {
                    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
                    val userPlaylists by viewModel.allPlaylists.collectAsStateWithLifecycle()
                    val allAlbums by viewModel.allAlbums.collectAsStateWithLifecycle()
                    val allArtists by viewModel.allArtists.collectAsStateWithLifecycle()
                    val recentlyAddedItems by viewModel.recentlyAddedItems.collectAsStateWithLifecycle()
                    LibraryHomeContent(
                        tracks = tracks,
                        userPlaylists = userPlaylists,
                        allAlbums = allAlbums,
                        allArtists = allArtists,
                        recentlyAddedItems = recentlyAddedItems,
                        currentTrackId = currentTrack?.id,
                        isPlaybackPaused = !isPlaybackPlaying,
                        filterQuery = filterQuery,
                        isScanningMedia = isScanningMedia,
                        hasAudioPermission = hasAudioPermission,
                        isPermanentlyDenied = permissionDeniedAfterPrompt &&
                            findActivity(context)?.let {
                                !ActivityCompat.shouldShowRequestPermissionRationale(it, permission)
                            } == true,
                        onFilterQueryChange = { filterQuery = it },
                        onNewPlaylistClick = { showAddDialog = true },
                        onAiPlaylistClick = { showAiPlaylistSheet = true },
                        onCategoryClick = { selected ->
                            filterQuery = ""
                            sortOption = if (selected == LibraryCategory.PLAYLISTS) {
                                LibrarySortOption.RECENT
                            } else {
                                LibrarySortOption.TITLE
                            }
                            activeCategory = selected
                        },
                        onScanClick = triggerManualScan,
                        onGrantPermissionClick = {
                            val permanentlyDenied = permissionDeniedAfterPrompt &&
                                findActivity(context)?.let {
                                    !ActivityCompat.shouldShowRequestPermissionRationale(it, permission)
                                } == true
                            if (permanentlyDenied) {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                )
                                context.startActivity(intent)
                            } else {
                                launcher.launch(permission)
                            }
                        },
                        onPlaySong = { list, track ->
                            viewModel.playTrackFromList(list, track)
                            onTrackClick(track.id)
                        },
                        onTrackMoreClick = { track ->
                            focusManager.clearFocus()
                            actionTrack = track
                        },
                        onEditPlaylist = { playlist ->
                            focusManager.clearFocus()
                            playlistToEdit = playlist
                        },
                        onDeletePlaylist = { playlist ->
                            focusManager.clearFocus()
                            playlistToDelete = playlist
                        },
                        navController = navController
                    )
                } else {
                    LibraryCategoryDrillDown(
                        category = category,
                        viewModel = viewModel,
                        currentTrackId = currentTrack?.id,
                        isPlaybackPaused = !isPlaybackPlaying,
                        filterQuery = filterQuery,
                        isGridView = isGridView,
                        sortOption = sortOption,
                        onBack = {
                            activeCategory = null
                            filterQuery = ""
                        },
                        onFilterQueryChange = { filterQuery = it },
                        onToggleView = { isGridView = !isGridView },
                        onSortChange = { sortOption = it },
                        onNewPlaylistClick = { showAddDialog = true },
                        onPlayAll = { list ->
                            viewModel.playAll(list)
                            list.firstOrNull()?.let { onTrackClick(it.id) }
                        },
                        onShuffleAll = { list ->
                            viewModel.shuffleAll(list)
                            list.firstOrNull()?.let { onTrackClick(it.id) }
                        },
                        onPlaySong = { list, track ->
                            viewModel.playTrackFromList(list, track)
                            onTrackClick(track.id)
                        },
                        onTrackMoreClick = { track -> actionTrack = track },
                        onEditPlaylist = { playlist -> playlistToEdit = playlist },
                        onDeletePlaylist = { playlist -> playlistToDelete = playlist },
                        navController = navController
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        CreatePlaylistSheet(
            onDismiss = { showAddDialog = false },
            onCreate = { name, description, customCoverUri ->
                viewModel.createPlaylist(
                    name = name,
                    description = description,
                    customCoverUri = customCoverUri
                )
            }
        )
    }

    if (showAiPlaylistSheet) {
        val aiLibraryTracks by viewModel.tracks.collectAsStateWithLifecycle()
        AiMoodPlaylistSheet(
            libraryTracks = aiLibraryTracks,
            onDismiss = { showAiPlaylistSheet = false },
            onPlaylistCreated = { name, createdTracks, playNow ->
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Created \"$name\"")
                }
                if (playNow && createdTracks.isNotEmpty()) {
                    viewModel.playAll(createdTracks)
                    onTrackClick(createdTracks.first().id)
                }
            }
        )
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

    playlistToEdit?.let { target ->
        val targetTracks by remember(target.id) {
            appContainer.getTracksForPlaylistUseCase(target.id)
        }.collectAsStateWithLifecycle(initialValue = emptyList())

        PlaylistEditorModal(
            isEditMode = true,
            initialName = target.name,
            initialDescription = target.description,
            initialCustomCoverUri = target.customCoverUri,
            tracks = targetTracks,
            onDismiss = { playlistToEdit = null },
            onSave = { newName, newDesc, newCoverUri, removedIds ->
                viewModel.updatePlaylist(
                    playlistId = target.id,
                    name = newName,
                    description = newDesc,
                    customCoverUri = newCoverUri,
                    removedTrackIds = removedIds
                )
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.playlist_updated_snackbar, newName)
                    )
                }
            },
            onRequestDelete = { playlistToDelete = target }
        )
    }

    playlistToDelete?.let { target ->
        DeletePlaylistConfirmSheet(
            playlistName = target.name,
            trackCount = target.trackCount,
            onDismiss = { playlistToDelete = null },
            onConfirmDelete = {
                val coverToClean = target.customCoverUri
                val deletedName = target.name
                if (playlistToEdit?.id == target.id) {
                    playlistToEdit = null
                }
                viewModel.deletePlaylist(target.id) {
                    coroutineScope.launch {
                        deleteInternalPlaylistCover(context, coverToClean)
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.playlist_deleted_snackbar, deletedName)
                        )
                    }
                }
            }
        )
    }
}

@Composable
private fun LibraryHomeContent(
    tracks: List<Track>,
    userPlaylists: List<Playlist>,
    allAlbums: List<Album>,
    allArtists: List<Artist>,
    recentlyAddedItems: List<RecentlyAddedItem>,
    currentTrackId: Long?,
    isPlaybackPaused: Boolean,
    filterQuery: String,
    isScanningMedia: Boolean,
    hasAudioPermission: Boolean,
    isPermanentlyDenied: Boolean,
    onFilterQueryChange: (String) -> Unit,
    onNewPlaylistClick: () -> Unit,
    onAiPlaylistClick: () -> Unit,
    onCategoryClick: (LibraryCategory) -> Unit,
    onScanClick: () -> Unit,
    onGrantPermissionClick: () -> Unit,
    onPlaySong: (List<Track>, Track) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onEditPlaylist: (Playlist) -> Unit,
    onDeletePlaylist: (Playlist) -> Unit,
    navController: NavController
) {
    val trimmedQuery = filterQuery.trim()
    val filteredPlaylists = remember(userPlaylists, trimmedQuery) {
        if (trimmedQuery.isEmpty()) emptyList()
        else userPlaylists.filter { it.name.contains(trimmedQuery, ignoreCase = true) }
    }
    val filteredAlbums = remember(allAlbums, trimmedQuery) {
        if (trimmedQuery.isEmpty()) emptyList()
        else allAlbums.filter {
            it.title.contains(trimmedQuery, ignoreCase = true) ||
                it.artist.contains(trimmedQuery, ignoreCase = true)
        }
    }
    val filteredArtists = remember(allArtists, trimmedQuery) {
        if (trimmedQuery.isEmpty()) emptyList()
        else allArtists.filter { it.name.contains(trimmedQuery, ignoreCase = true) }
    }
    val filteredSongs = remember(tracks, trimmedQuery) {
        if (trimmedQuery.isEmpty()) emptyList()
        else tracks.filter {
            it.title.contains(trimmedQuery, ignoreCase = true) ||
                it.artist.contains(trimmedQuery, ignoreCase = true) ||
                it.album.contains(trimmedQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .appleTopRubberBandOverscroll(),
        contentPadding = PaddingValues(top = 24.dp, bottom = 164.dp)
    ) {
        item(key = "home_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 13.dp, top = 12.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.library_title),
                    style = MaterialTheme.typography.displayMedium,
                    color = TextPrimary
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassIconButton(
                        onClick = onAiPlaylistClick,
                        modifier = Modifier.testTag("library_ai_playlist_button")
                    ) {
                        Icon(
                            imageVector = SonnetIcons.Gemini,
                            contentDescription = stringResource(R.string.library_ai_playlist),
                            tint = TextPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    LiquidGlassIconButton(
                        onClick = onNewPlaylistClick,
                        modifier = Modifier.testTag("library_new_playlist_button")
                    ) {
                        Icon(
                            imageVector = SonnetIcons.Plus,
                            contentDescription = stringResource(R.string.library_new_playlist),
                            tint = TextPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }

        item(key = "home_filter") {
            LibraryFilterBar(
                query = filterQuery,
                placeholder = stringResource(R.string.library_filter_placeholder),
                onQueryChange = onFilterQueryChange,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 18.dp)
            )
        }

        if (trimmedQuery.isNotEmpty()) {
            inlineFilterResultsItems(
                playlists = filteredPlaylists,
                albums = filteredAlbums,
                artists = filteredArtists,
                songs = filteredSongs,
                currentTrackId = currentTrackId,
                isPlaybackPaused = isPlaybackPaused,
                navController = navController,
                onPlaySong = { track -> onPlaySong(filteredSongs, track) },
                onTrackMoreClick = onTrackMoreClick,
                onEditPlaylist = onEditPlaylist,
                onDeletePlaylist = onDeletePlaylist
            )
        } else {
            item(key = "home_directory") {
                LibraryCategoryDirectory(
                    playlistCount = userPlaylists.size,
                    artistCount = allArtists.size,
                    albumCount = allAlbums.size,
                    songCount = tracks.size,
                    onCategoryClick = onCategoryClick
                )
            }

            if (tracks.isEmpty()) {
                item(key = "home_empty") {
                    LibraryEmptyStateCard(
                        isScanning = isScanningMedia,
                        onScanClick = onScanClick,
                        hasAudioPermission = hasAudioPermission,
                        isPermanentlyDenied = isPermanentlyDenied,
                        onGrantPermissionClick = onGrantPermissionClick
                    )
                }
            }

            if (recentlyAddedItems.isNotEmpty()) {
                recentlyAddedGridItems(
                    items = recentlyAddedItems,
                    navController = navController
                )
            }
        }
    }
}

@Composable
private fun LibraryCategoryDrillDown(
    category: LibraryCategory,
    viewModel: LibraryViewModel,
    currentTrackId: Long?,
    isPlaybackPaused: Boolean,
    filterQuery: String,
    isGridView: Boolean,
    sortOption: LibrarySortOption,
    onBack: () -> Unit,
    onFilterQueryChange: (String) -> Unit,
    onToggleView: () -> Unit,
    onSortChange: (LibrarySortOption) -> Unit,
    onNewPlaylistClick: () -> Unit,
    onPlayAll: (List<Track>) -> Unit,
    onShuffleAll: (List<Track>) -> Unit,
    onPlaySong: (List<Track>, Track) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onEditPlaylist: (Playlist) -> Unit,
    onDeletePlaylist: (Playlist) -> Unit,
    navController: NavController
) {
    var showSortMenu by remember { mutableStateOf(false) }

    val categoryTitle = when (category) {
        LibraryCategory.PLAYLISTS -> stringResource(R.string.library_cat_playlists)
        LibraryCategory.ARTISTS -> stringResource(R.string.library_cat_artists)
        LibraryCategory.ALBUMS -> stringResource(R.string.library_cat_albums)
        LibraryCategory.SONGS -> stringResource(R.string.library_cat_songs)
    }

    val trimmedQuery = filterQuery.trim()

    // Collect, filter, sort, and chunk ONLY the active category to avoid parallel main-thread work.
    val displayPlaylists: List<Playlist> = if (category == LibraryCategory.PLAYLISTS) {
        val allPlaylists by viewModel.allPlaylists.collectAsStateWithLifecycle()
        remember(allPlaylists, trimmedQuery, sortOption) {
            val matching = allPlaylists
                .filter { trimmedQuery.isEmpty() || it.name.contains(trimmedQuery, ignoreCase = true) }
            val (pinned, others) = matching.partition { com.example.domain.model.isAllSongsPlaylist(it) }
            val sortedOthers = when (sortOption) {
                LibrarySortOption.RECENT -> others.sortedByDescending { it.id }
                LibrarySortOption.TITLE, LibrarySortOption.ARTIST -> others.sortedBy { it.name.lowercase() }
            }
            pinned + sortedOthers
        }
    } else {
        emptyList()
    }

    val displayAlbums: List<Album> = if (category == LibraryCategory.ALBUMS) {
        val allAlbums by viewModel.allAlbums.collectAsStateWithLifecycle()
        remember(allAlbums, trimmedQuery, sortOption) {
            val matching = allAlbums.filter {
                trimmedQuery.isEmpty() ||
                    it.title.contains(trimmedQuery, ignoreCase = true) ||
                    it.artist.contains(trimmedQuery, ignoreCase = true)
            }
            val (pinned, others) = matching.partition { com.example.domain.model.isAllSongsAlbumTitle(it.title) }
            val sortedOthers = when (sortOption) {
                LibrarySortOption.RECENT -> others.sortedByDescending { alb ->
                    alb.tracks.maxOfOrNull { it.id } ?: 0L
                }
                LibrarySortOption.TITLE -> others.sortedBy { it.title.lowercase() }
                LibrarySortOption.ARTIST -> others.sortedBy { it.artist.lowercase() }
            }
            pinned + sortedOthers
        }
    } else {
        emptyList()
    }

    val displayArtists: List<Artist> = if (category == LibraryCategory.ARTISTS) {
        val allArtists by viewModel.allArtists.collectAsStateWithLifecycle()
        remember(allArtists, trimmedQuery, sortOption) {
            allArtists
                .filter { trimmedQuery.isEmpty() || it.name.contains(trimmedQuery, ignoreCase = true) }
                .let { list ->
                    when (sortOption) {
                        LibrarySortOption.RECENT -> list.sortedByDescending { art ->
                            art.tracks.maxOfOrNull { it.id } ?: 0L
                        }
                        LibrarySortOption.TITLE, LibrarySortOption.ARTIST -> list.sortedBy { it.name.lowercase() }
                    }
                }
        }
    } else {
        emptyList()
    }

    val displaySongs: List<Track> = if (category == LibraryCategory.SONGS) {
        val tracks by viewModel.tracks.collectAsStateWithLifecycle()
        remember(tracks, trimmedQuery, sortOption) {
            tracks
                .filter {
                    trimmedQuery.isEmpty() ||
                        it.title.contains(trimmedQuery, ignoreCase = true) ||
                        it.artist.contains(trimmedQuery, ignoreCase = true) ||
                        it.album.contains(trimmedQuery, ignoreCase = true)
                }
                .let { list ->
                    when (sortOption) {
                        LibrarySortOption.RECENT -> list.sortedByDescending { it.id }
                        LibrarySortOption.TITLE -> list.sortedBy { it.title.lowercase() }
                        LibrarySortOption.ARTIST -> list.sortedBy { it.artist.lowercase() }
                    }
                }
        }
    } else {
        emptyList()
    }

    val playlistChunks = remember(displayPlaylists, isGridView) {
        if (isGridView && displayPlaylists.isNotEmpty()) displayPlaylists.chunked(2) else emptyList()
    }
    val albumChunks = remember(displayAlbums, isGridView) {
        if (isGridView && displayAlbums.isNotEmpty()) displayAlbums.chunked(2) else emptyList()
    }
    val artistChunks = remember(displayArtists, isGridView) {
        if (isGridView && displayArtists.isNotEmpty()) displayArtists.chunked(2) else emptyList()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .appleTopRubberBandOverscroll(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 164.dp)
    ) {
        item(key = "drilldown_topbar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 11.dp, end = 11.dp, top = 4.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassIconButton(
                    onClick = onBack,
                    visualSize = 38.dp,
                    modifier = Modifier.testTag("library_back_button")
                ) {
                    Icon(
                        imageVector = SonnetIcons.ChevronLeft,
                        contentDescription = stringResource(R.string.library_back),
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = categoryTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )

                Box {
                    LiquidGlassIconButton(
                        onClick = { showSortMenu = true },
                        visualSize = 38.dp,
                        modifier = Modifier.testTag("library_sort_button")
                    ) {
                        Icon(
                            imageVector = SonnetIcons.Sort,
                            contentDescription = stringResource(R.string.library_sort),
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    val availableSorts = if (category == LibraryCategory.ALBUMS || category == LibraryCategory.SONGS) {
                        listOf(
                            LibrarySortOption.RECENT to stringResource(R.string.library_sort_recent),
                            LibrarySortOption.TITLE to stringResource(R.string.library_sort_title),
                            LibrarySortOption.ARTIST to stringResource(R.string.library_sort_artist)
                        )
                    } else {
                        listOf(
                            LibrarySortOption.RECENT to stringResource(R.string.library_sort_recent),
                            LibrarySortOption.TITLE to stringResource(R.string.library_sort_title)
                        )
                    }
                    SonnetFrostedMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                        options = availableSorts.map { (option, label) ->
                            SonnetFrostedMenuOption(
                                label = label,
                                selected = sortOption == option,
                                testTag = "library_sort_option_${option.name.lowercase()}",
                                onClick = {
                                    onSortChange(option)
                                }
                            )
                        }
                    )
                }

                if (category != LibraryCategory.SONGS) {
                    LiquidGlassIconButton(
                        onClick = onToggleView,
                        visualSize = 38.dp,
                        modifier = Modifier.testTag("library_view_toggle_button")
                    ) {
                        AnimatedContent(
                            targetState = isGridView,
                            transitionSpec = { fadeIn(SonnetMotion.stateTween()) togetherWith fadeOut(SonnetMotion.stateTween()) },
                            label = "view_toggle_icon"
                        ) { grid ->
                            Icon(
                                imageVector = if (grid) SonnetIcons.List else SonnetIcons.Grid,
                                contentDescription = stringResource(R.string.library_toggle_view),
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (category == LibraryCategory.PLAYLISTS) {
                    LiquidGlassIconButton(
                        onClick = onNewPlaylistClick,
                        visualSize = 38.dp,
                        modifier = Modifier.testTag("library_drilldown_new_playlist_button")
                    ) {
                        Icon(
                            imageVector = SonnetIcons.Plus,
                            contentDescription = stringResource(R.string.library_new_playlist),
                            tint = TintBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        item(key = "drilldown_filter") {
            LibraryFilterBar(
                query = filterQuery,
                placeholder = stringResource(R.string.library_filter_category_placeholder, categoryTitle.lowercase()),
                onQueryChange = onFilterQueryChange,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 14.dp)
            )
        }

        when (category) {
            LibraryCategory.PLAYLISTS -> {
                if (displayPlaylists.isEmpty()) {
                    item(key = "pl_empty") {
                        if (trimmedQuery.isNotEmpty()) {
                            LibraryMessagePlaceholder(
                                title = stringResource(R.string.library_no_filter_results),
                                subtitle = stringResource(R.string.library_no_filter_results_body)
                            )
                        } else {
                            LibraryMessagePlaceholder(
                                title = stringResource(R.string.library_no_playlists_title),
                                subtitle = stringResource(R.string.library_no_playlists_body)
                            )
                        }
                    }
                } else if (isGridView) {
                    itemsIndexed(
                        playlistChunks,
                        key = { _, it -> "pl_grid_${it.first().id}_${it.last().id}" },
                        contentType = { _, _ -> "playlist_grid_row" }
                    ) { rowIndex, chunk ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredEntrance(rowIndex)
                                .padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            for (playlist in chunk) {
                                PlaylistGridTile(
                                    playlist = playlist,
                                    onClick = {
                                        navController.navigate(
                                            "playlist/${playlist.id}?name=${Uri.encode(playlist.name)}"
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (chunk.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                } else {
                    itemsIndexed(
                        displayPlaylists,
                        key = { _, it -> "pl_list_${it.id}" },
                        contentType = { _, _ -> "playlist_list_row" }
                    ) { index, playlist ->
                        PlaylistListRow(
                            playlist = playlist,
                            onClick = {
                                navController.navigate(
                                    "playlist/${playlist.id}?name=${Uri.encode(playlist.name)}"
                                )
                            },
                            onEditClick = { onEditPlaylist(playlist) },
                            onDeleteClick = { onDeletePlaylist(playlist) },
                            modifier = Modifier.staggeredEntrance(index)
                        )
                    }
                }
            }

            LibraryCategory.ALBUMS -> {
                if (displayAlbums.isEmpty()) {
                    item(key = "alb_empty") {
                        LibraryMessagePlaceholder(
                            title = if (trimmedQuery.isNotEmpty()) {
                                stringResource(R.string.library_no_filter_results)
                            } else {
                                stringResource(R.string.library_no_albums)
                            }
                        )
                    }
                } else if (isGridView) {
                    itemsIndexed(
                        albumChunks,
                        key = { _, it -> "alb_grid_${it.first().title}_${it.first().tracks.firstOrNull()?.id}" },
                        contentType = { _, _ -> "album_grid_row" }
                    ) { rowIndex, chunk ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredEntrance(rowIndex)
                                .padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            for (album in chunk) {
                                AlbumGridTile(
                                    album = album,
                                    onClick = {
                                        navController.navigate("album/${Uri.encode(album.title)}")
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (chunk.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                } else {
                    itemsIndexed(
                        displayAlbums,
                        key = { _, it -> "alb_list_${it.title}_${it.tracks.firstOrNull()?.id}" },
                        contentType = { _, _ -> "album_list_row" }
                    ) { index, album ->
                        AlbumListRow(
                            album = album,
                            onClick = { navController.navigate("album/${Uri.encode(album.title)}") },
                            modifier = Modifier.staggeredEntrance(index)
                        )
                    }
                }
            }

            LibraryCategory.ARTISTS -> {
                if (displayArtists.isEmpty()) {
                    item(key = "art_empty") {
                        LibraryMessagePlaceholder(
                            title = if (trimmedQuery.isNotEmpty()) {
                                stringResource(R.string.library_no_filter_results)
                            } else {
                                stringResource(R.string.library_no_artists)
                            }
                        )
                    }
                } else if (isGridView) {
                    itemsIndexed(
                        artistChunks,
                        key = { _, it -> "art_grid_${it.first().name}_${it.first().tracks.firstOrNull()?.id}" },
                        contentType = { _, _ -> "artist_grid_row" }
                    ) { rowIndex, chunk ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredEntrance(rowIndex)
                                .padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            for (artist in chunk) {
                                ArtistGridTile(
                                    artist = artist,
                                    onClick = {
                                        navController.navigate("artist/${Uri.encode(artist.name)}")
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (chunk.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                } else {
                    itemsIndexed(
                        displayArtists,
                        key = { _, it -> "art_list_${it.name}_${it.tracks.firstOrNull()?.id}" },
                        contentType = { _, _ -> "artist_list_row" }
                    ) { index, artist ->
                        ArtistListRow(
                            artist = artist,
                            onClick = { navController.navigate("artist/${Uri.encode(artist.name)}") },
                            modifier = Modifier.staggeredEntrance(index)
                        )
                    }
                }
            }

            LibraryCategory.SONGS -> {
                if (displaySongs.isNotEmpty()) {
                    item(key = "songs_actions") {
                        SongsActionBar(
                            onPlayAll = { onPlayAll(displaySongs) },
                            onShuffleAll = { onShuffleAll(displaySongs) }
                        )
                    }
                    itemsIndexed(
                        displaySongs,
                        key = { _, it -> "song_${it.id}" },
                        contentType = { _, _ -> "track_row" }
                    ) { index, track ->
                        TrackItem(
                            track = track,
                            isPlaying = currentTrackId == track.id,
                            isPlaybackPaused = isPlaybackPaused,
                            onClick = { onPlaySong(displaySongs, track) },
                            onMoreClick = { onTrackMoreClick(track) },
                            modifier = Modifier.staggeredEntrance(index)
                        )
                    }
                } else {
                    item(key = "songs_empty") {
                        LibraryMessagePlaceholder(
                            title = if (trimmedQuery.isNotEmpty()) {
                                stringResource(R.string.library_no_filter_results)
                            } else {
                                stringResource(R.string.library_no_songs)
                            }
                        )
                    }
                }
            }
        }
    }
}
