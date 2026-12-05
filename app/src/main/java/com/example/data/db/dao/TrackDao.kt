package com.example.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.db.entity.TrackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks")
    fun getAllTracks(): Flow<List<TrackEntity>>

    @Query("SELECT id FROM tracks")
    suspend fun getAllTrackIds(): List<Long>

    @Query("SELECT * FROM tracks WHERE id = :id")
    suspend fun getTrackById(id: Long): TrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracks(tracks: List<TrackEntity>)

    @Query("DELETE FROM tracks WHERE id IN (:ids)")
    suspend fun deleteTracksByIds(ids: List<Long>)

    @Query("DELETE FROM tracks")
    suspend fun deleteAllTracks()

    @Transaction
    suspend fun syncScannedTracks(scannedTracks: List<TrackEntity>) {
        if (scannedTracks.isEmpty()) {
            deleteAllTracks()
            return
        }
        val validIds = scannedTracks.map { it.id }.toHashSet()
        val obsoleteIds = getAllTrackIds().filter { it !in validIds }
        // Chunk deletions to stay safely under SQLite's 999 bind parameter limit.
        obsoleteIds.chunked(500).forEach { chunk ->
            deleteTracksByIds(chunk)
        }
        insertTracks(scannedTracks)
    }

    @Query("SELECT tracks.* FROM tracks INNER JOIN play_history ON tracks.id = play_history.trackId GROUP BY tracks.id ORDER BY COUNT(play_history.id) DESC LIMIT 20")
    fun getMostPlayedTracks(): Flow<List<TrackEntity>>

    @Query("SELECT tracks.* FROM tracks LEFT JOIN play_history ON tracks.id = play_history.trackId GROUP BY tracks.id ORDER BY COUNT(play_history.id) ASC LIMIT 20")
    fun getLeastPlayedTracks(): Flow<List<TrackEntity>>

    @Query("SELECT tracks.* FROM tracks INNER JOIN play_history ON tracks.id = play_history.trackId GROUP BY tracks.id ORDER BY MAX(play_history.playedAt) DESC LIMIT 20")
    fun getRecentTracks(): Flow<List<TrackEntity>>
}
