package com.jewelintory.app

import com.jewelintory.app.util.formatWeight
import com.jewelintory.app.util.toDecimalOrNull
import com.jewelintory.app.util.toInputText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NumbersTest {
    @Test
    fun `Komma und Punkt werden akzeptiert`() {
        assertEquals(12.5, "12,5".toDecimalOrNull()!!, 0.0)
        assertEquals(12.5, " 12.5 ".toDecimalOrNull()!!, 0.0)
    }

    @Test
    fun `ungueltige Eingaben ergeben null`() {
        assertNull("".toDecimalOrNull())
        assertNull("abc".toDecimalOrNull())
        assertNull("-3".toDecimalOrNull())
        assertNull("NaN".toDecimalOrNull())
        assertNull("Infinity".toDecimalOrNull())
    }

    @Test
    fun `Eingabetext ohne ueberfluessige Nullen`() {
        assertEquals("12,5", 12.5.toInputText())
        assertEquals("3", 3.0.toInputText())
        assertEquals("", (null as Double?).toInputText())
    }

    @Test
    fun `Gewicht deutsch formatiert`() {
        assertEquals("1.234,5 g", formatWeight(1234.5))
    }
}
