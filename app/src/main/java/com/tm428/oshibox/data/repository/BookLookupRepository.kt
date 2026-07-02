package com.tm428.oshibox.data.repository

import com.tm428.oshibox.data.remote.BookMetadata
import com.tm428.oshibox.data.remote.GoogleBooksApi
import com.tm428.oshibox.data.remote.OpenBdApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/** openBD → Google Books の順で書誌情報を引く */
class BookLookupRepository(
    private val openBd: OpenBdApi,
    private val googleBooks: GoogleBooksApi,
    private val httpClient: OkHttpClient,
) {

    /** 取得できなければ null（オフライン・両API未収録など） */
    suspend fun lookup(isbn: String): BookMetadata? = withContext(Dispatchers.IO) {
        val metadata = fromOpenBd(isbn) ?: fromGoogleBooks(isbn) ?: return@withContext null
        // openBDは書誌があっても書影が空のことが多い（KADOKAWA系など）→ NDL書影APIで補完
        if (metadata.coverUrl != null) metadata
        else metadata.copy(coverUrl = resolveNdlCover(isbn))
    }

    /** NDL書影API。書影が存在すればそのURLを返す（キー不要・UA+Refererが必須） */
    private fun resolveNdlCover(isbn: String): String? = try {
        val url = "$NDL_THUMBNAIL_BASE$isbn.jpg"
        httpClient.newCall(coverRequest(url)).execute().use { response ->
            val isImage = response.header("Content-Type")?.startsWith("image") == true
            if (response.isSuccessful && isImage) url else null
        }
    } catch (_: Exception) {
        null
    }

    private suspend fun fromOpenBd(isbn: String): BookMetadata? = try {
        val summary = openBd.get(isbn).firstOrNull()?.summary
        val title = summary?.title?.trim()?.takeIf { it.isNotEmpty() }
        if (title == null) null
        else BookMetadata(
            isbn = isbn,
            title = title,
            authors = parseOpenBdAuthors(summary.author),
            publisher = summary.publisher?.trim()?.takeIf { it.isNotEmpty() },
            coverUrl = summary.cover?.trim()?.takeIf { it.isNotEmpty() },
        )
    } catch (_: Exception) {
        null
    }

    private suspend fun fromGoogleBooks(isbn: String): BookMetadata? = try {
        val info = googleBooks.search("isbn:$isbn").items?.firstOrNull()?.volumeInfo
        val title = info?.title?.trim()?.takeIf { it.isNotEmpty() }
        if (title == null) null
        else BookMetadata(
            isbn = isbn,
            title = title,
            authors = info.authors.orEmpty().map { it.trim() }.filter { it.isNotEmpty() },
            publisher = info.publisher?.trim()?.takeIf { it.isNotEmpty() },
            coverUrl = info.imageLinks?.thumbnail
                ?.replaceFirst("http://", "https://"),
        )
    } catch (_: Exception) {
        null
    }

    /** 書影画像のダウンロード。失敗時 null */

    suspend fun downloadCover(url: String): ByteArray? = withContext(Dispatchers.IO) {
        try {
            httpClient.newCall(coverRequest(url)).execute().use { response ->
                if (response.isSuccessful) response.body.bytes() else null
            }
        } catch (_: Exception) {
            null
        }
    }

    /** NDLのCloudFrontはデフォルトUAをブロックするため、ブラウザ相当のヘッダを付ける */
    private fun coverRequest(url: String): Request {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", BROWSER_UA)
        if (url.startsWith(NDL_THUMBNAIL_BASE)) {
            builder.header("Referer", "https://ndlsearch.ndl.go.jp/")
        }
        return builder.build()
    }

    companion object {
        private const val NDL_THUMBNAIL_BASE = "https://ndlsearch.ndl.go.jp/thumbnail/"
        private const val BROWSER_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Safari/537.36"

        /**
         * openBD の author をタグ用の著者名リストへ。
         * 「羊,太郎／著 三嶋,くろね／イラスト」→ ["羊太郎", "三嶋くろね"]
         * （「姓,名／役割」形式。カンマ・読点は姓名の区切りなので除去する）
         */
        fun parseOpenBdAuthors(author: String?): List<String> =
            author.orEmpty()
                .split(' ', '　')
                .map {
                    it.substringBefore('／')
                        .replace(",", "")
                        .replace("，", "")
                        .replace("、", "")
                        .trim()
                }
                .filter { it.isNotEmpty() }
                .distinct()
    }
}
