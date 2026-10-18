package com.beuty.app.ml

import com.beuty.app.data.db.Outcome
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sqrt
import kotlin.random.Random

data class Prediction(
    /** P(first > second). */
    val probabilityFirstWins: Float,
    /** w·(a-b) üzerindeki posterior varyans; modelin bu çift hakkındaki belirsizliği. */
    val variance: Float,
)

/** Embedding uzayında kişisel tercih fonksiyonu. Thread-safe değil; PreferenceEngine üzerinden kullanılır. */
interface PreferenceModel {
    val dimension: Int
    val updateCount: Int

    fun reset()

    /** Görselin göreli çekicilik skoru (mutlak anlamı yok, sadece sıralama için). */
    fun score(embedding: FloatArray): Float

    fun predict(first: FloatArray, second: FloatArray): Prediction

    /** [weight] < 1: güvenilirliği düşük seçim (ör. muhtemel yanlış tıklama). */
    fun update(first: FloatArray, second: FloatArray, outcome: Outcome, weight: Float = 1f)

    /** Posterior ortalama tercih vektörü. */
    fun meanWeights(): FloatArray

    /** Posterior'dan bir örnek; analizlerde belirsizliği ölçmek için. */
    fun sampleWeights(random: Random): FloatArray
}

/**
 * Bayesçi Bradley-Terry: P(a > b) = σ(w·(a-b)), w ~ N(μ, diag(σ²)).
 * Her seçimde tek Newton/Laplace adımıyla online güncellenir (diagonal kovaryans).
 * TIE yumuşak etiket (0.5) olarak işlenir; NEITHER göreli bilgi taşımadığı için atlanır.
 * Ağırlıklı seçim, log-olabilirliğin o ağırlıkla çarpılmasına karşılık gelir.
 */
class BayesianPreferenceModel(
    override val dimension: Int = 512,
    private val priorVariance: Float = 4f,
) : PreferenceModel {
    private val mean = FloatArray(dimension)
    private val variance = FloatArray(dimension) { priorVariance }

    override var updateCount = 0
        private set

    override fun reset() {
        mean.fill(0f)
        variance.fill(priorVariance)
        updateCount = 0
    }

    override fun score(embedding: FloatArray): Float = dot(mean, embedding)

    override fun predict(first: FloatArray, second: FloatArray): Prediction {
        var m = 0.0
        var v = 0.0
        for (i in 0 until dimension) {
            val d = first[i] - second[i]
            m += mean[i] * d
            v += variance[i] * d * d
        }
        return Prediction(moderatedSigmoid(m, v).toFloat(), v.toFloat())
    }

    override fun update(first: FloatArray, second: FloatArray, outcome: Outcome, weight: Float) {
        val target = when (outcome) {
            Outcome.FIRST -> 1.0
            Outcome.SECOND -> 0.0
            Outcome.TIE -> 0.5
            Outcome.NEITHER -> return
        }
        val d = FloatArray(dimension) { first[it] - second[it] }
        var m = 0.0
        var v = 0.0
        for (i in 0 until dimension) {
            m += mean[i] * d[i]
            v += variance[i] * d[i] * d[i]
        }
        val p = moderatedSigmoid(m, v)
        val gradient = weight * (target - p)
        val curvature = weight * p * (1 - p)
        val denom = 1 + curvature * v
        for (i in 0 until dimension) {
            val sd = variance[i] * d[i]
            mean[i] += (sd * gradient / denom).toFloat()
            variance[i] = maxOf(MIN_VARIANCE, variance[i] - (sd * sd * curvature / denom).toFloat())
        }
        updateCount++
    }

    override fun meanWeights(): FloatArray = mean.copyOf()

    override fun sampleWeights(random: Random): FloatArray =
        FloatArray(dimension) { mean[it] + sqrt(variance[it]) * random.nextGaussian() }

    /** Belirsizliği hesaba katan probit yaklaşımı: σ(m / √(1 + πv/8)). */
    private fun moderatedSigmoid(m: Double, v: Double): Double = 1 / (1 + exp(-m / sqrt(1 + PI * v / 8)))

    private companion object {
        const val MIN_VARIANCE = 1e-6f
    }
}
