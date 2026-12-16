package com.jewelintory.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.UUID

/**
 * Fotos liegen verkleinert (lange Kante höchstens [MAX_EDGE] px, JPEG) im App-Verzeichnis.
 * Die Datenbank speichert nur den Dateinamen.
 */
/** Ein Foto konnte nicht übernommen werden; [message] nennt den Grund (für Anzeige und Log). */
class PhotoImportException(message: String, cause: Throwable? = null) : Exception(message, cause)

private const val TAG = "PhotoStore"

class PhotoStore(private val context: Context) {
    val dir: File = File(context.filesDir, "photos").apply { mkdirs() }
    private val captureDir: File = File(context.cacheDir, "capture").apply { mkdirs() }

    fun file(name: String): File = File(dir, name)

    fun newCaptureFile(): File = File.createTempFile("capture_", ".jpg", captureDir)

    /** Kamera-Datei zu einem Namen aus [newCaptureFile], z. B. nach Neuaufbau der App. */
    fun captureFile(name: String): File = File(captureDir, File(name).name)

    fun delete(name: String?) {
        if (name != null) file(name).delete()
    }

    fun clearAll() {
        dir.listFiles()?.forEach { it.delete() }
    }

    /**
     * Liest ein Bild, verkleinert und dreht es korrekt, speichert es und gibt den neuen Dateinamen zurück.
     * Wirft [PhotoImportException] mit der Ursache, wenn das Bild nicht übernommen werden kann.
     */
    fun importFromUri(uri: Uri): String {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openOrThrow(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw PhotoImportException("Bildformat nicht lesbar (${bounds.outMimeType ?: "unbekannt"})")
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight)
        }
        val decoded = try {
            openOrThrow(uri).use { BitmapFactory.decodeStream(it, null, options) }
        } catch (e: OutOfMemoryError) {
            throw PhotoImportException("Bild zu groß für den Arbeitsspeicher", e)
        } ?: throw PhotoImportException("Bild konnte nicht dekodiert werden (${bounds.outMimeType})")
        // Die Ausrichtung ist nur Zugabe: Ein defekter EXIF-Block darf das Foto nicht verhindern.
        val orientation = try {
            openOrThrow(uri).use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }
        } catch (e: IOException) {
            Log.w(TAG, "EXIF nicht lesbar, Foto wird ungedreht übernommen", e)
            ExifInterface.ORIENTATION_NORMAL
        }
        val upright = try {
            rotate(decoded, orientation)
        } catch (e: OutOfMemoryError) {
            throw PhotoImportException("Bild zu groß für den Arbeitsspeicher", e)
        }
        val name = UUID.randomUUID().toString() + ".jpg"
        try {
            file(name).outputStream().use { upright.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
        } catch (e: IOException) {
            file(name).delete()
            throw PhotoImportException("Foto konnte nicht gespeichert werden", e)
        }
        if (upright !== decoded) upright.recycle()
        decoded.recycle()
        return name
    }

    private fun openOrThrow(uri: Uri): InputStream =
        context.contentResolver.openInputStream(uri) ?: throw PhotoImportException("Bildquelle nicht lesbar ($uri)")

    private fun rotate(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return scaleDown(bitmap)
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return scaleDown(Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true))
    }

    private fun scaleDown(bitmap: Bitmap): Bitmap {
        val longEdge = maxOf(bitmap.width, bitmap.height)
        if (longEdge <= MAX_EDGE) return bitmap
        val factor = MAX_EDGE.toFloat() / longEdge
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * factor).toInt().coerceAtLeast(1),
            (bitmap.height * factor).toInt().coerceAtLeast(1),
            true
        )
    }

    private fun sampleSize(width: Int, height: Int): Int {
        var sample = 1
        while (maxOf(width, height) / (sample * 2) >= MAX_EDGE) sample *= 2
        return sample
    }

    companion object {
        const val MAX_EDGE = 1280
        const val JPEG_QUALITY = 80
    }
}
