package com.jewelintory.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "items")
data class Item(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Dateiname im Foto-Verzeichnis der App, nicht der volle Pfad. */
    val photoFile: String? = null,
    val alloy: String = "",
    val weightGrams: Double? = null,
    val chainLengthCm: Double? = null,
    val stones: String = "",
    val karat: Int? = null,
    val origin: String = "",
    val value: Double? = null,
    val createdAt: Long = System.currentTimeMillis()
)

const val MAX_KARAT = 24
