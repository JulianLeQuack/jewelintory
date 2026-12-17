package com.jewelintory.app.ui

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jewelintory.app.data.BackupException
import com.jewelintory.app.data.BackupManager
import com.jewelintory.app.data.BackupPhotoException
import com.jewelintory.app.data.BackupReminder
import com.jewelintory.app.data.Item
import com.jewelintory.app.data.ItemFilter
import com.jewelintory.app.data.ItemRepository
import com.jewelintory.app.data.PdfExporter
import com.jewelintory.app.data.filterOptions
import com.jewelintory.app.data.filtered
import com.jewelintory.app.data.totalEuro
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ListUiState(
    val items: List<Item> = emptyList(),
    val totalCount: Int = 0,
    val shownValue: java.math.BigDecimal = java.math.BigDecimal.ZERO,
    /** Auswahl der Filter-Drop-downs: vorhandene Werte aller Artikel. */
    val types: List<String> = emptyList(),
    val origins: List<String> = emptyList(),
    val loading: Boolean = true
)

private const val TAG = "ListViewModel"

class ListViewModel(
    private val repository: ItemRepository,
    private val backup: BackupManager,
    private val reminder: BackupReminder,
    private val pdf: PdfExporter
) : ViewModel() {
    private val failureState = MutableStateFlow<String?>(null)
    val exportFailure: StateFlow<String?> = failureState

    fun dismissFailure() {
        failureState.value = null
    }

    private val queryState = MutableStateFlow("")
    private val filterState = MutableStateFlow(ItemFilter())
    private val busyState = MutableStateFlow(false)
    private val messageChannel = Channel<String>(Channel.BUFFERED)
    private val reminderState = MutableStateFlow(false)

    val query: StateFlow<String> = queryState
    val filter: StateFlow<ItemFilter> = filterState
    val busy: StateFlow<Boolean> = busyState
    val messages = messageChannel.receiveAsFlow()

    /** Dialog "Sicherung empfohlen": einmal beim Start geprüft, solange dieses ViewModel lebt. */
    val backupReminder: StateFlow<Boolean> = reminderState

    var uiState by mutableStateOf(ListUiState())
        private set

    private var catalog = ListUiState()
    private var filtering: Job? = null

    init {
        viewModelScope.launch {
            repository.items.collect { items ->
                val first = catalog.loading
                catalog = withContext(Dispatchers.Default) {
                    ListUiState(
                        items = items,
                        totalCount = items.size,
                        types = items.filterOptions { it.type },
                        origins = items.filterOptions { it.origin },
                        loading = false
                    )
                }
                refresh()
                if (first) onFirstLoad(items.isNotEmpty())
            }
        }
    }

    private fun onFirstLoad(hasItems: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (reminder.isDue(hasItems)) reminderState.value = true
            try {
                repository.prune()
            } catch (_: android.database.SQLException) {
                Log.w(TAG, "Fotobereinigung übersprungen")
            }
        }
    }

    private fun refresh() {
        val all = catalog
        if (all.loading) return
        val query = queryState.value
        val filter = filterState.value
        filtering?.cancel()
        filtering = viewModelScope.launch {
            uiState = withContext(Dispatchers.Default) {
                val shown = all.items.filtered(query, filter)
                all.copy(items = shown, shownValue = shown.totalEuro())
            }
        }
    }

    /** "Später" (oder Dialog weggetippt): erst in 7 Tagen wieder erinnern. */
    fun postponeBackup() {
        reminderState.value = false
        reminder.mark()
    }

    /** "Jetzt exportieren": Dialog schließen; der Zeitpunkt wird erst nach erfolgreichem Export gespeichert. */
    fun closeBackupReminder() {
        reminderState.value = false
    }

    fun setQuery(text: String) {
        queryState.value = text
        refresh()
    }

    fun setFilter(filter: ItemFilter) {
        filterState.value = filter
        refresh()
    }

    /**
     * [open] öffnet den Zielstrom, z. B. über den ContentResolver; der Aufruf läuft im Hintergrund.
     * [discard] löscht die Zieldatei, wenn der Export scheitert, damit keine halbe Sicherung liegen bleibt.
     */
    fun export(open: () -> OutputStream?, discard: () -> Unit = {}, password: String? = null) = runBackup {
        val exported = withContext(Dispatchers.IO) {
            try {
                val stream = open() ?: throw BackupException("Die Datei konnte nicht angelegt werden.")
                stream.use { backup.export(it, password) }
            } catch (e: Exception) {
                try {
                    discard()
                } catch (cleanup: Exception) {
                    Log.w(TAG, "Unvollständige Sicherung konnte nicht gelöscht werden", cleanup)
                }
                throw e
            }
        }
        reminder.mark()
        "$exported Artikel exportiert"
    }

    /** Alle Artikel als druckbare PDF-Liste, neueste zuerst; [discard] wie bei [export]. */
    fun exportPdf(open: () -> OutputStream?, discard: () -> Unit = {}) = runBackup {
        val result = withContext(Dispatchers.IO) {
            try {
                val items = repository.items.first()
                val stream = open() ?: throw BackupException("Die Datei konnte nicht angelegt werden.")
                stream.use { pdf.write(items, it) }
            } catch (e: Exception) {
                try {
                    discard()
                } catch (cleanup: Exception) {
                    Log.w(TAG, "Unvollständiges PDF konnte nicht gelöscht werden", cleanup)
                }
                throw e
            }
        }
        val pages = if (result.pages == 1) "1 Seite" else "${result.pages} Seiten"
        "${result.items} Artikel als PDF exportiert ($pages)"
    }

    val preview = MutableStateFlow<Int?>(null)
    private var decision = CompletableDeferred<Boolean>()

    fun discardEmptyFile(discard: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                discard()
            } catch (_: Exception) {
                messageChannel.send("Leere Datei konnte nicht entfernt werden.")
            }
        }
    }

    fun confirmRestore(accept: Boolean) {
        decision.complete(accept)
    }

    fun restore(password: String? = null, open: () -> InputStream?) = runBackup {
        val restored = withContext(Dispatchers.IO) {
            val stream = open() ?: throw BackupException("Die Datei konnte nicht geöffnet werden.")
            stream.use {
                backup.restore(it, password) { count ->
                    decision = CompletableDeferred()
                    preview.value = count
                    try {
                        decision.await()
                    } finally {
                        preview.value = null
                    }
                }
            }
        }
        if (restored < 0) "Abgebrochen" else "$restored Artikel wiederhergestellt"
    }

    private fun runBackup(action: suspend () -> String) {
        if (busyState.value) return
        busyState.value = true
        viewModelScope.launch {
            val message = try {
                action()
            } catch (e: BackupPhotoException) {
                failureState.value = e.message
                return@launch
            } catch (e: BackupException) {
                e.message.orEmpty()
            } catch (e: IOException) {
                "Dateizugriff fehlgeschlagen: ${e.message.orEmpty()}"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Sicherung fehlgeschlagen", e)
                "Fehler bei der Sicherung: ${e.message.orEmpty()}"
            } finally {
                busyState.value = false
            }
            messageChannel.send(message)
        }
    }
}
