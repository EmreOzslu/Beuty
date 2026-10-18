package com.beuty.app.ml

import android.content.SharedPreferences
import android.net.Uri
import com.beuty.app.data.db.ExcludeReason
import com.beuty.app.data.db.ImageDao
import com.beuty.app.ml.clip.ClipModelStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface EmbeddingStatus {
    data object Idle : EmbeddingStatus
    data class DownloadingModel(val progress: Float) : EmbeddingStatus
    data class Embedding(val done: Int, val total: Int) : EmbeddingStatus
    data class Failed(val message: String) : EmbeddingStatus
}

/**
 * Embedding'i eksik görselleri arka planda işler, filtreler ve tercih modelini yeniden kurar.
 * Ayıklama: CLIP zero-shot filtreleri (erkek, reşit olmayan, fotoğraf olmayan, yüzsüz, grup,
 * düşük kalite), kopyalar ve okunamayan dosyalar. Filtre kuralları değişince (FILTER_VERSION)
 * mevcut görseller de yeniden değerlendirilir.
 */
class EmbeddingService(
    private val scope: CoroutineScope,
    private val store: ClipModelStore,
    private val imageEmbedder: Embedder,
    private val textBank: TextBank,
    private val imageDao: ImageDao,
    private val engine: PreferenceEngine,
    private val prefs: SharedPreferences,
) {
    private val _status = MutableStateFlow<EmbeddingStatus>(EmbeddingStatus.Idle)
    val status: StateFlow<EmbeddingStatus> = _status.asStateFlow()

    private var job: Job? = null

    @Volatile
    private var rerunRequested = false

    fun start() {
        if (job?.isActive == true) {
            rerunRequested = true
            return
        }
        job = scope.launch {
            do {
                rerunRequested = false
                runCatching { process() }
                    .onSuccess { _status.value = EmbeddingStatus.Idle }
                    .onFailure { _status.value = EmbeddingStatus.Failed(it.message ?: it.toString()) }
            } while (rerunRequested)
        }
    }

    private suspend fun process() {
        var pending = imageDao.getMissingEmbeddings()
        val refilter = prefs.getInt(KEY_FILTER_VERSION, 0) < FILTER_VERSION
        if (pending.isNotEmpty() || refilter) {
            val filters = textBank.filters()
            val kept = mutableListOf<FloatArray>()
            if (refilter) {
                // Eski kurallarla yanlışlıkla ayıklananlar artık geçiyorsa geri gelir.
                for (image in imageDao.getRefilterCandidates().sortedBy { it.addedAt }) {
                    val embedding = image.embedding!!
                    val reason = filters.reasonFor(embedding) ?: duplicateOf(embedding, kept)
                    when {
                        reason == null -> {
                            kept += embedding
                            if (image.excluded) imageDao.restore(image.id)
                        }
                        !image.excluded || image.excludeReason != reason -> imageDao.exclude(image.id, reason)
                    }
                }
                prefs.edit().putInt(KEY_FILTER_VERSION, FILTER_VERSION).apply()
            } else {
                imageDao.getEmbeddedActive().mapTo(kept) { it.embedding!! }
            }

            if (pending.isNotEmpty()) store.ensureVision { _status.value = EmbeddingStatus.DownloadingModel(it) }
            while (pending.isNotEmpty()) {
                pending.forEachIndexed { index, image ->
                    _status.value = EmbeddingStatus.Embedding(index, pending.size)
                    runCatching { imageEmbedder.embed(Uri.parse(image.uri)) }
                        .onSuccess { embedding ->
                            imageDao.setEmbedding(image.id, embedding)
                            val reason = filters.reasonFor(embedding) ?: duplicateOf(embedding, kept)
                            if (reason == null) kept += embedding else imageDao.exclude(image.id, reason)
                        }
                        // Okunamayan görsel (silinmiş, izin kaybı) tekrar tekrar denenmesin.
                        .onFailure { imageDao.exclude(image.id, ExcludeReason.UNREADABLE) }
                }
                pending = imageDao.getMissingEmbeddings()
            }
        }
        engine.rebuild()
    }

    /** Aynı fotoğrafın kırpılmış/yeniden boyutlanmış kopyaları CLIP'te ~0.97+ benzerlik verir. */
    private fun duplicateOf(embedding: FloatArray, kept: List<FloatArray>): ExcludeReason? =
        if (kept.any { dot(it, embedding) > DUPLICATE_SIMILARITY }) ExcludeReason.DUPLICATE else null

    private companion object {
        const val KEY_FILTER_VERSION = "filter_version"
        /** filters.json veya ayıklama mantığı değişince artır. */
        const val FILTER_VERSION = 2
        const val DUPLICATE_SIMILARITY = 0.965f
    }
}
