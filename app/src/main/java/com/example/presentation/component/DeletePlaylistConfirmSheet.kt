package com.example.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.presentation.theme.DangerColor
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.PillShape
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.Surface2
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.sonnetPressScale

/**
 * UX-principled destructive confirmation sheet for permanent playlist deletion:
 * - Soft red warning icon badge (DangerColor) for immediate visual salience
 * - Explicit title naming the exact playlist being deleted
 * - Reassuring consequence copy confirming songs remain untouched in the library
 * - Safe neutral Cancel pill paired with a solid red explicit "Delete Playlist" CTA
 */
@Composable
fun DeletePlaylistConfirmSheet(
    playlistName: String,
    trackCount: Int,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    val haptics = LocalSonnetHaptics.current

    SonnetBottomSheet(onDismiss = onDismiss) { requestDismiss ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(DangerColor.copy(alpha = 0.14f))
                    .border(1.dp, DangerColor.copy(alpha = 0.34f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = SonnetIcons.Trash,
                    contentDescription = null,
                    tint = DangerColor,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.playlist_delete_confirm_title, playlistName),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            val bodyText = when {
                trackCount <= 0 -> stringResource(R.string.playlist_delete_confirm_body_empty)
                trackCount == 1 -> stringResource(R.string.playlist_delete_confirm_body_one)
                else -> stringResource(R.string.playlist_delete_confirm_body_many, trackCount)
            }
            Text(
                text = bodyText,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val cancelInteraction = remember { MutableInteractionSource() }
                val deleteInteraction = remember { MutableInteractionSource() }

                Button(
                    onClick = {
                        haptics.tap()
                        requestDismiss()
                    },
                    interactionSource = cancelInteraction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Surface2,
                        contentColor = TextPrimary
                    ),
                    shape = PillShape,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .sonnetPressScale(cancelInteraction, scaleDown = 0.96f)
                        .testTag("playlist_delete_cancel_button")
                ) {
                    Text(
                        text = stringResource(R.string.library_cancel_button),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1
                    )
                }

                Button(
                    onClick = {
                        haptics.confirm()
                        onConfirmDelete()
                        requestDismiss()
                    },
                    interactionSource = deleteInteraction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DangerColor,
                        contentColor = Color.White
                    ),
                    shape = PillShape,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    modifier = Modifier
                        .weight(1.28f)
                        .height(50.dp)
                        .sonnetPressScale(deleteInteraction, scaleDown = 0.96f)
                        .testTag("playlist_delete_confirm_button")
                ) {
                    Text(
                        text = stringResource(R.string.playlist_action_delete),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
