package com.jewelintory.app

import com.jewelintory.app.data.Item
import com.jewelintory.app.data.ItemFilter
import com.jewelintory.app.data.filterOptions
import com.jewelintory.app.data.filtered
import org.junit.Assert.assertEquals
import org.junit.Test

class ItemFilterTest {
    private val ring = Item(
        id = 1,
        alloy = "Gold",
        karat = 18,
        weightGrams = 5.5,
        stones = "Diamant",
        origin = "Juwelier Meier, Wien",
        valueCents = 120000L,
        photoFile = "a.jpg"
    )
    private val chain = Item(
        id = 2,
        alloy = "Silber",
        karat = null,
        weightGrams = 20.0,
        chainLengthCm = 45.0,
        origin = "Erbstück von Oma",
        valueCents = 8000L
    )
    private val items = listOf(ring, chain)

    private fun ids(query: String = "", filter: ItemFilter = ItemFilter()) = items.filtered(query, filter).map { it.id }

    @Test
    fun `leere Suche und leerer Filter lassen alles durch`() {
        assertEquals(listOf(1L, 2L), ids())
    }

    @Test
    fun `Suche findet in allen Textfeldern ohne Gross- und Kleinschreibung`() {
        assertEquals(listOf(1L), ids("diamant"))
        assertEquals(listOf(2L), ids("OMA"))
        assertEquals(listOf(1L), ids("meier wien"))
    }

    @Test
    fun `Suche findet Zahlenfelder`() {
        assertEquals(listOf(1L), ids("18k"))
        assertEquals(listOf(2L), ids("45"))
    }

    @Test
    fun `mehrere Suchwoerter muessen alle passen`() {
        assertEquals(emptyList<Long>(), ids("gold silber"))
    }

    @Test
    fun `Suche findet Kommazahlen wie sie die App anzeigt`() {
        assertEquals(listOf(1L), ids("5,5"))
        assertEquals(listOf(1L), ids("5.5"))
    }

    @Test
    fun `Suche und Filter beruecksichtigen Name und Art`() {
        val named = Item(id = 3, name = "Omas Perlenkette", type = "Kette", alloy = "Gold")
        val all = items + named
        assertEquals(listOf(3L), all.filtered("perlen", ItemFilter()).map { it.id })
        assertEquals(listOf(3L), all.filtered("kette oma", ItemFilter()).map { it.id })
        assertEquals(listOf(3L), all.filtered("", ItemFilter(type = " KETTE ")).map { it.id })
    }

    @Test
    fun `Suche findet Legierung ueber Kuerzel und Namen und die Masse`() {
        val ring = Item(id = 5, name = "Ehering", type = "Ring", alloy = "GG", diameterMm = 17.2, ringSize = 54.0)
        assertEquals(listOf(5L), listOf(ring).filtered("gelbgold", ItemFilter()).map { it.id })
        assertEquals(listOf(5L), listOf(ring).filtered("gg", ItemFilter()).map { it.id })
        assertEquals(listOf(5L), listOf(ring).filtered("17,2", ItemFilter()).map { it.id })
        assertEquals(listOf(5L), listOf(ring).filtered("54", ItemFilter()).map { it.id })
    }

    @Test
    fun `Suche findet Karat-Gewicht in Karat und in Gramm`() {
        val stone = Item(id = 4, weightGrams = 0.5, weightUnit = "ct")
        assertEquals(listOf(4L), listOf(stone).filtered("2,5", ItemFilter()).map { it.id })
        assertEquals(listOf(4L), listOf(stone).filtered("0,5", ItemFilter()).map { it.id })
    }

    @Test
    fun `Filter und Suche werden kombiniert`() {
        assertEquals(emptyList<Long>(), ids("silber", ItemFilter(origin = "Juwelier Meier, Wien")))
        assertEquals(listOf(2L), ids("silber", ItemFilter(origin = "erbstück von oma")))
    }

    @Test
    fun `Herkunft und Art filtern auf genau den Wert, nicht auf Teilwoerter`() {
        assertEquals(listOf(1L), ids(filter = ItemFilter(origin = "Juwelier Meier, Wien")))
        assertEquals(emptyList<Long>(), ids(filter = ItemFilter(origin = "Wien")))
        val withType = items + Item(id = 3, type = "Ring") + Item(id = 4, type = "Ringe")
        assertEquals(listOf(3L), withType.filtered("", ItemFilter(type = "ring")).map { it.id })
        assertEquals(listOf(3L), withType.filtered("", ItemFilter(type = "Ring", origin = "")).map { it.id })
        assertEquals(emptyList<Long>(), withType.filtered("", ItemFilter(type = "Ring", origin = "Wien")).map { it.id })
    }

    @Test
    fun `activeCount zaehlt gesetzte Filter`() {
        assertEquals(0, ItemFilter().activeCount)
        assertEquals(0, ItemFilter(type = " ").activeCount)
        assertEquals(2, ItemFilter(type = "Ring", origin = "Wien").activeCount)
    }

    @Test
    fun `Auswahl enthaelt vorhandene Werte ohne Leere und Dubletten, alphabetisch`() {
        val all = listOf(
            Item(type = "Ring", origin = "Wien"),
            Item(type = " ring ", origin = ""),
            Item(type = "Kette", origin = "  "),
            Item(type = "", origin = "Ägypten"),
            Item(type = "Ohrringe", origin = "Berlin")
        )
        assertEquals(listOf("Kette", "Ohrringe", "Ring"), all.filterOptions { it.type })
        assertEquals(listOf("Ägypten", "Berlin", "Wien"), all.filterOptions { it.origin })
        assertEquals(emptyList<String>(), emptyList<Item>().filterOptions { it.type })
    }
}
