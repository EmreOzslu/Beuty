package com.beuty.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.beuty.app.ml.ConceptScore
import com.beuty.app.ui.AppViewModelFactory
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(viewModel: ProfileViewModel = viewModel(factory = AppViewModelFactory.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("Kriter profili", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 16.dp))
            Text(
                "${state.imageCount} görsel · ${state.comparisonCount} seçim (${state.learnedFrom} tanesi modelde)",
                style = MaterialTheme.typography.bodyMedium,
            )
            val consistency = state.consistency.rate?.let {
                "Tutarlılık: %${(it * 100).roundToInt()} (${state.consistency.probes} tekrar)"
            } ?: "Tutarlılık: henüz tekrar sorusu yok"
            Text(consistency, style = MaterialTheme.typography.bodySmall)
            state.notice?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary) }
        }

        if (state.topImages.isNotEmpty()) {
            item { Text("En yüksek skor", style = MaterialTheme.typography.titleMedium) }
            items(state.topImages.chunked(3)) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { image ->
                        AsyncImage(
                            model = image.uri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.weight(1f).aspectRatio(0.8f).clip(RoundedCornerShape(8.dp)),
                        )
                    }
                    repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }

        if (state.concepts.isNotEmpty()) {
            item {
                Text("Kriterler", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Kavram ile tercih skorun arasındaki korelasyon. Sağ: çekiyor, sol: itiyor.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            items(state.concepts) { ConceptRow(it) }
        }
    }
}

/** Sıfır ortada; pozitif sağa (turkuaz), negatif sola (amber). */
@Composable
private fun ConceptRow(concept: ConceptScore) {
    val positive = concept.score >= 0
    val fraction = abs(concept.score).coerceIn(0f, 1f)
    val color = if (positive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(concept.concept, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Row(Modifier.weight(1f).height(10.dp)) {
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterEnd) {
                if (!positive) Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(color))
            }
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                if (positive) Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(color))
            }
        }
        Text("%+.2f".format(concept.score), Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodySmall)
    }
}
