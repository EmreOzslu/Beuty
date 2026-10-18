package com.beuty.app.ml

import android.net.Uri

/** Görseli L2-normalize edilmiş sabit boyutlu bir vektöre çevirir (CLIP görüntü kodlayıcısı). */
interface Embedder {
    val dimension: Int
    suspend fun embed(imageUri: Uri): FloatArray
}

/** Metni aynı uzaya çevirir (CLIP metin kodlayıcısı); kavram profili ve cinsiyet filtresi için. */
interface TextEmbedder {
    val dimension: Int
    suspend fun embed(text: String): FloatArray
}
