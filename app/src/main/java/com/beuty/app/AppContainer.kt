package com.beuty.app

import android.content.Context
import com.beuty.app.data.db.AppDatabase
import com.beuty.app.data.repo.ComparisonRepository
import com.beuty.app.data.repo.ImageRepository
import com.beuty.app.ml.ConceptProfiler
import com.beuty.app.ml.EmptyConceptProfiler
import com.beuty.app.ml.Embedder
import com.beuty.app.ml.FaceGenerator
import com.beuty.app.ml.NoOpPreferenceModel
import com.beuty.app.ml.PairSelector
import com.beuty.app.ml.PreferenceModel
import com.beuty.app.ml.RandomPairSelector
import com.beuty.app.ml.UnavailableEmbedder
import com.beuty.app.ml.UnconfiguredFaceGenerator

/** Elle DI: bağımlılıkları tek yerde kurar. Stub'lar gerçek uygulamalarla buradan değiştirilir. */
class AppContainer(context: Context) {
    private val database = AppDatabase.create(context)

    val imageRepository = ImageRepository(context, database.imageDao())
    val comparisonRepository = ComparisonRepository(database.comparisonDao())
    val imageDao = database.imageDao()

    val embedder: Embedder = UnavailableEmbedder()
    val preferenceModel: PreferenceModel = NoOpPreferenceModel()
    val pairSelector: PairSelector = RandomPairSelector()
    val conceptProfiler: ConceptProfiler = EmptyConceptProfiler()
    val faceGenerator: FaceGenerator = UnconfiguredFaceGenerator()
}
