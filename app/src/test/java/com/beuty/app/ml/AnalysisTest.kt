package com.beuty.app.ml

import com.beuty.app.data.db.ExcludeReason
import com.beuty.app.data.db.ImageCategory
import com.beuty.app.data.db.ImageEntity
import com.beuty.app.data.db.ImageSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AnalysisTest {
    private val dim = 512

    private fun randomUnit(r: Random) = FloatArray(dim) { r.nextGaussian() }.normalized()

    @Test
    fun hiddenPatternRanksFirstAndIsConfident() = runBlocking {
        val r = Random(5)
        val conceptVectors = List(900) { randomUnit(r) }
        val bank = ConceptBank(conceptVectors.indices.map { Concept("Test", "c$it", "p$it") }, conceptVectors)
        // Görseller örüntü 0 yönünde değişkenlik içeriyor; tercih tam olarak o yön.
        val images = (1..300L).map { id ->
            val e = randomUnit(r).also { v -> val a = r.nextGaussian() * 0.5f; for (i in v.indices) v[i] += a * conceptVectors[0][i] }
            ImageEntity(id = id, uri = "$id", source = ImageSource.DATASET, category = ImageCategory.PORTRAIT, embedding = e.normalized())
        }
        val mean = conceptVectors[0].copyOf()
        val samples = List(16) { FloatArray(dim) { i -> mean[i] + 0.02f * r.nextGaussian() } }

        val analysis = PreferenceAnalyzer { bank }.analyze(images, samples)

        val top = analysis.attracting.first()
        assertEquals("c0", top.concept.label)
        assertTrue(top.correlation > 0.9f)
        assertTrue(top.confident)
        assertTrue(analysis.attracting.size <= 400 && analysis.repelling.size <= 400)
        assertTrue(analysis.attracting.all { it.correlation > 0 })
        assertTrue(analysis.repelling.all { it.correlation < 0 })
        assertEquals(300, analysis.archetypes.sumOf { it.size })
        assertTrue(analysis.archetypes.zipWithNext().all { (a, b) -> a.score >= b.score })
    }

    @Test
    fun uncertainPosteriorIsNotConfident() = runBlocking {
        val r = Random(6)
        val conceptVectors = List(50) { randomUnit(r) }
        val bank = ConceptBank(conceptVectors.indices.map { Concept("Test", "c$it", "p$it") }, conceptVectors)
        val images = (1..100L).map { ImageEntity(id = it, uri = "$it", source = ImageSource.LOCAL, embedding = randomUnit(r)) }
        // Sıfıra yakın ortalama, büyük varyans: model hiçbir şey öğrenmemiş.
        val samples = List(32) { FloatArray(dim) { 0.001f * r.nextGaussian() + r.nextGaussian() } }

        val analysis = PreferenceAnalyzer { bank }.analyze(images, samples)
        assertFalse((analysis.attracting + analysis.repelling).any { it.confident })
    }

    @Test
    fun filterBankRejectsByFirstMatchingFilter() {
        val woman = FloatArray(dim).also { it[0] = 1f }
        val man = FloatArray(dim).also { it[1] = 1f }
        val adult = FloatArray(dim).also { it[2] = 1f }
        val child = FloatArray(dim).also { it[3] = 1f }
        val bank = FilterBank(
            logitScale = 100f,
            filters = listOf(
                FilterVector(ExcludeReason.MALE, woman, man, 0.5f),
                FilterVector(ExcludeReason.MINOR, adult, child, 0.3f),
            ),
        )
        assertNull(bank.reasonFor(floatArrayOf(0.7f, 0f, 0.7f, 0f).copyOf(dim)))
        assertEquals(ExcludeReason.MALE, bank.reasonFor(floatArrayOf(0f, 0.7f, 0.7f, 0f).copyOf(dim)))
        assertEquals(ExcludeReason.MINOR, bank.reasonFor(floatArrayOf(0.7f, 0f, 0f, 0.7f).copyOf(dim)))
        // Kararsız (eşit) durumda hassas MINOR eşiği (0.3) reddeder.
        assertEquals(ExcludeReason.MINOR, bank.reasonFor(floatArrayOf(0.6f, 0f, 0.5f, 0.5f).copyOf(dim)))
    }
}
