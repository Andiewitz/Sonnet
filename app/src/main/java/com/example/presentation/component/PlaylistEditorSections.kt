package com.example.presentation.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.Track
import com.example.presentation.theme.DangerColor
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.MonoTextStyle
import com.example.presentation.theme.PillShape
import com.example.presentation.theme.Radius2
import com.example.presentation.theme.Radius4
import com.example.presentation.theme.SeparatorColor
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.Surface1
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TextTertiary
import com.example.presentation.theme.TintBlue
import com.example.presentation.theme.sonnetPressScale

@Composable
internal fun EditPlaylistSongsSection(
    allTracks: List<Track>,
    removedTrackIds: List<Long>,
    enabled: Boolean,
    onRemoveTrack: (Long) -> Unit,
    onUndoLastRemoval: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalSonnetHaptics.current
    val removedSet = remember(removedTrackIds) { removedTrackIds.toSet() }
    val remainingCount = (allTracks.size - removedSet.size).coerceAtLeast(0)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.playlist_edit_songs_header),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    ),
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "• $remainingCount",
                    style = MonoTextStyle.copy(fontSize = 12.sp),
                    color = TextTertiary
                )
            }

            AnimatedVisibility(
                visible = removedTrackIds.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val undoInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .sonnetPressScale(undoInteraction, scaleDown = 0.93f, enabled = enabled)
                        .clip(PillShape)
                        .background(TintBlue.copy(alpha = 0.16f))
                        .border(0.75.dp, TintBlue.copy(alpha = 0.38f), PillShape)
                        .clickable(
                            enabled = enabled,
                            role = Role.Button,
                            interactionSource = undoInteraction,
                            indication = ripple(color = TintBlue),
                            onClick = {
                                haptics.tap()
                                onUndoLastRemoval()
                            }
                        )
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                        .testTag("playlist_edit_undo_remove"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.playlist_edit_undo_count, removedTrackIds.size),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TintBlue
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(Radius4),
            color = Surface1.copy(alpha = 0.92f),
            border = BorderStroke(0.75.dp, SeparatorColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (remainingCount == 0 && removedTrackIds.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.playlist_edit_all_removed),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp)
                    )
                }

                allTracks.forEachIndexed { index, track ->
                    val isVisible = track.id !in removedSet
                    AnimatedVisibility(
                        visible = isVisible,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            EditPlaylistTrackRow(
                                track = track,
                                enabled = enabled,
                                onRemove = {
                                    haptics.tap()
                                    onRemoveTrack(track.id)
                                }
                            )
                            val hasNextVisible = allTracks
                                .drop(index + 1)
                                .any { it.id !in removedSet }
                            if (hasNextVisible) {
                                HorizontalDivider(
                                    color = SeparatorColor,
                                    thickness = 0.5.dp,
                                    modifier = Modifier.padding(start = 66.dp, end = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditPlaylistTrackRow(
    track: Track,
    enabled: Boolean,
    onRemove: () -> Unit
) {
    val removeCd = stringResource(R.string.playlist_edit_remove_track_cd, track.title)
    val removeInteraction = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArt(
            uri = track.albumArtUri,
            maxSizePx = 144,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(Radius2))
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .sonnetPressScale(removeInteraction, scaleDown = 0.86f, enabled = enabled)
                .clip(CircleShape)
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = removeInteraction,
                    indication = ripple(bounded = true, radius = 18.dp, color = DangerColor),
                    onClick = onRemove
                )
                .semantics { contentDescription = removeCd }
                .testTag("playlist_edit_remove_track_${track.id}"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(DangerColor.copy(alpha = 0.16f))
                    .border(0.75.dp, DangerColor.copy(alpha = 0.40f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(11.dp)
                        .height(1.8.dp)
                        .clip(PillShape)
                        .background(DangerColor)
                )
            }
        }
    }
}

@Composable
internal fun EditPlaylistDeleteFooter(
    enabled: Boolean,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalSonnetHaptics.current
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .sonnetPressScale(interaction, scaleDown = 0.96f, enabled = enabled)
                .clip(PillShape)
                .background(DangerColor.copy(alpha = 0.12f))
                .border(1.dp, DangerColor.copy(alpha = 0.34f), PillShape)
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = interaction,
                    indication = ripple(color = DangerColor),
                    onClick = {
                        haptics.tap()
                        onDeleteClick()
                    }
                )
                .padding(horizontal = 20.dp, vertical = 13.dp)
                .testTag("playlist_edit_delete_button"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = SonnetIcons.Trash,
                contentDescription = null,
                tint = DangerColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.playlist_action_delete),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = DangerColor
            )
        }
    }
}
