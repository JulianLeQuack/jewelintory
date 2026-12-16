package com.jewelintory.app.data

import com.jewelintory.app.util.formatEuro
import com.jewelintory.app.util.gramsToWeight
import com.jewelintory.app.util.groupThousands
import com.jewelintory.app.util.toInputText

/** Zahl im deutschen Format mit Tausenderpunkten, ungerundet: 1234.5 → "1.234,5". */
fun formatNumber(number: Double): String = groupThousands(number.toInputText()).shown

/** Überschrift eines Eintrags im PDF, wie auf der Karte. */
fun Item.pdfTitle(): String = name.ifBlank { type }.ifBlank { "Artikel ohne Name" }.trim()

/** Zeilen "Bezeichnung → Wert" eines Artikels im PDF, in fester Reihenfolge; leere Felder fehlen. */
fun Item.pdfDetails(): List<Pair<String, String>> = buildList {
    if (name.isNotBlank() && type.isNotBlank()) add("Art" to type.trim())
    if (alloy.isNotBlank()) add("Legierung" to alloyLabel(alloy))
    karat?.let { add("Karat" to "$it kt (Feingehalt ${finenessForKarat(it)})") }
    weightGrams?.let { grams ->
        val shown = "${formatNumber(gramsToWeight(grams, weightUnit))} $weightUnit"
        add("Gewicht" to if (weightUnit == WEIGHT_UNIT_CT) "$shown (${formatNumber(grams)} g)" else shown)
    }
    val measures = Measure.entries.mapNotNull { m ->
        m.read(this@pdfDetails)?.let { value ->
            if (m ==
                Measure.RING_SIZE
            ) {
                "${m.label} ${formatNumber(value)}"
            } else {
                "${m.label} ${formatNumber(value)} ${m.unit}"
            }
        }
    }
    if (measures.isNotEmpty()) add("Maße" to measures.joinToString(" · "))
    if (stones.isNotBlank()) add("Steine" to stones.trim())
    if (origin.isNotBlank()) add("Herkunft" to origin.trim())
    value?.let { add("Wert" to formatEuro(it)) }
}

/**
 * Verteilt Einträge mit den Höhen [heights] auf Seiten: Die erste Seite hat [firstPage] Platz (wegen des
 * Kopfes), jede weitere [otherPages]. Ein Eintrag wird nie geteilt; ist er höher als eine Seite, steht er
 * allein auf einer. Ergebnis: Indizes je Seite, mindestens eine (leere) Seite.
 */
fun paginate(heights: List<Float>, firstPage: Float, otherPages: Float): List<List<Int>> {
    val pages = mutableListOf(mutableListOf<Int>())
    var left = firstPage
    heights.forEachIndexed { i, h ->
        if (h > left && pages.last().isNotEmpty()) {
            pages += mutableListOf<Int>()
            left = otherPages
        }
        pages.last() += i
        left -= h
    }
    return pages
}
