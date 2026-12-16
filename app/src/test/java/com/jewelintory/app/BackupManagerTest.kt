package com.jewelintory.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.jewelintory.app.data.AppDatabase
import com.jewelintory.app.data.BackupException
import com.jewelintory.app.data.BackupManager
import com.jewelintory.app.data.Item
import com.jewelintory.app.data.PhotoStore
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupManagerTest {
    private lateinit var db: AppDatabase
    private lateinit var photos: PhotoStore
    private lateinit var backup: BackupManager

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        photos = PhotoStore(context)
        photos.clearAll()
        backup = BackupManager(db, photos)
    }

    @After
    fun tearDown() {
        db.close()
        photos.clearAll()
    }

    private fun export(): ByteArray = ByteArrayOutputStream().also { out ->
        runBlocking { backup.export(out) }
    }.toByteArray()

    @Test
    fun `Export und Wiederherstellung ergeben denselben Bestand inklusive Foto`() = runBlocking {
        val photoBytes = byteArrayOf(1, 2, 3, 4, 5)
        photos.file("p.jpg").writeBytes(photoBytes)
        val dao = db.itemDao()
        dao.upsert(Item(alloy = "Gold", karat = 18, weightGrams = 5.5, stones = "Diamant", photoFile = "p.jpg"))
        dao.upsert(Item(alloy = "Silber", chainLengthCm = 45.0, origin = "Wien", value = 80.0))
        val before = dao.getAll()
        val file = export()

        dao.deleteAll()
        photos.clearAll()
        assertEquals(2, backup.restore(ByteArrayInputStream(file)))

        val after = dao.getAll()
        assertEquals(before.map { it.copy(photoFile = null) }, after.map { it.copy(photoFile = null) })
        assertNull(after[1].photoFile)
        assertArrayEquals(photoBytes, photos.file(after[0].photoFile!!).readBytes())
    }

    @Test
    fun `Export und Wiederherstellung behalten Name, Art und Gewichtseinheit`() = runBlocking {
        val dao = db.itemDao()
        dao.upsert(Item(name = "Omas Kette", type = "Kette", weightGrams = 0.5, weightUnit = "ct"))
        val before = dao.getAll()
        val file = export()
        dao.deleteAll()
        backup.restore(ByteArrayInputStream(file))
        assertEquals(before, dao.getAll())
    }

    @Test
    fun `Export und Wiederherstellung behalten alle Masse`() = runBlocking {
        val dao = db.itemDao()
        dao.upsert(
            Item(
                name = "Ehering",
                type = "Ring",
                alloy = "GG",
                chainLengthCm = 1.5,
                widthMm = 4.0,
                heightMm = 5.5,
                thicknessMm = 1.8,
                diameterMm = 17.2,
                ringSize = 54.0
            )
        )
        val before = dao.getAll()
        val file = export()
        dao.deleteAll()
        backup.restore(ByteArrayInputStream(file))
        assertEquals(before, dao.getAll())
    }

    @Test
    fun `negatives Mass wird abgelehnt`() {
        val content = """{"format":"jewelintory","version":1,"items":[{"diameterMm":-1}]}"""
        assertThrows(BackupException::class.java) {
            runBlocking { backup.restore(ByteArrayInputStream(content.toByteArray())) }
        }
    }

    @Test
    fun `aeltere Sicherung ohne Name, Art und Einheit wird importiert`() = runBlocking {
        val content = """{"format":"jewelintory","version":1,"items":[{"id":1,"alloy":"Gold","weightGrams":5.5}]}"""
        backup.restore(ByteArrayInputStream(content.toByteArray()))
        val item = db.itemDao().getAll().single()
        assertEquals("", item.name)
        assertEquals("", item.type)
        assertEquals("g", item.weightUnit)
        assertEquals(5.5, item.weightGrams!!, 0.0)
        assertNull(item.ringSize)
        assertNull(item.diameterMm)
    }

    @Test
    fun `unbekannte Gewichtseinheit wird abgelehnt`() {
        val content = """{"format":"jewelintory","version":1,"items":[{"weightUnit":"oz"}]}"""
        assertThrows(BackupException::class.java) {
            runBlocking { backup.restore(ByteArrayInputStream(content.toByteArray())) }
        }
    }

    @Test
    fun `Wiederherstellung ersetzt den bisherigen Bestand`() = runBlocking {
        val dao = db.itemDao()
        dao.upsert(Item(alloy = "Alt"))
        val file = export()
        dao.upsert(Item(alloy = "Neu"))

        backup.restore(ByteArrayInputStream(file))

        assertEquals(listOf("Alt"), dao.getAll().map { it.alloy })
    }

    @Test
    fun `ungueltige Datei wird abgelehnt und der Bestand bleibt`() = runBlocking {
        val dao = db.itemDao()
        dao.upsert(Item(alloy = "Gold"))

        listOf("kein json", "{}", """{"format":"anders","version":1,"items":[]}""").forEach { content ->
            assertThrows(BackupException::class.java) {
                runBlocking { backup.restore(ByteArrayInputStream(content.toByteArray())) }
            }
        }
        assertEquals(listOf("Gold"), dao.getAll().map { it.alloy })
    }

    @Test
    fun `neuere Version wird abgelehnt`() {
        val content = """{"format":"jewelintory","version":99,"items":[]}"""
        assertThrows(BackupException::class.java) {
            runBlocking { backup.restore(ByteArrayInputStream(content.toByteArray())) }
        }
    }

    @Test
    fun `ungueltige Werte werden abgelehnt`() = runBlocking {
        db.itemDao().upsert(Item(alloy = "Gold"))
        val content = """{"format":"jewelintory","version":1,"items":[{"id":1,"karat":99}]}"""
        assertThrows(BackupException::class.java) {
            runBlocking { backup.restore(ByteArrayInputStream(content.toByteArray())) }
        }
        assertEquals(1, db.itemDao().getAll().size)
    }

    @Test
    fun `doppelte IDs werden abgelehnt und hinterlassen keine Fotos`() = runBlocking {
        db.itemDao().upsert(Item(alloy = "Gold"))
        val item = """{"id":5,"photo":"AQID"}"""
        val content = """{"format":"jewelintory","version":1,"items":[$item,$item]}"""
        assertThrows(BackupException::class.java) {
            runBlocking { backup.restore(ByteArrayInputStream(content.toByteArray())) }
        }
        assertEquals(1, db.itemDao().getAll().size)
        assertEquals(0, photos.dir.listFiles()?.size ?: 0)
    }

    @Test
    fun `Fehler beim Lesen hinterlaesst keine Foto-Dateien`() = runBlocking {
        val content = """{"format":"jewelintory","version":1,"items":[{"photo":"AQID"},{"karat":99}]}"""
        assertThrows(BackupException::class.java) {
            runBlocking { backup.restore(ByteArrayInputStream(content.toByteArray())) }
        }
        assertEquals(0, photos.dir.listFiles()?.size ?: 0)
    }
}
