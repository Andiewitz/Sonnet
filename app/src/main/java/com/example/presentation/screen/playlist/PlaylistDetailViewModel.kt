package com.example.presentation.screen.playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.domain.model.Track
import com.example.domain.usecase.AddToPlaylistUseCase
import com.example.domain.usecase.DeletePlaylistUseCase
import com.example.domain.usecase.GetAllTracksUseCase
import com.example.domain.usecase.GetTracksForPlaylistUseCase
import com.example.domain.usecase.RemoveFromPlaylistUseCase
import com.example.domain.usecase.UpdatePlaylistUseCase
import com.example.player.AudioPlayer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlaylistDetailViewModel(
    val playlistId: Long,
    getAllTracksUseCase: GetAllTracksUseCase,
    getTracksForPlaylistUseCase: GetTracksForPlaylistUseCase,
    private val addToPlaylistUseCase: AddToPlaylistUseCase,
    private val removeFromPlaylistUseCase: RemoveFromPlaylistUseCase,
    private val updatePlaylistUseCase: UpdatePlaylistUseCase,
    private val deletePlaylistUseCase: DeletePlaylistUseCase,
    val audioPlayer: AudioPlayer
) : ViewModel() {
    val tracks: StateFlow<List<Track>> = if (playlistId == -1L) {
        getAllTracksUseCase().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else {
        getTracksForPlaylistUseCase(playlistId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val allTracks: StateFlow<List<Track>> = getAllTracksUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addTrackToPlaylist(trackId: Long) {
        if (playlistId == -1L) return
        viewModelScope.launch {
            addToPlaylistUseCase(playlistId, trackId)
        }
    }

    fun removeTrackFromPlaylist(trackId: Long) {
        if (playlistId <= 0L) return
        viewModelScope.launch {
            removeFromPlaylistUseCase(playlistId, trackId)
        }
    }

    fun updatePlaylist(
        name: String,
        description: String,
        customCoverUri: String?,
        removedTrackIds: List<Long>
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

    fun deletePlaylist(onDeleted: () -> Unit = {}) {
        if (playlistId <= 0L) return
        viewModelScope.launch {
            deletePlaylistUseCase(playlistId)
            onDeleted()
        }
    }

    companion object {
        fun provideFactory(
            playlistId: Long,
            getAllTracksUseCase: GetAllTracksUseCase,
            getTracksForPlaylistUseCase: GetTracksForPlaylistUseCase,
            addToPlaylistUseCase: AddToPlaylistUseCase,
            removeFromPlaylistUseCase: RemoveFromPlaylistUseCase,
            updatePlaylistUseCase: UpdatePlaylistUseCase,
            deletePlaylistUseCase: DeletePlaylistUseCase,
            audioPlayer: AudioPlayer
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return PlaylistDetailViewModel(
                    playlistId,
                    getAllTracksUseCase,
                    getTracksForPlaylistUseCase,
                    addToPlaylistUseCase,
                    removeFromPlaylistUseCase,
                    updatePlaylistUseCase,
                    deletePlaylistUseCase,
                    audioPlayer
                ) as T
            }
        }
    }
}
