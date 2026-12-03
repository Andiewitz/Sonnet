package com.example.presentation.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.PillShape
import com.example.presentation.theme.Surface2
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextTertiary
import com.example.presentation.theme.TintSolid
import com.example.presentation.theme.sonnetPressScale
import kotlinx.coroutines.delay

@Composable
fun CreatePlaylistSheet(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var playlistName by remember { mutableStateOf("") }
    val trimmed = playlistName.trim()
    val haptics = LocalSonnetHaptics.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(180L)
        runCatching { focusRequester.requestFocus() }
    }

    SonnetBottomSheet(onDismiss = onDismiss) { requestDismiss ->
        SonnetSheetHeader(
            title = stringResource(R.string.library_create_playlist_title),
            subtitle = "Give your collection a title",
            onCloseClick = requestDismiss,
            closeButtonTestTag = "library_create_playlist_close"
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
        ) {
            SonnetSheetTextField(
                value = playlistName,
                onValueChange = { playlistName = it },
                placeholder = stringResource(R.string.library_create_playlist_label),
                focusRequester = focusRequester,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (trimmed.isNotEmpty()) {
                            haptics.confirm()
                            onCreate(trimmed)
                            requestDismiss()
                        }
                    }
                ),
                inputTestTag = "library_create_playlist_input"
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val cancelInteraction = remember { MutableInteractionSource() }
                val createInteraction = remember { MutableInteractionSource() }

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
                        .testTag("library_create_playlist_cancel")
                ) {
                    Text(
                        text = stringResource(R.string.library_cancel_button),
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Button(
                    onClick = {
                        if (trimmed.isNotEmpty()) {
                            haptics.confirm()
                            onCreate(trimmed)
                            requestDismiss()
                        }
                    },
                    enabled = trimmed.isNotEmpty(),
                    interactionSource = createInteraction,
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
                        .sonnetPressScale(createInteraction, scaleDown = 0.96f, enabled = trimmed.isNotEmpty())
                        .testTag("library_create_playlist_confirm")
                ) {
                    Text(
                        text = stringResource(R.string.library_create_button),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}
