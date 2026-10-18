package com.beuty.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.beuty.app.data.db.ImageEntity
import com.beuty.app.ml.Archetype
import com.beuty.app.ml.PatternScore
import com.beuty.app.ui.AppViewModelFactory
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(viewModel: ProfileViewModel = viewModel(factory = AppViewModelFactory.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val analysis = state.analysis

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text("Tercih analizi", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 16.dp))
            Text(
                "${state.imageCount} görsel · ${state.comparisonCount} seçim (${state.learnedFrom} tanesi modelde)",
                style = MaterialTheme.typography.bodyMedium,
            )
            val consistency = state.consistency.rate?.let {
                "Tutarlılık: %${(it * 100).roundToInt()} (${state.consistency.probes} tekrar sorusu)"
            } ?: "Tutarlılık: henüz tekrar sorusu yok"
            Text(consistency, style = MaterialTheme.typography.bodySmall)
            state.notice?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary) }
            if (state.analyzing) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 4.dp))
        }

        if (state.topImages.isNotEmpty()) {
            item { Text("En yüksek skor", style = MaterialTheme.typography.titleMedium) }
            items(state.topImages.chunked(4)) { row -> ImageRow(row, columns = 4) }
        }

        if (analysis != null) {
            item {
                TabRow(selectedTabIndex = tab) {
                    Tab(tab == 0, { tab = 0 }, text = { Text("Çeken ${analysis.attracting.size}") })
                    Tab(tab == 1, { tab = 1 }, text = { Text("İten ${analysis.repelling.size}") })
                    Tab(tab == 2, { tab = 2 }, text = { Text("Arketip ${analysis.archetypes.size}") })
                }
                Text(
                    when (tab) {
                        2 -> "Verinden kendiliğinden çıkan yüz grupları, ortalama skora göre sıralı."
                        else -> "Örüntü ile tercih skorun arasındaki korelasyon. Soluk satırlar: model henüz emin değil (± belirsizlik)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
            when (tab) {
                0 -> items(analysis.attracting) { PatternRow(it) }
                1 -> items(analysis.repelling) { PatternRow(it) }
                else -> items(analysis.archetypes) { ArchetypeRow(it) }
            }
        }
    }
}

@Composable
private fun ImageRow(images: List<ImageEntity>, columns: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        images.forEach { image ->
            AsyncImage(
                model = image.uri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.weight(1f).aspectRatio(0.8f).clip(RoundedCornerShape(8.dp)),
            )
        }
        repeat(columns - images.size) { Box(Modifier.weight(1f)) }
    }
}

@Composable
private fun PatternRow(pattern: PatternScore) {
    val positive = pattern.correlation >= 0
    val color = if (positive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
    Row(
        Modifier.fillMaxWidth().alpha(if (pattern.confident) 1f else 0.45f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1.3f)) {
            Text(pattern.concept.label, style = MaterialTheme.typography.bodyMedium)
            Text(pattern.concept.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
        Bar(abs(pattern.correlation), color, Modifier.weight(1f))
        Text(
            "%+.2f ±%.2f".format(pattern.correlation, pattern.uncertainty),
            Modifier.padding(start = 8.dp),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun ArchetypeRow(archetype: Archetype) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(archetype.label, style = MaterialTheme.typography.bodyMedium)
                Text("${archetype.size} görsel", style = MaterialTheme.typography.labelSmall)
            }
            Text("%+.2f".format(archetype.score), style = MaterialTheme.typography.titleSmall,
                color = if (archetype.score >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary)
        }
        ImageRow(archetype.representatives, columns = 3)
    }
}

@Composable
private fun Bar(fraction: Float, color: Color, modifier: Modifier) {
    Box(modifier.height(8.dp).background(MaterialTheme.colorScheme.surfaceVariant)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().background(color))
    }
}
