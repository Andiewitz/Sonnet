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
}
