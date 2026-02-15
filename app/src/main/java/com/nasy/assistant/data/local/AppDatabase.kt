package com.nasy.assistant.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.nasy.assistant.data.local.dao.*
import com.nasy.assistant.data.local.entity.*

@Database(
    entities = [
        FavoriteEntity::class,
        PlaylistEntity::class,
        PlaylistSongEntity::class,
        BookmarkEntity::class,
        ReadingPositionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun favoritesDao(): FavoritesDao
    abstract fun playlistsDao(): PlaylistsDao
    abstract fun bookmarksDao(): BookmarksDao
    abstract fun readingPositionDao(): ReadingPositionDao
}
