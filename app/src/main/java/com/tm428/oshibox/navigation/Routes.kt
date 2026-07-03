package com.tm428.oshibox.navigation

import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
data class ItemDetailRoute(val itemId: Long)

/**
 * 追加（itemId = -1）・編集・スキャンプリフィル兼用。
 * authors は「;」区切りでサークル・作者タグに展開される。
 * wish=true なら新規登録時にウィッシュリストとして初期化。
 */
@Serializable
data class ItemEditRoute(
    val itemId: Long = -1,
    val isbn: String? = null,
    val title: String? = null,
    val authors: String? = null,
    val publisher: String? = null,
    val coverUrl: String? = null,
    val wish: Boolean = false,
)
