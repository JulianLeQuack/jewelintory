package com.jewelintory.app

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.jewelintory.app.data.AppDatabase
import com.jewelintory.app.data.Item
import com.jewelintory.app.data.ItemRepository
import com.jewelintory.app.data.Measure
import com.jewelintory.app.data.PhotoImportException
import com.jewelintory.app.data.PhotoStore
import com.jewelintory.app.ui.EditViewModel
import com.jewelintory.app.ui.photoErrorMessage
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EditViewModelTest {
    private lateinit var db: AppDatabase
    private lateinit var photos: PhotoStore
    private lateinit var repository: ItemRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        photos = PhotoStore(context)
        photos.clearAll()
        repository = ItemRepository(db.itemDao(), photos)
    }

    @After
    fun tearDown() {
        db.close()
        photos.clearAll()
    }

    private fun viewModel(saved: SavedStateHandle, id: Long = 0L) = EditViewModel(id, repository, photos, saved)

    @Test
    fun `Kamerafoto geht nach Neuaufbau der App nicht verloren`() {
        val saved = SavedStateHandle()
        val file = viewModel(saved).newCaptureFile()
        val bitmap = Bitmap.createBitmap(20, 10, Bitmap.Config.ARGB_8888)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 80, it) }

        // Nach Drehen oder Prozess-Tod liefert die Kamera ihr Ergebnis an ein neues ViewModel.
        val restored = viewModel(saved)
        restored.onCaptureResult(taken = true)

        waitUntil { restored.form.photoFile != null || restored.photoError != null }
        assertFalse(file.exists())
    }

    @Test
    fun `abgebrochene Kamera raeumt die Datei auch nach Neuaufbau weg`() {
        val saved = SavedStateHandle()
        val file = viewModel(saved).newCaptureFile()
        viewModel(saved).onCaptureResult(taken = false)
        assertFalse(file.exists())
    }

    @Test
    fun `Fehler beim Foto-Import wird gemeldet statt abzustuerzen`() {
        val vm = viewModel(SavedStateHandle())
        // Nicht lesbare Quelle, z. B. ein inzwischen gelöschtes Bild: Öffnen wirft eine Exception.
        vm.importPhoto(Uri.fromFile(File(photos.dir, "fehlt.jpg")))
        waitUntil { vm.photoError != null }
        assertNull(vm.form.photoFile)
        assertTrue(vm.photoError!!.contains("Datei nicht gefunden"))
    }

    @Test
    fun `Fehlertext nennt die Ursache des Foto-Fehlers`() {
        val reason = photoErrorMessage(PhotoImportException("Bildformat nicht lesbar (image/heic)"))
        assertTrue(reason.startsWith("Das Foto konnte nicht geladen werden."))
        assertFalse(reason.contains("image/heic"))
        assertTrue(photoErrorMessage(SecurityException("keine Berechtigung")).contains("Zugriff verweigert"))
    }

    @Test
    fun `Eingaben ueberstehen Prozess-Tod`() {
        val saved = SavedStateHandle()
        viewModel(saved).update {
            it.copy(type = "Andere", otherType = "Kamee", alloy = "Gold", weight = "5,5")
                .withMeasure(Measure.DIAMETER, "17,2")
        }
        val restored = viewModel(saved)
        assertEquals("Andere", restored.form.type)
        assertEquals("Kamee", restored.form.otherType)
        assertEquals("Gold", restored.form.alloy)
        assertEquals("5,5", restored.form.weight)
        assertEquals("17,2", restored.form.measure(Measure.DIAMETER))
    }

    @Test
    fun `gesicherte Eingaben werden beim Laden des Artikels nicht ueberschrieben`() {
        val id = runBlocking {
            db.itemDao().upsert(Item(alloy = "Silber"))
            db.itemDao().getAll().single().id
        }
        val saved = SavedStateHandle()
        val first = viewModel(saved, id)
        waitUntil { first.loaded }
        first.update { it.copy(alloy = "Gold") }

        val restored = viewModel(saved, id)
        waitUntil { restored.loaded }
        assertEquals("Gold", restored.form.alloy)
    }

    @Test
    fun `Doppeltipp auf Speichern legt den Artikel nur einmal an`() {
        val vm = viewModel(SavedStateHandle())
        vm.update { it.copy(name = "Kette", type = "Kette") }
        var done = 0
        vm.save { done++ }
        vm.save { done++ }
        assertTrue(vm.busy)

        waitUntil { done >= 1 }
        settle()
        assertEquals(1, done)
        assertEquals(1, runBlocking { db.itemDao().getAll() }.size)
    }

    @Test
    fun `ungueltiges Formular sperrt das Speichern nicht`() {
        val vm = viewModel(SavedStateHandle())
        vm.save {}
        assertTrue(vm.errors.name && vm.errors.type)
        assertFalse(vm.busy)
    }
}
