package com.example.presentation.screen.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.presentation.theme.AccentPrimary
import com.example.presentation.theme.BgPrimary
import com.example.presentation.theme.BgSecondary
import com.example.presentation.theme.BgTertiary
import com.example.presentation.theme.BorderSubtle
import com.example.presentation.theme.TextOnAccent
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TextTertiary
import kotlinx.coroutines.Dispatchers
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

    val isEqEnabled by appContainer.audioPlayer.equalizerManager.isEnabled
        .collectAsStateWithLifecycle()
    val currentEqPreset by appContainer.audioPlayer.equalizerManager.currentPreset
        .collectAsStateWithLifecycle()

    var showEqualizer by remember { mutableStateOf(false) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var isScanningMedia by remember { mutableStateOf(false) }

    val scanCompleteMsg = stringResource(R.string.settings_scan_complete)
    val scanFailedMsg = stringResource(R.string.settings_scan_failed)

    Scaffold(
        containerColor = BgPrimary,
        contentWindowInsets = WindowInsets(0.dp),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 140.dp)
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
                contentPadding = PaddingValues(top = 24.dp, bottom = 148.dp)
            ) {
                // Header
                item {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.displayMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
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
                                .clickable(role = Role.Button) { showEditNameDialog = true }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("settings_profile_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(AccentPrimary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = userName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = AccentPrimary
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
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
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
                        SettingsNavigationRow(
                            title = stringResource(R.string.settings_equalizer_title),
                            subtitle = stringResource(R.string.settings_equalizer_subtitle),
                            trailingValue = if (isEqEnabled) {
                                currentEqPreset.displayName
                            } else {
                                stringResource(R.string.settings_equalizer_off)
                            },
                            leadingIcon = {
                                EqualizerIcon(
                                    tint = if (isEqEnabled) AccentPrimary else TextSecondary,
                                    size = 20.dp
                                )
                            },
                            onClick = { showEqualizer = true },
                            modifier = Modifier.testTag("settings_equalizer_row")
                        )

                        SettingsInsetDivider()

                        // Crossfade
                        var localFadeDuration by remember(crossfadeDurationSeconds) {
                            mutableFloatStateOf(crossfadeDurationSeconds.toFloat())
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsSwitchRow(
                                icon = Icons.Outlined.GraphicEq,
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
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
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
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                        Text(
                                            text = "${localFadeDuration.roundToInt()}s",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = AccentPrimary
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Slider(
                                        value = localFadeDuration,
                                        onValueChange = { newValue ->
                                            localFadeDuration = newValue
                                            val rounded = newValue.roundToInt().coerceIn(1, 12)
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
                                            thumbColor = AccentPrimary,
                                            activeTrackColor = AccentPrimary,
                                            inactiveTrackColor = BorderSubtle,
                                            activeTickColor = TextOnAccent.copy(alpha = 0.4f),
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
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextTertiary
                                        )
                                        Text(
                                            text = "12s",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextTertiary
                                        )
                                    }
                                }
                            }
                        }

                        SettingsInsetDivider()

                        // Normalize Volume
                        SettingsSwitchRow(
                            icon = Icons.AutoMirrored.Outlined.VolumeUp,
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
                                .clickable(enabled = !isScanningMedia, role = Role.Button) {
                                    coroutineScope.launch {
                                        isScanningMedia = true
                                        try {
                                            withContext(Dispatchers.IO) {
                                                appContainer.trackRepository.scanDeviceForTracks()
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
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_scan_title),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (isScanningMedia) {
                                        stringResource(R.string.settings_scan_in_progress)
                                    } else {
                                        stringResource(R.string.settings_scan_subtitle)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            if (isScanningMedia) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = AccentPrimary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = TextTertiary,
                                    modifier = Modifier.size(20.dp)
                                )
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
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_about_app_title),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.settings_about_app_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }

                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelMedium,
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
        style = MaterialTheme.typography.labelLarge,
        color = TextSecondary,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsGroupCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = BgSecondary,
        border = BorderStroke(1.dp, BorderSubtle.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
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
        color = BorderSubtle.copy(alpha = 0.5f),
        thickness = 1.dp,
        modifier = Modifier.padding(start = 54.dp, end = 16.dp)
    )
}

@Composable
private fun SettingsNavigationRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingValue: String? = null,
    leadingIcon: @Composable () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center
        ) {
            leadingIcon()
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        if (trailingValue != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailingValue,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(4.dp))
        }

        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = TextTertiary,
            modifier = Modifier.size(20.dp)
        )
    }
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
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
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
                tint = if (checked) AccentPrimary else TextSecondary,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TextOnAccent,
                checkedTrackColor = AccentPrimary,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = BgTertiary,
                uncheckedBorderColor = BorderSubtle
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

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgSecondary,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = stringResource(R.string.settings_edit_name_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        },
        text = {
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                singleLine = true,
                label = {
                    Text(
                        text = stringResource(R.string.settings_edit_name_label),
                        color = TextSecondary
                    )
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (trimmed.isNotEmpty()) {
                            onSave(trimmed)
                        }
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentPrimary,
                    unfocusedBorderColor = BorderSubtle,
                    focusedLabelColor = AccentPrimary,
                    unfocusedLabelColor = TextSecondary,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = AccentPrimary,
                    focusedContainerColor = BgTertiary,
                    unfocusedContainerColor = BgTertiary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_name_input")
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (trimmed.isNotEmpty()) {
                        onSave(trimmed)
                    }
                },
                enabled = trimmed.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentPrimary,
                    contentColor = TextOnAccent,
                    disabledContainerColor = BgTertiary,
                    disabledContentColor = TextTertiary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("settings_name_save_button")
            ) {
                Text(
                    text = stringResource(R.string.settings_save),
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("settings_name_cancel_button")
            ) {
                Text(
                    text = stringResource(R.string.settings_cancel),
                    color = TextSecondary
                )
            }
        }
    )
}
