package com.beuty.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beuty.app.AppContainer
import com.beuty.app.ml.ConceptScore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfileViewModel(private val container: AppContainer) : ViewModel() {
    val comparisonCount: StateFlow<Int> =
        container.comparisonRepository.count.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val imageCount: StateFlow<Int> =
        container.imageRepository.count.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _concepts = MutableStateFlow<List<ConceptScore>>(emptyList())
    val concepts: StateFlow<List<ConceptScore>> = _concepts.asStateFlow()

    init {
        viewModelScope.launch {
            _concepts.value = container.conceptProfiler.profile(container.preferenceModel.weights())
        }
    }
}
