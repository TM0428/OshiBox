package com.tm428.oshibox.data.db.entity

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

data class ItemWithDetails(
    @Embedded val item: ItemEntity,
    @Relation(parentColumn = "id", entityColumn = "itemId")
    val photos: List<PhotoEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = ItemTagCrossRef::class,
            parentColumn = "itemId",
            entityColumn = "tagId",
        ),
    )
    val tags: List<TagEntity>,
) {
    /** sortOrder順の写真。先頭がサムネイル */
    val sortedPhotos: List<PhotoEntity>
        get() = photos.sortedBy { it.sortOrder }

    val thumbnail: PhotoEntity?
        get() = sortedPhotos.firstOrNull()
}
