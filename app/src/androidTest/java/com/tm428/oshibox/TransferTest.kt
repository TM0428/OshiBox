package com.tm428.oshibox

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tm428.oshibox.data.db.AppDatabase
import com.tm428.oshibox.data.photo.PhotoStore
import com.tm428.oshibox.data.repository.ItemRepository
import com.tm428.oshibox.data.transfer.TransferRepository
import com.tm428.oshibox.model.Category
import com.tm428.oshibox.model.ItemDraft
import com.tm428.oshibox.model.PhotoRef
import com.tm428.oshibox.model.TagType
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlinx.serialization.json.Json

@RunWith(AndroidJUnit4::class)
class TransferTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var photoStore: PhotoStore
    private lateinit var itemRepo: ItemRepository
    private lateinit var transferRepo: TransferRepository
    private lateinit var workDir: File

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        photoStore = PhotoStore(context)
        itemRepo = ItemRepository(db, photoStore)
        transferRepo = TransferRepository(context, db, photoStore, Json { ignoreUnknownKeys = true })
        workDir = File(context.cacheDir, "transfer_test").apply {
            deleteRecursively()
            mkdirs()
        }
    }

    @After
    fun teardown() {
        db.close()
        workDir.deleteRecursively()
    }

    private suspend fun seedItem(): Long {
        // 疑似写真ファイルを作成
        val photoFile = photoStore.fileFor("transfer_seed.jpg")
        photoFile.parentFile?.mkdirs()
        photoFile.writeBytes(ByteArray(128) { it.toByte() })
        return itemRepo.saveItem(
            ItemDraft(
                title = "移行テスト, \"引用\"入り",
                category = Category.BOOK,
                isbn = "9784040727257",
                purchaseDate = LocalDate.of(2026, 7, 3),
                price = 748,
                eventOrShop = "C105",
                memo = "メモ\n2行目",
                tags = mapOf(
                    TagType.OSHI to listOf("キャラX"),
                    TagType.CIRCLE to listOf("羊太郎"),
                ),
                photos = listOf(PhotoRef.Existing("transfer_seed.jpg")),
            )
        )
    }

    @Test
    fun csvExport_containsHeaderAndEscapedRow() = runTest {
        seedItem()
        val csvFile = File(workDir, "out.csv")
        val count = transferRepo.exportCsv(Uri.fromFile(csvFile))

        assertEquals(1, count)
        val text = csvFile.readText(Charsets.UTF_8)
        assertTrue(text.contains("タイトル,カテゴリ"))
        assertTrue(text.contains("\"移行テスト, \"\"引用\"\"入り\""))
        assertTrue(text.contains("9784040727257"))
        assertTrue(text.contains("キャラX"))
        assertTrue(text.contains("羊太郎"))
    }

    @Test
    fun zipExportImport_roundTrips() = runTest {
        seedItem()
        val zipFile = File(workDir, "backup.zip")
        val exported = transferRepo.exportZip(Uri.fromFile(zipFile))
        assertEquals(1, exported)
        assertTrue(zipFile.length() > 0)

        val imported = transferRepo.importZip(Uri.fromFile(zipFile))
        assertEquals(1, imported)

        // 元1件 + 復元1件
        val all = db.itemDao().getAllWithDetails()
        assertEquals(2, all.size)
        val restored = all.maxBy { it.item.id }
        assertEquals("移行テスト, \"引用\"入り", restored.item.title)
        assertEquals("9784040727257", restored.item.isbn)
        assertEquals(748, restored.item.price)
        assertEquals(2, restored.tags.size)
        assertEquals(1, restored.photos.size)
        // 写真ファイルの実体もコピーされている（元と別ファイル名）
        val restoredPhoto = restored.photos.first()
        assertTrue(restoredPhoto.fileName != "transfer_seed.jpg")
        assertTrue(photoStore.fileFor(restoredPhoto.fileName).exists())
        assertEquals(128L, photoStore.fileFor(restoredPhoto.fileName).length())
    }
}
