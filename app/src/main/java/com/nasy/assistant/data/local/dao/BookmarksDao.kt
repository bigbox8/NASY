package com.nasy.assistant.data.local.dao

import androidx.room.*
import com.nasy.assistant.data.local.entity.BookmarkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarksDao {
    @Query("SELECT * FROM bookmarks WHERE filePath = :filePath ORDER BY page")
    fun getBookmarks(filePath: String): Flow<List<BookmarkEntity>>

    @Insert
    suspend fun insert(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun delete(id: Long)
}
