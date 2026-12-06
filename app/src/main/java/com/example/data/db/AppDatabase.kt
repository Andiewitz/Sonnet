package com.example.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.db.dao.PlayHistoryDao
import com.example.data.db.dao.PlaylistDao
import com.example.data.db.dao.TrackDao
import com.example.data.db.dao.TrackNoteDao
import com.example.data.db.entity.PlayHistoryEntity
import com.example.data.db.entity.PlaylistEntity
import com.example.data.db.entity.PlaylistTrackCrossRef
import com.example.data.db.entity.TrackEntity
import com.example.data.db.entity.TrackNoteEntity

@Database(
    entities = [
        TrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        PlayHistoryEntity::class,
        TrackNoteEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun playHistoryDao(): PlayHistoryDao
    abstract fun trackNoteDao(): TrackNoteDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE play_history ADD COLUMN listenedMs INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE play_history ADD COLUMN completed INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `track_notes` (
                        `trackId` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `moodTag` TEXT,
                        `updatedAt` INTEGER NOT NULL,
                        `aiLinerNotes` TEXT,
                        `aiSuggestedPreset` TEXT,
                        `aiUpdatedAt` INTEGER,
                        PRIMARY KEY(`trackId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_playlist_track_trackId` ON `playlist_track` (`trackId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_play_history_trackId_playedAt` ON `play_history` (`trackId`, `playedAt`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_play_history_playedAt` ON `play_history` (`playedAt`)"
                )
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE playlists ADD COLUMN description TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE playlists ADD COLUMN customCoverUri TEXT"
                )
            }
        }
    }
}
