package com.jewelintory.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.jewelintory.app.data.AppDatabase
import com.jewelintory.app.data.BackupManager
import com.jewelintory.app.data.ItemRepository
import com.jewelintory.app.data.PhotoStore
import com.jewelintory.app.ui.ListViewModel
import java.io.IOException
import java.io.OutputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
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

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        photos = PhotoStore(context)
        vm = ListViewModel(ItemRepository(db.itemDao(), photos), BackupManager(db, photos))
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
}
