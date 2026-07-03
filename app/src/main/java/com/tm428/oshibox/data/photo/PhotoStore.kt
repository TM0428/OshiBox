package com.tm428.oshibox.data.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.util.UUID
import kotlin.math.roundToInt

/**
 * 写真をアプリ内部ストレージ（filesDir/images/）へ圧縮保存する。
 * ImageDecoder がEXIF回転を自動適用するため回転補正は不要。
 */
class PhotoStore(context: Context) {

    private val appContext = context.applicationContext
    private val dir = File(appContext.filesDir, "images")

    /** ギャラリー・カメラのUriから取り込み、保存したファイル名を返す */
    suspend fun import(source: Uri): String = withContext(Dispatchers.IO) {
        val decoderSource = ImageDecoder.createSource(appContext.contentResolver, source)
        save(decodeScaled(decoderSource))
    }

    /** ダウンロードした画像バイト列（書影など）から取り込む */
    suspend fun importBytes(bytes: ByteArray): String = withContext(Dispatchers.IO) {
        val decoderSource = ImageDecoder.createSource(ByteBuffer.wrap(bytes))
        save(decodeScaled(decoderSource))
    }

    private fun decodeScaled(source: ImageDecoder.Source): Bitmap =
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val maxDim = maxOf(info.size.width, info.size.height)
            if (maxDim > MAX_LONG_EDGE) {
                val scale = MAX_LONG_EDGE.toFloat() / maxDim
                decoder.setTargetSize(
                    (info.size.width * scale).roundToInt().coerceAtLeast(1),
                    (info.size.height * scale).roundToInt().coerceAtLeast(1),
                )
            }
        }

    private fun save(bitmap: Bitmap): String {
        dir.mkdirs()
        val fileName = "${UUID.randomUUID()}.jpg"
        File(dir, fileName).outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        }
        bitmap.recycle()
        return fileName
    }

    fun fileFor(fileName: String): File = File(dir, fileName)

    /** バックアップ復元用: 既存JPEGを再圧縮せずそのまま取り込む */
    suspend fun adopt(source: File): String = withContext(Dispatchers.IO) {
        dir.mkdirs()
        val fileName = "${UUID.randomUUID()}.jpg"
        source.copyTo(File(dir, fileName))
        fileName
    }

    suspend fun delete(fileName: String) {
        withContext(Dispatchers.IO) {
            File(dir, fileName).delete()
        }
    }

    private companion object {
        const val MAX_LONG_EDGE = 1280
        const val JPEG_QUALITY = 85
    }
}
