package com.example

import com.example.domain.model.HomeEmptyState
import com.example.domain.model.Track
import com.example.domain.model.resolveHomeEmptyState
import com.example.player.AudioPlayer
import com.example.player.QueueManager
import com.example.presentation.component.formatSleepTimerCountdown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AuditFixesAndFeaturesTest {

    private fun sampleTracks(count: Int): List<Track> = (1..count).map { i ->
        Track(
            id = i.toLong(),
            title = "Track $i",
            artist = "Artist $i",
            album = "Album",
            albumArtUri = null,
            durationMs = 180_000L,
            uri = "content://media/external/audio/media/$i"
        )
    }

    @Test
    fun queueRemoveAtHandlesBeforeCurrentCurrentUpcomingAndLastTrack() {
        val tracks = sampleTracks(4)
        val queue = QueueManager()
        queue.setPlaylist(tracks, startIndex = 2) // Track 3 active (index 2)

        // Remove upcoming track at index 3 -> active stays Track 3 at index 2
        val removeUpcoming = queue.removeAt(3)
        assertEquals(4L, removeUpcoming.removed?.id)
        assertFalse(removeUpcoming.removedCurrent)
        assertEquals(2, queue.currentTrackIndex)
        assertEquals(listOf(1L, 2L, 3L), queue.playlist.value.map { it.id })

        // Remove track before active at index 0 -> active shifts to index 1
        val removeBefore = queue.removeAt(0)
        assertEquals(1L, removeBefore.removed?.id)
        assertFalse(removeBefore.removedCurrent)
        assertEquals(1, queue.currentTrackIndex)
        assertEquals(listOf(2L, 3L), queue.playlist.value.map { it.id })

        // Remove current track at index 1 -> falls back cleanly to remaining Track 2 at index 0
        val removeCurrent = queue.removeAt(1)
        assertEquals(3L, removeCurrent.removed?.id)
        assertTrue(removeCurrent.removedCurrent)
        assertEquals(2L, removeCurrent.nextCurrentTrack?.id)
        assertEquals(0, queue.currentTrackIndex)

        // Remove final track -> playlist becomes empty
        val removeLast = queue.removeAt(0)
        assertEquals(2L, removeLast.removed?.id)
        assertTrue(removeLast.removedCurrent)
        assertNull(removeLast.nextCurrentTrack)
        assertTrue(queue.playlist.value.isEmpty())
    }

    @Test
    fun queueRemoveAtMaintainsValidShuffleCycle() {
        val tracks = sampleTracks(5)
        val queue = QueueManager(Random(42))
        val first = queue.setPlaylist(tracks, startIndex = 1)!!
        queue.setShuffleMode(true)

        val upcoming = queue.peekNextTrack(first)!!
        val upcomingIdx = queue.playlist.value.indexOfFirst { it.id == upcoming.id }
        val result = queue.removeAt(upcomingIdx)

        assertFalse(result.removedCurrent)
        assertEquals(4, queue.playlist.value.size)

        val remainingIds = mutableSetOf(first.id)
        var cursor = first
        repeat(3) {
            cursor = queue.getNextTrack(cursor)!!
            remainingIds.add(cursor.id)
        }
        assertEquals(4, remainingIds.size)
        assertFalse(remainingIds.contains(upcoming.id))
    }

    @Test
    fun queueClearUpcomingKeepsOnlyActiveTrack() {
        val tracks = sampleTracks(4)
        val queue = QueueManager()
        queue.setPlaylist(tracks, startIndex = 2)

        val clearedCount = queue.clearUpcoming()
        assertEquals(3, clearedCount)
        assertEquals(listOf(3L), queue.playlist.value.map { it.id })
        assertEquals(0, queue.currentTrackIndex)
    }

    @Test
    fun errorAutoSkipRespectsQueueSizeAndBoundedRetryLimit() {
        // Single-song or empty queue cannot auto-skip
        assertFalse(AudioPlayer.canAutoSkipAfterPlaybackError(consecutiveErrors = 0, queueSize = 0))
        assertFalse(AudioPlayer.canAutoSkipAfterPlaybackError(consecutiveErrors = 0, queueSize = 1))

        // 2-track queue can auto-skip at most once
        assertTrue(AudioPlayer.canAutoSkipAfterPlaybackError(consecutiveErrors = 0, queueSize = 2))
        assertFalse(AudioPlayer.canAutoSkipAfterPlaybackError(consecutiveErrors = 1, queueSize = 2))

        // Large queue caps consecutive auto-skips at MAX_CONSECUTIVE_PLAYBACK_ERRORS (3)
        assertTrue(AudioPlayer.canAutoSkipAfterPlaybackError(consecutiveErrors = 0, queueSize = 5))
        assertTrue(AudioPlayer.canAutoSkipAfterPlaybackError(consecutiveErrors = 1, queueSize = 5))
        assertTrue(AudioPlayer.canAutoSkipAfterPlaybackError(consecutiveErrors = 2, queueSize = 5))
        assertFalse(AudioPlayer.canAutoSkipAfterPlaybackError(consecutiveErrors = 3, queueSize = 5))
    }

    @Test
    fun sleepTimerFadeTriggerAndFormattingHandleBoundaries() {
        assertFalse(AudioPlayer.computeSleepTimerFadeTrigger(0L))
        assertTrue(AudioPlayer.computeSleepTimerFadeTrigger(1L))
        assertTrue(AudioPlayer.computeSleepTimerFadeTrigger(3_000L))
        assertFalse(AudioPlayer.computeSleepTimerFadeTrigger(3_001L))

        assertEquals("0:00", formatSleepTimerCountdown(0L))
        assertEquals("0:01", formatSleepTimerCountdown(1L))
        assertEquals("1:00", formatSleepTimerCountdown(60_000L))
        assertEquals("15:00", formatSleepTimerCountdown(900_000L))
    }

    @Test
    fun resolveHomeEmptyStateDistinguishesPermissionEmptyLibraryAndFirstPlay() {
        assertEquals(
            HomeEmptyState.NEEDS_PERMISSION,
            resolveHomeEmptyState(
                hasAudioPermission = false,
                isLoaded = false,
                allTracksCount = 0,
                recentTracksCount = 0,
                mostPlayedTracksCount = 0
            )
        )
        assertEquals(
            HomeEmptyState.NO_SONGS_ON_DEVICE,
            resolveHomeEmptyState(
                hasAudioPermission = true,
                isLoaded = true,
                allTracksCount = 0,
                recentTracksCount = 0,
                mostPlayedTracksCount = 0
            )
        )
        assertEquals(
            HomeEmptyState.READY_TO_PLAY,
            resolveHomeEmptyState(
                hasAudioPermission = true,
                isLoaded = true,
                allTracksCount = 12,
                recentTracksCount = 0,
                mostPlayedTracksCount = 0
            )
        )
        assertEquals(
            HomeEmptyState.NONE,
            resolveHomeEmptyState(
                hasAudioPermission = true,
                isLoaded = true,
                allTracksCount = 12,
                recentTracksCount = 3,
                mostPlayedTracksCount = 2
            )
        )
    }
}
