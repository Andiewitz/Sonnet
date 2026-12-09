package com.example.presentation.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.presentation.theme.LocalMotionSettings
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.MonoTextStyle
import com.example.presentation.theme.OnTintSolid
import com.example.presentation.theme.PillShape
import com.example.presentation.theme.Radius3
import com.example.presentation.theme.SeparatorColor
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.SonnetMotion
import com.example.presentation.theme.Surface2
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TintBlue
import com.example.presentation.theme.TintSolid
import com.example.presentation.theme.sonnetPressScale

internal fun formatSleepTimerCountdown(remainingMs: Long): String {
    val totalSeconds = ((remainingMs + 999L) / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format("%d:%02d", minutes, seconds)
}

@Composable
fun SleepTimerBottomSheet(
    remainingMs: Long?,
    isEndOfTrack: Boolean,
    onSelectMinutes: (Int) -> Unit,
    onSelectEndOfTrack: () -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    val isActive = remainingMs != null || isEndOfTrack

    SonnetBottomSheet(onDismiss = onDismiss) { requestDismiss ->
        SonnetSheetHeader(
            title = stringResource(R.string.sleep_timer_title),
            subtitle = stringResource(R.string.sleep_timer_subtitle),
            onCloseClick = requestDismiss,
            closeButtonTestTag = "sleep_timer_close_button"
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnimatedVisibility(
                visible = isActive,
                enter = fadeIn(if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween()),
                exit = fadeOut(if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween())
            ) {
                Surface(
                    color = Surface2,
                    shape = RoundedCornerShape(Radius3),
                    border = BorderStroke(1.dp, TintBlue.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sleep_timer_status_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = SonnetIcons.SleepTimer,
                                contentDescription = null,
                                tint = TintBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (isEndOfTrack) {
                                    stringResource(R.string.sleep_timer_end_of_track)
                                } else {
                                    stringResource(R.string.sleep_timer_title)
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                        }
                        if (remainingMs != null) {
                            Text(
                                text = formatSleepTimerCountdown(remainingMs),
                                style = MonoTextStyle.copy(fontWeight = FontWeight.Bold),
                                color = TintBlue,
                                modifier = Modifier.testTag("sleep_timer_countdown_text")
                            )
                        }
                    }
                }
            }

            val presetRows = listOf(listOf(15, 30), listOf(45, 60))
            presetRows.forEach { rowMinutes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowMinutes.forEach { minutes ->
                        val interaction = remember { MutableInteractionSource() }
                        Button(
                            onClick = {
                                haptics.tap()
                                onSelectMinutes(minutes)
                                requestDismiss()
                            },
                            interactionSource = interaction,
                            shape = PillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Surface2,
                                contentColor = TextPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .sonnetPressScale(interaction, scaleDown = 0.94f)
                                .testTag("sleep_timer_preset_$minutes")
                        ) {
                            Text(
                                text = stringResource(R.string.sleep_timer_active_minutes, minutes),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }

            val endTrackInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = {
                    haptics.tap()
                    onSelectEndOfTrack()
                    requestDismiss()
                },
                interactionSource = endTrackInteraction,
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isEndOfTrack) TintSolid else Surface2,
                    contentColor = if (isEndOfTrack) OnTintSolid else TextPrimary
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .sonnetPressScale(endTrackInteraction, scaleDown = 0.95f)
                    .testTag("sleep_timer_end_of_track_button")
            ) {
                Text(
                    text = stringResource(R.string.sleep_timer_end_of_track),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            if (isActive) {
                val cancelInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = {
                        haptics.tap()
                        onCancelTimer()
                        requestDismiss()
                    },
                    interactionSource = cancelInteraction,
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Surface2.copy(alpha = 0.72f),
                        contentColor = TextSecondary
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .sonnetPressScale(cancelInteraction, scaleDown = 0.95f)
                        .testTag("sleep_timer_turn_off_button")
                ) {
                    Text(
                        text = stringResource(R.string.sleep_timer_turn_off),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium)
                    )
                }
            }
        }
    }
}
