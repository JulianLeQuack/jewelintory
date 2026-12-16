package com.jewelintory.app.ui

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jewelintory.app.data.Item
import com.jewelintory.app.data.ItemRepository
import com.jewelintory.app.data.MAX_KARAT
import com.jewelintory.app.data.PhotoStore
import com.jewelintory.app.util.toDecimalOrNull
import com.jewelintory.app.util.toInputText
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class EditForm(
    val photoFile: String? = null,
    val alloy: String = "",
    val weight: String = "",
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
            listOf(alloy, weight, chainLength, stones, karat, origin, value).all { it.isBlank() }
    )
    if (errors.any) return null to errors
    val item = base.copy(
        photoFile = photoFile,
        alloy = alloy.trim(),
        weightGrams = weightValue,
        chainLengthCm = chainValue,
        stones = stones.trim(),
        karat = karatValue,
        origin = origin.trim(),
        value = valueValue
    )
    return item to errors
}

class EditViewModel(private val itemId: Long, private val repository: ItemRepository, private val photos: PhotoStore) :
    ViewModel() {
    var form by mutableStateOf(EditForm())
        private set
    var errors by mutableStateOf(EditErrors())
        private set
    var loaded by mutableStateOf(itemId == 0L)
        private set
    var notFound by mutableStateOf(false)
        private set

    private var original: Item? = null

    /** Neu aufgenommenes, noch nicht gespeichertes Foto. Wird verworfen, wenn nicht gespeichert wird. */
    private var pendingPhoto: String? = null
    private var finished = false

    init {
        if (itemId != 0L) {
            viewModelScope.launch {
                val item = repository.get(itemId)
                if (item == null) {
                    notFound = true
                } else {
                    original = item
                    form = EditForm(
                        photoFile = item.photoFile,
                        alloy = item.alloy,
                        weight = item.weightGrams.toInputText(),
                        chainLength = item.chainLengthCm.toInputText(),
                        stones = item.stones,
                        karat = item.karat?.toString().orEmpty(),
                        origin = item.origin,
                        value = item.value.toInputText()
                    )
                }
                loaded = true
            }
        }
    }

    fun update(transform: (EditForm) -> EditForm) {
        form = transform(form)
        errors = EditErrors()
    }

    fun importPhoto(uri: Uri, deleteAfter: File? = null) {
        viewModelScope.launch {
            val name = withContext(Dispatchers.IO) {
                try {
                    photos.importFromUri(uri)
                } finally {
                    deleteAfter?.delete()
                }
            }
            if (name != null) {
                photos.delete(pendingPhoto)
                pendingPhoto = name
                update { it.copy(photoFile = name) }
            }
        }
    }

    fun removePhoto() {
        photos.delete(pendingPhoto)
        pendingPhoto = null
        update { it.copy(photoFile = null) }
    }

    fun save(onDone: () -> Unit) {
        val base = original ?: Item()
        val (item, found) = form.validate(base)
        errors = found
        if (item == null) return
        viewModelScope.launch {
            repository.save(item, previousPhoto = original?.photoFile)
            finished = true
            onDone()
        }
    }

    fun delete(onDone: () -> Unit) {
        val item = original ?: return
        viewModelScope.launch {
            repository.delete(item)
            photos.delete(pendingPhoto)
            finished = true
            onDone()
        }
    }

    override fun onCleared() {
        if (!finished) photos.delete(pendingPhoto)
    }
}
