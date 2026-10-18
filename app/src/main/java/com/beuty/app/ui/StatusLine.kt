package com.beuty.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.beuty.app.ml.EmbeddingStatus

/** Model indirme / embedding ilerlemesi; boştayken hiçbir şey çizmez. */
@Composable
fun EmbeddingStatusLine(status: EmbeddingStatus, modifier: Modifier = Modifier) {
    val (text, progress) = when (status) {
        EmbeddingStatus.Idle -> return
        is EmbeddingStatus.DownloadingModel -> "CLIP modeli indiriliyor (ilk sefer, ~150 MB)" to status.progress
        is EmbeddingStatus.Embedding -> "Görseller analiz ediliyor: ${status.done}/${status.total}" to
            status.done.toFloat() / status.total.coerceAtLeast(1)
        is EmbeddingStatus.Failed -> "Analiz hatası: ${status.message}" to null
    }
    Column(modifier.fillMaxWidth()) {
        Text(text, style = MaterialTheme.typography.bodySmall)
        progress?.let { LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth()) }
    }
}
