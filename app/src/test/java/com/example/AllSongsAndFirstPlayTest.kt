package com.example

import com.example.domain.model.ALL_SONGS_PLAYLIST_ID
import com.example.domain.model.ALL_SONGS_TITLE
import com.example.domain.model.Track
import com.example.domain.model.buildAllSongsAlbum
import com.example.domain.model.buildAllSongsPlaylist
import com.example.domain.model.isAllSongsAlbumTitle
import com.example.domain.model.isAllSongsPlaylist
import com.example.domain.model.resolveAlbumTracks
import com.example.domain.model.shouldShowHomeFirstPlayPrompt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AllSongsAndFirstPlayTest {

    private fun sampleTracks(): List<Track> = listOf(
        Track(
            id = 1L,
            title = "Track One",
            artist = "Artist A",
            album = "Alpha",
            albumArtUri = "content://art/1",
            durationMs = 180_000L,
            uri = "content://audio/1"
        ),
        Track(
            id = 2L,
            title = "Track Two",
            artist = "Artist B",
            album = "Beta",
            albumArtUri = null,
            durationMs = 200_000L,
            uri = "content://audio/2"
        ),
        Track(
            id = 3L,
            title = "Track Three",
            artist = "Artist A",
            album = "Alpha",
            albumArtUri = "content://art/3",
            durationMs = 210_000L,
            uri = "content://audio/3"
        )
    )

    @Test
    fun `mandatory All Songs playlist and album include every track`() {
        val tracks = sampleTracks()

        val playlist = buildAllSongsPlaylist(tracks)
        assertEquals(ALL_SONGS_PLAYLIST_ID, playlist.id)
        assertEquals(ALL_SONGS_TITLE, playlist.name)
        assertEquals(3, playlist.trackCount)
        assertEquals(listOf("content://art/1", "content://art/3"), playlist.artworkUris)
        assertTrue(isAllSongsPlaylist(playlist))

        val album = buildAllSongsAlbum(tracks)
        assertEquals(ALL_SONGS_TITLE, album.title)
        assertEquals(3, album.trackCount)
        assertEquals("content://art/1", album.artworkUri)
        assertEquals(tracks, album.tracks)
        assertTrue(isAllSongsAlbumTitle(album.title))
    }

    @Test
    fun `resolveAlbumTracks returns full library for All Songs and filters normal albums`() {
        val tracks = sampleTracks()

        assertEquals(tracks, resolveAlbumTracks(ALL_SONGS_TITLE, tracks))
        assertEquals(tracks, resolveAlbumTracks("all songs", tracks))
        assertEquals(listOf(tracks[0], tracks[2]), resolveAlbumTracks("Alpha", tracks))
        assertEquals(listOf(tracks[1]), resolveAlbumTracks("beta", tracks))
    }

    @Test
    fun `first play prompt shows only after initial load when user has zero played songs`() {
        assertFalse(shouldShowHomeFirstPlayPrompt(isLoaded = false, recentTracksCount = 0, mostPlayedTracksCount = 0))
        assertTrue(shouldShowHomeFirstPlayPrompt(isLoaded = true, recentTracksCount = 0, mostPlayedTracksCount = 0))
        assertFalse(shouldShowHomeFirstPlayPrompt(isLoaded = true, recentTracksCount = 1, mostPlayedTracksCount = 0))
        assertFalse(shouldShowHomeFirstPlayPrompt(isLoaded = true, recentTracksCount = 0, mostPlayedTracksCount = 2))
        assertFalse(shouldShowHomeFirstPlayPrompt(isLoaded = true, recentTracksCount = 3, mostPlayedTracksCount = 3))
    }
}
