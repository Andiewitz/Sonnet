package com.example.presentation.screen.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.BuildConfig
import com.example.R
import com.example.SonnetApplication
import com.example.presentation.component.EqualizerBottomSheet
import com.example.presentation.component.EqualizerIcon
import com.example.presentation.component.SonnetBottomSheet
import com.example.presentation.component.SonnetSheetHeader
import com.example.presentation.component.SonnetSheetTextField
import com.example.presentation.theme.BgPrimary
import com.example.presentation.theme.LocalMotionSettings
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.MonoTextStyle
import com.example.presentation.theme.PillShape
import com.example.presentation.theme.Radius4
import com.example.presentation.theme.SeparatorColor
import com.example.presentation.theme.SonnetHapticType
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.SonnetMotion
import com.example.presentation.theme.Surface1
import com.example.presentation.theme.Surface2
import com.example.presentation.theme.Surface3
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TextTertiary
import com.example.presentation.theme.TintBlue
import com.example.presentation.theme.TintSolid
import com.example.presentation.theme.sonnetClickable
import com.example.presentation.theme.sonnetPressScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as SonnetApplication).container
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val userName by appContainer.userPreferencesDataStore.userName
        .collectAsStateWithLifecycle(initialValue = "Andrei")
    val isCrossfadeEnabled by appContainer.userPreferencesDataStore.crossfadeEnabled
        .collectAsStateWithLifecycle(initialValue = true)
    val crossfadeDurationSeconds by appContainer.userPreferencesDataStore.crossfadeDurationSeconds
        .collectAsStateWithLifecycle(initialValue = 4)
    val isNormalizeVolume by appContainer.userPreferencesDataStore.isNormalizeVolume
        .collectAsStateWithLifecycle(initialValue = false)
    val playOverOtherMedia by appContainer.userPreferencesDataStore.playOverOtherMedia
        .collectAsStateWithLifecycle(initialValue = false)
    val isDevOptionsUnlocked by appContainer.userPreferencesDataStore.developerOptionsUnlocked
        .collectAsStateWithLifecycle(initialValue = false)
    val isPerfHudEnabled by appContainer.userPreferencesDataStore.perfHudEnabled
        .collectAsStateWithLifecycle(initialValue = false)

    val isEqEnabled by appContainer.audioPlayer.equalizerManager.isEnabled
        .collectAsStateWithLifecycle()
    val currentEqPreset by appContainer.audioPlayer.equalizerManager.currentPreset
        .collectAsStateWithLifecycle()

    var showEqualizer by remember { mutableStateOf(false) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var isScanningMedia by remember { mutableStateOf(false) }
    var versionTapCount by remember { mutableIntStateOf(0) }
    var lastVersionTapMs by remember { mutableStateOf(0L) }

    val scanCompleteMsg = stringResource(R.string.settings_scan_complete)
    val scanFailedMsg = stringResource(R.string.settings_scan_failed)
    val devUnlockedMsg = stringResource(R.string.settings_dev_unlocked)
    val devAlreadyUnlockedMsg = stringResource(R.string.settings_dev_already_unlocked)
    val devHiddenMsg = stringResource(R.string.settings_dev_hidden)
    val devOneStepMsg = stringResource(R.string.settings_dev_one_step_remaining)
    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion

    Scaffold(
        containerColor = BgPrimary,
        contentWindowInsets = WindowInsets(0.dp),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 152.dp)
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(top = 24.dp, bottom = 164.dp)
            ) {
                item {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.displayMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }

                // Profile
                item {
                    SettingsSectionHeader(title = stringResource(R.string.settings_section_profile))
                    SettingsGroupCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 68.dp)
                                .sonnetClickable(
                                    scaleDown = 0.98f,
                                    hapticType = SonnetHapticType.TAP,
                                    role = Role.Button
                                ) { showEditNameDialog = true }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("settings_profile_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Surface2),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = userName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userName,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.settings_display_name_subtitle),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                            }

                            Icon(
                                imageVector = SonnetIcons.ChevronRight,
                                contentDescription = null,
                                tint = TextTertiary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Playback
                item {
                    SettingsSectionHeader(title = stringResource(R.string.settings_section_playback))
                    SettingsGroupCard {
                        // Equalizer
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .sonnetClickable(
                                    scaleDown = 0.98f,
                                    hapticType = SonnetHapticType.TAP,
                                    role = Role.Button
                                ) { showEqualizer = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("settings_equalizer_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                EqualizerIcon(
                                    tint = TextPrimary,
                                    size = 20.dp
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_equalizer_title),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.settings_equalizer_subtitle),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            if (isEqEnabled) {
                                Text(
                                    text = currentEqPreset.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TintBlue
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.settings_equalizer_off),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            Icon(
                                imageVector = SonnetIcons.ChevronRight,
                                contentDescription = null,
                                tint = TextTertiary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsInsetDivider()

                        // Crossfade
                        var localFadeDuration by remember(crossfadeDurationSeconds) {
                            mutableFloatStateOf(crossfadeDurationSeconds.toFloat())
                        }
                        var lastHapticSec by remember(crossfadeDurationSeconds) {
                            mutableIntStateOf(crossfadeDurationSeconds)
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsSwitchRow(
                                icon = SonnetIcons.Crossfade,
                                title = stringResource(R.string.settings_crossfade_title),
                                subtitle = stringResource(R.string.settings_crossfade_subtitle),
                                checked = isCrossfadeEnabled,
                                onCheckedChange = { checked ->
                                    coroutineScope.launch {
                                        appContainer.userPreferencesDataStore.setCrossfadeEnabled(checked)
                                        appContainer.audioPlayer.setCrossfadeEnabled(checked)
                                    }
                                },
                                modifier = Modifier.testTag("settings_crossfade_switch")
                            )

                            AnimatedVisibility(
                                visible = isCrossfadeEnabled,
                                enter = if (reducedMotion) {
                                    fadeIn(SonnetMotion.reducedFadeTween())
                                } else {
                                    fadeIn(SonnetMotion.stateTween()) + expandVertically(SonnetMotion.flexSpring())
                                },
                                exit = if (reducedMotion) {
                                    fadeOut(SonnetMotion.reducedFadeTween())
                                } else {
                                    fadeOut(SonnetMotion.stateTween()) + shrinkVertically(SonnetMotion.stateTween())
                                }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 54.dp, end = 16.dp, bottom = 14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.settings_crossfade_duration),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                        Text(
                                            text = "${localFadeDuration.roundToInt()}s",
                                            style = MonoTextStyle,
                                            color = TintBlue
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Slider(
                                        value = localFadeDuration,
                                        onValueChange = { newValue ->
                                            localFadeDuration = newValue
                                            val rounded = newValue.roundToInt().coerceIn(1, 12)
                                            if (rounded != lastHapticSec) {
                                                lastHapticSec = rounded
                                                haptics.tick()
                                            }
                                            appContainer.audioPlayer.setCrossfadeDurationSeconds(rounded)
                                        },
                                        onValueChangeFinished = {
                                            val rounded = localFadeDuration.roundToInt().coerceIn(1, 12)
                                            coroutineScope.launch {
                                                appContainer.audioPlayer.setCrossfadeDurationSeconds(rounded)
                                                appContainer.userPreferencesDataStore.setCrossfadeDurationSeconds(rounded)
                                            }
                                        },
                                        valueRange = 1f..12f,
                                        steps = 10,
                                        colors = SliderDefaults.colors(
                                            thumbColor = TextPrimary,
                                            activeTrackColor = TintBlue,
                                            inactiveTrackColor = Surface3,
                                            activeTickColor = Color.White.copy(alpha = 0.45f),
                                            inactiveTickColor = TextTertiary.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("settings_crossfade_slider")
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "1s",
                                            style = MonoTextStyle,
                                            color = TextTertiary
                                        )
                                        Text(
                                            text = "12s",
                                            style = MonoTextStyle,
                                            color = TextTertiary
                                        )
                                    }
                                }
                            }
                        }

                        SettingsInsetDivider()

                        // Normalize Volume
                        SettingsSwitchRow(
                            icon = SonnetIcons.VolumeUp,
                            title = stringResource(R.string.settings_normalize_title),
                            subtitle = stringResource(R.string.settings_normalize_subtitle),
                            checked = isNormalizeVolume,
                            onCheckedChange = { checked ->
                                coroutineScope.launch {
                                    appContainer.userPreferencesDataStore.setNormalizeVolume(checked)
                                    appContainer.audioPlayer.setNormalizeVolume(checked)
                                }
                            },
                            modifier = Modifier.testTag("settings_normalize_switch")
                        )

                        SettingsInsetDivider()

                        // Play over other media (bypass exclusive audio focus)
                        SettingsSwitchRow(
                            icon = SonnetIcons.Waveform,
                            title = stringResource(R.string.settings_play_over_media_title),
                            subtitle = stringResource(R.string.settings_play_over_media_subtitle),
                            checked = playOverOtherMedia,
                            onCheckedChange = { checked ->
                                appContainer.audioPlayer.setPlayOverOtherMedia(checked)
                            },
                            modifier = Modifier.testTag("settings_play_over_media_switch")
                        )
                    }
                }

                // Library
                item {
                    SettingsSectionHeader(title = stringResource(R.string.settings_section_library))
                    SettingsGroupCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .sonnetClickable(
                                    scaleDown = 0.98f,
                                    hapticType = SonnetHapticType.TAP,
                                    enabled = !isScanningMedia,
                                    role = Role.Button
                                ) {
                                    coroutineScope.launch {
                                        isScanningMedia = true
                                        try {
                                            withContext(Dispatchers.IO) {
                                                appContainer.trackRepository.scanDeviceForTracks(force = true)
                                            }
                                            snackbarHostState.showSnackbar(scanCompleteMsg)
                                        } catch (e: Exception) {
                                            snackbarHostState.showSnackbar(
                                                e.message?.let { "$scanFailedMsg: $it" } ?: scanFailedMsg
                                            )
                                        } finally {
                                            isScanningMedia = false
                                        }
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("settings_scan_library_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = SonnetIcons.Refresh,
                                    contentDescription = null,
                                    tint = TextPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_scan_title),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (isScanningMedia) {
                                        stringResource(R.string.settings_scan_in_progress)
                                    } else {
                                        stringResource(R.string.settings_scan_subtitle)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            if (isScanningMedia) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = TintBlue
                                )
                            } else {
                                Icon(
                                    imageVector = SonnetIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = TextTertiary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Developer Options (unlocked by tapping version 7 times)
                if (isDevOptionsUnlocked) {
                    item(key = "developer_options_section") {
                        SettingsSectionHeader(title = stringResource(R.string.settings_section_developer))
                        SettingsGroupCard {
                            SettingsSwitchRow(
                                icon = SonnetIcons.ChartBar,
                                title = stringResource(R.string.settings_perf_hud_title),
                                subtitle = stringResource(R.string.settings_perf_hud_subtitle),
                                checked = isPerfHudEnabled,
                                onCheckedChange = { checked ->
                                    coroutineScope.launch {
                                        appContainer.userPreferencesDataStore.setPerfHudEnabled(checked)
                                    }
                                },
                                modifier = Modifier.testTag("settings_perf_hud_switch")
                            )

                            SettingsInsetDivider()

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 60.dp)
                                    .sonnetClickable(
                                        scaleDown = 0.98f,
                                        hapticType = SonnetHapticType.TAP,
                                        role = Role.Button
                                    ) {
                                        versionTapCount = 0
                                        coroutineScope.launch {
                                            appContainer.userPreferencesDataStore.setDeveloperOptionsUnlocked(false)
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar(devHiddenMsg)
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("settings_hide_dev_options_row"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = SonnetIcons.Close,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_hide_dev_options_title),
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = TextPrimary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(R.string.settings_hide_dev_options_subtitle),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // About
                item {
                    SettingsSectionHeader(title = stringResource(R.string.settings_section_about))
                    SettingsGroupCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .sonnetClickable(
                                    scaleDown = 0.98f,
                                    hapticType = SonnetHapticType.TAP,
                                    role = Role.Button
                                ) {
                                    navController.navigate(ROUTE_PATCH_NOTES) {
                                        launchSingleTop = true
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("settings_whats_new_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = SonnetIcons.NoteEdit,
                                    contentDescription = null,
                                    tint = TextPrimary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_whats_new_title),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.settings_whats_new_subtitle),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                            }

                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MonoTextStyle,
                                color = TextTertiary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = SonnetIcons.ChevronRight,
                                contentDescription = null,
                                tint = TextTertiary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SettingsInsetDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .sonnetClickable(
                                    scaleDown = 0.98f,
                                    hapticType = SonnetHapticType.TAP,
                                    role = Role.Button
                                ) {
                                    if (isDevOptionsUnlocked) {
                                        coroutineScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar(devAlreadyUnlockedMsg)
                                        }
                                        return@sonnetClickable
                                    }
                                    val nowMs = System.currentTimeMillis()
                                    val nextCount = if (nowMs - lastVersionTapMs > 3_000L) 1 else versionTapCount + 1
                                    lastVersionTapMs = nowMs
                                    versionTapCount = nextCount
                                    val remaining = (7 - nextCount).coerceAtLeast(0)
                                    if (remaining == 0) {
                                        versionTapCount = 0
                                        haptics.confirm()
                                        coroutineScope.launch {
                                            appContainer.userPreferencesDataStore.setDeveloperOptionsUnlocked(true)
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar(devUnlockedMsg)
                                        }
                                    } else if (remaining <= 4) {
                                        val msg = if (remaining == 1) {
                                            devOneStepMsg
                                        } else {
                                            context.getString(R.string.settings_dev_steps_remaining, remaining)
                                        }
                                        coroutineScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar(msg)
                                        }
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("settings_version_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = SonnetIcons.Info,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_about_app_title),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.settings_about_app_subtitle),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                            }

                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MonoTextStyle,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditNameDialog) {
        EditDisplayNameDialog(
            currentName = userName,
            onDismiss = { showEditNameDialog = false },
            onSave = { newName ->
                coroutineScope.launch {
                    appContainer.userPreferencesDataStore.setUserName(newName)
                    showEditNameDialog = false
                }
            }
        )
    }

    if (showEqualizer) {
        EqualizerBottomSheet(
            equalizerManager = appContainer.audioPlayer.equalizerManager,
            onDismiss = { showEqualizer = false }
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = TextSecondary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsGroupCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(Radius4),
        color = Surface1,
        border = BorderStroke(1.dp, SeparatorColor),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

@Composable
private fun SettingsInsetDivider() {
    HorizontalDivider(
        color = SeparatorColor,
        thickness = 1.dp,
        modifier = Modifier.padding(start = 54.dp, end = 16.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalSonnetHaptics.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .sonnetClickable(
                scaleDown = 0.98f,
                hapticType = SonnetHapticType.NONE,
                role = Role.Switch
            ) {
                val next = !checked
                haptics.toggle(next)
                onCheckedChange(next)
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TextPrimary,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Switch(
            checked = checked,
            onCheckedChange = { next ->
                haptics.toggle(next)
                onCheckedChange(next)
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = TintBlue,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = Surface2,
                uncheckedBorderColor = SeparatorColor
            )
        )
    }
}

@Composable
private fun EditDisplayNameDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var nameInput by remember(currentName) { mutableStateOf(currentName) }
    val trimmed = nameInput.trim()
    val haptics = LocalSonnetHaptics.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(180L)
        runCatching { focusRequester.requestFocus() }
    }

    SonnetBottomSheet(onDismiss = onDismiss) { requestDismiss ->
        SonnetSheetHeader(
            title = stringResource(R.string.settings_edit_name_title),
            subtitle = stringResource(R.string.settings_display_name_subtitle),
            onCloseClick = requestDismiss,
            closeButtonTestTag = "settings_name_close_button"
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Surface2),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = trimmed.take(1).uppercase().ifEmpty { "?" },
                        style = MaterialTheme.typography.titleLarge,
                        color = if (trimmed.isNotEmpty()) TintBlue else TextTertiary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = trimmed.ifEmpty { "Listener" },
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = if (trimmed.isNotEmpty()) TextPrimary else TextTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Shown on Home greeting",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
            }

            SonnetSheetTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                placeholder = stringResource(R.string.settings_edit_name_label),
                focusRequester = focusRequester,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (trimmed.isNotEmpty()) {
                            haptics.confirm()
                            onSave(trimmed)
                            requestDismiss()
                        }
                    }
                ),
                inputTestTag = "settings_name_input"
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val cancelInteraction = remember { MutableInteractionSource() }
                val saveInteraction = remember { MutableInteractionSource() }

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
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .sonnetPressScale(cancelInteraction, scaleDown = 0.96f)
                        .testTag("settings_name_cancel_button")
                ) {
                    Text(
                        text = stringResource(R.string.settings_cancel),
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Button(
                    onClick = {
                        if (trimmed.isNotEmpty()) {
                            haptics.confirm()
                            onSave(trimmed)
                            requestDismiss()
                        }
                    },
                    interactionSource = saveInteraction,
                    enabled = trimmed.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TintSolid,
                        contentColor = Color.White,
                        disabledContainerColor = Surface2,
                        disabledContentColor = TextTertiary
                    ),
                    shape = PillShape,
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .sonnetPressScale(saveInteraction, scaleDown = 0.96f, enabled = trimmed.isNotEmpty())
                        .testTag("settings_name_save_button")
                ) {
                    Text(
                        text = stringResource(R.string.settings_save),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}
