package com.example.presentation.component

import android.content.Context
import android.content.Intent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.SonnetApplication
import com.example.domain.model.Track
import com.example.presentation.theme.LocalMotionSettings
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.Radius2
import com.example.presentation.theme.Radius4
import com.example.presentation.theme.SeparatorColor
import com.example.presentation.theme.SonnetHapticType
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.SonnetMotion
import com.example.presentation.theme.Surface2
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TextTertiary
import com.example.presentation.theme.TintSolid
import com.example.presentation.theme.sonnetClickable
import com.example.presentation.theme.sonnetPressScale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TrackActionSheet(
    track: Track,
    onDismiss: () -> Unit,
    onAddToPlaylist: () -> Unit,
    showQueueActions: Boolean = true,
    onGoToAlbum: ((String) -> Unit)? = null,
    onGoToArtist: ((String) -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as SonnetApplication).container
    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    val coroutineScope = rememberCoroutineScope()

    val favoriteTrackIds by appContainer.userPreferencesDataStore.favoriteTrackIds
        .collectAsStateWithLifecycle(initialValue = emptySet())
    val isFavorite = favoriteTrackIds.contains(track.id)

    var pendingAfterDismiss by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingOpenNotes by remember { mutableStateOf(false) }
    var showNotesSheet by remember { mutableStateOf(false) }

    if (showNotesSheet) {
        TrackNotesAndLinerSheet(
            track = track,
            onDismiss = {
                showNotesSheet = false
                onDismiss()
            }
        )
        return
    }

    val canGoToAlbum = onGoToAlbum != null && track.album.isNotBlank()
    val canGoToArtist = onGoToArtist != null && track.artist.isNotBlank()

    SonnetBottomSheet(
        onDismiss = {
            if (pendingOpenNotes) {
                pendingOpenNotes = false
                showNotesSheet = true
            } else {
                val action = pendingAfterDismiss
                pendingAfterDismiss = null
                onDismiss()
                action?.invoke()
            }
        }
    ) { requestDismiss ->
        // Apple Music track header card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AlbumArt(
                uri = track.albumArtUri,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(Radius2))
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val subtitle = buildString {
                    append(track.artist)
                    if (track.album.isNotBlank()) {
                        append(" — ")
                        append(track.album)
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val closeInteraction = remember { MutableInteractionSource() }
            IconButton(
                onClick = {
                    haptics.tap()
                    requestDismiss()
                },
                interactionSource = closeInteraction,
                modifier = Modifier
                    .size(48.dp)
                    .sonnetPressScale(closeInteraction, scaleDown = 0.88f)
                    .testTag("track_action_sheet_close")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Surface2),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = SonnetIcons.Close,
                        contentDescription = "Close",
                        tint = TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Group 1: Queue Actions
            if (showQueueActions) {
                ActionSheetGroupCard {
                    ActionSheetRow(
                        icon = SonnetIcons.PlayNext,
                        label = "Play Next",
                        testTag = "track_action_play_next",
                        onClick = {
                            appContainer.audioPlayer.playNext(track)
                            requestDismiss()
                        }
                    )
                    ActionSheetDivider()
                    ActionSheetRow(
                        icon = SonnetIcons.AddToQueue,
                        label = "Add to Queue",
                        testTag = "track_action_add_to_queue",
                        onClick = {
                            appContainer.audioPlayer.addToQueue(track)
                            requestDismiss()
                        }
                    )
                }
            }

            // Group 2: Library & Playlist Actions
            ActionSheetGroupCard {
                ActionSheetRow(
                    icon = SonnetIcons.PlaylistAdd,
                    label = "Add to Playlist",
                    testTag = "track_action_add_to_playlist",
                    onClick = {
                        pendingAfterDismiss = onAddToPlaylist
                        requestDismiss()
                    }
                )
                ActionSheetDivider()

                val favTint by animateColorAsState(
                    targetValue = if (isFavorite) TintSolid else TextPrimary,
                    animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
                    label = "track_action_fav_tint"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .sonnetClickable(
                            scaleDown = 0.985f,
                            hapticType = if (isFavorite) SonnetHapticType.TAP else SonnetHapticType.CONFIRM,
                            role = Role.Button
                        ) {
                            coroutineScope.launch {
                                appContainer.userPreferencesDataStore.toggleFavoriteTrack(track.id)
                                delay(if (reducedMotion) 60L else 140L)
                                requestDismiss()
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("track_action_favorite"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Crossfade(
                        targetState = isFavorite,
                        animationSpec = tween(if (reducedMotion) 90 else 150),
                        label = "track_action_heart_icon"
                    ) { liked ->
                        Icon(
                            imageVector = if (liked) SonnetIcons.HeartFilled else SonnetIcons.HeartOutline,
                            contentDescription = null,
                            tint = favTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = if (isFavorite) "Remove from Favorites" else "Favorite",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }

                ActionSheetDivider()
                ActionSheetRow(
                    icon = SonnetIcons.Sparkles,
                    label = "Notes & Liner Notes",
                    trailingChevron = true,
                    testTag = "track_action_notes",
                    onClick = {
                        pendingOpenNotes = true
                        requestDismiss()
                    }
                )

                if (onRemoveFromPlaylist != null) {
                    ActionSheetDivider()
                    ActionSheetRow(
                        icon = SonnetIcons.Trash,
                        label = "Remove from Playlist",
                        tint = TintSolid,
                        labelColor = TintSolid,
                        hapticType = SonnetHapticType.CONFIRM,
                        testTag = "track_action_remove_from_playlist",
                        onClick = {
                            onRemoveFromPlaylist()
                            requestDismiss()
                        }
                    )
                }
            }

            // Group 3: Navigation & Share
            ActionSheetGroupCard {
                if (canGoToAlbum) {
                    ActionSheetRow(
                        icon = SonnetIcons.Album,
                        label = "Go to Album",
                        trailingChevron = true,
                        testTag = "track_action_go_to_album",
                        onClick = {
                            pendingAfterDismiss = { onGoToAlbum?.invoke(track.album) }
                            requestDismiss()
                        }
                    )
                    ActionSheetDivider()
                }
                if (canGoToArtist) {
                    ActionSheetRow(
                        icon = SonnetIcons.Person,
                        label = "Go to Artist",
                        trailingChevron = true,
                        testTag = "track_action_go_to_artist",
                        onClick = {
                            pendingAfterDismiss = { onGoToArtist?.invoke(track.artist) }
                            requestDismiss()
                        }
                    )
                    ActionSheetDivider()
                }
                ActionSheetRow(
                    icon = SonnetIcons.Share,
                    label = "Share",
                    testTag = "track_action_share",
                    onClick = {
                        shareTrackIntent(context, track)
                        requestDismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun ActionSheetGroupCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = Surface2,
        shape = RoundedCornerShape(Radius4),
        border = BorderStroke(1.dp, SeparatorColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

@Composable
private fun ActionSheetRow(
    icon: ImageVector,
    label: String,
    tint: Color = TextPrimary,
    labelColor: Color = TextPrimary,
    trailingChevron: Boolean = false,
    hapticType: SonnetHapticType = SonnetHapticType.TAP,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .sonnetClickable(
                scaleDown = 0.985f,
                hapticType = hapticType,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailingChevron) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = SonnetIcons.ChevronRight,
                contentDescription = null,
                tint = TextTertiary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun ActionSheetDivider() {
    HorizontalDivider(
        color = SeparatorColor,
        modifier = Modifier.padding(start = 50.dp, end = 16.dp)
    )
}

internal fun shareTrackIntent(context: Context, track: Track) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "${track.title} — ${track.artist}")
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share track"))
}
