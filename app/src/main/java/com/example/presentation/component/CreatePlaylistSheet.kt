package com.example.presentation.component

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.palette.graphics.Palette
import com.example.R
import com.example.domain.model.Track
import com.example.presentation.theme.BgPrimary
import com.example.presentation.theme.LiquidGlassIconButton
import com.example.presentation.theme.LiquidGlassSurface
import com.example.presentation.theme.LocalMotionSettings
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.PillShape
import com.example.presentation.theme.SeparatorColor
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.SonnetMotion
import com.example.presentation.theme.Surface1
import com.example.presentation.theme.Surface2
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TextTertiary
import com.example.presentation.theme.TintBlue
import com.example.presentation.theme.sonnetPressScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface DraftPlaylistCover {
    data object Auto : DraftPlaylistCover
    data class Preset(val preset: PlaylistCoverPreset) : DraftPlaylistCover
    data class ExistingPhoto(val uriString: String) : DraftPlaylistCover
    data class PickedPhoto(val uri: Uri) : DraftPlaylistCover
}

private val CoverCardShape = RoundedCornerShape(28.dp)
private val CoverRimBrush = Brush.linearGradient(
    colorStops = arrayOf(
        0.0f to Color.White.copy(alpha = 0.30f),
        0.45f to Color.White.copy(alpha = 0.08f),
        1.0f to Color.White.copy(alpha = 0.16f)
    )
)
private val DefaultAmbientColor = Color(0xFF4C515C)

private fun initialDraftCover(customCoverUri: String?): DraftPlaylistCover {
    val clean = customCoverUri?.takeIf { it.isNotBlank() } ?: return DraftPlaylistCover.Auto
    val preset = PlaylistCoverPresets.fromUri(clean)
    return if (preset != null) {
        DraftPlaylistCover.Preset(preset)
    } else {
        DraftPlaylistCover.ExistingPhoto(clean)
    }
}

@Composable
fun CreatePlaylistSheet(
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String, customCoverUri: String?) -> Unit
) {
    PlaylistEditorModal(
        isEditMode = false,
        onDismiss = onDismiss,
        onSave = { name, description, customCoverUri, _ ->
            onCreate(name, description, customCoverUri)
        }
    )
}

@Composable
fun PlaylistEditorModal(
    isEditMode: Boolean,
    initialName: String = "",
    initialDescription: String = "",
    initialCustomCoverUri: String? = null,
    tracks: List<Track> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, customCoverUri: String?, removedTrackIds: List<Long>) -> Unit,
    onRequestDelete: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    val scope = rememberCoroutineScope()

    val normalizedInitialCover = remember(initialCustomCoverUri) {
        initialCustomCoverUri?.takeIf { it.isNotBlank() }
    }
    var playlistName by remember(initialName) { mutableStateOf(initialName) }
    var description by remember(initialDescription) { mutableStateOf(initialDescription) }
    var selectedCover by remember(normalizedInitialCover) {
        mutableStateOf(initialDraftCover(normalizedInitialCover))
    }
    var removedTrackIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var extractedPhotoGlow by remember { mutableStateOf<Color?>(null) }
    var isTitleFocused by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val trimmedName = playlistName.trim()
    val trimmedDesc = description.trim()
    val coverChanged = when (val cover = selectedCover) {
        DraftPlaylistCover.Auto -> normalizedInitialCover != null
        is DraftPlaylistCover.Preset -> cover.preset.uri != normalizedInitialCover
        is DraftPlaylistCover.ExistingPhoto -> cover.uriString != normalizedInitialCover
        is DraftPlaylistCover.PickedPhoto -> true
    }
    val hasChanges = !isEditMode ||
        trimmedName != initialName.trim() ||
        trimmedDesc != initialDescription.trim() ||
        coverChanged ||
        removedTrackIds.isNotEmpty()
    val canConfirm = trimmedName.isNotEmpty() && hasChanges && !isSaving

    val titleFocusRequester = remember { FocusRequester() }
    val enterProgress = remember { Animatable(0f) }

    val remainingTrackArtworks = remember(tracks, removedTrackIds) {
        val removed = removedTrackIds.toSet()
        tracks.filter { it.id !in removed }.mapNotNull { it.albumArtUri }.take(4)
    }

    fun requestDismiss() {
        if (isSaving) return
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

    fun submitChanges() {
        if (!canConfirm) return
        isSaving = true
        focusManager.clearFocus()
        haptics.confirm()
        scope.launch {
            val persistedCoverUri = when (val cover = selectedCover) {
                DraftPlaylistCover.Auto -> null
                is DraftPlaylistCover.Preset -> cover.preset.uri
                is DraftPlaylistCover.ExistingPhoto -> cover.uriString
                is DraftPlaylistCover.PickedPhoto -> persistPickedPlaylistCover(context, cover.uri)
            }
            if (isEditMode && normalizedInitialCover != null && normalizedInitialCover != persistedCoverUri) {
                deleteInternalPlaylistCover(context, normalizedInitialCover)
            }
            onSave(trimmedName, trimmedDesc, persistedCoverUri, removedTrackIds)
            enterProgress.animateTo(
                targetValue = 0f,
                animationSpec = if (reducedMotion) {
                    SonnetMotion.reducedFadeTween()
                } else {
                    tween(durationMillis = 200, easing = SonnetMotion.StandardEasing)
                }
            )
            isSaving = false
            onDismiss()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            haptics.tap()
            selectedCover = DraftPlaylistCover.PickedPhoto(uri)
        }
    }

    fun openPhotoPicker() {
        if (isSaving) return
        focusManager.clearFocus()
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    LaunchedEffect(selectedCover) {
        val sampleUri: Uri? = when (val cover = selectedCover) {
            is DraftPlaylistCover.PickedPhoto -> cover.uri
            is DraftPlaylistCover.ExistingPhoto -> runCatching { Uri.parse(cover.uriString) }.getOrNull()
            else -> null
        }
        if (sampleUri == null) {
            extractedPhotoGlow = null
            return@LaunchedEffect
        }
        extractedPhotoGlow = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
                val bmp = context.contentResolver.openInputStream(sampleUri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                } ?: return@runCatching null
                val palette = Palette.from(bmp).clearFilters().generate()
                bmp.recycle()
                val argb = palette.getVibrantColor(
                    palette.getLightVibrantColor(
                        palette.getMutedColor(
                            palette.getDominantColor(0)
                        )
                    )
                )
                if (argb == 0) null else Color(argb)
            }.getOrNull()
        }
    }

    LaunchedEffect(Unit) {
        enterProgress.animateTo(
            targetValue = 1f,
            animationSpec = if (reducedMotion) {
                SonnetMotion.reducedFadeTween()
            } else {
                tween(durationMillis = 300, easing = SonnetMotion.StandardEasing)
            }
        )
        // Auto-focus keyboard only for brand-new playlists; keep Edit mode calm so cover & songs are immediately visible.
        if (!isEditMode) {
            delay(80L)
            runCatching { titleFocusRequester.requestFocus() }
        }
    }

    val targetGlowColor = when (val cover = selectedCover) {
        DraftPlaylistCover.Auto -> DefaultAmbientColor
        is DraftPlaylistCover.Preset -> cover.preset.ambientGlow
        is DraftPlaylistCover.ExistingPhoto, is DraftPlaylistCover.PickedPhoto -> extractedPhotoGlow ?: TintBlue
    }
    val ambientGlowColor by animateColorAsState(
        targetValue = targetGlowColor,
        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else tween(420),
        label = "playlist_studio_ambient_glow"
    )
    val underlineColor by animateColorAsState(
        targetValue = if (isTitleFocused) TintBlue else Color.White.copy(alpha = 0.22f),
        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
        label = "playlist_studio_underline"
    )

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
                .drawBehind {
                    val glowCenter = Offset(size.width * 0.5f, size.height * 0.28f)
                    val primaryRadius = size.minDimension * 0.88f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to ambientGlowColor.copy(alpha = 0.28f),
                                0.45f to ambientGlowColor.copy(alpha = 0.10f),
                                1.0f to Color.Transparent
                            ),
                            center = glowCenter,
                            radius = primaryRadius
                        ),
                        radius = primaryRadius,
                        center = glowCenter
                    )
                    val secondaryCenter = Offset(size.width * 0.34f, size.height * 0.20f)
                    val secondaryRadius = size.minDimension * 0.52f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ambientGlowColor.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = secondaryCenter,
                            radius = secondaryRadius
                        ),
                        radius = secondaryRadius,
                        center = secondaryCenter
                    )
                }
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
            ) {
                // Top action bar: Liquid Glass Close (left) + title + Liquid Glass Confirm (right)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 13.dp, end = 13.dp, top = 10.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassIconButton(
                        onClick = ::requestDismiss,
                        enabled = !isSaving,
                        modifier = Modifier.testTag("library_create_playlist_close")
                    ) {
                        Icon(
                            imageVector = SonnetIcons.Close,
                            contentDescription = stringResource(R.string.library_create_playlist_close_cd),
                            tint = TextPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Text(
                        text = stringResource(
                            if (isEditMode) R.string.playlist_edit_title else R.string.library_create_playlist_title
                        ),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextSecondary
                    )

                    LiquidGlassIconButton(
                        onClick = ::submitChanges,
                        enabled = canConfirm,
                        accented = canConfirm,
                        modifier = Modifier.testTag("library_create_playlist_confirm")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = TintBlue
                            )
                        } else {
                            Icon(
                                imageVector = SonnetIcons.Check,
                                contentDescription = stringResource(
                                    if (isEditMode) R.string.playlist_edit_save_cd else R.string.library_create_playlist_confirm_cd
                                ),
                                tint = if (canConfirm) TintBlue else TextTertiary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Centered studio scroll body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(if (isEditMode) 20.dp else 28.dp))

                    // Hero cover card
                    val coverInteraction = remember { MutableInteractionSource() }
                    val isAutoEmpty = selectedCover is DraftPlaylistCover.Auto && remainingTrackArtworks.isEmpty()
                    Box(
                        modifier = Modifier
                            .size(216.dp)
                            .sonnetPressScale(coverInteraction, scaleDown = 0.96f, enabled = !isSaving)
                            .border(1.dp, Color(0x88000000), CoverCardShape)
                            .clip(CoverCardShape)
                            .clickable(
                                enabled = !isSaving,
                                role = Role.Button,
                                interactionSource = coverInteraction,
                                indication = ripple(color = Color.White),
                                onClick = ::openPhotoPicker
                            )
                            .testTag("library_create_playlist_cover_card"),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = selectedCover,
                            transitionSpec = {
                                fadeIn(tween(260)) togetherWith fadeOut(tween(220))
                            },
                            label = "playlist_studio_cover_preview",
                            modifier = Modifier.fillMaxSize()
                        ) { cover ->
                            when (cover) {
                                DraftPlaylistCover.Auto -> {
                                    if (remainingTrackArtworks.isNotEmpty()) {
                                        PlaylistArtwork(
                                            artworkUris = remainingTrackArtworks,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        AutoCoverPlaceholder()
                                    }
                                }
                                is DraftPlaylistCover.Preset -> {
                                    PlaylistPresetArtwork(
                                        preset = cover.preset,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                is DraftPlaylistCover.ExistingPhoto -> {
                                    AlbumArt(
                                        uri = cover.uriString,
                                        maxSizePx = 512,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                is DraftPlaylistCover.PickedPhoto -> {
                                    AlbumArt(
                                        uri = cover.uri.toString(),
                                        maxSizePx = 512,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(width = 1.dp, brush = CoverRimBrush, shape = CoverCardShape)
                        )

                        androidx.compose.animation.AnimatedVisibility(
                            visible = isAutoEmpty,
                            enter = scaleIn(SonnetMotion.iconPopSpring()) + fadeIn(tween(200)),
                            exit = scaleOut(tween(150)) + fadeOut(tween(150))
                        ) {
                            LiquidGlassSurface(
                                modifier = Modifier.size(62.dp),
                                shape = CircleShape,
                                elevation = 8.dp
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = SonnetIcons.Camera,
                                        contentDescription = stringResource(R.string.library_create_playlist_choose_photo),
                                        tint = TextPrimary,
                                        modifier = Modifier.size(25.dp)
                                    )
                                }
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = !isAutoEmpty,
                            enter = scaleIn(SonnetMotion.iconPopSpring()) + fadeIn(tween(200)),
                            exit = scaleOut(tween(150)) + fadeOut(tween(150)),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                        ) {
                            LiquidGlassSurface(
                                modifier = Modifier.size(38.dp),
                                shape = CircleShape,
                                elevation = 6.dp
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = SonnetIcons.Camera,
                                        contentDescription = stringResource(R.string.library_create_playlist_change_photo),
                                        tint = TextPrimary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Contextual action pills when a custom photo or preset is active
                    Box(
                        modifier = Modifier
                            .height(42.dp)
                            .padding(top = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = selectedCover !is DraftPlaylistCover.Auto,
                            enter = fadeIn(tween(180)),
                            exit = fadeOut(tween(140))
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CoverMicroPill(
                                    label = stringResource(R.string.library_create_playlist_change_photo),
                                    onClick = ::openPhotoPicker,
                                    testTag = "library_create_playlist_change_photo"
                                )
                                CoverMicroPill(
                                    label = stringResource(R.string.library_create_playlist_reset_cover),
                                    onClick = {
                                        haptics.tap()
                                        selectedCover = DraftPlaylistCover.Auto
                                    },
                                    testTag = "library_create_playlist_reset_cover"
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Curated gradient swatches + Auto collage option
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item(key = "swatch_auto") {
                            AutoCoverSwatch(
                                selected = selectedCover is DraftPlaylistCover.Auto,
                                label = stringResource(R.string.library_create_playlist_cover_auto),
                                onClick = {
                                    haptics.tap()
                                    selectedCover = DraftPlaylistCover.Auto
                                }
                            )
                        }
                        items(
                            items = PlaylistCoverPresets.all,
                            key = { "swatch_${it.id}" }
                        ) { preset ->
                            val isSelected = (selectedCover as? DraftPlaylistCover.Preset)?.preset?.id == preset.id
                            PresetCoverSwatch(
                                preset = preset,
                                selected = isSelected,
                                onClick = {
                                    haptics.tap()
                                    selectedCover = DraftPlaylistCover.Preset(preset)
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(30.dp))

                    // Centered display-style Playlist Title + animated hairline underline
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (playlistName.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.library_create_playlist_label),
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                    ),
                                    color = TextTertiary,
                                    maxLines = 1
                                )
                            }
                            BasicTextField(
                                value = playlistName,
                                onValueChange = { if (it.length <= 60) playlistName = it },
                                singleLine = true,
                                enabled = !isSaving,
                                textStyle = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                    textAlign = TextAlign.Center
                                ),
                                cursorBrush = SolidColor(TintBlue),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(titleFocusRequester)
                                    .onFocusChanged { isTitleFocused = it.isFocused }
                                    .testTag("library_create_playlist_input")
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isTitleFocused) 1.5.dp else 1.dp)
                                .background(
                                    brush = Brush.horizontalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color.Transparent,
                                            0.12f to underlineColor,
                                            0.88f to underlineColor,
                                            1.0f to Color.Transparent
                                        )
                                    )
                                )
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (description.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.library_create_playlist_desc_placeholder),
                                    style = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.Center),
                                    color = TextTertiary.copy(alpha = 0.85f),
                                    maxLines = 1
                                )
                            }
                            BasicTextField(
                                value = description,
                                onValueChange = { if (it.length <= 120) description = it },
                                maxLines = 2,
                                enabled = !isSaving,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                ),
                                cursorBrush = SolidColor(TintBlue),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (canConfirm && !isEditMode) {
                                            submitChanges()
                                        } else {
                                            focusManager.clearFocus()
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("library_create_playlist_description_input")
                            )
                        }
                    }

                    // Inline staged song removal section (Edit mode only)
                    if (isEditMode && tracks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(28.dp))
                        EditPlaylistSongsSection(
                            allTracks = tracks,
                            removedTrackIds = removedTrackIds,
                            enabled = !isSaving,
                            onRemoveTrack = { trackId ->
                                if (trackId !in removedTrackIds) {
                                    removedTrackIds = removedTrackIds + trackId
                                }
                            },
                            onUndoLastRemoval = {
                                if (removedTrackIds.isNotEmpty()) {
                                    removedTrackIds = removedTrackIds.dropLast(1)
                                }
                            }
                        )
                    }

                    // Safely separated destructive Delete Playlist trigger (Edit mode only)
                    if (isEditMode && onRequestDelete != null) {
                        Spacer(modifier = Modifier.height(28.dp))
                        EditPlaylistDeleteFooter(
                            enabled = !isSaving,
                            onDeleteClick = onRequestDelete
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoCoverPlaceholder() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val minDim = size.minDimension

        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF2B2B2F),
                    0.55f to Color(0xFF1E1E22),
                    1.0f to Color(0xFF151518)
                )
            )
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.10f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.28f, size.height * 0.20f),
                radius = minDim * 0.72f
            ),
            radius = minDim * 0.72f,
            center = Offset(size.width * 0.28f, size.height * 0.20f)
        )

        val strokePx = 1.dp.toPx()
        val ringRatios = floatArrayOf(0.42f, 0.34f, 0.26f)
        val ringAlphas = floatArrayOf(0.065f, 0.05f, 0.045f)
        for (i in ringRatios.indices) {
            drawCircle(
                color = Color.White.copy(alpha = ringAlphas[i]),
                radius = minDim * ringRatios[i],
                center = center,
                style = Stroke(width = strokePx)
            )
        }
    }
}

@Composable
private fun CoverMicroPill(
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .sonnetPressScale(interaction, scaleDown = 0.94f)
            .clip(PillShape)
            .background(Surface1.copy(alpha = 0.85f))
            .border(0.75.dp, SeparatorColor, PillShape)
            .clickable(
                role = Role.Button,
                interactionSource = interaction,
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = TextSecondary
        )
    }
}

@Composable
private fun AutoCoverSwatch(
    selected: Boolean,
    label: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .sonnetPressScale(interaction, scaleDown = 0.92f)
            .clickable(
                role = Role.Button,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .testTag("library_cover_swatch_auto")
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) TintBlue else Color.Transparent,
                    shape = CircleShape
                )
                .padding(3.dp)
                .clip(CircleShape)
                .background(Surface2)
                .border(0.75.dp, Color.White.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = SonnetIcons.Grid,
                contentDescription = label,
                tint = if (selected) TextPrimary else TextSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) TextPrimary else TextTertiary
        )
    }
}

@Composable
private fun PresetCoverSwatch(
    preset: PlaylistCoverPreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .sonnetPressScale(interaction, scaleDown = 0.92f)
            .clickable(
                role = Role.Button,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .testTag("library_cover_swatch_${preset.id}")
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) TintBlue else Color.Transparent,
                    shape = CircleShape
                )
                .padding(3.dp)
                .clip(CircleShape)
                .border(0.75.dp, Color.White.copy(alpha = 0.22f), CircleShape)
        ) {
            PlaylistPresetArtwork(
                preset = preset,
                showGrooves = false,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = preset.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) TextPrimary else TextTertiary
        )
    }
}
