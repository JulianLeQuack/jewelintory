package com.jewelintory.app

import com.jewelintory.app.data.Item
import com.jewelintory.app.ui.listDetails
import com.jewelintory.app.ui.listTitle
import org.junit.Assert.assertEquals
import org.junit.Test

class ItemDisplayTest {
    @Test
    fun `Liste zeigt Name als Titel und nur gefuellte Felder`() {
        val item = Item(name = "Omas Kette", type = "Kette", karat = 18, weightGrams = 0.5, weightUnit = "ct")
        assertEquals("Omas Kette", item.listTitle())
        assertEquals("Kette · 18 Karat · 2,5 ct", item.listDetails())
    }

    @Test
    fun `ohne Name ist die Art der Titel und erscheint nicht doppelt`() {
        val item = Item(type = "Ring")
        assertEquals("Ring", item.listTitle())
        assertEquals("", item.listDetails())
    }

    @Test
    fun `ohne Name und Art steht ein Platzhalter und leere Felder fehlen`() {
        val item = Item(alloy = "Gold")
        assertEquals("Artikel ohne Name", item.listTitle())
        assertEquals("Gold", item.listDetails())
    }
}
