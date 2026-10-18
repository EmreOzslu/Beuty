package com.beuty.app.ui.library

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beuty.app.data.db.ImageCategory
import com.beuty.app.data.db.ImageEntity
import com.beuty.app.data.repo.ImageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LibraryViewModel(private val repository: ImageRepository) : ViewModel() {
    val images: StateFlow<List<ImageEntity>> =
        repository.images.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun importFolder(treeUri: Uri) {
        viewModelScope.launch {
            val added = runCatching { repository.importFolder(treeUri) }
            _message.value = added.fold(
                onSuccess = { "$it yeni görsel eklendi" },
                onFailure = { "İçe aktarma başarısız: ${it.message}" },
            )
        }
    }

    fun setCategory(id: Long, category: ImageCategory) {
        viewModelScope.launch { repository.setCategory(id, category) }
    }

    fun exclude(id: Long) {
        viewModelScope.launch { repository.setExcluded(id, true) }
    }

    fun clearMessage() {
        _message.value = null
    }
}
