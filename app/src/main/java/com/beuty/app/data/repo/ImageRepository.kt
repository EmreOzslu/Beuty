package com.beuty.app.data.repo

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.beuty.app.data.db.ExcludeReason
import com.beuty.app.data.db.ImageCategory
import com.beuty.app.data.db.ImageDao
import com.beuty.app.data.db.ImageEntity
import com.beuty.app.data.db.ImageSource
import com.beuty.app.data.db.ReasonCount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class ImageRepository(
    private val context: Context,
    private val imageDao: ImageDao,
) {
    val images: Flow<List<ImageEntity>> = imageDao.observeAll()
    val count: Flow<Int> = imageDao.observeCount()

    /**
     * SAF ile seçilen klasörü (alt klasörler dahil) tarar. Alt klasör adı
     * kategori adıyla eşleşirse (portrait, full_body, explicit) o kategori atanır.
     * Eklenen yeni görsel sayısını döner.
     */
    suspend fun importFolder(treeUri: Uri): Int = withContext(Dispatchers.IO) {
        context.contentResolver.takePersistableUriPermission(
            treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
        val root = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext 0
        val found = mutableListOf<ImageEntity>()
        collect(root, ImageCategory.UNCATEGORIZED, found)
        imageDao.insertAll(found).count { it != -1L }
    }

    private fun collect(dir: DocumentFile, category: ImageCategory, out: MutableList<ImageEntity>) {
        for (file in dir.listFiles()) {
            when {
                file.isDirectory -> collect(file, categoryFor(file.name) ?: category, out)
                file.type?.startsWith("image/") == true -> out += ImageEntity(
                    uri = file.uri.toString(),
                    source = ImageSource.LOCAL,
                    category = category,
                )
            }
        }
    }

    private fun categoryFor(folderName: String?): ImageCategory? =
        ImageCategory.entries.firstOrNull { it.name.equals(folderName, ignoreCase = true) }

    suspend fun setCategory(id: Long, category: ImageCategory) = imageDao.setCategory(id, category)

    val exclusionStats: Flow<List<ReasonCount>> = imageDao.observeExclusionStats()

    suspend fun excludeByUser(id: Long) = imageDao.exclude(id, ExcludeReason.USER)
}
