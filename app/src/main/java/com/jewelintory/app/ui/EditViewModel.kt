package com.jewelintory.app.ui

import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jewelintory.app.data.Item
import com.jewelintory.app.data.ItemRepository
import com.jewelintory.app.data.MAX_KARAT
import com.jewelintory.app.data.PhotoImportException
import com.jewelintory.app.data.PhotoStore
import com.jewelintory.app.data.WEIGHT_UNIT_G
import com.jewelintory.app.util.gramsToWeight
import com.jewelintory.app.util.toDecimalOrNull
import com.jewelintory.app.util.toInputText
import com.jewelintory.app.util.weightToGrams
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class EditForm(
    val photoFile: String? = null,
    val name: String = "",
    val type: String = "",
    val alloy: String = "",
    val weight: String = "",
    val weightUnit: String = WEIGHT_UNIT_G,
    val chainLength: String = "",
    val stones: String = "",
    val karat: String = "",
    val origin: String = "",
    val value: String = ""
)

data class EditErrors(
    val weight: Boolean = false,
    val chainLength: Boolean = false,
    val karat: Boolean = false,
    val value: Boolean = false,
    val empty: Boolean = false
) {
    val any: Boolean get() = weight || chainLength || karat || value || empty
}

/** Prüft das Formular. Gibt den fertigen Artikel zurück oder die Fehler. */
fun EditForm.validate(base: Item): Pair<Item?, EditErrors> {
    val weightValue = weight.toDecimalOrNull()
    val chainValue = chainLength.toDecimalOrNull()
    val valueValue = value.toDecimalOrNull()
    val karatValue = karat.trim().toIntOrNull()
    val errors = EditErrors(
        weight = weight.isNotBlank() && weightValue == null,
        chainLength = chainLength.isNotBlank() && chainValue == null,
        karat = karat.isNotBlank() && (karatValue == null || karatValue !in 1..MAX_KARAT),
        value = value.isNotBlank() && valueValue == null,
        empty = photoFile == null &&
            listOf(name, type, alloy, weight, chainLength, stones, karat, origin, value).all { it.isBlank() }
    )
    if (errors.any) return null to errors
    val item = base.copy(
        photoFile = photoFile,
        name = name.trim(),
        type = type.trim(),
        alloy = alloy.trim(),
        weightGrams = weightValue?.let { weightToGrams(it, weightUnit) },
        weightUnit = weightUnit,
        chainLengthCm = chainValue,
        stones = stones.trim(),
        karat = karatValue,
        origin = origin.trim(),
        value = valueValue
    )
    return item to errors
}

/** Bleibt bei Neuaufbau und Prozess-Tod erhalten, damit Eingaben und Fotos nicht verloren gehen. */
private const val KEY_FORM = "form"
private const val KEY_PENDING_PHOTO = "pendingPhoto"
private const val KEY_CAPTURE = "capture"
private const val TAG = "EditViewModel"
private const val PHOTO_ERROR = "Das Foto konnte nicht geladen werden."

/** Fehlertext mit Ursache, damit ein gemeldeter Fehler auf dem Gerät diagnostizierbar ist. */
internal fun photoErrorMessage(e: Throwable): String {
    val detail = if (e is PhotoImportException) e.message else "${e.javaClass.simpleName}: ${e.message}"
    return "$PHOTO_ERROR ($detail)"
}

private fun EditForm.toBundle(): Bundle = Bundle().apply {
    putString("photoFile", photoFile)
    putString("name", name)
    putString("type", type)
    putString("alloy", alloy)
    putString("weight", weight)
    putString("weightUnit", weightUnit)
    putString("chainLength", chainLength)
    putString("stones", stones)
    putString("karat", karat)
    putString("origin", origin)
    putString("value", value)
}

private fun Bundle.toEditForm(): EditForm = EditForm(
    photoFile = getString("photoFile"),
    name = getString("name").orEmpty(),
    type = getString("type").orEmpty(),
    alloy = getString("alloy").orEmpty(),
    weight = getString("weight").orEmpty(),
    weightUnit = getString("weightUnit") ?: WEIGHT_UNIT_G,
    chainLength = getString("chainLength").orEmpty(),
    stones = getString("stones").orEmpty(),
    karat = getString("karat").orEmpty(),
    origin = getString("origin").orEmpty(),
    value = getString("value").orEmpty()
)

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
                    if (restoredForm == null) {
                        applyForm(
                            EditForm(
                                photoFile = item.photoFile,
                                name = item.name,
                                type = item.type,
                                alloy = item.alloy,
                                weight = item.weightGrams?.let { gramsToWeight(it, item.weightUnit) }.toInputText(),
                                weightUnit = item.weightUnit,
                                chainLength = item.chainLengthCm.toInputText(),
                                stones = item.stones,
                                karat = item.karat?.toString().orEmpty(),
                                origin = item.origin,
                                value = item.value.toInputText()
                            )
                        )
                    }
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
                Log.e(TAG, "Foto-Import fehlgeschlagen: $uri", e)
                photoError = photoErrorMessage(e)
                return@launch
            }
            photos.delete(pendingPhoto)
            pendingPhoto = name
            update { it.copy(photoFile = name) }
        }
    }

    fun removePhoto() {
        photos.delete(pendingPhoto)
        pendingPhoto = null
        photoError = null
        update { it.copy(photoFile = null) }
    }

    fun save(onDone: () -> Unit) {
        if (busy) return
        val base = original ?: Item()
        val (item, found) = form.validate(base)
        errors = found
        if (item == null) return
        busy = true
        viewModelScope.launch {
            repository.save(item, previousPhoto = original?.photoFile)
            finished = true
            onDone()
        }
    }

    fun delete(onDone: () -> Unit) {
        if (busy) return
        val item = original ?: return
        busy = true
        viewModelScope.launch {
            repository.delete(item)
            photos.delete(pendingPhoto)
            finished = true
            onDone()
        }
    }

    override fun onCleared() {
        if (!finished) photos.delete(pendingPhoto)
        saved.get<String>(KEY_CAPTURE)?.let { photos.captureFile(it).delete() }
    }
}
