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
import com.jewelintory.app.data.Measure
import com.jewelintory.app.data.OTHER_CHOICE
import com.jewelintory.app.data.PhotoImportException
import com.jewelintory.app.data.PhotoStore
import com.jewelintory.app.data.WEIGHT_UNIT_G
import com.jewelintory.app.data.canonicalType
import com.jewelintory.app.data.findAlloy
import com.jewelintory.app.data.measuresFor
import com.jewelintory.app.util.gramsToWeight
import com.jewelintory.app.util.toDecimalOrNull
import com.jewelintory.app.util.toInputText
import com.jewelintory.app.util.weightToGrams
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Eingaben als Text. Art und Legierung sind der Text im Drop-down; bei "Andere" gilt der Freitext darunter. */
data class EditForm(
    val photoFile: String? = null,
    val name: String = "",
    val type: String = "",
    val otherType: String = "",
    val alloy: String = "",
    val otherAlloy: String = "",
    val weight: String = "",
    val weightUnit: String = WEIGHT_UNIT_G,
    val measures: Map<Measure, String> = emptyMap(),
    val stones: String = "",
    val karat: String = "",
    val origin: String = "",
    val value: String = ""
) {
    val typeIsOther: Boolean get() = isOther(type)
    val alloyIsOther: Boolean get() = isOther(alloy)

    fun measure(m: Measure): String = measures[m].orEmpty()

    fun withMeasure(m: Measure, text: String): EditForm = copy(measures = measures + (m to text))

    /** Maße im Formular: die der gewählten Art, dazu alle bereits ausgefüllten, damit nichts verdeckt wird. */
    val shownMeasures: List<Measure>
        get() {
            val forType = measuresFor(if (isOther(type)) "" else type)
            return forType + Measure.entries.filter { it !in forType && measure(it).isNotBlank() }
        }
}

data class EditErrors(
    val name: Boolean = false,
    val type: Boolean = false,
    val otherType: Boolean = false,
    val alloy: Boolean = false,
    val weight: Boolean = false,
    val measures: Set<Measure> = emptySet(),
    val karat: Boolean = false,
    val value: Boolean = false
) {
    val any: Boolean
        get() = name || type || otherType || alloy || weight || measures.isNotEmpty() || karat || value
}

private fun isOther(text: String) = text.trim().equals(OTHER_CHOICE, ignoreCase = true)

/** Prüft das Formular. Gibt den fertigen Artikel zurück oder die Fehler. Name und Art sind Pflicht. */
fun EditForm.validate(base: Item): Pair<Item?, EditErrors> {
    val weightValue = weight.toDecimalOrNull()
    val measureValues = Measure.entries.associateWith { measure(it).toDecimalOrNull() }
    val valueValue = value.toDecimalOrNull()
    val karatValue = karat.trim().toIntOrNull()
    val typeValue = if (isOther(type)) otherType.trim() else canonicalType(type)
    val alloyValue = when {
        alloy.isBlank() -> ""
        isOther(alloy) -> otherAlloy.trim()
        else -> findAlloy(alloy)?.code
    }
    val errors = EditErrors(
        name = name.isBlank(),
        type = !isOther(type) && typeValue == null,
        otherType = isOther(type) && typeValue.isNullOrEmpty(),
        alloy = alloyValue == null,
        weight = weight.isNotBlank() && weightValue == null,
        measures = Measure.entries.filter { measure(it).isNotBlank() && measureValues[it] == null }.toSet(),
        karat = karat.isNotBlank() && (karatValue == null || karatValue !in 1..MAX_KARAT),
        value = value.isNotBlank() && valueValue == null
    )
    if (errors.any) return null to errors
    val item = base.copy(
        photoFile = photoFile,
        name = name.trim(),
        type = typeValue.orEmpty(),
        alloy = alloyValue.orEmpty(),
        weightGrams = weightValue?.let { weightToGrams(it, weightUnit) },
        weightUnit = weightUnit,
        chainLengthCm = measureValues[Measure.LENGTH],
        widthMm = measureValues[Measure.WIDTH],
        heightMm = measureValues[Measure.HEIGHT],
        thicknessMm = measureValues[Measure.THICKNESS],
        diameterMm = measureValues[Measure.DIAMETER],
        ringSize = measureValues[Measure.RING_SIZE],
        stones = stones.trim(),
        karat = karatValue,
        origin = origin.trim(),
        value = valueValue
    )
    return item to errors
}

/** Formular zu einem gespeicherten Artikel. Art oder Legierung außerhalb der Liste erscheinen als "Andere". */
fun Item.toEditForm(): EditForm {
    val listedType = canonicalType(type)
    val listedAlloy = findAlloy(alloy)
    return EditForm(
        photoFile = photoFile,
        name = name,
        type = listedType ?: if (type.isBlank()) "" else OTHER_CHOICE,
        otherType = if (listedType == null) type.trim() else "",
        alloy = listedAlloy?.label ?: if (alloy.isBlank()) "" else OTHER_CHOICE,
        otherAlloy = if (listedAlloy == null) alloy.trim() else "",
        weight = weightGrams?.let { gramsToWeight(it, weightUnit) }.toInputText(),
        weightUnit = weightUnit,
        measures = Measure.entries.mapNotNull { m -> m.read(this)?.let { m to it.toInputText() } }.toMap(),
        stones = stones,
        karat = karat?.toString().orEmpty(),
        origin = origin,
        value = value.toInputText()
    )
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
    putString("otherType", otherType)
    putString("alloy", alloy)
    putString("otherAlloy", otherAlloy)
    putString("weight", weight)
    putString("weightUnit", weightUnit)
    measures.forEach { (m, text) -> putString("measure_${m.name}", text) }
    putString("stones", stones)
    putString("karat", karat)
    putString("origin", origin)
    putString("value", value)
}

private fun Bundle.toEditForm(): EditForm = EditForm(
    photoFile = getString("photoFile"),
    name = getString("name").orEmpty(),
    type = getString("type").orEmpty(),
    otherType = getString("otherType").orEmpty(),
    alloy = getString("alloy").orEmpty(),
    otherAlloy = getString("otherAlloy").orEmpty(),
    weight = getString("weight").orEmpty(),
    weightUnit = getString("weightUnit") ?: WEIGHT_UNIT_G,
    measures = Measure.entries.mapNotNull { m -> getString("measure_${m.name}")?.let { m to it } }.toMap(),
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
