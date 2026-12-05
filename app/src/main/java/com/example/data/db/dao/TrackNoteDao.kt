package com.example.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.db.entity.TrackNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackNoteDao {
    @Query("SELECT * FROM track_notes WHERE trackId = :trackId LIMIT 1")
    fun observeNote(trackId: Long): Flow<TrackNoteEntity?>

    @Query("SELECT * FROM track_notes WHERE trackId = :trackId LIMIT 1")
    suspend fun getNote(trackId: Long): TrackNoteEntity?

    @Query("SELECT * FROM track_notes WHERE LENGTH(TRIM(note)) > 0 ORDER BY updatedAt DESC")
    fun observeAllJournalEntries(): Flow<List<TrackNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TrackNoteEntity)

    @Query("UPDATE track_notes SET note = '', moodTag = NULL, updatedAt = :timestamp WHERE trackId = :trackId")
    suspend fun clearPersonalNote(trackId: Long, timestamp: Long = System.currentTimeMillis())
}
