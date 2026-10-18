package com.beuty.app.ui.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.beuty.app.data.db.ExcludeReason
import com.beuty.app.data.db.ImageCategory
import com.beuty.app.data.db.ImageEntity
import com.beuty.app.ui.AppViewModelFactory
import com.beuty.app.ui.EmbeddingStatusLine

@Composable
fun LibraryScreen(viewModel: LibraryViewModel = viewModel(factory = AppViewModelFactory.Factory)) {
    val images by viewModel.images.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val embeddingStatus by viewModel.embeddingStatus.collectAsStateWithLifecycle()
    val exclusionStats by viewModel.exclusionStats.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let(viewModel::importFolder)
    }

    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { picker.launch(null) }, enabled = !busy, modifier = Modifier.weight(1f)) {
                Text("Klasör ekle")
            }
            OutlinedButton(onClick = { viewModel.importDataset() }, enabled = !busy, modifier = Modifier.weight(1f)) {
                Text("CelebA-HQ +${LibraryViewModel.DATASET_BATCH}")
            }
        }
        EmbeddingStatusLine(embeddingStatus)
        Text(
            "Alt klasör adları portrait / full_body / explicit ise kategori otomatik atanır. " +
                "Uzun bas: kategori değiştir veya çıkar. Toplam: ${images.size}",
            style = MaterialTheme.typography.bodySmall,
        )
        message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        if (exclusionStats.isNotEmpty()) {
            Text(
                "Ayıklanan: " + exclusionStats.joinToString(" · ") { "${it.reason.label()} ${it.count}" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
        LazyVerticalGrid(columns = GridCells.Fixed(3), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(images, key = { it.id }) { image ->
                Thumbnail(
                    image = image,
                    onCategory = { viewModel.setCategory(image.id, it) },
                    onExclude = { viewModel.exclude(image.id) },
                )
            }
        }
    }
}

private fun ExcludeReason?.label(): String = when (this) {
    ExcludeReason.MALE -> "erkek"
    ExcludeReason.MINOR -> "genç görünümlü"
    ExcludeReason.NOT_PHOTO -> "fotoğraf değil"
    ExcludeReason.NO_FACE -> "yüz yok"
    ExcludeReason.GROUP -> "grup"
    ExcludeReason.LOW_QUALITY -> "düşük kalite"
    ExcludeReason.DUPLICATE -> "kopya"
    ExcludeReason.UNREADABLE -> "okunamadı"
    ExcludeReason.USER -> "senin çıkardıkların"
    null -> "eski sürüm"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Thumbnail(image: ImageEntity, onCategory: (ImageCategory) -> Unit, onExclude: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        AsyncImage(
            model = image.uri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .aspectRatio(0.75f)
                .clip(RoundedCornerShape(8.dp))
                .combinedClickable(onClick = {}, onLongClick = { menuOpen = true }),
        )
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            ImageCategory.entries.forEach { category ->
                DropdownMenuItem(
                    text = { Text((if (category == image.category) "● " else "") + category.name.lowercase()) },
                    onClick = { onCategory(category); menuOpen = false },
                )
            }
            DropdownMenuItem(text = { Text("Çıkar") }, onClick = { onExclude(); menuOpen = false })
        }
    }
}
