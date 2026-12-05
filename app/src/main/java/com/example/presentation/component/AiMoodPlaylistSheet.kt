package com.example.presentation.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.SonnetApplication
import com.example.ai.AiUiState
import com.example.ai.GeneratedMoodPlaylist
import com.example.domain.model.Track
import com.example.presentation.theme.DangerColor
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.MonoTextStyle
import com.example.presentation.theme.PillShape
import com.example.presentation.theme.Radius2
import com.example.presentation.theme.Radius4
import com.example.presentation.theme.SeparatorColor
import com.example.presentation.theme.SonnetHapticType
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.Surface2
import com.example.presentation.theme.Surface3
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TintBlue
import com.example.presentation.theme.TintSolid
import com.example.presentation.theme.sonnetClickable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val QuickMoodPrompts = listOf(
    "Late night drive",
    "Deep focus coding",
    "High energy workout",
    "Rainy Sunday chill",
    "Golden hour walk"
)

@Composable
fun AiMoodPlaylistSheet(
    libraryTracks: List<Track>,
    onDismiss: () -> Unit,
    onPlaylistCreated: (playlistName: String, tracks: List<Track>, playNow: Boolean) -> Unit
) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as SonnetApplication).container
    val haptics = LocalSonnetHaptics.current
    val scope = rememberCoroutineScope()

    var moodPrompt by remember { mutableStateOf("") }
    var uiState by remember { mutableStateOf<AiUiState<GeneratedMoodPlaylist>>(AiUiState.Idle) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val trackById = remember(libraryTracks) { libraryTracks.associateBy { it.id } }

    fun generate(promptText: String) {
        val trimmed = promptText.trim()
        if (trimmed.isEmpty() || libraryTracks.isEmpty()) return
        activeJob?.cancel()
        uiState = AiUiState.Loading
        activeJob = scope.launch {
            try {
                val result = appContainer.sonnetAiService.generateMoodPlaylist(trimmed, libraryTracks)
                uiState = AiUiState.Success(result)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                uiState = AiUiState.Error(
                    e.message?.ifBlank { null } ?: "Unable to curate a playlist right now."
                )
            }
        }
    }

    fun persistPlaylist(generated: GeneratedMoodPlaylist, playNow: Boolean, closeSheet: () -> Unit) {
        if (isSaving) return
        val matchedTracks = generated.trackIds.mapNotNull { trackById[it] }
        if (matchedTracks.isEmpty()) return
        isSaving = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val newId = appContainer.createPlaylistUseCase(generated.title)
                    matchedTracks.forEach { t ->
                        appContainer.addToPlaylistUseCase(newId, t.id)
                    }
                }
                haptics.confirm()
                onPlaylistCreated(generated.title, matchedTracks, playNow)
                closeSheet()
            } finally {
                isSaving = false
            }
        }
    }

    SonnetBottomSheet(
        onDismiss = {
            activeJob?.cancel()
            onDismiss()
        }
    ) { requestDismiss ->
        SonnetSheetHeader(
            title = stringResource(R.string.ai_playlist_title),
            subtitle = stringResource(R.string.ai_playlist_subtitle),
            onCloseClick = requestDismiss,
            closeButtonTestTag = "ai_playlist_close_button"
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 22.dp)
        ) {
            if (libraryTracks.isEmpty()) {
                Surface(
                    color = Surface2,
                    shape = RoundedCornerShape(Radius4),
                    border = BorderStroke(1.dp, SeparatorColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.ai_playlist_empty_library),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(18.dp)
                    )
                }
                return@Column
            }

            SonnetSheetTextField(
                value = moodPrompt,
                onValueChange = { moodPrompt = it },
                placeholder = stringResource(R.string.ai_playlist_prompt_placeholder),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { generate(moodPrompt) }),
                inputTestTag = "ai_playlist_prompt_input"
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(QuickMoodPrompts) { suggestion ->
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(PillShape)
                            .background(Surface2)
                            .sonnetClickable(scaleDown = 0.95f, hapticType = SonnetHapticType.TAP) {
                                moodPrompt = suggestion
                                generate(suggestion)
                            }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = {
                    haptics.tap()
                    generate(moodPrompt)
                },
                enabled = moodPrompt.isNotBlank() && uiState !is AiUiState.Loading,
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TintSolid,
                    contentColor = Color.White,
                    disabledContainerColor = Surface2,
                    disabledContentColor = TextSecondary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_playlist_generate_button")
            ) {
                if (uiState is AiUiState.Loading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(stringResource(R.string.ai_playlist_generating))
                } else {
                    Icon(
                        imageVector = SonnetIcons.Sparkles,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.ai_playlist_generate_cta),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            when (val current = uiState) {
                is AiUiState.Error -> {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        color = Surface2,
                        shape = RoundedCornerShape(Radius4),
                        border = BorderStroke(1.dp, SeparatorColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = current.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = DangerColor,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                is AiUiState.Success -> {
                    val generated = current.data
                    val matched = generated.trackIds.mapNotNull { trackById[it] }
                    Spacer(modifier = Modifier.height(18.dp))

                    Surface(
                        color = Surface2,
                        shape = RoundedCornerShape(Radius4),
                        border = BorderStroke(1.dp, SeparatorColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = generated.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${matched.size} songs",
                                    style = MonoTextStyle,
                                    color = TintBlue
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = generated.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = SeparatorColor)

                            matched.forEachIndexed { idx, track ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AlbumArt(
                                        uri = track.albumArtUri,
                                        modifier = Modifier
                                            .size(38.dp)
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
                                        Text(
                                            text = track.artist,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (track.durationMs > 0L) {
                                        Text(
                                            text = formatTrackDuration(track.durationMs),
                                            style = MonoTextStyle,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                if (idx < matched.lastIndex) {
                                    HorizontalDivider(
                                        color = SeparatorColor,
                                        modifier = Modifier.padding(start = 50.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { persistPlaylist(generated, playNow = false, closeSheet = requestDismiss) },
                            enabled = !isSaving,
                            shape = PillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Surface3,
                                contentColor = TextPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("ai_playlist_save_button")
                        ) {
                            Text(stringResource(R.string.settings_save))
                        }
                        Button(
                            onClick = { persistPlaylist(generated, playNow = true, closeSheet = requestDismiss) },
                            enabled = !isSaving,
                            shape = PillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TintSolid,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("ai_playlist_save_play_button")
                        ) {
                            Text(stringResource(R.string.ai_playlist_save_and_play))
                        }
                    }
                }

                else -> Unit
            }
        }
    }
}
