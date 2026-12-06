package com.example.domain.usecase

import com.example.domain.repository.PlaylistRepository

class DeletePlaylistUseCase(
    private val repository: PlaylistRepository
) {
    suspend operator fun invoke(playlistId: Long) {
        repository.deletePlaylist(playlistId)
    }
}
