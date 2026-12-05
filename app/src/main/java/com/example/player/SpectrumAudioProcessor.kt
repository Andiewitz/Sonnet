package com.example.player

import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.cos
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
 */
data class SpectrumFrame(
    val bands: FloatArray = FloatArray(BAND_COUNT),
    val rms: Float = 0f
) {
    companion object {
        const val BAND_COUNT = 24
        val EMPTY = SpectrumFrame(FloatArray(BAND_COUNT), 0f)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SpectrumFrame) return false
        return rms == other.rms && bands.contentEquals(other.bands)
    }

    override fun hashCode(): Int = 31 * bands.contentHashCode() + rms.hashCode()
}

/**
 * Pass-through Media3 AudioProcessor that taps decoded 16-bit PCM frames directly from
 * ExoPlayer's audio pipeline — no RECORD_AUDIO permission required.
 *
 * Audio output is copied untouched while a 1024-sample mono ring buffer feeds a Hann-windowed
 * iterative radix-2 Cooley-Tukey FFT mapped into 24 smoothed logarithmic frequency bands.
 */
@OptIn(UnstableApi::class)
class SpectrumAudioProcessor : BaseAudioProcessor() {

    companion object {
        const val FFT_SIZE = 1024
        const val BAND_COUNT = SpectrumFrame.BAND_COUNT
        private const val MIN_FREQ_HZ = 40f
        private const val MAX_FREQ_HZ = 16_000f
        private const val EMIT_INTERVAL_MS = 33L // ~30 fps
        private const val ATTACK_ALPHA = 0.58f
        private const val DECAY_ALPHA = 0.20f

        private val hannWindow: FloatArray = FloatArray(FFT_SIZE) { i ->
            (0.5 * (1.0 - cos(2.0 * PI * i / (FFT_SIZE - 1)))).toFloat()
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

            // Apply Hann window
            if (n == FFT_SIZE) {
                for (i in 0 until n) {
                    real[i] = samples[i] * hannWindow[i]
                }
            } else {
                for (i in 0 until n) {
                    val w = (0.5 * (1.0 - cos(2.0 * PI * i / (n - 1)))).toFloat()
                    real[i] = samples[i] * w
                }
            }

            // Bit-reversal permutation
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

            // Iterative Cooley-Tukey butterfly stages
            var len = 2
            while (len <= n) {
                val halfLen = len shr 1
                val angleStep = (-2.0 * PI / len)
                val wStepR = cos(angleStep).toFloat()
                val wStepI = sin(angleStep).toFloat()
                var start = 0
                while (start < n) {
                    var wR = 1f
                    var wI = 0f
                    for (k in 0 until halfLen) {
                        val uR = real[start + k]
                        val uI = imag[start + k]
                        val idx = start + k + halfLen
                        val vR = real[idx] * wR - imag[idx] * wI
                        val vI = real[idx] * wR + imag[idx] * wI
                        real[start + k] = uR + vR
                        imag[start + k] = uI + vI
                        real[idx] = uR - vR
                        imag[idx] = uI - vI
                        val nextWR = wR * wStepR - wI * wStepI
                        wI = wR * wStepI + wI * wStepR
                        wR = nextWR
                    }
                    start += len
                }
                len = len shl 1
            }

            val halfN = n / 2
            val nyquist = sampleRate / 2f
            val minFreq = MIN_FREQ_HZ.coerceAtMost(nyquist * 0.5f)
            val maxFreq = MAX_FREQ_HZ.coerceAtMost(nyquist)
            val logRatio = ln((maxFreq / minFreq).toDouble())

            val bands = FloatArray(bandCount)
            val scale = 2f / n

            for (b in 0 until bandCount) {
                val f0 = (minFreq * kotlin.math.exp(logRatio * b / bandCount)).toFloat()
                val f1 = (minFreq * kotlin.math.exp(logRatio * (b + 1) / bandCount)).toFloat()
                val binStart = ((f0 / nyquist) * halfN).toInt().coerceIn(1, halfN - 1)
                val binEnd = ((f1 / nyquist) * halfN).toInt().coerceIn(binStart, halfN - 1)

                var peakMag = 0f
                for (bin in binStart..binEnd) {
                    val mag = sqrt(real[bin] * real[bin] + imag[bin] * imag[bin]) * scale
                    if (mag > peakMag) peakMag = mag
                }

                if (peakMag <= 1e-6f) {
                    bands[b] = 0f
                } else {
                    // Convert to perceptual dBFS mapped from [-56 dB .. -4 dB] -> [0f .. 1f]
                    val db = 20f * log10(peakMag)
                    // Gentle high-frequency tilt compensation (+0 to +6 dB) for visual balance
                    val tiltDb = (b.toFloat() / max(1, bandCount - 1)) * 6f
                    val normalized = ((db + tiltDb + 56f) / 52f).coerceIn(0f, 1f)
                    bands[b] = normalized.pow(1.15f)
                }
            }
            return bands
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

    private val ringBuffer = FloatArray(FFT_SIZE)
    private val snapshot = FloatArray(FFT_SIZE)
    private val smoothedBands = FloatArray(BAND_COUNT)
    private var smoothedRms = 0f
    private var ringIndex = 0
    private var lastEmitMs = 0L

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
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

        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        val sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8000)

        // Tap PCM 16-bit LE frames without advancing the original buffer position before copying
        val startPos = inputBuffer.position()
        val frameBytes = channels * 2
        val frameCount = remaining / frameBytes
        var offset = startPos

        for (f in 0 until frameCount) {
            var monoSum = 0f
            for (ch in 0 until channels) {
                val lo = inputBuffer.get(offset).toInt() and 0xFF
                val hi = inputBuffer.get(offset + 1).toInt()
                val sample = ((hi shl 8) or lo).toShort()
                monoSum += sample / 32768f
                offset += 2
            }
            ringBuffer[ringIndex] = monoSum / channels
            ringIndex = (ringIndex + 1) and (FFT_SIZE - 1)
        }

        // Emit throttled FFT snapshot (~30 fps)
        val now = SystemClock.elapsedRealtime()
        if (now - lastEmitMs >= EMIT_INTERVAL_MS) {
            lastEmitMs = now
            var readIdx = ringIndex
            for (i in 0 until FFT_SIZE) {
                snapshot[i] = ringBuffer[readIdx]
                readIdx = (readIdx + 1) and (FFT_SIZE - 1)
            }
            val rawBands = computeSpectrumBands(snapshot, sampleRate, BAND_COUNT)
            val rawRms = computeRms(snapshot)

            for (i in 0 until BAND_COUNT) {
                val target = rawBands[i]
                val prev = smoothedBands[i]
                val alpha = if (target > prev) ATTACK_ALPHA else DECAY_ALPHA
                smoothedBands[i] = prev + (target - prev) * alpha
            }
            val rmsAlpha = if (rawRms > smoothedRms) ATTACK_ALPHA else DECAY_ALPHA
            smoothedRms += (rawRms - smoothedRms) * rmsAlpha

            _spectrumFlow.value = SpectrumFrame(
                bands = smoothedBands.copyOf(),
                rms = min(1f, smoothedRms * 2.2f)
            )
        }

        // Pass audio through bit-identically
        val outputBuffer = replaceOutputBuffer(remaining)
        outputBuffer.put(inputBuffer)
        outputBuffer.flip()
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
        smoothedBands.fill(0f)
        smoothedRms = 0f
        _spectrumFlow.value = SpectrumFrame.EMPTY
    }
}
