package com.jewelintory.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "items")
data class Item(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Dateiname im Foto-Verzeichnis der App, nicht der volle Pfad. */
    val photoFile: String? = null,
    val name: String = "",
    /** Freitext, z. B. "Kette" oder "Ring". */
    val type: String = "",
    val alloy: String = "",
    /** Gewicht immer in Gramm normalisiert; [weightUnit] bestimmt nur, wie es eingegeben und angezeigt wird. */
    val weightGrams: Double? = null,
    val weightUnit: String = WEIGHT_UNIT_G,
    val chainLengthCm: Double? = null,
    val stones: String = "",
    val karat: Int? = null,
    val origin: String = "",
    val value: Double? = null,
    val createdAt: Long = System.currentTimeMillis()
)

const val MAX_KARAT = 24
const val WEIGHT_UNIT_G = "g"
const val WEIGHT_UNIT_CT = "ct"
val WEIGHT_UNITS = listOf(WEIGHT_UNIT_G, WEIGHT_UNIT_CT)
