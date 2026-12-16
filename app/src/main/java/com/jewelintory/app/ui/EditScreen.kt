package com.jewelintory.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.jewelintory.app.data.MAX_KARAT
import com.jewelintory.app.data.PhotoStore
import com.jewelintory.app.data.WEIGHT_UNITS
import com.jewelintory.app.data.WEIGHT_UNIT_CT
import com.jewelintory.app.ui.theme.DeepGreen
import com.jewelintory.app.ui.theme.Gold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(viewModel: EditViewModel, photos: PhotoStore, isNew: Boolean, onClose: () -> Unit) {
    val form = viewModel.form
    val errors = viewModel.errors
    val context = LocalContext.current
    var showPhotoDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel.notFound) { if (viewModel.notFound) onClose() }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        viewModel.onCaptureResult(taken)
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.importPhoto(uri)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (isNew) "Neuer Artikel" else "Artikel bearbeiten", fontWeight = FontWeight.SemiBold)
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                },
                actions = {
                    if (!isNew) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Artikel löschen")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DeepGreen,
                    titleContentColor = Gold,
                    navigationIconContentColor = Gold,
                    actionIconContentColor = Gold
                )
            )
        }
    ) { inner ->
        if (!viewModel.loaded) {
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .padding(inner)
                .consumeWindowInsets(inner)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Field("Name (z. B. Omas Perlenkette)", form.name) { v -> viewModel.update { it.copy(name = v) } }
            Field("Art (z. B. Kette, Ring, Ohrringe)", form.type) { v -> viewModel.update { it.copy(type = v) } }
            PhotoView(
                photos = photos,
                photoFile = form.photoFile,
                placeholderText = "📷  Foto hinzufügen",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { showPhotoDialog = true }
            )
            viewModel.photoError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            Field("Legierung (z. B. Gold, Silber, Platin)", form.alloy) { v -> viewModel.update { it.copy(alloy = v) } }
            Field(
                label = "Karat (1 bis $MAX_KARAT)",
                value = form.karat,
                keyboard = KeyboardType.Number,
                error = errors.karat
            ) { v -> viewModel.update { it.copy(karat = v) } }
            Field("Gewicht (${form.weightUnit})", form.weight, KeyboardType.Decimal, errors.weight) { v ->
                viewModel.update { it.copy(weight = v) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WEIGHT_UNITS.forEach { unit ->
                    FilterChip(
                        selected = form.weightUnit == unit,
                        onClick = { viewModel.update { it.copy(weightUnit = unit) } },
                        label = { Text(if (unit == WEIGHT_UNIT_CT) "Karat (ct)" else "Gramm (g)") }
                    )
                }
            }
            Field("Kettenlänge (cm)", form.chainLength, KeyboardType.Decimal, errors.chainLength) { v ->
                viewModel.update { it.copy(chainLength = v) }
            }
            Field("Art der Steine", form.stones) { v -> viewModel.update { it.copy(stones = v) } }
            Field("Herkunft (Ort, Person, Geschäft, Marke …)", form.origin) { v ->
                viewModel.update { it.copy(origin = v) }
            }
            Field("Wert (€)", form.value, KeyboardType.Decimal, errors.value, last = true) { v ->
                viewModel.update { it.copy(value = v) }
            }
            if (errors.empty) {
                Text(
                    "Bitte mindestens ein Feld ausfüllen oder ein Foto hinzufügen.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Button(
                onClick = { viewModel.save(onClose) },
                enabled = !viewModel.busy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("Speichern", fontWeight = FontWeight.SemiBold) }
        }
    }

    if (showPhotoDialog) {
        AlertDialog(
            onDismissRequest = { showPhotoDialog = false },
            title = { Text("Foto") },
            text = {
                Column {
                    TextButton(onClick = {
                        showPhotoDialog = false
                        val file = viewModel.newCaptureFile()
                        camera.launch(FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file))
                    }) { Text("Kamera") }
                    TextButton(onClick = {
                        showPhotoDialog = false
                        gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Text("Galerie") }
                    if (form.photoFile != null) {
                        TextButton(onClick = {
                            showPhotoDialog = false
                            viewModel.removePhoto()
                        }) { Text("Foto entfernen") }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showPhotoDialog = false }) { Text("Abbrechen") } }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Artikel löschen?") },
            text = { Text("Der Artikel und sein Foto werden endgültig gelöscht.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.delete(onClose)
                }) { Text("Löschen") }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Abbrechen") } }
        )
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    keyboard: KeyboardType = KeyboardType.Text,
    error: Boolean = false,
    last: Boolean = false,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        // Alle Felder einzeilig und gleich hoch; ein langes Label wird gekürzt statt umzubrechen.
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        isError = error,
        supportingText = if (error) {
            { Text("Ungültige Eingabe") }
        } else {
            null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboard,
            imeAction = if (last) ImeAction.Done else ImeAction.Next
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
