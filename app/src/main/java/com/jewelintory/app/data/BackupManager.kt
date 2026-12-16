package com.jewelintory.app.data

import android.util.Base64
import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BackupException(message: String) : Exception(message)

/**
 * Sicherung als eine einzige .json-Datei. Die Fotos sind darin als Base64 eingebettet,
 * damit es genau eine Datei gibt, die sich überallhin kopieren lässt. Geschrieben und gelesen
 * wird als Datenstrom, Artikel für Artikel, damit auch große Bestände keinen Speicher sprengen.
 *
 * Aufbau: {"format":"jewelintory","version":1,"exportedAt":<ms>,"items":[{...,"photo":"<base64>"|null}]}
 */
class BackupManager(private val db: AppDatabase, private val photos: PhotoStore) {

    suspend fun export(out: OutputStream): Int = withContext(Dispatchers.IO) {
        val items = db.itemDao().getAll()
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
        items.size
    }

    private fun writeItem(w: JsonWriter, item: Item) {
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
        w.name("value").value(item.value)
        w.name("createdAt").value(item.createdAt)
        val photo = item.photoFile?.let { photos.file(it) }?.takeIf { it.isFile }
        w.name("photo").value(photo?.let { Base64.encodeToString(it.readBytes(), Base64.NO_WRAP) })
        w.endObject()
    }

    /**
     * Ersetzt den kompletten Bestand durch den Inhalt der Datei und gibt die Anzahl Artikel zurück.
     * Die Datei wird zuerst vollständig gelesen; bei einem Fehler bleibt der bisherige Bestand unverändert.
     */
    suspend fun restore(input: InputStream): Int = withContext(Dispatchers.IO) {
        val newPhotos = mutableListOf<String>()
        try {
            val items = parse(input, newPhotos)
            val oldPhotos = db.itemDao().getAll().mapNotNull { it.photoFile }
            db.itemDao().replaceAll(items)
            oldPhotos.forEach { photos.delete(it) }
            items.size
        } catch (e: Exception) {
            newPhotos.forEach { photos.delete(it) }
            throw if (e is BackupException || e is CancellationException) e else BackupException(INVALID_FILE)
        } catch (e: OutOfMemoryError) {
            newPhotos.forEach { photos.delete(it) }
            throw BackupException("Die Sicherung enthält ein zu großes Foto.")
        }
    }

    private fun parse(input: InputStream, newPhotos: MutableList<String>): List<Item> {
        val items = mutableListOf<Item>()
        var formatOk = false
        JsonReader(InputStreamReader(input, Charsets.UTF_8).buffered()).use { r ->
            r.beginObject()
            while (r.hasNext()) {
                when (r.nextName()) {
                    "format" -> formatOk = r.nextString() == FORMAT
                    "version" -> {
                        val version = r.nextInt()
                        if (version > VERSION) {
                            throw BackupException("Die Sicherung stammt aus einer neueren App-Version (v$version).")
                        }
                    }
                    "items" -> {
                        r.beginArray()
                        while (r.hasNext()) items += readItem(r, newPhotos)
                        r.endArray()
                    }
                    else -> r.skipValue()
                }
            }
            r.endObject()
        }
        if (!formatOk) throw BackupException(INVALID_FILE)
        // Doppelte IDs würden sich beim Einfügen gegenseitig ersetzen und Fotos verwaisen lassen.
        val ids = items.map { it.id }.filter { it != 0L }
        if (ids.size != ids.toSet().size) throw BackupException(INVALID_FILE)
        return items
    }

    private fun readItem(r: JsonReader, newPhotos: MutableList<String>): Item {
        var item = Item()
        r.beginObject()
        while (r.hasNext()) {
            when (r.nextName()) {
                "id" -> item = item.copy(id = r.nextLong())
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
                "value" -> item = item.copy(value = r.doubleOrNull())
                "createdAt" -> item = item.copy(createdAt = r.nextLong())
                "photo" -> r.stringOrNull()?.let { encoded ->
                    val name = UUID.randomUUID().toString() + ".jpg"
                    photos.file(name).writeBytes(Base64.decode(encoded, Base64.DEFAULT))
                    newPhotos += name
                    item = item.copy(photoFile = name)
                }
                else -> r.skipValue()
            }
        }
        r.endObject()
        return item
    }

    private fun JsonReader.stringOrNull(): String? =
        if (peek() == JsonToken.NULL) nextNull().let { null } else nextString()

    private fun JsonReader.doubleOrNull(): Double? = if (peek() == JsonToken.NULL) {
        nextNull().let { null }
    } else {
        nextDouble().also { require(it.isFinite() && it >= 0.0) }
    }

    private fun JsonReader.intOrNull(): Int? = if (peek() == JsonToken.NULL) nextNull().let { null } else nextInt()

    companion object {
        const val FORMAT = "jewelintory"
        const val VERSION = 1
        private const val INVALID_FILE = "Die Datei ist keine lesbare Jewelintory-Sicherung."
    }
}
