package com.beuty.app.ml

import com.beuty.app.data.db.ExcludeReason
import kotlin.math.exp

data class Concept(val category: String, val label: String, val prompt: String)

class ConceptBank(val concepts: List<Concept>, val vectors: List<FloatArray>)

class FilterVector(val reason: ExcludeReason, val keep: FloatArray, val reject: FloatArray, val threshold: Float)

/**
 * Zero-shot CLIP filtreleri (assets/filters.json). Sırayla uygulanır; ilk reddeden
 * filtrenin sebebi döner.
 */
class FilterBank(private val logitScale: Float, val filters: List<FilterVector>) {
    fun reasonFor(embedding: FloatArray): ExcludeReason? = filters.firstOrNull { f ->
        val keep = logitScale * dot(embedding, f.keep)
        val reject = logitScale * dot(embedding, f.reject)
        val pReject = 1 / (1 + exp((keep - reject).toDouble()))
        pReject > f.threshold
    }?.reason
}
