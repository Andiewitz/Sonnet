package com.example.domain.repository

import com.example.domain.model.Playlist
import com.example.domain.model.Track
import kotlinx.coroutines.flow.Flow

interface PlaylistRepository {
    fun getAllPlaylists(): Flow<List<Playlist>>
    fun getPlaylistById(playlistId: Long): Flow<Playlist?>
    fun getTracksForPlaylist(playlistId: Long): Flow<List<Track>>
    suspend fun createPlaylist(
        name: String,
        description: String = "",
        customCoverUri: String? = null
    ): Long
    suspend fun updatePlaylist(
        playlistId: Long,
        name: String,
        description: String = "",
        customCoverUri: String? = null,
        removedTrackIds: List<Long> = emptyList()
    )
    suspend fun deletePlaylist(playlistId: Long)
    suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long)
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long)
}
