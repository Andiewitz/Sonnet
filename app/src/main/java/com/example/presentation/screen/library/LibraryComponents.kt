package com.example.presentation.screen.library

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.R
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.Playlist
import com.example.domain.model.Track
import com.example.presentation.component.AlbumArt
import com.example.presentation.component.PlaylistArtwork
import com.example.presentation.component.SonnetFrostedMenu
import com.example.presentation.component.SonnetFrostedMenuOption
import com.example.presentation.component.TrackItem
import com.example.presentation.theme.BgPrimary
import com.example.presentation.theme.GlassBg
import com.example.presentation.theme.LocalMotionSettings
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.MonoTextStyle
import com.example.presentation.theme.PillShape
import com.example.presentation.theme.Radius2
import com.example.presentation.theme.Radius3
import com.example.presentation.theme.Radius4
import com.example.presentation.theme.SeparatorColor
import com.example.presentation.theme.SonnetHapticType
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.SonnetMotion
import com.example.presentation.theme.Surface1
import com.example.presentation.theme.Surface2
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TextTertiary
import com.example.presentation.theme.TintBlue
import com.example.presentation.theme.TintSolid
import com.example.presentation.theme.OnTintSolid
import com.example.presentation.theme.animatedFocusBorder
import com.example.presentation.theme.sonnetClickable
import com.example.presentation.theme.sonnetPressScale
import com.example.presentation.theme.staggeredEntrance

@Composable
internal fun LibraryFilterBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    var isFocused by remember { mutableStateOf(false) }

    val searchIconTint by animateColorAsState(
        targetValue = if (isFocused) TintBlue else TextSecondary,
        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
        label = "lib_filter_icon_tint"
    )
    val searchIconScale by animateFloatAsState(
        targetValue = if (!reducedMotion && isFocused) 1.08f else 1f,
        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.iconPopSpring(),
        label = "lib_filter_icon_scale"
    )

    TextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = placeholder,
                color = TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
                visible = query.isNotEmpty(),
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
                        onQueryChange("")
                    },
                    interactionSource = clearInteraction,
                    modifier = Modifier
                        .sonnetPressScale(clearInteraction, scaleDown = 0.88f)
                        .testTag("library_filter_clear")
                ) {
                    Icon(
                        imageVector = SonnetIcons.Close,
                        contentDescription = stringResource(R.string.library_clear_filter),
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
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
        shape = PillShape,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .onFocusChanged { isFocused = it.isFocused }
            .animatedFocusBorder(isFocused = isFocused, shape = PillShape)
            .testTag("library_filter_input")
    )
}

@Composable
internal fun LibraryCategoryDirectory(
    playlistCount: Int,
    artistCount: Int,
    albumCount: Int,
    songCount: Int,
    onCategoryClick: (LibraryCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    // Neutral monochrome section icons per Apple Music iOS 27.2 rebrand (Section 1)
    Surface(
        shape = RoundedCornerShape(Radius4),
        color = Surface1,
        border = BorderStroke(1.dp, SeparatorColor),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LibraryCategoryRow(
                icon = SonnetIcons.Queue,
                label = stringResource(R.string.library_cat_playlists),
                count = playlistCount,
                onClick = { onCategoryClick(LibraryCategory.PLAYLISTS) },
                modifier = Modifier.testTag("library_category_playlists")
            )
            DirectoryDivider()
            LibraryCategoryRow(
                icon = SonnetIcons.Person,
                label = stringResource(R.string.library_cat_artists),
                count = artistCount,
                onClick = { onCategoryClick(LibraryCategory.ARTISTS) },
                modifier = Modifier.testTag("library_category_artists")
            )
            DirectoryDivider()
            LibraryCategoryRow(
                icon = SonnetIcons.Album,
                label = stringResource(R.string.library_cat_albums),
                count = albumCount,
                onClick = { onCategoryClick(LibraryCategory.ALBUMS) },
                modifier = Modifier.testTag("library_category_albums")
            )
            DirectoryDivider()
            LibraryCategoryRow(
                icon = SonnetIcons.MusicNote,
                label = stringResource(R.string.library_cat_songs),
                count = songCount,
                onClick = { onCategoryClick(LibraryCategory.SONGS) },
                modifier = Modifier.testTag("library_category_songs")
            )
        }
    }
}

@Composable
private fun DirectoryDivider() {
    HorizontalDivider(
        color = SeparatorColor,
        thickness = 0.5.dp,
        modifier = Modifier.padding(start = 54.dp, end = 16.dp)
    )
}

@Composable
private fun LibraryCategoryRow(
    icon: ImageVector,
    label: String,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .sonnetClickable(
                scaleDown = 0.98f,
                hapticType = SonnetHapticType.TAP,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = TextPrimary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = count.toString(),
            style = MonoTextStyle,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = SonnetIcons.ChevronRight,
            contentDescription = null,
            tint = TextTertiary,
            modifier = Modifier.size(18.dp)
        )
    }
}

internal fun LazyListScope.recentlyAddedGridItems(
    items: List<RecentlyAddedItem>,
    navController: NavController
) {
    item(key = "recently_added_header") {
        Text(
            text = stringResource(R.string.library_recently_added),
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 12.dp)
        )
    }

    val chunks = items.chunked(2)
    itemsIndexed(
        items = chunks,
        key = { _, chunk -> "recent_row_${chunk.first().stableKey}_${chunk.last().stableKey}" }
    ) { rowIndex, chunk ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .staggeredEntrance(rowIndex)
                .padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            for (recent in chunk) {
                RecentlyAddedTile(
                    item = recent,
                    onClick = {
                        when (recent) {
                            is RecentlyAddedItem.AlbumItem -> {
                                navController.navigate("album/${Uri.encode(recent.album.title)}")
                            }
                            is RecentlyAddedItem.PlaylistItem -> {
                                navController.navigate(
                                    "playlist/${recent.playlist.id}?name=${Uri.encode(recent.playlist.name)}"
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            if (chunk.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RecentlyAddedTile(
    item: RecentlyAddedItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .sonnetClickable(
                scaleDown = 0.97f,
                hapticType = SonnetHapticType.TAP,
                role = Role.Button,
                onClick = onClick
            )
            .clip(RoundedCornerShape(Radius3))
    ) {
        when (item) {
            is RecentlyAddedItem.AlbumItem -> {
                AlbumArt(
                    uri = item.album.artworkUri,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(Radius3))
                        .border(1.dp, SeparatorColor, RoundedCornerShape(Radius3))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = item.album.title,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.album.artist,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            is RecentlyAddedItem.PlaylistItem -> {
                PlaylistArtwork(
                    artworkUris = item.playlist.artworkUris,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(Radius3))
                        .border(1.dp, SeparatorColor, RoundedCornerShape(Radius3))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = item.playlist.name,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${stringResource(R.string.library_playlist_badge)} • ${trackCountText(item.playlist.trackCount)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun LibraryEmptyStateCard(
    isScanning: Boolean,
    onScanClick: () -> Unit,
    modifier: Modifier = Modifier,
    hasAudioPermission: Boolean = true,
    isPermanentlyDenied: Boolean = false,
    onGrantPermissionClick: () -> Unit = {}
) {
    val haptics = LocalSonnetHaptics.current
    val scanInteraction = remember { MutableInteractionSource() }

    Surface(
        shape = RoundedCornerShape(Radius4),
        color = Surface1,
        border = BorderStroke(1.dp, SeparatorColor),
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = SonnetIcons.MusicLibrary,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(
                    if (hasAudioPermission) R.string.library_empty_title else R.string.home_permission_title
                ),
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(
                    if (hasAudioPermission) R.string.library_empty_body else R.string.home_permission_subtitle
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))
            if (!hasAudioPermission) {
                Button(
                    onClick = {
                        haptics.tap()
                        onGrantPermissionClick()
                    },
                    interactionSource = scanInteraction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TintSolid,
                        contentColor = OnTintSolid
                    ),
                    shape = PillShape,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .sonnetPressScale(scanInteraction, scaleDown = 0.96f)
                        .testTag("library_grant_permission_button")
                ) {
                    Text(
                        text = stringResource(
                            if (isPermanentlyDenied) {
                                R.string.home_permission_settings_button
                            } else {
                                R.string.home_permission_button
                            }
                        ),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            } else {
                Button(
                    onClick = {
                        haptics.tap()
                        onScanClick()
                    },
                    enabled = !isScanning,
                    interactionSource = scanInteraction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Surface2,
                        contentColor = TextPrimary
                    ),
                    shape = PillShape,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .sonnetPressScale(scanInteraction, scaleDown = 0.96f, enabled = !isScanning)
                        .testTag("library_scan_button")
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.library_scanning),
                            style = MaterialTheme.typography.titleMedium
                        )
                    } else {
                        Icon(
                            imageVector = SonnetIcons.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.library_scan_button),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun LibraryMessagePlaceholder(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

internal fun LazyListScope.inlineFilterResultsItems(
    playlists: List<Playlist>,
    albums: List<Album>,
    artists: List<Artist>,
    songs: List<Track>,
    currentTrackId: Long?,
    isPlaybackPaused: Boolean,
    navController: NavController,
    onPlaySong: (Track) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onEditPlaylist: ((Playlist) -> Unit)? = null,
    onDeletePlaylist: ((Playlist) -> Unit)? = null
) {
    if (playlists.isEmpty() && albums.isEmpty() && artists.isEmpty() && songs.isEmpty()) {
        item(key = "filter_no_results") {
            LibraryMessagePlaceholder(
                title = stringResource(R.string.library_no_filter_results),
                subtitle = stringResource(R.string.library_no_filter_results_body)
            )
        }
        return
    }

    if (playlists.isNotEmpty()) {
        item(key = "filter_hdr_playlists") {
            FilterGroupHeader(title = stringResource(R.string.library_cat_playlists))
        }
        items(playlists, key = { "flt_pl_${it.id}" }) { playlist ->
            PlaylistListRow(
                playlist = playlist,
                onClick = {
                    navController.navigate("playlist/${playlist.id}?name=${Uri.encode(playlist.name)}")
                },
                onEditClick = if (playlist.id > 0L && onEditPlaylist != null) {
                    { onEditPlaylist(playlist) }
                } else null,
                onDeleteClick = if (playlist.id > 0L && onDeletePlaylist != null) {
                    { onDeletePlaylist(playlist) }
                } else null
            )
        }
    }

    if (albums.isNotEmpty()) {
        item(key = "filter_hdr_albums") {
            FilterGroupHeader(title = stringResource(R.string.library_cat_albums))
        }
        items(albums, key = { "flt_alb_${it.title}_${it.tracks.firstOrNull()?.id}" }) { album ->
            AlbumListRow(
                album = album,
                onClick = { navController.navigate("album/${Uri.encode(album.title)}") }
            )
        }
    }

    if (artists.isNotEmpty()) {
        item(key = "filter_hdr_artists") {
            FilterGroupHeader(title = stringResource(R.string.library_cat_artists))
        }
        items(artists, key = { "flt_art_${it.name}_${it.tracks.firstOrNull()?.id}" }) { artist ->
            ArtistListRow(
                artist = artist,
                onClick = { navController.navigate("artist/${Uri.encode(artist.name)}") }
            )
        }
    }

    if (songs.isNotEmpty()) {
        item(key = "filter_hdr_songs") {
            FilterGroupHeader(title = stringResource(R.string.library_cat_songs))
        }
        items(songs, key = { "flt_trk_${it.id}" }) { track ->
            TrackItem(
                track = track,
                isPlaying = currentTrackId == track.id,
                isPlaybackPaused = isPlaybackPaused,
                onClick = { onPlaySong(track) },
                onMoreClick = { onTrackMoreClick(track) }
            )
        }
    }
}

@Composable
private fun FilterGroupHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = TextPrimary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp)
    )
}

@Composable
internal fun SongsActionBar(
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalSonnetHaptics.current
    val playInteraction = remember { MutableInteractionSource() }
    val shuffleInteraction = remember { MutableInteractionSource() }

    // Section 10 Buttons: Primary monochrome & Secondary 50dp capsules with crisp press flex
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = {
                haptics.tap()
                onPlayAll()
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
                .testTag("library_songs_play_all")
        ) {
            Icon(
                imageVector = SonnetIcons.PlayFilled,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.library_play_all),
                style = MaterialTheme.typography.titleMedium
            )
        }

        Button(
            onClick = {
                haptics.tap()
                onShuffleAll()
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
                .testTag("library_songs_shuffle_all")
        ) {
            Icon(
                imageVector = SonnetIcons.Shuffle,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.library_shuffle_all),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
internal fun PlaylistListRow(
    playlist: Playlist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onEditClick: (() -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null
) {
    val hasMenu = playlist.id > 0L && (onEditClick != null || onDeleteClick != null)
    var showMenu by remember { mutableStateOf(false) }
    val haptics = LocalSonnetHaptics.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .sonnetClickable(
                scaleDown = 0.98f,
                hapticType = SonnetHapticType.TAP,
                role = Role.Button,
                onClick = onClick
            )
            .padding(start = 16.dp, end = if (hasMenu) 4.dp else 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlaylistArtwork(
            artworkUris = playlist.artworkUris,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(Radius2))
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = trackCountText(playlist.trackCount),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
        if (hasMenu) {
            Box {
                val moreInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = {
                        haptics.tap()
                        showMenu = true
                    },
                    interactionSource = moreInteraction,
                    modifier = Modifier
                        .size(48.dp)
                        .sonnetPressScale(moreInteraction, scaleDown = 0.88f)
                        .testTag("library_playlist_more_${playlist.id}")
                ) {
                    Icon(
                        imageVector = SonnetIcons.Ellipsis,
                        contentDescription = stringResource(R.string.playlist_more_options_cd),
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                val options = buildList {
                    if (onEditClick != null) {
                        add(
                            SonnetFrostedMenuOption(
                                label = stringResource(R.string.playlist_action_edit),
                                leadingIcon = SonnetIcons.NoteEdit,
                                testTag = "library_playlist_menu_edit_${playlist.id}",
                                onClick = onEditClick
                            )
                        )
                    }
                    if (onDeleteClick != null) {
                        add(
                            SonnetFrostedMenuOption(
                                label = stringResource(R.string.playlist_action_delete),
                                leadingIcon = SonnetIcons.Trash,
                                isDestructive = true,
                                testTag = "library_playlist_menu_delete_${playlist.id}",
                                onClick = onDeleteClick
                            )
                        )
                    }
                }
                SonnetFrostedMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    options = options
                )
            }
        } else {
            Icon(
                imageVector = SonnetIcons.ChevronRight,
                contentDescription = null,
                tint = TextTertiary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun PlaylistGridTile(
    playlist: Playlist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .sonnetClickable(
                scaleDown = 0.97f,
                hapticType = SonnetHapticType.TAP,
                role = Role.Button,
                onClick = onClick
            )
            .clip(RoundedCornerShape(Radius3))
    ) {
        PlaylistArtwork(
            artworkUris = playlist.artworkUris,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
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
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = trackCountText(playlist.trackCount),
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
internal fun AlbumListRow(
    album: Album,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .sonnetClickable(
                scaleDown = 0.98f,
                hapticType = SonnetHapticType.TAP,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArt(
            uri = album.artworkUri,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(Radius2))
        )
        Spacer(modifier = Modifier.width(12.dp))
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
                text = "${album.artist} • ${trackCountText(album.trackCount)}",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = SonnetIcons.ChevronRight,
            contentDescription = null,
            tint = TextTertiary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun AlbumGridTile(
    album: Album,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .sonnetClickable(
                scaleDown = 0.97f,
                hapticType = SonnetHapticType.TAP,
                role = Role.Button,
                onClick = onClick
            )
            .clip(RoundedCornerShape(Radius3))
    ) {
        AlbumArt(
            uri = album.artworkUri,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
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
    }
}

@Composable
internal fun ArtistListRow(
    artist: Artist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .sonnetClickable(
                scaleDown = 0.98f,
                hapticType = SonnetHapticType.TAP,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Surface2),
            contentAlignment = Alignment.Center
        ) {
            if (artist.artworkUri != null) {
                AlbumArt(
                    uri = artist.artworkUri,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = SonnetIcons.Person,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = artist.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${albumCountText(artist.albumCount)} • ${trackCountText(artist.trackCount)}",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = SonnetIcons.ChevronRight,
            contentDescription = null,
            tint = TextTertiary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun ArtistGridTile(
    artist: Artist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .sonnetClickable(
                scaleDown = 0.97f,
                hapticType = SonnetHapticType.TAP,
                role = Role.Button,
                onClick = onClick
            )
            .clip(RoundedCornerShape(Radius3)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(Surface2)
                .border(1.dp, SeparatorColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (artist.artworkUri != null) {
                AlbumArt(
                    uri = artist.artworkUri,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = SonnetIcons.Person,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(48.dp)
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
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = albumCountText(artist.albumCount),
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

internal fun trackCountText(count: Int): String =
    if (count == 1) "1 song" else "$count songs"

internal fun albumCountText(count: Int): String =
    if (count == 1) "1 album" else "$count albums"
