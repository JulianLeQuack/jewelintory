package com.jewelintory.app

import com.jewelintory.app.data.ALLOYS
import com.jewelintory.app.data.JEWELRY_TYPES
import com.jewelintory.app.data.Measure
import com.jewelintory.app.data.alloyLabel
import com.jewelintory.app.data.canonicalType
import com.jewelintory.app.data.findAlloy
import com.jewelintory.app.data.finenessForKarat
import com.jewelintory.app.data.measuresFor
import com.jewelintory.app.data.suggest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogTest {
    @Test
    fun `Oh schlaegt Ohrschmuck vor, Treffer am Wortanfang zuerst`() {
        val found = suggest(JEWELRY_TYPES, "Oh")
        assertTrue(found.containsAll(listOf("Ohrring", "Ohrschmuck", "Ohrstecker", "Ohrhänger", "Ohrclip")))
        assertTrue(found.all { it.startsWith("Oh") })
    }

    @Test
    fun `Treffer mitten im Wort folgen nach denen am Wortanfang`() {
        val found = suggest(JEWELRY_TYPES, "ring")
        assertEquals("Ring", found.first())
        assertTrue(found.indexOf("Ohrring") > found.indexOf("Ring"))
        assertTrue("Offener Ring" in found)
    }

    @Test
    fun `leere Eingabe zeigt alles, unbekannte nichts`() {
        assertEquals(JEWELRY_TYPES, suggest(JEWELRY_TYPES, " "))
        assertEquals(emptyList<String>(), suggest(JEWELRY_TYPES, "xyz"))
    }

    @Test
    fun `Arten sind eindeutig und grosszuegig`() {
        assertEquals(JEWELRY_TYPES.size, JEWELRY_TYPES.map { it.lowercase() }.distinct().size)
        assertTrue(JEWELRY_TYPES.size >= 100)
        assertTrue(JEWELRY_TYPES.none { it.equals("Andere", ignoreCase = true) })
    }

    @Test
    fun `Legierungen enthalten die gewohnten Kuerzel und sind eindeutig`() {
        mapOf("GG" to "Gelbgold", "RG" to "Rotgold", "WG" to "Weißgold", "Pt" to "Platin", "AG" to "Silber")
            .forEach { (code, name) -> assertEquals(name, findAlloy(code)!!.name) }
        assertEquals("St", findAlloy("st")!!.code)
        assertEquals(ALLOYS.size, ALLOYS.map { it.code.lowercase() }.distinct().size)
        assertEquals(ALLOYS.size, ALLOYS.map { it.name.lowercase() }.distinct().size)
    }

    @Test
    fun `Legierung wird ueber Kuerzel, Name oder Beschriftung gefunden`() {
        assertEquals("WG", findAlloy("weißgold")!!.code)
        assertEquals("WG", findAlloy("WG · Weißgold")!!.code)
        assertNull(findAlloy(""))
        assertNull(findAlloy("Goldi"))
        assertEquals("GG · Gelbgold", alloyLabel("GG"))
        assertEquals("Titan-Carbon", alloyLabel(" Titan-Carbon "))
        assertEquals("", alloyLabel(""))
    }

    @Test
    fun `Art wird in der Schreibweise der Liste erkannt, auch in Mehrzahl`() {
        assertEquals("Ring", canonicalType(" ring "))
        assertEquals("Kette", canonicalType("Ketten"))
        assertEquals("Ohrring", canonicalType("Ohrringe"))
        assertEquals("Creole", canonicalType("Creolen"))
        assertNull(canonicalType("Kamee"))
        assertNull(canonicalType(""))
    }

    @Test
    fun `Ringe und Armreifen haben Dicke, Hoehe und Durchmesser`() {
        listOf("Ring", "Ehering", "Armreif", "Armspange").forEach { type ->
            assertTrue(type, measuresFor(type).containsAll(listOf(Measure.THICKNESS, Measure.HEIGHT, Measure.DIAMETER)))
        }
        assertTrue(Measure.RING_SIZE in measuresFor("Verlobungsring"))
        assertTrue(Measure.RING_SIZE !in measuresFor("Armreif"))
        assertEquals(Measure.entries, measuresFor("Kamee"))
    }

    @Test
    fun `Feingehalt zu Karat`() {
        assertEquals(333, finenessForKarat(8))
        assertEquals(585, finenessForKarat(14))
        assertEquals(750, finenessForKarat(18))
        assertEquals(916, finenessForKarat(22))
        assertEquals(999, finenessForKarat(24))
        assertEquals(500, finenessForKarat(12))
    }
}
