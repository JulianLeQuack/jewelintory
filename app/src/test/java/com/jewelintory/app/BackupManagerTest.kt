package com.jewelintory.app

import android.content.Context
import android.graphics.Bitmap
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
        val photoBytes = ByteArrayOutputStream().also {
            Bitmap.createBitmap(20, 10, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 80, it)
        }.toByteArray()
        photos.file("p.jpg").writeBytes(photoBytes)
        val dao = db.itemDao()
        dao.upsert(Item(alloy = "Gold", karat = 18, weightGrams = 5.5, stones = "Diamant", photoFile = "p.jpg"))
        dao.upsert(Item(alloy = "Silber", chainLengthCm = 45.0, origin = "Wien", valueCents = 8000L))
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

        listOf(
            "kein json",
            "{}",
            """{"format":"anders","version":1,"items":[]}""",
            """{"format":"jewelintory","version":1}""",
            """{"format":"jewelintory","items":[]}""",
            """{"format":"jewelintory","version":1,"items":[],"items":[]}""",
            """{"format":"jewelintory","version":1,"items":[]} true"""
        ).forEach { content ->
            assertThrows(BackupException::class.java) {
                runBlocking { backup.restore(ByteArrayInputStream(content.toByteArray())) }
            }
        }
        assertEquals(listOf("Gold"), dao.getAll().map { it.alloy })
    }

    @Test
    fun `fehlendes Foto bricht Export ab`() {
        runBlocking { db.itemDao().upsert(Item(id = 7, name = "Ring", photoFile = "fehlt.jpg")) }
        val error = assertThrows(BackupException::class.java) { export() }
        assertEquals("Sicherung abgebrochen. Ring (#7): Foto fehlt.", error.message)
    }

    @Test
    fun `zu grosses Foto nennt Art und ID bei fehlendem Namen`() {
        java.io.RandomAccessFile(photos.file("gross.jpg"), "rw").use { it.setLength(4L * 1024 * 1024 + 1) }
        runBlocking { db.itemDao().upsert(Item(id = 8, type = "Kette", photoFile = "gross.jpg")) }
        val error = assertThrows(BackupException::class.java) { export() }
        assertEquals("Sicherung abgebrochen. Kette (#8): Foto größer als 4 MiB.", error.message)
    }

    @Test
    fun `Abbruch nach Vorschau behaelt Bestand`() = runBlocking {
        val empty = export()
        db.itemDao().upsert(Item(name = "Alt"))
        backup.restore(empty.inputStream()) { false }
        assertEquals("Alt", db.itemDao().getAll().single().name)
    }

    @Test
    fun `geschuetzte Sicherung prueft Passwort und Inhalt`() {
        val out = ByteArrayOutputStream()
        val password = "test-passwort-42"
        runBlocking {
            db.itemDao().upsert(Item(name = "Ring", valueCents = 1234L))
            backup.export(out, password)
            db.itemDao().deleteAll()
        }
        val bytes = out.toByteArray()
        assertThrows(BackupException::class.java) {
            runBlocking { backup.restore(bytes.inputStream(), "falsch") }
        }
        runBlocking {
            assertEquals(0, db.itemDao().getAll().size)
            backup.restore(bytes.inputStream(), password)
            assertEquals(1234L, db.itemDao().getAll().single().valueCents)
        }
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
        val item = """{"id":5}"""
        val content = """{"format":"jewelintory","version":1,"items":[$item,$item]}"""
        assertThrows(BackupException::class.java) {
            runBlocking { backup.restore(ByteArrayInputStream(content.toByteArray())) }
        }
        assertEquals(1, db.itemDao().getAll().size)
        assertEquals(0, photos.dir.listFiles()?.size ?: 0)
    }

    @Test
    fun `Fehler beim Lesen hinterlaesst keine Foto-Dateien`() = runBlocking {
        val bytes = ByteArrayOutputStream().also {
            Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 80, it)
        }
        val photo = android.util.Base64.encodeToString(bytes.toByteArray(), android.util.Base64.NO_WRAP)
        val items = """[{"id":1,"photo":"$photo"},{"id":2,"karat":99}]"""
        val content = """{"format":"jewelintory","version":1,"items":$items}"""
        assertThrows(BackupException::class.java) {
            runBlocking { backup.restore(ByteArrayInputStream(content.toByteArray())) }
        }
        assertEquals(0, photos.dir.listFiles()?.size ?: 0)
    }
}
