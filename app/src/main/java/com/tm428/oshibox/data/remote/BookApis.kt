package com.tm428.oshibox.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

/** https://api.openbd.jp/v1/get?isbn=... 未知ISBNは [null] が返る */
interface OpenBdApi {
    @GET("v1/get")
    suspend fun get(@Query("isbn") isbn: String): List<OpenBdRecord?>
}

@Serializable
data class OpenBdRecord(val summary: OpenBdSummary? = null)

@Serializable
data class OpenBdSummary(
    val isbn: String? = null,
    val title: String? = null,
    val publisher: String? = null,
    /** 「著者名／著 著者名2／イラスト」形式 */
    val author: String? = null,
    val cover: String? = null,
)

/** https://www.googleapis.com/books/v1/volumes?q=isbn:... （キー不要） */
interface GoogleBooksApi {
    @GET("books/v1/volumes")
    suspend fun search(@Query("q") query: String): GoogleBooksResponse
}

@Serializable
data class GoogleBooksResponse(val items: List<GoogleBooksVolume>? = null)

@Serializable
data class GoogleBooksVolume(val volumeInfo: GoogleBooksVolumeInfo? = null)

@Serializable
data class GoogleBooksVolumeInfo(
    val title: String? = null,
    val authors: List<String>? = null,
    val publisher: String? = null,
    val imageLinks: GoogleBooksImageLinks? = null,
)

@Serializable
data class GoogleBooksImageLinks(val thumbnail: String? = null)

/** 書誌検索の結果をアプリで使う形にしたもの */
data class BookMetadata(
    val isbn: String,
    val title: String,
    val authors: List<String>,
    val publisher: String?,
    val coverUrl: String?,
)
