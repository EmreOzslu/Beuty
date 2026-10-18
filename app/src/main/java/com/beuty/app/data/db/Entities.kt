package com.beuty.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ImageSource { LOCAL, SYNTHETIC }

/**
 * Görsel türü. Karşılaştırmalar aynı kategori içinde yapılır; aksi halde model
 * kişiyi değil görsel türünü (portre / tam boy / açık içerik) öğrenir.
 */
enum class ImageCategory { PORTRAIT, FULL_BODY, EXPLICIT, UNCATEGORIZED }

enum class Outcome { FIRST, SECOND, TIE, NEITHER }

@Entity(
    tableName = "images",
    indices = [Index(value = ["uri"], unique = true), Index("category")],
)
data class ImageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uri: String,
    val source: ImageSource,
    val category: ImageCategory = ImageCategory.UNCATEGORIZED,
    /** Kişi etiketi (opsiyonel). Aynı kişinin farklı fotoğraflarını gruplamak için. */
    val personLabel: String? = null,
    /** Embedder çıktısı; henüz hesaplanmadıysa null. */
    val embedding: FloatArray? = null,
    /** Sentetik görseller için üretici latent vektörü. */
    val latent: FloatArray? = null,
    val addedAt: Long = System.currentTimeMillis(),
    val excluded: Boolean = false,
)

@Entity(
    tableName = "comparisons",
    foreignKeys = [
        ForeignKey(entity = ImageEntity::class, parentColumns = ["id"], childColumns = ["firstId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = ImageEntity::class, parentColumns = ["id"], childColumns = ["secondId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("firstId"), Index("secondId")],
)
data class ComparisonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val firstId: Long,
    val secondId: Long,
    val outcome: Outcome,
    /** Seçime kadar geçen süre; tereddüt sinyali olarak kullanılabilir. */
    val responseMillis: Long,
    /** Tutarlılık ölçümü için daha önce sorulmuş bir çiftin tekrarı mı. */
    val isConsistencyProbe: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
)

/** Tercih modelinin serileştirilmiş durumu; tek satır tutulur. */
@Entity(tableName = "preference_state")
data class PreferenceStateEntity(
    @PrimaryKey val id: Int = 0,
    val modelVersion: Int,
    val weights: FloatArray,
    val updateCount: Int,
    val updatedAt: Long = System.currentTimeMillis(),
)
