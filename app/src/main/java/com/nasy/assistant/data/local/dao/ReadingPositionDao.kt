package com.nasy.assistant.data.local.dao

import androidx.room.*
import com.nasy.assistant.data.local.entity.ReadingPositionEntity

@Dao
interface ReadingPositionDao {
    @Query("SELECT * FROM reading_positions WHERE filePath = :filePath")
    suspend fun get(filePath: String): ReadingPositionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(position: ReadingPositionEntity)
}
