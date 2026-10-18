package com.beuty.app.ml

import android.net.Uri
import com.beuty.app.data.db.ImageDao
import com.beuty.app.data.db.ImageSource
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
 * Embedding'i eksik görselleri arka planda işler, bitince tercih modelini yeniden kurar.
 * Veri setinden gelen görsellerde CLIP ile erkek yüzlerini ayıklar.
 */
class EmbeddingService(
    private val scope: CoroutineScope,
    private val store: ClipModelStore,
    private val imageEmbedder: Embedder,
    private val textEmbedder: TextEmbedder,
    private val imageDao: ImageDao,
    private val engine: PreferenceEngine,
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
        if (pending.isNotEmpty()) {
            store.ensureDownloaded { _status.value = EmbeddingStatus.DownloadingModel(it) }
            val woman = textEmbedder.embed("a photo of a woman")
            val man = textEmbedder.embed("a photo of a man")
            while (pending.isNotEmpty()) {
                pending.forEachIndexed { index, image ->
                    _status.value = EmbeddingStatus.Embedding(index, pending.size)
                    runCatching { imageEmbedder.embed(Uri.parse(image.uri)) }
                        .onSuccess { embedding ->
                            imageDao.setEmbedding(image.id, embedding)
                            if (image.source == ImageSource.DATASET && dot(embedding, man) > dot(embedding, woman)) {
                                imageDao.setExcluded(image.id, true)
                            }
                        }
                        // Okunamayan görsel (silinmiş, izin kaybı) tekrar tekrar denenmesin.
                        .onFailure { imageDao.setExcluded(image.id, true) }
                }
                pending = imageDao.getMissingEmbeddings()
            }
        }
        engine.rebuild()
    }
}
