package com.beuty.app.ui.compare

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beuty.app.AppContainer
import com.beuty.app.data.db.ComparisonEntity
import com.beuty.app.data.db.ImageEntity
import com.beuty.app.data.db.Outcome
import com.beuty.app.ml.EmbeddingStatus
import com.beuty.app.ml.ImagePair
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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

    val embeddingStatus: StateFlow<EmbeddingStatus> = container.embeddingService.status

    /** Her seçimde binlerce embedding'i yeniden okumamak için önbellek; sayılar değişince yenilenir. */
    private var candidates: List<ImageEntity> = emptyList()
    private var candidatesKey: Pair<Int, Int>? = null

    init {
        loadNext()
        // İlk açılışta görseller arka planda iner; geldikçe boş ekrandan çık.
        viewModelScope.launch {
            combine(container.imageRepository.count, embeddingStatus) { count, status -> count to status }
                .collect { if (_state.value is CompareUiState.NotEnoughImages) loadNext() }
        }
    }

    fun loadNext() {
        viewModelScope.launch {
            val dao = container.imageDao
            val key = dao.countActive() to dao.countEmbeddedActive()
            if (key != candidatesKey) {
                candidates = dao.getActive(category = null)
                candidatesKey = key
            }
            val history = container.comparisonRepository.all()
            val pair = container.preferenceEngine.read { model ->
                container.pairSelector.next(candidates, history, model)
            }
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
            val comparison = ComparisonEntity(
                firstId = pair.first.id,
                secondId = pair.second.id,
                outcome = outcome,
                responseMillis = System.currentTimeMillis() - ready.shownAt,
                isConsistencyProbe = pair.isConsistencyProbe,
            )
            container.comparisonRepository.record(comparison)
            container.preferenceEngine.observe(comparison)
            loadNext()
        }
    }
}
