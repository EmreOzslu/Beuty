package com.beuty.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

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

    @Query("SELECT * FROM images WHERE embedding IS NULL AND excluded = 0")
    suspend fun getMissingEmbeddings(): List<ImageEntity>

    @Query("UPDATE images SET embedding = :embedding WHERE id = :id")
    suspend fun setEmbedding(id: Long, embedding: FloatArray)

    @Query("UPDATE images SET category = :category WHERE id = :id")
    suspend fun setCategory(id: Long, category: ImageCategory)

    @Query("UPDATE images SET excluded = :excluded WHERE id = :id")
    suspend fun setExcluded(id: Long, excluded: Boolean)

    @Query("SELECT COUNT(*) FROM images WHERE excluded = 0")
    fun observeCount(): Flow<Int>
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

@Dao
interface PreferenceStateDao {
    @Query("SELECT * FROM preference_state WHERE id = 0")
    suspend fun get(): PreferenceStateEntity?

    @Upsert
    suspend fun save(state: PreferenceStateEntity)
}
