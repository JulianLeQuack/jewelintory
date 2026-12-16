package com.jewelintory.app

import com.jewelintory.app.data.Item
import com.jewelintory.app.ui.listTitle
import com.jewelintory.app.ui.listType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ItemDisplayTest {
    @Test
    fun `Karte zeigt Name als Titel und darunter die Art`() {
        val item = Item(name = "Omas Kette", type = "Kette", karat = 18, weightGrams = 0.5, weightUnit = "ct")
        assertEquals("Omas Kette", item.listTitle())
        assertEquals("Kette", item.listType())
    }

    @Test
    fun `ohne Name ist die Art der Titel und erscheint nicht doppelt`() {
        val item = Item(type = "Ring")
        assertEquals("Ring", item.listTitle())
        assertNull(item.listType())
    }

    @Test
    fun `ohne Name und Art steht ein Platzhalter`() {
        val item = Item(alloy = "Gold")
        assertEquals("Artikel ohne Name", item.listTitle())
        assertNull(item.listType())
    }
}
