package com.example.presentation.screen.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.Track
import com.example.domain.usecase.GetAllTracksUseCase
import com.example.domain.usecase.GetMostPlayedTracksUseCase
import com.example.player.AudioPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*

@OptIn(FlowPreview::class)
class SearchViewModel(
    getAllTracksUseCase: GetAllTracksUseCase,
    getMostPlayedTracksUseCase: GetMostPlayedTracksUseCase,
    val audioPlayer: AudioPlayer
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val debouncedQuery: Flow<String> = _searchQuery
        .debounce { query -> if (query.isBlank()) 0L else SEARCH_DEBOUNCE_MS }
        .distinctUntilChanged()

    fun onSearchQueryChanged(newQuery: String) {
        _searchQuery.value = newQuery
    }

    val allTracks: StateFlow<List<Track>> = getAllTracksUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mostPlayedTracks: StateFlow<List<Track>> = getMostPlayedTracksUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAlbums: StateFlow<List<Album>> = allTracks.map { tracks ->
        tracks.groupBy { it.album }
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
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topAlbums: StateFlow<List<Album>> = combine(allAlbums, mostPlayedTracks) { albums, playedTracks ->
        if (playedTracks.isNotEmpty()) {
            val playedCountMap = playedTracks.groupingBy { it.album }.eachCount()
            val playedAlbums = albums
                .filter { it.title in playedCountMap }
                .sortedByDescending { playedCountMap[it.title] ?: 0 }

            if (playedAlbums.size >= 5) {
                playedAlbums.take(6)
            } else {
                val playedTitles = HashSet<String>((playedAlbums.size * 4 / 3) + 1)
                for (album in playedAlbums) {
                    playedTitles.add(album.title)
                }
                val remaining = albums
                    .filter { it.title !in playedTitles }
                    .sortedByDescending { it.trackCount }
                (playedAlbums + remaining).take(6)
            }
        } else {
            albums.sortedByDescending { it.trackCount }.take(6)
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchResults: StateFlow<Triple<List<Track>, List<Album>, List<Artist>>> =
        combine(debouncedQuery, allTracks, allAlbums) { query, tracks, albums ->
            if (query.isBlank()) {
                Triple(emptyList(), emptyList(), emptyList())
            } else {
                val matchedTracks = ArrayList<Track>()
                val matchedArtistTracks = LinkedHashMap<String, ArrayList<Track>>()
                for (track in tracks) {
                    val artistMatches = track.artist.contains(query, ignoreCase = true)
                    if (artistMatches ||
                        track.title.contains(query, ignoreCase = true) ||
                        track.album.contains(query, ignoreCase = true)
                    ) {
                        matchedTracks.add(track)
                    }
                    if (artistMatches) {
                        matchedArtistTracks.getOrPut(track.artist) { ArrayList() }.add(track)
                    }
                }

                val matchedAlbums = albums.filter { it.title.contains(query, ignoreCase = true) }
                val matchedArtists = matchedArtistTracks.map { (artistName, artistTracks) ->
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
                Triple<List<Track>, List<Album>, List<Artist>>(matchedTracks, matchedAlbums, matchedArtists)
            }
        }.flowOn(Dispatchers.Default)
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                Triple(emptyList(), emptyList(), emptyList())
            )

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 180L

        fun provideFactory(
            getAllTracksUseCase: GetAllTracksUseCase,
            getMostPlayedTracksUseCase: GetMostPlayedTracksUseCase,
            audioPlayer: AudioPlayer
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SearchViewModel(getAllTracksUseCase, getMostPlayedTracksUseCase, audioPlayer) as T
            }
        }
    }
}
