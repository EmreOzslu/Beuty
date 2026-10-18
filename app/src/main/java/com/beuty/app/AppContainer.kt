package com.beuty.app

import android.content.Context
import com.beuty.app.data.db.AppDatabase
import com.beuty.app.data.repo.ComparisonRepository
import com.beuty.app.data.repo.DatasetImporter
import com.beuty.app.data.repo.ImageRepository
import com.beuty.app.ml.ActiveLearningPairSelector
import com.beuty.app.ml.BayesianPreferenceModel
import com.beuty.app.ml.ConceptProfiler
import com.beuty.app.ml.EmbeddingService
import com.beuty.app.ml.FaceGenerator
import com.beuty.app.ml.PairSelector
import com.beuty.app.ml.PreferenceEngine
import com.beuty.app.ml.UnconfiguredFaceGenerator
import com.beuty.app.ml.clip.ClipImageEmbedder
import com.beuty.app.ml.clip.ClipModelStore
import com.beuty.app.ml.clip.ClipTextEmbedder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Elle DI: bağımlılıkları tek yerde kurar. */
class AppContainer(context: Context) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val database = AppDatabase.create(context)

    val imageDao = database.imageDao()
    val imageRepository = ImageRepository(context, imageDao)
    val comparisonRepository = ComparisonRepository(database.comparisonDao())
    val datasetImporter = DatasetImporter(context, imageDao)

    private val clipStore = ClipModelStore(context)
    private val textEmbedder = ClipTextEmbedder(clipStore)

    val preferenceEngine = PreferenceEngine(BayesianPreferenceModel(), imageDao, database.comparisonDao())
    val pairSelector: PairSelector = ActiveLearningPairSelector()
    val conceptProfiler = ConceptProfiler(textEmbedder)
    val embeddingService = EmbeddingService(
        scope = appScope,
        store = clipStore,
        imageEmbedder = ClipImageEmbedder(context, clipStore),
        textEmbedder = textEmbedder,
        imageDao = imageDao,
        engine = preferenceEngine,
    )
    val faceGenerator: FaceGenerator = UnconfiguredFaceGenerator()
}
