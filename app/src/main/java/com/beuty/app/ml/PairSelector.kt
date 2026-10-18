package com.beuty.app.ml

import com.beuty.app.data.db.ComparisonEntity
import com.beuty.app.data.db.ImageEntity
import com.beuty.app.data.db.Outcome
import kotlin.random.Random

data class ImagePair(
    val first: ImageEntity,
    val second: ImageEntity,
    val isConsistencyProbe: Boolean = false,
)

/** Sıradaki karşılaştırılacak çifti seçer. Çiftler her zaman aynı kategoriden gelir. */
interface PairSelector {
    fun next(candidates: List<ImageEntity>, history: List<ComparisonEntity>, model: PreferenceModel): ImagePair?
}

/**
 * Aktif öğrenme: rastgele örneklenen aday çiftler arasından beklenen bilgi kazancı
 * en yüksek olanı seçer (p(1-p) · varyans, az gösterilen görsellere hafif bonus).
 * Belirli oranda geçmiş bir kararı tekrar sorar (tutarlılık ölçümü) ve keşif için rastgele çift gösterir.
 */
class ActiveLearningPairSelector(
    private val random: Random = Random.Default,
    private val probeRate: Float = 0.08f,
    private val exploreRate: Float = 0.1f,
    private val sampleSize: Int = 300,
) : PairSelector {

    override fun next(candidates: List<ImageEntity>, history: List<ComparisonEntity>, model: PreferenceModel): ImagePair? {
        if (history.size >= MIN_HISTORY_FOR_PROBES && random.nextFloat() < probeRate) {
            probe(candidates.associateBy { it.id }, history)?.let { return it }
        }

        val embedded = candidates.filter { it.embedding != null }
        val learning = embedded.size >= 2
        val groups = (if (learning) embedded else candidates)
            .groupBy { it.category }.values.filter { it.size >= 2 }
        if (groups.isEmpty()) return null
        if (!learning || random.nextFloat() < exploreRate) return samplePair(groups)

        val shown = HashMap<Long, Int>()
        history.forEach {
            shown.merge(it.firstId, 1, Int::plus)
            shown.merge(it.secondId, 1, Int::plus)
        }

        var best: ImagePair? = null
        var bestScore = -1.0
        repeat(sampleSize) {
            val pair = samplePair(groups)
            val prediction = model.predict(pair.first.embedding!!, pair.second.embedding!!)
            val p = prediction.probabilityFirstWins.toDouble()
            val seen = (shown[pair.first.id] ?: 0) + (shown[pair.second.id] ?: 0)
            val score = p * (1 - p) * prediction.variance * (1.0 + 1.0 / (1 + seen))
            if (score > bestScore) {
                bestScore = score
                best = pair
            }
        }
        return best
    }

    /** Son kararlardan olmayan, net (FIRST/SECOND) bir geçmiş kararı rastgele sırayla tekrar sorar. */
    private fun probe(byId: Map<Long, ImageEntity>, history: List<ComparisonEntity>): ImagePair? {
        val eligible = history
            .sortedBy { it.timestamp }
            .dropLast(PROBE_MIN_AGE)
            .filter {
                !it.isConsistencyProbe &&
                    (it.outcome == Outcome.FIRST || it.outcome == Outcome.SECOND) &&
                    it.firstId in byId && it.secondId in byId
            }
        if (eligible.isEmpty()) return null
        val past = eligible.random(random)
        val (a, b) = listOf(byId.getValue(past.firstId), byId.getValue(past.secondId)).shuffled(random)
        return ImagePair(a, b, isConsistencyProbe = true)
    }

    /** Grup büyüklüğüyle orantılı bir kategori seçip içinden iki farklı görsel alır. */
    private fun samplePair(groups: List<List<ImageEntity>>): ImagePair {
        var pick = random.nextInt(groups.sumOf { it.size })
        val group = groups.first { pick -= it.size; pick < 0 }
        val i = random.nextInt(group.size)
        var j = random.nextInt(group.size - 1)
        if (j >= i) j++
        return ImagePair(group[i], group[j])
    }

    private companion object {
        const val MIN_HISTORY_FOR_PROBES = 30
        const val PROBE_MIN_AGE = 20
    }
}
