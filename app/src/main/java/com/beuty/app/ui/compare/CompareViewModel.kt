package com.beuty.app.ui.compare

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beuty.app.AppContainer
import com.beuty.app.data.db.ComparisonEntity
import com.beuty.app.data.db.Outcome
import com.beuty.app.ml.ImagePair
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface CompareUiState {
    data object Loading : CompareUiState
    /** Karşılaştırma için yeterli görsel yok (aynı kategoride en az 2). */
    data object NotEnoughImages : CompareUiState
    data class Ready(val pair: ImagePair, val shownAt: Long) : CompareUiState
}

class CompareViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow<CompareUiState>(CompareUiState.Loading)
    val state: StateFlow<CompareUiState> = _state.asStateFlow()

    init {
        loadNext()
    }

    fun loadNext() {
        viewModelScope.launch {
            val candidates = container.imageDao.getActive(category = null)
            val history = container.comparisonRepository.recent(limit = 200)
            val pair = container.pairSelector.next(candidates, history)
            _state.value = if (pair == null) {
                CompareUiState.NotEnoughImages
            } else {
                CompareUiState.Ready(pair, System.currentTimeMillis())
            }
        }
    }

    fun choose(outcome: Outcome) {
        val ready = _state.value as? CompareUiState.Ready ?: return
        _state.value = CompareUiState.Loading
        viewModelScope.launch {
            val pair = ready.pair
            container.comparisonRepository.record(
                ComparisonEntity(
                    firstId = pair.first.id,
                    secondId = pair.second.id,
                    outcome = outcome,
                    responseMillis = System.currentTimeMillis() - ready.shownAt,
                    isConsistencyProbe = pair.isConsistencyProbe,
                ),
            )
            val a = pair.first.embedding
            val b = pair.second.embedding
            if (a != null && b != null) {
                container.preferenceModel.update(a, b, outcome)
            }
            loadNext()
        }
    }
}
