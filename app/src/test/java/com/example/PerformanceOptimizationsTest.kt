package com.example

import com.example.data.db.dao.TrackDao
import com.example.data.db.entity.TrackEntity
import com.example.data.repository.TrackRepositoryImpl
import com.example.domain.model.Track
import com.example.player.QueueManager
import com.example.player.SpectrumAudioProcessor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

class PerformanceOptimizationsTest {

    private fun sampleTracks(count: Int): List<Track> = (1..count).map { i ->
        Track(
            id = i.toLong(),
            title = "Track $i",
            artist = "Artist ${(i % 3) + 1}",
            album = "Album ${(i % 2) + 1}",
            albumArtUri = null,
            durationMs = 180_000L,
            uri = "content://media/external/audio/media/$i"
        )
    }

    @Test
    fun shuffleCycleVisitsEveryTrackOnceWithNoRepeats() {
        val tracks = sampleTracks(12)
        val queue = QueueManager(Random(42))
        val first = queue.setPlaylist(tracks, startIndex = 3)
        queue.setShuffleMode(true)

        val visited = mutableListOf(first!!.id)
        var current = first
        repeat(tracks.size - 1) {
            current = queue.getNextTrack(current)
            visited.add(current!!.id)
        }

        assertEquals(tracks.size, visited.size)
        assertEquals(tracks.map { it.id }.toSet(), visited.toSet())
        assertEquals(tracks[3].id, visited.first())
    }

    @Test
    fun shufflePeekMatchesGetNextIncludingCycleWrapAround() {
        val tracks = sampleTracks(8)
        val queue = QueueManager(Random(7))
        var current = queue.setPlaylist(tracks, startIndex = 0)
        queue.setShuffleMode(true)

        // Traverse two full cycles verifying peekNextTrack always matches getNextTrack
        repeat(tracks.size * 2) { step ->
            val peeked = queue.peekNextTrack(current)
            val prevId = current!!.id
            val next = queue.getNextTrack(current)
            assertEquals("Peek mismatch at step $step", peeked?.id, next?.id)
            if (step == tracks.size - 1) {
                assertNotEquals("Cycle wrap-around should not repeat the last track", prevId, next?.id)
            }
            current = next
        }
    }

    @Test
    fun shufflePreviousWalksBackwardsInShuffledOrder() {
        val tracks = sampleTracks(6)
        val queue = QueueManager(Random(99))
        val first = queue.setPlaylist(tracks, startIndex = 2)!!
        queue.setShuffleMode(true)

        val second = queue.getNextTrack(first)!!
        val third = queue.getNextTrack(second)!!

        assertEquals(second.id, queue.getPreviousTrack(third)?.id)
        assertEquals(first.id, queue.getPreviousTrack(second)?.id)
    }

    @Test
    fun playNextInsertsImmediatelyAfterShuffleCursor() {
        val tracks = sampleTracks(6)
        val queue = QueueManager(Random(123))
        val first = queue.setPlaylist(tracks, startIndex = 0)!!
        queue.setShuffleMode(true)

        val urgent = Track(
            id = 999L,
            title = "Urgent",
            artist = "Artist",
            album = "Album",
            albumArtUri = null,
            durationMs = 200_000L,
            uri = "content://media/external/audio/media/999"
        )
        queue.playNext(urgent)

        assertEquals(999L, queue.peekNextTrack(first)?.id)
        assertEquals(999L, queue.getNextTrack(first)?.id)
    }

    @Test
    fun fftLutSeparatesLowAndHighSineWavesAccurately() {
        val sampleRate = 44_100
        val n = SpectrumAudioProcessor.FFT_SIZE

        val lowSine = FloatArray(n) { i ->
            sin(2.0 * PI * 180.0 * i / sampleRate).toFloat()
        }
        val highSine = FloatArray(n) { i ->
            sin(2.0 * PI * 6_000.0 * i / sampleRate).toFloat()
        }

        val lowBands = SpectrumAudioProcessor.computeSpectrumBands(lowSine, sampleRate)
        val highBands = SpectrumAudioProcessor.computeSpectrumBands(highSine, sampleRate)

        val lowPeakBand = lowBands.indices.maxByOrNull { lowBands[it] } ?: -1
        val highPeakBand = highBands.indices.maxByOrNull { highBands[it] } ?: -1

        assertTrue("Expected low sine peak in lower third, got band $lowPeakBand", lowPeakBand in 1..8)
        assertTrue("Expected high sine peak in upper third, got band $highPeakBand", highPeakBand in 16..23)
        assertTrue("Expected strong peak magnitude for low sine", lowBands[lowPeakBand] > 0.7f)
        assertTrue("Expected strong peak magnitude for high sine", highBands[highPeakBand] > 0.7f)
    }

    @Test
    fun mediaScanCooldownSkipsRepeatedAutoScansAndHonorsForce() = runBlocking {
        var nowMs = 1_000L
        var scanCalls = 0
        var scanResult: List<Track>? = sampleTracks(2)

        val fakeDao = object : TrackDao {
            var syncedCount = 0
            override fun getAllTracks(): Flow<List<TrackEntity>> = emptyFlow()
            override suspend fun getAllTrackIds(): List<Long> = emptyList()
            override suspend fun getTrackById(id: Long): TrackEntity? = null
            override suspend fun insertTracks(tracks: List<TrackEntity>) {
                syncedCount = tracks.size
            }
            override suspend fun deleteTracksByIds(ids: List<Long>) = Unit
            override suspend fun deleteAllTracks() = Unit
            override fun getMostPlayedTracks(): Flow<List<TrackEntity>> = emptyFlow()
            override fun getLeastPlayedTracks(): Flow<List<TrackEntity>> = emptyFlow()
            override fun getRecentTracks(): Flow<List<TrackEntity>> = emptyFlow()
        }

        val repo = TrackRepositoryImpl(
            trackDao = fakeDao,
            scanAudio = {
                scanCalls++
                scanResult
            },
            cooldownMs = 60_000L,
            clockMs = { nowMs }
        )

        // Failed initial scan (null) should NOT start cooldown
        scanResult = null
        repo.scanDeviceForTracks()
        assertEquals(1, scanCalls)

        // Successful scan immediately after failure
        scanResult = sampleTracks(3)
        repo.scanDeviceForTracks()
        assertEquals(2, scanCalls)
        assertEquals(3, fakeDao.syncedCount)

        // Auto-scan within 60s window is skipped
        nowMs += 30_000L
        repo.scanDeviceForTracks()
        assertEquals(2, scanCalls)

        // Manual forced scan bypasses cooldown
        repo.scanDeviceForTracks(force = true)
        assertEquals(3, scanCalls)

        // Auto-scan after 60s elapses from forced scan runs again
        nowMs += 60_000L
        repo.scanDeviceForTracks()
        assertEquals(4, scanCalls)
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    @Test
    fun spectrumPassThroughIsolatesOutputBufferFromInputMutation() {
        val processor = SpectrumAudioProcessor()
        try {
            val format = androidx.media3.common.audio.AudioProcessor.AudioFormat(
                44_100,
                2,
                androidx.media3.common.C.ENCODING_PCM_16BIT
            )
            assertEquals(format, processor.configure(format))
            processor.flush()
            assertTrue(processor.isActive())

            val source = java.nio.ByteBuffer.allocateDirect(16).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until 8) source.putShort((i * 1234 - 4000).toShort())
            source.flip()

            processor.queueInput(source)
            assertEquals(0, source.remaining())

            // Simulate MediaCodec immediately recycling and overwriting the consumed input buffer
            source.clear()
            for (i in 0 until 8) source.putShort(0x7FFF.toShort())

            val out = processor.getOutput().order(java.nio.ByteOrder.LITTLE_ENDIAN)
            assertEquals(16, out.remaining())
            for (i in 0 until 8) {
                assertEquals((i * 1234 - 4000).toShort(), out.short)
            }
            assertEquals(0, processor.getOutput().remaining())
        } finally {
            processor.release()
        }
    }

    @Test
    fun audioOffloadPreferencesToggleBetweenEnabledAndDisabled() {
        val enabledPrefs = com.example.player.AudioPlayer.buildAudioOffloadPreferences(enableOffload = true)
        assertEquals(
            androidx.media3.common.TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED,
            enabledPrefs.audioOffloadMode
        )

        val disabledPrefs = com.example.player.AudioPlayer.buildAudioOffloadPreferences(enableOffload = false)
        assertEquals(
            androidx.media3.common.TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED,
            disabledPrefs.audioOffloadMode
        )
    }

    @Test
    fun alwaysNavigablePlayerSuppressesVolumeEventsWhileFading() {
        var suppressing = true
        val capturedListener = io.mockk.slot<androidx.media3.common.Player.Listener>()
        val rawPlayer = io.mockk.mockk<androidx.media3.common.Player>(relaxed = true)
        io.mockk.every { rawPlayer.addListener(capture(capturedListener)) } returns Unit

        val navigable = com.example.player.AlwaysNavigablePlayer(
            player = rawPlayer,
            isSuppressingVolumeEvents = { suppressing }
        )

        var volumeCallbacks = 0
        navigable.addListener(object : androidx.media3.common.Player.Listener {
            override fun onVolumeChanged(volume: Float) {
                volumeCallbacks++
            }
        })

        capturedListener.captured.onVolumeChanged(0.25f)
        capturedListener.captured.onVolumeChanged(0.50f)
        assertEquals(0, volumeCallbacks)

        suppressing = false
        capturedListener.captured.onVolumeChanged(1.0f)
        assertEquals(1, volumeCallbacks)
    }

    @Test
    fun formatTrackDurationFormatsEdgeCases() {
        assertEquals("0:00", com.example.presentation.component.formatTrackDuration(-500L))
        assertEquals("0:00", com.example.presentation.component.formatTrackDuration(0L))
        assertEquals("0:05", com.example.presentation.component.formatTrackDuration(5_000L))
        assertEquals("0:09", com.example.presentation.component.formatTrackDuration(9_999L))
        assertEquals("1:00", com.example.presentation.component.formatTrackDuration(60_000L))
        assertEquals("3:42", com.example.presentation.component.formatTrackDuration(222_000L))
        assertEquals("62:07", com.example.presentation.component.formatTrackDuration(3_727_000L))
    }

    @Test
    fun shouldStartPlaybackServiceSkipsWhenRunningAndRespectsDebounce() {
        // Cold launch: allowed when service is not running
        assertTrue(
            com.example.player.AudioPlayer.shouldStartPlaybackService(
                isServiceRunning = false,
                nowElapsedMs = 1_000L,
                lastStartElapsedMs = 0L
            )
        )
        // Within debounce window before onCreate completes: skipped
        org.junit.Assert.assertFalse(
            com.example.player.AudioPlayer.shouldStartPlaybackService(
                isServiceRunning = false,
                nowElapsedMs = 1_250L,
                lastStartElapsedMs = 1_000L
            )
        )
        // Once service is running: always skipped even long after debounce window
        org.junit.Assert.assertFalse(
            com.example.player.AudioPlayer.shouldStartPlaybackService(
                isServiceRunning = true,
                nowElapsedMs = 60_000L,
                lastStartElapsedMs = 1_000L
            )
        )
        // After service onDestroy resets isRunning=false and cooldown elapsed: allowed again
        assertTrue(
            com.example.player.AudioPlayer.shouldStartPlaybackService(
                isServiceRunning = false,
                nowElapsedMs = 60_000L,
                lastStartElapsedMs = 1_000L
            )
        )
    }

    @Test
    fun playbackServiceDoesNotOverrideOnStartCommandToPreventSelfStartLoop() {
        org.junit.Assert.assertFalse(com.example.player.PlaybackService.isRunning)
        val overridesOnStartCommand = com.example.player.PlaybackService::class.java
            .declaredMethods
            .any { it.name == "onStartCommand" }
        org.junit.Assert.assertFalse(
            "PlaybackService must not override onStartCommand() to call onUpdateNotification()",
            overridesOnStartCommand
        )
    }

    @Test
    fun playOverOtherMediaIgnoresAudioFocusLossCallbacks() {
        val lossEvents = listOf(
            android.media.AudioManager.AUDIOFOCUS_LOSS,
            android.media.AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            android.media.AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK
        )
        for (event in lossEvents) {
            assertTrue(
                com.example.player.AudioPlayer.shouldPauseOnAudioFocusChange(
                    playOverOtherMedia = false,
                    focusChange = event
                )
            )
            org.junit.Assert.assertFalse(
                com.example.player.AudioPlayer.shouldPauseOnAudioFocusChange(
                    playOverOtherMedia = true,
                    focusChange = event
                )
            )
        }
        org.junit.Assert.assertFalse(
            com.example.player.AudioPlayer.shouldPauseOnAudioFocusChange(
                playOverOtherMedia = false,
                focusChange = android.media.AudioManager.AUDIOFOCUS_GAIN
            )
        )
    }

    @Test
    fun equalizerActiveEffectsAndAudioOffloadGating() {
        // Active effects calculation
        org.junit.Assert.assertFalse(
            com.example.player.EqualizerManager.computeHasActiveEffects(
                enabled = false,
                bassLevel = 80,
                virtualizerLevel = 50,
                bandGains = listOf(60, 0, 0, 0, 0)
            )
        )
        org.junit.Assert.assertFalse(
            com.example.player.EqualizerManager.computeHasActiveEffects(
                enabled = true,
                bassLevel = 0,
                virtualizerLevel = 0,
                bandGains = listOf(0, 0, 0, 0, 0)
            )
        )
        assertTrue(
            com.example.player.EqualizerManager.computeHasActiveEffects(
                enabled = true,
                bassLevel = 25,
                virtualizerLevel = 0,
                bandGains = listOf(0, 0, 0, 0, 0)
            )
        )
        assertTrue(
            com.example.player.EqualizerManager.computeHasActiveEffects(
                enabled = true,
                bassLevel = 0,
                virtualizerLevel = 30,
                bandGains = listOf(0, 0, 0, 0, 0)
            )
        )
        assertTrue(
            com.example.player.EqualizerManager.computeHasActiveEffects(
                enabled = true,
                bassLevel = 0,
                virtualizerLevel = 0,
                bandGains = listOf(0, 0, -20, 0, 0)
            )
        )

        // Offload stays enabled ONLY when no visualizer, no EQ effects, and no Normalize Volume
        assertTrue(
            com.example.player.AudioPlayer.shouldEnableAudioOffload(
                diagnosticOffloadEnabled = true,
                spectrumCollectorCount = 0,
                hasActiveEqEffects = false,
                normalizeVolumeEnabled = false
            )
        )
        org.junit.Assert.assertFalse(
            com.example.player.AudioPlayer.shouldEnableAudioOffload(
                diagnosticOffloadEnabled = true,
                spectrumCollectorCount = 0,
                hasActiveEqEffects = true,
                normalizeVolumeEnabled = false
            )
        )
        org.junit.Assert.assertFalse(
            com.example.player.AudioPlayer.shouldEnableAudioOffload(
                diagnosticOffloadEnabled = true,
                spectrumCollectorCount = 0,
                hasActiveEqEffects = false,
                normalizeVolumeEnabled = true
            )
        )
        org.junit.Assert.assertFalse(
            com.example.player.AudioPlayer.shouldEnableAudioOffload(
                diagnosticOffloadEnabled = true,
                spectrumCollectorCount = 1,
                hasActiveEqEffects = false,
                normalizeVolumeEnabled = false
            )
        )
        org.junit.Assert.assertFalse(
            com.example.player.AudioPlayer.shouldEnableAudioOffload(
                diagnosticOffloadEnabled = false,
                spectrumCollectorCount = 0,
                hasActiveEqEffects = false,
                normalizeVolumeEnabled = false
            )
        )
        // Seamless PCM pipeline is enabled by default so menu switches never toggle offload mid-song
        org.junit.Assert.assertFalse(com.example.debug.PerfDiagnostics.hardwareOffloadEnabled.value)
        org.junit.Assert.assertFalse(
            com.example.player.AudioPlayer.shouldEnableAudioOffload(
                diagnosticOffloadEnabled = com.example.debug.PerfDiagnostics.hardwareOffloadEnabled.value,
                spectrumCollectorCount = 0,
                hasActiveEqEffects = false,
                normalizeVolumeEnabled = false
            )
        )
    }
}
