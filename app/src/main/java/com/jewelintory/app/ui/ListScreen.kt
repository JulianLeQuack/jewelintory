package com.jewelintory.app.ui

import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jewelintory.app.data.Item
import com.jewelintory.app.data.PhotoStore
import com.jewelintory.app.ui.theme.DeepGreen
import com.jewelintory.app.ui.theme.Gold
import com.jewelintory.app.util.formatEuro
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(viewModel: ListViewModel, photos: PhotoStore, onOpen: (Long) -> Unit) {
    // Der Listen-Flow läuft bereits im ViewModel. Auch während des NavHost-Übergangs abonnieren.
    val state by viewModel.uiState.collectAsState()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val filtering = query.isNotBlank() || filter.activeCount > 0
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val showReminder by viewModel.backupReminder.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    var menuOpen by rememberSaveable { mutableStateOf(false) }
    val count by viewModel.preview.collectAsStateWithLifecycle()
    var plain by rememberSaveable { mutableStateOf<String?>(null) }
    var protectedInput by rememberSaveable { mutableStateOf<Uri?>(null) }
    var protectedOutput by rememberSaveable { mutableStateOf<Uri?>(null) }
    val secureExport = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { protectedOutput = it }
    val secureImport = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        protectedInput = it
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbar.showSnackbar(it) }
    }
    val failure by viewModel.exportFailure.collectAsStateWithLifecycle()
    failure?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::dismissFailure,
            title = { Text("Sicherung fehlgeschlagen") },
            text = { Text("$message Bitte das Foto ersetzen oder im Artikel entfernen und erneut sichern.") },
            confirmButton = { TextButton(onClick = viewModel::dismissFailure) { Text("OK") } }
        )
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.export(
                open = { context.contentResolver.openOutputStream(uri) },
                discard = { DocumentsContract.deleteDocument(context.contentResolver, uri) }
            )
        }
    }
    val startExport = { exportLauncher.launch("jewelintory-${LocalDate.now()}.json") }
    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            viewModel.exportPdf(
                open = { context.contentResolver.openOutputStream(uri) },
                discard = { DocumentsContract.deleteDocument(context.contentResolver, uri) }
            )
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.restore { context.contentResolver.openInputStream(uri) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Jewelintory", fontWeight = FontWeight.SemiBold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DeepGreen,
                    titleContentColor = Gold,
                    actionIconContentColor = Gold
                ),
                actions = {
                    Box {
                        IconButton(enabled = !busy, onClick = { menuOpen = true }) {
                            Icon(SaveIcon, contentDescription = "Sicherung", modifier = Modifier.size(ActionIconSize))
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Sicherung exportieren (.json)") },
                                onClick = {
                                    menuOpen = false
                                    plain = "JSON"
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Liste als PDF exportieren (.pdf)") },
                                onClick = {
                                    menuOpen = false
                                    plain = "PDF"
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Mit Passwort sichern") },
                                onClick = {
                                    menuOpen = false
                                    secureExport.launch("jewelintory-${LocalDate.now()}.jewel")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Mit Passwort wiederherstellen") },
                                onClick = {
                                    menuOpen = false
                                    secureImport.launch(arrayOf("*/*"))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Sicherung wiederherstellen") },
                                onClick = {
                                    menuOpen = false
                                    restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                }
                            )
                        }
                    }
                    IconButton(enabled = !busy, onClick = { onOpen(0L) }) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Neuer Artikel",
                            tint = DeepGreen,
                            modifier = Modifier.size(ActionIconSize).background(Gold, CircleShape).padding(3.dp)
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Gold)
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::setQuery,
                placeholder = { Text("In allen Feldern suchen") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setQuery("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Suche leeren")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterDropdown("Art", filter.type, state.types, Modifier.weight(1f, fill = false)) {
                    viewModel.setFilter(filter.copy(type = it))
                }
                FilterDropdown("Herkunft", filter.origin, state.origins, Modifier.weight(1f, fill = false)) {
                    viewModel.setFilter(filter.copy(origin = it))
                }
            }
            Text(
                text = if (state.loading) "Artikel werden geladen …" else summary(state, filtering),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            when {
                state.loading -> Unit
                state.items.isEmpty() -> EmptyState(hasItems = state.totalCount > 0)
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.items, key = { it.id }) { item ->
                        ItemCard(item, photos) { if (!busy) onOpen(item.id) }
                    }
                }
            }
        }
    }

    if (showReminder) {
        AlertDialog(
            onDismissRequest = viewModel::postponeBackup,
            title = { Text("Sicherung empfohlen") },
            text = {
                Text(
                    "Seit mindestens einer Woche wurde keine Sicherung exportiert. " +
                        "Alle Artikel und Fotos unverschlüsselt als JSON sichern?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.closeBackupReminder()
                    startExport()
                }) { Text("Jetzt exportieren") }
            },
            dismissButton = { TextButton(onClick = viewModel::postponeBackup) { Text("Später") } }
        )
    }

    plain?.let { kind ->
        AlertDialog(
            onDismissRequest = { plain = null },
            title = { Text("$kind exportieren?") },
            text = { Text("Fotos, Herkunft und Werte sind unverschlüsselt. Wähle einen privaten Speicherort.") },
            confirmButton = {
                TextButton(onClick = {
                    plain = null
                    if (kind == "JSON") startExport() else pdfLauncher.launch("jewelintory-${LocalDate.now()}.pdf")
                }) { Text("Exportieren") }
            },
            dismissButton = { TextButton(onClick = { plain = null }) { Text("Abbrechen") } }
        )
    }

    protectedOutput?.let { uri ->
        PasswordDialog(true, {
            protectedOutput = null
            viewModel.discardEmptyFile { DocumentsContract.deleteDocument(context.contentResolver, uri) }
        }) { password ->
            protectedOutput = null
            viewModel.export(
                open = { context.contentResolver.openOutputStream(uri) },
                discard = { DocumentsContract.deleteDocument(context.contentResolver, uri) },
                password = password
            )
        }
    }
    protectedInput?.let { uri ->
        PasswordDialog(false, { protectedInput = null }) { password ->
            protectedInput = null
            viewModel.restore(password) { context.contentResolver.openInputStream(uri) }
        }
    }

    count?.let { amount ->
        AlertDialog(
            onDismissRequest = { viewModel.confirmRestore(false) },
            title = { Text("Sicherung wiederherstellen?") },
            text = {
                Text(
                    if (amount == 0) {
                        "Leere Sicherung! Alle Artikel und Fotos werden gelöscht."
                    } else {
                        "$amount Artikel gefunden. Alle aktuellen Artikel und Fotos werden ersetzt."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmRestore(true) }) { Text("Wiederherstellen") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.confirmRestore(false) }) { Text("Abbrechen") }
            }
        )
    }
}

@Composable
private fun PasswordDialog(create: Boolean, cancel: () -> Unit, submit: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    var repeated by remember { mutableStateOf("") }
    val mask = androidx.compose.ui.text.input.PasswordVisualTransformation()
    val options = androidx.compose.foundation.text.KeyboardOptions(
        keyboardType = androidx.compose.ui.text.input.KeyboardType.Password
    )
    AlertDialog(
        onDismissRequest = cancel,
        title = { Text("Passwort") },
        text = {
            Column {
                if (create) Text("Mindestens 12 Zeichen. Ohne Passwort ist die Sicherung verloren.")
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    singleLine = true,
                    keyboardOptions = options,
                    visualTransformation = mask,
                    label = { Text("Passwort") }
                )
                if (create) {
                    OutlinedTextField(
                        value = repeated,
                        onValueChange = { repeated = it },
                        singleLine = true,
                        keyboardOptions = options,
                        visualTransformation = mask,
                        label = { Text("Wiederholen") }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = password.isNotBlank() && (!create || (password.length >= 12 && password == repeated)),
                onClick = { submit(password) }
            ) { Text("Weiter") }
        },
        dismissButton = { TextButton(onClick = cancel) { Text("Abbrechen") } }
    )
}

private fun summary(state: ListUiState, filtering: Boolean): String {
    val count = if (filtering) "${state.items.size} von ${state.totalCount} Artikeln" else "${state.totalCount} Artikel"
    return if (state.shownValue.signum() > 0) "$count · ${formatEuro(state.shownValue)}" else count
}

@Composable
private fun EmptyState(hasItems: Boolean) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(
            text = if (hasItems) {
                "Keine Treffer. Suche oder Filter anpassen."
            } else {
                "Noch keine Artikel.\nTippe oben rechts auf +."
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Auswahl aus den vorhandenen Werten; "Alle" hebt den Filter auf. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterDropdown(
    label: String,
    selected: String,
    options: List<String>,
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        FilterChip(
            selected = selected.isNotBlank(),
            onClick = { open = true },
            label = {
                Text(
                    if (selected.isBlank()) label else "$label: $selected",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) }
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("Alle") },
                onClick = {
                    open = false
                    onSelect("")
                }
            )
            if (options.isNotEmpty()) HorizontalDivider()
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    onClick = {
                        open = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}

@Composable
private fun ItemCard(item: Item, photos: PhotoStore, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PhotoView(photos, item.photoFile, Modifier.size(76.dp).clip(RoundedCornerShape(12.dp)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.listTitle(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                item.listType()?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (item.origin.isNotBlank()) {
                    Text(
                        text = item.origin,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            item.value?.let {
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        text = formatEuro(it),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

/** Speichern-Symbol (Diskette) aus Material Symbols; material-icons-core enthält es nicht. */
/** Gleiche Symbolgröße für alle Aktionen der Kopfleiste (Touch-Fläche je 48dp durch IconButton). */
private val ActionIconSize = 28.dp

private val SaveIcon: ImageVector = ImageVector.Builder(
    name = "Save",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).addPath(
    pathData = addPathNodes(
        "M17,3H5c-1.11,0 -2,0.9 -2,2v14c0,1.1 0.89,2 2,2h14c1.1,0 2,-0.9 2,-2V7l-4,-4z" +
            "M12,19c-1.66,0 -3,-1.34 -3,-3s1.34,-3 3,-3 3,1.34 3,3 -1.34,3 -3,3z" +
            "M15,9H5V5h10v4z"
    ),
    fill = SolidColor(Color.Black)
).build()
