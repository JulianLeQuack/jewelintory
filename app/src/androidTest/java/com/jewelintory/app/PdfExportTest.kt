package com.jewelintory.app

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.jewelintory.app.data.Item
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** PDF-Export auf echter Android-Laufzeit: PdfDocument und PdfRenderer täuscht Robolectric nur vor. */
class PdfExportTest {
    @get:Rule
    val env = AppTestRule()
    private val compose get() = env.compose

    private fun pageCount(file: File): Int =
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { it.pageCount }
        }

    private fun photo(name: String): String {
        val jpeg = sharedFile(name).also { writeTestJpeg(it, 900, 600, 1) }
        return app.photos.importFromUri(Uri.fromFile(jpeg))
    }

    @Test
    fun pdfAusDemMenueEnthaeltAlleArtikelAufEinerSeite() {
        runBlocking {
            app.repository.save(
                Item(
                    name = "Ehering",
                    type = "Ring",
                    alloy = "GG",
                    ringSize = 54.0,
                    valueCents = 90000L,
                    photoFile = photo("pdf.jpg")
                ),
                null
            )
            app.repository.save(Item(name = "Omas Kette", type = "Kette", chainLengthCm = 45.0, createdAt = 1), null)
        }
        val target = sharedFile("liste.pdf").apply { delete() }
        stubExternalAction(Intent.ACTION_CREATE_DOCUMENT) { okWithData(Uri.fromFile(target)) }

        env.launch()
        compose.waitUntilExists(hasText("2 Artikel", substring = true))
        compose.onNodeWithContentDescription("Sicherung").performClick()
        compose.onNodeWithText("Liste als PDF exportieren (.pdf)").performClick()
        compose.onNodeWithText("Exportieren").performClick()
        compose.waitUntilExists(hasText("2 Artikel als PDF exportiert (1 Seite)"))

        assertTrue("PDF fehlt", target.isFile)
        assertEquals("%PDF", target.readBytes().copyOfRange(0, 4).decodeToString())
        assertEquals(1, pageCount(target))
    }

    @Test
    fun langerEintragErhaeltFolgeseiten() {
        val target = sharedFile("lang.pdf")
        val item = Item(name = "Ring", stones = "Diamant ".repeat(2000))
        val result = target.outputStream().use { app.pdf.write(listOf(item), it) }
        assertEquals(1, result.items)
        assertTrue(result.pages > 1)
        assertEquals(result.pages, pageCount(target))
    }

    @Test
    fun vieleArtikelWerdenAufMehrereSeitenVerteilt() {
        val shared = photo("pdf-viele.jpg")
        val items = List(30) { i ->
            Item(
                id = i + 1L,
                name = "Artikel $i mit einem recht langen Namen, der im PDF umgebrochen werden muss",
                type = "Armreif",
                alloy = "AG",
                diameterMm = 60.0 + i,
                heightMm = 5.0,
                thicknessMm = 2.0,
                origin = "Juwelier Meier, Kärntner Straße 12, 1010 Wien",
                valueCents = 100000L * i,
                photoFile = if (i % 3 == 0) shared else null
            )
        }
        val target = sharedFile("viele.pdf").apply { delete() }
        val result = target.outputStream().use { app.pdf.write(items, it) }

        assertEquals(30, result.items)
        assertTrue("Erwartet mehrere Seiten, war ${result.pages}", result.pages > 1)
        assertEquals(result.pages, pageCount(target))

        // Die erste Seite ist nicht leer: Gerendert enthält sie dunkle Pixel (Text) und farbige (Foto).
        ParcelFileDescriptor.open(target, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer ->
                renderer.openPage(0).use { page ->
                    val bitmap = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    val pixels = IntArray(bitmap.width * bitmap.height)
                    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
                    bitmap.recycle()
                    assertTrue("Seite ist leer", pixels.count { Color.red(it) < 100 } > 500)
                    assertTrue("Foto fehlt", pixels.count { Color.green(it) > Color.red(it) + 30 } > 500)
                }
            }
        }
    }
}
