package com.tm428.oshibox.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.tm428.oshibox.data.db.entity.PhotoEntity

@Dao
interface PhotoDao {

    @Insert
    suspend fun insertAll(photos: List<PhotoEntity>)

    @Query("SELECT * FROM photos WHERE itemId = :itemId ORDER BY sortOrder")
    suspend fun getByItem(itemId: Long): List<PhotoEntity>

    @Query("DELETE FROM photos WHERE itemId = :itemId")
    suspend fun deleteByItem(itemId: Long)
}
