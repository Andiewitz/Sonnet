package com.example.presentation.component

import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.presentation.theme.LocalMotionSettings
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.Radius3
import com.example.presentation.theme.Radius5
import com.example.presentation.theme.SeparatorColor
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.SonnetMotion
import com.example.presentation.theme.Surface1
import com.example.presentation.theme.Surface2
import com.example.presentation.theme.SurfaceSheet
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TextTertiary
import com.example.presentation.theme.TintBlue
import com.example.presentation.theme.animatedFocusBorder
import com.example.presentation.theme.sonnetPressScale
import kotlinx.coroutines.launch

/**
 * In-window overlay host so bottom sheets and modal sheets render immediately in the root
 * Activity window (0ms Dialog/PhoneWindow cold-start delay) and release touch interception
 * the instant dismiss begins.
 */
class SonnetOverlayHostState {
    internal class OverlayEntry(
        val key: Any,
        content: @Composable () -> Unit
    ) {
        var content by mutableStateOf(content)
        var isDismissing by mutableStateOf(false)
    }

    internal val entries = mutableStateListOf<OverlayEntry>()

    internal fun contains(key: Any): Boolean = entries.any { it.key == key }

    internal fun upsert(key: Any, content: @Composable () -> Unit): OverlayEntry {
        val existing = entries.firstOrNull { it.key == key }
        if (existing != null) {
            existing.content = content
            return existing
        }
        val created = OverlayEntry(key, content)
        entries.add(created)
        return created
    }

    internal fun markDismissing(key: Any) {
        entries.firstOrNull { it.key == key }?.isDismissing = true
    }

    internal fun remove(key: Any) {
        entries.removeAll { it.key == key }
    }
}

val LocalSonnetOverlayHost = staticCompositionLocalOf<SonnetOverlayHostState?> { null }

internal val LocalSonnetSheetImmediateDismiss = staticCompositionLocalOf<(() -> Unit)?> { null }

@Composable
fun SonnetOverlayHostContainer(
    hostState: SonnetOverlayHostState,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        hostState.entries.forEach { entry ->
            key(entry.key) {
                entry.content()
            }
        }
    }
}

private class SheetSlotState(
    initialModifier: Modifier,
    initialOnDismiss: () -> Unit,
    initialContent: @Composable ColumnScope.(requestDismiss: () -> Unit) -> Unit
) {
    var sheetModifier by mutableStateOf(initialModifier)
    var onDismiss by mutableStateOf(initialOnDismiss)
    var content by mutableStateOf(initialContent)
    var isDismissing by mutableStateOf(false)
}

/**
 * Shared Sonnet bottom sheet container driven by zero-recomposition GPU layers
 * and Apple's iOS sheet curve (0.32, 0.72, 0, 1) at 380ms enter / 320ms exit.
 */
@Composable
fun SonnetBottomSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.(requestDismiss: () -> Unit) -> Unit
) {
    val overlayHost = LocalSonnetOverlayHost.current
    if (overlayHost != null) {
        val entryKey = remember { Any() }
        val slot = remember { SheetSlotState(modifier, onDismiss, content) }

        if (!slot.isDismissing) {
            SideEffect {
                if (!slot.isDismissing) {
                    slot.sheetModifier = modifier
                    slot.onDismiss = onDismiss
                    slot.content = content
                    if (!overlayHost.contains(entryKey)) {
                        overlayHost.upsert(entryKey) {
                            SonnetBottomSheetOverlayBody(
                                slot = slot,
                                onFinishRemove = { overlayHost.remove(entryKey) }
                            )
                        }
                    }
                }
            }
        }

        DisposableEffect(overlayHost, entryKey) {
            onDispose {
                if (!slot.isDismissing) {
                    overlayHost.remove(entryKey)
                }
            }
        }
    } else {
        val slot = remember { SheetSlotState(modifier, onDismiss, content) }
        SideEffect {
            if (!slot.isDismissing) {
                slot.sheetModifier = modifier
                slot.onDismiss = onDismiss
                slot.content = content
            }
        }

        Dialog(
            onDismissRequest = {
                if (!slot.isDismissing) {
                    slot.isDismissing = true
                    slot.onDismiss()
                }
            },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
            DisposableEffect(dialogWindow) {
                dialogWindow?.let { window ->
                    WindowCompat.setDecorFitsSystemWindows(window, false)
                    window.setWindowAnimations(0)
                    window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                    @Suppress("DEPRECATION")
                    window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                }
                onDispose { }
            }

            SonnetBottomSheetOverlayBody(
                slot = slot,
                onFinishRemove = { slot.onDismiss() },
                dismissAfterAnimation = true
            )
        }
    }
}

private class FullscreenOverlaySlotState(
    initialOnDismiss: () -> Unit,
    initialDismissEnabled: Boolean,
    initialContent: @Composable (isDismissing: Boolean, enterProgress: Float, requestDismiss: () -> Unit) -> Unit
) {
    var onDismiss by mutableStateOf(initialOnDismiss)
    var dismissEnabled by mutableStateOf(initialDismissEnabled)
    var content by mutableStateOf(initialContent)
    var isDismissing by mutableStateOf(false)
}

/**
 * Fullscreen modal overlay rendered inside [LocalSonnetOverlayHost] with zero Dialog cold-start
 * latency, Apple's iOS sheet enter/exit curve, and non-blocking dismiss. Falls back to [Dialog]
 * when no overlay host is provided.
 */
@Composable
fun SonnetFullscreenOverlay(
    onDismiss: () -> Unit,
    dismissEnabled: Boolean = true,
    content: @Composable (isDismissing: Boolean, enterProgress: Float, requestDismiss: () -> Unit) -> Unit
) {
    val overlayHost = LocalSonnetOverlayHost.current
    if (overlayHost != null) {
        val entryKey = remember { Any() }
        val slot = remember { FullscreenOverlaySlotState(onDismiss, dismissEnabled, content) }

        if (!slot.isDismissing) {
            SideEffect {
                if (!slot.isDismissing) {
                    slot.onDismiss = onDismiss
                    slot.dismissEnabled = dismissEnabled
                    slot.content = content
                    if (!overlayHost.contains(entryKey)) {
                        overlayHost.upsert(entryKey) {
                            SonnetFullscreenOverlayBody(
                                slot = slot,
                                onFinishRemove = { overlayHost.remove(entryKey) },
                                dismissAfterAnimation = false
                            )
                        }
                    }
                }
            }
        }

        DisposableEffect(overlayHost, entryKey) {
            onDispose {
                if (!slot.isDismissing) {
                    overlayHost.remove(entryKey)
                }
            }
        }
    } else {
        val slot = remember { FullscreenOverlaySlotState(onDismiss, dismissEnabled, content) }
        SideEffect {
            if (!slot.isDismissing) {
                slot.onDismiss = onDismiss
                slot.dismissEnabled = dismissEnabled
                slot.content = content
            }
        }

        val requestDismissHolder = remember { mutableStateOf<(() -> Unit)?>(null) }

        Dialog(
            onDismissRequest = { requestDismissHolder.value?.invoke() },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
                dismissOnBackPress = dismissEnabled,
                dismissOnClickOutside = false
            )
        ) {
            val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
            DisposableEffect(dialogWindow) {
                dialogWindow?.let { window ->
                    WindowCompat.setDecorFitsSystemWindows(window, false)
                    window.setWindowAnimations(0)
                    window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                    @Suppress("DEPRECATION")
                    window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                }
                onDispose { }
            }

            SonnetFullscreenOverlayBody(
                slot = slot,
                onFinishRemove = { slot.onDismiss() },
                dismissAfterAnimation = true,
                onRegisterRequestDismiss = { requestDismissHolder.value = it }
            )
        }
    }
}

@Composable
private fun SonnetFullscreenOverlayBody(
    slot: FullscreenOverlaySlotState,
    onFinishRemove: () -> Unit,
    dismissAfterAnimation: Boolean,
    onRegisterRequestDismiss: ((() -> Unit) -> Unit)? = null
) {
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    val coroutineScope = rememberCoroutineScope()
    val enterProgress = remember { Animatable(0f) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        enterProgress.animateTo(
            targetValue = 1f,
            animationSpec = if (reducedMotion) {
                SonnetMotion.reducedFadeTween()
            } else {
                SonnetMotion.appleSheetEnterTween()
            }
        )
    }

    fun requestDismiss() {
        if (slot.isDismissing || !slot.dismissEnabled) return
        slot.isDismissing = true
        if (!dismissAfterAnimation) {
            slot.onDismiss()
        }
        coroutineScope.launch {
            enterProgress.animateTo(
                targetValue = 0f,
                animationSpec = if (reducedMotion) {
                    SonnetMotion.reducedFadeTween()
                } else {
                    SonnetMotion.appleSheetExitTween()
                }
            )
            onFinishRemove()
        }
    }

    SideEffect {
        onRegisterRequestDismiss?.invoke(::requestDismiss)
    }

    BackHandler(enabled = !slot.isDismissing && slot.dismissEnabled) {
        requestDismiss()
    }

    slot.content(slot.isDismissing, enterProgress.value, ::requestDismiss)
}

@Composable
private fun SonnetBottomSheetOverlayBody(
    slot: SheetSlotState,
    onFinishRemove: () -> Unit,
    dismissAfterAnimation: Boolean = false
) {
    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    val coroutineScope = rememberCoroutineScope()

    val sheetProgress = remember { Animatable(0f) }
    val dragOffsetY = remember { Animatable(0f) }

    var isDragging by remember { mutableStateOf(false) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var sheetHeightPx by remember { mutableFloatStateOf(0f) }
    var hasStartedEnter by remember { mutableStateOf(false) }
    var dismissStartDragY by remember { mutableFloatStateOf(0f) }

    val isDismissing = slot.isDismissing
    val density = LocalDensity.current
    val dismissDragThresholdPx = with(density) { 88.dp.toPx() }

    fun requestDismiss(startDragY: Float = if (isDragging) dragOffsetPx else dragOffsetY.value) {
        if (slot.isDismissing) return
        slot.isDismissing = true
        isDragging = false
        dismissStartDragY = startDragY
        if (!dismissAfterAnimation) {
            // Notify caller immediately so UI state & touch targets unlock on frame 0
            slot.onDismiss()
        }
        coroutineScope.launch {
            sheetProgress.animateTo(
                targetValue = 0f,
                animationSpec = if (reducedMotion) {
                    SonnetMotion.reducedFadeTween()
                } else {
                    SonnetMotion.appleSheetExitTween()
                }
            )
            onFinishRemove()
        }
    }

    fun dismissImmediately() {
        if (slot.isDismissing) return
        slot.isDismissing = true
        isDragging = false
        if (!dismissAfterAnimation) {
            slot.onDismiss()
        }
        onFinishRemove()
    }

    BackHandler(enabled = !isDismissing) {
        requestDismiss()
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Pure GPU-driven backdrop scrim; stops intercepting touches immediately when dismissing
        val scrimClickModifier = if (!isDismissing) {
            Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { requestDismiss() }
            )
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val h = sheetHeightPx
                    val currentDrag = if (isDragging) dragOffsetPx else dragOffsetY.value
                    val dragFade = if (!isDismissing && h > 0f) {
                        1f - (currentDrag / h).coerceIn(0f, 1f)
                    } else {
                        1f
                    }
                    alpha = 0.68f * sheetProgress.value * dragFade
                }
                .background(Color.Black)
                .then(scrimClickModifier)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            val sheetShape = RoundedCornerShape(topStart = Radius5, topEnd = Radius5)
            val sheetClickInterceptor = if (!isDismissing) {
                Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
            } else {
                Modifier
            }
            val dragModifier = if (!isDismissing) {
                Modifier.pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            if (slot.isDismissing) return@detectVerticalDragGestures
                            dragOffsetPx = dragOffsetY.value
                            isDragging = true
                            coroutineScope.launch { dragOffsetY.stop() }
                        },
                        onDragEnd = {
                            if (slot.isDismissing) return@detectVerticalDragGestures
                            val releaseY = dragOffsetPx
                            isDragging = false
                            if (releaseY >= dismissDragThresholdPx) {
                                haptics.tap()
                                requestDismiss(startDragY = releaseY)
                            } else {
                                coroutineScope.launch {
                                    dragOffsetY.snapTo(releaseY)
                                    dragOffsetY.animateTo(
                                        targetValue = 0f,
                                        animationSpec = if (reducedMotion) {
                                            SonnetMotion.reducedFadeTween()
                                        } else {
                                            SonnetMotion.appleSheetExitTween()
                                        }
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            if (slot.isDismissing) return@detectVerticalDragGestures
                            val releaseY = dragOffsetPx
                            isDragging = false
                            coroutineScope.launch {
                                dragOffsetY.snapTo(releaseY)
                                dragOffsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = if (reducedMotion) {
                                        SonnetMotion.reducedFadeTween()
                                    } else {
                                        SonnetMotion.appleSheetExitTween()
                                    }
                                )
                            }
                        },
                        onVerticalDrag = { _, dragAmount ->
                            if (slot.isDismissing) return@detectVerticalDragGestures
                            dragOffsetPx = (dragOffsetPx + dragAmount).coerceAtLeast(0f)
                        }
                    )
                }
            } else {
                Modifier
            }

            Surface(
                modifier = slot.sheetModifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .onSizeChanged { size ->
                        val measured = size.height.toFloat()
                        if (measured > 0f) {
                            if (sheetHeightPx != measured) {
                                sheetHeightPx = measured
                            }
                            if (!hasStartedEnter && !slot.isDismissing) {
                                hasStartedEnter = true
                                coroutineScope.launch {
                                    sheetProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = if (reducedMotion) {
                                            SonnetMotion.reducedFadeTween()
                                        } else {
                                            SonnetMotion.appleSheetEnterTween()
                                        }
                                    )
                                }
                            }
                        }
                    }
                    .graphicsLayer {
                        val h = sheetHeightPx
                        if (h <= 0f) {
                            alpha = 0f
                        } else {
                            val p = sheetProgress.value
                            val currentDrag = if (isDragging) dragOffsetPx else dragOffsetY.value
                            if (reducedMotion) {
                                alpha = p
                                translationY = currentDrag
                            } else {
                                alpha = 1f
                                translationY = if (isDismissing) {
                                    val travel = (h - dismissStartDragY).coerceAtLeast(0f)
                                    dismissStartDragY + (1f - p) * travel
                                } else {
                                    (1f - p) * h + currentDrag
                                }
                            }
                        }
                    }
                    .clip(sheetShape)
                    .then(sheetClickInterceptor),
                color = SurfaceSheet,
                shape = sheetShape,
                border = BorderStroke(1.dp, SeparatorColor)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    // Swipe-down drag handle
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(dragModifier)
                            .padding(top = 12.dp, bottom = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(TextTertiary.copy(alpha = 0.55f))
                        )
                    }

                    CompositionLocalProvider(LocalSonnetSheetImmediateDismiss provides ::dismissImmediately) {
                        slot.content.invoke(this) { requestDismiss() }
                    }
                }
            }
        }
    }
}

@Composable
fun SonnetSheetHeader(
    title: String,
    subtitle: String? = null,
    onCloseClick: () -> Unit,
    leadingAction: (@Composable () -> Unit)? = null,
    closeButtonTestTag: String = "sheet_close_button",
    modifier: Modifier = Modifier
) {
    val haptics = LocalSonnetHaptics.current
    val closeInteraction = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = if (leadingAction != null) 8.dp else 20.dp, end = 12.dp, top = 6.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingAction != null) {
                leadingAction()
                Spacer(modifier = Modifier.width(4.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        IconButton(
            onClick = {
                haptics.tap()
                onCloseClick()
            },
            interactionSource = closeInteraction,
            modifier = Modifier
                .size(48.dp)
                .sonnetPressScale(closeInteraction, scaleDown = 0.88f)
                .testTag(closeButtonTestTag)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Surface1),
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
}

@Composable
fun SonnetSheetTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    inputTestTag: String = "sheet_text_input"
) {
    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    var isFocused by remember { mutableStateOf(false) }
    val fieldShape = RoundedCornerShape(Radius3)

    val fieldModifier = modifier
        .fillMaxWidth()
        .heightIn(min = 52.dp)
        .let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
        .onFocusChanged { isFocused = it.isFocused }
        .animatedFocusBorder(
            isFocused = isFocused,
            shape = fieldShape,
            focusedColor = TintBlue,
            unfocusedColor = SeparatorColor
        )
        .testTag(inputTestTag)

    TextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                text = placeholder,
                color = TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        trailingIcon = {
            AnimatedVisibility(
                visible = value.isNotEmpty(),
                enter = if (reducedMotion) {
                    fadeIn(SonnetMotion.reducedFadeTween())
                } else {
                    scaleIn(SonnetMotion.iconPopSpring()) + fadeIn(SonnetMotion.stateTween())
                },
                exit = if (reducedMotion) {
                    fadeOut(SonnetMotion.reducedFadeTween())
                } else {
                    scaleOut(SonnetMotion.pressSpring()) + fadeOut(SonnetMotion.reducedFadeTween())
                }
            ) {
                val clearInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = {
                        haptics.tap()
                        onValueChange("")
                    },
                    interactionSource = clearInteraction,
                    modifier = Modifier.sonnetPressScale(clearInteraction, scaleDown = 0.88f)
                ) {
                    Icon(
                        imageVector = SonnetIcons.Close,
                        contentDescription = "Clear",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        },
        singleLine = true,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Surface2,
            unfocusedContainerColor = Surface2,
            disabledContainerColor = Surface2,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            cursorColor = TintBlue
        ),
        shape = fieldShape,
        modifier = fieldModifier
    )
}
