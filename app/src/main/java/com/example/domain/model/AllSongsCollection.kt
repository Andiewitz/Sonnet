package com.example.domain.model

const val ALL_SONGS_PLAYLIST_ID: Long = -1L
const val ALL_SONGS_TITLE: String = "All Songs"
const val ALL_SONGS_ALBUM_ARTIST: String = "All Artists"

fun buildAllSongsPlaylist(tracks: List<Track>): Playlist = Playlist(
    id = ALL_SONGS_PLAYLIST_ID,
    name = ALL_SONGS_TITLE,
    trackCount = tracks.size,
    artworkUris = tracks.asSequence().mapNotNull { it.albumArtUri }.take(4).toList()
)

fun buildAllSongsAlbum(tracks: List<Track>): Album = Album(
    title = ALL_SONGS_TITLE,
    artist = ALL_SONGS_ALBUM_ARTIST,
    artworkUri = tracks.firstOrNull { it.albumArtUri != null }?.albumArtUri,
    trackCount = tracks.size,
    tracks = tracks
)

fun isAllSongsPlaylist(playlist: Playlist): Boolean = playlist.id == ALL_SONGS_PLAYLIST_ID

fun isAllSongsAlbumTitle(title: String): Boolean = title.equals(ALL_SONGS_TITLE, ignoreCase = true)

fun resolveAlbumTracks(albumTitle: String, allTracks: List<Track>): List<Track> =
    if (isAllSongsAlbumTitle(albumTitle)) {
        allTracks
    } else {
        allTracks.filter { it.album.equals(albumTitle, ignoreCase = true) }
    }

fun shouldShowHomeFirstPlayPrompt(
    isLoaded: Boolean,
    recentTracksCount: Int,
    mostPlayedTracksCount: Int
): Boolean = isLoaded && recentTracksCount == 0 && mostPlayedTracksCount == 0

enum class HomeEmptyState {
    NONE,
    NEEDS_PERMISSION,
    NO_SONGS_ON_DEVICE,
    READY_TO_PLAY
}

fun resolveHomeEmptyState(
    hasAudioPermission: Boolean,
    isLoaded: Boolean,
    allTracksCount: Int,
    recentTracksCount: Int,
    mostPlayedTracksCount: Int
): HomeEmptyState {
    if (!hasAudioPermission && allTracksCount == 0) {
        return HomeEmptyState.NEEDS_PERMISSION
    }
    if (isLoaded && allTracksCount == 0) {
        return HomeEmptyState.NO_SONGS_ON_DEVICE
    }
    if (shouldShowHomeFirstPlayPrompt(isLoaded, recentTracksCount, mostPlayedTracksCount)) {
        return HomeEmptyState.READY_TO_PLAY
    }
    return HomeEmptyState.NONE
}
