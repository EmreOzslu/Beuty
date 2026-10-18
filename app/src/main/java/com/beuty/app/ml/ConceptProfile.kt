package com.beuty.app.ml

data class ConceptScore(val concept: String, val score: Float)

/**
 * Tercih vektörünü metin kavramlarına izdüşürerek okunabilir kriter profili
 * çıkarır (ör. "koyu saç" yönüne kosinüs benzerliği).
 */
interface ConceptProfiler {
    suspend fun profile(preferenceWeights: FloatArray): List<ConceptScore>
}

object DefaultConcepts {
    val all = listOf(
        "dark hair", "blonde hair", "red hair",
        "freckles", "sharp jawline", "soft round face",
        "warm smile", "cold intense gaze", "full lips",
        "large eyes", "tanned skin", "pale skin",
        "athletic body", "curvy body", "slim body",
        "natural look", "heavy makeup", "tattoos",
    )
}

class EmptyConceptProfiler : ConceptProfiler {
    override suspend fun profile(preferenceWeights: FloatArray) = emptyList<ConceptScore>()
}
