package com.example.player

import android.content.Context
import android.content.Intent
import android.media.audiofx.AudioEffect
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.util.Log
import com.example.data.datastore.UserPreferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@Suppress("DEPRECATION")
enum class EqualizerPreset(
    val displayName: String,
    val bassStrength: Short,        // 0 to 1000 (hardware effect strength)
    val virtualizerStrength: Short, // 0 to 1000 (3D / spatializer strength)
    val bandGains: List<Int>        // Gains in dB * 10 (-120 to +120 = -12.0dB to +12.0dB) for [60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz]
) {
    FLAT("Flat", 0, 0, listOf(0, 0, 0, 0, 0)),
    BASS("Bass Boost", 800, 150, listOf(90, 50, -20, 20, 40)),
    ROCK("Rock", 450, 300, listOf(70, 30, -35, 55, 80)),
    POP("Pop", 350, 400, listOf(40, 20, 50, 60, 50)),
    VOCAL_BOOST("Vocal Clarity", 0, 200, listOf(-60, -30, 70, 85, 40)),
    ELECTRONIC("Electronic", 850, 450, listOf(100, 50, -30, 50, 90)),
    ACOUSTIC("Acoustic", 250, 350, listOf(40, 35, 15, 50, 70)),
    THREE_D("3D Surround", 400, 850, listOf(50, 20, 30, 50, 70)),
    CUSTOM("Custom", 0, 0, listOf(0, 0, 0, 0, 0))
}

@Suppress("DEPRECATION")
@OptIn(ExperimentalCoroutinesApi::class)
class EqualizerManager(
    private val context: Context,
    private val userPreferencesDataStore: UserPreferencesDataStore,
    private val coroutineScope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) {
    // Strictly serialized background dispatcher so native AudioEffect Binder IPC never blocks Main Thread.
    private val effectDispatcher = Dispatchers.IO.limitedParallelism(1)

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var isHardwareBassSupported: Boolean = false
    private var isHardwareVirtualizerSupported: Boolean = false
    private var cachedMinRangeMb: Int = -1500
    private var cachedMaxRangeMb: Int = 1500
    private var cachedNumBands: Int = 0

    private val _isEnabled = MutableStateFlow(true)
    val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

    private val _currentPreset = MutableStateFlow(EqualizerPreset.FLAT)
    val currentPreset: StateFlow<EqualizerPreset> = _currentPreset.asStateFlow()

    private val _bassLevel = MutableStateFlow(0) // 0 to 100 %
    val bassLevel: StateFlow<Int> = _bassLevel.asStateFlow()

    private val _virtualizerLevel = MutableStateFlow(0) // 0 to 100 % (3D)
    val virtualizerLevel: StateFlow<Int> = _virtualizerLevel.asStateFlow()

    // 5 frequency bands: [60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz] in dB * 10 (-120 to +120)
    private val _bandGains = MutableStateFlow(listOf(0, 0, 0, 0, 0))
    val bandGains: StateFlow<List<Int>> = _bandGains.asStateFlow()

    private val _bandFrequencyLabels = MutableStateFlow(listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz"))
    val bandFrequencyLabels: StateFlow<List<String>> = _bandFrequencyLabels.asStateFlow()

    companion object {
        internal fun computeHasActiveEffects(
            enabled: Boolean,
            bassLevel: Int,
            virtualizerLevel: Int,
            bandGains: List<Int>
        ): Boolean {
            if (!enabled) return false
            if (bassLevel > 0 || virtualizerLevel > 0) return true
            return bandGains.any { it != 0 }
        }
    }

    private val _hasActiveEffects = MutableStateFlow(false)
    val hasActiveEffects: StateFlow<Boolean> = _hasActiveEffects.asStateFlow()

    private var currentAudioSessionId: Int = 0
    private var hasBroadcastedOpenSession: Boolean = false
    private var persistJob: Job? = null
    private val stateLock = Any()
    private var hasUserMutation: Boolean = false
    @Volatile
    private var hasPendingPersist: Boolean = false

    private fun refreshActiveEffectsFlagLocked() {
        _hasActiveEffects.value = computeHasActiveEffects(
            enabled = _isEnabled.value,
            bassLevel = _bassLevel.value,
            virtualizerLevel = _virtualizerLevel.value,
            bandGains = _bandGains.value
        )
    }

    init {
        coroutineScope.launch(effectDispatcher) {
            try {
                val snapshot = userPreferencesDataStore.getInitialEqualizerSnapshot()
                val applied = synchronized(stateLock) {
                    if (hasUserMutation) {
                        false
                    } else {
                        _isEnabled.value = snapshot.enabled
                        _bassLevel.value = snapshot.bass
                        _virtualizerLevel.value = snapshot.virtualizer
                        _bandGains.value = snapshot.bandGains
                        _currentPreset.value = EqualizerPreset.entries.find { it.name == snapshot.presetName }
                            ?: EqualizerPreset.CUSTOM
                        refreshActiveEffectsFlagLocked()
                        true
                    }
                }

                if (applied && currentAudioSessionId > 0) {
                    syncNativeEffectsLocked()
                }
            } catch (e: Exception) {
                Log.e("EqualizerManager", "Error restoring equalizer settings: ${e.message}")
            }
        }
    }

    private fun hasActiveDspEffect(): Boolean = computeHasActiveEffects(
        enabled = _isEnabled.value,
        bassLevel = _bassLevel.value,
        virtualizerLevel = _virtualizerLevel.value,
        bandGains = _bandGains.value
    )

    fun ensureSessionBound(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        coroutineScope.launch(effectDispatcher) {
            if (currentAudioSessionId != audioSessionId) {
                bindAudioSessionLocked(audioSessionId)
            } else if (!hasActiveDspEffect()) {
                if (equalizer != null || bassBoost != null || virtualizer != null) {
                    releaseEffectsKeepSessionLocked()
                }
            } else {
                val ok = runCatching {
                    syncNativeEffectsLocked()
                }.isSuccess
                if (!ok) {
                    releaseEffectsKeepSessionLocked()
                    syncNativeEffectsLocked()
                }
            }
        }
    }

    fun bindAudioSession(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        coroutineScope.launch(effectDispatcher) {
            bindAudioSessionLocked(audioSessionId)
        }
    }

    private fun bindAudioSessionLocked(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        if (currentAudioSessionId == audioSessionId) {
            syncNativeEffectsLocked()
            return
        }

        releaseLocked()
        currentAudioSessionId = audioSessionId
        syncNativeEffectsLocked()
    }

    private fun syncNativeEffectsLocked() {
        val sessionId = currentAudioSessionId
        if (sessionId <= 0) return

        val enabled = _isEnabled.value
        val bass = _bassLevel.value
        val virt = _virtualizerLevel.value
        val hasNonZeroBand = _bandGains.value.any { it != 0 }

        if (!enabled || (bass == 0 && virt == 0 && !hasNonZeroBand)) {
            releaseEffectsKeepSessionLocked()
            return
        }

        if (!hasBroadcastedOpenSession) {
            hasBroadcastedOpenSession = true
            runCatching {
                val openIntent = Intent(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION).apply {
                    putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
                    putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                    putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                }
                context.sendBroadcast(openIntent)
            }.onFailure { e ->
                Log.w("EqualizerManager", "Audio effect broadcast failed: ${e.message}")
            }
        }

        // Lazily bind BassBoost only when bass > 0
        if (bass > 0) {
            if (bassBoost == null) {
                bassBoost = createWithPriorityFallback(sessionId) { priority, sid ->
                    BassBoost(priority, sid).apply { this.enabled = true }
                }
                isHardwareBassSupported = runCatching { bassBoost?.strengthSupported == true }.getOrDefault(false)
            }
            applyBassEffectLocked()
        } else if (bassBoost != null) {
            runCatching { bassBoost?.release() }
            bassBoost = null
            isHardwareBassSupported = false
        }

        // Lazily bind Virtualizer only when virtualizer > 0
        if (virt > 0) {
            if (virtualizer == null) {
                virtualizer = createWithPriorityFallback(sessionId) { priority, sid ->
                    Virtualizer(priority, sid).apply { this.enabled = true }
                }
                isHardwareVirtualizerSupported = runCatching { virtualizer?.strengthSupported == true }.getOrDefault(false)
            }
            applyVirtualizerEffectLocked()
        } else if (virtualizer != null) {
            runCatching { virtualizer?.release() }
            virtualizer = null
            isHardwareVirtualizerSupported = false
        }

        // Lazily bind Equalizer only when band gains are non-zero or software bass shelf fallback is needed
        val needsEq = hasNonZeroBand || (bass > 0 && !isHardwareBassSupported)
        if (needsEq) {
            if (equalizer == null) {
                equalizer = createWithPriorityFallback(sessionId) { priority, sid ->
                    Equalizer(priority, sid).apply { this.enabled = true }
                }
                equalizer?.let { eq ->
                    runCatching {
                        val range = eq.bandLevelRange
                        cachedMinRangeMb = range?.getOrNull(0)?.toInt() ?: -1500
                        cachedMaxRangeMb = range?.getOrNull(1)?.toInt() ?: 1500
                        cachedNumBands = eq.numberOfBands.toInt().coerceAtLeast(0)
                    }
                }
                updateBandFrequenciesLocked()
            }
            applyBandGainsLocked()
        } else if (equalizer != null) {
            runCatching { equalizer?.release() }
            equalizer = null
            cachedNumBands = 0
        }
    }

    private inline fun <T> createWithPriorityFallback(
        sessionId: Int,
        factory: (priority: Int, sessionId: Int) -> T
    ): T? {
        return try {
            factory(1000, sessionId)
        } catch (first: Exception) {
            try {
                factory(0, sessionId)
            } catch (second: Exception) {
                Log.w("EqualizerManager", "AudioEffect unavailable on session $sessionId: ${second.message}")
                null
            }
        }
    }

    private fun updateBandFrequenciesLocked() {
        val eq = equalizer ?: return
        try {
            val count = cachedNumBands
            if (count <= 0) return

            val targetIndices = if (count == 5) {
                listOf(0, 1, 2, 3, 4)
            } else {
                List(5) { uiIndex ->
                    ((uiIndex * (count - 1)) / 4f).roundToInt().coerceIn(0, count - 1)
                }
            }

            val labels = targetIndices.map { bandIdx ->
                val centerMhz = eq.getCenterFreq(bandIdx.toShort())
                val hz = centerMhz / 1000
                if (hz >= 1000) {
                    val khz = hz / 1000f
                    if (khz % 1f == 0f) "${khz.toInt()} kHz" else String.format(Locale.US, "%.1f kHz", khz)
                } else {
                    "$hz Hz"
                }
            }
            if (labels.size == 5) {
                _bandFrequencyLabels.value = labels
            }
        } catch (e: Exception) {
            Log.e("EqualizerManager", "Error fetching center frequencies: ${e.message}")
        }
    }

    fun setEnabled(enabled: Boolean) {
        synchronized(stateLock) {
            hasUserMutation = true
            _isEnabled.value = enabled
            refreshActiveEffectsFlagLocked()
        }
        coroutineScope.launch(effectDispatcher) {
            syncNativeEffectsLocked()
        }
        persistSettings(immediate = true)
    }

    fun selectPreset(preset: EqualizerPreset) {
        synchronized(stateLock) {
            hasUserMutation = true
            _currentPreset.value = preset
            if (preset != EqualizerPreset.CUSTOM) {
                _bassLevel.value = (preset.bassStrength / 10).coerceIn(0, 100)
                _virtualizerLevel.value = (preset.virtualizerStrength / 10).coerceIn(0, 100)
                _bandGains.value = preset.bandGains
            }
            refreshActiveEffectsFlagLocked()
        }
        coroutineScope.launch(effectDispatcher) {
            syncNativeEffectsLocked()
        }
        persistSettings(immediate = true)
    }

    fun setBass(level: Int) {
        val clamped = level.coerceIn(0, 100)
        synchronized(stateLock) {
            hasUserMutation = true
            _bassLevel.value = clamped
            checkIfCustom()
            refreshActiveEffectsFlagLocked()
        }
        coroutineScope.launch(effectDispatcher) {
            syncNativeEffectsLocked()
        }
        persistSettings()
    }

    fun setVirtualizer(level: Int) {
        val clamped = level.coerceIn(0, 100)
        synchronized(stateLock) {
            hasUserMutation = true
            _virtualizerLevel.value = clamped
            checkIfCustom()
            refreshActiveEffectsFlagLocked()
        }
        coroutineScope.launch(effectDispatcher) {
            syncNativeEffectsLocked()
        }
        persistSettings()
    }

    fun setBandGain(bandIndex: Int, gain: Int) {
        val updated = synchronized(stateLock) {
            val current = _bandGains.value.toMutableList()
            if (bandIndex in current.indices) {
                hasUserMutation = true
                current[bandIndex] = gain.coerceIn(-120, 120)
                _bandGains.value = current
                checkIfCustom()
                refreshActiveEffectsFlagLocked()
                true
            } else {
                false
            }
        }
        if (updated) {
            coroutineScope.launch(effectDispatcher) {
                syncNativeEffectsLocked()
            }
            persistSettings()
        }
    }

    private fun checkIfCustom() {
        val currentPreset = _currentPreset.value
        if (currentPreset != EqualizerPreset.CUSTOM) {
            val matches = currentPreset.bandGains == _bandGains.value &&
                (currentPreset.bassStrength / 10) == _bassLevel.value &&
                (currentPreset.virtualizerStrength / 10) == _virtualizerLevel.value
            if (!matches) {
                _currentPreset.value = EqualizerPreset.CUSTOM
            }
        }
    }

    private fun applyAllSettingsLocked() {
        applyBassEffectLocked()
        applyVirtualizerEffectLocked()
        applyBandGainsLocked()
    }

    private fun applyBassEffectLocked() {
        runCatching {
            bassBoost?.let { effect ->
                effect.enabled = _isEnabled.value
                if (isHardwareBassSupported) {
                    effect.setStrength((_bassLevel.value * 10).coerceIn(0, 1000).toShort())
                }
            }
        }.onFailure { e ->
            Log.e("EqualizerManager", "Error applying bass boost: ${e.message}")
        }
    }

    private fun applyVirtualizerEffectLocked() {
        runCatching {
            virtualizer?.let { effect ->
                effect.enabled = _isEnabled.value
                if (isHardwareVirtualizerSupported) {
                    effect.setStrength((_virtualizerLevel.value * 10).coerceIn(0, 1000).toShort())
                }
            }
        }.onFailure { e ->
            Log.e("EqualizerManager", "Error applying virtualizer: ${e.message}")
        }
    }

    private fun applyBandGainsLocked() {
        val eq = equalizer ?: return
        val numBands = cachedNumBands
        if (numBands <= 0) return
        try {
            val minRange = cachedMinRangeMb
            val maxRange = cachedMaxRangeMb
            val gains = _bandGains.value
            val bassFallbackDb10 = if (!isHardwareBassSupported) (_bassLevel.value * 0.7f) else 0f

            for (i in 0 until numBands) {
                val baseGainDb10 = if (numBands == gains.size) {
                    gains[i].toFloat()
                } else {
                    val pos = (i.toFloat() / (numBands - 1).coerceAtLeast(1)) * (gains.size - 1)
                    val lo = pos.toInt().coerceIn(0, gains.lastIndex)
                    val hi = (lo + 1).coerceIn(0, gains.lastIndex)
                    val t = pos - lo
                    gains[lo] + (gains[hi] - gains[lo]) * t
                }

                val lowShelfExtra = when {
                    numBands <= 1 -> bassFallbackDb10
                    i == 0 -> bassFallbackDb10
                    i == 1 -> bassFallbackDb10 * 0.45f
                    else -> 0f
                }

                val targetMb = ((baseGainDb10 + lowShelfExtra) * 10f)
                    .roundToInt()
                    .coerceIn(minRange, maxRange)
                    .toShort()
                eq.setBandLevel(i.toShort(), targetMb)
            }
            eq.enabled = _isEnabled.value
        } catch (e: Exception) {
            Log.e("EqualizerManager", "Error applying band gains: ${e.message}")
        }
    }

    fun flushPendingSave() {
        if (hasPendingPersist) {
            persistSettings(immediate = true)
        }
    }

    private fun persistSettings(immediate: Boolean = false) {
        val enabled = _isEnabled.value
        val presetName = _currentPreset.value.name
        val bass = _bassLevel.value
        val virtualizer = _virtualizerLevel.value
        val gains = _bandGains.value

        hasPendingPersist = true
        persistJob?.cancel()
        persistJob = coroutineScope.launch(Dispatchers.IO) {
            if (!immediate) {
                delay(300)
            }
            try {
                userPreferencesDataStore.saveEqualizerSettings(
                    enabled = enabled,
                    presetName = presetName,
                    bass = bass,
                    virtualizer = virtualizer,
                    bandGains = gains
                )
                hasPendingPersist = false
            } catch (e: Exception) {
                Log.e("EqualizerManager", "Error persisting equalizer settings: ${e.message}")
            }
        }
    }

    fun release() {
        coroutineScope.launch(effectDispatcher) {
            releaseLocked()
        }
    }

    private fun releaseEffectsKeepSessionLocked() {
        if (hasBroadcastedOpenSession && currentAudioSessionId > 0) {
            hasBroadcastedOpenSession = false
            runCatching {
                val closeIntent = Intent(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION).apply {
                    putExtra(AudioEffect.EXTRA_AUDIO_SESSION, currentAudioSessionId)
                    putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                }
                context.sendBroadcast(closeIntent)
            }.onFailure { e ->
                Log.w("EqualizerManager", "Error broadcasting close session: ${e.message}")
            }
        }
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        isHardwareBassSupported = false
        isHardwareVirtualizerSupported = false
        cachedNumBands = 0
    }

    private fun releaseLocked() {
        releaseEffectsKeepSessionLocked()
        currentAudioSessionId = 0
    }
}
