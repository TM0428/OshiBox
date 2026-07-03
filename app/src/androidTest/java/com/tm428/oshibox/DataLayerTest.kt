package com.tm428.oshibox

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tm428.oshibox.data.db.AppDatabase
import com.tm428.oshibox.data.photo.PhotoStore
import com.tm428.oshibox.data.repository.ItemRepository
import com.tm428.oshibox.model.Category
import com.tm428.oshibox.model.ItemDraft
import com.tm428.oshibox.model.ItemStatus
import com.tm428.oshibox.model.PhotoRef
import com.tm428.oshibox.model.TagType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DataLayerTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: ItemRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repo = ItemRepository(db, PhotoStore(context))
    }

    @After
    fun teardown() {
        db.close()
    }

    private fun draft(
        title: String,
        category: Category = Category.DOUJINSHI,
        isbn: String? = null,
        tags: Map<TagType, List<String>> = emptyMap(),
        photos: List<PhotoRef> = emptyList(),
    ) = ItemDraft(
        title = title,
        category = category,
        isbn = isbn,
        tags = tags,
        photos = photos,
    )

    @Test
    fun saveItem_withTagsAndPhotos_roundTrips() = runTest {
        val id = repo.saveItem(
            draft(
                title = "テスト本",
                tags = mapOf(
                    TagType.OSHI to listOf("キャラA"),
                    TagType.CIRCLE to listOf("サークルX", "サークルY"),
                ),
                photos = listOf(PhotoRef.Existing("p1.jpg"), PhotoRef.Existing("p2.jpg")),
            )
        )

        val loaded = repo.getItem(id)
        assertNotNull(loaded)
        assertEquals("テスト本", loaded!!.item.title)
        assertEquals(3, loaded.tags.size)
        assertEquals(listOf("p1.jpg", "p2.jpg"), loaded.sortedPhotos.map { it.fileName })
    }

    @Test
    fun updateItem_replacesTags_andCleansOrphans() = runTest {
        val id = repo.saveItem(
            draft("本", tags = mapOf(TagType.OSHI to listOf("キャラA")))
        )
        val original = repo.getItem(id)!!

        repo.saveItem(
            ItemDraft(
                id = id,
                title = "本",
                category = original.item.category,
                tags = mapOf(TagType.OSHI to listOf("キャラB")),
            )
        )

        val updated = repo.getItem(id)!!
        assertEquals(listOf("キャラB"), updated.tags.map { it.name })
        // 孤児になった「キャラA」タグは削除される
        assertNull(db.tagDao().find("キャラA", TagType.OSHI))
        assertEquals(original.item.createdAt, updated.item.createdAt)
    }

    @Test
    fun observeItems_searchesTitleAndTagSubstring() = runTest {
        repo.saveItem(draft("推しのアクスタ", category = Category.GOODS))
        repo.saveItem(
            draft("何かの本", tags = mapOf(TagType.SERIES to listOf("すごい作品")))
        )
        repo.saveItem(draft("無関係"))

        // タイトル部分一致
        val byTitle = repo.observeItems("アクスタ", null, null, ItemStatus.OWNED).first()
        assertEquals(listOf("推しのアクスタ"), byTitle.map { it.item.title })

        // タグ名部分一致
        val byTag = repo.observeItems("すごい", null, null, ItemStatus.OWNED).first()
        assertEquals(listOf("何かの本"), byTag.map { it.item.title })

        // カテゴリフィルタ
        val goods = repo.observeItems("", Category.GOODS, null, ItemStatus.OWNED).first()
        assertEquals(listOf("推しのアクスタ"), goods.map { it.item.title })

        // 全件
        assertEquals(3, repo.observeItems("", null, null, ItemStatus.OWNED).first().size)
    }

    @Test
    fun findByIsbn_normalizesAndFinds() = runTest {
        repo.saveItem(draft("ISBN本", category = Category.BOOK, isbn = "978-4-06-519981-0"))

        // ハイフン除去された数字のみで保存されている
        val found = repo.findByIsbn("9784065199810")
        assertNotNull(found)
        assertEquals("ISBN本", found!!.item.title)

        assertNull(repo.findByIsbn("9999999999999"))
    }

    @Test
    fun wishlist_separatedFromOwned_andMarkOwnedMoves() = runTest {
        repo.saveItem(draft("所持本"))
        val wishId = repo.saveItem(
            ItemDraft(
                title = "欲しい本",
                category = Category.BOOK,
                isbn = "9784040727257",
                status = ItemStatus.WISH,
            )
        )

        // タブごとに分離されている
        assertEquals(
            listOf("所持本"),
            repo.observeItems("", null, null, ItemStatus.OWNED).first().map { it.item.title },
        )
        assertEquals(
            listOf("欲しい本"),
            repo.observeItems("", null, null, ItemStatus.WISH).first().map { it.item.title },
        )

        // スキャン判定はウィッシュも見つける
        val found = repo.findByIsbn("9784040727257")
        assertEquals(ItemStatus.WISH, found!!.item.status)

        // 所持に変更
        repo.markOwned(wishId)
        assertEquals(ItemStatus.OWNED, repo.getItem(wishId)!!.item.status)
        assertTrue(repo.observeItems("", null, null, ItemStatus.WISH).first().isEmpty())
    }

    @Test
    fun findByIsbn_prefersOwnedOverWish() = runTest {
        repo.saveItem(
            ItemDraft(title = "W", category = Category.BOOK, isbn = "9784040727257", status = ItemStatus.WISH)
        )
        repo.saveItem(draft("O", category = Category.BOOK, isbn = "9784040727257"))

        assertEquals(ItemStatus.OWNED, repo.findByIsbn("9784040727257")!!.item.status)
    }

    @Test
    fun deleteItem_cascadesRefsAndCleansTags() = runTest {
        val id = repo.saveItem(
            draft(
                "消す本",
                tags = mapOf(TagType.OSHI to listOf("キャラC")),
                photos = listOf(PhotoRef.Existing("x.jpg")),
            )
        )

        repo.deleteItem(id)

        assertNull(repo.getItem(id))
        assertTrue(db.photoDao().getByItem(id).isEmpty())
        assertNull(db.tagDao().find("キャラC", TagType.OSHI))
        assertTrue(repo.observeItems("", null, null, ItemStatus.OWNED).first().isEmpty())
    }
}
