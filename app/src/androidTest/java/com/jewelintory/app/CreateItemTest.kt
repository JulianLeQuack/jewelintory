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
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent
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
        compose.fillRequired("Omas Perlenkette", typed = "Ket", type = "Kette")
        compose.choose(ALLOY_LABEL, "GG", "GG · Gelbgold")
        compose.fill("Karat (1 bis 24)", "18")
        compose.onNodeWithText("Feingehalt 750").assertExists()
        compose.fill("Gewicht (g)", "5,5")
        compose.fill("Länge (cm)", "42")
        compose.fill("Art der Steine", "Diamant")
        compose.fill("Herkunft (Ort, Person, Geschäft, Marke …)", "Wien")
        compose.fill("Wert (€)", "1200")
        compose.onNodeWithText("Speichern").performScrollTo().performClick()

        compose.waitUntilExists(hasText("Omas Perlenkette"))
        // Auf der Karte nur Name, Art, Herkunft und Wert.
        compose.onNodeWithText("Kette").assertIsDisplayed()
        compose.onNodeWithText("Wien").assertIsDisplayed()
        compose.onAllNodesWithText("GG", substring = true).assertCountEquals(0)
        compose.onAllNodesWithText("Diamant").assertCountEquals(0)
        compose.onNodeWithText(formatEuro(1200.0)).assertIsDisplayed()
        compose.onNodeWithText("1 Artikel · ${formatEuro(1200.0)}").assertIsDisplayed()

        compose.onNodeWithText("Omas Perlenkette").performClick()
        compose.waitUntilExists(hasText("Artikel bearbeiten"))
        compose.onNodeWithText(NAME_LABEL).assertTextContains("Omas Perlenkette")
        compose.onNodeWithText(TYPE_LABEL).assertTextContains("Kette")
        compose.onNodeWithText(ALLOY_LABEL).assertTextContains("GG · Gelbgold")
        compose.onNodeWithText("Länge (cm)").performScrollTo().assertTextContains("42")
        compose.onNodeWithText("Gewicht (g)").assertTextContains("5,5")
        compose.onNodeWithText("Wert (€)").performScrollTo().assertTextContains("1.200")
    }

    @Test
    fun gewichtInKaratWirdAlsCtGespeichertUndAngezeigt() {
        env.launch()
        compose.onNodeWithContentDescription("Neuer Artikel").performClick()
        compose.fillRequired("Solitär", typed = "Edel", type = "Edelstein (lose)")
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
        compose.fillRequired("Feingold", typed = "Barr", type = "Barren")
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
        // Name, Art, Legierung, Karat, Gewicht, sechs Maße (noch keine Art gewählt), Steine, Herkunft, Wert.
        assertEquals("Anzahl Eingabefelder", 14, heights.size)
        assertEquals("Höhen der Eingabefelder: $heights", 1, heights.distinct().size)
    }

    @Test
    fun nameUndArtSindPflichtfelder() {
        env.launch()
        compose.onNodeWithContentDescription("Neuer Artikel").performClick()
        compose.onNodeWithText("Speichern").performScrollTo().performClick()
        compose.onNodeWithText("Bitte einen Namen eingeben").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Bitte eine Art wählen").performScrollTo().assertIsDisplayed()
        assertTrue(runBlocking { app.repository.items.first() }.isEmpty())
    }

    @Test
    fun artSucheSchlaegtVorUndAndereZeigtEigenenTextAufDerKarte() {
        env.launch()
        compose.onNodeWithContentDescription("Neuer Artikel").performClick()
        compose.fill(NAME_LABEL, "Kamee")
        compose.fill(TYPE_LABEL, "Oh")
        compose.onNode(hasText("Ohrring") and hasAnyAncestor(isPopup())).assertExists()
        compose.onNode(hasText("Ohrschmuck") and hasAnyAncestor(isPopup())).assertExists()
        compose.onAllNodes(hasText("Kette") and hasAnyAncestor(isPopup())).assertCountEquals(0)
        compose.pickFromMenu("Andere")
        compose.fill("Eigene Art *", "Kameen-Anstecker")
        compose.onNodeWithText("Speichern").performScrollTo().performClick()

        compose.waitUntilExists(hasText("1 Artikel", substring = true))
        compose.onNodeWithText("Kameen-Anstecker").assertIsDisplayed()
        assertEquals("Kameen-Anstecker", runBlocking { app.repository.items.first() }.single().type)

        // Beim Bearbeiten steht wieder "Andere" mit dem eigenen Text.
        compose.onNodeWithText("Kamee").performClick()
        compose.waitUntilExists(hasText("Artikel bearbeiten"))
        compose.onNodeWithText(TYPE_LABEL).assertTextContains("Andere")
        compose.onNodeWithText("Eigene Art *").assertTextContains("Kameen-Anstecker")
    }

    @Test
    fun zahlenfelderZeigenTausenderpunkteUndEinheitSchonBeimTippen() {
        env.launch()
        compose.onNodeWithContentDescription("Neuer Artikel").performClick()
        compose.fillRequired("Erbstück")
        compose.fill("Wert (€)", "1234567,5")
        compose.onNodeWithText("Wert (€)").assertTextContains("1.234.567,5")
        compose.onNodeWithText("Wert (€)").assertTextContains("€")
        // Punkt wird zum Komma, Buchstaben fallen weg.
        compose.fill("Gewicht (g)", "12.5x")
        compose.onNodeWithText("Gewicht (g)").assertTextContains("12,5")
        compose.onNodeWithText("Gewicht (g)").assertTextContains("g")
        compose.fill("Durchmesser (mm)", "17,25")
        compose.onNodeWithText("Durchmesser (mm)").assertTextContains("mm")
        compose.onNodeWithText("Speichern").performScrollTo().performClick()

        compose.waitUntilExists(hasText("1 Artikel", substring = true))
        val item = runBlocking { app.repository.items.first() }.single()
        assertEquals(1234567.5, item.value!!, 0.0)
        assertEquals(12.5, item.weightGrams!!, 0.0)
        assertEquals(17.25, item.diameterMm!!, 0.0)
    }

    @Test
    fun formularZeigtMasseJeNachArt() {
        env.launch()
        compose.onNodeWithContentDescription("Neuer Artikel").performClick()
        compose.fillRequired("Ehering", typed = "Ring", type = "Ring")
        listOf("Ringgröße (EU)", "Durchmesser (mm)", "Höhe (mm)", "Dicke (mm)").forEach {
            compose.onNodeWithText(it).performScrollTo().assertIsDisplayed()
        }
        compose.onAllNodesWithText("Länge (cm)").assertCountEquals(0)
        compose.onAllNodesWithText("Breite (mm)").assertCountEquals(0)
        compose.fill("Ringgröße (EU)", "54")
        compose.fill("Durchmesser (mm)", "17,2")

        // Wechsel zu Armreif: Ringgröße bleibt sichtbar, weil sie ausgefüllt ist.
        compose.onNodeWithText(TYPE_LABEL).performScrollTo().performTextClearance()
        compose.choose(TYPE_LABEL, "Armr", "Armreif")
        compose.onNodeWithText("Ringgröße (EU)").performScrollTo().assertIsDisplayed()
        compose.onAllNodesWithText("Länge (cm)").assertCountEquals(0)
        compose.onNodeWithText("Speichern").performScrollTo().performClick()

        compose.waitUntilExists(hasText("1 Artikel", substring = true))
        val item = runBlocking { app.repository.items.first() }.single()
        assertEquals("Armreif", item.type)
        assertEquals(54.0, item.ringSize!!, 0.0)
        assertEquals(17.2, item.diameterMm!!, 0.0)
    }

    @Test
    fun ungueltigeZahlUndKaratAusserhalbMarkierenFeldUndSpeichernNicht() {
        env.launch()
        compose.onNodeWithContentDescription("Neuer Artikel").performClick()
        compose.fillRequired("Ring")
        compose.fill("Karat (1 bis 24)", "25")
        compose.fill("Gewicht (g)", ",")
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
        compose.fillRequired("Mit Foto")
        compose.onNodeWithText("📷  Foto hinzufügen").performScrollTo().performClick()
        compose.onNodeWithText("Galerie").performClick()
        compose.waitUntilExists(hasContentDescription("Foto des Artikels"))
        compose.onNodeWithText("Speichern").performScrollTo().performClick()

        val item = awaitSingleItem(compose)
        assertPhotoIsUprightAndScaled(item)
    }

    @Test
    fun fotoVonKameraWirdVerkleinertGedrehtUndGespeichert() {
        // Die eigene Kamera-Ansicht (Rückkamera) ist eine interne Activity, daher ohne isInternal()-Filter stubben.
        Intents.intending(hasComponent(CaptureActivity::class.java.name)).respondWithFunction { intent ->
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
        compose.fillRequired("Mit Foto")
        compose.onNodeWithText("📷  Foto hinzufügen").performScrollTo().performClick()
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
        compose.fillRequired("Mit Foto")
        compose.onNodeWithText("📷  Foto hinzufügen").performScrollTo().performClick()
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
