package com.example.presentation.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.presentation.theme.DangerColor
import com.example.presentation.theme.LiquidGlassSurface
import com.example.presentation.theme.LocalMotionSettings
import com.example.presentation.theme.Radius4
import com.example.presentation.theme.SeparatorColor
import com.example.presentation.theme.SonnetHapticType
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.SonnetMotion
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TintBlue
import com.example.presentation.theme.sonnetClickable

data class SonnetFrostedMenuOption(
    val label: String,
    val selected: Boolean = false,
    val isDestructive: Boolean = false,
    val leadingIcon: ImageVector? = null,
    val testTag: String? = null,
    val onClick: () -> Unit
)

@Composable
fun SonnetFrostedMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    options: List<SonnetFrostedMenuOption>,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    val density = LocalDensity.current
    val transitionState = remember { MutableTransitionState(false) }

    LaunchedEffect(expanded) {
        transitionState.targetState = expanded
    }

    if (transitionState.currentState || transitionState.targetState) {
        Popup(
            alignment = Alignment.TopEnd,
            offset = IntOffset(0, with(density) { 48.dp.roundToPx() }),
            onDismissRequest = onDismissRequest,
            properties = PopupProperties(focusable = true)
        ) {
            AnimatedVisibility(
                visibleState = transitionState,
                enter = if (reducedMotion) {
                    fadeIn(SonnetMotion.reducedFadeTween())
                } else {
                    scaleIn(
                        initialScale = 0.88f,
                        transformOrigin = TransformOrigin(1f, 0f),
                        animationSpec = SonnetMotion.flexSpring()
                    ) + fadeIn(tween(140))
                },
                exit = if (reducedMotion) {
                    fadeOut(SonnetMotion.reducedFadeTween())
                } else {
                    scaleOut(
                        targetScale = 0.90f,
                        transformOrigin = TransformOrigin(1f, 0f),
                        animationSpec = tween(140)
                    ) + fadeOut(tween(120))
                }
            ) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(Radius4),
                    elevation = 18.dp,
                    modifier = modifier
                        .padding(top = 4.dp, end = 4.dp)
                        .widthIn(min = 196.dp, max = 240.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        options.forEachIndexed { index, option ->
                            val rowModifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .sonnetClickable(
                                    scaleDown = 0.98f,
                                    hapticType = SonnetHapticType.TAP,
                                    role = Role.Button
                                ) {
                                    option.onClick()
                                    onDismissRequest()
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .let { if (option.testTag != null) it.testTag(option.testTag) else it }

                            val contentTint = when {
                                option.isDestructive -> DangerColor
                                option.selected -> TintBlue
                                else -> TextPrimary
                            }
                            Row(
                                modifier = rowModifier,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (option.leadingIcon != null) {
                                    Icon(
                                        imageVector = option.leadingIcon,
                                        contentDescription = null,
                                        tint = contentTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                }

                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (option.selected || option.isDestructive) {
                                            FontWeight.SemiBold
                                        } else {
                                            FontWeight.Medium
                                        }
                                    ),
                                    color = contentTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                if (option.selected) {
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Icon(
                                        imageVector = SonnetIcons.Check,
                                        contentDescription = "Selected",
                                        tint = TintBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            if (index < options.lastIndex) {
                                HorizontalDivider(
                                    color = SeparatorColor,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
