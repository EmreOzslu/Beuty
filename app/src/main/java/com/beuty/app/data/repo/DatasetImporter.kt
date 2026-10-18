package com.beuty.app.data.repo

import android.content.Context
import android.net.Uri
import com.beuty.app.data.db.ImageCategory
import com.beuty.app.data.db.ImageDao
import com.beuty.app.data.db.ImageEntity
import com.beuty.app.data.db.ImageSource
import com.beuty.app.data.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/**
 * CelebA-HQ (256x256) görsellerini Hugging Face datasets-server üzerinden indirir.
 * Erkek yüzleri embedding aşamasında CLIP ile ayıklanır (bkz. EmbeddingService).
 */
class DatasetImporter(
    context: Context,
    private val imageDao: ImageDao,
) {
    private val dir = File(context.filesDir, "dataset").apply { mkdirs() }
    private val prefs = context.getSharedPreferences("dataset", Context.MODE_PRIVATE)

    /** [count] satır işler; eklenen görsel sayısını döner. */
    suspend fun import(count: Int, onProgress: (Int) -> Unit): Int = withContext(Dispatchers.IO) {
        var offset = prefs.getInt(KEY_OFFSET, 0)
        var processed = 0
        var added = 0
        val downloads = Semaphore(PARALLEL_DOWNLOADS)

        while (processed < count) {
            val length = minOf(PAGE_SIZE, count - processed)
            val rows = JSONObject(Http.getText("$ROWS_URL&offset=$offset&length=$length")).getJSONArray("rows")
            if (rows.length() == 0) break

            val batch = coroutineScope {
                (0 until rows.length()).map { i ->
                    async {
                        val row = rows.getJSONObject(i)
                        val file = File(dir, "${row.getInt("row_idx")}.jpg")
                        val src = row.getJSONObject("row").getJSONObject("image").getString("src")
                        downloads.withPermit {
                            runCatching { if (!file.exists()) Http.download(src, file) }
                        }.map {
                            ImageEntity(
                                uri = Uri.fromFile(file).toString(),
                                source = ImageSource.DATASET,
                                category = ImageCategory.PORTRAIT,
                            )
                        }.getOrNull()
                    }
                }.awaitAll().filterNotNull()
            }

            added += imageDao.insertAll(batch).count { it != -1L }
            processed += rows.length()
            offset += rows.length()
            prefs.edit().putInt(KEY_OFFSET, offset).apply()
            onProgress(processed)
        }
        added
    }

    private companion object {
        const val DATASET = "korexyz/celeba-hq-256x256"
        const val ROWS_URL = "https://datasets-server.huggingface.co/rows?dataset=$DATASET&config=default&split=train"
        const val PAGE_SIZE = 100
        const val PARALLEL_DOWNLOADS = 8
        const val KEY_OFFSET = "offset"
    }
}
