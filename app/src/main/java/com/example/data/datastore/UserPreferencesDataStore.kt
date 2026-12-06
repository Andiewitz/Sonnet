package com.example.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

class UserPreferencesDataStore(
    private val context: Context
) {
    companion object {
        private val LAST_PLAYED_TRACK_ID = stringPreferencesKey("last_played_track_id")
        private val HIGH_QUALITY_AUDIO = booleanPreferencesKey("high_quality_audio")
        private val GAPLESS_PLAYBACK = booleanPreferencesKey("gapless_playback")
        private val NORMALIZE_VOLUME = booleanPreferencesKey("normalize_volume")
        private val SHUFFLE_MODE = booleanPreferencesKey("shuffle_mode")
        private val REPEAT_MODE = intPreferencesKey("repeat_mode")
        private val CROSSFADE_ENABLED = booleanPreferencesKey("crossfade_enabled")
        private val CROSSFADE_DURATION_SECONDS = intPreferencesKey("crossfade_duration_seconds")
        private val USER_NAME = stringPreferencesKey("user_name")
        private val FAVORITE_TRACK_IDS = stringSetPreferencesKey("favorite_track_ids")

        // Equalizer preferences
        private val EQUALIZER_ENABLED = booleanPreferencesKey("equalizer_enabled")
        private val EQUALIZER_PRESET = stringPreferencesKey("equalizer_preset")
        private val EQUALIZER_BASS = intPreferencesKey("equalizer_bass")
        private val EQUALIZER_VIRTUALIZER = intPreferencesKey("equalizer_virtualizer")
        private val EQUALIZER_BAND_GAINS = stringPreferencesKey("equalizer_band_gains")

        // Audio focus & developer options
        private val PLAY_OVER_OTHER_MEDIA = booleanPreferencesKey("play_over_other_media")
        private val DEVELOPER_OPTIONS_UNLOCKED = booleanPreferencesKey("developer_options_unlocked")
        private val PERF_HUD_ENABLED = booleanPreferencesKey("perf_hud_enabled")
    }

    private val safeDataFlow: Flow<Preferences> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }

    val lastPlayedTrackId: Flow<String?> = safeDataFlow.map { it[LAST_PLAYED_TRACK_ID] }
    val isHighQualityAudio: Flow<Boolean> = safeDataFlow.map { it[HIGH_QUALITY_AUDIO] ?: true }
    val isGaplessPlayback: Flow<Boolean> = safeDataFlow.map { it[GAPLESS_PLAYBACK] ?: true }
    val isNormalizeVolume: Flow<Boolean> = safeDataFlow.map { it[NORMALIZE_VOLUME] ?: false }
    val playOverOtherMedia: Flow<Boolean> = safeDataFlow.map { it[PLAY_OVER_OTHER_MEDIA] ?: false }
    val developerOptionsUnlocked: Flow<Boolean> = safeDataFlow.map { it[DEVELOPER_OPTIONS_UNLOCKED] ?: false }
    val perfHudEnabled: Flow<Boolean> = safeDataFlow.map { it[PERF_HUD_ENABLED] ?: false }
    val shuffleMode: Flow<Boolean> = safeDataFlow.map { it[SHUFFLE_MODE] ?: false }
    val crossfadeEnabled: Flow<Boolean> = safeDataFlow.map { it[CROSSFADE_ENABLED] ?: true }
    val crossfadeDurationSeconds: Flow<Int> = safeDataFlow.map { it[CROSSFADE_DURATION_SECONDS] ?: 4 }
    val userName: Flow<String> = safeDataFlow.map { it[USER_NAME] ?: "Andrei" }
    val favoriteTrackIds: Flow<Set<Long>> = safeDataFlow.map { prefs ->
        prefs[FAVORITE_TRACK_IDS]
            ?.mapNotNull { it.toLongOrNull() }
            ?.toSet()
            ?: emptySet()
    }
    val repeatMode: Flow<Int> = safeDataFlow.map { prefs ->
        val saved = prefs[REPEAT_MODE]
        if (saved == androidx.media3.common.Player.REPEAT_MODE_ONE) {
            androidx.media3.common.Player.REPEAT_MODE_ONE
        } else {
            androidx.media3.common.Player.REPEAT_MODE_ALL
        }
    }

    val equalizerEnabled: Flow<Boolean> = safeDataFlow.map { it[EQUALIZER_ENABLED] ?: true }
    val equalizerPreset: Flow<String> = safeDataFlow.map { it[EQUALIZER_PRESET] ?: "FLAT" }
    val equalizerBass: Flow<Int> = safeDataFlow.map { it[EQUALIZER_BASS] ?: 0 }
    val equalizerVirtualizer: Flow<Int> = safeDataFlow.map { it[EQUALIZER_VIRTUALIZER] ?: 0 }
    val equalizerBandGains: Flow<List<Int>> = safeDataFlow.map { prefs ->
        val saved = prefs[EQUALIZER_BAND_GAINS]
        if (saved != null) {
            val parsed = saved.split(",").mapNotNull { it.trim().toIntOrNull() }
            if (parsed.size == 5) parsed else listOf(0, 0, 0, 0, 0)
        } else {
            listOf(0, 0, 0, 0, 0)
        }
    }

    suspend fun saveLastPlayedTrackId(id: String) {
        context.dataStore.edit { it[LAST_PLAYED_TRACK_ID] = id }
    }

    suspend fun setHighQualityAudio(enabled: Boolean) {
        context.dataStore.edit { it[HIGH_QUALITY_AUDIO] = enabled }
    }

    suspend fun setGaplessPlayback(enabled: Boolean) {
        context.dataStore.edit { it[GAPLESS_PLAYBACK] = enabled }
    }

    suspend fun setNormalizeVolume(enabled: Boolean) {
        context.dataStore.edit { it[NORMALIZE_VOLUME] = enabled }
    }

    suspend fun setPlayOverOtherMedia(enabled: Boolean) {
        context.dataStore.edit { it[PLAY_OVER_OTHER_MEDIA] = enabled }
    }

    suspend fun setDeveloperOptionsUnlocked(unlocked: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[DEVELOPER_OPTIONS_UNLOCKED] = unlocked
            if (!unlocked) {
                prefs[PERF_HUD_ENABLED] = false
            }
        }
    }

    suspend fun setPerfHudEnabled(enabled: Boolean) {
        context.dataStore.edit { it[PERF_HUD_ENABLED] = enabled }
    }

    suspend fun setShuffleMode(enabled: Boolean) {
        context.dataStore.edit { it[SHUFFLE_MODE] = enabled }
    }

    suspend fun setCrossfadeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[CROSSFADE_ENABLED] = enabled }
    }

    suspend fun setCrossfadeDurationSeconds(seconds: Int) {
        context.dataStore.edit { it[CROSSFADE_DURATION_SECONDS] = seconds.coerceIn(1, 12) }
    }

    suspend fun setUserName(name: String) {
        val trimmed = name.trim().ifEmpty { "User" }
        context.dataStore.edit { it[USER_NAME] = trimmed }
    }

    suspend fun toggleFavoriteTrack(trackId: Long): Boolean {
        var nowFavorited = false
        context.dataStore.edit { prefs ->
            val current = prefs[FAVORITE_TRACK_IDS]?.toMutableSet() ?: mutableSetOf()
            val key = trackId.toString()
            if (current.contains(key)) {
                current.remove(key)
                nowFavorited = false
            } else {
                current.add(key)
                nowFavorited = true
            }
            prefs[FAVORITE_TRACK_IDS] = current
        }
        return nowFavorited
    }

    suspend fun setRepeatMode(mode: Int) {
        val sanitizedMode = if (mode == androidx.media3.common.Player.REPEAT_MODE_ONE) {
            androidx.media3.common.Player.REPEAT_MODE_ONE
        } else {
            androidx.media3.common.Player.REPEAT_MODE_ALL
        }
        context.dataStore.edit { it[REPEAT_MODE] = sanitizedMode }
    }

    suspend fun saveEqualizerSettings(
        enabled: Boolean,
        presetName: String,
        bass: Int,
        virtualizer: Int,
        bandGains: List<Int>
    ) {
        context.dataStore.edit { prefs ->
            prefs[EQUALIZER_ENABLED] = enabled
            prefs[EQUALIZER_PRESET] = presetName
            prefs[EQUALIZER_BASS] = bass
            prefs[EQUALIZER_VIRTUALIZER] = virtualizer
            prefs[EQUALIZER_BAND_GAINS] = bandGains.joinToString(",")
        }
    }

    suspend fun getInitialEqualizerSnapshot(): EqualizerPreferencesSnapshot {
        val prefs = safeDataFlow.first()
        val gainsStr = prefs[EQUALIZER_BAND_GAINS]
        val parsedGains = if (gainsStr != null) {
            val parsed = gainsStr.split(",").mapNotNull { it.trim().toIntOrNull() }
            if (parsed.size == 5) parsed else listOf(0, 0, 0, 0, 0)
        } else {
            listOf(0, 0, 0, 0, 0)
        }
        return EqualizerPreferencesSnapshot(
            enabled = prefs[EQUALIZER_ENABLED] ?: true,
            presetName = prefs[EQUALIZER_PRESET] ?: "FLAT",
            bass = prefs[EQUALIZER_BASS] ?: 0,
            virtualizer = prefs[EQUALIZER_VIRTUALIZER] ?: 0,
            bandGains = parsedGains
        )
    }
}

data class EqualizerPreferencesSnapshot(
    val enabled: Boolean,
    val presetName: String,
    val bass: Int,
    val virtualizer: Int,
    val bandGains: List<Int>
)
