package com.beuty.app.ui.compare

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.beuty.app.data.db.ImageEntity
import com.beuty.app.data.db.Outcome
import com.beuty.app.ui.AppViewModelFactory
import com.beuty.app.ui.EmbeddingStatusLine

@Composable
fun CompareScreen(viewModel: CompareViewModel = viewModel(factory = AppViewModelFactory.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val embeddingStatus by viewModel.embeddingStatus.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        EmbeddingStatusLine(embeddingStatus, Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
        Box(Modifier.weight(1f)) { CompareContent(state, viewModel) }
    }
}

@Composable
private fun CompareContent(state: CompareUiState, viewModel: CompareViewModel) {
    when (val s = state) {
        CompareUiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
            CircularProgressIndicator()
        }
        CompareUiState.NotEnoughImages -> Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) {
            Text(
                "Görseller hazırlanıyor. İlk açılışta 500 görsel otomatik iniyor, birkaç dakika sürebilir. " +
                    "Kütüphane sekmesinden kendi klasörünü de ekleyebilirsin.",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        is CompareUiState.Ready -> Column(
            Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Candidate(s.pair.first, Modifier.weight(1f)) { viewModel.choose(Outcome.FIRST) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { viewModel.choose(Outcome.TIE) }, Modifier.weight(1f)) { Text("Eşit") }
                OutlinedButton(onClick = { viewModel.choose(Outcome.NEITHER) }, Modifier.weight(1f)) { Text("İkisi de değil") }
            }
            Candidate(s.pair.second, Modifier.weight(1f)) { viewModel.choose(Outcome.SECOND) }
        }
    }
}

@Composable
private fun Candidate(image: ImageEntity, modifier: Modifier, onClick: () -> Unit) {
    AsyncImage(
        model = image.uri,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    )
}
