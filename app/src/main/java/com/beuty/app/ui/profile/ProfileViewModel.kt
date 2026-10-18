package com.beuty.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beuty.app.AppContainer
import com.beuty.app.data.db.ImageEntity
import com.beuty.app.ml.Consistency
import com.beuty.app.ml.ConceptScore
import com.beuty.app.ml.ConsistencyResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class ProfileUiState(
    val imageCount: Int = 0,
    val comparisonCount: Int = 0,
    val learnedFrom: Int = 0,
    val consistency: ConsistencyResult = ConsistencyResult(0, 0),
    val concepts: List<ConceptScore> = emptyList(),
    val topImages: List<ImageEntity> = emptyList(),
    /** Profil gösterilemiyorsa nedeni. */
    val notice: String? = null,
)

class ProfileViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    init {
        // collectLatest: art arda seçimlerde yarım kalan hesaplama iptal edilir.
        viewModelScope.launch {
            container.preferenceEngine.version.collectLatest { refresh() }
        }
    }

    private suspend fun refresh() {
        val images = container.imageDao.getEmbeddedActive()
        val history = container.comparisonRepository.all()
        val (learnedFrom, scores) = container.preferenceEngine.read { model ->
            model.updateCount to FloatArray(images.size) { model.score(images[it].embedding!!) }
        }
        val base = ProfileUiState(
            imageCount = container.imageDao.countActive(),
            comparisonCount = history.size,
            learnedFrom = learnedFrom,
            consistency = Consistency.compute(history),
        )
        if (images.size < MIN_IMAGES || learnedFrom < MIN_COMPARISONS) {
            _state.value = base.copy(
                notice = "Profil için en az $MIN_IMAGES analiz edilmiş görsel ve $MIN_COMPARISONS seçim gerekiyor.",
            )
            return
        }
        val top = images.indices.sortedByDescending { scores[it] }.take(TOP_COUNT).map { images[it] }
        val concepts = runCatching {
            container.conceptProfiler.profile(images.map { it.embedding!! }, scores)
        }
        _state.value = base.copy(
            topImages = top,
            concepts = concepts.getOrDefault(emptyList()),
            notice = concepts.exceptionOrNull()?.let { "Kriter analizi başarısız: ${it.message}" },
        )
    }

    private companion object {
        const val MIN_IMAGES = 30
        const val MIN_COMPARISONS = 15
        const val TOP_COUNT = 12
    }
}
