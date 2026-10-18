package com.beuty.app.ml

import com.beuty.app.data.db.ComparisonEntity
import com.beuty.app.data.db.ImageEntity

data class ImagePair(
    val first: ImageEntity,
    val second: ImageEntity,
    val isConsistencyProbe: Boolean = false,
)

/**
 * Sıradaki karşılaştırılacak çifti seçer.
 * Hedef uygulama: modelin en belirsiz olduğu çiftler (active learning) +
 * belirli oranda geçmiş çiftlerin tekrarı (tutarlılık ölçümü).
 */
interface PairSelector {
    fun next(candidates: List<ImageEntity>, history: List<ComparisonEntity>): ImagePair?
}

/** İskelet için: aynı kategoriden rastgele iki görsel. */
class RandomPairSelector(private val random: kotlin.random.Random = kotlin.random.Random) : PairSelector {
    override fun next(candidates: List<ImageEntity>, history: List<ComparisonEntity>): ImagePair? {
        val byCategory = candidates.groupBy { it.category }.values.filter { it.size >= 2 }
        if (byCategory.isEmpty()) return null
        val pool = byCategory.random(random)
        val (a, b) = pool.shuffled(random).take(2)
        return ImagePair(a, b)
    }
}
