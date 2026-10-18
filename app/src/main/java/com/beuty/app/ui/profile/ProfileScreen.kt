package com.beuty.app.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beuty.app.ui.AppViewModelFactory

@Composable
fun ProfileScreen(viewModel: ProfileViewModel = viewModel(factory = AppViewModelFactory.Factory)) {
    val comparisons by viewModel.comparisonCount.collectAsStateWithLifecycle()
    val images by viewModel.imageCount.collectAsStateWithLifecycle()
    val concepts by viewModel.concepts.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Kriter profili", style = MaterialTheme.typography.headlineSmall)
        Text("$images görsel · $comparisons karşılaştırma", style = MaterialTheme.typography.bodyMedium)

        if (concepts.isEmpty()) {
            Text(
                "Tercih modeli ve kavram profili henüz bağlı değil. Embedder + model eklenince " +
                    "burada kriter ağırlıkların görünecek.",
                style = MaterialTheme.typography.bodySmall,
            )
        } else {
            concepts.forEach { c ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(c.concept, Modifier.weight(1f))
                    LinearProgressIndicator(progress = { (c.score + 1f) / 2f }, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
