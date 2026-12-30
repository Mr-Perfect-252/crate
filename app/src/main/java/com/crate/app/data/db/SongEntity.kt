package com.crate.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uri: String,
    val originalName: String,
    val alias: String? = null,
    val isFavourite: Boolean = false,
    val fileSize: Long = 0L,
    val durationMs: Long = 0L,
    val addedAt: Long = System.currentTimeMillis(),
    val lastPlayedAt: Long = 0L,
    val isAvailable: Boolean = true
) {
    val displayName: String
        get() = alias?.takeIf { it.isNotBlank() } ?: originalName
}
