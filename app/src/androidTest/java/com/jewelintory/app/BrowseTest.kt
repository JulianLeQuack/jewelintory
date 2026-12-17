package com.jewelintory.app

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.jewelintory.app.data.Item
import com.jewelintory.app.util.formatEuro
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Liste, Suche und Filter gegen die echte Room-Datenbank. */
class BrowseTest {
    @get:Rule
    val env = AppTestRule()
    private val compose get() = env.compose

    @Before
    fun seed() = runBlocking {
        app.repository.save(
            Item(
                name = "Omas Kette",
                type = "Kette",
                alloy = "Gold",
                karat = 18,
                weightGrams = 5.5,
                valueCents = 120000L,
                createdAt = 1
            ),
            null
        )
        app.repository.save(
            Item(
                name = "Silberring",
                type = "Ring",
                alloy = "Silber",
                weightGrams = 3.0,
                origin = "Markt",
                createdAt = 2
            ),
            null
        )
        app.repository.save(Item(alloy = "Platin", createdAt = 3), null)
    }

    @Test
    fun wiederholterStartZeigtDenGespeichertenBestand() {
        repeat(5) {
            env.launch()
            compose.waitUntilExists(hasText("3 Artikel", substring = true))
            compose.onNodeWithText("Omas Kette").assertIsDisplayed()
        }
    }

    @Test
    fun karteZeigtNurNameArtHerkunftUndWert() {
        env.launch()
        compose.waitUntilExists(hasText("3 Artikel", substring = true))
        compose.onNodeWithText("Omas Kette").assertIsDisplayed()
        compose.onNodeWithText("Kette").assertIsDisplayed()
        compose.onNodeWithText(formatEuro(1200.0)).assertIsDisplayed()
        compose.onNodeWithText("Silberring").assertIsDisplayed()
        compose.onNodeWithText("Ring").assertIsDisplayed()
        compose.onNodeWithText("Markt").assertIsDisplayed()
        compose.onNodeWithText("Artikel ohne Name").assertIsDisplayed()
        // Legierung, Karat und Gewicht stehen nicht mehr auf der Karte.
        listOf("Gold", "Silber", "Platin").forEach { compose.onAllNodesWithText(it).assertCountEquals(0) }
        listOf("Karat", " g").forEach { compose.onAllNodesWithText(it, substring = true).assertCountEquals(0) }
    }

    @Test
    fun obenRechtsSicherungUndPlusSindGleichGross() {
        env.launch()
        compose.waitUntilExists(hasText("3 Artikel", substring = true))
        compose.onAllNodesWithContentDescription("Mehr").assertCountEquals(0)
        val plus = compose.onNodeWithContentDescription("Neuer Artikel").getBoundsInRoot()
        val save = compose.onNodeWithContentDescription("Sicherung").getBoundsInRoot()
        assertEquals("Plus und Sicherung gleich hoch", save.height.value, plus.height.value, 0.5f)
        assertEquals("Plus und Sicherung gleich breit", save.width.value, plus.width.value, 0.5f)
        compose.onNodeWithContentDescription("Sicherung").performClick()
        compose.onNodeWithText("Sicherung exportieren (.json)").assertIsDisplayed()
        compose.onNodeWithText("Sicherung wiederherstellen").assertIsDisplayed()
    }

    @Test
    fun suchePunktUndKommaUndMehrereWoerter() {
        env.launch()
        compose.waitUntilExists(hasText("3 Artikel", substring = true))
        compose.onNodeWithText("In allen Feldern suchen").performTextInput("5.5")
        compose.waitUntilExists(hasText("1 von 3 Artikeln", substring = true))
        compose.onNodeWithText("Omas Kette").assertIsDisplayed()
        compose.onAllNodesWithText("Silberring").assertCountEquals(0)

        compose.onNodeWithContentDescription("Suche leeren").performClick()
        compose.onNodeWithText("In allen Feldern suchen").performTextInput("RING markt")
        compose.waitUntilExists(hasText("Silberring"))
        compose.onAllNodesWithText("Omas Kette").assertCountEquals(0)
    }

    @Test
    fun sucheOhneTrefferZeigtHinweis() {
        env.launch()
        compose.waitUntilExists(hasText("3 Artikel", substring = true))
        compose.onNodeWithText("In allen Feldern suchen").performTextInput("gibtesnicht")
        compose.waitUntilExists(hasText("Keine Treffer. Suche oder Filter anpassen."))
    }

    @Test
    fun filterArtUndHerkunftPerDropDownAusVorhandenenWerten() {
        env.launch()
        compose.waitUntilExists(hasText("3 Artikel", substring = true))
        // Nur noch die Filter Art und Herkunft.
        compose.onAllNodesWithText("Legierung", substring = true).assertCountEquals(0)

        compose.onNodeWithText("Art").performClick()
        listOf("Alle", "Kette", "Ring").forEach { compose.onNode(inMenu(it)).assertIsDisplayed() }
        compose.onAllNodes(inMenu("Markt")).assertCountEquals(0)
        compose.pickFromMenu("Ring")
        compose.waitUntilExists(hasText("1 von 3 Artikeln", substring = true))
        compose.onNodeWithText("Art: Ring").assertIsDisplayed()
        compose.onNodeWithText("Silberring").assertIsDisplayed()
        compose.onAllNodesWithText("Omas Kette").assertCountEquals(0)

        // Herkunft bietet nur Werte an, die bei Artikeln als Herkunft vorkommen.
        compose.onNodeWithText("Herkunft").performClick()
        listOf("Alle", "Markt").forEach { compose.onNode(inMenu(it)).assertIsDisplayed() }
        listOf("Kette", "Ring").forEach { compose.onAllNodes(inMenu(it)).assertCountEquals(0) }
        compose.pickFromMenu("Markt")
        compose.waitUntilExists(hasText("Herkunft: Markt"))
        compose.onNodeWithText("Silberring").assertIsDisplayed()

        // "Alle" hebt den Art-Filter wieder auf, der Herkunft-Filter bleibt.
        compose.onNodeWithText("Art: Ring").performClick()
        compose.pickFromMenu("Alle")
        compose.waitUntilExists(hasText("Art"))
        compose.onNodeWithText("1 von 3 Artikeln", substring = true).assertIsDisplayed()

        compose.onNodeWithText("Herkunft: Markt").performClick()
        compose.pickFromMenu("Alle")
        compose.waitUntilExists(hasText("3 Artikel", substring = true))
        compose.onNodeWithText("Omas Kette").assertIsDisplayed()
    }

    private fun inMenu(text: String) = hasText(text) and hasAnyAncestor(isPopup())
}
