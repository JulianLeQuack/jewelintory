package com.jewelintory.app.ui

import android.net.Uri
import android.os.Bundle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jewelintory.app.data.Item
import com.jewelintory.app.data.ItemRepository
import com.jewelintory.app.data.PhotoImportException
import com.jewelintory.app.data.PhotoStore
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val KEY_PENDING_PHOTO = "pendingPhoto"
private const val KEY_CAPTURE = "capture"
private const val PHOTO_ERROR = "Das Foto konnte nicht geladen werden."

internal fun photoErrorMessage(e: Throwable): String = when (e) {
    is SecurityException -> "$PHOTO_ERROR Zugriff verweigert."
    is java.io.FileNotFoundException -> "$PHOTO_ERROR Datei nicht gefunden."
    is PhotoImportException -> if (e.message?.startsWith("Bildformat nicht lesbar") == true) {
        "$PHOTO_ERROR Bildformat nicht lesbar."
    } else {
        "$PHOTO_ERROR Bitte Bildformat und Speicherplatz prüfen."
    }
    else -> "$PHOTO_ERROR Bitte Bildformat und Speicherplatz prüfen."
}

class EditViewModel(
    private val itemId: Long,
    private val repository: ItemRepository,
    private val photos: PhotoStore,
    private val saved: SavedStateHandle = SavedStateHandle()
) : ViewModel() {
    private val restoredForm: EditForm? = saved.get<Bundle>(KEY_FORM)?.toEditForm()

    var form by mutableStateOf(restoredForm ?: EditForm())
        private set
    var errors by mutableStateOf(EditErrors())
        private set
    var loaded by mutableStateOf(itemId == 0L)
        private set
    var notFound by mutableStateOf(false)
        private set

    /** Speichern oder Löschen läuft; weitere Tipps werden ignoriert. */
    var busy by mutableStateOf(false)
        private set
    var photoError by mutableStateOf<String?>(null)
        private set

    private var original: Item? = null

    /** Neu aufgenommenes, noch nicht gespeichertes Foto. Wird verworfen, wenn nicht gespeichert wird. */
    private var pendingPhoto: String?
        get() = saved[KEY_PENDING_PHOTO]
        set(value) {
            saved[KEY_PENDING_PHOTO] = value
        }
    private var finished = false

    init {
        if (itemId != 0L) {
            viewModelScope.launch {
                val item = repository.get(itemId)
                if (item == null) {
                    notFound = true
                } else {
                    original = item
                    if (restoredForm == null) applyForm(item.toEditForm())
                }
                loaded = true
            }
        }
    }

    private fun applyForm(value: EditForm) {
        form = value
        saved[KEY_FORM] = value.toBundle()
    }

    fun update(transform: (EditForm) -> EditForm) {
        applyForm(transform(form))
        errors = EditErrors()
    }

    /** Legt die Datei für ein Kamerafoto an. Ihr Name übersteht Neuaufbau und Prozess-Tod. */
    fun newCaptureFile(): File = photos.newCaptureFile().also { saved[KEY_CAPTURE] = it.name }

    /** Ergebnis der Kamera: übernimmt das Foto oder räumt die leere Datei weg. */
    fun onCaptureResult(taken: Boolean) {
        val name = saved.remove<String>(KEY_CAPTURE) ?: return
        val file = photos.captureFile(name)
        if (taken) importPhoto(Uri.fromFile(file), deleteAfter = file) else file.delete()
    }

    fun importPhoto(uri: Uri, deleteAfter: File? = null) {
        if (busy) return
        busy = true
        photoError = null
        viewModelScope.launch {
            val name = try {
                withContext(Dispatchers.IO) {
                    try {
                        photos.importFromUri(uri)
                    } finally {
                        deleteAfter?.delete()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                photoError = photoErrorMessage(e)
                return@launch
            } finally {
                busy = false
            }
            photos.delete(pendingPhoto)
            pendingPhoto = name
            update { it.copy(photoFile = name) }
        }
    }

    fun removePhoto() {
        if (busy) return
        photos.delete(pendingPhoto)
        pendingPhoto = null
        photoError = null
        update { it.copy(photoFile = null) }
    }

    var writeError by mutableStateOf<String?>(null)
        private set

    private fun write(onDone: () -> Unit, operation: suspend () -> Unit) {
        busy = true
        writeError = null
        viewModelScope.launch {
            try {
                operation()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                writeError = "Änderung fehlgeschlagen. Bitte Speicherplatz prüfen und erneut versuchen."
                busy = false
                return@launch
            }
            finished = true
            onDone()
        }
    }

    fun save(onDone: () -> Unit) {
        if (busy) return
        val base = original ?: Item()
        val (item, found) = form.validate(base)
        errors = found
        if (item == null) return
        write(onDone) { repository.save(item, previousPhoto = original?.photoFile) }
    }

    fun delete(onDone: () -> Unit) {
        if (busy) return
        val item = original ?: return
        write(onDone) {
            repository.delete(item)
            photos.delete(pendingPhoto)
        }
    }

    override fun onCleared() {
        if (!finished && !busy) photos.delete(pendingPhoto)
        saved.get<String>(KEY_CAPTURE)?.let { photos.captureFile(it).delete() }
    }
}
