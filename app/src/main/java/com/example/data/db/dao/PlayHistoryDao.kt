package com.example.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.db.entity.PlayHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayHistoryDao {
    @Query("SELECT * FROM play_history ORDER BY playedAt DESC LIMIT 50")
    fun getRecentHistory(): Flow<List<PlayHistoryEntity>>

    @Query("SELECT * FROM play_history ORDER BY playedAt DESC")
    fun getAllHistory(): Flow<List<PlayHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayHistory(history: PlayHistoryEntity): Long

    @Query(
        """
        UPDATE play_history
        SET listenedMs = listenedMs + :listenedMs,
            completed = CASE WHEN :completed = 1 THEN 1 ELSE completed END
        WHERE id = (
            SELECT id FROM play_history
            WHERE trackId = :trackId
            ORDER BY playedAt DESC
            LIMIT 1
        )
        """
    )
    suspend fun updateLatestSessionDuration(trackId: Long, listenedMs: Long, completed: Boolean)
}
