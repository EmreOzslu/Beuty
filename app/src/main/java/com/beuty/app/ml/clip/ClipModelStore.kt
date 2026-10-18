package com.beuty.app.ml.clip

import android.content.Context
import com.beuty.app.data.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * CLIP ViT-B/32 (ONNX, quantized) dosyalarını hazırlar: APK'ya gömülüyse (CI build)
 * assets'ten kopyalar, değilse Hugging Face'ten indirir. CI build'de yalnızca görüntü
 * modeli gömülüdür; metin vektörleri önceden hesaplandığı için metin modeli sadece
 * gömülü vektörler yoksa (yerel build) indirilir.
 */
class ClipModelStore(private val context: Context) {
    private val dir = File(context.filesDir, "clip").apply { mkdirs() }

    val visionModel: File get() = File(dir, "vision_model_quantized.onnx")
    val textModel: File get() = File(dir, "text_model_quantized.onnx")
    val vocab: File get() = File(dir, "vocab.json")
    val merges: File get() = File(dir, "merges.txt")

    private val visionFiles = listOf("onnx/vision_model_quantized.onnx" to visionModel)
    private val textFiles = listOf(
        "onnx/text_model_quantized.onnx" to textModel,
        "vocab.json" to vocab,
        "merges.txt" to merges,
    )

    suspend fun ensureVision(onProgress: (Float) -> Unit) = ensure(visionFiles, onProgress)

    suspend fun ensureText(onProgress: (Float) -> Unit) = ensure(textFiles, onProgress)

    private suspend fun ensure(files: List<Pair<String, File>>, onProgress: (Float) -> Unit) = withContext(Dispatchers.IO) {
        files.forEachIndexed { index, (path, file) ->
            if (!file.exists() && !copyFromAssets(file)) {
                Http.download("$BASE_URL/$path", file) { onProgress((index + it) / files.size) }
            }
        }
        onProgress(1f)
    }

    private fun copyFromAssets(target: File): Boolean {
        val partial = File(target.parentFile, target.name + ".part")
        return try {
            context.assets.open("clip/${target.name}").use { input ->
                partial.outputStream().use { input.copyTo(it) }
            }
            partial.renameTo(target)
        } catch (e: IOException) {
            false
        }
    }

    private companion object {
        const val BASE_URL = "https://huggingface.co/Xenova/clip-vit-base-patch32/resolve/main"
    }
}
