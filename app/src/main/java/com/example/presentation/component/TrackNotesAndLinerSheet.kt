package com.example.presentation.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.SonnetApplication
import com.example.ai.AiUiState
import com.example.ai.LinerNotesResult
import com.example.data.db.entity.TrackNoteEntity
import com.example.domain.model.Track
import com.example.player.EqualizerPreset
import com.example.presentation.theme.BgPrimary
import com.example.presentation.theme.DangerColor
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

private val MoodTagOptions = listOf(
    "Late Night",
    "Focus",
    "Energy",
    "Chill",
    "Nostalgic",
    "Favorite"
)

@Composable
fun TrackNotesAndLinerSheet(
    track: Track,
    onDismiss: () -> Unit,
    initialTab: Int = 0
) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as SonnetApplication).container
    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    val scope = rememberCoroutineScope()

    val savedEntity by remember(track.id) {
        appContainer.trackNoteDao.observeNote(track.id)
    }.collectAsStateWithLifecycle(initialValue = null)

    val currentEqPreset by appContainer.audioPlayer.equalizerManager.currentPreset
        .collectAsStateWithLifecycle()
    val isEqEnabled by appContainer.audioPlayer.equalizerManager.isEnabled
        .collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var noteDraft by remember(track.id) { mutableStateOf("") }
    var selectedMood by remember(track.id) { mutableStateOf<String?>(null) }
    var draftInitialized by remember(track.id) { mutableStateOf(false) }
    var noteSavedFeedback by remember { mutableStateOf(false) }

    var aiState by remember(track.id) { mutableStateOf<AiUiState<LinerNotesResult>>(AiUiState.Idle) }
    var aiJob by remember { mutableStateOf<Job?>(null) }
    var appliedPresetName by remember(track.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(savedEntity) {
        val entity = savedEntity
        if (!draftInitialized && entity != null) {
            noteDraft = entity.note
            selectedMood = entity.moodTag
            draftInitialized = true
        }
        if (aiState is AiUiState.Idle && !entity?.aiLinerNotes.isNullOrBlank()) {
            val cachedPreset = entity?.aiSuggestedPreset?.let { name ->
                EqualizerPreset.entries.firstOrNull { it.name == name }
            }
            aiState = AiUiState.Success(
                LinerNotesResult(
                    text = entity?.aiLinerNotes.orEmpty(),
                    suggestedPreset = cachedPreset,
                    isComplete = true
                )
            )
        }
    }

    fun triggerLinerNotesGeneration() {
        aiJob?.cancel()
        appliedPresetName = null
        aiState = AiUiState.Loading
        aiJob = scope.launch {
            try {
                var latest: LinerNotesResult? = null
                appContainer.sonnetAiService.generateLinerNotesStream(track).collect { result ->
                    latest = result
                    aiState = if (result.isComplete) {
                        AiUiState.Success(result)
                    } else {
                        AiUiState.Streaming(result)
                    }
                }
                val finalResult = latest
                if (finalResult != null && finalResult.text.isNotBlank()) {
                    withContext(Dispatchers.IO) {
                        val existing = appContainer.trackNoteDao.getNote(track.id)
                        appContainer.trackNoteDao.upsert(
                            TrackNoteEntity(
                                trackId = track.id,
                                note = existing?.note.orEmpty(),
                                moodTag = existing?.moodTag,
                                updatedAt = existing?.updatedAt ?: 0L,
                                aiLinerNotes = finalResult.text,
                                aiSuggestedPreset = finalResult.suggestedPreset?.name,
                                aiUpdatedAt = System.currentTimeMillis()
                            )
                        )
                    }
                    aiState = AiUiState.Success(finalResult.copy(isComplete = true))
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                aiState = AiUiState.Error(
                    e.message?.ifBlank { null } ?: "Unable to generate liner notes."
                )
            }
        }
    }

    SonnetBottomSheet(
        onDismiss = {
            aiJob?.cancel()
            onDismiss()
        }
    ) { requestDismiss ->
        SonnetSheetHeader(
            title = track.title,
            subtitle = track.artist,
            onCloseClick = requestDismiss,
            closeButtonTestTag = "notes_sheet_close_button",
            leadingAction = {
                AlbumArt(
                    uri = track.albumArtUri,
                    modifier = Modifier
                        .padding(start = 12.dp, end = 6.dp)
                        .size(40.dp)
                        .clip(RoundedCornerShape(Radius2))
                )
            }
        )

        // Segmented Pill: Liner Notes | My Note
        Surface(
            color = Surface2,
            shape = PillShape,
            border = BorderStroke(1.dp, SeparatorColor),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SegmentedSheetTab(
                    label = stringResource(R.string.notes_tab_liner),
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    testTag = "notes_tab_liner",
                    modifier = Modifier.weight(1f)
                )
                SegmentedSheetTab(
                    label = stringResource(R.string.notes_tab_journal),
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    testTag = "notes_tab_journal",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 22.dp)
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(SonnetMotion.stateTween()) togetherWith fadeOut(SonnetMotion.reducedFadeTween())
                },
                label = "notes_sheet_tab_content"
            ) { tab ->
                if (tab == 0) {
                    LinerNotesTabContent(
                        state = aiState,
                        isEqEnabled = isEqEnabled,
                        currentEqPreset = currentEqPreset,
                        appliedPresetName = appliedPresetName,
                        onGenerate = {
                            haptics.tap()
                            triggerLinerNotesGeneration()
                        },
                        onApplyPreset = { preset ->
                            haptics.confirm()
                            appContainer.audioPlayer.equalizerManager.setEnabled(true)
                            appContainer.audioPlayer.equalizerManager.selectPreset(preset)
                            appliedPresetName = preset.displayName
                        }
                    )
                } else {
                    PersonalNoteTabContent(
                        note = noteDraft,
                        selectedMood = selectedMood,
                        hasSavedNote = !savedEntity?.note.isNullOrBlank(),
                        savedFeedback = noteSavedFeedback,
                        onNoteChange = {
                            noteDraft = it
                            noteSavedFeedback = false
                        },
                        onMoodSelected = { mood ->
                            selectedMood = if (selectedMood == mood) null else mood
                            noteSavedFeedback = false
                        },
                        onSave = {
                            haptics.confirm()
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    val existing = appContainer.trackNoteDao.getNote(track.id)
                                    appContainer.trackNoteDao.upsert(
                                        TrackNoteEntity(
                                            trackId = track.id,
                                            note = noteDraft.trim(),
                                            moodTag = selectedMood,
                                            updatedAt = System.currentTimeMillis(),
                                            aiLinerNotes = existing?.aiLinerNotes,
                                            aiSuggestedPreset = existing?.aiSuggestedPreset,
                                            aiUpdatedAt = existing?.aiUpdatedAt
                                        )
                                    )
                                }
                                noteSavedFeedback = true
                            }
                        },
                        onClear = {
                            haptics.tap()
                            noteDraft = ""
                            selectedMood = null
                            noteSavedFeedback = false
                            scope.launch(Dispatchers.IO) {
                                appContainer.trackNoteDao.clearPersonalNote(track.id)
                            }
                        },
                        reducedMotion = reducedMotion
                    )
                }
            }
        }
    }
}

@Composable
private fun SegmentedSheetTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) TextPrimary else Color.Transparent,
        animationSpec = SonnetMotion.stateTween(),
        label = "seg_tab_bg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) BgPrimary else TextSecondary,
        animationSpec = SonnetMotion.stateTween(),
        label = "seg_tab_text"
    )
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(PillShape)
            .background(bg)
            .sonnetClickable(scaleDown = 0.96f, hapticType = SonnetHapticType.TAP, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LinerNotesTabContent(
    state: AiUiState<LinerNotesResult>,
    isEqEnabled: Boolean,
    currentEqPreset: EqualizerPreset,
    appliedPresetName: String?,
    onGenerate: () -> Unit,
    onApplyPreset: (EqualizerPreset) -> Unit
) {
    Surface(
        color = Surface2,
        shape = RoundedCornerShape(Radius4),
        border = BorderStroke(1.dp, SeparatorColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            when (state) {
                is AiUiState.Idle -> {
                    Icon(
                        imageVector = SonnetIcons.Sparkles,
                        contentDescription = null,
                        tint = TintBlue,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.liner_notes_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.liner_notes_empty_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onGenerate,
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TintSolid,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("liner_notes_generate_button")
                    ) {
                        Icon(
                            imageVector = SonnetIcons.Sparkles,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.liner_notes_generate_cta),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                is AiUiState.Loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = TintBlue,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.liner_notes_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }

                is AiUiState.Streaming, is AiUiState.Success -> {
                    val result = when (state) {
                        is AiUiState.Streaming -> state.data
                        is AiUiState.Success -> state.data
                        else -> return@Column
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = SonnetIcons.Sparkles,
                                contentDescription = null,
                                tint = TintBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state is AiUiState.Streaming) "WRITING…" else "LINER NOTES",
                                style = MonoTextStyle,
                                color = TextSecondary
                            )
                        }
                        if (state is AiUiState.Success) {
                            TextButton(
                                onClick = onGenerate,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.testTag("liner_notes_refresh_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.liner_notes_regenerate),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TintBlue
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = result.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )

                    val preset = result.suggestedPreset
                    if (preset != null && state is AiUiState.Success) {
                        Spacer(modifier = Modifier.height(16.dp))
                        val alreadyApplied = (isEqEnabled && currentEqPreset == preset) ||
                            appliedPresetName == preset.displayName
                        Surface(
                            color = Surface3,
                            shape = RoundedCornerShape(Radius3),
                            border = BorderStroke(1.dp, SeparatorColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.liner_notes_suggested_eq),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = preset.displayName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = TextPrimary
                                    )
                                }
                                TextButton(
                                    onClick = { onApplyPreset(preset) },
                                    modifier = Modifier.testTag("liner_notes_apply_eq_button")
                                ) {
                                    Text(
                                        text = if (alreadyApplied) "Applied" else "Apply EQ",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (alreadyApplied) TextSecondary else TintBlue
                                    )
                                }
                            }
                        }
                    }
                }

                is AiUiState.Error -> {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = DangerColor
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onGenerate,
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Surface3,
                            contentColor = TextPrimary
                        ),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("liner_notes_retry_button")
                    ) {
                        Text(text = stringResource(R.string.common_try_again))
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonalNoteTabContent(
    note: String,
    selectedMood: String?,
    hasSavedNote: Boolean,
    savedFeedback: Boolean,
    onNoteChange: (String) -> Unit,
    onMoodSelected: (String) -> Unit,
    onSave: () -> Unit,
    onClear: () -> Unit,
    reducedMotion: Boolean
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.journal_mood_label),
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(MoodTagOptions) { mood ->
                val isSelected = selectedMood == mood
                val bg by animateColorAsState(
                    targetValue = if (isSelected) TintSolid else Surface2,
                    animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
                    label = "mood_chip_bg"
                )
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(PillShape)
                        .background(bg)
                        .sonnetClickable(scaleDown = 0.94f, hapticType = SonnetHapticType.TAP) {
                            onMoodSelected(mood)
                        }
                        .padding(horizontal = 14.dp)
                        .testTag("journal_mood_${mood.lowercase().replace(" ", "_")}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mood,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (isSelected) Color.White else TextPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        TextField(
            value = note,
            onValueChange = { if (it.length <= 600) onNoteChange(it) },
            placeholder = {
                Text(
                    text = stringResource(R.string.journal_note_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Surface2,
                unfocusedContainerColor = Surface2,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = TintBlue
            ),
            shape = RoundedCornerShape(Radius4),
            minLines = 4,
            maxLines = 8,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 128.dp)
                .testTag("journal_note_input")
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasSavedNote || note.isNotBlank()) {
                TextButton(
                    onClick = onClear,
                    modifier = Modifier.testTag("journal_note_clear_button")
                ) {
                    Text(
                        text = stringResource(R.string.journal_note_clear),
                        color = TextSecondary
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            Button(
                onClick = onSave,
                enabled = note.isNotBlank() || selectedMood != null,
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TintSolid,
                    contentColor = Color.White,
                    disabledContainerColor = Surface2,
                    disabledContentColor = TextSecondary
                ),
                modifier = Modifier
                    .height(44.dp)
                    .testTag("journal_note_save_button")
            ) {
                Text(
                    text = if (savedFeedback) stringResource(R.string.journal_note_saved) else stringResource(R.string.settings_save),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
