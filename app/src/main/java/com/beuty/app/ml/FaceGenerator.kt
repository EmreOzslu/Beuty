package com.beuty.app.ml

/**
 * Sentetik yüz üretimi. Hedef: latent uzaydan örnekleme ve tercih yönünde
 * ilerleyerek "tepe noktasına" yakın yeni yüzler üretme.
 */
interface FaceGenerator {
    val isConfigured: Boolean

    /** Rastgele bir latent'ten görsel üretir; yerel dosya URI'si ve latent döner. */
    suspend fun sample(): GeneratedFace

    /** Verilen latent'ten, tercih yönünde [step] kadar ilerlenmiş görsel üretir. */
    suspend fun steer(latent: FloatArray, direction: FloatArray, step: Float): GeneratedFace
}

data class GeneratedFace(val uri: String, val latent: FloatArray)

class UnconfiguredFaceGenerator : FaceGenerator {
    override val isConfigured = false
    override suspend fun sample(): GeneratedFace =
        throw UnsupportedOperationException("Sentetik üretici yapılandırılmadı")
    override suspend fun steer(latent: FloatArray, direction: FloatArray, step: Float): GeneratedFace =
        throw UnsupportedOperationException("Sentetik üretici yapılandırılmadı")
}
