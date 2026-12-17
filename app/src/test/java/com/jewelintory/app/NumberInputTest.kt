package com.jewelintory.app

import com.jewelintory.app.util.groupThousands
import com.jewelintory.app.util.normalizeNumberInput
import com.jewelintory.app.util.toDecimalOrNull
import com.jewelintory.app.util.validNumberEdit
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class NumberInputTest {
    @Test
    fun `mehrdeutige Eingaben werden verworfen`() {
        listOf("-500", "12,3,4", "1.2.3").forEach { assertEquals(false, validNumberEdit(it, true)) }
        assertEquals(true, validNumberEdit("1.234,56", true))
    }

    @Test
    fun `nur Ziffern und ein Komma bleiben`() {
        assertEquals("12,5", normalizeNumberInput("12,5"))
        assertEquals("12,5", normalizeNumberInput("12.5"))
        assertEquals("1234,5", normalizeNumberInput("1.234,5"))
        assertEquals("1234567", normalizeNumberInput("1.234.567"))
        assertEquals("12,34", normalizeNumberInput("12,3,4"))
        assertEquals("1200", normalizeNumberInput("1 200 €"))
        assertEquals("", normalizeNumberInput("abc"))
        assertEquals(",", normalizeNumberInput(","))
        assertEquals("0,005", normalizeNumberInput("0,005"))
    }

    @Test
    fun `Punkt am Ende wird zum Dezimalkomma, weiterer Punkt nach dem Komma faellt weg`() {
        assertEquals("1234,", normalizeNumberInput("1234."))
        assertEquals("1234,5", normalizeNumberInput("1234,5."))
    }

    @Test
    fun `ohne Nachkommastellen bleiben nur Ziffern`() {
        assertEquals("18", normalizeNumberInput("1,8", decimals = false))
        assertEquals("", normalizeNumberInput("x", decimals = false))
    }

    @Test
    fun `bereinigter Text bleibt als Zahl lesbar, ohne Rundung`() {
        assertEquals(1234.5, normalizeNumberInput("1.234,5").toDecimalOrNull()!!, 0.0)
        assertEquals(0.005, normalizeNumberInput("0.005").toDecimalOrNull()!!, 0.0)
    }

    @Test
    fun `Tausenderpunkte in der Anzeige`() {
        assertEquals("", groupThousands("").shown)
        assertEquals("999", groupThousands("999").shown)
        assertEquals("1.000", groupThousands("1000").shown)
        assertEquals("1.234.567,891", groupThousands("1234567,891").shown)
        assertEquals("12.345,", groupThousands("12345,").shown)
        assertEquals(",5", groupThousands(",5").shown)
        assertEquals("0,0005", groupThousands("0,0005").shown)
    }

    @Test
    fun `Cursorpositionen werden in beide Richtungen zugeordnet`() {
        val g = groupThousands("12345,6")
        assertEquals("12.345,6", g.shown)
        // Text-Positionen 0..7 → Anzeige: vor der 3 steht der Cursor hinter dem Punkt.
        assertArrayEquals(intArrayOf(0, 1, 3, 4, 5, 6, 7, 8), g.toShown)
        // Anzeige-Positionen 0..8 → Text: der Punkt (Position 2) gehört zur Ziffer dahinter.
        assertArrayEquals(intArrayOf(0, 1, 2, 2, 3, 4, 5, 6, 7), g.toRaw)
    }
}
