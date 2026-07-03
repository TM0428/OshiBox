package com.tm428.oshibox.data.transfer

import kotlinx.serialization.Serializable

/** ZIPバックアップ内 backup.json のルート */
@Serializable
data class BackupData(
    val version: Int,
    val exportedAtEpochMillis: Long,
    val items: List<BackupItem>,
) {
    companion object {
        const val CURRENT_VERSION = 1
    }
}

@Serializable
data class BackupItem(
    val title: String,
    /** enum名。将来の互換性のため文字列で保存 */
    val category: String,
    val goodsType: String? = null,
    val isbn: String? = null,
    val purchaseDate: Long? = null,
    val price: Int? = null,
    val eventOrShop: String? = null,
    val memo: String? = null,
    val status: String = "OWNED",
    val createdAt: Long,
    val updatedAt: Long,
    val tags: List<BackupTag> = emptyList(),
    val photos: List<BackupPhoto> = emptyList(),
)

@Serializable
data class BackupTag(val type: String, val name: String)

@Serializable
data class BackupPhoto(val fileName: String, val sortOrder: Int)
