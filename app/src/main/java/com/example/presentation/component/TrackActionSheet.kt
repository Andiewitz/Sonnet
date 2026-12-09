package com.example.presentation.component

import android.content.Context
import android.content.Intent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.SonnetApplication
import com.example.domain.model.Track
import com.example.presentation.theme.LocalMotionSettings
import com.example.presentation.theme.MonoTextStyle
import com.example.presentation.theme.Radius2
import com.example.presentation.theme.Radius3
import com.example.presentation.theme.SeparatorColor
import com.example.presentation.theme.SonnetHapticType
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.SonnetMotion
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TextTertiary
import com.example.presentation.theme.TintBlue
import com.example.presentation.theme.TintSolid
import com.example.presentation.theme.sonnetClickable
import kotlinx.coroutines.launch

@Composable
fun TrackActionSheet(
    track: Track,
    onDismiss: () -> Unit,
    onAddToPlaylist: () -> Unit,
    showQueueActions: Boolean = true,
    onGoToAlbum: ((String) -> Unit)? = null,
    onGoToArtist: ((String) -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    sleepTimerRemainingMs: Long? = null,
    sleepTimerEndOfTrack: Boolean = false,
    onOpenSleepTimer: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as SonnetApplication).container
    val reducedMotion = LocalMotionSettings.current.reducedMotion

    val favoriteTrackIds by appContainer.userPreferencesDataStore.favoriteTrackIds
        .collectAsStateWithLifecycle(initialValue = emptySet())
    val isFavorite = favoriteTrackIds.contains(track.id)

    val canGoToAlbum = onGoToAlbum != null && track.album.isNotBlank()
    val canGoToArtist = onGoToArtist != null && track.artist.isNotBlank()
    val sleepTimerStatusText = when {
        sleepTimerRemainingMs != null -> formatSleepTimerCountdown(sleepTimerRemainingMs)
        sleepTimerEndOfTrack -> stringResource(R.string.sleep_timer_end_of_track)
        else -> null
    }
    val isSleepTimerActive = sleepTimerStatusText != null

    SonnetBottomSheet(onDismiss = onDismiss) { requestDismiss ->
        val sheetCoroutineScope = rememberCoroutineScope()
        val immediateDismiss = LocalSonnetSheetImmediateDismiss.current ?: requestDismiss

        // Compact Track Header without close X button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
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
        }

        HorizontalDivider(
            color = SeparatorColor,
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Flat single-column list directly on sheet surface with uniform spacing
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(start = 8.dp, end = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (showQueueActions) {
                ActionSheetRow(
                    icon = SonnetIcons.PlayNext,
                    label = "Play Next",
                    testTag = "track_action_play_next",
                    onClick = {
                        appContainer.audioPlayer.playNext(track)
                        requestDismiss()
                    }
                )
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

            ActionSheetRow(
                icon = SonnetIcons.PlaylistAdd,
                label = "Add to Playlist",
                testTag = "track_action_add_to_playlist",
                onClick = {
                    onAddToPlaylist()
                    immediateDismiss()
                }
            )

            val favTint by animateColorAsState(
                targetValue = if (isFavorite) TintSolid else TextPrimary,
                animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
                label = "track_action_fav_tint"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(Radius3))
                    .sonnetClickable(
                        scaleDown = 0.985f,
                        hapticType = if (isFavorite) SonnetHapticType.TAP else SonnetHapticType.CONFIRM,
                        role = Role.Button
                    ) {
                        sheetCoroutineScope.launch {
                            appContainer.userPreferencesDataStore.toggleFavoriteTrack(track.id)
                        }
                        requestDismiss()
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

            if (onRemoveFromPlaylist != null) {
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

            if (onOpenSleepTimer != null) {
                ActionSheetRow(
                    icon = SonnetIcons.SleepTimer,
                    label = stringResource(R.string.sleep_timer_title),
                    tint = if (isSleepTimerActive) TintBlue else TextPrimary,
                    trailingStatus = sleepTimerStatusText,
                    trailingStatusMono = sleepTimerRemainingMs != null,
                    testTag = "track_action_sleep_timer",
                    onClick = {
                        onOpenSleepTimer()
                        immediateDismiss()
                    }
                )
            }

            if (canGoToAlbum) {
                ActionSheetRow(
                    icon = SonnetIcons.Album,
                    label = "Go to Album",
                    trailingChevron = true,
                    testTag = "track_action_go_to_album",
                    onClick = {
                        onGoToAlbum?.invoke(track.album)
                        requestDismiss()
                    }
                )
            }

            if (canGoToArtist) {
                ActionSheetRow(
                    icon = SonnetIcons.Person,
                    label = "Go to Artist",
                    trailingChevron = true,
                    testTag = "track_action_go_to_artist",
                    onClick = {
                        onGoToArtist?.invoke(track.artist)
                        requestDismiss()
                    }
                )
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

@Composable
private fun ActionSheetRow(
    icon: ImageVector,
    label: String,
    tint: Color = TextPrimary,
    labelColor: Color = TextPrimary,
    trailingChevron: Boolean = false,
    trailingStatus: String? = null,
    trailingStatusMono: Boolean = false,
    hapticType: SonnetHapticType = SonnetHapticType.TAP,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(Radius3))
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
        if (!trailingStatus.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailingStatus,
                style = if (trailingStatusMono) {
                    MonoTextStyle.copy(fontWeight = FontWeight.SemiBold)
                } else {
                    MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                },
                color = TintBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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

internal fun shareTrackIntent(context: Context, track: Track) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "${track.title} — ${track.artist}")
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share track"))
}
