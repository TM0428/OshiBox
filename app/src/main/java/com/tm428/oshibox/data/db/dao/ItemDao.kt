package com.tm428.oshibox.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.tm428.oshibox.data.db.entity.ItemEntity
import com.tm428.oshibox.data.db.entity.ItemTagCrossRef
import com.tm428.oshibox.data.db.entity.ItemWithDetails
import com.tm428.oshibox.model.Category
import com.tm428.oshibox.model.ItemStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {

    /**
     * ホーム一覧のメインクエリ（所持/ウィッシュタブ共通）。
     * 検索語はタイトルとタグ名の部分一致（日本語対応のためFTSではなくLIKE）。
     */
    @Transaction
    @Query(
        """
        SELECT * FROM items WHERE status = :status
          AND (:category IS NULL OR category = :category)
          AND (:tagId IS NULL OR id IN (SELECT itemId FROM item_tags WHERE tagId = :tagId))
          AND (:query = '' OR title LIKE '%' || :query || '%'
               OR id IN (SELECT it.itemId FROM item_tags it
                         JOIN tags t ON t.id = it.tagId
                         WHERE t.name LIKE '%' || :query || '%'))
        ORDER BY createdAt DESC
        """
    )
    fun observeItems(
        query: String,
        category: Category?,
        tagId: Long?,
        status: ItemStatus,
    ): Flow<List<ItemWithDetails>>

    @Transaction
    @Query("SELECT * FROM items WHERE id = :id")
    fun observeItem(id: Long): Flow<ItemWithDetails?>

    @Transaction
    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun getItem(id: Long): ItemWithDetails?

    /** スキャン時の判定ホットパス。所持がウィッシュより優先（'OWNED' < 'WISH'） */
    @Transaction
    @Query("SELECT * FROM items WHERE isbn = :isbn ORDER BY status ASC, createdAt ASC LIMIT 1")
    suspend fun findByIsbn(isbn: String): ItemWithDetails?

    /** エクスポート用: 全アイテム（WISH含む） */
    @Transaction
    @Query("SELECT * FROM items ORDER BY id")
    suspend fun getAllWithDetails(): List<ItemWithDetails>

    @Insert
    suspend fun insert(item: ItemEntity): Long

    @Update
    suspend fun update(item: ItemEntity)

    @Query("DELETE FROM items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Insert
    suspend fun insertTagRefs(refs: List<ItemTagCrossRef>)

    @Query("DELETE FROM item_tags WHERE itemId = :itemId")
    suspend fun deleteTagRefs(itemId: Long)
}
