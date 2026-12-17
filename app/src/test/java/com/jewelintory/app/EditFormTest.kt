package com.jewelintory.app

import com.jewelintory.app.data.Item
import com.jewelintory.app.data.Measure
import com.jewelintory.app.ui.EditForm
import com.jewelintory.app.ui.toEditForm
import com.jewelintory.app.ui.validate
import com.jewelintory.app.util.gramsToWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditFormTest {
    @Test
    fun `Einheitenwechsel behaelt die Masse`() {
        val form = EditForm(weight = "5").withUnit("ct")
        assertEquals("25", form.weight)
        assertEquals("5", form.withUnit("g").weight)
    }

    private val minimal = EditForm(name = "Omas Kette", type = "Kette")

    @Test
    fun `gueltiges Formular ergibt Artikel`() {
        val form = minimal.copy(alloy = "GG · Gelbgold", weight = "5,5", karat = "18", value = "1200")
        val (item, errors) = form.validate(Item(id = 7))
        assertNotNull(item)
        assertEquals(7L, item!!.id)
        assertEquals("GG", item.alloy)
        assertEquals(5.5, item.weightGrams!!, 0.0)
        assertEquals(18, item.karat)
        assertEquals(1200.0, item.value!!, 0.0)
        assertFalse(errors.any)
    }

    @Test
    fun `Name und Art werden getrimmt uebernommen und reichen allein`() {
        val (item, _) = EditForm(name = " Omas Kette ", type = " Kette ").validate(Item())
        assertEquals("Omas Kette", item!!.name)
        assertEquals("Kette", item.type)
    }

    @Test
    fun `fehlender Name ist ein Fehler, auch mit Foto`() {
        val (item, errors) = EditForm(type = "Ring", photoFile = "a.jpg").validate(Item())
        assertNull(item)
        assertTrue(errors.name)
        assertFalse(errors.type)
    }

    @Test
    fun `fehlende Art ist ein Fehler`() {
        val (item, errors) = EditForm(name = "x").validate(Item())
        assertNull(item)
        assertTrue(errors.type)
        assertFalse(errors.name)
    }

    @Test
    fun `leeres Formular meldet Name und Art`() {
        val errors = EditForm().validate(Item()).second
        assertTrue(errors.name && errors.type)
    }

    @Test
    fun `Art ausserhalb der Liste ist ein Fehler`() {
        assertTrue(EditForm(name = "x", type = "Oh").validate(Item()).second.type)
    }

    @Test
    fun `eingetippte Art wird in Schreibweise der Liste gespeichert`() {
        assertEquals("Ohrring", EditForm(name = "x", type = "ohrring").validate(Item()).first!!.type)
    }

    @Test
    fun `Andere speichert den eigenen Text als Art`() {
        val (item, _) = EditForm(name = "x", type = "Andere", otherType = " Kamee ").validate(Item())
        assertEquals("Kamee", item!!.type)
    }

    @Test
    fun `Andere ohne eigenen Text ist ein Fehler`() {
        val errors = EditForm(name = "x", type = "Andere", otherType = " ").validate(Item()).second
        assertTrue(errors.otherType)
        assertFalse(errors.type)
    }

    @Test
    fun `Legierung wird als Kuerzel gespeichert, Andere als eigener Text, unbekannt ist ein Fehler`() {
        assertEquals("WG", minimal.copy(alloy = "Weißgold").validate(Item()).first!!.alloy)
        assertEquals("Pt", minimal.copy(alloy = "pt").validate(Item()).first!!.alloy)
        assertEquals(
            "Titan-Carbon",
            minimal.copy(alloy = "Andere", otherAlloy = "Titan-Carbon").validate(Item()).first!!.alloy
        )
        assertEquals("", minimal.validate(Item()).first!!.alloy)
        assertTrue(minimal.copy(alloy = "Goldi").validate(Item()).second.alloy)
    }

    @Test
    fun `Gewicht in Karat wird in Gramm gespeichert`() {
        val (item, _) = minimal.copy(weight = "2,5", weightUnit = "ct").validate(Item())
        assertEquals(0.5, item!!.weightGrams!!, 0.0)
        assertEquals("ct", item.weightUnit)
        assertEquals(2.5, gramsToWeight(item.weightGrams!!, item.weightUnit), 0.0)
    }

    @Test
    fun `Masse werden in ihre Felder gespeichert`() {
        val form = EditForm(name = "Ehering", type = "Ring")
            .withMeasure(Measure.RING_SIZE, "54")
            .withMeasure(Measure.DIAMETER, "17,2")
            .withMeasure(Measure.HEIGHT, "4")
            .withMeasure(Measure.THICKNESS, "1.8")
            .withMeasure(Measure.WIDTH, "3")
            .withMeasure(Measure.LENGTH, "1")
        val item = form.validate(Item()).first!!
        assertEquals(54.0, item.ringSize!!, 0.0)
        assertEquals(17.2, item.diameterMm!!, 0.0)
        assertEquals(4.0, item.heightMm!!, 0.0)
        assertEquals(1.8, item.thicknessMm!!, 0.0)
        assertEquals(3.0, item.widthMm!!, 0.0)
        assertEquals(1.0, item.chainLengthCm!!, 0.0)
    }

    @Test
    fun `Karat ausserhalb von 1 bis 24 ist ein Fehler`() {
        assertTrue(minimal.copy(karat = "0").validate(Item()).second.karat)
        assertTrue(minimal.copy(karat = "25").validate(Item()).second.karat)
        assertTrue(minimal.copy(karat = "x").validate(Item()).second.karat)
    }

    @Test
    fun `ungueltige Zahlen werden pro Feld gemeldet`() {
        val errors = minimal.copy(weight = "abc", value = "1,2,3")
            .withMeasure(Measure.LENGTH, "-1")
            .withMeasure(Measure.DIAMETER, ",")
            .validate(Item()).second
        assertTrue(errors.weight && errors.value)
        assertEquals(setOf(Measure.LENGTH, Measure.DIAMETER), errors.measures)
        assertFalse(errors.karat)
    }

    @Test
    fun `Formular zeigt die Masse der Art und alle ausgefuellten`() {
        assertEquals(
            listOf(Measure.RING_SIZE, Measure.DIAMETER, Measure.HEIGHT, Measure.THICKNESS),
            EditForm(type = "Ring").shownMeasures
        )
        assertEquals(
            listOf(Measure.DIAMETER, Measure.HEIGHT, Measure.THICKNESS),
            EditForm(type = "Armreif").shownMeasures
        )
        assertEquals(
            listOf(Measure.LENGTH, Measure.WIDTH, Measure.THICKNESS),
            EditForm(type = "Kette").shownMeasures
        )
        // Ausgefüllte Maße bleiben sichtbar, auch wenn die neue Art sie nicht vorsieht.
        assertTrue(Measure.LENGTH in EditForm(type = "Ring").withMeasure(Measure.LENGTH, "45").shownMeasures)
        assertEquals(Measure.entries, EditForm(type = "").shownMeasures)
        assertEquals(Measure.entries, EditForm(type = "Andere").shownMeasures)
    }

    @Test
    fun `gespeicherter Artikel mit Art und Legierung ausserhalb der Liste erscheint als Andere`() {
        val form = Item(name = "Kamee", type = "Kameen-Brosche", alloy = "Gold 585", ringSize = 54.0).toEditForm()
        assertEquals("Andere", form.type)
        assertEquals("Kameen-Brosche", form.otherType)
        assertEquals("Andere", form.alloy)
        assertEquals("Gold 585", form.otherAlloy)
        assertEquals("54", form.measure(Measure.RING_SIZE))
    }

    @Test
    fun `alter Freitext in Mehrzahl wird der Art der Liste zugeordnet`() {
        val form = Item(type = "Ohrringe", alloy = "Silber").toEditForm()
        assertEquals("Ohrring", form.type)
        assertEquals("", form.otherType)
        assertEquals("AG · Silber", form.alloy)
    }
}
