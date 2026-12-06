package com.example.debug

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.view.Choreographer
import android.view.Display
import android.view.FrameMetrics
import android.view.Window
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.Coil
import com.example.BuildConfig
import com.example.player.AudioPlayer
import com.example.presentation.theme.MonoTextStyle
import com.example.presentation.theme.PillShape
import com.example.presentation.theme.Radius2
import com.example.presentation.theme.Radius3
import com.example.presentation.theme.SeparatorColor
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.Surface1
import com.example.presentation.theme.Surface2
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TintBlue
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.roundToInt

/**
 * Temporary self-contained performance telemetry & A/B kill switches.
 * Includes Android FrameMetrics stage breakdown, a >40ms main-thread stall
 * stack sampler, heap/Coil stats, and one-tap clipboard export.
 * Remove this file and its 5 call sites once the real-device culprit is isolated.
 */
object PerfDiagnostics {
    val lockPeakRefreshRate = MutableStateFlow(false)
    val bypassPcmProcessor = MutableStateFlow(false)
    val hardwareOffloadEnabled = MutableStateFlow(true)
    val progressTickerEnabled = MutableStateFlow(true)
    val infiniteAnimsEnabled = MutableStateFlow(true)

    private val pcmQueueCalls = AtomicInteger(0)

    fun recordPcmQueueCall() {
        pcmQueueCalls.incrementAndGet()
    }

    fun drainPcmQueueCalls(): Int = pcmQueueCalls.getAndSet(0)

    private fun resolveDisplay(window: Window): Display? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.context.display
        } else {
            @Suppress("DEPRECATION")
            window.windowManager.defaultDisplay
        }
    }

    fun readDisplayHz(window: Window?): Pair<Int, Int> {
        val display = window?.let { resolveDisplay(it) } ?: return 60 to 60
        val activeMode = display.mode
        val activeHz = display.refreshRate.roundToInt().coerceAtLeast(1)
        val peakHz = display.supportedModes
            .filter { it.physicalWidth == activeMode.physicalWidth && it.physicalHeight == activeMode.physicalHeight }
            .maxOfOrNull { it.refreshRate }
            ?.roundToInt()
            ?: activeHz
        return activeHz to peakHz.coerceAtLeast(activeHz)
    }

    fun applyWindowRefreshRateLock(window: Window, lockPeak: Boolean) {
        try {
            val display = resolveDisplay(window) ?: return
            val activeMode = display.mode
            val params = window.attributes
            if (lockPeak) {
                val peakMode = display.supportedModes
                    .filter {
                        it.physicalWidth == activeMode.physicalWidth &&
                            it.physicalHeight == activeMode.physicalHeight
                    }
                    .maxByOrNull { it.refreshRate }
                if (peakMode != null) {
                    params.preferredDisplayModeId = peakMode.modeId
                    params.preferredRefreshRate = peakMode.refreshRate
                }
            } else {
                params.preferredDisplayModeId = 0
                params.preferredRefreshRate = 0f
            }
            window.attributes = params
        } catch (_: Throwable) {
            // Ignore on unsupported devices / Robolectric
        }
    }
}

@Immutable
private data class StageBreakdown(
    val unknownDelayMs: Float = 0f,
    val inputMs: Float = 0f,
    val animMs: Float = 0f,
    val layoutMs: Float = 0f,
    val drawMs: Float = 0f,
    val syncMs: Float = 0f,
    val gpuMs: Float = 0f,
    val swapMs: Float = 0f,
    val totalMs: Float = 0f
) {
    fun formatLine(): String =
        "tot=${f1(totalMs)} unk=${f1(unknownDelayMs)} in=${f1(inputMs)} anim=${f1(animMs)} lay=${f1(layoutMs)} draw=${f1(drawMs)} sync=${f1(syncMs)} gpu=${f1(gpuMs)} swap=${f1(swapMs)}"
}

@Immutable
private data class StallCapture(
    val durationMs: Long = 0L,
    val frames: List<String> = emptyList()
)

@Immutable
private data class PerfSnapshot(
    val fps: Int = 0,
    val minFps: Int = 0,
    val activeHz: Int = 60,
    val peakHz: Int = 60,
    val avgFrameMs: Float = 0f,
    val maxFrameMs: Float = 0f,
    val pcmCallsPerSec: Int = 0,
    val recentStage: StageBreakdown = StageBreakdown(),
    val worstStage: StageBreakdown = StageBreakdown(),
    val heapUsedMb: Int = 0,
    val heapMaxMb: Int = 0,
    val coilMemMb: Int = 0,
    val threadCount: Int = 0,
    val worstStall: StallCapture = StallCapture(),
    val stallCount: Int = 0
)

private class MetricsAccumulator {
    private val lock = Any()
    private var recentWorst: StageBreakdown = StageBreakdown()
    private var stickyWorst: StageBreakdown = StageBreakdown()
    private var worstStall: StallCapture = StallCapture()
    private var stallCount: Int = 0
    private var minFps: Int = Int.MAX_VALUE

    fun recordFrameMetrics(fm: FrameMetrics) {
        val total = fm.getMetric(FrameMetrics.TOTAL_DURATION) / 1_000_000f
        if (total <= 0f || total > 10_000f) return
        val candidate = StageBreakdown(
            unknownDelayMs = (fm.getMetric(FrameMetrics.UNKNOWN_DELAY_DURATION) / 1_000_000f).coerceAtLeast(0f),
            inputMs = (fm.getMetric(FrameMetrics.INPUT_HANDLING_DURATION) / 1_000_000f).coerceAtLeast(0f),
            animMs = (fm.getMetric(FrameMetrics.ANIMATION_DURATION) / 1_000_000f).coerceAtLeast(0f),
            layoutMs = (fm.getMetric(FrameMetrics.LAYOUT_MEASURE_DURATION) / 1_000_000f).coerceAtLeast(0f),
            drawMs = (fm.getMetric(FrameMetrics.DRAW_DURATION) / 1_000_000f).coerceAtLeast(0f),
            syncMs = (fm.getMetric(FrameMetrics.SYNC_DURATION) / 1_000_000f).coerceAtLeast(0f),
            gpuMs = (fm.getMetric(FrameMetrics.COMMAND_ISSUE_DURATION) / 1_000_000f).coerceAtLeast(0f),
            swapMs = (fm.getMetric(FrameMetrics.SWAP_BUFFERS_DURATION) / 1_000_000f).coerceAtLeast(0f),
            totalMs = total
        )
        synchronized(lock) {
            if (candidate.totalMs > recentWorst.totalMs) recentWorst = candidate
            if (candidate.totalMs > stickyWorst.totalMs) stickyWorst = candidate
        }
    }

    fun recordStall(durationMs: Long, trace: Array<StackTraceElement>) {
        if (trace.isEmpty()) return
        // Ignore idle main looper sleeping in nativePollOnce
        val top = trace[0]
        if (top.methodName == "nativePollOnce" || top.methodName == "epollWait") return

        val appFrames = ArrayList<String>(4)
        val otherFrames = ArrayList<String>(6)
        for (el in trace) {
            val cls = el.className
            if (cls.startsWith("java.lang.reflect.") || cls.startsWith("com.android.internal.os.")) continue
            val shortCls = cls.substringAfterLast('.')
            val entry = "$shortCls.${el.methodName}:${el.lineNumber}"
            if (cls.startsWith("com.example.")) {
                if (appFrames.size < 3 && entry !in appFrames) appFrames.add(entry)
            } else if (otherFrames.size < 4 && entry !in otherFrames) {
                otherFrames.add(entry)
            }
            if (appFrames.size >= 3 && otherFrames.size >= 4) break
        }
        val combined = (otherFrames.take(3) + appFrames.take(3)).ifEmpty {
            trace.take(4).map { "${it.className.substringAfterLast('.')}.${it.methodName}:${it.lineNumber}" }
        }
        synchronized(lock) {
            stallCount++
            if (durationMs >= worstStall.durationMs) {
                worstStall = StallCapture(durationMs = durationMs, frames = combined)
            }
        }
    }

    fun drainAndRead(currentFps: Int): QuadMetrics {
        synchronized(lock) {
            if (currentFps in 1 until minFps) minFps = currentFps
            val recent = recentWorst
            recentWorst = StageBreakdown()
            return QuadMetrics(
                recentStage = recent,
                worstStage = stickyWorst,
                worstStall = worstStall,
                stallCount = stallCount,
                minFps = if (minFps == Int.MAX_VALUE) currentFps else minFps
            )
        }
    }

    fun clearSticky() {
        synchronized(lock) {
            recentWorst = StageBreakdown()
            stickyWorst = StageBreakdown()
            worstStall = StallCapture()
            stallCount = 0
            minFps = Int.MAX_VALUE
        }
    }
}

private data class QuadMetrics(
    val recentStage: StageBreakdown,
    val worstStage: StageBreakdown,
    val worstStall: StallCapture,
    val stallCount: Int,
    val minFps: Int
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private val PerfAmber = Color(0xFFFFB020)
private val PerfRed = Color(0xFFFF4D4F)

@Composable
fun PerfDiagnosticOverlay(
    audioPlayer: AudioPlayer,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val window = remember(context) { context.findActivity()?.window }
    val accumulator = remember { MetricsAccumulator() }
    val lastHeartbeatNs = remember { AtomicLong(System.nanoTime()) }

    var expanded by remember { mutableStateOf(false) }
    var copiedFeedback by remember { mutableStateOf(false) }
    var snapshot by remember { mutableStateOf(PerfSnapshot()) }

    val lockPeak by PerfDiagnostics.lockPeakRefreshRate.collectAsStateWithLifecycle()
    val bypassPcm by PerfDiagnostics.bypassPcmProcessor.collectAsStateWithLifecycle()
    val offloadOn by PerfDiagnostics.hardwareOffloadEnabled.collectAsStateWithLifecycle()
    val progressOn by PerfDiagnostics.progressTickerEnabled.collectAsStateWithLifecycle()
    val animsOn by PerfDiagnostics.infiniteAnimsEnabled.collectAsStateWithLifecycle()
    val subCount by audioPlayer.spectrumSubscriptionCount.collectAsStateWithLifecycle()
    val isPlaying by audioPlayer.isPlaying.collectAsStateWithLifecycle()

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            delay(1500L)
            copiedFeedback = false
        }
    }

    LaunchedEffect(window, lockPeak) {
        if (window != null) {
            PerfDiagnostics.applyWindowRefreshRateLock(window, lockPeak)
        }
    }

    // 1. Background Window.OnFrameMetricsAvailableListener (API 24+)
    DisposableEffect(window) {
        if (window == null) return@DisposableEffect onDispose {}
        var handlerThread: HandlerThread? = null
        var listener: Window.OnFrameMetricsAvailableListener? = null
        try {
            val ht = HandlerThread("sonnet-frame-metrics").apply { start() }
            handlerThread = ht
            val l = Window.OnFrameMetricsAvailableListener { _, frameMetrics, _ ->
                if (frameMetrics != null) {
                    accumulator.recordFrameMetrics(frameMetrics)
                }
            }
            listener = l
            window.addOnFrameMetricsAvailableListener(l, Handler(ht.looper))
        } catch (_: Throwable) {
            // Unsupported under Robolectric or restricted window
        }
        onDispose {
            try {
                listener?.let { window.removeOnFrameMetricsAvailableListener(it) }
            } catch (_: Throwable) {
                // Ignore
            }
            handlerThread?.quitSafely()
        }
    }

    // 2. Lightweight background main-thread stall watchdog (>40ms active block)
    DisposableEffect(Unit) {
        val active = java.util.concurrent.atomic.AtomicBoolean(true)
        val mainThread = Looper.getMainLooper().thread
        val watchdog = Thread({
            var lastSampledBeat = 0L
            var lastDumpNs = 0L
            while (active.get()) {
                try {
                    Thread.sleep(25L)
                } catch (_: InterruptedException) {
                    break
                }
                if (!active.get()) break
                val nowNs = System.nanoTime()
                val beat = lastHeartbeatNs.get()
                val elapsedMs = (nowNs - beat) / 1_000_000L
                if (elapsedMs >= 60L && beat != lastSampledBeat && (nowNs - lastDumpNs) >= 400_000_000L) {
                    lastSampledBeat = beat
                    lastDumpNs = nowNs
                    try {
                        accumulator.recordStall(elapsedMs, mainThread.stackTrace)
                    } catch (_: Throwable) {
                        // Ignore
                    }
                }
            }
        }, "sonnet-stall-watchdog").apply {
            isDaemon = true
            start()
        }
        onDispose {
            active.set(false)
            watchdog.interrupt()
        }
    }

    // 3. Native Choreographer sampling: accumulates in primitives, publishes once per 500ms.
    DisposableEffect(window) {
        val choreographer = Choreographer.getInstance()
        var windowStartNs = 0L
        var lastFrameNs = 0L
        var frameCount = 0
        var sumDeltaNs = 0L
        var maxDeltaNs = 0L
        var running = true

        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (!running) return
                lastHeartbeatNs.set(System.nanoTime())
                if (windowStartNs == 0L) {
                    windowStartNs = frameTimeNanos
                    lastFrameNs = frameTimeNanos
                } else {
                    val delta = (frameTimeNanos - lastFrameNs).coerceAtLeast(0L)
                    lastFrameNs = frameTimeNanos
                    frameCount++
                    sumDeltaNs += delta
                    if (delta > maxDeltaNs) maxDeltaNs = delta

                    val elapsed = frameTimeNanos - windowStartNs
                    if (elapsed >= 500_000_000L) {
                        val elapsedSec = elapsed / 1_000_000_000.0
                        val fps = (frameCount / elapsedSec).roundToInt()
                        val avgMs = if (frameCount > 0) (sumDeltaNs / frameCount) / 1_000_000f else 0f
                        val maxMs = maxDeltaNs / 1_000_000f
                        val pcmRaw = PerfDiagnostics.drainPcmQueueCalls()
                        val pcmPerSec = (pcmRaw / elapsedSec).roundToInt()
                        val (activeHz, peakHz) = PerfDiagnostics.readDisplayHz(window)
                        val quad = accumulator.drainAndRead(fps)

                        val rt = Runtime.getRuntime()
                        val usedMb = ((rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)).toInt()
                        val maxMb = (rt.maxMemory() / (1024L * 1024L)).toInt()
                        val coilMb = try {
                            ((Coil.imageLoader(context).memoryCache?.size ?: 0) / (1024 * 1024))
                        } catch (_: Throwable) {
                            0
                        }

                        snapshot = PerfSnapshot(
                            fps = fps,
                            minFps = quad.minFps,
                            activeHz = activeHz,
                            peakHz = peakHz,
                            avgFrameMs = avgMs,
                            maxFrameMs = maxMs,
                            pcmCallsPerSec = pcmPerSec,
                            recentStage = quad.recentStage,
                            worstStage = quad.worstStage,
                            heapUsedMb = usedMb,
                            heapMaxMb = maxMb,
                            coilMemMb = coilMb,
                            threadCount = Thread.activeCount(),
                            worstStall = quad.worstStall,
                            stallCount = quad.stallCount
                        )

                        windowStartNs = frameTimeNanos
                        frameCount = 0
                        sumDeltaNs = 0L
                        maxDeltaNs = 0L
                    }
                }
                choreographer.postFrameCallback(this)
            }
        }
        choreographer.postFrameCallback(callback)
        onDispose {
            running = false
            choreographer.removeFrameCallback(callback)
        }
    }

    fun buildReportText(): String {
        val device = "${Build.MANUFACTURER} ${Build.MODEL} (API ${Build.VERSION.SDK_INT})"
        val stallLines = if (snapshot.worstStall.frames.isEmpty()) {
            "none (>40ms active block not caught)"
        } else {
            snapshot.worstStall.frames.joinToString("\n  ")
        }
        return buildString {
            appendLine("Device: $device | ${if (BuildConfig.DEBUG) "DEBUG" else "REL"}")
            appendLine("State: playing=$isPlaying | FPS=${snapshot.fps} (min=${snapshot.minFps}) | Hz=${snapshot.activeHz}/${snapshot.peakHz}")
            appendLine("Frame: avg=${f1(snapshot.avgFrameMs)}ms max=${f1(snapshot.maxFrameMs)}ms | pcm=${snapshot.pcmCallsPerSec}/s subs=$subCount")
            appendLine("Recent FM: ${snapshot.recentStage.formatLine()}")
            appendLine("Worst  FM: ${snapshot.worstStage.formatLine()}")
            appendLine("Mem: heap=${snapshot.heapUsedMb}/${snapshot.heapMaxMb}MB coil=${snapshot.coilMemMb}MB threads=${snapshot.threadCount}")
            appendLine("Switches: peakHz=$lockPeak bypassPcm=$bypassPcm offload=$offloadOn ticker=$progressOn anims=$animsOn")
            appendLine("Stalls(${snapshot.stallCount}) worst=${snapshot.worstStall.durationMs}ms:")
            append("  $stallLines")
        }
    }

    val statusColor = when {
        snapshot.fps >= (snapshot.peakHz * 0.85f) -> TintBlue
        snapshot.fps >= 45 -> PerfAmber
        else -> PerfRed
    }

    Column(
        modifier = modifier
            .statusBarsPadding()
            .padding(top = 6.dp, end = 10.dp)
            .graphicsLayer {},
        horizontalAlignment = Alignment.End
    ) {
        Surface(
            shape = PillShape,
            color = Color(0xE6111215),
            border = BorderStroke(1.dp, SeparatorColor),
            modifier = Modifier
                .clip(PillShape)
                .clickable { expanded = !expanded }
                .testTag("perf_hud_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Text(
                    text = "${snapshot.fps} FPS · ${snapshot.activeHz}Hz · ${snapshot.maxFrameMs.roundToInt()}ms · pcm:${snapshot.pcmCallsPerSec}/s",
                    style = MonoTextStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(Radius3),
                color = Surface1.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, SeparatorColor),
                modifier = Modifier
                    .padding(top = 6.dp)
                    .width(304.dp)
                    .heightIn(max = 520.dp)
                    .testTag("perf_hud_panel")
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PERF HUD",
                            style = MonoTextStyle.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = TintBlue
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SmallHudButton(
                                label = "Clear",
                                onClick = { accumulator.clearSticky() }
                            )
                            SmallHudButton(
                                label = if (copiedFeedback) "Copied" else "Copy",
                                accent = copiedFeedback,
                                onClick = {
                                    try {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Sonnet Perf Report", buildReportText()))
                                        copiedFeedback = true
                                    } catch (_: Throwable) {
                                        // Ignore
                                    }
                                }
                            )
                            IconButton(
                                onClick = { expanded = false },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = SonnetIcons.Close,
                                    contentDescription = "Close diagnostic panel",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    TelemetryRow("FPS / Min / Hz", "${snapshot.fps} / ${snapshot.minFps} / ${snapshot.activeHz}Hz")
                    TelemetryRow("Frame avg / max", "${f1(snapshot.avgFrameMs)}ms / ${f1(snapshot.maxFrameMs)}ms")
                    TelemetryRow("PCM queueInput", "${snapshot.pcmCallsPerSec}/s (subs: $subCount)")
                    TelemetryRow(
                        "Heap / Coil / Thr",
                        "${snapshot.heapUsedMb}/${snapshot.heapMaxMb}MB · ${snapshot.coilMemMb}MB · ${snapshot.threadCount}"
                    )

                    HorizontalDivider(
                        color = SeparatorColor,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )

                    Text(
                        text = "WORST FRAME STAGES (ms)",
                        style = MonoTextStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val w = snapshot.worstStage
                    TelemetryRow("Total / In / Anim", "${f1(w.totalMs)} / ${f1(w.inputMs)} / ${f1(w.animMs)}")
                    TelemetryRow("Layout / Draw", "${f1(w.layoutMs)} / ${f1(w.drawMs)}")
                    TelemetryRow("Sync / GPU / Swap", "${f1(w.syncMs)} / ${f1(w.gpuMs)} / ${f1(w.swapMs)}")

                    HorizontalDivider(
                        color = SeparatorColor,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )

                    Text(
                        text = "STALL STACK (>40ms · count: ${snapshot.stallCount} · max: ${snapshot.worstStall.durationMs}ms)",
                        style = MonoTextStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = if (snapshot.stallCount > 0) PerfAmber else TextSecondary
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    if (snapshot.worstStall.frames.isEmpty()) {
                        Text(
                            text = "Scroll while playing to capture...",
                            style = MonoTextStyle.copy(fontSize = 9.5.sp),
                            color = TextSecondary
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(Radius2))
                                .background(Color(0x99000000))
                                .padding(6.dp)
                        ) {
                            Text(
                                text = snapshot.worstStall.frames.joinToString("\n"),
                                style = MonoTextStyle.copy(fontSize = 9.sp, lineHeight = 12.sp),
                                color = TextPrimary
                            )
                        }
                    }

                    HorizontalDivider(
                        color = SeparatorColor,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )

                    DiagnosticToggleRow(
                        label = "Lock Peak Display Hz",
                        checked = lockPeak,
                        testTag = "perf_toggle_peak_hz",
                        onCheckedChange = { PerfDiagnostics.lockPeakRefreshRate.value = it }
                    )
                    DiagnosticToggleRow(
                        label = "Bypass Live PCM Tap",
                        checked = bypassPcm,
                        testTag = "perf_toggle_bypass_pcm",
                        onCheckedChange = { audioPlayer.setDiagnosticBypassPcm(it) }
                    )
                    DiagnosticToggleRow(
                        label = "Hardware Audio Offload",
                        checked = offloadOn,
                        testTag = "perf_toggle_offload",
                        onCheckedChange = { audioPlayer.setDiagnosticOffloadEnabled(it) }
                    )
                    DiagnosticToggleRow(
                        label = "Progress Bar Ticker",
                        checked = progressOn,
                        testTag = "perf_toggle_progress",
                        onCheckedChange = { PerfDiagnostics.progressTickerEnabled.value = it }
                    )
                    DiagnosticToggleRow(
                        label = "Wave & Glow Anims",
                        checked = animsOn,
                        testTag = "perf_toggle_anims",
                        onCheckedChange = { PerfDiagnostics.infiniteAnimsEnabled.value = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun SmallHudButton(
    label: String,
    accent: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = PillShape,
        color = if (accent) TintBlue else Surface2,
        border = BorderStroke(1.dp, if (accent) TintBlue else SeparatorColor),
        modifier = Modifier
            .clip(PillShape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MonoTextStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold),
            color = if (accent) Color.White else TextPrimary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

private fun f1(value: Float): String {
    val tenths = (value * 10f).roundToInt().coerceAtLeast(0)
    return "${tenths / 10}.${tenths % 10}"
}

@Composable
private fun TelemetryRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MonoTextStyle.copy(fontSize = 10.sp),
            color = TextSecondary
        )
        Text(
            text = value,
            style = MonoTextStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
            color = TextPrimary
        )
    }
}

@Composable
private fun DiagnosticToggleRow(
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 34.dp)
            .clickable { onCheckedChange(!checked) }
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MonoTextStyle.copy(fontSize = 10.5.sp),
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.scale(0.72f),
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
