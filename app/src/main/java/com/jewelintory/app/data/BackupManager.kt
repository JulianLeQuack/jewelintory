package com.jewelintory.app.data

import android.graphics.BitmapFactory
import android.util.Base64
import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

open class BackupException(message: String) : Exception(message)

class BackupPhotoException(message: String) : BackupException(message)

/**
 * Sicherung als eine einzige .json-Datei. Die Fotos sind darin als Base64 eingebettet,
 * damit es genau eine Datei gibt, die sich überallhin kopieren lässt. Geschrieben und gelesen
 * wird als Datenstrom, Artikel für Artikel, damit auch große Bestände keinen Speicher sprengen.
 *
 * Aufbau: {"format":"jewelintory","version":1,"exportedAt":<ms>,"items":[{...,"photo":"<base64>"|null}]}
 */
class BackupManager(private val db: AppDatabase, private val photos: PhotoStore) {

    suspend fun export(out: OutputStream, password: String? = null): Int = photos.exclusive {
        withContext(Dispatchers.IO) {
            write(password?.let { ProtectedBackup.encrypt(out, it) } ?: out)
        }
    }

    private suspend fun write(out: OutputStream): Int {
        val items = db.itemDao().getAll()
        if (items.size > 100_000) throw BackupException("Zu viele Artikel für diese Sicherung.")
        JsonWriter(OutputStreamWriter(out, Charsets.UTF_8).buffered()).use { w ->
            w.beginObject()
            w.name("format").value(FORMAT)
            w.name("version").value(VERSION.toLong())
            w.name("exportedAt").value(System.currentTimeMillis())
            w.name("items").beginArray()
            for (item in items) writeItem(w, item)
            w.endArray()
            w.endObject()
        }
        return items.size
    }

    private fun writeItem(w: JsonWriter, item: Item) {
        if (listOf(item.name, item.type, item.alloy, item.origin, item.stones).any { it.length > 65536 }) {
            throw BackupException("Textfeld zu lang für die Sicherung.")
        }
        w.beginObject()
        w.name("id").value(item.id)
        w.name("name").value(item.name)
        w.name("type").value(item.type)
        w.name("alloy").value(item.alloy)
        w.name("weightGrams").value(item.weightGrams)
        w.name("weightUnit").value(item.weightUnit)
        w.name("chainLengthCm").value(item.chainLengthCm)
        w.name("widthMm").value(item.widthMm)
        w.name("heightMm").value(item.heightMm)
        w.name("thicknessMm").value(item.thicknessMm)
        w.name("diameterMm").value(item.diameterMm)
        w.name("ringSize").value(item.ringSize)
        w.name("stones").value(item.stones)
        w.name("karat").value(item.karat)
        w.name("origin").value(item.origin)
        w.name("value").value(item.valueCents?.let { java.math.BigDecimal.valueOf(it, 2) })
        w.name("createdAt").value(item.createdAt)
        w.name("photo").value(item.photoFile?.let { encodePhoto(item, it) })
        w.endObject()
    }

    private fun encodePhoto(item: Item, name: String): String {
        val label = item.name.ifBlank { item.type }.ifBlank { "Artikel ohne Name" }
        fun fail(reason: String): Nothing =
            throw BackupPhotoException("Sicherung abgebrochen. $label (#${item.id}): $reason")

        val file = photos.file(name)
        try {
            if (!file.isFile) fail("Foto fehlt.")
            if (file.length() > MAX_BYTES) fail("Foto größer als 4 MiB.")
            val bytes = file.readBytes()
            try {
                checkPhoto(bytes)
            } catch (e: BackupException) {
                fail(e.message.orEmpty())
            }
            return Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: IOException) {
            fail("Foto nicht lesbar.")
        } catch (_: SecurityException) {
            fail("Kein Zugriff auf das Foto.")
        }
    }

    /**
     * Ersetzt den kompletten Bestand durch den Inhalt der Datei und gibt die Anzahl Artikel zurück.
     * Die Datei wird zuerst vollständig gelesen; bei einem Fehler bleibt der bisherige Bestand unverändert.
     */
    suspend fun restore(
        input: InputStream,
        password: String? = null,
        confirm: suspend (Int) -> Boolean = { true }
    ): Int = photos.exclusive {
        withContext(Dispatchers.IO) {
            val newPhotos = mutableListOf<String>()
            var committed = false
            try {
                val source = password?.let { ProtectedBackup.decrypt(input, it) } ?: input
                val items = parse(source, newPhotos)
                if (!confirm(items.size)) return@withContext -1
                val oldPhotos = db.itemDao().getAll().mapNotNull { it.photoFile }
                withContext(NonCancellable) {
                    db.itemDao().replaceAll(items)
                    committed = true
                    oldPhotos.forEach { photos.delete(it) }
                }
                items.size
            } catch (e: Exception) {
                if (e is BackupException || e is CancellationException) throw e
                throw BackupException(if (password == null) INVALID_FILE else "Passwort oder Datei ungültig.")
            } finally {
                if (!committed) newPhotos.forEach { photos.delete(it) }
            }
        }
    }

    private fun checkPhoto(bytes: ByteArray) {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        if (options.outWidth !in 1..PhotoStore.MAX_EDGE || options.outHeight !in 1..PhotoStore.MAX_EDGE) {
            throw BackupException("Ungültiges oder zu großes Foto.")
        }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: throw BackupException("Foto nicht lesbar.")
        bitmap.recycle()
    }

    private fun parse(input: InputStream, newPhotos: MutableList<String>): List<Item> {
        val items = mutableListOf<Item>()
        val keys = mutableSetOf<String>()
        JsonReader(LimitedReader(InputStreamReader(input, Charsets.UTF_8.newDecoder()))).use { r ->
            r.beginObject()
            while (r.hasNext()) {
                val key = r.nextName()
                require(keys.add(key))
                when (key) {
                    "format" -> require(r.nextString() == FORMAT)
                    "version" -> {
                        val version = r.nextInt()
                        require(version > 0)
                        if (version > VERSION) {
                            throw BackupException("Die Sicherung stammt aus einer neueren App-Version (v$version).")
                        }
                    }
                    "items" -> {
                        r.beginArray()
                        while (r.hasNext()) {
                            require(items.size < 100_000)
                            items += readItem(r, newPhotos)
                        }
                        r.endArray()
                    }
                    else -> r.skipValue()
                }
            }
            r.endObject()
            require(r.peek() == JsonToken.END_DOCUMENT)
        }
        if (!keys.containsAll(listOf("format", "version", "items"))) throw BackupException(INVALID_FILE)
        // Doppelte IDs würden sich beim Einfügen gegenseitig ersetzen und Fotos verwaisen lassen.
        val ids = items.map { it.id }
        if (ids.size != ids.toSet().size) throw BackupException(INVALID_FILE)
        return items
    }

    private fun readItem(r: JsonReader, newPhotos: MutableList<String>): Item {
        var item = Item()
        val keys = mutableSetOf<String>()
        r.beginObject()
        while (r.hasNext()) {
            val key = r.nextName()
            require(keys.add(key))
            when (key) {
                "id" -> item = item.copy(id = r.nextLong().also { require(it > 0) })
                "name" -> item = item.copy(name = r.stringOrNull().orEmpty())
                "type" -> item = item.copy(type = r.stringOrNull().orEmpty())
                "alloy" -> item = item.copy(alloy = r.stringOrNull().orEmpty())
                "weightGrams" -> item = item.copy(weightGrams = r.doubleOrNull())
                "weightUnit" -> item = item.copy(
                    weightUnit = (r.stringOrNull() ?: WEIGHT_UNIT_G).also { require(it in WEIGHT_UNITS) }
                )
                "chainLengthCm" -> item = item.copy(chainLengthCm = r.doubleOrNull())
                "widthMm" -> item = item.copy(widthMm = r.doubleOrNull())
                "heightMm" -> item = item.copy(heightMm = r.doubleOrNull())
                "thicknessMm" -> item = item.copy(thicknessMm = r.doubleOrNull())
                "diameterMm" -> item = item.copy(diameterMm = r.doubleOrNull())
                "ringSize" -> item = item.copy(ringSize = r.doubleOrNull())
                "stones" -> item = item.copy(stones = r.stringOrNull().orEmpty())
                "karat" -> item = item.copy(karat = r.intOrNull()?.also { require(it in 1..MAX_KARAT) })
                "origin" -> item = item.copy(origin = r.stringOrNull().orEmpty())
                "value" -> item = item.copy(
                    valueCents = r.stringOrNull()?.let {
                        val amount = it.toBigDecimal()
                        require(amount.signum() >= 0 && amount.scale() in -20..1000)
                        amount.movePointRight(2).setScale(0, java.math.RoundingMode.HALF_UP).longValueExact()
                    }
                )
                "createdAt" -> item = item.copy(createdAt = r.nextLong())
                "photo" -> r.stringOrNull(6_000_000)?.let { encoded ->
                    val name = UUID.randomUUID().toString() + ".jpg"
                    val bytes = Base64.decode(encoded, Base64.DEFAULT)
                    require(bytes.size <= MAX_BYTES)
                    checkPhoto(bytes)
                    newPhotos += name
                    photos.file(name).writeBytes(bytes)
                    item = item.copy(photoFile = name)
                }
                else -> r.skipValue()
            }
        }
        r.endObject()
        require("id" in keys)
        return item
    }

    private fun JsonReader.stringOrNull(limit: Int = 65536): String? =
        if (peek() == JsonToken.NULL) nextNull().let { null } else nextString().also { require(it.length <= limit) }

    private fun JsonReader.doubleOrNull(): Double? = if (peek() == JsonToken.NULL) {
        nextNull().let { null }
    } else {
        nextDouble().also { require(it.isFinite() && it >= 0.0) }
    }

    private fun JsonReader.intOrNull(): Int? = if (peek() == JsonToken.NULL) nextNull().let { null } else nextInt()

    companion object {
        private const val MAX_BYTES = 4L * 1024 * 1024
        const val FORMAT = "jewelintory"
        const val VERSION = 1
        private const val INVALID_FILE = "Die Datei ist keine lesbare Jewelintory-Sicherung."
    }
}
