package com.example.presentation.screen.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.domain.model.Playlist
import com.example.domain.model.Track
import com.example.domain.model.buildAllSongsPlaylist
import com.example.domain.model.shouldShowHomeFirstPlayPrompt
import com.example.domain.usecase.GetAllTracksUseCase
import com.example.domain.usecase.GetLeastPlayedTracksUseCase
import com.example.domain.usecase.GetMostPlayedTracksUseCase
import com.example.domain.usecase.GetPlaylistsUseCase
import com.example.domain.usecase.GetRecentTracksUseCase
import com.example.player.AudioPlayer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(
    getAllTracksUseCase: GetAllTracksUseCase,
    getPlaylistsUseCase: GetPlaylistsUseCase,
    getLeastPlayedTracksUseCase: GetLeastPlayedTracksUseCase,
    getRecentTracksUseCase: GetRecentTracksUseCase,
    getMostPlayedTracksUseCase: GetMostPlayedTracksUseCase,
    val audioPlayer: AudioPlayer
) : ViewModel() {

    fun playTrack(track: Track) {
        audioPlayer.playTrack(track)
    }

    fun playRecentTrack(track: Track) {
        val tracks = recentTracks.value
        val index = tracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        if (tracks.isNotEmpty()) {
            audioPlayer.setPlaylist(tracks, index)
        } else {
            audioPlayer.playTrack(track)
        }
    }

    fun playTopPickTrack(track: Track) {
        val tracks = mostPlayedTracks.value
        val index = tracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        if (tracks.isNotEmpty()) {
            audioPlayer.setPlaylist(tracks, index)
        } else {
            audioPlayer.playTrack(track)
        }
    }

    private val rawAllTracks: StateFlow<List<Track>?> = getAllTracksUseCase()
        .map<List<Track>, List<Track>?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), null)

    private val rawRecentTracks: StateFlow<List<Track>?> = getRecentTracksUseCase()
        .map<List<Track>, List<Track>?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), null)

    private val rawMostPlayedTracks: StateFlow<List<Track>?> = getMostPlayedTracksUseCase()
        .map<List<Track>, List<Track>?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), null)

    val allTracksCount: StateFlow<Int> = rawAllTracks
        .map { it?.size ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), 0)

    val isLoaded: StateFlow<Boolean> = combine(rawAllTracks, rawRecentTracks, rawMostPlayedTracks) { all, recent, top ->
        all != null && recent != null && top != null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), false)

    val playlists: StateFlow<List<Playlist>> = combine(
        rawAllTracks.map { it.orEmpty() },
        getPlaylistsUseCase()
    ) { allTracks, userPlaylists ->
        listOf(buildAllSongsPlaylist(allTracks)) + userPlaylists
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), emptyList())

    val recommendedTracks: StateFlow<List<Track>> = getLeastPlayedTracksUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), emptyList())

    val recentTracks: StateFlow<List<Track>> = rawRecentTracks
        .map { it.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), emptyList())

    val mostPlayedTracks: StateFlow<List<Track>> = rawMostPlayedTracks
        .map { it.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), emptyList())

    val showFirstPlayPrompt: StateFlow<Boolean> = combine(
        isLoaded,
        recentTracks,
        mostPlayedTracks
    ) { loaded, recent, top ->
        shouldShowHomeFirstPlayPrompt(
            isLoaded = loaded,
            recentTracksCount = recent.size,
            mostPlayedTracksCount = top.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), false)

    val currentTrack = audioPlayer.currentTrack
    val isPlaying = audioPlayer.isPlaying
    val currentPosition = audioPlayer.currentPosition

    companion object {
        fun provideFactory(
            getAllTracksUseCase: GetAllTracksUseCase,
            getPlaylistsUseCase: GetPlaylistsUseCase,
            getLeastPlayedTracksUseCase: GetLeastPlayedTracksUseCase,
            getRecentTracksUseCase: GetRecentTracksUseCase,
            getMostPlayedTracksUseCase: GetMostPlayedTracksUseCase,
            audioPlayer: AudioPlayer
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HomeViewModel(
                    getAllTracksUseCase,
                    getPlaylistsUseCase,
                    getLeastPlayedTracksUseCase,
                    getRecentTracksUseCase,
                    getMostPlayedTracksUseCase,
                    audioPlayer
                ) as T
            }
        }
    }
}
