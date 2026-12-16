package com.jewelintory.app.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jewelintory.app.data.BackupException
import com.jewelintory.app.data.BackupManager
import com.jewelintory.app.data.Item
import com.jewelintory.app.data.ItemFilter
import com.jewelintory.app.data.ItemRepository
import com.jewelintory.app.data.filtered
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ListUiState(
    val items: List<Item> = emptyList(),
    val totalCount: Int = 0,
    val shownValue: Double = 0.0,
    val loading: Boolean = true
)

private const val TAG = "ListViewModel"

class ListViewModel(repository: ItemRepository, private val backup: BackupManager) : ViewModel() {
    private val queryState = MutableStateFlow("")
    private val filterState = MutableStateFlow(ItemFilter())
    private val busyState = MutableStateFlow(false)
    private val messageChannel = Channel<String>(Channel.BUFFERED)

    val query: StateFlow<String> = queryState
    val filter: StateFlow<ItemFilter> = filterState
    val busy: StateFlow<Boolean> = busyState
    val messages = messageChannel.receiveAsFlow()

    val uiState: StateFlow<ListUiState> =
        combine(repository.items, queryState, filterState) { items, query, filter ->
            val shown = items.filtered(query, filter)
            ListUiState(
                items = shown,
                totalCount = items.size,
                shownValue = shown.sumOf { it.value ?: 0.0 },
                loading = false
            )
        }.flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListUiState())

    fun setQuery(text: String) {
        queryState.value = text
    }

    fun setFilter(filter: ItemFilter) {
        filterState.value = filter
    }

    /**
     * [open] öffnet den Zielstrom, z. B. über den ContentResolver; der Aufruf läuft im Hintergrund.
     * [discard] löscht die Zieldatei, wenn der Export scheitert, damit keine halbe Sicherung liegen bleibt.
     */
    fun export(open: () -> OutputStream?, discard: () -> Unit = {}) = runBackup {
        val exported = withContext(Dispatchers.IO) {
            try {
                val stream = open() ?: throw BackupException("Die Datei konnte nicht angelegt werden.")
                stream.use { backup.export(it) }
            } catch (e: Exception) {
                try {
                    discard()
                } catch (cleanup: Exception) {
                    Log.w(TAG, "Unvollständige Sicherung konnte nicht gelöscht werden", cleanup)
                }
                throw e
            }
        }
        "$exported Artikel exportiert"
    }

    fun restore(open: () -> InputStream?) = runBackup {
        val restored = withContext(Dispatchers.IO) {
            val stream = open() ?: throw BackupException("Die Datei konnte nicht geöffnet werden.")
            stream.use { backup.restore(it) }
        }
        "$restored Artikel wiederhergestellt"
    }

    private fun runBackup(action: suspend () -> String) {
        if (busyState.value) return
        busyState.value = true
        viewModelScope.launch {
            val message = try {
                action()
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
