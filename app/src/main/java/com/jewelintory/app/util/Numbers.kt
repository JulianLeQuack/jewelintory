package com.jewelintory.app.util

import com.jewelintory.app.data.formatPlain
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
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

fun formatWeight(grams: Double): String = DecimalFormat("#,##0.##", DecimalFormatSymbols(GERMAN)).format(grams) + " g"

fun formatLength(centimeters: Double): String =
    DecimalFormat("#,##0.##", DecimalFormatSymbols(GERMAN)).format(centimeters) + " cm"

fun formatEuro(amount: Double): String = NumberFormat.getCurrencyInstance(GERMAN).format(amount)
