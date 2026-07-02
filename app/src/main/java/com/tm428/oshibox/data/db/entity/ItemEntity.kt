package com.tm428.oshibox.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.tm428.oshibox.model.Category
import com.tm428.oshibox.model.GoodsType
import com.tm428.oshibox.model.ItemStatus

@Entity(
    tableName = "items",
    indices = [
        Index("isbn"),
        Index("category"),
        Index("createdAt"),
        Index("title"),
    ],
)
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: Category,
    /** category == GOODS のときのみ非null */
    val goodsType: GoodsType? = null,
    /** 数字のみに正規化したEAN-13。重複所持を許すため非unique */
    val isbn: String? = null,
    /** LocalDate.toEpochDay() */
    val purchaseDate: Long? = null,
    /** 円 */
    val price: Int? = null,
    /** 購入イベント・店舗（例: C105、とらのあな） */
    val eventOrShop: String? = null,
    val memo: String? = null,
    val status: ItemStatus = ItemStatus.OWNED,
    val createdAt: Long,
    val updatedAt: Long,
)
