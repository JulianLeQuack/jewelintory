package com.jewelintory.app

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.jewelintory.app.data.Item
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Export und Wiederherstellung über die echten Systemdialog-Verträge (per Intent-Stub beantwortet). */
class BackupTest {
    @get:Rule
    val env = AppTestRule()
    private val compose get() = env.compose

    @Test
    fun exportDannBestandLoeschenDannWiederherstellenBringtArtikelUndFotoZurueck() {
        val jpeg = sharedFile("sicherung-foto.jpg").also { writeTestJpeg(it, 800, 600, 1) }
        val photo = app.photos.importFromUri(Uri.fromFile(jpeg))
        runBlocking {
            app.repository.save(
                Item(
                    name = "Mit Foto",
                    type = "Ring",
                    alloy = "Gold",
                    weightGrams = 0.5,
                    weightUnit = "ct",
                    photoFile = photo
                ),
                null
            )
            app.repository.save(Item(name = "Ohne Foto", stones = "Rubin", createdAt = 1), null)
        }
        val backup = sharedFile("sicherung.json").apply { delete() }
        stubExternalAction(Intent.ACTION_CREATE_DOCUMENT) { okWithData(Uri.fromFile(backup)) }
        stubExternalAction(Intent.ACTION_OPEN_DOCUMENT) { okWithData(Uri.fromFile(backup)) }

        env.launch()
        compose.waitUntilExists(hasText("2 Artikel", substring = true))
        compose.onNodeWithContentDescription("Sicherung").performClick()
        compose.onNodeWithText("Sicherung exportieren (.json)").performClick()
        compose.onNodeWithText("Exportieren").performClick()
        compose.waitUntilExists(hasText("2 Artikel exportiert"))
        assertTrue("Sicherungsdatei fehlt", backup.isFile)
        assertTrue(backup.readText().startsWith("{\"format\":\"jewelintory\",\"version\":1"))

        // Bestand leeren, dann aus der Datei wiederherstellen.
        runBlocking { app.repository.items.first().forEach { app.repository.delete(it) } }
        compose.waitUntilExists(hasText("Noch keine Artikel.", substring = true))
        compose.onNodeWithContentDescription("Sicherung").performClick()
        compose.onNodeWithText("Sicherung wiederherstellen").performClick()
        compose.waitUntilExists(hasText("Wiederherstellen"))
        compose.onNodeWithText("Wiederherstellen").performClick()
        compose.waitUntilExists(hasText("2 Artikel wiederhergestellt"))

        compose.onNodeWithText("Mit Foto").assertIsDisplayed()
        compose.onNodeWithText("Ohne Foto").assertIsDisplayed()
        val restored = runBlocking { app.repository.items.first() }.first { it.name == "Mit Foto" }
        assertEquals("ct", restored.weightUnit)
        assertEquals(0.5, restored.weightGrams!!, 1e-9)
        val file = app.photos.file(requireNotNull(restored.photoFile))
        assertNotNull("Foto nach Wiederherstellung nicht lesbar", BitmapFactory.decodeFile(file.path))
    }

    @Test
    fun ungueltigeSicherungMeldetFehlerUndLaesstBestandUnveraendert() {
        runBlocking { app.repository.save(Item(name = "Bleibt"), null) }
        val bad = sharedFile("kaputt.json").apply { writeText("{\"format\":\"etwas-anderes\"}") }
        stubExternalAction(Intent.ACTION_OPEN_DOCUMENT) { okWithData(Uri.fromFile(bad)) }

        env.launch()
        compose.waitUntilExists(hasText("Bleibt"))
        compose.onNodeWithContentDescription("Sicherung").performClick()
        compose.onNodeWithText("Sicherung wiederherstellen").performClick()
        compose.waitUntilExists(hasText("Die Datei ist keine lesbare Jewelintory-Sicherung."))
        compose.onNodeWithText("Bleibt").assertIsDisplayed()
        assertEquals(listOf("Bleibt"), runBlocking { app.repository.items.first() }.map { it.name })
    }
}
