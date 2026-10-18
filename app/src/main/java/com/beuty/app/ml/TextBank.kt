package com.beuty.app.ml

import android.content.Context
import com.beuty.app.data.db.ExcludeReason
import com.beuty.app.ml.clip.ClipModelStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Örüntü ve filtre prompt'larının metin vektörleri. Sırasıyla: APK'ya gömülü
 * (CI'da hesaplanmış) dosya, önceki hesaplamanın önbelleği, cihazda CLIP metin modeliyle hesaplama.
 */
class TextBank(
    context: Context,
    private val store: ClipModelStore,
    private val textEmbedder: TextEmbedder,
) {
    private val assets = context.assets
    private val cacheDir = File(context.filesDir, "text").apply { mkdirs() }
    private val mutex = Mutex()
    private var concepts: ConceptBank? = null
    private var filters: FilterBank? = null

    suspend fun concepts(): ConceptBank = mutex.withLock {
        concepts ?: loadConcepts().also { concepts = it }
    }

    suspend fun filters(): FilterBank = mutex.withLock {
        filters ?: loadFilters().also { filters = it }
    }

    private suspend fun loadConcepts(): ConceptBank {
        val json = JSONArray(readAsset("concepts.json"))
        val items = (0 until json.length()).map {
            val o = json.getJSONObject(it)
            Concept(o.getString("category"), o.getString("label"), o.getString("prompt"))
        }
        return ConceptBank(items, vectors("concepts", items.map { it.prompt }))
    }

    private suspend fun loadFilters(): FilterBank {
        val json = JSONObject(readAsset("filters.json"))
        val specs = json.getJSONArray("filters").let { arr -> (0 until arr.length()).map { arr.getJSONObject(it) } }
        val prompts = specs.flatMap { it.strings("keep") + it.strings("reject") }
        val vectors = vectors("filters", prompts)

        var row = 0
        val filters = specs.map { spec ->
            val keep = vectors.subList(row, row + spec.strings("keep").size).also { row += it.size }
            val reject = vectors.subList(row, row + spec.strings("reject").size).also { row += it.size }
            FilterVector(
                reason = ExcludeReason.valueOf(spec.getString("reason")),
                keep = mean(keep).normalized(),
                reject = mean(reject).normalized(),
                threshold = spec.getDouble("threshold").toFloat(),
            )
        }
        return FilterBank(json.getDouble("logitScale").toFloat(), filters)
    }

    private suspend fun vectors(name: String, prompts: List<String>): List<FloatArray> = withContext(Dispatchers.IO) {
        val bundled = try {
            assets.open("text/$name.f32").use { it.readBytes() }
        } catch (e: IOException) {
            null
        }
        bundled?.let { decode(it, prompts.size) }?.let { return@withContext it }

        // Prompt listesi değişirse eski önbellek kullanılmasın.
        val cache = File(cacheDir, "$name-${prompts.hashCode()}.f32")
        if (cache.exists()) decode(cache.readBytes(), prompts.size)?.let { return@withContext it }

        store.ensureText {}
        val computed = prompts.map { textEmbedder.embed(it) }
        val buffer = ByteBuffer.allocate(computed.size * DIM * Float.SIZE_BYTES).order(ByteOrder.LITTLE_ENDIAN)
        val floats = buffer.asFloatBuffer()
        computed.forEach { floats.put(it) }
        cache.writeBytes(buffer.array())
        computed
    }

    /** Boyut uyuşmazsa (eski/bozuk dosya) null. */
    private fun decode(bytes: ByteArray, count: Int): List<FloatArray>? {
        if (bytes.size != count * DIM * Float.SIZE_BYTES) return null
        val floats = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
        return List(count) { FloatArray(DIM).also { row -> floats.get(row) } }
    }

    private fun readAsset(name: String) = assets.open(name).use { it.readBytes().decodeToString() }

    private fun JSONObject.strings(key: String): List<String> =
        getJSONArray(key).let { arr -> (0 until arr.length()).map { arr.getString(it) } }

    private fun mean(vectors: List<FloatArray>): FloatArray =
        FloatArray(DIM) { i -> vectors.sumOf { it[i].toDouble() }.toFloat() / vectors.size }

    private companion object {
        const val DIM = 512
    }
}
