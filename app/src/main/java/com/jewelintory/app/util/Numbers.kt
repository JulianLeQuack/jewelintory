package com.jewelintory.app.util

import com.jewelintory.app.data.WEIGHT_UNIT_CT
import com.jewelintory.app.data.formatPlain
import java.text.NumberFormat
import java.util.Locale

private val GERMAN = Locale.GERMANY

/** "12,5" und "12.5" werden akzeptiert. Leer, nicht numerisch, negativ oder unendlich ergibt null. */
fun String.toDecimalOrNull(): Double? {
    val value = trim().replace(',', '.').toDoubleOrNull() ?: return null
    return value.takeIf { it.isFinite() && it >= 0.0 }
}

/** Für Eingabefelder: 12.5 wird zu "12,5". */
fun Double?.toInputText(): String = this?.let { formatPlain(it).replace('.', ',') } ?: ""

/**
 * 1 Karat (ct) = 0,2 g. Gerechnet mit BigDecimal ohne Rundung: Die Umrechnung ist im Dezimalsystem exakt
 * (ct * 0,2 bzw. g * 5), so entstehen keine Binärreste und keine Verluste.
 */
private val GRAMS_PER_CARAT = java.math.BigDecimal("0.2")
private val CARATS_PER_GRAM = java.math.BigDecimal(5)

fun weightToGrams(value: Double, unit: String): Double = if (unit == WEIGHT_UNIT_CT) {
    java.math.BigDecimal.valueOf(value).multiply(GRAMS_PER_CARAT).toDouble()
} else {
    value
}

fun gramsToWeight(grams: Double, unit: String): Double = if (unit == WEIGHT_UNIT_CT) {
    java.math.BigDecimal.valueOf(grams).multiply(CARATS_PER_GRAM).toDouble()
} else {
    grams
}

fun formatEuro(amount: Number): String = NumberFormat.getCurrencyInstance(GERMAN).format(amount)
