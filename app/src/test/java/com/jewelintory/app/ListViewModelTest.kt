package com.jewelintory.app

import android.content.Context
import android.content.SharedPreferences
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.jewelintory.app.data.AppDatabase
import com.jewelintory.app.data.BackupManager
import com.jewelintory.app.data.BackupReminder
import com.jewelintory.app.data.Item
import com.jewelintory.app.data.ItemRepository
import com.jewelintory.app.data.PdfExporter
import com.jewelintory.app.data.PhotoStore
import com.jewelintory.app.ui.ListViewModel
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ListViewModelTest {
    private lateinit var db: AppDatabase
    private lateinit var photos: PhotoStore
    private lateinit var vm: ListViewModel
    private lateinit var reminder: BackupReminder
    private lateinit var prefs: SharedPreferences

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        photos = PhotoStore(context)
        // Frist schon gestartet: Der Start-Check des ViewModels schreibt dann nichts, was die Tests stören könnte.
        prefs = context.getSharedPreferences("test-reminder", Context.MODE_PRIVATE).apply {
            edit().clear().putLong(BackupReminder.KEY_LAST, System.currentTimeMillis()).commit()
        }
        reminder = BackupReminder(prefs)
        vm =
            ListViewModel(
                ItemRepository(db.itemDao(), photos),
                BackupManager(db, photos),
                reminder,
                PdfExporter(photos)
            )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun nextMessage(): String {
        waitUntil { !vm.busy.value }
        settle(0)
        return runBlocking { vm.messages.first() }
    }

    @Test
    fun `gescheiterter Export loescht die angefangene Datei`() {
        val failing = object : OutputStream() {
            override fun write(b: Int): Unit = throw IOException("Speicher voll")
        }
        var discarded = false
        vm.export(open = { failing }, discard = { discarded = true })
        assertTrue(nextMessage().startsWith("Dateizugriff fehlgeschlagen"))
        assertTrue(discarded)
    }

    @Test
    fun `unerwarteter Fehler beim Export wird gemeldet statt abzustuerzen`() {
        vm.export(open = { throw SecurityException("keine Berechtigung") })
        assertTrue(nextMessage().contains("keine Berechtigung"))
    }

    private fun lastMarkedEightDaysAgo() {
        val eightDaysAgo = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(8)
        prefs.edit().putLong(BackupReminder.KEY_LAST, eightDaysAgo).commit()
    }

    private fun markedJustNow() =
        System.currentTimeMillis() - prefs.getLong(BackupReminder.KEY_LAST, 0) < TimeUnit.MINUTES.toMillis(1)

    @Test
    fun `faellige Erinnerung erscheint beim Start und Spaeter schiebt sie auf`() {
        val repository = ItemRepository(db.itemDao(), photos)
        runBlocking { repository.save(Item(name = "Ring"), null) }
        lastMarkedEightDaysAgo()
        val started = ListViewModel(repository, BackupManager(db, photos), BackupReminder(prefs), PdfExporter(photos))
        waitUntil { started.backupReminder.value }

        started.postponeBackup()
        assertFalse(started.backupReminder.value)
        assertTrue(markedJustNow())
    }

    @Test
    fun `erfolgreicher Export setzt die Erinnerung zurueck`() {
        lastMarkedEightDaysAgo()
        vm.export(open = { ByteArrayOutputStream() })
        assertEquals("0 Artikel exportiert", nextMessage())
        assertTrue(markedJustNow())
    }

    @Test
    fun `gescheiterter Export setzt die Erinnerung nicht zurueck`() {
        lastMarkedEightDaysAgo()
        vm.export(open = { throw IOException("Speicher voll") })
        nextMessage()
        assertFalse(markedJustNow())
    }
}
