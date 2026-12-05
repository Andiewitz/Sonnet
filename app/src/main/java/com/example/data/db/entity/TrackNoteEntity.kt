package com.example.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "track_notes")
data class TrackNoteEntity(
    @PrimaryKey val trackId: Long,
    val note: String = "",
    val moodTag: String? = null,
    val updatedAt: Long = 0L,
    val aiLinerNotes: String? = null,
    val aiSuggestedPreset: String? = null,
    val aiUpdatedAt: Long? = null
)
