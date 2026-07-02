package com.tm428.oshibox.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.tm428.oshibox.model.TagType

@Entity(
    tableName = "tags",
    indices = [Index(value = ["name", "type"], unique = true)],
)
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: TagType,
)
