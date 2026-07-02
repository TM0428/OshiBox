package com.tm428.oshibox.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.tm428.oshibox.data.db.dao.ItemDao
import com.tm428.oshibox.data.db.dao.PhotoDao
import com.tm428.oshibox.data.db.dao.TagDao
import com.tm428.oshibox.data.db.entity.ItemEntity
import com.tm428.oshibox.data.db.entity.ItemTagCrossRef
import com.tm428.oshibox.data.db.entity.PhotoEntity
import com.tm428.oshibox.data.db.entity.TagEntity

@Database(
    entities = [
        ItemEntity::class,
        TagEntity::class,
        ItemTagCrossRef::class,
        PhotoEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun itemDao(): ItemDao
    abstract fun tagDao(): TagDao
    abstract fun photoDao(): PhotoDao
}
