package com.beuty.app.ml.clip

import android.content.Context
import com.beuty.app.data.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** CLIP ViT-B/32 (ONNX, quantized) dosyalarını ilk kullanımda indirir ve saklar. */
class ClipModelStore(context: Context) {
    private val dir = File(context.filesDir, "clip").apply { mkdirs() }

    val visionModel: File get() = File(dir, "vision_model_quantized.onnx")
    val textModel: File get() = File(dir, "text_model_quantized.onnx")
    val vocab: File get() = File(dir, "vocab.json")
    val merges: File get() = File(dir, "merges.txt")

    private val remote = listOf(
        "onnx/vision_model_quantized.onnx" to visionModel,
        "onnx/text_model_quantized.onnx" to textModel,
        "vocab.json" to vocab,
        "merges.txt" to merges,
    )

    val isReady: Boolean get() = remote.all { it.second.exists() }

    suspend fun ensureDownloaded(onProgress: (Float) -> Unit) = withContext(Dispatchers.IO) {
        remote.forEachIndexed { index, (path, file) ->
            if (!file.exists()) {
                Http.download("$BASE_URL/$path", file) { onProgress((index + it) / remote.size) }
            }
        }
        onProgress(1f)
    }

    private companion object {
        const val BASE_URL = "https://huggingface.co/Xenova/clip-vit-base-patch32/resolve/main"
    }
}
