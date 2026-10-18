package com.beuty.app.ml

data class Concept(val label: String, val prompt: String)

/** [score]: kavram ile tercih skoru arasındaki korelasyon, -1..1. */
data class ConceptScore(val concept: String, val score: Float)

/**
 * Kriter profili. Her kavram için kütüphanedeki görsellerin o kavrama CLIP benzerliği
 * ile tercih skorları arasındaki korelasyonu hesaplar. Tercih vektörünü doğrudan metin
 * vektörüne izdüşürmek yerine bunu yapmak CLIP'in görüntü-metin boşluğundan etkilenmez.
 */
class ConceptProfiler(
    private val textEmbedder: TextEmbedder,
    private val concepts: List<Concept> = DefaultConcepts.all,
) {
    suspend fun profile(images: List<FloatArray>, scores: FloatArray): List<ConceptScore> =
        concepts.map { concept ->
            val direction = textEmbedder.embed(concept.prompt)
            val similarity = FloatArray(images.size) { dot(images[it], direction) }
            ConceptScore(concept.label, pearson(similarity, scores))
        }.sortedByDescending { it.score }
}

object DefaultConcepts {
    val all = listOf(
        Concept("Koyu saç", "a photo of a woman with dark hair"),
        Concept("Sarı saç", "a photo of a woman with blonde hair"),
        Concept("Kızıl saç", "a photo of a woman with red hair"),
        Concept("Kısa saç", "a photo of a woman with short hair"),
        Concept("Uzun dalgalı saç", "a photo of a woman with long wavy hair"),
        Concept("Çil", "a photo of a woman with freckles"),
        Concept("Keskin çene hattı", "a photo of a woman with a sharp jawline"),
        Concept("Yuvarlak yüz", "a photo of a woman with a soft round face"),
        Concept("Belirgin elmacık", "a photo of a woman with high cheekbones"),
        Concept("Dolgun dudak", "a photo of a woman with full lips"),
        Concept("İri göz", "a photo of a woman with large eyes"),
        Concept("Kalın kaş", "a photo of a woman with thick eyebrows"),
        Concept("Bronz ten", "a photo of a woman with tanned skin"),
        Concept("Açık ten", "a photo of a woman with pale skin"),
        Concept("Doğal / makyajsız", "a photo of a woman with a natural look and no makeup"),
        Concept("Yoğun makyaj", "a photo of a woman with heavy makeup"),
        Concept("Sıcak gülümseme", "a photo of a woman with a warm smile"),
        Concept("Ciddi, yoğun bakış", "a photo of a woman with a serious intense gaze"),
        Concept("Masum ifade", "a photo of a woman with an innocent look"),
        Concept("Baştan çıkarıcı ifade", "a photo of a woman with a seductive look"),
        Concept("Genç görünüm", "a photo of a young woman"),
        Concept("Olgun görünüm", "a photo of a mature woman"),
        Concept("Gözlük", "a photo of a woman wearing glasses"),
    )
}
