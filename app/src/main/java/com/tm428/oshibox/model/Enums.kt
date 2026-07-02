package com.tm428.oshibox.model

import androidx.annotation.StringRes
import com.tm428.oshibox.R

/** アイテムの大分類 */
enum class Category(@param:StringRes val labelRes: Int) {
    DOUJINSHI(R.string.category_doujinshi),
    BOOK(R.string.category_book),
    GOODS(R.string.category_goods),
}

/** グッズの種別（category == GOODS のときのみ使用） */
enum class GoodsType(@param:StringRes val labelRes: Int) {
    ACRYLIC_STAND(R.string.goods_acrylic_stand),
    CAN_BADGE(R.string.goods_can_badge),
    KEYHOLDER(R.string.goods_keyholder),
    PLUSH(R.string.goods_plush),
    TAPESTRY(R.string.goods_tapestry),
    CARD(R.string.goods_card),
    FIGURE(R.string.goods_figure),
    OTHER(R.string.goods_other),
}

/** タグの種別 */
enum class TagType(@param:StringRes val labelRes: Int) {
    OSHI(R.string.tag_type_oshi),
    SERIES(R.string.tag_type_series),
    CIRCLE(R.string.tag_type_circle),
}

/** 所持状態。MVPではOWNEDのみ使用（WISHはウィッシュリスト用に予約） */
enum class ItemStatus {
    OWNED,
    WISH,
}
