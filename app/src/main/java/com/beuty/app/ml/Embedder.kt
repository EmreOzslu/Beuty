package com.beuty.app.ml

import android.net.Uri

/**
 * Görseli sabit boyutlu bir vektöre çevirir. Hedef uygulama: cihaz üzerinde
 * ONNX Runtime ile CLIP/SigLIP görüntü kodlayıcısı.
 */
interface Embedder {
    val dimension: Int
    suspend fun embed(imageUri: Uri): FloatArray
}

/**
 * Metni aynı uzaya çevirir; kriterleri kavram yönlerine izdüşürmek için
 * (CLIP text encoder).
 */
interface TextEmbedder {
    val dimension: Int
    suspend fun embed(text: String): FloatArray
}

/** Gerçek model bağlanana kadar yer tutucu; çağrılırsa hata verir. */
class UnavailableEmbedder(override val dimension: Int = 512) : Embedder {
    override suspend fun embed(imageUri: Uri): FloatArray =
        throw UnsupportedOperationException("Embedder henüz bağlanmadı")
}
