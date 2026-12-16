package com.jewelintory.app.data

import com.jewelintory.app.util.gramsToWeight
import java.util.Locale

/** Filter über die Artikelfelder. Leere Felder filtern nicht. Textfelder: "enthält", ohne Groß-/Kleinschreibung. */
data class ItemFilter(
    val name: String = "",
    val type: String = "",
    val alloy: String = "",
    val stones: String = "",
    val origin: String = "",
    val karatMin: Int? = null,
    val karatMax: Int? = null,
    val weightMin: Double? = null,
    val weightMax: Double? = null,
    val chainMin: Double? = null,
    val chainMax: Double? = null,
    val valueMin: Double? = null,
    val valueMax: Double? = null,
    val onlyWithPhoto: Boolean = false
) {
    /** Anzahl gesetzter Filter, für die Anzeige am Filter-Button. */
    val activeCount: Int
        get() = listOf(
            name.isNotBlank(),
            type.isNotBlank(),
            alloy.isNotBlank(),
            stones.isNotBlank(),
            origin.isNotBlank(),
            karatMin != null || karatMax != null,
            weightMin != null || weightMax != null,
            chainMin != null || chainMax != null,
            valueMin != null || valueMax != null,
            onlyWithPhoto
        ).count { it }
}

private fun String.norm(): String = trim().lowercase(Locale.ROOT)

private fun inRange(value: Double?, min: Double?, max: Double?): Boolean {
    if (min == null && max == null) return true
    if (value == null) return false
    return (min == null || value >= min) && (max == null || value <= max)
}

// Mit Punkt und mit Komma, so wie die App Zahlen anzeigt und annimmt.
private fun StringBuilder.appendNumber(number: Double) {
    val plain = formatPlain(number)
    append(plain).append(' ').append(plain.replace('.', ',')).append(' ')
}

fun Item.matchesQuery(query: String): Boolean {
    val words = query.norm().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return true
    val haystack = buildString {
        append(name.norm()).append(' ')
        append(type.norm()).append(' ')
        append(alloy.norm()).append(' ')
        append(stones.norm()).append(' ')
        append(origin.norm()).append(' ')
        karat?.let { append(it).append("k ").append(it).append(' ') }
        // Gewicht in Gramm und in der Einheit des Artikels (bei Karat also auch der angezeigte Wert).
        weightGrams?.let { grams -> listOf(grams, gramsToWeight(grams, weightUnit)).forEach { appendNumber(it) } }
        listOfNotNull(chainLengthCm, value).forEach { appendNumber(it) }
    }
    return words.all { haystack.contains(it) }
}

fun Item.matches(filter: ItemFilter): Boolean = (filter.name.isBlank() || name.norm().contains(filter.name.norm())) &&
    (filter.type.isBlank() || type.norm().contains(filter.type.norm())) &&
    (filter.alloy.isBlank() || alloy.norm().contains(filter.alloy.norm())) &&
    (filter.stones.isBlank() || stones.norm().contains(filter.stones.norm())) &&
    (filter.origin.isBlank() || origin.norm().contains(filter.origin.norm())) &&
    inRange(karat?.toDouble(), filter.karatMin?.toDouble(), filter.karatMax?.toDouble()) &&
    inRange(weightGrams, filter.weightMin, filter.weightMax) &&
    inRange(chainLengthCm, filter.chainMin, filter.chainMax) &&
    inRange(value, filter.valueMin, filter.valueMax) &&
    (!filter.onlyWithPhoto || photoFile != null)

fun List<Item>.filtered(query: String, filter: ItemFilter): List<Item> =
    filter { it.matchesQuery(query) && it.matches(filter) }

/** Zahl ohne Exponent und ohne überflüssige Nullen, z. B. 12.5 oder 3. */
fun formatPlain(number: Double): String = java.math.BigDecimal.valueOf(number).stripTrailingZeros().toPlainString()
