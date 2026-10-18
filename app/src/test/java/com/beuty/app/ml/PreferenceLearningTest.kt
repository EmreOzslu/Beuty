package com.beuty.app.ml

import com.beuty.app.data.db.ComparisonEntity
import com.beuty.app.data.db.ImageCategory
import com.beuty.app.data.db.ImageEntity
import com.beuty.app.data.db.ImageSource
import com.beuty.app.data.db.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

class PreferenceLearningTest {
    private val dim = 512

    private fun gaussian(r: Random): Float {
        val u = r.nextDouble().coerceAtLeast(1e-12)
        return (sqrt(-2 * ln(u)) * cos(2 * PI * r.nextDouble())).toFloat()
    }

    private fun image(id: Long, embedding: FloatArray, category: ImageCategory = ImageCategory.PORTRAIT) =
        ImageEntity(id = id, uri = "$id", source = ImageSource.DATASET, category = category, embedding = embedding)

    /**
     * Simüle edilmiş kütüphane ve kullanıcı. Gerçek CLIP vektörleri gibi varyans az sayıda
     * yönde yoğun (k. yönün varyansı ~ 1/k, etkin boyut ~28); gizli tercih belirgin
     * özelliklere ağırlıklı ve kullanıcı Bradley-Terry gürültüsüyle seçiyor.
     */
    @Test
    fun recoversHiddenPreference() {
        val r = Random(1)
        val directions = Array(dim) { FloatArray(dim) { gaussian(r) }.normalized() }
        val spread = FloatArray(dim) { (it + 1f).pow(-0.5f) }
        val common = FloatArray(dim) { gaussian(r) }.normalized()
        fun sample(): FloatArray {
            val v = FloatArray(dim) { common[it] * 3f }
            for (k in 0 until dim) {
                val c = gaussian(r) * spread[k]
                for (i in 0 until dim) v[i] += c * directions[k][i]
            }
            return v
        }
        val images = (1..600L).map { image(it, sample().normalized()) }
        val raw = sample().also { for (i in it.indices) it[i] -= common[i] * 3f }
        val typicalGap = sqrt(
            (0 until 300).map {
                val d = dot(raw, images.random(r).embedding!!) - dot(raw, images.random(r).embedding!!)
                d * d
            }.average(),
        ).toFloat()
        val hidden = FloatArray(dim) { raw[it] * 2f / typicalGap }

        val model = BayesianPreferenceModel(dim)
        val selector = ActiveLearningPairSelector(Random(2), probeRate = 0f, sampleSize = 150)
        val history = mutableListOf<ComparisonEntity>()
        repeat(300) { t ->
            val pair = selector.next(images, history, model)!!
            val a = pair.first.embedding!!
            val b = pair.second.embedding!!
            val p = 1 / (1 + exp(-(dot(hidden, a) - dot(hidden, b)).toDouble()))
            val outcome = if (r.nextDouble() < p) Outcome.FIRST else Outcome.SECOND
            model.update(a, b, outcome)
            history += ComparisonEntity(firstId = pair.first.id, secondId = pair.second.id, outcome = outcome, responseMillis = 0, timestamp = t.toLong())
        }

        val truth = FloatArray(images.size) { dot(hidden, images[it].embedding!!) }
        val learned = FloatArray(images.size) { model.score(images[it].embedding!!) }
        val correlation = pearson(truth, learned)
        assertTrue("korelasyon $correlation", correlation > 0.75f)
    }

    @Test
    fun tieIsNeutralAndNeitherIsIgnored() {
        val model = BayesianPreferenceModel(dimension = 4)
        val a = floatArrayOf(1f, 0f, 0f, 0f)
        val b = floatArrayOf(0f, 1f, 0f, 0f)
        model.update(a, b, Outcome.NEITHER)
        assertEquals(0, model.updateCount)
        model.update(a, b, Outcome.TIE)
        assertEquals(0.5f, model.predict(a, b).probabilityFirstWins, 1e-4f)

        val varianceBefore = model.predict(a, b).variance
        repeat(5) { model.update(a, b, Outcome.FIRST) }
        assertTrue(model.predict(a, b).probabilityFirstWins > 0.8f)
        assertTrue(model.predict(a, b).variance < varianceBefore)
    }

    @Test
    fun consistencyComparesProbesWithFirstDecision() {
        fun c(first: Long, second: Long, outcome: Outcome, probe: Boolean, t: Long) =
            ComparisonEntity(firstId = first, secondId = second, outcome = outcome, responseMillis = 0, isConsistencyProbe = probe, timestamp = t)
        val history = listOf(
            c(1, 2, Outcome.FIRST, probe = false, t = 0),
            c(3, 4, Outcome.SECOND, probe = false, t = 1),
            c(2, 1, Outcome.SECOND, probe = true, t = 2), // sıra ters, yine 1 kazandı: uyum
            c(3, 4, Outcome.FIRST, probe = true, t = 3), // önce 4, şimdi 3: uyumsuz
            c(5, 6, Outcome.FIRST, probe = true, t = 4), // öncülü yok: sayılmaz
        )
        assertEquals(ConsistencyResult(probes = 2, agreements = 1), Consistency.compute(history))
    }

    @Test
    fun selectorProbesPastPairsAndStaysWithinCategory() {
        val r = Random(3)
        val images = (1..10L).map {
            image(it, FloatArray(dim) { gaussian(r) }.normalized(), if (it <= 5) ImageCategory.PORTRAIT else ImageCategory.EXPLICIT)
        }
        val history = (0 until 40).map {
            ComparisonEntity(firstId = 1, secondId = 2, outcome = Outcome.FIRST, responseMillis = 0, timestamp = it.toLong())
        }

        val probe = ActiveLearningPairSelector(Random(1), probeRate = 1f).next(images, history, BayesianPreferenceModel(dim))!!
        assertTrue(probe.isConsistencyProbe)
        assertEquals(setOf(1L, 2L), setOf(probe.first.id, probe.second.id))

        val selector = ActiveLearningPairSelector(Random(2), probeRate = 0f)
        repeat(200) {
            val pair = selector.next(images, emptyList(), BayesianPreferenceModel(dim))!!
            assertEquals(pair.first.category, pair.second.category)
            assertNotEquals(pair.first.id, pair.second.id)
        }
    }
}
