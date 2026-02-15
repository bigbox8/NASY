package com.nasy.assistant.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val path: String,
    val title: String,
    val artist: String? = null,
    val album: String? = null,
    val duration: Int? = null,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlist_songs", primaryKeys = ["playlistId", "path"])
data class PlaylistSongEntity(
    val playlistId: Long,
    val path: String,
    val title: String,
    val artist: String? = null,
    val album: String? = null,
    val duration: Int? = null,
    val position: Int = 0
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val filePath: String,
    val page: Int = 0,
    val label: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reading_positions")
data class ReadingPositionEntity(
    @PrimaryKey val filePath: String,
    val page: Int = 0,
    val progress: Float = 0f,
    val updatedAt: Long = System.currentTimeMillis()
)
