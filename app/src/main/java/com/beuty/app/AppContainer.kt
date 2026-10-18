package com.beuty.app

import android.content.Context
import com.beuty.app.data.db.AppDatabase
import com.beuty.app.data.repo.ComparisonRepository
import com.beuty.app.data.repo.DatasetImporter
import com.beuty.app.data.repo.ImageRepository
import com.beuty.app.ml.ActiveLearningPairSelector
import com.beuty.app.ml.BayesianPreferenceModel
import com.beuty.app.ml.EmbeddingService
import com.beuty.app.ml.FaceGenerator
import com.beuty.app.ml.PairSelector
import com.beuty.app.ml.PreferenceAnalyzer
import com.beuty.app.ml.PreferenceEngine
import com.beuty.app.ml.TextBank
import com.beuty.app.ml.UnconfiguredFaceGenerator
import com.beuty.app.ml.clip.ClipImageEmbedder
import com.beuty.app.ml.clip.ClipModelStore
import com.beuty.app.ml.clip.ClipTextEmbedder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Elle DI: bağımlılıkları tek yerde kurar. */
class AppContainer(context: Context) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val database = AppDatabase.create(context)

    val imageDao = database.imageDao()
    val imageRepository = ImageRepository(context, imageDao)
    val comparisonRepository = ComparisonRepository(database.comparisonDao())
    val datasetImporter = DatasetImporter(context, imageDao)

    private val clipStore = ClipModelStore(context)
    private val textBank = TextBank(context, clipStore, ClipTextEmbedder(clipStore))
    private val prefs = context.getSharedPreferences("app", Context.MODE_PRIVATE)

    val preferenceEngine = PreferenceEngine(BayesianPreferenceModel(), imageDao, database.comparisonDao())
    val pairSelector: PairSelector = ActiveLearningPairSelector()
    val analyzer = PreferenceAnalyzer(textBank::concepts)
    val embeddingService = EmbeddingService(
        scope = appScope,
        store = clipStore,
        imageEmbedder = ClipImageEmbedder(context, clipStore),
        textBank = textBank,
        imageDao = imageDao,
        engine = preferenceEngine,
        prefs = prefs,
    )
    val faceGenerator: FaceGenerator = UnconfiguredFaceGenerator()

    /**
     * Açılış: ilk seferde kütüphane boşsa CelebA-HQ'dan bir paket indirir, sonra
     * eksik embedding'leri tamamlayıp tercih modelini kurar. İndirme başarısız olursa
     * bir sonraki açılışta tekrar dener.
     */
    fun bootstrap() {
        appScope.launch {
            if (!prefs.getBoolean(KEY_BOOTSTRAPPED, false)) {
                if (imageDao.countActive() == 0) {
                    runCatching { datasetImporter.import(FIRST_LAUNCH_IMAGES) { } }
                }
                if (imageDao.countActive() > 0) prefs.edit().putBoolean(KEY_BOOTSTRAPPED, true).apply()
            }
            embeddingService.start()
        }
    }

    private companion object {
        const val KEY_BOOTSTRAPPED = "bootstrapped"
        const val FIRST_LAUNCH_IMAGES = 500
    }
}
