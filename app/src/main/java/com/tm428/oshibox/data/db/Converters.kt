package com.tm428.oshibox.data.db

import androidx.room.TypeConverter
import com.tm428.oshibox.model.Category
import com.tm428.oshibox.model.GoodsType
import com.tm428.oshibox.model.ItemStatus
import com.tm428.oshibox.model.TagType

class Converters {
    @TypeConverter fun categoryToString(value: Category?): String? = value?.name
    @TypeConverter fun stringToCategory(value: String?): Category? = value?.let(Category::valueOf)

    @TypeConverter fun goodsTypeToString(value: GoodsType?): String? = value?.name
    @TypeConverter fun stringToGoodsType(value: String?): GoodsType? = value?.let(GoodsType::valueOf)

    @TypeConverter fun tagTypeToString(value: TagType?): String? = value?.name
    @TypeConverter fun stringToTagType(value: String?): TagType? = value?.let(TagType::valueOf)

    @TypeConverter fun itemStatusToString(value: ItemStatus?): String? = value?.name
    @TypeConverter fun stringToItemStatus(value: String?): ItemStatus? = value?.let(ItemStatus::valueOf)
}
