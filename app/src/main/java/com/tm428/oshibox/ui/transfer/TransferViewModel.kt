package com.tm428.oshibox.ui.transfer

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tm428.oshibox.data.transfer.TransferRepository
import com.tm428.oshibox.di.appContainer
import kotlinx.coroutines.launch

sealed interface TransferState {
    data object Idle : TransferState
    data object Exporting : TransferState
    data object Importing : TransferState
    /** UIはスナックバー表示後に reset() を呼ぶ */
    data class Done(val kind: Kind, val count: Int) : TransferState
    data class Failed(val kind: Kind) : TransferState

    enum class Kind { CSV, ZIP_EXPORT, ZIP_IMPORT }
}

class TransferViewModel(
    private val repository: TransferRepository,
) : ViewModel() {

    var state by mutableStateOf<TransferState>(TransferState.Idle)
        private set

    fun exportCsv(uri: Uri) = run(TransferState.Kind.CSV) { repository.exportCsv(uri) }

    fun exportZip(uri: Uri) = run(TransferState.Kind.ZIP_EXPORT) { repository.exportZip(uri) }

    fun importZip(uri: Uri) = run(TransferState.Kind.ZIP_IMPORT) { repository.importZip(uri) }

    private fun run(kind: TransferState.Kind, block: suspend () -> Int) {
        if (state == TransferState.Exporting || state == TransferState.Importing) return
        state = if (kind == TransferState.Kind.ZIP_IMPORT) {
            TransferState.Importing
        } else {
            TransferState.Exporting
        }
        viewModelScope.launch {
            state = try {
                TransferState.Done(kind, block())
            } catch (e: Exception) {
                TransferState.Failed(kind)
            }
        }
    }

    fun reset() {
        state = TransferState.Idle
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                TransferViewModel(appContainer.transferRepository)
            }
        }
    }
}
