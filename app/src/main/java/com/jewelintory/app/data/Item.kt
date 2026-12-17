package com.jewelintory.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "items")
data class Item(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Dateiname im Foto-Verzeichnis der App, nicht der volle Pfad. */
    val photoFile: String? = null,
    val name: String = "",
    /** Art aus der Liste ([JEWELRY_TYPES]) oder bei "Andere" der eigene Text. */
    val type: String = "",
    /** Kürzel aus [ALLOYS] (z. B. "GG") oder bei "Andere" der eigene Text. */
    val alloy: String = "",
    /** Gewicht immer in Gramm normalisiert; [weightUnit] bestimmt nur, wie es eingegeben und angezeigt wird. */
    val weightGrams: Double? = null,
    val weightUnit: String = WEIGHT_UNIT_G,
    /** Länge in cm, z. B. einer Kette oder eines Armbands (Spaltenname aus Version 1). */
    val chainLengthCm: Double? = null,
    val widthMm: Double? = null,
    val heightMm: Double? = null,
    val thicknessMm: Double? = null,
    val diameterMm: Double? = null,
    /** Ringgröße nach EU-Norm (Innenumfang in mm), z. B. 54. */
    val ringSize: Double? = null,
    val stones: String = "",
    val karat: Int? = null,
    val origin: String = "",
    val valueCents: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    val value: Double? get() = valueCents?.let { it / 100.0 }
}

fun List<Item>.totalEuro(): java.math.BigDecimal =
    sumOf { java.math.BigDecimal.valueOf(it.valueCents ?: 0L, 2) }

const val MAX_KARAT = 24
const val WEIGHT_UNIT_G = "g"
const val WEIGHT_UNIT_CT = "ct"
val WEIGHT_UNITS = listOf(WEIGHT_UNIT_G, WEIGHT_UNIT_CT)
