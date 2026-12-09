package com.example.player

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import com.example.data.datastore.UserPreferencesDataStore
import com.example.debug.PerfDiagnostics
import com.example.domain.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackErrorNotice(
    val trackTitle: String,
    val skippedToNext: Boolean
)

class AudioPlayer(
    private val context: Context,
    val userPreferencesDataStore: UserPreferencesDataStore
) {
    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    val equalizerManager = EqualizerManager(context.applicationContext, userPreferencesDataStore, scope)

    val queueManager = QueueManager()

    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var currentLoudnessSessionId: Int = 0
    private var isNormalizeVolume = false
    private val _normalizeVolumeEnabled = MutableStateFlow(false)

    companion object {

        internal fun buildAudioOffloadPreferences(
            enableOffload: Boolean
        ): TrackSelectionParameters.AudioOffloadPreferences {
            val mode = if (enableOffload) {
                TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED
            } else {
                TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED
            }
            return TrackSelectionParameters.AudioOffloadPreferences.Builder()
                .setAudioOffloadMode(mode)
                .setIsGaplessSupportRequired(false)
                .setIsSpeedChangeSupportRequired(false)
                .build()
        }

        internal fun shouldStartPlaybackService(
            isServiceRunning: Boolean,
            nowElapsedMs: Long,
            lastStartElapsedMs: Long,
            minIntervalMs: Long = 500L
        ): Boolean {
            if (isServiceRunning) return false
            return lastStartElapsedMs == 0L || (nowElapsedMs - lastStartElapsedMs) >= minIntervalMs
        }

        internal fun shouldPauseOnAudioFocusChange(
            playOverOtherMedia: Boolean,
            focusChange: Int
        ): Boolean {
            if (playOverOtherMedia) return false
            return focusChange == AudioManager.AUDIOFOCUS_LOSS ||
                focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT ||
                focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK
        }

        internal const val MAX_CONSECUTIVE_PLAYBACK_ERRORS = 3
        internal const val SLEEP_TIMER_FADE_MS = 3_000L

        internal fun canAutoSkipAfterPlaybackError(
            consecutiveErrors: Int,
            queueSize: Int,
            maxConsecutiveErrors: Int = MAX_CONSECUTIVE_PLAYBACK_ERRORS
        ): Boolean = queueSize > 1 && consecutiveErrors < minOf(queueSize - 1, maxConsecutiveErrors)

        internal fun computeSleepTimerFadeTrigger(
            remainingMs: Long,
            fadeDurationMs: Long = SLEEP_TIMER_FADE_MS
        ): Boolean = remainingMs in 1..fadeDurationMs

        internal fun shouldEnableAudioOffload(
            diagnosticOffloadEnabled: Boolean,
            spectrumCollectorCount: Int,
            hasActiveEqEffects: Boolean,
            normalizeVolumeEnabled: Boolean
        ): Boolean {
            return diagnosticOffloadEnabled &&
                spectrumCollectorCount == 0 &&
                !hasActiveEqEffects &&
                !normalizeVolumeEnabled
        }
    }

    private val spectrumProcessor = SpectrumAudioProcessor()
    val spectrumFlow: StateFlow<SpectrumFrame> = spectrumProcessor.spectrumFlow
    val spectrumSubscriptionCount: StateFlow<Int> get() = spectrumProcessor.subscriptionCount
    private var isHardwareOffloadEnabled: Boolean? = null

    @OptIn(UnstableApi::class)
    private val renderersFactory = object : DefaultRenderersFactory(context) {
        override fun buildAudioSink(
            context: Context,
            enableFloatOutput: Boolean,
            enableAudioTrackPlaybackParams: Boolean
        ): AudioSink {
            return DefaultAudioSink.Builder(context)
                .setEnableFloatOutput(false) // keep 16-bit PCM for SpectrumAudioProcessor tap
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .setAudioProcessors(arrayOf(spectrumProcessor))
                .build()
        }
    }

    // Single ExoPlayer instance guarantees two songs can never play simultaneously
    val player: ExoPlayer = ExoPlayer.Builder(context, renderersFactory)
        .setAudioAttributes(
            androidx.media3.common.AudioAttributes.Builder()
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .setUsage(C.USAGE_MEDIA)
                .build(),
            false // handle focus manually
        )
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_LOCAL)
        .build()

    val activePlayer: ExoPlayer get() = player
    var onActivePlayerChanged: ((Player) -> Unit)? = null

    val fadeController = FadeController(
        playerProvider = { player },
        scope = scope
    )

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var playOnFocusGain = false
    private var isAudioDucked = false

    private val _playOverOtherMedia = MutableStateFlow(false)
    val playOverOtherMedia: StateFlow<Boolean> = _playOverOtherMedia.asStateFlow()

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        mainHandler.post {
            if (_playOverOtherMedia.value) return@post
            when (focusChange) {
                AudioManager.AUDIOFOCUS_LOSS -> {
                    playOnFocusGain = false
                    isAudioDucked = false
                    pause()
                }
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                    playOnFocusGain = playOnFocusGain ||
                        player.playWhenReady ||
                        fadeController.isSwitchingTracks.value
                    isAudioDucked = false
                    pause()
                }
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                    if (player.isPlaying && !fadeController.isTransitioning.value) {
                        isAudioDucked = true
                        player.volume = 0.25f
                    }
                }
                AudioManager.AUDIOFOCUS_GAIN -> {
                    if (isAudioDucked) {
                        isAudioDucked = false
                        if (!fadeController.isTransitioning.value) {
                            player.volume = 1.0f
                        }
                    }
                    if (playOnFocusGain) {
                        playOnFocusGain = false
                        if (player.playbackState == Player.STATE_ENDED) {
                            skipToNext(useTransition = false)
                        } else {
                            play()
                        }
                    }
                }
            }
        }
    }

    private fun requestAudioFocus(): Boolean {
        if (_playOverOtherMedia.value) return true
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener(audioFocusChangeListener)
                .build()
            focusRequest = request
            audioManager.requestAudioFocus(request)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                audioFocusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }
        return result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let {
                audioManager.abandonAudioFocusRequest(it)
            }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(audioFocusChangeListener)
        }
    }

    private val _currentTrack = MutableStateFlow<Track?>(null)
    val currentTrack: StateFlow<Track?> = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    val shuffleModeEnabled: StateFlow<Boolean> = queueManager.shuffleModeEnabled
    val repeatMode: StateFlow<Int> = queueManager.repeatMode

    private val _crossfadeEnabled = MutableStateFlow(true)
    val crossfadeEnabled: StateFlow<Boolean> = _crossfadeEnabled.asStateFlow()

    private val _crossfadeDurationSeconds = MutableStateFlow(3)
    val crossfadeDurationSeconds: StateFlow<Int> = _crossfadeDurationSeconds.asStateFlow()

    private val _playbackErrorEvents = MutableSharedFlow<PlaybackErrorNotice>(extraBufferCapacity = 4)
    val playbackErrorEvents: SharedFlow<PlaybackErrorNotice> = _playbackErrorEvents.asSharedFlow()

    private val _sleepTimerRemainingMs = MutableStateFlow<Long?>(null)
    val sleepTimerRemainingMs: StateFlow<Long?> = _sleepTimerRemainingMs.asStateFlow()

    private val _sleepTimerEndOfTrack = MutableStateFlow(false)
    val sleepTimerEndOfTrack: StateFlow<Boolean> = _sleepTimerEndOfTrack.asStateFlow()

    private var consecutivePlaybackErrors: Int = 0
    private var sleepTimerJob: Job? = null
    private var isSleepTimerFadingOut: Boolean = false

    private var progressJob: Job? = null
    var onTrackPlayed: ((Long) -> Unit)? = null
    var onListeningSessionFinished: ((trackId: Long, listenedMs: Long, completed: Boolean) -> Unit)? = null

    private var activeSessionTrackId: Long? = null
    private var activeSessionAccumulatedMs: Long = 0L
    private var activeSessionPlayStartElapsedMs: Long? = null
    private var activeSessionTrackDurationMs: Long = 0L

    private fun startOrResumeSessionClock() {
        if (activeSessionTrackId != null && activeSessionPlayStartElapsedMs == null) {
            activeSessionPlayStartElapsedMs = SystemClock.elapsedRealtime()
        }
    }

    private fun pauseSessionClock() {
        val start = activeSessionPlayStartElapsedMs ?: return
        val delta = (SystemClock.elapsedRealtime() - start).coerceAtLeast(0L)
        activeSessionAccumulatedMs += delta
        activeSessionPlayStartElapsedMs = null
    }

    private fun flushListeningSession(forceCompleted: Boolean = false) {
        pauseSessionClock()
        val trackId = activeSessionTrackId ?: return
        val listened = activeSessionAccumulatedMs
        val duration = activeSessionTrackDurationMs
        activeSessionTrackId = null
        activeSessionAccumulatedMs = 0L
        activeSessionTrackDurationMs = 0L

        if (listened >= 1_500L) {
            val completed = forceCompleted || (duration > 0L && listened >= (duration * 0.75f).toLong())
            onListeningSessionFinished?.invoke(trackId, listened, completed)
        }
    }

    init {
        setupPlayer()
        // Keep playback on the unified 16-bit PCM pipeline so opening Live PCM or Equalizer
        // never forces an AudioTrack teardown/rebuild cutout mid-song.
        applyAudioOffloadMode(enableOffload = PerfDiagnostics.hardwareOffloadEnabled.value)

        // Restore saved preferences
        scope.launch {
            try {
                val savedShuffle = userPreferencesDataStore.shuffleMode.first()
                if (!userSetShuffleMode) {
                    queueManager.setShuffleMode(savedShuffle)
                    player.shuffleModeEnabled = savedShuffle
                }

                val savedRepeat = userPreferencesDataStore.repeatMode.first()
                if (!userSetRepeatMode) {
                    queueManager.setRepeatMode(savedRepeat)
                    player.repeatMode = resolveExoPlayerRepeatMode(savedRepeat)
                    onRepeatModeChanged?.invoke(queueManager.repeatMode.value)
                }

                val savedCrossfade = userPreferencesDataStore.crossfadeEnabled.first()
                _crossfadeEnabled.value = savedCrossfade

                val savedCrossfadeDuration = userPreferencesDataStore.crossfadeDurationSeconds.first()
                _crossfadeDurationSeconds.value = savedCrossfadeDuration

                val savedNormalize = userPreferencesDataStore.isNormalizeVolume.first()
                isNormalizeVolume = savedNormalize
                _normalizeVolumeEnabled.value = savedNormalize

                val savedPlayOverOtherMedia = userPreferencesDataStore.playOverOtherMedia.first()
                _playOverOtherMedia.value = savedPlayOverOtherMedia
            } catch (e: Exception) {
                Log.e("AudioPlayer", "Error loading saved preferences: ${e.message}")
            }
        }
    }

    fun setDiagnosticOffloadEnabled(enabled: Boolean) {
        PerfDiagnostics.hardwareOffloadEnabled.value = enabled
        val shouldEnable = shouldEnableAudioOffload(
            diagnosticOffloadEnabled = enabled,
            spectrumCollectorCount = spectrumProcessor.subscriptionCount.value,
            hasActiveEqEffects = equalizerManager.hasActiveEffects.value,
            normalizeVolumeEnabled = _normalizeVolumeEnabled.value
        )
        applyAudioOffloadMode(enableOffload = shouldEnable)
    }

    fun setDiagnosticBypassPcm(bypass: Boolean) {
        PerfDiagnostics.bypassPcmProcessor.value = bypass
        if (bypass) {
            spectrumProcessor.resetSpectrum()
        }
        // Re-prepare current item at same position so DefaultAudioSink re-runs processor onConfigure()
        val current = _currentTrack.value ?: return
        val wasPlaying = player.isPlaying
        val pos = player.currentPosition.coerceAtLeast(0L)
        try {
            player.setMediaItem(buildMediaItem(current), pos)
            player.prepare()
            if (wasPlaying) player.play()
        } catch (e: Exception) {
            Log.w("AudioPlayer", "Error reconfiguring audio pipeline: ${e.message}")
        }
    }

    private fun applyAudioOffloadMode(enableOffload: Boolean) {
        if (isHardwareOffloadEnabled == enableOffload) return
        isHardwareOffloadEnabled = enableOffload
        try {
            player.trackSelectionParameters = player.trackSelectionParameters
                .buildUpon()
                .setAudioOffloadPreferences(buildAudioOffloadPreferences(enableOffload))
                .build()
            if (!enableOffload) {
                val sessionId = player.audioSessionId
                if (sessionId != C.AUDIO_SESSION_ID_UNSET && sessionId > 0) {
                    equalizerManager.ensureSessionBound(sessionId)
                }
            }
        } catch (e: Exception) {
            Log.w("AudioPlayer", "Unable to update audio offload mode ($enableOffload): ${e.message}")
        }
    }

    private fun setupPlayer() {
        player.shuffleModeEnabled = queueManager.shuffleModeEnabled.value
        player.repeatMode = resolveExoPlayerRepeatMode(queueManager.repeatMode.value)

        player.addAnalyticsListener(object : AnalyticsListener {
            override fun onAudioSessionIdChanged(
                eventTime: AnalyticsListener.EventTime,
                audioSessionId: Int
            ) {
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                    equalizerManager.bindAudioSession(audioSessionId)
                    setupLoudnessEnhancer(audioSessionId)
                }
            }
        })

        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    flushListeningSession(forceCompleted = true)
                    spectrumProcessor.resetSpectrum()
                    if (_sleepTimerEndOfTrack.value) {
                        _sleepTimerEndOfTrack.value = false
                        isSleepTimerFadingOut = false
                        fadeController.cancelAndRestore()
                        player.playWhenReady = false
                        player.pause()
                        player.seekTo(0L)
                        _currentPosition.value = 0L
                        abandonAudioFocus()
                        return
                    }
                    if (!fadeController.isSwitchingTracks.value) {
                        skipToNext(useTransition = true)
                    }
                }
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (playWhenReady) {
                    if (!requestAudioFocus()) {
                        player.pause()
                    }
                } else {
                    if (!playOnFocusGain && !fadeController.isTransitioning.value) {
                        abandonAudioFocus()
                    }
                }
                onPlayPauseStateChanged?.invoke(playWhenReady)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying
                if (isPlaying) {
                    consecutivePlaybackErrors = 0
                    startOrResumeSessionClock()
                    val sessionId = player.audioSessionId
                    if (sessionId != C.AUDIO_SESSION_ID_UNSET && sessionId > 0) {
                        equalizerManager.ensureSessionBound(sessionId)
                    }
                    startPlaybackService()
                    startProgressTracker()
                } else {
                    pauseSessionClock()
                    spectrumProcessor.resetSpectrum()
                    stopProgressTracker()
                }
                onPlayPauseStateChanged?.invoke(isPlaying)
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e("AudioPlayer", "Playback error: ${error.message}", error)
                fadeController.cancelAndRestore()
                isSleepTimerFadingOut = false
                pauseSessionClock()
                spectrumProcessor.resetSpectrum()
                _isPlaying.value = false
                stopProgressTracker()

                val failedTitle = _currentTrack.value?.title ?: "Track"
                val queueSize = queueManager.playlist.value.size
                val shouldSkip = canAutoSkipAfterPlaybackError(
                    consecutiveErrors = consecutivePlaybackErrors,
                    queueSize = queueSize
                )
                consecutivePlaybackErrors++
                _playbackErrorEvents.tryEmit(
                    PlaybackErrorNotice(trackTitle = failedTitle, skippedToNext = shouldSkip)
                )
                if (shouldSkip) {
                    skipToNext(useTransition = false)
                } else {
                    abandonAudioFocus()
                }
            }
        })
    }

    private fun setupLoudnessEnhancer(audioSessionId: Int) {
        currentLoudnessSessionId = audioSessionId
        val shouldNormalize = isNormalizeVolume
        scope.launch(Dispatchers.IO) {
            try {
                loudnessEnhancer?.release()
                loudnessEnhancer = null
                if (shouldNormalize && audioSessionId > 0) {
                    loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply {
                        setTargetGain(800)
                        enabled = true
                    }
                }
            } catch (e: Exception) {
                Log.e("AudioPlayer", "Could not initialize LoudnessEnhancer: ${e.message}")
            }
        }
    }

    fun setNormalizeVolume(enabled: Boolean) {
        isNormalizeVolume = enabled
        _normalizeVolumeEnabled.value = enabled
        val sessionId = currentLoudnessSessionId
        scope.launch(Dispatchers.IO) {
            try {
                if (enabled) {
                    val existing = loudnessEnhancer
                    if (existing != null) {
                        existing.setTargetGain(800)
                        existing.enabled = true
                    } else if (sessionId > 0) {
                        loudnessEnhancer = LoudnessEnhancer(sessionId).apply {
                            setTargetGain(800)
                            this.enabled = true
                        }
                    }
                } else {
                    loudnessEnhancer?.release()
                    loudnessEnhancer = null
                }
            } catch (e: Exception) {
                Log.e("AudioPlayer", "Error setting normalize volume: ${e.message}")
            }
        }
    }

    fun setPlayOverOtherMedia(enabled: Boolean) {
        _playOverOtherMedia.value = enabled
        if (enabled) {
            playOnFocusGain = false
            abandonAudioFocus()
        } else if (player.isPlaying) {
            requestAudioFocus()
        }
        scope.launch {
            try {
                userPreferencesDataStore.setPlayOverOtherMedia(enabled)
            } catch (e: Exception) {
                Log.e("AudioPlayer", "Error saving play over other media: ${e.message}")
            }
        }
    }

    fun setCrossfadeEnabled(enabled: Boolean) {
        _crossfadeEnabled.value = enabled
        scope.launch {
            try {
                userPreferencesDataStore.setCrossfadeEnabled(enabled)
            } catch (e: Exception) {
                Log.e("AudioPlayer", "Error saving crossfade: ${e.message}")
            }
        }
    }

    fun setCrossfadeDurationSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(1, 12)
        _crossfadeDurationSeconds.value = clamped
        scope.launch {
            try {
                userPreferencesDataStore.setCrossfadeDurationSeconds(clamped)
            } catch (e: Exception) {
                Log.e("AudioPlayer", "Error saving crossfade duration: ${e.message}")
            }
        }
    }

    fun setPlaylist(tracks: List<Track>, startIndex: Int = 0) {
        consecutivePlaybackErrors = 0
        val selected = queueManager.setPlaylist(tracks, startIndex)
        if (selected != null) {
            playTrack(selected)
        }
    }

    fun playTrack(track: Track) {
        consecutivePlaybackErrors = 0
        if (queueManager.playlist.value.isEmpty()) {
            queueManager.setPlaylist(listOf(track), 0)
        } else {
            queueManager.setCurrentTrack(track)
        }
        loadAndStart(track, applyFadeIn = _crossfadeEnabled.value)
    }

    fun playNext(track: Track) {
        val shouldStartImmediately = queueManager.playNext(track)
        if (shouldStartImmediately || _currentTrack.value == null) {
            consecutivePlaybackErrors = 0
            loadAndStart(track, applyFadeIn = _crossfadeEnabled.value)
        }
    }

    fun addToQueue(track: Track) {
        val shouldStartImmediately = queueManager.addToQueue(track)
        if (shouldStartImmediately || _currentTrack.value == null) {
            consecutivePlaybackErrors = 0
            loadAndStart(track, applyFadeIn = _crossfadeEnabled.value)
        }
    }

    fun restoreLastPlayedTrack(tracks: List<Track>, savedTrackId: String?) {
        if (tracks.isEmpty() || savedTrackId.isNullOrBlank()) return
        if (_currentTrack.value != null || player.mediaItemCount > 0) return

        val index = tracks.indexOfFirst { it.id.toString() == savedTrackId }
        if (index == -1) return

        val restored = queueManager.setPlaylist(tracks, index) ?: return
        prepareTrackWithoutPlaying(restored)
    }

    fun removeQueueTrack(index: Int) {
        val result = queueManager.removeAt(index)
        if (result.removed == null) return

        if (result.removedCurrent) {
            val nextTrack = result.nextCurrentTrack
            if (nextTrack == null) {
                fadeController.cancelAndRestore()
                isSleepTimerFadingOut = false
                flushListeningSession(forceCompleted = false)
                player.stop()
                player.clearMediaItems()
                abandonAudioFocus()
                _currentTrack.value = null
                _currentPosition.value = 0L
                _isPlaying.value = false
                cancelSleepTimer()
            } else {
                consecutivePlaybackErrors = 0
                if (player.isPlaying || player.playWhenReady) {
                    loadAndStart(nextTrack, applyFadeIn = false)
                } else {
                    prepareTrackWithoutPlaying(nextTrack)
                }
            }
        }
    }

    fun clearUpcomingQueue() {
        queueManager.clearUpcoming()
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        if (isSleepTimerFadingOut) {
            fadeController.cancelAndRestore()
            isSleepTimerFadingOut = false
        }
        _sleepTimerEndOfTrack.value = false

        val totalMs = minutes.coerceAtLeast(1) * 60_000L
        val endAtElapsedMs = SystemClock.elapsedRealtime() + totalMs
        _sleepTimerRemainingMs.value = totalMs

        sleepTimerJob = scope.launch {
            var fadeStarted = false
            while (isActive) {
                val remaining = (endAtElapsedMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                _sleepTimerRemainingMs.value = remaining

                if (!fadeStarted && computeSleepTimerFadeTrigger(remaining)) {
                    fadeStarted = true
                    if (player.isPlaying) {
                        isSleepTimerFadingOut = true
                        fadeController.fadeOutAndPause(
                            durationMs = remaining.coerceIn(400L, SLEEP_TIMER_FADE_MS)
                        ) {
                            player.pause()
                            abandonAudioFocus()
                            isSleepTimerFadingOut = false
                            _sleepTimerRemainingMs.value = null
                        }
                    }
                }

                if (remaining <= 0L) {
                    if (!isSleepTimerFadingOut) {
                        if (player.isPlaying) {
                            player.pause()
                            abandonAudioFocus()
                        }
                        _sleepTimerRemainingMs.value = null
                    }
                    break
                }

                delay(minOf(500L, remaining))
            }
        }
    }

    fun startSleepTimerEndOfTrack() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        if (isSleepTimerFadingOut) {
            fadeController.cancelAndRestore()
            isSleepTimerFadingOut = false
        }
        _sleepTimerRemainingMs.value = null
        _sleepTimerEndOfTrack.value = true
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        if (isSleepTimerFadingOut) {
            fadeController.cancelAndRestore()
            isSleepTimerFadingOut = false
        }
        _sleepTimerRemainingMs.value = null
        _sleepTimerEndOfTrack.value = false
    }

    private fun prepareTrackWithoutPlaying(track: Track) {
        fadeController.cancelAndRestore()
        flushListeningSession(forceCompleted = false)
        try {
            player.playWhenReady = false
            player.setMediaItem(buildMediaItem(track), /* startPositionMs = */ 0L)
            player.prepare()
            _currentTrack.value = track
            _currentPosition.value = 0L
            _isPlaying.value = false
        } catch (e: Exception) {
            Log.e("AudioPlayer", "Error preparing track without playing: ${e.message}", e)
        }
    }

    private fun loadAndStart(track: Track, applyFadeIn: Boolean, isTransitionSwitch: Boolean = false) {
        if (!isTransitionSwitch) {
            fadeController.cancelAndRestore()
        }
        if (isSleepTimerFadingOut) {
            isSleepTimerFadingOut = false
            cancelSleepTimer()
        }
        requestAudioFocus()

        try {
            player.setMediaItem(buildMediaItem(track), /* startPositionMs = */ 0L)
            player.prepare()
            if (isTransitionSwitch) {
                player.volume = 0f
            }
            player.play()
        } catch (e: Exception) {
            Log.e("AudioPlayer", "Error loading media: ${e.message}", e)
        }

        flushListeningSession(forceCompleted = false)
        activeSessionTrackId = track.id
        activeSessionTrackDurationMs = track.durationMs
        activeSessionAccumulatedMs = 0L
        activeSessionPlayStartElapsedMs = SystemClock.elapsedRealtime()

        _currentTrack.value = track
        _currentPosition.value = 0L
        onTrackPlayed?.invoke(track.id)
        scope.launch(Dispatchers.IO) {
            try {
                userPreferencesDataStore.saveLastPlayedTrackId(track.id.toString())
            } catch (e: Exception) {
                Log.w("AudioPlayer", "Error saving last played track id: ${e.message}")
            }
        }
        startPlaybackService()

        if (applyFadeIn && _crossfadeEnabled.value && !isTransitionSwitch) {
            val durationMs = (_crossfadeDurationSeconds.value * 1000L).coerceIn(400L, 12000L)
            fadeController.startFadeIn(durationMs)
        }
    }

    fun play() {
        consecutivePlaybackErrors = 0
        if (isSleepTimerFadingOut) {
            cancelSleepTimer()
        }
        if (player.mediaItemCount == 0) {
            val track = queueManager.getNextTrack(null) ?: return
            playTrack(track)
            return
        }
        fadeController.cancelAndRestore()
        isAudioDucked = false
        if (requestAudioFocus()) {
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekToDefaultPosition()
            }
            player.play()
            startPlaybackService()
        }
    }

    fun pause() {
        fadeController.cancelAndRestore()
        if (isSleepTimerFadingOut) {
            isSleepTimerFadingOut = false
            _sleepTimerRemainingMs.value = null
            _sleepTimerEndOfTrack.value = false
        }
        player.pause()
        abandonAudioFocus()
    }

    fun togglePlayPause() {
        if (player.isPlaying) {
            pause()
        } else {
            play()
        }
    }

    private var userSetShuffleMode = false
    private var userSetRepeatMode = false

    fun setShuffleMode(enabled: Boolean) {
        userSetShuffleMode = true
        queueManager.setShuffleMode(enabled)
        player.shuffleModeEnabled = enabled
        scope.launch {
            try {
                userPreferencesDataStore.setShuffleMode(enabled)
            } catch (e: Exception) {
                Log.e("AudioPlayer", "Error saving shuffle mode: ${e.message}")
            }
        }
    }

    fun toggleShuffle() {
        userSetShuffleMode = true
        val newShuffle = queueManager.toggleShuffle()
        player.shuffleModeEnabled = newShuffle
        scope.launch {
            try {
                userPreferencesDataStore.setShuffleMode(newShuffle)
            } catch (e: Exception) {
                Log.e("AudioPlayer", "Error saving shuffle mode: ${e.message}")
            }
        }
    }

    var onRepeatModeChanged: ((Int) -> Unit)? = null
    var onPlayPauseStateChanged: ((Boolean) -> Unit)? = null

    fun setRepeatMode(mode: Int) {
        userSetRepeatMode = true
        queueManager.setRepeatMode(mode)
        val syncedMode = queueManager.repeatMode.value
        player.repeatMode = resolveExoPlayerRepeatMode(syncedMode)
        onRepeatModeChanged?.invoke(syncedMode)
        scope.launch {
            try {
                userPreferencesDataStore.setRepeatMode(syncedMode)
            } catch (e: Exception) {
                Log.e("AudioPlayer", "Error saving repeat mode: ${e.message}")
            }
        }
    }

    fun toggleRepeat() {
        userSetRepeatMode = true
        val nextMode = queueManager.toggleRepeat()
        player.repeatMode = resolveExoPlayerRepeatMode(nextMode)
        onRepeatModeChanged?.invoke(nextMode)
        scope.launch {
            try {
                userPreferencesDataStore.setRepeatMode(nextMode)
            } catch (e: Exception) {
                Log.e("AudioPlayer", "Error saving repeat mode: ${e.message}")
            }
        }
    }

    fun skipToNext(useTransition: Boolean = true) {
        val nextTrack = queueManager.getNextTrack(_currentTrack.value) ?: _currentTrack.value ?: return

        if (useTransition && _crossfadeEnabled.value && player.isPlaying) {
            val transitionMs = (_crossfadeDurationSeconds.value * 1000L).coerceIn(400L, 12000L)
            fadeController.transitionBetweenTracks(transitionMs) {
                loadAndStart(nextTrack, applyFadeIn = false, isTransitionSwitch = true)
            }
        } else {
            loadAndStart(nextTrack, applyFadeIn = useTransition && _crossfadeEnabled.value)
        }
    }

    fun skipToPrevious(useTransition: Boolean = true) {
        if (player.currentPosition > 3000L) {
            seekTo(0L)
            return
        }
        val prevTrack = queueManager.getPreviousTrack(_currentTrack.value) ?: return
        loadAndStart(prevTrack, applyFadeIn = useTransition && _crossfadeEnabled.value)
    }

    fun seekTo(positionMs: Long) {
        fadeController.cancelAndRestore()
        player.seekTo(positionMs)
        _currentPosition.value = positionMs
    }

    private fun startProgressTracker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val pos = player.currentPosition
                val rawDur = player.duration
                val dur = if (rawDur > 0L && rawDur != C.TIME_UNSET) {
                    rawDur
                } else {
                    (_currentTrack.value?.durationMs ?: 0L).coerceAtLeast(0L)
                }
                if (PerfDiagnostics.progressTickerEnabled.value) {
                    _currentPosition.value = pos
                }

                // Check for sleep timer "End of current song" smooth fade-out before end
                if (_sleepTimerEndOfTrack.value &&
                    !fadeController.isTransitioning.value &&
                    !isSleepTimerFadingOut &&
                    player.isPlaying &&
                    dur > 4000L
                ) {
                    val remainingMs = dur - pos
                    if (computeSleepTimerFadeTrigger(remainingMs)) {
                        isSleepTimerFadingOut = true
                        fadeController.fadeOutAndPause(
                            durationMs = remainingMs.coerceIn(400L, SLEEP_TIMER_FADE_MS)
                        ) {
                            player.playWhenReady = false
                            player.pause()
                            player.seekTo(0L)
                            _currentPosition.value = 0L
                            abandonAudioFocus()
                            isSleepTimerFadingOut = false
                            _sleepTimerEndOfTrack.value = false
                        }
                    }
                } else if (_crossfadeEnabled.value &&
                    !_sleepTimerEndOfTrack.value &&
                    queueManager.repeatMode.value != Player.REPEAT_MODE_ONE &&
                    !fadeController.isTransitioning.value &&
                    player.isPlaying &&
                    dur > 4000L
                ) {
                    // Check for smooth end-of-track fade transition into next track
                    // (Skip for REPEAT_MODE_ONE so ExoPlayer loops the single track natively without interruption)
                    val transitionSec = _crossfadeDurationSeconds.value
                    if (transitionSec > 0) {
                        val transitionMs = (transitionSec * 1000L).coerceAtMost((dur * 0.4f).toLong())
                        val remainingMs = dur - pos
                        if (remainingMs in 1..transitionMs) {
                            val nextTrack = queueManager.peekNextTrack(_currentTrack.value)
                            if (nextTrack != null) {
                                queueManager.getNextTrack(_currentTrack.value)
                                fadeController.transitionBetweenTracks(transitionMs) {
                                    loadAndStart(nextTrack, applyFadeIn = false, isTransitionSwitch = true)
                                }
                            }
                        }
                    }
                }

                val nearTransitionEnd = ((_crossfadeEnabled.value && _crossfadeDurationSeconds.value > 0) ||
                    _sleepTimerEndOfTrack.value) &&
                    dur > 4000L &&
                    (dur - pos) in 1..15_000L
                delay(if (nearTransitionEnd) 100L else 500L)
            }
        }
    }

    private fun stopProgressTracker() {
        progressJob?.cancel()
        progressJob = null
    }

    private var lastServiceStartElapsedMs: Long = 0L

    private fun startPlaybackService() {
        val now = SystemClock.elapsedRealtime()
        if (!shouldStartPlaybackService(PlaybackService.isRunning, now, lastServiceStartElapsedMs)) {
            return
        }
        lastServiceStartElapsedMs = now
        try {
            val intent = Intent(context, PlaybackService::class.java)
            // MediaSessionService manages its own foreground state and in-process notification updates.
            context.startService(intent)
        } catch (e: Exception) {
            Log.e("AudioPlayer", "Failed to start PlaybackService: ${e.message}")
        }
    }

    private fun buildMediaItem(track: Track): MediaItem {
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)

        if (!track.albumArtUri.isNullOrBlank()) {
            try {
                metadataBuilder.setArtworkUri(android.net.Uri.parse(track.albumArtUri))
            } catch (e: Exception) {
                // Ignore invalid album art URI
            }
        }

        // All audio sources are standardized to MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        // content URIs. Raw filesystem paths (/storage/emulated/0/...) are not playable
        // under scoped storage, so we never fall back to Uri.fromFile.
        val parsedUri = android.net.Uri.parse(track.uri)

        return MediaItem.Builder()
            .setMediaId(track.id.toString())
            .setUri(parsedUri)
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    fun release() {
        cancelSleepTimer()
        flushListeningSession(forceCompleted = false)
        spectrumProcessor.release()
        stopProgressTracker()
        fadeController.cancelAndRestore()
        equalizerManager.release()
        try {
            loudnessEnhancer?.release()
        } catch (e: Exception) {
            Log.e("AudioPlayer", "Error releasing LoudnessEnhancer: ${e.message}")
        }
        player.release()
        abandonAudioFocus()
    }
}

/**
 * AudioPlayer loads one MediaItem at a time into ExoPlayer.
 * - For [Player.REPEAT_MODE_ONE], delegate directly to ExoPlayer's native repeat-one so single-track
 *   looping is gapless and can never stop at [Player.STATE_ENDED] during background playback or fades.
 * - For [Player.REPEAT_MODE_ALL] (or anything else), keep ExoPlayer at [Player.REPEAT_MODE_OFF] so
 *   [Player.STATE_ENDED] fires and [QueueManager] advances through the full queue.
 */
internal fun resolveExoPlayerRepeatMode(queueRepeatMode: Int): Int =
    if (queueRepeatMode == Player.REPEAT_MODE_ONE) {
        Player.REPEAT_MODE_ONE
    } else {
        Player.REPEAT_MODE_OFF
    }
