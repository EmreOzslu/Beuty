package com.beuty.app.ml

import com.beuty.app.data.db.ImageEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * [correlation]: kütüphanedeki görsellerin bu örüntüye CLIP benzerliği ile tercih skorun
 * arasındaki korelasyonun posterior beklentisi. [uncertainty]: posterior örnekleri arasındaki
 * standart sapma; model az veriyle eğitildiyse büyüktür.
 */
data class PatternScore(val concept: Concept, val correlation: Float, val uncertainty: Float) {
    /** Korelasyon belirsizliğin iki katından büyükse işaret (çekme/itme) güvenilir sayılır. */
    val confident: Boolean get() = abs(correlation) > 2 * uncertainty
}

/** Görsellerin kendiliğinden oluşan kümesi; [score] kümenin ortalama standart tercih skoru. */
data class Archetype(
    val label: String,
    val size: Int,
    val score: Float,
    val representatives: List<ImageEntity>,
)

data class PreferenceAnalysis(
    val attracting: List<PatternScore>,
    val repelling: List<PatternScore>,
    val archetypes: List<Archetype>,
)

/**
 * Örüntü ve arketip analizi. Pahalı kısımlar (görsel × örüntü benzerlik matrisi, k-means)
 * görsel kümesi değişmedikçe önbellekte kalır; her seçimden sonra sadece skorlar yeniden
 * hesaplanır (N × C işlem).
 */
class PreferenceAnalyzer(private val conceptBank: suspend () -> ConceptBank) {
    private class Cache(
        val imageIds: List<Long>,
        val concepts: List<Concept>,
        /** Satır n, sütun c: görsel n'nin örüntü c'ye benzerliği, sütun bazında standartlaştırılmış. */
        val z: FloatArray,
        val assignment: IntArray,
        val archetypeLabels: List<String>,
        val representatives: List<List<Int>>,
    )

    private val mutex = Mutex()
    private var cache: Cache? = null

    /**
     * [sampledWeights]: tercih vektörünün posterior örnekleri. Korelasyon ölçekten bağımsız
     * olduğu için tek bir nokta tahmini kullanmak yanıltır (model hiçbir şey öğrenmemişken de
     * rastgele yön bazı örüntülerle korelasyon verir). Bunun yerine posterior beklentisi alınır:
     * belirsizken örnekler her yöne dağılır ve ortalama sıfıra çekilir.
     */
    suspend fun analyze(
        images: List<ImageEntity>,
        sampledWeights: List<FloatArray>,
    ): PreferenceAnalysis = withContext(Dispatchers.Default) {
        require(sampledWeights.isNotEmpty())
        val c = mutex.withLock { cacheFor(images) }
        val n = images.size
        val k = c.concepts.size
        val clusterCount = c.representatives.size

        val sum = DoubleArray(k)
        val sumSq = DoubleArray(k)
        val clusterScore = DoubleArray(clusterCount)
        val clusterSize = IntArray(clusterCount)
        for (i in 0 until n) clusterSize[c.assignment[i]]++

        for (w in sampledWeights) {
            coroutineContext.ensureActive()
            val u = standardized(FloatArray(n) { dot(w, images[it].embedding!!) })
            val corr = correlations(c, u)
            for (j in 0 until k) {
                sum[j] += corr[j]
                sumSq[j] += corr[j] * corr[j]
            }
            for (i in 0 until n) clusterScore[c.assignment[i]] += u[i]
        }

        val s = sampledWeights.size
        val patterns = (0 until k).map { j ->
            val mean = sum[j] / s
            val sd = sqrt((sumSq[j] / s - mean * mean).coerceAtLeast(0.0))
            PatternScore(c.concepts[j], mean.toFloat(), sd.toFloat())
        }
        val archetypes = (0 until clusterCount)
            .filter { clusterSize[it] > 0 }
            .map { cl ->
                Archetype(
                    label = c.archetypeLabels[cl],
                    size = clusterSize[cl],
                    score = (clusterScore[cl] / (clusterSize[cl] * s)).toFloat(),
                    representatives = c.representatives[cl].map { images[it] },
                )
            }
            .sortedByDescending { it.score }

        PreferenceAnalysis(
            attracting = patterns.filter { it.correlation > 0 }.sortedByDescending { it.correlation }.take(LIST_SIZE),
            repelling = patterns.filter { it.correlation < 0 }.sortedBy { it.correlation }.take(LIST_SIZE),
            archetypes = archetypes,
        )
    }

    /** corr_c = Zᵀu / n; u standartlaştırılmış skor vektörü. */
    private fun correlations(c: Cache, u: FloatArray): FloatArray {
        val n = u.size
        val k = c.concepts.size
        val acc = FloatArray(k)
        for (i in 0 until n) {
            val ui = u[i]
            val row = i * k
            for (j in 0 until k) acc[j] += c.z[row + j] * ui
        }
        for (j in 0 until k) acc[j] /= n
        return acc
    }

    private suspend fun cacheFor(images: List<ImageEntity>): Cache {
        val ids = images.map { it.id }
        cache?.takeIf { it.imageIds == ids }?.let { return it }

        val bank = conceptBank()
        val n = images.size
        val k = bank.concepts.size
        val z = FloatArray(n * k)
        for (i in 0 until n) {
            coroutineContext.ensureActive()
            val e = images[i].embedding!!
            for (j in 0 until k) z[i * k + j] = dot(e, bank.vectors[j])
        }
        for (j in 0 until k) {
            var mean = 0.0
            for (i in 0 until n) mean += z[i * k + j]
            mean /= n
            var variance = 0.0
            for (i in 0 until n) {
                val d = z[i * k + j] - mean
                variance += d * d
            }
            val sd = sqrt(variance / n).takeIf { it > 0 } ?: 1.0
            for (i in 0 until n) z[i * k + j] = ((z[i * k + j] - mean) / sd).toFloat()
        }

        val clusters = kMeans(images.map { it.embedding!! }, (n / IMAGES_PER_CLUSTER).coerceIn(2, MAX_CLUSTERS))
        val labels = clusters.members.map { members -> labelFor(members, z, k, bank.concepts) }
        return Cache(ids, bank.concepts, z, clusters.assignment, labels, clusters.representatives).also { cache = it }
    }

    /** Kümeyi ortalamadan en çok ayıran iki tekil (kombinasyon olmayan) örüntüyle adlandırır. */
    private fun labelFor(members: List<Int>, z: FloatArray, k: Int, concepts: List<Concept>): String {
        if (members.isEmpty()) return "—"
        val meanZ = FloatArray(k)
        for (i in members) for (j in 0 until k) meanZ[j] += z[i * k + j]
        return (0 until k)
            .filter { concepts[it].category in SINGLE_CATEGORIES }
            .sortedByDescending { meanZ[it] }
            .map { concepts[it].label }
            .distinct()
            .take(2)
            .joinToString(" · ")
    }

    private class Clusters(val assignment: IntArray, val members: List<List<Int>>, val representatives: List<List<Int>>)

    /** Kosinüs k-means (vektörler normalize), k-means++ başlangıç, sabit tohum: aynı veri aynı kümeler. */
    private suspend fun kMeans(vectors: List<FloatArray>, k: Int): Clusters {
        val random = Random(KMEANS_SEED)
        val n = vectors.size
        val centroids = mutableListOf(vectors[random.nextInt(n)])
        val distance = DoubleArray(n) { 1.0 - dot(vectors[it], centroids[0]) }
        while (centroids.size < k) {
            val total = distance.sum()
            var r = random.nextDouble() * total
            var pick = n - 1
            for (i in 0 until n) {
                r -= distance[i]
                if (r <= 0) {
                    pick = i
                    break
                }
            }
            centroids += vectors[pick]
            for (i in 0 until n) distance[i] = minOf(distance[i], 1.0 - dot(vectors[i], vectors[pick]))
        }

        val assignment = IntArray(n)
        repeat(KMEANS_ITERATIONS) {
            coroutineContext.ensureActive()
            for (i in 0 until n) assignment[i] = centroids.indices.maxBy { dot(vectors[i], centroids[it]) }
            for (cl in 0 until k) {
                val sum = FloatArray(vectors[0].size)
                var count = 0
                for (i in 0 until n) if (assignment[i] == cl) {
                    count++
                    val v = vectors[i]
                    for (d in sum.indices) sum[d] += v[d]
                }
                if (count > 0) centroids[cl] = sum.normalized()
            }
        }

        val members = (0 until k).map { cl -> (0 until n).filter { assignment[it] == cl } }
        val representatives = members.mapIndexed { cl, m ->
            m.sortedByDescending { dot(vectors[it], centroids[cl]) }.take(REPRESENTATIVES)
        }
        return Clusters(assignment, members, representatives)
    }

    private fun standardized(x: FloatArray): FloatArray {
        val mean = x.average()
        val sd = sqrt(x.sumOf { (it - mean) * (it - mean) } / x.size).takeIf { it > 0 } ?: 1.0
        return FloatArray(x.size) { ((x[it] - mean) / sd).toFloat() }
    }

    private companion object {
        const val LIST_SIZE = 400
        const val IMAGES_PER_CLUSTER = 25
        const val MAX_CLUSTERS = 24
        const val KMEANS_ITERATIONS = 15
        const val KMEANS_SEED = 42
        const val REPRESENTATIVES = 3
        val SINGLE_CATEGORIES = setOf(
            "Saç rengi", "Saç uzunluğu", "Saç dokusu", "Saç stili", "Göz", "Kaş", "Yüz şekli",
            "Yüz yapısı", "Burun", "Dudak", "Ten", "Cilt detayı", "Makyaj", "İfade", "Tarz", "Vücut",
        )
    }
}
