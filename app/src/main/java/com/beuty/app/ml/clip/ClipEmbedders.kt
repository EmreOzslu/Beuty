package com.beuty.app.ml.clip

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.net.Uri
import com.beuty.app.ml.Embedder
import com.beuty.app.ml.TextEmbedder
import com.beuty.app.ml.normalized
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.nio.LongBuffer

private const val CLIP_DIMENSION = 512

/** ONNX oturumunu ilk kullanımda açar; oturum thread-safe değil, tek tek çalıştırır. */
private class LazySession(private val file: () -> File) {
    private val env = OrtEnvironment.getEnvironment()
    private var session: OrtSession? = null
    private val mutex = Mutex()

    suspend fun <T> use(block: (OrtEnvironment, OrtSession) -> T): T = mutex.withLock {
        val s = session ?: env.createSession(file().path, OrtSession.SessionOptions()).also { session = it }
        block(env, s)
    }
}

private fun OrtSession.Result.embedding(name: String): FloatArray {
    val value = get(name).orElse(null) ?: get(0)
    @Suppress("UNCHECKED_CAST")
    return (value.value as Array<FloatArray>)[0]
}

class ClipImageEmbedder(
    private val context: Context,
    store: ClipModelStore,
) : Embedder {
    override val dimension = CLIP_DIMENSION
    private val session = LazySession { store.visionModel }

    override suspend fun embed(imageUri: Uri): FloatArray = withContext(Dispatchers.Default) {
        val pixels = ClipPreprocessor.load(context, imageUri)
        val size = ClipPreprocessor.SIZE.toLong()
        session.use { env, s ->
            val inputName = if ("pixel_values" in s.inputNames) "pixel_values" else s.inputNames.first()
            OnnxTensor.createTensor(env, pixels, longArrayOf(1, 3, size, size)).use { input ->
                s.run(mapOf(inputName to input)).use { it.embedding("image_embeds") }
            }
        }.normalized()
    }
}

class ClipTextEmbedder(private val store: ClipModelStore) : TextEmbedder {
    override val dimension = CLIP_DIMENSION
    private val session = LazySession { store.textModel }
    private var tokenizer: ClipTokenizer? = null
    private val cache = HashMap<String, FloatArray>()
    private val mutex = Mutex()

    override suspend fun embed(text: String): FloatArray = withContext(Dispatchers.Default) {
        mutex.withLock { cache[text] } ?: compute(text).also { mutex.withLock { cache[text] = it } }
    }

    private suspend fun compute(text: String): FloatArray {
        val ids = tokenizer().encode(text)
        val shape = longArrayOf(1, ids.size.toLong())
        return session.use { env, s ->
            val inputs = buildMap {
                put("input_ids", OnnxTensor.createTensor(env, LongBuffer.wrap(ids), shape))
                if ("attention_mask" in s.inputNames) {
                    put("attention_mask", OnnxTensor.createTensor(env, LongBuffer.wrap(LongArray(ids.size) { 1L }), shape))
                }
            }
            try {
                s.run(inputs).use { it.embedding("text_embeds") }
            } finally {
                inputs.values.forEach { it.close() }
            }
        }.normalized()
    }

    private suspend fun tokenizer(): ClipTokenizer = mutex.withLock {
        tokenizer ?: run {
            val vocabJson = JSONObject(store.vocab.readText())
            val encoder = buildMap { vocabJson.keys().forEach { put(it, vocabJson.getInt(it)) } }
            ClipTokenizer(encoder, store.merges.readLines())
        }.also { tokenizer = it }
    }
}
