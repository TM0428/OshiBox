package com.tm428.oshibox.data.transfer

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.tm428.oshibox.data.db.AppDatabase
import com.tm428.oshibox.data.db.entity.ItemEntity
import com.tm428.oshibox.data.db.entity.ItemTagCrossRef
import com.tm428.oshibox.data.db.entity.ItemWithDetails
import com.tm428.oshibox.data.db.entity.PhotoEntity
import com.tm428.oshibox.data.photo.PhotoStore
import com.tm428.oshibox.model.Category
import com.tm428.oshibox.model.GoodsType
import com.tm428.oshibox.model.ItemStatus
import com.tm428.oshibox.model.TagType
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * CSVエクスポート / ZIPバックアップ / ZIP復元。
 * 出力先・入力元はSAF（ACTION_CREATE_DOCUMENT / OPEN_DOCUMENT）のUri。
 */
class TransferRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val photoStore: PhotoStore,
    private val json: Json,
) {

    // ---------- CSV ----------

    /** @return エクスポートした件数 */
    suspend fun exportCsv(uri: Uri): Int = withContext(Dispatchers.IO) {
        val items = db.itemDao().getAllWithDetails()
        val resolver = context.contentResolver
        val out = resolver.openOutputStream(uri, "wt") ?: error("出力先を開けません")
        out.use { stream ->
            // Excelで日本語が文字化けしないようUTF-8 BOMを付ける
            stream.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            val writer = stream.bufferedWriter(Charsets.UTF_8)
            writer.write(csvHeader())
            writer.write("\r\n")
            items.forEach { item ->
                writer.write(csvRow(item))
                writer.write("\r\n")
            }
            writer.flush()
        }
        items.size
    }

    private fun csvHeader(): String = listOf(
        "タイトル", "カテゴリ", "グッズ種別", "ISBN", "購入日", "価格",
        "イベント・店舗", "推し", "作品", "サークル・作者", "メモ", "写真枚数", "状態", "登録日",
    ).joinToString(",") { escapeCsv(it) }

    private fun csvRow(item: ItemWithDetails): String {
        val e = item.item
        fun tagNames(type: TagType) =
            item.tags.filter { it.type == type }.joinToString("; ") { it.name }
        return listOf(
            e.title,
            context.getString(e.category.labelRes),
            e.goodsType?.let { context.getString(it.labelRes) }.orEmpty(),
            e.isbn.orEmpty(),
            e.purchaseDate?.let { LocalDate.ofEpochDay(it).format(DATE_FORMAT) }.orEmpty(),
            e.price?.toString().orEmpty(),
            e.eventOrShop.orEmpty(),
            tagNames(TagType.OSHI),
            tagNames(TagType.SERIES),
            tagNames(TagType.CIRCLE),
            e.memo.orEmpty(),
            item.photos.size.toString(),
            if (e.status == ItemStatus.WISH) "ウィッシュ" else "所持",
            Instant.ofEpochMilli(e.createdAt).atZone(ZoneId.systemDefault())
                .toLocalDate().format(DATE_FORMAT),
        ).joinToString(",") { escapeCsv(it) }
    }

    // ---------- ZIPバックアップ ----------

    /** @return バックアップした件数 */
    suspend fun exportZip(uri: Uri): Int = withContext(Dispatchers.IO) {
        val items = db.itemDao().getAllWithDetails()
        val backup = BackupData(
            version = BackupData.CURRENT_VERSION,
            exportedAtEpochMillis = System.currentTimeMillis(),
            items = items.map { it.toBackupItem() },
        )
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("出力先を開けません")
        ZipOutputStream(BufferedOutputStream(out)).use { zip ->
            zip.putNextEntry(ZipEntry("backup.json"))
            zip.write(json.encodeToString(BackupData.serializer(), backup).toByteArray())
            zip.closeEntry()
            items.asSequence().flatMap { it.photos }.forEach { photo ->
                val file = photoStore.fileFor(photo.fileName)
                if (file.exists()) {
                    zip.putNextEntry(ZipEntry("images/${photo.fileName}"))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        }
        items.size
    }

    private fun ItemWithDetails.toBackupItem() = BackupItem(
        title = item.title,
        category = item.category.name,
        goodsType = item.goodsType?.name,
        isbn = item.isbn,
        purchaseDate = item.purchaseDate,
        price = item.price,
        eventOrShop = item.eventOrShop,
        memo = item.memo,
        status = item.status.name,
        createdAt = item.createdAt,
        updatedAt = item.updatedAt,
        tags = tags.map { BackupTag(type = it.type.name, name = it.name) },
        photos = sortedPhotos.mapIndexed { index, p ->
            BackupPhoto(fileName = p.fileName, sortOrder = index)
        },
    )

    // ---------- ZIP復元 ----------

    /**
     * バックアップZIPを読み込み、現在のデータに追加する。
     * @return 復元した件数
     */
    suspend fun importZip(uri: Uri): Int = withContext(Dispatchers.IO) {
        val tempDir = File(context.cacheDir, "import").apply {
            deleteRecursively()
            mkdirs()
        }
        try {
            var backupJson: String? = null
            val input = context.contentResolver.openInputStream(uri) ?: error("ファイルを開けません")
            ZipInputStream(BufferedInputStream(input)).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    when {
                        entry.name == "backup.json" ->
                            backupJson = zip.readBytes().decodeToString()

                        entry.name.startsWith("images/") && !entry.isDirectory -> {
                            val name = entry.name.removePrefix("images/")
                            // Zip Slip対策: サブディレクトリや相対パスは受け付けない
                            if (name.isNotEmpty() && !name.contains('/') && !name.contains('\\')) {
                                File(tempDir, name).outputStream().use { zip.copyTo(it) }
                            }
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
            val backup = json.decodeFromString(
                BackupData.serializer(),
                backupJson ?: error("backup.json がありません"),
            )
            require(backup.version <= BackupData.CURRENT_VERSION) {
                "新しいバージョンのバックアップです（v${backup.version}）"
            }

            // 写真を先に取り込む（旧ファイル名 → 新ファイル名）
            val nameMap = tempDir.listFiles().orEmpty().associate { file ->
                file.name to photoStore.adopt(file)
            }

            val itemDao = db.itemDao()
            val tagDao = db.tagDao()
            val photoDao = db.photoDao()
            var count = 0
            db.withTransaction {
                backup.items.forEach { backupItem ->
                    val entity = backupItem.toEntity() ?: return@forEach // 不明カテゴリはスキップ
                    val itemId = itemDao.insert(entity)

                    val tagIds = backupItem.tags
                        .mapNotNull { tag ->
                            val type = runCatching { TagType.valueOf(tag.type) }.getOrNull()
                                ?: return@mapNotNull null
                            tagDao.getOrCreate(tag.name, type)
                        }
                        .distinct()
                    if (tagIds.isNotEmpty()) {
                        itemDao.insertTagRefs(tagIds.map { ItemTagCrossRef(itemId, it) })
                    }

                    val photos = backupItem.photos
                        .sortedBy { it.sortOrder }
                        .mapNotNull { nameMap[it.fileName] }
                        .mapIndexed { index, fileName ->
                            PhotoEntity(itemId = itemId, fileName = fileName, sortOrder = index)
                        }
                    if (photos.isNotEmpty()) photoDao.insertAll(photos)
                    count++
                }
            }
            count
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private fun BackupItem.toEntity(): ItemEntity? {
        val categoryEnum = runCatching { Category.valueOf(category) }.getOrNull() ?: return null
        return ItemEntity(
            title = title,
            category = categoryEnum,
            goodsType = goodsType?.let { runCatching { GoodsType.valueOf(it) }.getOrNull() },
            isbn = isbn,
            purchaseDate = purchaseDate,
            price = price,
            eventOrShop = eventOrShop,
            memo = memo,
            status = runCatching { ItemStatus.valueOf(status) }.getOrDefault(ItemStatus.OWNED),
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }

    companion object {
        private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

        /** RFC 4180準拠のエスケープ。カンマ・引用符・改行を含む場合は引用符で囲む */
        fun escapeCsv(value: String): String =
            if (value.any { it == ',' || it == '"' || it == '\r' || it == '\n' }) {
                "\"${value.replace("\"", "\"\"")}\""
            } else {
                value
            }
    }
}
