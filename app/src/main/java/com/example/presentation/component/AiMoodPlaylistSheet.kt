package com.example.presentation.component

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.material3.ripple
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.SonnetApplication
import com.example.ai.AiUiState
import com.example.ai.GeneratedMoodPlaylist
import com.example.domain.model.Track
import com.example.presentation.theme.BgPrimary
import com.example.presentation.theme.DangerColor
import com.example.presentation.theme.LiquidGlassIconButton
import com.example.presentation.theme.LiquidGlassSurface
import com.example.presentation.theme.LocalMotionSettings
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.MonoTextStyle
import com.example.presentation.theme.PillShape
import com.example.presentation.theme.Radius2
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
import com.example.presentation.theme.animatedFocusBorder
import com.example.presentation.theme.sonnetPressScale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AiMoodPlaylistSheet(
    libraryTracks: List<Track>,
    onDismiss: () -> Unit,
    onPlaylistCreated: (playlistName: String, tracks: List<Track>, playNow: Boolean) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val appContainer = (context.applicationContext as SonnetApplication).container
    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val carouselState = rememberLazyListState()
    val snapFling = rememberSnapFlingBehavior(lazyListState = carouselState)

    var moodPrompt by remember { mutableStateOf("") }
    var selectedTemplateId by remember { mutableStateOf<String?>(null) }
    var isPromptFocused by remember { mutableStateOf(false) }
    var uiState by remember { mutableStateOf<AiUiState<GeneratedMoodPlaylist>>(AiUiState.Idle) }
    var excludedTrackIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val trackById = remember(libraryTracks) { libraryTracks.associateBy { it.id } }
    val templates = remember(libraryTracks) { buildPersonalizedTemplates(libraryTracks) }

    val enterProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        enterProgress.animateTo(
            targetValue = 1f,
            animationSpec = if (reducedMotion) {
                SonnetMotion.reducedFadeTween()
            } else {
                tween(durationMillis = 300, easing = SonnetMotion.StandardEasing)
            }
        )
    }

    fun requestDismiss() {
        if (isSaving) return
        activeJob?.cancel()
        focusManager.clearFocus()
        scope.launch {
            enterProgress.animateTo(
                targetValue = 0f,
                animationSpec = if (reducedMotion) {
                    SonnetMotion.reducedFadeTween()
                } else {
                    tween(durationMillis = 220, easing = SonnetMotion.StandardEasing)
                }
            )
            onDismiss()
        }
    }

    fun generate(promptText: String) {
        val trimmed = promptText.trim()
        if (trimmed.isEmpty() || libraryTracks.isEmpty()) return
        focusManager.clearFocus()
        activeJob?.cancel()
        excludedTrackIds = emptyList()
        uiState = AiUiState.Loading
        activeJob = scope.launch {
            try {
                val result = appContainer.sonnetAiService.generateMoodPlaylist(trimmed, libraryTracks)
                uiState = AiUiState.Success(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                uiState = AiUiState.Error(
                    e.message?.ifBlank { null } ?: "Unable to curate a playlist right now."
                )
            }
        }
    }

    fun persistPlaylist(generated: GeneratedMoodPlaylist, playNow: Boolean) {
        if (isSaving) return
        val excludedSet = excludedTrackIds.toSet()
        val matchedTracks = generated.trackIds
            .filter { it !in excludedSet }
            .mapNotNull { trackById[it] }
        if (matchedTracks.isEmpty()) return
        isSaving = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val newId = appContainer.createPlaylistUseCase(
                        name = generated.title,
                        description = generated.description
                    )
                    matchedTracks.forEach { t ->
                        appContainer.addToPlaylistUseCase(newId, t.id)
                    }
                }
                haptics.confirm()
                onPlaylistCreated(generated.title, matchedTracks, playNow)
                enterProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = if (reducedMotion) {
                        SonnetMotion.reducedFadeTween()
                    } else {
                        tween(durationMillis = 200, easing = SonnetMotion.StandardEasing)
                    }
                )
                onDismiss()
            } finally {
                isSaving = false
            }
        }
    }

    Dialog(
        onDismissRequest = ::requestDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = !isSaving,
            dismissOnClickOutside = false
        )
    ) {
        BackHandler(enabled = !isSaving) {
            requestDismiss()
        }

        val p = enterProgress.value

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = p
                    if (!reducedMotion) {
                        translationY = (1f - p) * size.height * 0.08f
                    }
                }
                .background(BgPrimary)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
            ) {
                // Clean top bar: smooth charcoal Liquid Glass Close button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 13.dp, end = 16.dp, top = 10.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassIconButton(
                        onClick = ::requestDismiss,
                        enabled = !isSaving,
                        modifier = Modifier.testTag("ai_playlist_close_button")
                    ) {
                        Icon(
                            imageVector = SonnetIcons.Close,
                            contentDescription = stringResource(R.string.library_create_playlist_close_cd),
                            tint = TextPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(scrollState)
                        .padding(top = 12.dp, bottom = 36.dp)
                ) {
                    // Big bold display title only (no eyebrow, no subtitle)
                    Text(
                        text = stringResource(R.string.ai_playlist_title),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 35.sp,
                            lineHeight = 40.sp,
                            letterSpacing = (-0.9).sp
                        ),
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    if (libraryTracks.isEmpty()) {
                        Surface(
                            color = Surface1,
                            shape = RoundedCornerShape(Radius4),
                            border = BorderStroke(1.dp, SeparatorColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.ai_playlist_empty_library),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                        return@Column
                    }

                    val isLoading = uiState is AiUiState.Loading
                    val canGenerate = moodPrompt.isNotBlank() && !isLoading && !isSaving

                    // Single minimalist textured Liquid Glass search-bar prompt pill
                    val leadingTint by animateColorAsState(
                        targetValue = if (isPromptFocused || moodPrompt.isNotBlank()) TextPrimary else TextSecondary,
                        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
                        label = "curator_pill_icon_tint"
                    )

                    LiquidGlassSurface(
                        shape = PillShape,
                        elevation = 10.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(54.dp)
                            .animatedFocusBorder(isFocused = isPromptFocused, shape = PillShape)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 18.dp, end = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = SonnetIcons.Gemini,
                                contentDescription = null,
                                tint = leadingTint,
                                modifier = Modifier.size(18.dp)
                            )

                            Spacer(modifier = Modifier.width(11.dp))

                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (moodPrompt.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.ai_playlist_prompt_placeholder),
                                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp),
                                        color = TextTertiary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = moodPrompt,
                                    onValueChange = { next ->
                                        val singleLine = next.replace("\n", " ")
                                        if (singleLine.length <= 240) {
                                            moodPrompt = singleLine
                                            if (singleLine.isBlank()) {
                                                selectedTemplateId = null
                                            }
                                        }
                                    },
                                    enabled = !isLoading && !isSaving,
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 15.5.sp,
                                        color = TextPrimary
                                    ),
                                    cursorBrush = SolidColor(TintBlue),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences,
                                        imeAction = ImeAction.Search
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onSearch = {
                                            if (canGenerate) generate(moodPrompt) else focusManager.clearFocus()
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { isPromptFocused = it.isFocused }
                                        .testTag("ai_playlist_prompt_input")
                                )
                            }

                            AnimatedVisibility(
                                visible = moodPrompt.isNotEmpty() && !isLoading,
                                enter = fadeIn(tween(140)),
                                exit = fadeOut(tween(110))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable(
                                            role = Role.Button,
                                            onClick = {
                                                haptics.tap()
                                                moodPrompt = ""
                                                selectedTemplateId = null
                                            }
                                        )
                                        .testTag("ai_playlist_clear_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = SonnetIcons.Close,
                                        contentDescription = stringResource(R.string.ai_playlist_clear),
                                        tint = TextSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(2.dp))

                            val sendInteraction = remember { MutableInteractionSource() }
                            val sendBg by animateColorAsState(
                                targetValue = when {
                                    isLoading -> Surface2
                                    canGenerate -> TextPrimary
                                    else -> Color.White.copy(alpha = 0.08f)
                                },
                                animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
                                label = "curator_send_bg"
                            )
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .sonnetPressScale(sendInteraction, scaleDown = 0.92f, enabled = canGenerate)
                                    .clip(CircleShape)
                                    .background(sendBg)
                                    .clickable(
                                        enabled = canGenerate,
                                        role = Role.Button,
                                        interactionSource = sendInteraction,
                                        indication = ripple(color = BgPrimary),
                                        onClick = {
                                            haptics.tap()
                                            generate(moodPrompt)
                                        }
                                    )
                                    .testTag("ai_playlist_generate_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        color = TextPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(17.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = SonnetIcons.ChevronRight,
                                        contentDescription = stringResource(R.string.ai_playlist_generate_cta),
                                        tint = if (canGenerate) BgPrimary else TextTertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Error / Generated Mix Preview
                    when (val current = uiState) {
                        is AiUiState.Error -> {
                            Spacer(modifier = Modifier.height(16.dp))
                            Surface(
                                color = Surface1,
                                shape = RoundedCornerShape(Radius4),
                                border = BorderStroke(1.dp, DangerColor.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                            ) {
                                Text(
                                    text = current.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DangerColor,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }

                        is AiUiState.Success -> {
                            Spacer(modifier = Modifier.height(22.dp))
                            GeneratedMixPreviewCard(
                                generated = current.data,
                                trackById = trackById,
                                excludedTrackIds = excludedTrackIds,
                                isSaving = isSaving,
                                onExcludeTrack = { id ->
                                    haptics.tap()
                                    if (id !in excludedTrackIds) excludedTrackIds = excludedTrackIds + id
                                },
                                onUndoExclude = {
                                    haptics.tap()
                                    if (excludedTrackIds.isNotEmpty()) excludedTrackIds = excludedTrackIds.dropLast(1)
                                },
                                onSave = { persistPlaylist(current.data, playNow = false) },
                                onSaveAndPlay = { persistPlaylist(current.data, playNow = true) },
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }

                        else -> Unit
                    }

                    Spacer(modifier = Modifier.height(30.dp))

                    // Single horizontal sliding row of large portrait player-style template cards
                    Text(
                        text = stringResource(R.string.ai_playlist_templates_heading),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp
                        ),
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    LazyRow(
                        state = carouselState,
                        flingBehavior = snapFling,
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_templates_carousel")
                    ) {
                        items(
                            items = templates,
                            key = { it.id }
                        ) { template ->
                            CuratorPortraitCard(
                                template = template,
                                selected = selectedTemplateId == template.id,
                                enabled = !isLoading && !isSaving,
                                onClick = {
                                    haptics.tap()
                                    selectedTemplateId = template.id
                                    moodPrompt = template.prompt
                                    if (scrollState.value > 0) {
                                        scope.launch { scrollState.animateScrollTo(0) }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GeneratedMixPreviewCard(
    generated: GeneratedMoodPlaylist,
    trackById: Map<Long, Track>,
    excludedTrackIds: List<Long>,
    isSaving: Boolean,
    onExcludeTrack: (Long) -> Unit,
    onUndoExclude: () -> Unit,
    onSave: () -> Unit,
    onSaveAndPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allMatched = remember(generated, trackById) {
        generated.trackIds.mapNotNull { trackById[it] }
    }
    val excludedSet = remember(excludedTrackIds) { excludedTrackIds.toSet() }
    val remaining = remember(allMatched, excludedSet) {
        allMatched.filter { it.id !in excludedSet }
    }
    val collageUris = remember(remaining) {
        remaining.mapNotNull { it.albumArtUri }.take(4)
    }
    val totalMinutes = remember(remaining) {
        (remaining.sumOf { it.durationMs.coerceAtLeast(0L) } / 60_000L).coerceAtLeast(0L)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            color = Surface1,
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
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlaylistArtwork(
                        artworkUris = collageUris,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(Radius3))
                            .border(0.75.dp, SeparatorColor, RoundedCornerShape(Radius3))
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = generated.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        val countLabel = if (remaining.size == 1) "1 song" else "${remaining.size} songs"
                        val meta = if (totalMinutes > 0L) "$countLabel • ${totalMinutes}m" else countLabel
                        Text(
                            text = meta,
                            style = MonoTextStyle.copy(fontSize = 12.sp),
                            color = TextSecondary
                        )
                    }
                    AnimatedVisibility(visible = excludedTrackIds.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(PillShape)
                                .background(TintBlue.copy(alpha = 0.16f))
                                .border(0.75.dp, TintBlue.copy(alpha = 0.36f), PillShape)
                                .clickable(role = Role.Button, onClick = onUndoExclude)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.playlist_edit_undo_count, excludedTrackIds.size),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TintBlue
                            )
                        }
                    }
                }

                if (generated.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = generated.description,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = SeparatorColor, thickness = 0.5.dp)

                allMatched.forEachIndexed { idx, track ->
                    val isVisible = track.id !in excludedSet
                    AnimatedVisibility(
                        visible = isVisible,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AlbumArt(
                                    uri = track.albumArtUri,
                                    maxSizePx = 128,
                                    modifier = Modifier
                                        .size(38.dp)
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
                                if (track.durationMs > 0L) {
                                    Text(
                                        text = formatTrackDuration(track.durationMs),
                                        style = MonoTextStyle.copy(fontSize = 11.sp),
                                        color = TextTertiary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable(
                                            enabled = !isSaving,
                                            role = Role.Button,
                                            onClick = { onExcludeTrack(track.id) }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Surface2),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(8.dp)
                                                .height(1.5.dp)
                                                .clip(PillShape)
                                                .background(TextSecondary)
                                        )
                                    }
                                }
                            }
                            val hasNext = allMatched.drop(idx + 1).any { it.id !in excludedSet }
                            if (hasNext) {
                                HorizontalDivider(
                                    color = SeparatorColor,
                                    thickness = 0.5.dp,
                                    modifier = Modifier.padding(start = 50.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val canSave = remaining.isNotEmpty() && !isSaving
            val saveInteraction = remember { MutableInteractionSource() }
            val savePlayInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = onSave,
                enabled = canSave,
                interactionSource = saveInteraction,
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Surface2,
                    contentColor = TextPrimary,
                    disabledContainerColor = Surface1,
                    disabledContentColor = TextTertiary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .sonnetPressScale(saveInteraction, scaleDown = 0.93f, enabled = canSave)
                    .testTag("ai_playlist_save_button")
            ) {
                Text(
                    text = stringResource(R.string.settings_save),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
            Button(
                onClick = onSaveAndPlay,
                enabled = canSave,
                interactionSource = savePlayInteraction,
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TextPrimary,
                    contentColor = BgPrimary,
                    disabledContainerColor = Surface1,
                    disabledContentColor = TextTertiary
                ),
                modifier = Modifier
                    .weight(1.25f)
                    .height(48.dp)
                    .sonnetPressScale(savePlayInteraction, scaleDown = 0.93f, enabled = canSave)
                    .testTag("ai_playlist_save_play_button")
            ) {
                Text(
                    text = stringResource(R.string.ai_playlist_save_and_play),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}
