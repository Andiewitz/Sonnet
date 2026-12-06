package com.example.domain.usecase

import com.example.domain.repository.PlaylistRepository

class UpdatePlaylistUseCase(
    private val repository: PlaylistRepository
) {
    suspend operator fun invoke(
        playlistId: Long,
        name: String,
        description: String = "",
        customCoverUri: String? = null,
        removedTrackIds: List<Long> = emptyList()
    ) {
        repository.updatePlaylist(
            playlistId = playlistId,
            name = name,
            description = description,
            customCoverUri = customCoverUri,
            removedTrackIds = removedTrackIds
        )
    }
}
