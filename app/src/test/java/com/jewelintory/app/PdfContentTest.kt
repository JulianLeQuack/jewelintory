package com.jewelintory.app

import com.jewelintory.app.data.Item
import com.jewelintory.app.data.formatNumber
import com.jewelintory.app.data.paginate
import com.jewelintory.app.data.pdfDetails
import com.jewelintory.app.data.pdfTitle
import com.jewelintory.app.util.formatEuro
import org.junit.Assert.assertEquals
import org.junit.Test

class PdfContentTest {
    @Test
    fun `Details eines vollstaendigen Rings in fester Reihenfolge`() {
        val item = Item(
            name = "Ehering",
            type = "Ring",
            alloy = "GG",
            karat = 18,
            weightGrams = 5.5,
            heightMm = 4.0,
            thicknessMm = 1.8,
            diameterMm = 17.2,
            ringSize = 54.0,
            stones = "Brillant",
            origin = "Juwelier Meier",
            valueCents = 123450L
        )
        assertEquals("Ehering", item.pdfTitle())
        assertEquals(
            listOf(
                "Art" to "Ring",
                "Legierung" to "GG · Gelbgold",
                "Karat" to "18 kt (Feingehalt 750)",
                "Gewicht" to "5,5 g",
                "Maße" to "Höhe 4 mm · Dicke 1,8 mm · Durchmesser 17,2 mm · Ringgröße 54",
                "Steine" to "Brillant",
                "Herkunft" to "Juwelier Meier",
                "Wert" to formatEuro(1234.5)
            ),
            item.pdfDetails()
        )
    }

    @Test
    fun `leere Felder fehlen, Art ohne Name ist die Ueberschrift`() {
        val item = Item(type = "Brosche")
        assertEquals("Brosche", item.pdfTitle())
        assertEquals(emptyList<Pair<String, String>>(), item.pdfDetails())
        assertEquals("Artikel ohne Name", Item().pdfTitle())
    }

    @Test
    fun `Karat-Gewicht steht in ct und in Gramm, ungerundet`() {
        val item = Item(name = "Solitär", weightGrams = 0.001, weightUnit = "ct")
        assertEquals(listOf("Gewicht" to "0,005 ct (0,001 g)"), item.pdfDetails())
    }

    @Test
    fun `Zahlen mit Tausenderpunkten`() {
        assertEquals("1.234.567,5", formatNumber(1234567.5))
        assertEquals("45", formatNumber(45.0))
    }

    @Test
    fun `Seitenumbruch teilt keinen Eintrag`() {
        assertEquals(listOf(listOf(0, 1), listOf(2, 3), listOf(4)), paginate(List(5) { 40f }, 90f, 100f))
        assertEquals(listOf(emptyList<Int>()), paginate(emptyList(), 90f, 100f))
        // Zu hoher Eintrag steht allein, auch auf der ersten Seite.
        assertEquals(listOf(listOf(0), listOf(1), listOf(2)), paginate(listOf(150f, 150f, 10f), 90f, 100f))
    }
}
