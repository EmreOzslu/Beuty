package com.beuty.app.data.repo

import com.beuty.app.data.db.ComparisonDao
import com.beuty.app.data.db.ComparisonEntity
import kotlinx.coroutines.flow.Flow

class ComparisonRepository(private val comparisonDao: ComparisonDao) {
    val count: Flow<Int> = comparisonDao.observeCount()

    suspend fun record(comparison: ComparisonEntity): Long = comparisonDao.insert(comparison)

    suspend fun recent(limit: Int): List<ComparisonEntity> = comparisonDao.getRecent(limit)

    suspend fun all(): List<ComparisonEntity> = comparisonDao.getAll()
}
