package com.beuty.app.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beuty.app.AppContainer
import com.beuty.app.data.db.ImageEntity
import com.beuty.app.ml.Consistency
import com.beuty.app.ml.ConsistencyResult
import com.beuty.app.ml.PreferenceAnalysis
import com.beuty.app.ml.dot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.random.Random

data class ProfileUiState(
    val imageCount: Int = 0,
    val comparisonCount: Int = 0,
    val learnedFrom: Int = 0,
    val consistency: ConsistencyResult = ConsistencyResult(0, 0),
    val analysis: PreferenceAnalysis? = null,
    val topImages: List<ImageEntity> = emptyList(),
    val analyzing: Boolean = false,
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
        val random = Random(history.size)
        val (learnedFrom, weights) = container.preferenceEngine.read { model ->
            model.updateCount to (model.meanWeights() to List(POSTERIOR_SAMPLES) { model.sampleWeights(random) })
        }
        val base = _state.value.copy(
            imageCount = container.imageDao.countActive(),
            comparisonCount = history.size,
            learnedFrom = learnedFrom,
            consistency = Consistency.compute(history),
        )
        if (images.size < MIN_IMAGES || learnedFrom < MIN_COMPARISONS) {
            _state.value = base.copy(
                analysis = null,
                topImages = emptyList(),
                notice = "Analiz için en az $MIN_IMAGES görsel ve $MIN_COMPARISONS seçim gerekiyor.",
            )
            return
        }

        val (mean, samples) = weights
        val top = images.sortedByDescending { dot(mean, it.embedding!!) }.take(TOP_COUNT)
        _state.value = base.copy(topImages = top, analyzing = true, notice = null)
        val analysis = runCatching { container.analyzer.analyze(images, samples) }
        _state.value = _state.value.copy(
            analysis = analysis.getOrNull() ?: _state.value.analysis,
            analyzing = false,
            notice = analysis.exceptionOrNull()?.let { "Analiz başarısız: ${it.message}" },
        )
    }

    private companion object {
        const val MIN_IMAGES = 30
        const val MIN_COMPARISONS = 15
        const val TOP_COUNT = 12
        const val POSTERIOR_SAMPLES = 32
    }
}
