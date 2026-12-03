package com.example.presentation.component

import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TextTertiary
import com.example.presentation.theme.TintBlue
import com.example.presentation.theme.animatedFocusBorder
import com.example.presentation.theme.sonnetPressScale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Shared Sonnet spring-animated bottom sheet container matching the Equalizer sheet's
 * dark monochrome Surface1 chrome, drag handle, IME/nav padding, and crisp spring physics.
 */
@Composable
fun SonnetBottomSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.(requestDismiss: () -> Unit) -> Unit
) {
    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    val coroutineScope = rememberCoroutineScope()

    var isVisible by remember { mutableStateOf(false) }
    var isDismissing by remember { mutableStateOf(false) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val dismissDragThresholdPx = with(density) { 88.dp.toPx() }

    LaunchedEffect(Unit) {
        isVisible = true
    }

    fun requestDismiss() {
        if (isDismissing) return
        isDismissing = true
        coroutineScope.launch {
            isVisible = false
            delay(if (reducedMotion) 110L else 210L)
            onDismiss()
        }
    }

    val animatedDragY by animateFloatAsState(
        targetValue = if (isDragging) dragOffsetY else 0f,
        animationSpec = if (isDragging || reducedMotion) snap() else SonnetMotion.flexSpring(),
        label = "sonnet_sheet_drag_y"
    )

    val scrimAlpha by animateFloatAsState(
        targetValue = if (isVisible) 0.68f else 0f,
        animationSpec = tween(if (reducedMotion) 110 else 210),
        label = "sonnet_sheet_scrim"
    )

    Dialog(
        onDismissRequest = { requestDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.let { window ->
                WindowCompat.setDecorFitsSystemWindows(window, false)
                @Suppress("DEPRECATION")
                window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { requestDismiss() }
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .imePadding(),
                contentAlignment = Alignment.BottomCenter
            ) {
                AnimatedVisibility(
                    visible = isVisible,
                    enter = if (reducedMotion) {
                        fadeIn(SonnetMotion.reducedFadeTween())
                    } else {
                        slideInVertically(
                            initialOffsetY = { it },
                            animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f)
                        ) + fadeIn(tween(180))
                    },
                    exit = if (reducedMotion) {
                        fadeOut(SonnetMotion.reducedFadeTween())
                    } else {
                        slideOutVertically(
                            targetOffsetY = { it },
                            animationSpec = tween(210, easing = FastOutSlowInEasing)
                        ) + fadeOut(tween(150))
                    }
                ) {
                    val sheetShape = RoundedCornerShape(topStart = Radius5, topEnd = Radius5)
                    Surface(
                        modifier = modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .graphicsLayer {
                                translationY = if (reducedMotion) 0f else animatedDragY
                            }
                            .clip(sheetShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            ),
                        color = Surface1,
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
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures(
                                        onDragEnd = {
                                            isDragging = false
                                            if (dragOffsetY >= dismissDragThresholdPx) {
                                                haptics.tap()
                                                requestDismiss()
                                            } else {
                                                dragOffsetY = 0f
                                            }
                                        },
                                        onDragCancel = {
                                            isDragging = false
                                            dragOffsetY = 0f
                                        },
                                        onVerticalDrag = { _, dragAmount ->
                                            isDragging = true
                                            dragOffsetY = (dragOffsetY + dragAmount).coerceAtLeast(0f)
                                        }
                                    )
                                }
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

                        content { requestDismiss() }
                        }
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
