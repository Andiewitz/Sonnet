package com.example.domain.usecase

import com.example.domain.repository.PlaylistRepository

class CreatePlaylistUseCase(
    private val repository: PlaylistRepository
) {
    suspend operator fun invoke(
        name: String,
        description: String = "",
        customCoverUri: String? = null
    ): Long {
        return repository.createPlaylist(
            name = name,
            description = description,
            customCoverUri = customCoverUri
        )
    }
}
