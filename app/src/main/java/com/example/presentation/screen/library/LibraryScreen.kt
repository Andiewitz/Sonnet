package com.example.presentation.screen.library

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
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
import com.example.presentation.component.TrackItem
import com.example.presentation.theme.BgPrimary
import com.example.presentation.theme.LocalMotionSettings
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.PillShape
import com.example.presentation.theme.Radius3
import com.example.presentation.theme.Radius4
import com.example.presentation.theme.SeparatorColor
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.SonnetMotion
import com.example.presentation.theme.Surface1
import com.example.presentation.theme.Surface2
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TextTertiary
import com.example.presentation.theme.TintBlue
import com.example.presentation.theme.TintSolid
import com.example.presentation.theme.sonnetPressScale
import com.example.presentation.theme.staggeredEntrance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LibraryScreen(
    onTrackClick: (Long) -> Unit,
    navController: NavController
) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as SonnetApplication).container
    val viewModel: LibraryViewModel = viewModel(
        factory = LibraryViewModel.provideFactory(
            appContainer.getAllTracksUseCase,
            appContainer.getPlaylistsUseCase,
            appContainer.createPlaylistUseCase,
            appContainer.audioPlayer
        )
    )

    var activeCategory by rememberSaveable { mutableStateOf<LibraryCategory?>(null) }
    var filterQuery by rememberSaveable { mutableStateOf("") }
    var isGridView by rememberSaveable { mutableStateOf(false) }
    var sortOption by rememberSaveable { mutableStateOf(LibrarySortOption.RECENT) }
    var showAddDialog by remember { mutableStateOf(false) }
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

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            coroutineScope.launch {
                withContext(Dispatchers.IO) {
                    appContainer.trackRepository.scanDeviceForTracks()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
            appContainer.trackRepository.scanDeviceForTracks()
        } else {
            launcher.launch(permission)
        }
    }

    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val userPlaylists by viewModel.userPlaylists.collectAsStateWithLifecycle()
    val allAlbums by viewModel.allAlbums.collectAsStateWithLifecycle()
    val allArtists by viewModel.allArtists.collectAsStateWithLifecycle()
    val recentlyAddedItems by viewModel.recentlyAddedItems.collectAsStateWithLifecycle()
    val currentTrack by viewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaybackPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()

    val triggerManualScan: () -> Unit = {
        if (!isScanningMedia) {
            coroutineScope.launch {
                isScanningMedia = true
                try {
                    withContext(Dispatchers.IO) {
                        appContainer.trackRepository.scanDeviceForTracks()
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
                        (slideInHorizontally(tween(220, easing = decelerateEasing)) { it / 4 } +
                            fadeIn(tween(180)))
                            .togetherWith(
                                slideOutHorizontally(tween(180)) { -it / 8 } + fadeOut(tween(140))
                            )
                    } else if (targetState == null && initialState != null) {
                        (slideInHorizontally(tween(220, easing = decelerateEasing)) { -it / 8 } +
                            fadeIn(tween(180)))
                            .togetherWith(
                                slideOutHorizontally(tween(180)) { it / 4 } + fadeOut(tween(140))
                            )
                    } else {
                        fadeIn(tween(180)).togetherWith(fadeOut(tween(140)))
                    }
                },
                label = "library_navigation"
            ) { category ->
                if (category == null) {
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
                        onFilterQueryChange = { filterQuery = it },
                        onNewPlaylistClick = { showAddDialog = true },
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
                        onPlaySong = { list, track ->
                            viewModel.playTrackFromList(list, track)
                            onTrackClick(track.id)
                        },
                        onTrackMoreClick = { track -> trackToAdd = track },
                        navController = navController
                    )
                } else {
                    LibraryCategoryDrillDown(
                        category = category,
                        tracks = tracks,
                        userPlaylists = userPlaylists,
                        allAlbums = allAlbums,
                        allArtists = allArtists,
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
                        onTrackMoreClick = { track -> trackToAdd = track },
                        navController = navController
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        CreatePlaylistDialog(
            onDismiss = { showAddDialog = false },
            onCreate = { name ->
                viewModel.createPlaylist(name)
                showAddDialog = false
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
    onFilterQueryChange: (String) -> Unit,
    onNewPlaylistClick: () -> Unit,
    onCategoryClick: (LibraryCategory) -> Unit,
    onScanClick: () -> Unit,
    onPlaySong: (List<Track>, Track) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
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
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 24.dp, bottom = 164.dp)
    ) {
        item(key = "home_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.library_title),
                    style = MaterialTheme.typography.displayMedium,
                    color = TextPrimary
                )

                val newPlaylistInteraction = remember { MutableInteractionSource() }
                val haptics = LocalSonnetHaptics.current
                IconButton(
                    onClick = {
                        haptics.tap()
                        onNewPlaylistClick()
                    },
                    interactionSource = newPlaylistInteraction,
                    modifier = Modifier
                        .size(48.dp)
                        .padding(4.dp)
                        .sonnetPressScale(newPlaylistInteraction, scaleDown = 0.90f)
                        .background(Surface2, CircleShape)
                        .testTag("library_new_playlist_button")
                ) {
                    Icon(
                        imageVector = SonnetIcons.Plus,
                        contentDescription = stringResource(R.string.library_new_playlist),
                        tint = TintBlue,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        item(key = "home_filter") {
            LibraryFilterBar(
                query = filterQuery,
                placeholder = stringResource(R.string.library_filter_placeholder),
                onQueryChange = onFilterQueryChange,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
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
                onTrackMoreClick = onTrackMoreClick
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
                        onScanClick = onScanClick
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
    tracks: List<Track>,
    userPlaylists: List<Playlist>,
    allAlbums: List<Album>,
    allArtists: List<Artist>,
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

    val displayPlaylists = remember(userPlaylists, trimmedQuery, sortOption) {
        userPlaylists
            .filter { trimmedQuery.isEmpty() || it.name.contains(trimmedQuery, ignoreCase = true) }
            .let { list ->
                when (sortOption) {
                    LibrarySortOption.RECENT -> list.sortedByDescending { it.id }
                    LibrarySortOption.TITLE, LibrarySortOption.ARTIST -> list.sortedBy { it.name.lowercase() }
                }
            }
    }

    val displayAlbums = remember(allAlbums, trimmedQuery, sortOption) {
        allAlbums
            .filter {
                trimmedQuery.isEmpty() ||
                    it.title.contains(trimmedQuery, ignoreCase = true) ||
                    it.artist.contains(trimmedQuery, ignoreCase = true)
            }
            .let { list ->
                when (sortOption) {
                    LibrarySortOption.RECENT -> list.sortedByDescending { alb ->
                        alb.tracks.maxOfOrNull { it.id } ?: 0L
                    }
                    LibrarySortOption.TITLE -> list.sortedBy { it.title.lowercase() }
                    LibrarySortOption.ARTIST -> list.sortedBy { it.artist.lowercase() }
                }
            }
    }

    val displayArtists = remember(allArtists, trimmedQuery, sortOption) {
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

    val displaySongs = remember(tracks, trimmedQuery, sortOption) {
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 164.dp)
    ) {
        item(key = "drilldown_topbar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val haptics = LocalSonnetHaptics.current
                val backInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = {
                        haptics.tap()
                        onBack()
                    },
                    interactionSource = backInteraction,
                    modifier = Modifier
                        .size(48.dp)
                        .sonnetPressScale(backInteraction, scaleDown = 0.88f)
                        .testTag("library_back_button")
                ) {
                    Icon(
                        imageVector = SonnetIcons.ChevronLeft,
                        contentDescription = stringResource(R.string.library_back),
                        tint = TintBlue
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
                        .padding(horizontal = 4.dp)
                )

                Box {
                    val sortInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            haptics.tap()
                            showSortMenu = true
                        },
                        interactionSource = sortInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .sonnetPressScale(sortInteraction, scaleDown = 0.88f)
                            .testTag("library_sort_button")
                    ) {
                        Icon(
                            imageVector = SonnetIcons.Sort,
                            contentDescription = stringResource(R.string.library_sort),
                            tint = TintBlue
                        )
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                        containerColor = Surface2
                    ) {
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
                        availableSorts.forEach { (option, label) ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = label,
                                        color = if (sortOption == option) TintBlue else TextPrimary,
                                        fontWeight = if (sortOption == option) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                trailingIcon = {
                                    if (sortOption == option) {
                                        Icon(
                                            imageVector = SonnetIcons.Check,
                                            contentDescription = null,
                                            tint = TintBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                },
                                onClick = {
                                    haptics.tap()
                                    onSortChange(option)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }

                if (category != LibraryCategory.SONGS) {
                    val viewToggleInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            haptics.tap()
                            onToggleView()
                        },
                        interactionSource = viewToggleInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .sonnetPressScale(viewToggleInteraction, scaleDown = 0.88f)
                            .testTag("library_view_toggle_button")
                    ) {
                        AnimatedContent(
                            targetState = isGridView,
                            transitionSpec = { fadeIn(SonnetMotion.stateTween()) togetherWith fadeOut(SonnetMotion.stateTween()) },
                            label = "view_toggle_icon"
                        ) { grid ->
                            Icon(
                                imageVector = if (grid) SonnetIcons.List else SonnetIcons.Grid,
                                contentDescription = stringResource(R.string.library_toggle_view),
                                tint = TintBlue
                            )
                        }
                    }
                }

                if (category == LibraryCategory.PLAYLISTS) {
                    val addInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            haptics.tap()
                            onNewPlaylistClick()
                        },
                        interactionSource = addInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .sonnetPressScale(addInteraction, scaleDown = 0.88f)
                            .testTag("library_drilldown_new_playlist_button")
                    ) {
                        Icon(
                            imageVector = SonnetIcons.Plus,
                            contentDescription = stringResource(R.string.library_new_playlist),
                            tint = TintBlue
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
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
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
                    val chunks = displayPlaylists.chunked(2)
                    itemsIndexed(chunks, key = { _, it -> "pl_grid_${it.first().id}_${it.last().id}" }) { rowIndex, chunk ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredEntrance(rowIndex)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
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
                    itemsIndexed(displayPlaylists, key = { _, it -> "pl_list_${it.id}" }) { index, playlist ->
                        PlaylistListRow(
                            playlist = playlist,
                            onClick = {
                                navController.navigate(
                                    "playlist/${playlist.id}?name=${Uri.encode(playlist.name)}"
                                )
                            },
                            modifier = Modifier
                                .animateItem()
                                .staggeredEntrance(index)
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
                    val chunks = displayAlbums.chunked(2)
                    itemsIndexed(chunks, key = { _, it -> "alb_grid_${it.first().title}_${it.first().tracks.firstOrNull()?.id}" }) { rowIndex, chunk ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredEntrance(rowIndex)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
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
                    itemsIndexed(displayAlbums, key = { _, it -> "alb_list_${it.title}_${it.tracks.firstOrNull()?.id}" }) { index, album ->
                        AlbumListRow(
                            album = album,
                            onClick = { navController.navigate("album/${Uri.encode(album.title)}") },
                            modifier = Modifier
                                .animateItem()
                                .staggeredEntrance(index)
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
                    val chunks = displayArtists.chunked(2)
                    itemsIndexed(chunks, key = { _, it -> "art_grid_${it.first().name}_${it.first().tracks.firstOrNull()?.id}" }) { rowIndex, chunk ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredEntrance(rowIndex)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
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
                    itemsIndexed(displayArtists, key = { _, it -> "art_list_${it.name}_${it.tracks.firstOrNull()?.id}" }) { index, artist ->
                        ArtistListRow(
                            artist = artist,
                            onClick = { navController.navigate("artist/${Uri.encode(artist.name)}") },
                            modifier = Modifier
                                .animateItem()
                                .staggeredEntrance(index)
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
                    itemsIndexed(displaySongs, key = { _, it -> "song_${it.id}" }) { index, track ->
                        TrackItem(
                            track = track,
                            isPlaying = currentTrackId == track.id,
                            isPlaybackPaused = isPlaybackPaused,
                            onClick = { onPlaySong(displaySongs, track) },
                            onMoreClick = { onTrackMoreClick(track) },
                            modifier = Modifier
                                .animateItem()
                                .staggeredEntrance(index)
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

@Composable
private fun CreatePlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var playlistName by remember { mutableStateOf("") }
    val trimmed = playlistName.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface1,
        shape = RoundedCornerShape(Radius4),
        title = {
            Text(
                text = stringResource(R.string.library_create_playlist_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        },
        text = {
            OutlinedTextField(
                value = playlistName,
                onValueChange = { playlistName = it },
                label = {
                    Text(
                        text = stringResource(R.string.library_create_playlist_label),
                        color = TextSecondary
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (trimmed.isNotEmpty()) onCreate(trimmed)
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = TintBlue,
                    unfocusedBorderColor = SeparatorColor,
                    focusedLabelColor = TintBlue,
                    unfocusedLabelColor = TextSecondary,
                    cursorColor = TintBlue,
                    focusedContainerColor = Surface2,
                    unfocusedContainerColor = Surface2
                ),
                shape = RoundedCornerShape(Radius3),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_create_playlist_input")
            )
        },
        confirmButton = {
            val haptics = LocalSonnetHaptics.current
            Button(
                onClick = {
                    if (trimmed.isNotEmpty()) {
                        haptics.confirm()
                        onCreate(trimmed)
                    }
                },
                enabled = trimmed.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TintSolid,
                    contentColor = Color.White,
                    disabledContainerColor = Surface2,
                    disabledContentColor = TextTertiary
                ),
                shape = PillShape,
                modifier = Modifier.testTag("library_create_playlist_confirm")
            ) {
                Text(
                    text = stringResource(R.string.library_create_button),
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("library_create_playlist_cancel")
            ) {
                Text(
                    text = stringResource(R.string.library_cancel_button),
                    color = TintBlue
                )
            }
        }
    )
}
