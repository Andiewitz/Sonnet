package com.example.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.db.entity.PlaylistEntity
import com.example.data.db.entity.PlaylistTrackCrossRef
import com.example.data.db.entity.PlaylistWithTracks
import com.example.data.db.entity.TrackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists")
    fun getAllPlaylists(): Flow<List<PlaylistEntity>>

    @Transaction
    @Query("SELECT * FROM playlists")
    fun getPlaylistsWithTracks(): Flow<List<PlaylistWithTracks>>

    @Query("SELECT * FROM playlists WHERE id = :playlistId LIMIT 1")
    fun getPlaylistById(playlistId: Long): Flow<PlaylistEntity?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query(
        "UPDATE playlists SET name = :name, description = :description, customCoverUri = :customCoverUri WHERE id = :playlistId"
    )
    suspend fun updatePlaylistMetadata(
        playlistId: Long,
        name: String,
        description: String,
        customCoverUri: String?
    )

    @Query("DELETE FROM playlist_track WHERE playlistId = :playlistId AND trackId IN (:trackIds)")
    suspend fun deletePlaylistTrackCrossRefs(playlistId: Long, trackIds: List<Long>)

    @Transaction
    suspend fun updatePlaylistWithRemovals(
        playlistId: Long,
        name: String,
        description: String,
        customCoverUri: String?,
        removedTrackIds: List<Long>
    ) {
        updatePlaylistMetadata(playlistId, name, description, customCoverUri)
        if (removedTrackIds.isNotEmpty()) {
            deletePlaylistTrackCrossRefs(playlistId, removedTrackIds)
        }
    }

    @Query("DELETE FROM playlist_track WHERE playlistId = :playlistId")
    suspend fun deleteAllTracksForPlaylist(playlistId: Long)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylistById(playlistId: Long)

    @Transaction
    suspend fun deletePlaylistAndCrossRefs(playlistId: Long) {
        deleteAllTracksForPlaylist(playlistId)
        deletePlaylistById(playlistId)
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylistTrackCrossRef(crossRef: PlaylistTrackCrossRef)

    @Query("DELETE FROM playlist_track WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun deletePlaylistTrackCrossRef(playlistId: Long, trackId: Long)

    @Query("""
        SELECT tracks.* FROM tracks 
        INNER JOIN playlist_track ON tracks.id = playlist_track.trackId 
        WHERE playlist_track.playlistId = :playlistId
    """)
    fun getTracksForPlaylist(playlistId: Long): Flow<List<TrackEntity>>

    @Query("SELECT COUNT(*) FROM playlist_track WHERE playlistId = :playlistId")
    fun getTrackCountForPlaylist(playlistId: Long): Flow<Int>
}
