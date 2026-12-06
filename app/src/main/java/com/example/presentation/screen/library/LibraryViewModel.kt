package com.example.presentation.screen.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.Playlist
import com.example.domain.model.Track
import com.example.domain.usecase.CreatePlaylistUseCase
import com.example.domain.usecase.DeletePlaylistUseCase
import com.example.domain.usecase.GetAllTracksUseCase
import com.example.domain.usecase.GetPlaylistsUseCase
import com.example.domain.usecase.UpdatePlaylistUseCase
import com.example.player.AudioPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LibraryCategory {
    PLAYLISTS,
    ARTISTS,
    ALBUMS,
    SONGS
}

enum class LibrarySortOption {
    RECENT,
    TITLE,
    ARTIST
}

sealed interface RecentlyAddedItem {
    val stableKey: String

    data class AlbumItem(
        val album: Album,
        val recencyScore: Long
    ) : RecentlyAddedItem {
        override val stableKey: String = "recent_album_${album.title}_${album.tracks.firstOrNull()?.id}"
    }

    data class PlaylistItem(
        val playlist: Playlist
    ) : RecentlyAddedItem {
        override val stableKey: String = "recent_playlist_${playlist.id}"
    }
}

class LibraryViewModel(
    getAllTracksUseCase: GetAllTracksUseCase,
    getPlaylistsUseCase: GetPlaylistsUseCase,
    private val createPlaylistUseCase: CreatePlaylistUseCase,
    private val updatePlaylistUseCase: UpdatePlaylistUseCase,
    private val deletePlaylistUseCase: DeletePlaylistUseCase,
    val audioPlayer: AudioPlayer
) : ViewModel() {

    val tracks: StateFlow<List<Track>> = getAllTracksUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), emptyList())

    val userPlaylists: StateFlow<List<Playlist>> = getPlaylistsUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), emptyList())

    val allPlaylists: StateFlow<List<Playlist>> = combine(tracks, userPlaylists) { trackList, playlistList ->
        listOf(
            Playlist(
                id = -1L,
                name = "All Songs",
                trackCount = trackList.size,
                artworkUris = trackList.asSequence().mapNotNull { it.albumArtUri }.take(4).toList()
            )
        ) + playlistList
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), emptyList())

    val allAlbums: StateFlow<List<Album>> = tracks.map { trackList ->
        trackList.groupBy { it.album }
            .map { (albumTitle, albumTracks) ->
                Album(
                    title = albumTitle,
                    artist = albumTracks.firstOrNull()?.artist ?: "Unknown Artist",
                    artworkUri = albumTracks.firstOrNull { it.albumArtUri != null }?.albumArtUri,
                    trackCount = albumTracks.size,
                    tracks = albumTracks
                )
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), emptyList())

    val allArtists: StateFlow<List<Artist>> = tracks.map { trackList ->
        trackList.groupBy { it.artist }
            .map { (artistName, artistTracks) ->
                val uniqueAlbums = HashSet<String>()
                var firstArtwork: String? = null
                for (track in artistTracks) {
                    uniqueAlbums.add(track.album)
                    if (firstArtwork == null && track.albumArtUri != null) {
                        firstArtwork = track.albumArtUri
                    }
                }
                Artist(
                    name = artistName,
                    trackCount = artistTracks.size,
                    albumCount = uniqueAlbums.size,
                    artworkUri = firstArtwork,
                    tracks = artistTracks
                )
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), emptyList())

    /**
     * Interleaves newest user playlists (Room ID desc) and recently added albums
     * (MediaStore track ID desc) so both playlists and albums surface in the
     * Apple Music-style Recently Added 2-column grid.
     */
    val recentlyAddedItems: StateFlow<List<RecentlyAddedItem>> =
        combine(allAlbums, userPlaylists) { albums, playlists ->
            val recentAlbums = albums
                .map { album ->
                    RecentlyAddedItem.AlbumItem(
                        album = album,
                        recencyScore = album.tracks.maxOfOrNull { it.id } ?: 0L
                    )
                }
                .sortedByDescending { it.recencyScore }

            val recentPlaylists = playlists
                .sortedByDescending { it.id }
                .map { RecentlyAddedItem.PlaylistItem(it) }

            val merged = mutableListOf<RecentlyAddedItem>()
            val maxLen = maxOf(recentAlbums.size, recentPlaylists.size)
            for (i in 0 until maxLen) {
                if (i < recentPlaylists.size) merged.add(recentPlaylists[i])
                if (i < recentAlbums.size) merged.add(recentAlbums[i])
                if (merged.size >= 16) break
            }
            merged.take(16)
        }.flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), emptyList())

    val currentTrack = audioPlayer.currentTrack
    val isPlaying = audioPlayer.isPlaying
    val currentPosition = audioPlayer.currentPosition

    fun createPlaylist(
        name: String,
        description: String = "",
        customCoverUri: String? = null
    ) {
        viewModelScope.launch {
            createPlaylistUseCase(
                name = name,
                description = description,
                customCoverUri = customCoverUri
            )
        }
    }

    fun updatePlaylist(
        playlistId: Long,
        name: String,
        description: String = "",
        customCoverUri: String? = null,
        removedTrackIds: List<Long> = emptyList()
    ) {
        if (playlistId <= 0L) return
        viewModelScope.launch {
            updatePlaylistUseCase(
                playlistId = playlistId,
                name = name,
                description = description,
                customCoverUri = customCoverUri,
                removedTrackIds = removedTrackIds
            )
        }
    }

    fun deletePlaylist(playlistId: Long, onDeleted: () -> Unit = {}) {
        if (playlistId <= 0L) return
        viewModelScope.launch {
            deletePlaylistUseCase(playlistId)
            onDeleted()
        }
    }

    fun playTrackFromList(list: List<Track>, track: Track) {
        if (list.isEmpty()) return
        val index = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        audioPlayer.setPlaylist(list, index)
    }

    fun playAll(list: List<Track>) {
        if (list.isEmpty()) return
        if (audioPlayer.shuffleModeEnabled.value) {
            audioPlayer.toggleShuffle()
        }
        audioPlayer.setPlaylist(list, 0)
    }

    fun shuffleAll(list: List<Track>) {
        if (list.isEmpty()) return
        if (!audioPlayer.shuffleModeEnabled.value) {
            audioPlayer.toggleShuffle()
        }
        val randomIndex = list.indices.random()
        audioPlayer.setPlaylist(list, randomIndex)
    }

    companion object {
        fun provideFactory(
            getAllTracksUseCase: GetAllTracksUseCase,
            getPlaylistsUseCase: GetPlaylistsUseCase,
            createPlaylistUseCase: CreatePlaylistUseCase,
            updatePlaylistUseCase: UpdatePlaylistUseCase,
            deletePlaylistUseCase: DeletePlaylistUseCase,
            audioPlayer: AudioPlayer
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return LibraryViewModel(
                    getAllTracksUseCase,
                    getPlaylistsUseCase,
                    createPlaylistUseCase,
                    updatePlaylistUseCase,
                    deletePlaylistUseCase,
                    audioPlayer
                ) as T
            }
        }
    }
}
