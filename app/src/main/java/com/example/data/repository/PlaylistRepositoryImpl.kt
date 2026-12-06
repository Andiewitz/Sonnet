package com.example.data.repository

import com.example.data.db.dao.PlaylistDao
import com.example.data.db.entity.PlaylistEntity
import com.example.data.db.entity.PlaylistTrackCrossRef
import com.example.domain.model.Playlist
import com.example.domain.model.Track
import com.example.domain.repository.PlaylistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PlaylistRepositoryImpl(
    private val playlistDao: PlaylistDao
) : PlaylistRepository {
    override fun getAllPlaylists(): Flow<List<Playlist>> {
        return playlistDao.getPlaylistsWithTracks().map { list ->
            list.map { item ->
                val customCover = item.playlist.customCoverUri?.takeIf { it.isNotBlank() }
                val resolvedArtwork = if (customCover != null) {
                    listOf(customCover)
                } else {
                    item.tracks.mapNotNull { it.albumArtUri }.take(4)
                }
                Playlist(
                    id = item.playlist.id,
                    name = item.playlist.name,
                    trackCount = item.tracks.size,
                    artworkUris = resolvedArtwork,
                    description = item.playlist.description,
                    customCoverUri = customCover
                )
            }
        }
    }

    override fun getPlaylistById(playlistId: Long): Flow<Playlist?> {
        return playlistDao.getPlaylistById(playlistId).map { entity ->
            entity?.let {
                val customCover = it.customCoverUri?.takeIf { uri -> uri.isNotBlank() }
                Playlist(
                    id = it.id,
                    name = it.name,
                    trackCount = 0,
                    artworkUris = if (customCover != null) listOf(customCover) else emptyList(),
                    description = it.description,
                    customCoverUri = customCover
                )
            }
        }
    }

    override fun getTracksForPlaylist(playlistId: Long): Flow<List<Track>> {
        return playlistDao.getTracksForPlaylist(playlistId).map { list ->
            list.map { Track(it.id, it.title, it.artist, it.album, it.albumArtUri, it.durationMs, it.uri) }
        }
    }

    override suspend fun createPlaylist(
        name: String,
        description: String,
        customCoverUri: String?
    ): Long {
        return playlistDao.insertPlaylist(
            PlaylistEntity(
                name = name,
                description = description.trim(),
                customCoverUri = customCoverUri?.takeIf { it.isNotBlank() }
            )
        )
    }

    override suspend fun updatePlaylist(
        playlistId: Long,
        name: String,
        description: String,
        customCoverUri: String?,
        removedTrackIds: List<Long>
    ) {
        if (playlistId <= 0L) return
        playlistDao.updatePlaylistWithRemovals(
            playlistId = playlistId,
            name = name.trim(),
            description = description.trim(),
            customCoverUri = customCoverUri?.takeIf { it.isNotBlank() },
            removedTrackIds = removedTrackIds
        )
    }

    override suspend fun deletePlaylist(playlistId: Long) {
        if (playlistId <= 0L) return
        playlistDao.deletePlaylistAndCrossRefs(playlistId)
    }

    override suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        playlistDao.insertPlaylistTrackCrossRef(PlaylistTrackCrossRef(playlistId, trackId))
    }

    override suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        playlistDao.deletePlaylistTrackCrossRef(playlistId, trackId)
    }
}
