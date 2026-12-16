package com.jewelintory.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.jewelintory.app.data.PhotoStore

/** Foto aus dem App-Speicher oder ein Platzhalter. Coil lädt passend zur Anzeigegröße und cached. */
@Composable
fun PhotoView(photos: PhotoStore, photoFile: String?, modifier: Modifier = Modifier, placeholderText: String = "💎") {
    if (photoFile == null) {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(placeholderText, fontSize = 28.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        val context = LocalContext.current
        val request = remember(photoFile) {
            ImageRequest.Builder(context).data(photos.file(photoFile)).crossfade(true).build()
        }
        AsyncImage(
            model = request,
            contentDescription = "Foto des Artikels",
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}
