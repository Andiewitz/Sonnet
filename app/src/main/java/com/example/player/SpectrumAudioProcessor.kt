package com.example.player

import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.debug.PerfDiagnostics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Snapshot of real-time decoded PCM audio spectrum.
 * [bands] are normalized magnitudes in [0f..1f] mapped across 24 logarithmic frequency bins.
 * [rms] is normalized root-mean-square signal energy in [0f..1f].
 * [frameId] is a monotonic sequence number used on live emissions to avoid array equality scans.
 */
data class SpectrumFrame(
    val bands: FloatArray = FloatArray(BAND_COUNT),
    val rms: Float = 0f,
    val frameId: Long = 0L
) {
    companion object {
        const val BAND_COUNT = 24
        val EMPTY = SpectrumFrame(FloatArray(BAND_COUNT), 0f, 0L)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SpectrumFrame) return false
        if (frameId != 0L || other.frameId != 0L) {
            return frameId == other.frameId
        }
        return rms == other.rms && bands.contentEquals(other.bands)
    }

    override fun hashCode(): Int {
        if (frameId != 0L) return frameId.hashCode()
        return 31 * bands.contentHashCode() + rms.hashCode()
    }
}

/**
 * Pass-through Media3 [BaseAudioProcessor] that taps decoded 16-bit PCM frames directly from
 * ExoPlayer's audio pipeline — no RECORD_AUDIO permission required.
 *
 * Strictly obeys Media3's buffer ownership contract by copying incoming bytes into the owned
 * direct buffer from [replaceOutputBuffer] before returning, preventing MediaCodec buffer-reuse
 * crackling/corruption.
 *
 * Heavy 1024-point radix-2 FFT math runs asynchronously on a dedicated single-threaded background
 * dispatcher using a lock-free handoff snapshot so the real-time audio thread is never stalled.
 * All tapping and DSP are skipped completely when [spectrumFlow] has no active collectors.
 */
@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalCoroutinesApi::class)
class SpectrumAudioProcessor : BaseAudioProcessor() {

    companion object {
        const val FFT_SIZE = 1024
        const val BAND_COUNT = SpectrumFrame.BAND_COUNT
        private const val FFT_STAGES = 10 // log2(1024)
        private const val MIN_FREQ_HZ = 40f
        private const val MAX_FREQ_HZ = 16_000f
        private const val EMIT_INTERVAL_MS = 33L // ~30 fps
        private const val ATTACK_ALPHA = 0.58f
        private const val DECAY_ALPHA = 0.20f

        private val hannWindow: FloatArray = FloatArray(FFT_SIZE) { i ->
            (0.5 * (1.0 - cos(2.0 * PI * i / (FFT_SIZE - 1)))).toFloat()
        }

        private val bitReversalLut: IntArray = IntArray(FFT_SIZE).apply {
            var j = 0
            for (i in 1 until FFT_SIZE) {
                var bit = FFT_SIZE shr 1
                while (j and bit != 0) {
                    j = j xor bit
                    bit = bit shr 1
                }
                j = j xor bit
                this[i] = j
            }
        }

        private val twiddleCosLut: Array<FloatArray> = Array(FFT_STAGES) { stage ->
            val len = 2 shl stage
            val halfLen = 1 shl stage
            FloatArray(halfLen) { k -> cos(-2.0 * PI * k / len).toFloat() }
        }

        private val twiddleSinLut: Array<FloatArray> = Array(FFT_STAGES) { stage ->
            val len = 2 shl stage
            val halfLen = 1 shl stage
            FloatArray(halfLen) { k -> sin(-2.0 * PI * k / len).toFloat() }
        }

        private val defaultTiltDbLut: FloatArray = FloatArray(BAND_COUNT) { b ->
            (b.toFloat() / max(1, BAND_COUNT - 1)) * 6f
        }

        private fun populateBandBinLut(
            fftSize: Int,
            sampleRate: Int,
            bandCount: Int,
            binStarts: IntArray,
            binEnds: IntArray
        ) {
            val halfN = fftSize / 2
            val nyquist = sampleRate / 2f
            val minFreq = MIN_FREQ_HZ.coerceAtMost(nyquist * 0.5f)
            val maxFreq = MAX_FREQ_HZ.coerceAtMost(nyquist)
            val logRatio = ln((maxFreq / minFreq).toDouble())

            for (b in 0 until bandCount) {
                val f0 = (minFreq * exp(logRatio * b / bandCount)).toFloat()
                val f1 = (minFreq * exp(logRatio * (b + 1) / bandCount)).toFloat()
                val binStart = ((f0 / nyquist) * halfN).toInt().coerceIn(1, halfN - 1)
                val binEnd = ((f1 / nyquist) * halfN).toInt().coerceIn(binStart, halfN - 1)
                binStarts[b] = binStart
                binEnds[b] = binEnd
            }
        }

        /**
         * Pure DSP helper: runs Hann window + radix-2 Cooley-Tukey FFT over [samples]
         * (length must be a power of 2, typically [FFT_SIZE]) and groups magnitudes into
         * [bandCount] logarithmically spaced frequency bands normalized to [0f..1f].
         */
        fun computeSpectrumBands(
            samples: FloatArray,
            sampleRate: Int,
            bandCount: Int = BAND_COUNT
        ): FloatArray {
            val n = samples.size
            if (n < 2 || (n and (n - 1)) != 0 || sampleRate <= 0 || bandCount <= 0) {
                return FloatArray(bandCount.coerceAtLeast(0))
            }
            val real = FloatArray(n)
            val imag = FloatArray(n)
            val outBands = FloatArray(bandCount)
            val binStarts = IntArray(bandCount)
            val binEnds = IntArray(bandCount)
            populateBandBinLut(n, sampleRate, bandCount, binStarts, binEnds)
            computeSpectrumBandsInto(
                samples = samples,
                bandCount = bandCount,
                real = real,
                imag = imag,
                outBands = outBands,
                binStarts = binStarts,
                binEnds = binEnds
            )
            return outBands
        }

        private fun computeSpectrumBandsInto(
            samples: FloatArray,
            bandCount: Int,
            real: FloatArray,
            imag: FloatArray,
            outBands: FloatArray,
            binStarts: IntArray,
            binEnds: IntArray
        ) {
            val n = samples.size
            imag.fill(0f, 0, n)

            if (n == FFT_SIZE) {
                // Fused Hann window + bit-reversal scatter using precomputed LUTs
                for (i in 0 until FFT_SIZE) {
                    real[bitReversalLut[i]] = samples[i] * hannWindow[i]
                }

                // Iterative Cooley-Tukey butterfly stages with precomputed twiddle LUTs
                for (stage in 0 until FFT_STAGES) {
                    val len = 2 shl stage
                    val halfLen = 1 shl stage
                    val cosTable = twiddleCosLut[stage]
                    val sinTable = twiddleSinLut[stage]
                    var start = 0
                    while (start < FFT_SIZE) {
                        for (k in 0 until halfLen) {
                            val uIdx = start + k
                            val vIdx = uIdx + halfLen
                            val uR = real[uIdx]
                            val uI = imag[uIdx]
                            val wR = cosTable[k]
                            val wI = sinTable[k]
                            val rVal = real[vIdx]
                            val iVal = imag[vIdx]
                            val vR = rVal * wR - iVal * wI
                            val vI = rVal * wI + iVal * wR
                            real[uIdx] = uR + vR
                            imag[uIdx] = uI + vI
                            real[vIdx] = uR - vR
                            imag[vIdx] = uI - vI
                        }
                        start += len
                    }
                }
            } else {
                // Generic power-of-2 fallback path
                for (i in 0 until n) {
                    val w = (0.5 * (1.0 - cos(2.0 * PI * i / (n - 1)))).toFloat()
                    real[i] = samples[i] * w
                }

                var j = 0
                for (i in 1 until n) {
                    var bit = n shr 1
                    while (j and bit != 0) {
                        j = j xor bit
                        bit = bit shr 1
                    }
                    j = j xor bit
                    if (i < j) {
                        val tmpR = real[i]
                        real[i] = real[j]
                        real[j] = tmpR
                    }
                }

                var len = 2
                while (len <= n) {
                    val halfLen = len shr 1
                    val angleStep = -2.0 * PI / len
                    val wStepR = cos(angleStep).toFloat()
                    val wStepI = sin(angleStep).toFloat()
                    var start = 0
                    while (start < n) {
                        var wR = 1f
                        var wI = 0f
                        for (k in 0 until halfLen) {
                            val uIdx = start + k
                            val vIdx = uIdx + halfLen
                            val uR = real[uIdx]
                            val uI = imag[uIdx]
                            val rVal = real[vIdx]
                            val iVal = imag[vIdx]
                            val vR = rVal * wR - iVal * wI
                            val vI = rVal * wI + iVal * wR
                            real[uIdx] = uR + vR
                            imag[uIdx] = uI + vI
                            real[vIdx] = uR - vR
                            imag[vIdx] = uI - vI
                            val nextWR = wR * wStepR - wI * wStepI
                            wI = wR * wStepI + wI * wStepR
                            wR = nextWR
                        }
                        start += len
                    }
                    len = len shl 1
                }
            }

            val scale = 2f / n
            val useDefaultTilt = bandCount == BAND_COUNT
            val tiltDenom = max(1, bandCount - 1).toFloat()

            for (b in 0 until bandCount) {
                val binStart = binStarts[b]
                val binEnd = binEnds[b]

                var peakMagSq = 0f
                for (bin in binStart..binEnd) {
                    val r = real[bin]
                    val im = imag[bin]
                    val magSq = r * r + im * im
                    if (magSq > peakMagSq) peakMagSq = magSq
                }

                val peakMag = sqrt(peakMagSq) * scale
                if (peakMag <= 1e-6f) {
                    outBands[b] = 0f
                } else {
                    // Convert to perceptual dBFS mapped from [-56 dB .. -4 dB] -> [0f .. 1f]
                    val db = 20f * log10(peakMag)
                    // Gentle high-frequency tilt compensation (+0 to +6 dB) for visual balance
                    val tiltDb = if (useDefaultTilt) defaultTiltDbLut[b] else (b / tiltDenom) * 6f
                    val normalized = ((db + tiltDb + 56f) / 52f).coerceIn(0f, 1f)
                    outBands[b] = normalized.pow(1.15f)
                }
            }
        }

        fun computeRms(samples: FloatArray): Float {
            if (samples.isEmpty()) return 0f
            var sumSq = 0.0
            for (s in samples) {
                sumSq += s * s
            }
            return sqrt(sumSq / samples.size).toFloat().coerceIn(0f, 1f)
        }
    }

    private val _spectrumFlow = MutableStateFlow(SpectrumFrame.EMPTY)
    val spectrumFlow: StateFlow<SpectrumFrame> = _spectrumFlow.asStateFlow()

    /** Active UI collector count used by [AudioPlayer] to toggle hardware audio offload. */
    val subscriptionCount: StateFlow<Int> get() = _spectrumFlow.subscriptionCount

    // Dedicated single-thread scope for off-audio-thread FFT math
    private val fftScope = CoroutineScope(
        Dispatchers.Default.limitedParallelism(1) + SupervisorJob()
    )
    private val fftInFlight = AtomicBoolean(false)
    private val frameCounter = AtomicLong(0L)

    // Audio-thread ring buffer (touched strictly inside queueInput / onReset)
    private val ringBuffer = FloatArray(FFT_SIZE)
    private var ringIndex = 0
    private var lastEmitMs = 0L
    private var hasActiveEmission = false

    // Shared lock-free handoff buffer (written by audio thread only when fftInFlight transitions false -> true)
    private val pendingSnapshot = FloatArray(FFT_SIZE)
    @Volatile
    private var pendingSampleRate = 44_100
    @Volatile
    private var resetSmoothingPending = false

    // Background worker scratch buffers (touched strictly on fftScope single thread)
    private val realScratch = FloatArray(FFT_SIZE)
    private val imagScratch = FloatArray(FFT_SIZE)
    private val rawBandsScratch = FloatArray(BAND_COUNT)
    private val smoothedBands = FloatArray(BAND_COUNT)
    private val outputBandsA = FloatArray(BAND_COUNT)
    private val outputBandsB = FloatArray(BAND_COUNT)
    private val binStartsLut = IntArray(BAND_COUNT)
    private val binEndsLut = IntArray(BAND_COUNT)
    private var workerCachedSampleRate = -1
    private var smoothedRms = 0f
    private var useBufferA = true

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (PerfDiagnostics.bypassPcmProcessor.value) {
            return AudioFormat.NOT_SET
        }
        // Support standard 16-bit PCM cleanly; pass other encodings through untouched.
        return if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT && inputAudioFormat.channelCount > 0) {
            inputAudioFormat
        } else {
            AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return
        PerfDiagnostics.recordPcmQueueCall()

        // 1. Tap PCM frames ONLY when UI is actively collecting the live spectrum and not bypassed
        if (!PerfDiagnostics.bypassPcmProcessor.value && _spectrumFlow.subscriptionCount.value > 0) {
            val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
            val sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8000)

            val startPos = inputBuffer.position()
            val frameBytes = channels * 2
            val frameCount = remaining / frameBytes
            val normFactor = (1f / channels) / 32768f
            var offset = startPos

            for (f in 0 until frameCount) {
                var monoSum = 0
                for (ch in 0 until channels) {
                    val lo = inputBuffer.get(offset).toInt() and 0xFF
                    val hi = inputBuffer.get(offset + 1).toInt()
                    monoSum += ((hi shl 8) or lo).toShort().toInt()
                    offset += 2
                }
                ringBuffer[ringIndex] = monoSum * normFactor
                ringIndex = (ringIndex + 1) and (FFT_SIZE - 1)
            }

            // Hand off unwrapped 1024-sample window to background FFT thread at ~30 fps (never blocks audio)
            val now = SystemClock.elapsedRealtime()
            if (now - lastEmitMs >= EMIT_INTERVAL_MS && fftInFlight.compareAndSet(false, true)) {
                lastEmitMs = now
                val tailCount = FFT_SIZE - ringIndex
                System.arraycopy(ringBuffer, ringIndex, pendingSnapshot, 0, tailCount)
                if (ringIndex > 0) {
                    System.arraycopy(ringBuffer, 0, pendingSnapshot, tailCount, ringIndex)
                }
                pendingSampleRate = sampleRate
                hasActiveEmission = true

                fftScope.launch {
                    try {
                        processPendingSnapshot()
                    } finally {
                        fftInFlight.set(false)
                    }
                }
            }
        } else if (hasActiveEmission) {
            resetSpectrum()
        }

        // 2. Safe Media3 BaseAudioProcessor bulk copy into owned direct output buffer (<0.01 ms).
        //    Prevents MediaCodec from overwriting memory before AudioTrack.write() reads it.
        val outBuffer = replaceOutputBuffer(remaining)
        outBuffer.put(inputBuffer)
        outBuffer.flip()
    }

    private fun processPendingSnapshot() {
        if (_spectrumFlow.subscriptionCount.value <= 0) {
            resetSmoothingPending = true
            _spectrumFlow.value = SpectrumFrame.EMPTY
            return
        }

        if (resetSmoothingPending) {
            resetSmoothingPending = false
            smoothedBands.fill(0f)
            smoothedRms = 0f
        }

        val sr = pendingSampleRate
        if (sr != workerCachedSampleRate) {
            workerCachedSampleRate = sr
            populateBandBinLut(FFT_SIZE, sr, BAND_COUNT, binStartsLut, binEndsLut)
        }

        computeSpectrumBandsInto(
            samples = pendingSnapshot,
            bandCount = BAND_COUNT,
            real = realScratch,
            imag = imagScratch,
            outBands = rawBandsScratch,
            binStarts = binStartsLut,
            binEnds = binEndsLut
        )
        val rawRms = computeRms(pendingSnapshot)

        val targetOut = if (useBufferA) outputBandsA else outputBandsB
        useBufferA = !useBufferA

        for (i in 0 until BAND_COUNT) {
            val target = rawBandsScratch[i]
            val prev = smoothedBands[i]
            val alpha = if (target > prev) ATTACK_ALPHA else DECAY_ALPHA
            val next = prev + (target - prev) * alpha
            smoothedBands[i] = next
            targetOut[i] = next
        }
        val rmsAlpha = if (rawRms > smoothedRms) ATTACK_ALPHA else DECAY_ALPHA
        smoothedRms += (rawRms - smoothedRms) * rmsAlpha

        if (_spectrumFlow.subscriptionCount.value > 0 && !resetSmoothingPending) {
            _spectrumFlow.value = SpectrumFrame(
                bands = targetOut,
                rms = min(1f, smoothedRms * 2.2f),
                frameId = frameCounter.incrementAndGet()
            )
        }
    }

    override fun onFlush() {
        resetSpectrum()
    }

    override fun onReset() {
        ringBuffer.fill(0f)
        ringIndex = 0
        resetSpectrum()
    }

    fun resetSpectrum() {
        hasActiveEmission = false
        resetSmoothingPending = true
        _spectrumFlow.value = SpectrumFrame.EMPTY
    }

    fun release() {
        resetSpectrum()
        fftScope.cancel()
    }
}
