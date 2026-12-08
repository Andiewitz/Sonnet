package com.example.player

import androidx.media3.common.Player
import com.example.domain.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class QueueManagerRepeatModeTest {

    private fun sampleTracks(count: Int): List<Track> =
        (1..count).map { idx ->
            Track(
                id = idx.toLong(),
                title = "Track $idx",
                artist = "Artist $idx",
                album = "Album $idx",
                albumArtUri = null,
                durationMs = 180_000L,
                uri = "content://media/external/audio/media/$idx"
            )
        }

    @Test
    fun `exoPlayer internal repeat mode uses native REPEAT_MODE_ONE and OFF for REPEAT_MODE_ALL`() {
        assertEquals(Player.REPEAT_MODE_OFF, resolveExoPlayerRepeatMode(Player.REPEAT_MODE_ALL))
        assertEquals(Player.REPEAT_MODE_ONE, resolveExoPlayerRepeatMode(Player.REPEAT_MODE_ONE))
        assertEquals(Player.REPEAT_MODE_OFF, resolveExoPlayerRepeatMode(Player.REPEAT_MODE_OFF))
    }

    @Test
    fun `repeat all advances through every track sequentially and wraps back to start`() {
        val tracks = sampleTracks(3)
        val queue = QueueManager().apply {
            setShuffleMode(false)
            setRepeatMode(Player.REPEAT_MODE_ALL)
            setPlaylist(tracks, startIndex = 0)
        }

        val second = queue.getNextTrack(tracks[0])
        val third = queue.getNextTrack(second)
        val wrappedFirst = queue.getNextTrack(third)

        assertEquals(tracks[1].id, second?.id)
        assertEquals(tracks[2].id, third?.id)
        assertEquals(tracks[0].id, wrappedFirst?.id)
    }

    @Test
    fun `repeat all in shuffle mode visits all tracks before starting next cycle`() {
        val tracks = sampleTracks(4)
        val queue = QueueManager().apply {
            setRepeatMode(Player.REPEAT_MODE_ALL)
            setShuffleMode(true)
            setPlaylist(tracks, startIndex = 0)
        }

        val visitedFirstCycle = mutableListOf(tracks[0].id)
        var cursor: Track? = tracks[0]
        repeat(tracks.size - 1) {
            cursor = queue.getNextTrack(cursor)
            assertNotNull(cursor)
            visitedFirstCycle += cursor!!.id
        }

        assertEquals(tracks.map { it.id }.toSet(), visitedFirstCycle.toSet())

        // Wrapping past the end of the shuffle cycle must continue returning a valid track
        val nextCycleFirst = queue.getNextTrack(cursor)
        assertNotNull(nextCycleFirst)
    }

    @Test
    fun `repeat one stays on the current track when advancing`() {
        val tracks = sampleTracks(3)
        val queue = QueueManager().apply {
            setShuffleMode(false)
            setRepeatMode(Player.REPEAT_MODE_ONE)
            setPlaylist(tracks, startIndex = 1)
        }

        assertEquals(tracks[1].id, queue.getNextTrack(tracks[1])?.id)
        assertEquals(tracks[1].id, queue.getNextTrack(tracks[1])?.id)
    }

    @Test
    fun `repeat one still returns current track even when queue is empty`() {
        val solo = sampleTracks(1).first()
        val queue = QueueManager().apply {
            setRepeatMode(Player.REPEAT_MODE_ONE)
        }

        assertEquals(solo.id, queue.peekNextTrack(solo)?.id)
        assertEquals(solo.id, queue.getNextTrack(solo)?.id)
    }

    @Test
    fun `toggleRepeat alternates cleanly between REPEAT_MODE_ALL and REPEAT_MODE_ONE`() {
        val queue = QueueManager()
        assertEquals(Player.REPEAT_MODE_ALL, queue.repeatMode.value)
        assertEquals(Player.REPEAT_MODE_ONE, queue.toggleRepeat())
        assertEquals(Player.REPEAT_MODE_ALL, queue.toggleRepeat())
    }
}
