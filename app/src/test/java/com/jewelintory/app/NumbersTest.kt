package com.jewelintory.app

import com.jewelintory.app.util.formatWeight
import com.jewelintory.app.util.gramsToWeight
import com.jewelintory.app.util.toDecimalOrNull
import com.jewelintory.app.util.toInputText
import com.jewelintory.app.util.weightToGrams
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
        assertEquals("1234,5 g", formatWeight(1234.5))
        assertEquals("2,5 ct", formatWeight(0.5, "ct"))
    }

    @Test
    fun `Gewicht wird in der Anzeige nicht gerundet`() {
        assertEquals("0,005 g", formatWeight(0.005))
        assertEquals("0,025 ct", formatWeight(0.005, "ct"))
        assertEquals("0,123456 g", formatWeight(0.123456))
        assertEquals("3 g", formatWeight(3.0))
    }

    @Test
    fun `Umrechnung zwischen g und ct ist exakt und umkehrbar`() {
        assertEquals(0.3, weightToGrams(1.5, "ct"), 0.0)
        assertEquals(1.5, gramsToWeight(0.3, "ct"), 0.0)
        listOf(0.005, 0.1, 0.07, 1.23, 12.345678).forEach { ct ->
            assertEquals(ct, gramsToWeight(weightToGrams(ct, "ct"), "ct"), 0.0)
        }
        assertEquals(0.005, weightToGrams(0.005, "g"), 0.0)
    }
}
