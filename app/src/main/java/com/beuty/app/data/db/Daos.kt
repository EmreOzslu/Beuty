package com.beuty.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class ReasonCount(val reason: ExcludeReason?, val count: Int)

@Dao
interface ImageDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(images: List<ImageEntity>): List<Long>

    @Query("SELECT * FROM images WHERE excluded = 0 ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<ImageEntity>>

    @Query("SELECT * FROM images WHERE excluded = 0 AND (:category IS NULL OR category = :category)")
    suspend fun getActive(category: ImageCategory?): List<ImageEntity>

    @Query("SELECT * FROM images WHERE id = :id")
    suspend fun getById(id: Long): ImageEntity?

    /** Çıkarılmış görseller dahil: eski karşılaştırmalar model yeniden kurulurken kullanılır. */
    @Query("SELECT * FROM images WHERE embedding IS NOT NULL")
    suspend fun getEmbedded(): List<ImageEntity>

    @Query("SELECT * FROM images WHERE embedding IS NOT NULL AND excluded = 0")
    suspend fun getEmbeddedActive(): List<ImageEntity>

    @Query("SELECT * FROM images WHERE embedding IS NULL AND excluded = 0")
    suspend fun getMissingEmbeddings(): List<ImageEntity>

    @Query("UPDATE images SET embedding = :embedding WHERE id = :id")
    suspend fun setEmbedding(id: Long, embedding: FloatArray)

    @Query("UPDATE images SET category = :category WHERE id = :id")
    suspend fun setCategory(id: Long, category: ImageCategory)

    @Query("UPDATE images SET excluded = 1, excludeReason = :reason WHERE id = :id")
    suspend fun exclude(id: Long, reason: ExcludeReason)

    @Query("UPDATE images SET excluded = 0, excludeReason = NULL WHERE id = :id")
    suspend fun restore(id: Long)

    /**
     * Filtre kuralları değişince yeniden değerlendirilecekler: aktif olanlar ve otomatik
     * ayıklananlar. Kullanıcının çıkardıkları, okunamayanlar ve sebebi kaydedilmemiş eski
     * (v1 veritabanı) ayıklamalar dokunulmaz; sonuncular kullanıcı kararı da olabilir.
     */
    @Query(
        "SELECT * FROM images WHERE embedding IS NOT NULL AND " +
            "(excluded = 0 OR excludeReason NOT IN ('USER', 'UNREADABLE'))",
    )
    suspend fun getRefilterCandidates(): List<ImageEntity>

    @Query("SELECT excludeReason AS reason, COUNT(*) AS count FROM images WHERE excluded = 1 GROUP BY excludeReason")
    fun observeExclusionStats(): Flow<List<ReasonCount>>

    @Query("SELECT COUNT(*) FROM images WHERE excluded = 0")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM images WHERE excluded = 0")
    suspend fun countActive(): Int

    @Query("SELECT COUNT(*) FROM images WHERE excluded = 0 AND embedding IS NOT NULL")
    suspend fun countEmbeddedActive(): Int
}

@Dao
interface ComparisonDao {
    @Insert
    suspend fun insert(comparison: ComparisonEntity): Long

    @Query("SELECT * FROM comparisons ORDER BY timestamp ASC")
    suspend fun getAll(): List<ComparisonEntity>

    @Query("SELECT * FROM comparisons WHERE isConsistencyProbe = 0 ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<ComparisonEntity>

    @Query("SELECT COUNT(*) FROM comparisons")
    fun observeCount(): Flow<Int>
}
