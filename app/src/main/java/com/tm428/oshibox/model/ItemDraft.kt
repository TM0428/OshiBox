package com.tm428.oshibox.model

import android.net.Uri
import java.time.LocalDate

/** 編集画面の写真参照。保存済みファイル or 新規取り込み待ちのUri */
sealed interface PhotoRef {
    data class Existing(val fileName: String) : PhotoRef
    data class New(val uri: Uri) : PhotoRef
}

/** 登録・編集フォームの内容。保存時に ItemRepository が entity へ変換する */
data class ItemDraft(
    val id: Long = 0,
    val title: String = "",
    val category: Category = Category.DOUJINSHI,
    val goodsType: GoodsType? = null,
    val isbn: String? = null,
    val purchaseDate: LocalDate? = null,
    val price: Int? = null,
    val eventOrShop: String? = null,
    val memo: String? = null,
    val tags: Map<TagType, List<String>> = emptyMap(),
    val photos: List<PhotoRef> = emptyList(),
    val status: ItemStatus = ItemStatus.OWNED,
)
