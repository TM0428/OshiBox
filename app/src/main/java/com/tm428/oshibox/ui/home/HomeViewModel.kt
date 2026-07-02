package com.tm428.oshibox.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tm428.oshibox.data.db.dao.TagDao
import com.tm428.oshibox.data.db.dao.TagWithUsage
import com.tm428.oshibox.data.db.entity.ItemWithDetails
import com.tm428.oshibox.data.db.entity.TagEntity
import com.tm428.oshibox.data.remote.BookMetadata
import com.tm428.oshibox.data.repository.BookLookupRepository
import com.tm428.oshibox.data.repository.ItemRepository
import com.tm428.oshibox.di.appContainer
import com.tm428.oshibox.model.Category
import com.tm428.oshibox.model.TagType
import com.tm428.oshibox.ui.scan.ScanCoordinator
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Content(val items: List<ItemWithDetails>) : HomeUiState
}

sealed interface ScanUiState {
    data object Idle : ScanUiState
    /** 978/979で始まるEAN-13ではなかった */
    data object NotBook : ScanUiState
    /** スキャナ起動失敗（GMSなし等） */
    data object ScanFailed : ScanUiState
    data object Checking : ScanUiState
    data class Owned(val item: ItemWithDetails) : ScanUiState
    data class NotOwned(val isbn: String) : ScanUiState
    data class LookingUp(val isbn: String) : ScanUiState
    /** UIはこれを受け取ったら編集画面へ遷移して resetScan() を呼ぶ */
    data class ReadyToRegister(val isbn: String, val metadata: BookMetadata?) : ScanUiState
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val repository: ItemRepository,
    private val tagDao: TagDao,
    private val scanCoordinator: ScanCoordinator,
    private val bookLookupRepository: BookLookupRepository,
) : ViewModel() {

    var scanState by mutableStateOf<ScanUiState>(ScanUiState.Idle)
        private set

    fun startScan() {
        viewModelScope.launch {
            val raw = try {
                scanCoordinator.scan()
            } catch (_: Exception) {
                scanState = ScanUiState.ScanFailed
                return@launch
            } ?: return@launch // ユーザーキャンセル

            val isbn = raw.filter(Char::isDigit)
            if (isbn.length != 13 || !(isbn.startsWith("978") || isbn.startsWith("979"))) {
                scanState = ScanUiState.NotBook
                return@launch
            }
            scanState = ScanUiState.Checking
            // 所持判定は完全オフラインで動く（イベント会場対応）
            val owned = repository.findOwnedByIsbn(isbn)
            scanState = if (owned != null) {
                ScanUiState.Owned(owned)
            } else {
                ScanUiState.NotOwned(isbn)
            }
        }
    }

    /** 未所持 → 書誌情報を引いて登録画面へ */
    fun registerScanned() {
        val current = scanState as? ScanUiState.NotOwned ?: return
        viewModelScope.launch {
            scanState = ScanUiState.LookingUp(current.isbn)
            val metadata = bookLookupRepository.lookup(current.isbn)
            scanState = ScanUiState.ReadyToRegister(current.isbn, metadata)
        }
    }

    fun resetScan() {
        scanState = ScanUiState.Idle
    }

    fun scanAgain() {
        resetScan()
        startScan()
    }

    /** 検索バーに即時反映する入力値 */
    private val _searchInput = MutableStateFlow("")
    val searchInput: StateFlow<String> = _searchInput.asStateFlow()

    private val _categoryFilter = MutableStateFlow<Category?>(null)
    val categoryFilter: StateFlow<Category?> = _categoryFilter.asStateFlow()

    private val _tagFilter = MutableStateFlow<TagEntity?>(null)
    val tagFilter: StateFlow<TagEntity?> = _tagFilter.asStateFlow()

    private val debouncedQuery = _searchInput
        .debounce(300)
        .distinctUntilChanged()

    val uiState: StateFlow<HomeUiState> = combine(
        debouncedQuery,
        _categoryFilter,
        _tagFilter,
    ) { query, category, tag -> Triple(query, category, tag) }
        .flatMapLatest { (query, category, tag) ->
            repository.observeItems(query, category, tag?.id)
        }
        .map<List<ItemWithDetails>, HomeUiState> { HomeUiState.Content(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Loading)

    /** フィルタシート用: 種別ごとの使用中タグ一覧 */
    val tagsByType: StateFlow<Map<TagType, List<TagWithUsage>>> = combine(
        TagType.entries.map { type ->
            tagDao.observeTagsWithUsage(type).map { tags -> type to tags }
        }
    ) { pairs -> pairs.toMap() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun onSearchInputChange(value: String) {
        _searchInput.value = value
    }

    fun onCategoryFilterChange(category: Category?) {
        _categoryFilter.value = category
    }

    fun onTagFilterChange(tag: TagEntity?) {
        _tagFilter.value = tag
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer
                HomeViewModel(
                    repository = container.itemRepository,
                    tagDao = container.database.tagDao(),
                    scanCoordinator = container.scanCoordinator,
                    bookLookupRepository = container.bookLookupRepository,
                )
            }
        }
    }
}
