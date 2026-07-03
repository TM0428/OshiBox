package com.tm428.oshibox.ui.edit

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.tm428.oshibox.data.db.dao.TagDao
import com.tm428.oshibox.data.db.entity.ItemWithDetails
import com.tm428.oshibox.data.photo.PhotoStore
import com.tm428.oshibox.data.repository.BookLookupRepository
import com.tm428.oshibox.data.repository.ItemRepository
import com.tm428.oshibox.di.appContainer
import com.tm428.oshibox.model.Category
import com.tm428.oshibox.model.ItemDraft
import com.tm428.oshibox.model.ItemStatus
import com.tm428.oshibox.model.PhotoRef
import com.tm428.oshibox.model.TagType
import com.tm428.oshibox.navigation.ItemEditRoute
import java.time.LocalDate
import kotlinx.coroutines.launch

class ItemEditViewModel(
    private val repository: ItemRepository,
    private val tagDao: TagDao,
    private val bookLookupRepository: BookLookupRepository,
    private val photoStore: PhotoStore,
    private val route: ItemEditRoute,
) : ViewModel() {

    var draft by mutableStateOf(ItemDraft())
        private set

    var loading by mutableStateOf(true)
        private set

    /** 保存が完了したアイテムID。非nullになったら画面を閉じる */
    var savedItemId by mutableStateOf<Long?>(null)
        private set

    var titleError by mutableStateOf(false)
        private set

    var saving by mutableStateOf(false)
        private set

    /** スキャン取得した書影URL。非nullなら「表紙画像を取得」ボタンを表示 */
    val coverUrl: String? = route.coverUrl

    var coverDownloading by mutableStateOf(false)
        private set

    /** 書影DLに失敗した回。スナックバー表示用（表示後 clearCoverError を呼ぶ） */
    var coverDownloadFailed by mutableStateOf(false)
        private set

    val isNewItem: Boolean = route.itemId <= 0

    init {
        viewModelScope.launch {
            draft = if (route.itemId > 0) {
                repository.getItem(route.itemId)?.toDraft() ?: ItemDraft()
            } else {
                draftFromPrefill()
            }
            loading = false
            // スキャン経由で書影URLがあれば自動取得（失敗時は手動ボタンでリトライ可能）
            if (isNewItem && coverUrl != null) {
                downloadCover()
            }
        }
    }

    private fun draftFromPrefill(): ItemDraft {
        val circles = route.authors
            ?.split(';')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()
        return ItemDraft(
            title = route.title.orEmpty(),
            category = if (route.isbn != null) Category.BOOK else Category.DOUJINSHI,
            isbn = route.isbn,
            tags = if (circles.isEmpty()) emptyMap() else mapOf(TagType.CIRCLE to circles),
            memo = route.publisher?.let { "出版社: $it" },
            status = if (route.wish) ItemStatus.WISH else ItemStatus.OWNED,
        )
    }

    fun update(transform: (ItemDraft) -> ItemDraft) {
        draft = transform(draft)
        if (titleError && draft.title.isNotBlank()) titleError = false
    }

    fun addPhoto(uri: Uri) {
        draft = draft.copy(photos = draft.photos + PhotoRef.New(uri))
    }

    fun removePhoto(ref: PhotoRef) {
        draft = draft.copy(photos = draft.photos - ref)
    }

    fun addTag(type: TagType, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val current = draft.tags[type].orEmpty()
        if (trimmed in current) return
        draft = draft.copy(tags = draft.tags + (type to current + trimmed))
    }

    fun removeTag(type: TagType, name: String) {
        val current = draft.tags[type].orEmpty()
        draft = draft.copy(tags = draft.tags + (type to (current - name)))
    }

    suspend fun suggestTags(type: TagType, query: String): List<String> {
        val selected = draft.tags[type].orEmpty()
        // 入力前はよく使うタグを候補に出す（シリーズ物の2巻目以降をワンタップで付けられる）
        val candidates = if (query.isBlank()) {
            tagDao.topUsed(type)
        } else {
            tagDao.suggest(type, query.trim())
        }
        return candidates.map { it.name }.filter { it !in selected }
    }

    /** スキャン時に取得した書影URLをDLして写真に追加する */
    fun downloadCover() {
        val url = coverUrl ?: return
        if (coverDownloading) return
        coverDownloading = true
        viewModelScope.launch {
            try {
                val bytes = bookLookupRepository.downloadCover(url)
                if (bytes == null) {
                    coverDownloadFailed = true
                } else {
                    val fileName = photoStore.importBytes(bytes)
                    draft = draft.copy(photos = draft.photos + PhotoRef.Existing(fileName))
                }
            } finally {
                coverDownloading = false
            }
        }
    }

    fun clearCoverError() {
        coverDownloadFailed = false
    }

    fun save() {
        if (draft.title.isBlank()) {
            titleError = true
            return
        }
        if (saving) return
        saving = true
        viewModelScope.launch {
            try {
                savedItemId = repository.saveItem(draft)
            } finally {
                saving = false
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer
                ItemEditViewModel(
                    repository = container.itemRepository,
                    tagDao = container.database.tagDao(),
                    bookLookupRepository = container.bookLookupRepository,
                    photoStore = container.photoStore,
                    route = createSavedStateHandle().toRoute<ItemEditRoute>(),
                )
            }
        }
    }
}

private fun ItemWithDetails.toDraft() = ItemDraft(
    id = item.id,
    title = item.title,
    category = item.category,
    goodsType = item.goodsType,
    isbn = item.isbn,
    purchaseDate = item.purchaseDate?.let(LocalDate::ofEpochDay),
    price = item.price,
    eventOrShop = item.eventOrShop,
    memo = item.memo,
    tags = tags.groupBy({ it.type }, { it.name }),
    photos = sortedPhotos.map { PhotoRef.Existing(it.fileName) },
    status = item.status,
)
