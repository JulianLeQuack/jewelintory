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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.jewelintory.app.TakePictureBackCamera
import com.jewelintory.app.data.ALLOYS
import com.jewelintory.app.data.JEWELRY_TYPES
import com.jewelintory.app.data.MAX_KARAT
import com.jewelintory.app.data.Measure
import com.jewelintory.app.data.OTHER_CHOICE
import com.jewelintory.app.data.PhotoStore
import com.jewelintory.app.data.WEIGHT_UNITS
import com.jewelintory.app.data.WEIGHT_UNIT_CT
import com.jewelintory.app.data.finenessForKarat
import com.jewelintory.app.data.suggest
import com.jewelintory.app.ui.theme.DeepGreen
import com.jewelintory.app.ui.theme.Gold
import com.jewelintory.app.util.groupThousands
import com.jewelintory.app.util.normalizeNumberInput
import com.jewelintory.app.util.validNumberEdit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(viewModel: EditViewModel, photos: PhotoStore, isNew: Boolean, onClose: () -> Unit) {
    val form = viewModel.form
    val errors = viewModel.errors
    val context = LocalContext.current
    var showPhotoDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel.notFound) { if (viewModel.notFound) onClose() }

    val camera = rememberLauncherForActivityResult(TakePictureBackCamera()) { taken ->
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
                    IconButton(enabled = !viewModel.busy, onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                },
                actions = {
                    if (!isNew) {
                        IconButton(enabled = !viewModel.busy, onClick = { showDeleteDialog = true }) {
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
            Field(
                label = "Name * (z. B. Omas Perlenkette)",
                value = form.name,
                error = errors.name,
                errorText = "Bitte einen Namen eingeben"
            ) { v -> viewModel.update { it.copy(name = v) } }
            ChoiceField(
                label = "Art * (tippen zum Suchen)",
                value = form.type,
                options = JEWELRY_TYPES,
                error = errors.type,
                errorText = if (form.type.isBlank()) "Bitte eine Art wählen" else "Bitte eine Art aus der Liste wählen"
            ) { v -> viewModel.update { it.copy(type = v) } }
            if (form.typeIsOther) {
                Field(
                    label = "Eigene Art *",
                    value = form.otherType,
                    error = errors.otherType,
                    errorText = "Bitte die Art eingeben"
                ) { v -> viewModel.update { it.copy(otherType = v) } }
            }
            PhotoView(
                photos = photos,
                photoFile = form.photoFile,
                placeholderText = "📷  Foto hinzufügen",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(enabled = !viewModel.busy) { showPhotoDialog = true }
            )
            viewModel.photoError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            ChoiceField(
                label = "Legierung (z. B. GG, AG, Pt)",
                value = form.alloy,
                options = ALLOY_LABELS,
                error = errors.alloy,
                errorText = "Bitte eine Legierung aus der Liste wählen"
            ) { v -> viewModel.update { it.copy(alloy = v) } }
            if (form.alloyIsOther) {
                Field("Eigene Legierung / Material", form.otherAlloy) { v ->
                    viewModel.update { it.copy(otherAlloy = v) }
                }
            }
            Field(
                label = "Karat (1 bis $MAX_KARAT)",
                value = form.karat,
                keyboard = KeyboardType.Number,
                error = errors.karat,
                hint = form.karat.trim().toIntOrNull()?.takeIf { it in 1..MAX_KARAT }
                    ?.let { "Feingehalt ${finenessForKarat(it)}" }
            ) { v -> viewModel.update { it.copy(karat = v) } }
            Field(
                label = "Gewicht (${form.weightUnit})",
                value = form.weight,
                keyboard = KeyboardType.Decimal,
                error = errors.weight,
                unit = form.weightUnit
            ) { v ->
                viewModel.update { it.copy(weight = v) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WEIGHT_UNITS.forEach { unit ->
                    FilterChip(
                        selected = form.weightUnit == unit,
                        onClick = { viewModel.update { it.withUnit(unit) } },
                        label = { Text(if (unit == WEIGHT_UNIT_CT) "Karat (ct)" else "Gramm (g)") }
                    )
                }
            }
            form.shownMeasures.forEach { m ->
                Field(
                    label = "${m.label} (${m.unit})",
                    value = form.measure(m),
                    keyboard = KeyboardType.Decimal,
                    error = m in errors.measures,
                    unit = m.unit.takeIf { m != Measure.RING_SIZE }
                ) { v -> viewModel.update { it.withMeasure(m, v) } }
            }
            Field("Art der Steine", form.stones) { v -> viewModel.update { it.copy(stones = v) } }
            Field("Herkunft (Ort, Person, Geschäft, Marke …)", form.origin) { v ->
                viewModel.update { it.copy(origin = v) }
            }
            Field("Wert (€)", form.value, KeyboardType.Decimal, errors.value, last = true, unit = "€") { v ->
                viewModel.update { it.copy(value = v) }
            }
            viewModel.writeError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (errors.any) {
                Text(
                    "Bitte die markierten Felder prüfen.",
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

private val ALLOY_LABELS = ALLOYS.map { it.label }

/**
 * Einzeiliges Eingabefeld. Zahlenfelder ([KeyboardType.Decimal]) zeigen schon beim Tippen Tausenderpunkte und
 * die Einheit [unit] im Feld; im Formular steht die Zahl ohne Punkte. [KeyboardType.Number] erlaubt nur Ziffern.
 */
@Composable
private fun Field(
    label: String,
    value: String,
    keyboard: KeyboardType = KeyboardType.Text,
    error: Boolean = false,
    last: Boolean = false,
    errorText: String = "Ungültige Eingabe",
    hint: String? = null,
    unit: String? = null,
    onChange: (String) -> Unit
) {
    val supporting = if (error) errorText else hint
    val decimal = keyboard == KeyboardType.Decimal
    OutlinedTextField(
        value = value,
        onValueChange = { text ->
            if ((decimal || keyboard == KeyboardType.Number) && !validNumberEdit(text, decimal)) {
                return@OutlinedTextField
            }
            onChange(
                when (keyboard) {
                    KeyboardType.Decimal -> normalizeNumberInput(text)
                    KeyboardType.Number -> normalizeNumberInput(text, decimals = false)
                    else -> text
                }
            )
        },
        // Alle Felder einzeilig und gleich hoch; ein langes Label wird gekürzt statt umzubrechen.
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        suffix = if (unit != null) {
            { Text(unit) }
        } else {
            null
        },
        visualTransformation = if (decimal) ThousandsTransformation else VisualTransformation.None,
        isError = error,
        supportingText = if (supporting != null) {
            { Text(supporting) }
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

/** Zeigt "1234567,5" als "1.234.567,5"; der Cursor springt dabei passend über die Punkte. */
private object ThousandsTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val grouped = groupThousands(text.text)
        return TransformedText(
            AnnotatedString(grouped.shown),
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int =
                    grouped.toShown[offset.coerceIn(0, grouped.toShown.lastIndex)]

                override fun transformedToOriginal(offset: Int): Int =
                    grouped.toRaw[offset.coerceIn(0, grouped.toRaw.lastIndex)]
            }
        )
    }
}

/**
 * Drop-down mit Suche: Eintippen filtert die Liste ("Oh" → Ohrring …), "Andere" steht immer am Ende.
 * Nach einer Auswahl zeigt das nächste Öffnen wieder alle Einträge.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChoiceField(
    label: String,
    value: String,
    options: List<String>,
    error: Boolean,
    errorText: String,
    onChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf(false) }
    val shown = (if (typed) suggest(options, value) else options) + OTHER_CHOICE
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                typed = true
                expanded = true
                onChange(it)
            },
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            isError = error,
            supportingText = if (error) {
                { Text(errorText) }
            } else {
                null
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryEditable)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            shown.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    onClick = {
                        typed = false
                        expanded = false
                        onChange(option)
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}
