package com.example.presentation.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.SonnetApplication
import com.example.player.EqualizerManager
import com.example.player.EqualizerPreset
import com.example.player.SpectrumFrame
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
import com.example.presentation.theme.Surface2
import com.example.presentation.theme.Surface3
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TextTertiary
import com.example.presentation.theme.TintBlue
import com.example.presentation.theme.sonnetClickable
import com.example.presentation.theme.sonnetPressScale
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

@Composable
fun EqualizerBottomSheet(
    equalizerManager: EqualizerManager,
    onDismiss: () -> Unit,
    spectrumFlow: StateFlow<SpectrumFrame>? = null
) {
    val context = LocalContext.current
    val resolvedSpectrumFlow = spectrumFlow
        ?: (context.applicationContext as SonnetApplication).container.audioPlayer.spectrumFlow

    val isEnabled by equalizerManager.isEnabled.collectAsStateWithLifecycle()
    val currentPreset by equalizerManager.currentPreset.collectAsStateWithLifecycle()
    val bassLevel by equalizerManager.bassLevel.collectAsStateWithLifecycle()
    val virtualizerLevel by equalizerManager.virtualizerLevel.collectAsStateWithLifecycle()
    val bandGains by equalizerManager.bandGains.collectAsStateWithLifecycle()
    val bandFrequencies by equalizerManager.bandFrequencyLabels.collectAsStateWithLifecycle()

    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion

    DisposableEffect(equalizerManager) {
        onDispose {
            equalizerManager.flushPendingSave()
        }
    }

    SonnetBottomSheet(
        onDismiss = onDismiss,
        modifier = Modifier.fillMaxHeight(0.88f)
    ) { requestDismiss ->
        // Header Row aligned with SonnetSheetHeader spacing & chrome
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 6.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Equalizer",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isEnabled) currentPreset.displayName else "Audio bypass",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = isEnabled,
                    onCheckedChange = { enabled ->
                        haptics.toggle(enabled)
                        equalizerManager.setEnabled(enabled)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = TintBlue,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = Surface2,
                        uncheckedBorderColor = SeparatorColor
                    ),
                    modifier = Modifier.testTag("eq_enable_switch")
                )
                Spacer(modifier = Modifier.width(4.dp))
                val closeInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = {
                        haptics.tap()
                        requestDismiss()
                    },
                    interactionSource = closeInteraction,
                    modifier = Modifier
                        .size(48.dp)
                        .sonnetPressScale(closeInteraction, scaleDown = 0.88f)
                        .testTag("eq_close_button")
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

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = "Presets",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(EqualizerPreset.entries) { preset ->
                    val isSelected = isEnabled && (currentPreset == preset)
                    val bg by animateColorAsState(
                        targetValue = if (isSelected) TextPrimary else Surface2,
                        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
                        label = "preset_bg"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) BgPrimary else TextPrimary,
                        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
                        label = "preset_text"
                    )

                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(PillShape)
                            .background(bg)
                            .sonnetClickable(
                                scaleDown = 0.94f,
                                hapticType = SonnetHapticType.TAP
                            ) {
                                if (!isEnabled) equalizerManager.setEnabled(true)
                                equalizerManager.selectPreset(preset)
                            }
                            .padding(horizontal = 16.dp)
                            .testTag("eq_preset_${preset.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = preset.displayName,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = textColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Live Frequency Response Curve overlaid with real-time PCM FFT spectrum
            EqFrequencyResponseGraph(
                bandGains = bandGains,
                spectrumFlow = resolvedSpectrumFlow,
                enabled = isEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("eq_response_graph")
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                EqEffectCard(
                    title = "Bass Boost",
                    value = bassLevel,
                    onValueChange = {
                        if (!isEnabled) equalizerManager.setEnabled(true)
                        equalizerManager.setBass(it)
                    },
                    modifier = Modifier.weight(1f)
                )
                EqEffectCard(
                    title = "3D Surround",
                    value = virtualizerLevel,
                    onValueChange = {
                        if (!isEnabled) equalizerManager.setEnabled(true)
                        equalizerManager.setVirtualizer(it)
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Frequency Bands (dB)",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )

                val resetInteraction = remember { MutableInteractionSource() }
                TextButton(
                    onClick = {
                        haptics.confirm()
                        if (!isEnabled) equalizerManager.setEnabled(true)
                        equalizerManager.selectPreset(EqualizerPreset.FLAT)
                    },
                    interactionSource = resetInteraction,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .sonnetPressScale(resetInteraction, scaleDown = 0.94f)
                        .testTag("eq_reset_button")
                ) {
                    Icon(
                        imageVector = SonnetIcons.Reset,
                        contentDescription = "Reset",
                        tint = TintBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Reset Flat",
                        style = MaterialTheme.typography.labelMedium,
                        color = TintBlue
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Surface2,
                shape = RoundedCornerShape(Radius4),
                border = BorderStroke(1.dp, SeparatorColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    bandGains.forEachIndexed { index, gain ->
                        val label = bandFrequencies.getOrElse(index) { "Band $index" }
                        var isDraggingBand by remember { mutableStateOf(false) }
                        var lastBandGain by remember(index) { mutableIntStateOf(gain) }

                        val animatedGain by animateFloatAsState(
                            targetValue = gain.toFloat(),
                            animationSpec = if (isDraggingBand || reducedMotion) {
                                snap()
                            } else {
                                SonnetMotion.flexSpring()
                            },
                            label = "band_gain_$index"
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            val displayGain = animatedGain.toInt()
                            val formattedDb = when {
                                displayGain == 0 -> "0"
                                displayGain % 10 == 0 -> "${if (displayGain > 0) "+" else ""}${displayGain / 10}"
                                else -> "${if (displayGain > 0) "+" else ""}${String.format(Locale.US, "%.1f", displayGain / 10f)}"
                            }
                            Text(
                                text = "${formattedDb}dB",
                                style = MonoTextStyle,
                                color = if (displayGain != 0 && isEnabled) TextPrimary else TextSecondary,
                                maxLines = 1
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            VerticalEqSlider(
                                value = animatedGain,
                                enabled = isEnabled,
                                contentLabel = "$label equalizer band",
                                onValueChange = { rawGain ->
                                    isDraggingBand = true
                                    val newInt = rawGain.toInt().coerceIn(-120, 120)
                                    if ((lastBandGain < 0 && newInt >= 0) ||
                                        (lastBandGain > 0 && newInt <= 0) ||
                                        (lastBandGain != 0 && newInt == 0)
                                    ) {
                                        haptics.tick()
                                    }
                                    lastBandGain = newInt
                                    if (!isEnabled) equalizerManager.setEnabled(true)
                                    equalizerManager.setBandGain(index, newInt)
                                },
                                onValueChangeFinished = {
                                    isDraggingBand = false
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("eq_band_slider_$index")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = label,
                                style = MonoTextStyle,
                                color = TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun EqFrequencyResponseGraph(
    bandGains: List<Int>,
    spectrumFlow: StateFlow<SpectrumFrame>,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val spectrumState = spectrumFlow.collectAsStateWithLifecycle()
    val lineColor = if (enabled) TintBlue else TextTertiary
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f) }

    Surface(
        modifier = modifier.height(92.dp),
        color = Surface2,
        shape = RoundedCornerShape(Radius4),
        border = BorderStroke(1.dp, SeparatorColor)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            val w = size.width
            val h = size.height
            val midY = h / 2f

            // Reference dB guide lines (+6 / 0 / -6 dB)
            drawLine(
                color = SeparatorColor.copy(alpha = 0.45f),
                start = Offset(0f, h * 0.25f),
                end = Offset(w, h * 0.25f),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dashEffect
            )
            drawLine(
                color = SeparatorColor,
                start = Offset(0f, midY),
                end = Offset(w, midY),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = SeparatorColor.copy(alpha = 0.45f),
                start = Offset(0f, h * 0.75f),
                end = Offset(w, h * 0.75f),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dashEffect
            )

            // Subtle live 24-band PCM FFT spectrum bars behind the EQ curve (read in draw phase)
            val bands = spectrumState.value.bands
            if (bands.isNotEmpty()) {
                val gap = 3.dp.toPx()
                val barW = ((w - gap * (bands.size - 1)) / bands.size).coerceAtLeast(1.5f)
                val barCorner = CornerRadius(barW / 2f, barW / 2f)
                for (i in bands.indices) {
                    val mag = bands[i].coerceIn(0f, 1f)
                    if (mag > 0.01f) {
                        val barH = (mag * h * 0.88f).coerceAtLeast(2f)
                        drawRoundRect(
                            color = (if (enabled) TintBlue else TextPrimary).copy(alpha = 0.14f + mag * 0.18f),
                            topLeft = Offset(i * (barW + gap), h - barH),
                            size = Size(barW, barH),
                            cornerRadius = barCorner
                        )
                    }
                }
            }

            if (bandGains.size >= 2) {
                val count = bandGains.size
                val points = List(count) { i ->
                    val x = (i.toFloat() / (count - 1)) * w
                    val gainNorm = (bandGains[i].coerceIn(-120, 120) / 120f)
                    val y = midY - gainNorm * (h * 0.44f)
                    Offset(x, y)
                }

                val curvePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 0 until points.lastIndex) {
                        val p0 = points[i]
                        val p1 = points[i + 1]
                        val cx = (p0.x + p1.x) / 2f
                        cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(curvePath)
                    lineTo(w, midY)
                    lineTo(0f, midY)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lineColor.copy(alpha = 0.24f),
                            lineColor.copy(alpha = 0.04f)
                        )
                    )
                )

                drawPath(
                    path = curvePath,
                    color = lineColor,
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                for (p in points) {
                    drawCircle(
                        color = lineColor.copy(alpha = 0.28f),
                        radius = 6.dp.toPx(),
                        center = p
                    )
                    drawCircle(
                        color = TextPrimary,
                        radius = 3.dp.toPx(),
                        center = p
                    )
                }
            }
        }
    }
}

@Composable
private fun VerticalEqSlider(
    value: Float,
    enabled: Boolean,
    contentLabel: String,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val thumbRadiusPx = with(density) { 10.dp.toPx() }
    val trackStrokePx = with(density) { 4.dp.toPx() }
    val activeStrokePx = with(density) { 5.dp.toPx() }
    val tickHalfWidthPx = with(density) { 8.dp.toPx() }
    val tickStrokePx = with(density) { 2.dp.toPx() }
    val haloRadiusPx = with(density) { 13.dp.toPx() }

    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)

    val activeColor = if (enabled) TintBlue else TextTertiary
    val trackColor = Surface3
    val tickColor = SeparatorColor

    BoxWithConstraints(
        modifier = modifier
            .widthIn(min = 48.dp)
            .height(148.dp)
            .semantics { contentDescription = contentLabel },
        contentAlignment = Alignment.Center
    ) {
        val heightPx = with(density) { maxHeight.toPx() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(thumbRadiusPx, heightPx) {
                    val usableHeight = (heightPx - thumbRadiusPx * 2f).coerceAtLeast(1f)
                    fun yToValue(y: Float): Float {
                        val normFromBottom = 1f - ((y - thumbRadiusPx) / usableHeight).coerceIn(0f, 1f)
                        return (-120f + normFromBottom * 240f).coerceIn(-120f, 120f)
                    }

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        currentOnValueChange(yToValue(down.position.y))
                        var activePointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == activePointerId }
                                ?: event.changes.firstOrNull()
                                ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            activePointerId = change.id
                            change.consume()
                            currentOnValueChange(yToValue(change.position.y))
                        }
                        currentOnFinished()
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width / 2f
                val topY = thumbRadiusPx
                val bottomY = (size.height - thumbRadiusPx).coerceAtLeast(topY + 1f)
                val centerY = (topY + bottomY) / 2f

                val clamped = value.coerceIn(-120f, 120f)
                val norm = (clamped + 120f) / 240f
                val thumbY = bottomY - norm * (bottomY - topY)

                drawLine(
                    color = trackColor,
                    start = Offset(centerX, topY),
                    end = Offset(centerX, bottomY),
                    strokeWidth = trackStrokePx,
                    cap = StrokeCap.Round
                )

                drawLine(
                    color = tickColor,
                    start = Offset(centerX - tickHalfWidthPx, centerY),
                    end = Offset(centerX + tickHalfWidthPx, centerY),
                    strokeWidth = tickStrokePx,
                    cap = StrokeCap.Round
                )

                drawLine(
                    color = activeColor,
                    start = Offset(centerX, centerY),
                    end = Offset(centerX, thumbY),
                    strokeWidth = activeStrokePx,
                    cap = StrokeCap.Round
                )

                if (enabled) {
                    drawCircle(
                        color = activeColor.copy(alpha = 0.22f),
                        radius = haloRadiusPx,
                        center = Offset(centerX, thumbY)
                    )
                }
                drawCircle(
                    color = TextPrimary,
                    radius = thumbRadiusPx,
                    center = Offset(centerX, thumbY)
                )
            }
        }
    }
}

@Composable
private fun EqEffectCard(
    title: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    var isDragging by remember { mutableStateOf(false) }
    var lastDetentBucket by remember { mutableIntStateOf(value / 25) }

    val animatedValue by animateFloatAsState(
        targetValue = value.toFloat(),
        animationSpec = if (isDragging || reducedMotion) snap() else SonnetMotion.flexSpring(),
        label = "eq_effect_$title"
    )

    Surface(
        modifier = modifier,
        color = Surface2,
        shape = RoundedCornerShape(Radius4),
        border = BorderStroke(1.dp, SeparatorColor)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary
                )
                Text(
                    text = "${animatedValue.toInt()}%",
                    style = MonoTextStyle,
                    color = TintBlue
                )
            }
            Slider(
                value = animatedValue,
                onValueChange = { raw ->
                    isDragging = true
                    val intVal = raw.toInt()
                    val bucket = intVal / 25
                    if (bucket != lastDetentBucket) {
                        haptics.tick()
                        lastDetentBucket = bucket
                    }
                    onValueChange(intVal)
                },
                onValueChangeFinished = {
                    isDragging = false
                },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = TextPrimary,
                    activeTrackColor = TintBlue,
                    inactiveTrackColor = Surface3
                )
            )
        }
    }
}
