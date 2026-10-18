package com.beuty.app.ml

import com.beuty.app.data.db.Outcome

/**
 * Embedding uzayında kişisel tercih fonksiyonu.
 * Hedef uygulama: fark vektörü üzerinde Bradley-Terry lojistik regresyon,
 * online SGD ile güncellenir; ağırlık vektörü = tercih yönü.
 */
interface PreferenceModel {
    /** Görselin tahmini çekicilik skoru (göreli; mutlak anlamı yok). */
    fun score(embedding: FloatArray): Float

    /** P(first > second). */
    fun probabilityFirstWins(first: FloatArray, second: FloatArray): Float

    fun update(first: FloatArray, second: FloatArray, outcome: Outcome)

    /** Öğrenilen tercih yönü; kriter profili bundan türetilir. */
    fun weights(): FloatArray

    fun restore(weights: FloatArray, updateCount: Int)

    val updateCount: Int
}

/** Model henüz yokken: her şeye 0.5 der, hiçbir şey öğrenmez. */
class NoOpPreferenceModel(private val dimension: Int = 512) : PreferenceModel {
    override fun score(embedding: FloatArray) = 0f
    override fun probabilityFirstWins(first: FloatArray, second: FloatArray) = 0.5f
    override fun update(first: FloatArray, second: FloatArray, outcome: Outcome) = Unit
    override fun weights() = FloatArray(dimension)
    override fun restore(weights: FloatArray, updateCount: Int) = Unit
    override val updateCount = 0
}
