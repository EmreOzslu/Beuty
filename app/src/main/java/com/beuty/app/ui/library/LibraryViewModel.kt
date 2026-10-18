package com.beuty.app.ui.library

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beuty.app.AppContainer
import com.beuty.app.data.db.ImageCategory
import com.beuty.app.data.db.ImageEntity
import com.beuty.app.data.db.ReasonCount
import com.beuty.app.ml.EmbeddingStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LibraryViewModel(private val container: AppContainer) : ViewModel() {
    private val repository = container.imageRepository

    val images: StateFlow<List<ImageEntity>> =
        repository.images.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val embeddingStatus: StateFlow<EmbeddingStatus> = container.embeddingService.status

    val exclusionStats: StateFlow<List<ReasonCount>> =
        repository.exclusionStats.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun importFolder(treeUri: Uri) = runImport {
        val added = repository.importFolder(treeUri)
        "$added yeni görsel eklendi"
    }

    fun importDataset(count: Int = DATASET_BATCH) = runImport {
        val added = container.datasetImporter.import(count) { processed ->
            _message.value = "CelebA-HQ indiriliyor: $processed/$count"
        }
        "$added görsel eklendi (uygun olmayanlar analiz sırasında ayıklanacak)"
    }

    private fun runImport(block: suspend () -> String) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            _message.value = runCatching { block() }.getOrElse { "İçe aktarma başarısız: ${it.message}" }
            _busy.value = false
            container.embeddingService.start()
        }
    }

    fun setCategory(id: Long, category: ImageCategory) {
        viewModelScope.launch { repository.setCategory(id, category) }
    }

    fun exclude(id: Long) {
        viewModelScope.launch { repository.excludeByUser(id) }
    }

    companion object {
        const val DATASET_BATCH = 500
    }
}
