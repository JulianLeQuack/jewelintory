package com.jewelintory.app

import com.jewelintory.app.data.Item
import com.jewelintory.app.ui.EditForm
import com.jewelintory.app.ui.validate
import com.jewelintory.app.util.gramsToWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditFormTest {
    @Test
    fun `gueltiges Formular ergibt Artikel`() {
        val form = EditForm(alloy = " Gold ", weight = "5,5", karat = "18", value = "1200")
        val (item, errors) = form.validate(Item(id = 7))
        assertNotNull(item)
        assertEquals(7L, item!!.id)
        assertEquals("Gold", item.alloy)
        assertEquals(5.5, item.weightGrams!!, 0.0)
        assertEquals(18, item.karat)
        assertEquals(1200.0, item.value!!, 0.0)
        assertTrue(!errors.any)
    }

    @Test
    fun `Name und Art werden getrimmt uebernommen und reichen allein`() {
        val (item, _) = EditForm(name = " Omas Kette ", type = " Kette ").validate(Item())
        assertEquals("Omas Kette", item!!.name)
        assertEquals("Kette", item.type)
        assertNotNull(EditForm(name = "x").validate(Item()).first)
    }

    @Test
    fun `Gewicht in Karat wird in Gramm gespeichert`() {
        val (item, _) = EditForm(weight = "2,5", weightUnit = "ct").validate(Item())
        assertEquals(0.5, item!!.weightGrams!!, 0.0)
        assertEquals("ct", item.weightUnit)
        assertEquals(2.5, gramsToWeight(item.weightGrams!!, item.weightUnit), 0.0)
    }

    @Test
    fun `leeres Formular ist ein Fehler`() {
        val (item, errors) = EditForm().validate(Item())
        assertNull(item)
        assertTrue(errors.empty)
    }

    @Test
    fun `nur Foto reicht`() {
        val (item, _) = EditForm(photoFile = "a.jpg").validate(Item())
        assertNotNull(item)
    }

    @Test
    fun `Karat ausserhalb von 1 bis 24 ist ein Fehler`() {
        assertTrue(EditForm(karat = "0").validate(Item()).second.karat)
        assertTrue(EditForm(karat = "25").validate(Item()).second.karat)
        assertTrue(EditForm(karat = "x").validate(Item()).second.karat)
    }

    @Test
    fun `ungueltige Zahlen werden pro Feld gemeldet`() {
        val errors = EditForm(
            alloy = "Gold",
            weight = "abc",
            chainLength = "-1",
            value = "1,2,3"
        ).validate(Item()).second
        assertTrue(errors.weight && errors.chainLength && errors.value)
        assertTrue(!errors.karat)
    }
}
