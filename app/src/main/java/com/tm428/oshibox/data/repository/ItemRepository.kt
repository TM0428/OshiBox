package com.tm428.oshibox.data.repository

import androidx.room.withTransaction
import com.tm428.oshibox.data.db.AppDatabase
import com.tm428.oshibox.data.db.entity.ItemEntity
import com.tm428.oshibox.data.db.entity.ItemTagCrossRef
import com.tm428.oshibox.data.db.entity.ItemWithDetails
import com.tm428.oshibox.data.db.entity.PhotoEntity
import com.tm428.oshibox.data.photo.PhotoStore
import com.tm428.oshibox.model.Category
import com.tm428.oshibox.model.ItemDraft
import com.tm428.oshibox.model.ItemStatus
import com.tm428.oshibox.model.PhotoRef
import kotlinx.coroutines.flow.Flow

class ItemRepository(
    private val db: AppDatabase,
    private val photoStore: PhotoStore,
) {
    private val itemDao = db.itemDao()
    private val tagDao = db.tagDao()
    private val photoDao = db.photoDao()

    fun observeItems(
        query: String,
        category: Category?,
        tagId: Long?,
        status: ItemStatus,
    ): Flow<List<ItemWithDetails>> =
        itemDao.observeItems(query.trim(), category, tagId, status)

    fun observeItem(id: Long): Flow<ItemWithDetails?> = itemDao.observeItem(id)

    suspend fun getItem(id: Long): ItemWithDetails? = itemDao.getItem(id)

    suspend fun findByIsbn(isbn: String): ItemWithDetails? = itemDao.findByIsbn(isbn)

    /** ウィッシュ→所持へ変更（購入時） */
    suspend fun markOwned(id: Long) {
        val item = itemDao.getItem(id)?.item ?: return
        if (item.status == ItemStatus.OWNED) return
        itemDao.update(
            item.copy(status = ItemStatus.OWNED, updatedAt = System.currentTimeMillis())
        )
    }

    /**
     * item・タグ・写真をまとめて保存する。
     * 新規写真のファイル取り込みはトランザクション外で先に行い、
     * 参照されなくなったファイルはコミット成功後に削除する。
     */
    suspend fun saveItem(draft: ItemDraft): Long {
        val resolvedFileNames = draft.photos.map { ref ->
            when (ref) {
                is PhotoRef.Existing -> ref.fileName
                is PhotoRef.New -> photoStore.import(ref.uri)
            }
        }
        val now = System.currentTimeMillis()
        var removedFiles: List<String> = emptyList()

        val itemId = db.withTransaction {
            val id = if (draft.id == 0L) {
                itemDao.insert(draft.toEntity(createdAt = now, updatedAt = now))
            } else {
                val existing = checkNotNull(itemDao.getItem(draft.id)) {
                    "item not found: ${draft.id}"
                }
                itemDao.update(
                    draft.toEntity(createdAt = existing.item.createdAt, updatedAt = now)
                )
                draft.id
            }

            itemDao.deleteTagRefs(id)
            val tagIds = draft.tags
                .flatMap { (type, names) ->
                    names.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                        .map { name -> tagDao.getOrCreate(name, type) }
                }
                .distinct()
            if (tagIds.isNotEmpty()) {
                itemDao.insertTagRefs(tagIds.map { ItemTagCrossRef(itemId = id, tagId = it) })
            }
            tagDao.deleteOrphans()

            val keep = resolvedFileNames.toSet()
            removedFiles = photoDao.getByItem(id).map { it.fileName }.filter { it !in keep }
            photoDao.deleteByItem(id)
            if (resolvedFileNames.isNotEmpty()) {
                photoDao.insertAll(
                    resolvedFileNames.mapIndexed { index, fileName ->
                        PhotoEntity(itemId = id, fileName = fileName, sortOrder = index)
                    }
                )
            }
            id
        }

        removedFiles.forEach { photoStore.delete(it) }
        return itemId
    }

    suspend fun deleteItem(id: Long) {
        val photos = photoDao.getByItem(id)
        db.withTransaction {
            itemDao.deleteById(id) // item_tags / photos はCASCADEで消える
            tagDao.deleteOrphans()
        }
        photos.forEach { photoStore.delete(it.fileName) }
    }

    private fun ItemDraft.toEntity(createdAt: Long, updatedAt: Long) = ItemEntity(
        id = id,
        title = title.trim(),
        category = category,
        goodsType = goodsType.takeIf { category == Category.GOODS },
        isbn = isbn?.filter(Char::isDigit)?.takeIf { it.isNotEmpty() },
        purchaseDate = purchaseDate?.toEpochDay(),
        price = price,
        eventOrShop = eventOrShop?.trim()?.takeIf { it.isNotEmpty() },
        memo = memo?.trim()?.takeIf { it.isNotEmpty() },
        status = status,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}
