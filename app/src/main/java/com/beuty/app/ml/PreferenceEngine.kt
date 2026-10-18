package com.beuty.app.ml

import com.beuty.app.data.db.ComparisonDao
import com.beuty.app.data.db.ComparisonEntity
import com.beuty.app.data.db.ImageDao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Tercih modelinin tek sahibi. Durum diske yazılmaz: model kayıtlı karşılaştırmalardan
 * yeniden kurulur (rebuild). Böylece embedding'i sonradan hesaplanan görsellerle
 * yapılmış eski seçimler de modele dahil olur ve model değişse bile veri kaybolmaz.
 */
class PreferenceEngine(
    private val model: PreferenceModel,
    private val imageDao: ImageDao,
    private val comparisonDao: ComparisonDao,
) {
    private val mutex = Mutex()
    private val _version = MutableStateFlow(0)

    /** Model her değiştiğinde artar; UI yenilemek için dinler. */
    val version: StateFlow<Int> = _version.asStateFlow()

    suspend fun rebuild() = mutex.withLock {
        val embeddings = imageDao.getEmbedded().associate { it.id to it.embedding!! }
        model.reset()
        for (c in comparisonDao.getAll()) {
            val a = embeddings[c.firstId] ?: continue
            val b = embeddings[c.secondId] ?: continue
            model.update(a, b, c.outcome, weightOf(c))
        }
        _version.update { it + 1 }
    }

    suspend fun observe(comparison: ComparisonEntity) = mutex.withLock {
        val a = imageDao.getById(comparison.firstId)?.embedding ?: return@withLock
        val b = imageDao.getById(comparison.secondId)?.embedding ?: return@withLock
        model.update(a, b, comparison.outcome, weightOf(comparison))
        _version.update { it + 1 }
    }

    suspend fun <T> read(block: (PreferenceModel) -> T): T = mutex.withLock { block(model) }

    /** Çok hızlı seçimler büyük ihtimalle yanlış tıklama: modelde düşük ağırlıkla sayılır. */
    private fun weightOf(comparison: ComparisonEntity): Float =
        if (comparison.responseMillis < MISCLICK_MILLIS) MISCLICK_WEIGHT else 1f

    private companion object {
        const val MISCLICK_MILLIS = 350L
        const val MISCLICK_WEIGHT = 0.25f
    }
}
