package com.example.presentation.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.SonnetApplication
import com.example.domain.model.Track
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
import com.example.presentation.theme.TintSolid
import com.example.presentation.theme.sonnetClickable
import com.example.presentation.theme.sonnetPressScale
import com.example.presentation.theme.staggeredEntrance
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AddToPlaylistDialog(
    track: Track,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as SonnetApplication).container
    val coroutineScope = rememberCoroutineScope()
    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion

    val playlists by appContainer.getPlaylistsUseCase()
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var isCreatingNew by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var confirmedPlaylistId by remember { mutableStateOf<Long?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(isCreatingNew) {
        if (isCreatingNew) {
            delay(160L)
            runCatching { focusRequester.requestFocus() }
        }
    }

    SonnetBottomSheet(onDismiss = onDismiss) { requestDismiss ->
        SonnetSheetHeader(
            title = if (isCreatingNew) "New Playlist" else "Add to Playlist",
            subtitle = if (isCreatingNew) "Creates playlist and adds this song" else null,
            onCloseClick = requestDismiss,
            leadingAction = if (isCreatingNew) {
                {
                    val backInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = {
                            haptics.tap()
                            isCreatingNew = false
                            newPlaylistName = ""
                        },
                        interactionSource = backInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .sonnetPressScale(backInteraction, scaleDown = 0.88f)
                            .testTag("add_to_playlist_inline_back")
                    ) {
                        Icon(
                            imageVector = SonnetIcons.ChevronLeft,
                            contentDescription = "Back",
                            tint = TintBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else {
                null
            },
            closeButtonTestTag = "add_to_playlist_close"
        )

        // Track context preview pill
        Surface(
            color = Surface2,
            shape = RoundedCornerShape(Radius3),
            border = BorderStroke(1.dp, SeparatorColor),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlbumArt(
                    uri = track.albumArtUri,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(Radius2))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        AnimatedContent(
            targetState = isCreatingNew,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(SonnetMotion.reducedFadeTween()) togetherWith fadeOut(SonnetMotion.reducedFadeTween())
                } else {
                    fadeIn(SonnetMotion.stateTween()) togetherWith fadeOut(SonnetMotion.reducedFadeTween())
                }
            },
            label = "add_to_playlist_mode"
        ) { creating ->
            if (creating) {
                val trimmed = newPlaylistName.trim()

                fun submitCreateAndAdd() {
                    if (trimmed.isEmpty() || isSubmitting) return
                    isSubmitting = true
                    coroutineScope.launch {
                        val createdId = appContainer.createPlaylistUseCase(trimmed)
                        if (createdId > 0L) {
                            appContainer.addToPlaylistUseCase(createdId, track.id)
                        }
                        haptics.confirm()
                        requestDismiss()
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
                ) {
                    SonnetSheetTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        placeholder = "Playlist name",
                        focusRequester = focusRequester,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitCreateAndAdd() }),
                        inputTestTag = "add_to_playlist_new_name_input"
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val backBtnInteraction = remember { MutableInteractionSource() }
                        val createBtnInteraction = remember { MutableInteractionSource() }

                        Button(
                            onClick = {
                                haptics.tap()
                                isCreatingNew = false
                                newPlaylistName = ""
                            },
                            enabled = !isSubmitting,
                            interactionSource = backBtnInteraction,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Surface2,
                                contentColor = TextPrimary
                            ),
                            shape = PillShape,
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .sonnetPressScale(backBtnInteraction, scaleDown = 0.96f, enabled = !isSubmitting)
                        ) {
                            Text(
                                text = "Back",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        Button(
                            onClick = { submitCreateAndAdd() },
                            enabled = trimmed.isNotEmpty() && !isSubmitting,
                            interactionSource = createBtnInteraction,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TintSolid,
                                contentColor = Color.White,
                                disabledContainerColor = Surface2,
                                disabledContentColor = TextTertiary
                            ),
                            shape = PillShape,
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            modifier = Modifier
                                .weight(1.35f)
                                .height(48.dp)
                                .sonnetPressScale(
                                    createBtnInteraction,
                                    scaleDown = 0.96f,
                                    enabled = trimmed.isNotEmpty() && !isSubmitting
                                )
                                .testTag("add_to_playlist_create_confirm")
                        ) {
                            Text(
                                text = "Create & Add",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp)
                ) {
                    // Inline "New Playlist" trigger card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(Radius3))
                            .background(Surface2)
                            .border(1.dp, SeparatorColor, RoundedCornerShape(Radius3))
                            .sonnetClickable(
                                scaleDown = 0.98f,
                                hapticType = SonnetHapticType.TAP,
                                role = Role.Button
                            ) {
                                isCreatingNew = true
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("add_to_playlist_new_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(Radius2))
                                .background(TintBlue.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = SonnetIcons.Plus,
                                contentDescription = null,
                                tint = TintBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "New Playlist",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = TintBlue,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = SonnetIcons.ChevronRight,
                            contentDescription = null,
                            tint = TextTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (playlists.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .padding(horizontal = 20.dp, vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No playlists yet. Tap New Playlist above to create one.",
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        HorizontalDivider(
                            color = SeparatorColor,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .heightIn(max = 320.dp),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            itemsIndexed(playlists, key = { _, it -> it.id }) { index, playlist ->
                                val isConfirmed = confirmedPlaylistId == playlist.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 60.dp)
                                        .staggeredEntrance(index)
                                        .sonnetClickable(
                                            scaleDown = 0.98f,
                                            hapticType = SonnetHapticType.CONFIRM,
                                            enabled = !isSubmitting,
                                            role = Role.Button
                                        ) {
                                            if (isSubmitting) return@sonnetClickable
                                            isSubmitting = true
                                            confirmedPlaylistId = playlist.id
                                            coroutineScope.launch {
                                                appContainer.addToPlaylistUseCase(playlist.id, track.id)
                                                delay(if (reducedMotion) 80L else 220L)
                                                requestDismiss()
                                            }
                                        }
                                        .padding(horizontal = 20.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PlaylistArtwork(
                                        artworkUris = playlist.artworkUris,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(Radius2))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = playlist.name,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isConfirmed) TintBlue else TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = if (playlist.trackCount == 1) "1 song" else "${playlist.trackCount} songs",
                                            style = MonoTextStyle,
                                            color = TextSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    AnimatedContent(
                                        targetState = isConfirmed,
                                        transitionSpec = {
                                            if (reducedMotion) {
                                                fadeIn(SonnetMotion.reducedFadeTween()) togetherWith fadeOut(SonnetMotion.reducedFadeTween())
                                            } else {
                                                (scaleIn(SonnetMotion.iconPopSpring()) + fadeIn(SonnetMotion.stateTween())) togetherWith
                                                    (scaleOut(SonnetMotion.pressSpring()) + fadeOut(SonnetMotion.reducedFadeTween()))
                                            }
                                        },
                                        label = "playlist_add_confirm"
                                    ) { confirmed ->
                                        if (confirmed) {
                                            Icon(
                                                imageVector = SonnetIcons.Check,
                                                contentDescription = "Added",
                                                tint = TintBlue,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = SonnetIcons.Plus,
                                                contentDescription = null,
                                                tint = TextSecondary,
                                                modifier = Modifier.size(18.dp)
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
}
