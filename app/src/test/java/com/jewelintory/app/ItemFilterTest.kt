package com.jewelintory.app

import com.jewelintory.app.data.Item
import com.jewelintory.app.data.ItemFilter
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
        value = 1200.0,
        photoFile = "a.jpg"
    )
    private val chain = Item(
        id = 2,
        alloy = "Silber",
        karat = null,
        weightGrams = 20.0,
        chainLengthCm = 45.0,
        origin = "Erbstück von Oma",
        value = 80.0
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
    fun `Textfilter enthaelt`() {
        assertEquals(listOf(2L), ids(filter = ItemFilter(alloy = "silb")))
        assertEquals(listOf(1L), ids(filter = ItemFilter(stones = "dia")))
        assertEquals(listOf(1L), ids(filter = ItemFilter(origin = "wien")))
    }

    @Test
    fun `Bereichsfilter schliesst Artikel ohne Wert aus`() {
        assertEquals(listOf(1L), ids(filter = ItemFilter(karatMin = 14)))
        assertEquals(listOf(2L), ids(filter = ItemFilter(weightMin = 10.0)))
        assertEquals(listOf(2L), ids(filter = ItemFilter(valueMax = 100.0)))
        assertEquals(listOf(1L, 2L), ids(filter = ItemFilter(valueMin = 80.0, valueMax = 1200.0)))
    }

    @Test
    fun `Suche findet Kommazahlen wie sie die App anzeigt`() {
        assertEquals(listOf(1L), ids("5,5"))
        assertEquals(listOf(1L), ids("5.5"))
    }

    @Test
    fun `Filter nach Kettenlaenge`() {
        assertEquals(listOf(2L), ids(filter = ItemFilter(chainMin = 40.0, chainMax = 50.0)))
        assertEquals(emptyList<Long>(), ids(filter = ItemFilter(chainMax = 40.0)))
    }

    @Test
    fun `Suche und Filter beruecksichtigen Name und Art`() {
        val named = Item(id = 3, name = "Omas Perlenkette", type = "Kette", alloy = "Gold")
        val all = items + named
        assertEquals(listOf(3L), all.filtered("perlen", ItemFilter()).map { it.id })
        assertEquals(listOf(3L), all.filtered("kette oma", ItemFilter()).map { it.id })
        assertEquals(listOf(3L), all.filtered("", ItemFilter(type = "ket")).map { it.id })
        assertEquals(listOf(3L), all.filtered("", ItemFilter(name = "OMAS")).map { it.id })
        assertEquals(2, ItemFilter(name = "a", type = "b").activeCount)
    }

    @Test
    fun `Suche findet Karat-Gewicht in Karat und in Gramm`() {
        val stone = Item(id = 4, weightGrams = 0.5, weightUnit = "ct")
        assertEquals(listOf(4L), listOf(stone).filtered("2,5", ItemFilter()).map { it.id })
        assertEquals(listOf(4L), listOf(stone).filtered("0,5", ItemFilter()).map { it.id })
        assertEquals(listOf(4L), listOf(stone).filtered("", ItemFilter(weightMin = 0.4, weightMax = 0.6)).map { it.id })
    }

    @Test
    fun `nur mit Foto`() {
        assertEquals(listOf(1L), ids(filter = ItemFilter(onlyWithPhoto = true)))
    }

    @Test
    fun `Filter und Suche werden kombiniert`() {
        assertEquals(emptyList<Long>(), ids("silber", ItemFilter(alloy = "gold")))
    }

    @Test
    fun `activeCount zaehlt gesetzte Filter`() {
        assertEquals(0, ItemFilter().activeCount)
        assertEquals(3, ItemFilter(alloy = "a", karatMin = 8, onlyWithPhoto = true).activeCount)
        assertEquals(1, ItemFilter(chainMin = 40.0).activeCount)
    }
}
