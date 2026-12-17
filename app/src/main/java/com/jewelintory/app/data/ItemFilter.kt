package com.jewelintory.app.data

import com.jewelintory.app.util.gramsToWeight
import java.text.Collator
import java.util.Locale

/**
 * Filter nach Art und Herkunft. Leer filtert nicht. Ein gesetzter Wert passt, wenn das Feld des Artikels
 * gleich ist, ohne Groß-/Kleinschreibung und ohne Leerzeichen am Rand (Auswahl aus [filterOptions]).
 */
data class ItemFilter(val type: String = "", val origin: String = "") {
    /** Anzahl gesetzter Filter. */
    val activeCount: Int get() = listOf(type, origin).count { it.isNotBlank() }
}

private fun String.norm(): String = trim().lowercase(Locale.ROOT)

// Mit Punkt und mit Komma, so wie die App Zahlen anzeigt und annimmt.
private fun StringBuilder.appendNumber(number: Double) {
    val plain = formatPlain(number)
    append(plain).append(' ').append(plain.replace('.', ',')).append(' ')
}

private fun String.words() = norm().split(Regex("\\s+")).filter { it.isNotEmpty() }

fun Item.matchesQuery(query: String): Boolean = matchesQuery(query.words())

private fun Item.matchesQuery(words: List<String>): Boolean {
    if (words.isEmpty()) return true
    val haystack = buildString {
        append(name.norm()).append(' ')
        append(type.norm()).append(' ')
        // Kürzel und Name der Legierung ("gg · gelbgold"), damit beides gefunden wird.
        append(alloyLabel(alloy).norm()).append(' ')
        append(stones.norm()).append(' ')
        append(origin.norm()).append(' ')
        karat?.let { append(it).append("k ").append(it).append(' ') }
        // Gewicht in Gramm und in der Einheit des Artikels (bei Karat also auch der angezeigte Wert).
        weightGrams?.let { grams -> listOf(grams, gramsToWeight(grams, weightUnit)).forEach { appendNumber(it) } }
        (Measure.entries.mapNotNull { it.read(this@matchesQuery) } + listOfNotNull(value)).forEach { appendNumber(it) }
    }
    return words.all { haystack.contains(it) }
}

private fun sameValue(value: String, wanted: String) = wanted.isBlank() || value.norm() == wanted.norm()

fun Item.matches(filter: ItemFilter): Boolean = sameValue(type, filter.type) && sameValue(origin, filter.origin)

/**
 * Auswahl für ein Filter-Drop-down: alle vorhandenen, nicht leeren Werte eines Feldes, ohne Leerzeichen am Rand,
 * Dubletten ohne Rücksicht auf Groß-/Kleinschreibung zusammengefasst (die erste Schreibweise gewinnt), alphabetisch.
 */
fun List<Item>.filterOptions(field: (Item) -> String): List<String> = map { field(it).trim() }
    .filter { it.isNotEmpty() }
    .distinctBy { it.norm() }
    .sortedWith(Collator.getInstance(Locale.GERMANY))

fun List<Item>.filtered(query: String, filter: ItemFilter): List<Item> {
    val words = query.words()
    return filter { it.matches(filter) && it.matchesQuery(words) }
}

/** Zahl ohne Exponent und ohne überflüssige Nullen, z. B. 12.5 oder 3. */
fun formatPlain(number: Double): String = java.math.BigDecimal.valueOf(number).stripTrailingZeros().toPlainString()
