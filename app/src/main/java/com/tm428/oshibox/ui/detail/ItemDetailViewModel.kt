package com.tm428.oshibox.ui.detail

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.tm428.oshibox.data.db.entity.ItemWithDetails
import com.tm428.oshibox.data.repository.ItemRepository
import com.tm428.oshibox.di.appContainer
import com.tm428.oshibox.navigation.ItemDetailRoute
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DetailUiState {
    data object Loading : DetailUiState
    data object NotFound : DetailUiState
    data class Content(val item: ItemWithDetails) : DetailUiState
}

class ItemDetailViewModel(
    private val repository: ItemRepository,
    private val route: ItemDetailRoute,
) : ViewModel() {

    val uiState: StateFlow<DetailUiState> = repository.observeItem(route.itemId)
        .map { item ->
            if (item != null) DetailUiState.Content(item) else DetailUiState.NotFound
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState.Loading)

    /** 削除完了。trueになったら画面を閉じる */
    var deleted by mutableStateOf(false)
        private set

    fun delete() {
        viewModelScope.launch {
            repository.deleteItem(route.itemId)
            deleted = true
        }
    }

    /** ウィッシュ→所持へ変更。Flowで画面は自動更新される */
    fun markOwned() {
        viewModelScope.launch {
            repository.markOwned(route.itemId)
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                ItemDetailViewModel(
                    repository = appContainer.itemRepository,
                    route = createSavedStateHandle().toRoute<ItemDetailRoute>(),
                )
            }
        }
    }
}
