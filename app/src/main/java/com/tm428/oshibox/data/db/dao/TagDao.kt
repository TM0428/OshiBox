package com.tm428.oshibox.data.db.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.tm428.oshibox.data.db.entity.TagEntity
import com.tm428.oshibox.model.TagType
import kotlinx.coroutines.flow.Flow

data class TagWithUsage(
    @Embedded val tag: TagEntity,
    val usageCount: Int,
)

@Dao
interface TagDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(tag: TagEntity): Long

    @Query("SELECT * FROM tags WHERE name = :name AND type = :type")
    suspend fun find(name: String, type: TagType): TagEntity?

    /** get-or-create: 既存なら既存ID、なければ挿入して新ID */
    suspend fun getOrCreate(name: String, type: TagType): Long {
        val inserted = insertIgnore(TagEntity(name = name, type = type))
        if (inserted != -1L) return inserted
        return checkNotNull(find(name, type)) { "tag not found after insert: $name/$type" }.id
    }

    /** タグ入力のオートコンプリート */
    @Query(
        """
        SELECT * FROM tags WHERE type = :type AND name LIKE '%' || :query || '%'
        ORDER BY name LIMIT 10
        """
    )
    suspend fun suggest(type: TagType, query: String): List<TagEntity>

    /** 入力前の候補表示用: 使用数の多い順 */
    @Query(
        """
        SELECT t.* FROM tags t
        JOIN item_tags it ON it.tagId = t.id
        WHERE t.type = :type
        GROUP BY t.id
        ORDER BY COUNT(it.itemId) DESC, t.name
        LIMIT 10
        """
    )
    suspend fun topUsed(type: TagType): List<TagEntity>

    /** フィルタシート用: 使用数付きタグ一覧 */
    @Query(
        """
        SELECT t.*, COUNT(it.itemId) AS usageCount FROM tags t
        JOIN item_tags it ON it.tagId = t.id
        WHERE t.type = :type
        GROUP BY t.id
        ORDER BY usageCount DESC, t.name
        """
    )
    fun observeTagsWithUsage(type: TagType): Flow<List<TagWithUsage>>

    /** どのアイテムからも参照されなくなったタグを掃除 */
    @Query("DELETE FROM tags WHERE id NOT IN (SELECT DISTINCT tagId FROM item_tags)")
    suspend fun deleteOrphans()
}
