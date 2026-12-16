package com.jewelintory.app

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.provider.MediaStore
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import com.jewelintory.app.data.Item
import com.jewelintory.app.util.formatEuro
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.hamcrest.Matchers.anyOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Kernflüsse "Artikel anlegen" und "Foto hinzufügen" auf echter Android-Laufzeit. */
class CreateItemTest {
    @get:Rule
    val env = AppTestRule()
    private val compose get() = env.compose

    @Test
    fun alleFelderSpeichernUndInListeUndFormularWiederfinden() {
        env.launch()
        compose.onNodeWithContentDescription("Neuer Artikel").performClick()
        compose.fill("Name (z. B. Omas Perlenkette)", "Omas Perlenkette")
        compose.fill("Art (z. B. Kette, Ring, Ohrringe)", "Kette")
        compose.fill("Legierung (z. B. Gold, Silber, Platin)", "Gold")
        compose.fill("Karat (1 bis 24)", "18")
        compose.fill("Gewicht (g)", "5,5")
        compose.fill("Kettenlänge (cm)", "42")
        compose.fill("Art der Steine", "Diamant")
        compose.fill("Herkunft (Ort, Person, Geschäft, Marke …)", "Wien")
        compose.fill("Wert (€)", "1200")
        compose.onNodeWithText("Speichern").performScrollTo().performClick()

        compose.waitUntilExists(hasText("Omas Perlenkette"))
        // Auf der Karte nur Name, Art, Herkunft und Wert.
        compose.onNodeWithText("Kette").assertIsDisplayed()
        compose.onNodeWithText("Wien").assertIsDisplayed()
        compose.onAllNodesWithText("Gold").assertCountEquals(0)
        compose.onAllNodesWithText("Diamant").assertCountEquals(0)
        compose.onNodeWithText(formatEuro(1200.0)).assertIsDisplayed()
        compose.onNodeWithText("1 Artikel · ${formatEuro(1200.0)}").assertIsDisplayed()

        compose.onNodeWithText("Omas Perlenkette").performClick()
        compose.waitUntilExists(hasText("Artikel bearbeiten"))
        compose.onNodeWithText("Name (z. B. Omas Perlenkette)").assertTextContains("Omas Perlenkette")
        compose.onNodeWithText("Gewicht (g)").assertTextContains("5,5")
        compose.onNodeWithText("Wert (€)").performScrollTo().assertTextContains("1200")
    }

    @Test
    fun gewichtInKaratWirdAlsCtGespeichertUndAngezeigt() {
        env.launch()
        compose.onNodeWithContentDescription("Neuer Artikel").performClick()
        compose.fill("Name (z. B. Omas Perlenkette)", "Solitär")
        compose.onNodeWithText("Karat (ct)").performScrollTo().performClick()
        compose.fill("Gewicht (ct)", "2,5")
        compose.onNodeWithText("Speichern").performScrollTo().performClick()

        compose.waitUntilExists(hasText("Solitär"))
        val item = runBlocking { app.repository.items.first().single() }
        assertEquals("ct", item.weightUnit)
        assertEquals(0.5, item.weightGrams!!, 1e-9)

        compose.onNodeWithText("Solitär").performClick()
        compose.waitUntilExists(hasText("Artikel bearbeiten"))
        compose.onNodeWithText("Gewicht (ct)").assertTextContains("2,5")
    }

    // Meldung "0,005 g wird als 0 g angezeigt": Vor v1.0.6 rundete die Anzeige auf zwei Nachkommastellen.
    // Gewicht steht nicht mehr auf der Karte; geprüft werden Speicherung, Formular und Suche.
    @Test
    fun kleinesGewicht0005gWirdNichtAls0gAngezeigt() {
        env.launch()
        compose.onNodeWithContentDescription("Neuer Artikel").performClick()
        compose.fill("Name (z. B. Omas Perlenkette)", "Feingold")
        compose.fill("Gewicht (g)", "0,005")
        compose.onNodeWithText("Speichern").performScrollTo().performClick()

        compose.waitUntilExists(hasText("Feingold"))
        val item = runBlocking { app.repository.items.first().single() }
        assertEquals(0.005, item.weightGrams!!, 0.0)
        compose.onNodeWithText("In allen Feldern suchen").performTextInput("0,005")
        compose.waitUntilExists(hasText("1 von 1 Artikeln", substring = true))

        compose.onNodeWithText("Feingold").performClick()
        compose.waitUntilExists(hasText("Artikel bearbeiten"))
        compose.onNodeWithText("Gewicht (g)").assertTextContains("0,005")
    }

    @Test
    fun alleEingabefelderSindGleichHoch() {
        env.launch()
        compose.onNodeWithContentDescription("Neuer Artikel").performClick()
        compose.fill(
            "Herkunft (Ort, Person, Geschäft, Marke …)",
            "Juwelier Meier, Kärntner Straße 12, 1010 Wien, Hochzeit 1998"
        )
        val heights = compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().map { it.size.height }
        assertEquals("Anzahl Eingabefelder", 9, heights.size)
        assertEquals("Höhen der Eingabefelder: $heights", 1, heights.distinct().size)
    }

    @Test
    fun leererArtikelWirdNichtGespeichert() {
        env.launch()
        compose.onNodeWithContentDescription("Neuer Artikel").performClick()
        compose.onNodeWithText("Speichern").performScrollTo().performClick()
        compose.onNodeWithText("Bitte mindestens ein Feld ausfüllen oder ein Foto hinzufügen.").assertIsDisplayed()
        assertTrue(runBlocking { app.repository.items.first() }.isEmpty())
    }

    @Test
    fun ungueltigeZahlUndKaratAusserhalbMarkierenFeldUndSpeichernNicht() {
        env.launch()
        compose.onNodeWithContentDescription("Neuer Artikel").performClick()
        compose.fill("Name (z. B. Omas Perlenkette)", "Ring")
        compose.fill("Karat (1 bis 24)", "25")
        compose.fill("Gewicht (g)", "abc")
        compose.onNodeWithText("Speichern").performScrollTo().performClick()
        compose.onAllNodesWithText("Ungültige Eingabe", useUnmergedTree = true).assertCountEquals(2)
        assertTrue(runBlocking { app.repository.items.first() }.isEmpty())
    }

    @Test
    fun fotoAusGalerieWirdVerkleinertGedrehtUndGespeichert() {
        val source = sharedFile("galerie.jpg").also { writeTestJpeg(it) }
        stubExternal(
            anyOf(
                hasAction(MediaStore.ACTION_PICK_IMAGES),
                hasAction(Intent.ACTION_OPEN_DOCUMENT),
                hasAction(Intent.ACTION_GET_CONTENT)
            )
        ) { okWithData(contentUri(source)) }

        env.launch()
        compose.onNodeWithContentDescription("Neuer Artikel").performClick()
        compose.onNodeWithText("📷  Foto hinzufügen").performClick()
        compose.onNodeWithText("Galerie").performClick()
        compose.waitUntilExists(hasContentDescription("Foto des Artikels"))
        compose.onNodeWithText("Speichern").performScrollTo().performClick()

        val item = awaitSingleItem(compose)
        assertPhotoIsUprightAndScaled(item)
    }

    @Test
    fun fotoVonKameraWirdVerkleinertGedrehtUndGespeichert() {
        stubExternalAction(MediaStore.ACTION_IMAGE_CAPTURE) { intent ->
            val target = outputUri(intent)
            val source = sharedFile("kamera-quelle.jpg").also { writeTestJpeg(it) }
            val context = ApplicationProvider.getApplicationContext<Context>()
            context.contentResolver.openOutputStream(target)!!.use { out ->
                source.inputStream().use { it.copyTo(out) }
            }
            Instrumentation.ActivityResult(Activity.RESULT_OK, null)
        }

        env.launch()
        compose.onNodeWithContentDescription("Neuer Artikel").performClick()
        compose.onNodeWithText("📷  Foto hinzufügen").performClick()
        compose.onNodeWithText("Kamera").performClick()
        compose.waitUntilExists(hasContentDescription("Foto des Artikels"))
        compose.onNodeWithText("Speichern").performScrollTo().performClick()

        assertPhotoIsUprightAndScaled(awaitSingleItem(compose))
    }

    @Test
    fun defektesFotoZeigtFehlerhinweisUndSpeichertKeinFoto() {
        val broken = sharedFile("kaputt.jpg").apply { writeText("das ist kein Bild") }
        stubExternal(
            anyOf(
                hasAction(MediaStore.ACTION_PICK_IMAGES),
                hasAction(Intent.ACTION_OPEN_DOCUMENT),
                hasAction(Intent.ACTION_GET_CONTENT)
            )
        ) { okWithData(contentUri(broken)) }

        env.launch()
        compose.onNodeWithContentDescription("Neuer Artikel").performClick()
        compose.onNodeWithText("📷  Foto hinzufügen").performClick()
        compose.onNodeWithText("Galerie").performClick()
        compose.waitUntilExists(hasText("Das Foto konnte nicht geladen werden.", substring = true))
        compose.onNodeWithText("Bildformat nicht lesbar", substring = true).assertIsDisplayed()
    }

    private fun assertPhotoIsUprightAndScaled(item: Item) {
        val name = requireNotNull(item.photoFile) { "Artikel hat kein Foto" }
        val file = app.photos.file(name)
        assertTrue("Foto-Datei fehlt", file.isFile)
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, options)
        // 3000 x 2000 mit EXIF-Drehung 90° -> hochkant, lange Kante genau 1280 px.
        assertEquals(1280, options.outHeight)
        assertTrue(
            "Foto nicht hochkant: ${options.outWidth}x${options.outHeight}",
            options.outWidth < options.outHeight
        )
        val bitmap = BitmapFactory.decodeFile(file.path)
        assertNotNull("Foto lässt sich nicht dekodieren", bitmap)
        bitmap.recycle()
    }

    private fun awaitSingleItem(compose: ComposeTestRule): Item {
        compose.waitUntil(20_000) { runBlocking { app.repository.items.first() }.size == 1 }
        return runBlocking { app.repository.items.first() }.single()
    }
}
