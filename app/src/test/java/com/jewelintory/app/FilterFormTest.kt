package com.jewelintory.app

import com.jewelintory.app.data.ItemFilter
import com.jewelintory.app.ui.FilterErrors
import com.jewelintory.app.ui.FilterForm
import com.jewelintory.app.ui.validate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FilterFormTest {
    @Test
    fun `gueltige Eingaben ergeben den Filter`() {
        val (filter, errors) = FilterForm(
            alloy = " Gold ",
            karatMin = "14",
            weightMax = "12,5",
            chainMin = "40",
            valueMin = "100.5",
            onlyWithPhoto = true
        ).validate()
        assertEquals(
            ItemFilter(
                alloy = "Gold",
                karatMin = 14,
                weightMax = 12.5,
                chainMin = 40.0,
                valueMin = 100.5,
                onlyWithPhoto = true
            ),
            filter
        )
        assertEquals(FilterErrors(), errors)
    }

    @Test
    fun `leere Felder filtern nicht`() {
        assertEquals(ItemFilter(), FilterForm().validate().first)
    }

    @Test
    fun `ungueltige Zahl wird gemeldet statt ignoriert`() {
        val (filter, errors) = FilterForm(weightMin = "abc").validate()
        assertNull(filter)
        assertEquals(FilterErrors(weight = true), errors)
    }

    @Test
    fun `Karat ausserhalb von 1 bis 24 wird gemeldet`() {
        assertEquals(FilterErrors(karat = true), FilterForm(karatMax = "30").validate().second)
        assertEquals(FilterErrors(karat = true), FilterForm(karatMin = "0").validate().second)
    }

    @Test
    fun `von groesser als bis wird gemeldet`() {
        assertEquals(FilterErrors(value = true), FilterForm(valueMin = "500", valueMax = "100").validate().second)
        assertEquals(FilterErrors(chain = true), FilterForm(chainMin = "50", chainMax = "40").validate().second)
    }
}
