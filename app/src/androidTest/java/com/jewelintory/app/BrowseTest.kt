package com.jewelintory.app

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.jewelintory.app.data.Item
import kotlinx.coroutines.runBlocking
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
                value = 1200.0,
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
    fun listeZeigtNurGefuellteFelderUndZaehlt() {
        env.launch()
        compose.waitUntilExists(hasText("3 Artikel", substring = true))
        compose.onNodeWithText("Omas Kette").assertIsDisplayed()
        compose.onNodeWithText("Silberring").assertIsDisplayed()
        // Der Platin-Artikel hat nur die Legierung: keine Karat-, Gewichts- oder Kettenangabe.
        compose.onNodeWithText("Artikel ohne Name").assertIsDisplayed()
        compose.onNodeWithText("Platin").assertIsDisplayed()
        compose.onAllNodesWithText("Karat", substring = true).assertCountEquals(1)
        compose.onAllNodesWithText("Kette 4", substring = true).assertCountEquals(0)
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
    fun filterNachLegierungKaratbereichUndUngueltigerBereich() {
        env.launch()
        compose.waitUntilExists(hasText("3 Artikel", substring = true))
        compose.onNodeWithText("Filter").performClick()
        compose.fill("Legierung", "gold")
        compose.onNodeWithText("Anwenden").performScrollTo().performClick()
        compose.waitUntilExists(hasText("Filter (1)"))
        compose.onNodeWithText("Omas Kette").assertIsDisplayed()
        compose.onAllNodesWithText("Silberring").assertCountEquals(0)

        // Ungültiger Bereich (von > bis) wird nicht übernommen, der Filter bleibt wie er war.
        compose.onNodeWithText("Filter (1)").performClick()
        compose.fill("Karat von", "20")
        compose.fill("Karat bis", "10")
        compose.onNodeWithText("Anwenden").performScrollTo().performClick()
        compose.onNodeWithText("Anwenden").assertIsDisplayed()
    }
}
