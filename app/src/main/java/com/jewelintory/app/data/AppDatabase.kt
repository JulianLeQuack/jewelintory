package com.jewelintory.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Fügt Name, Art und Gewichtseinheit hinzu; bestehende Artikel behalten alle Daten und bekommen leere Texte. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE items ADD COLUMN name TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE items ADD COLUMN type TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE items ADD COLUMN weightUnit TEXT NOT NULL DEFAULT 'g'")
    }
}

/** Fügt die Maße hinzu; bestehende Artikel behalten alle Daten, neue Maße sind leer. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        listOf("widthMm", "heightMm", "thicknessMm", "diameterMm", "ringSize").forEach {
            db.execSQL("ALTER TABLE items ADD COLUMN $it REAL")
        }
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE items_new (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, photoFile TEXT, name TEXT NOT NULL,
                type TEXT NOT NULL, alloy TEXT NOT NULL, weightGrams REAL, weightUnit TEXT NOT NULL,
                chainLengthCm REAL, widthMm REAL, heightMm REAL, thicknessMm REAL, diameterMm REAL,
                ringSize REAL, stones TEXT NOT NULL, karat INTEGER, origin TEXT NOT NULL,
                valueCents INTEGER, createdAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT INTO items_new SELECT id, photoFile, name, type, alloy, weightGrams, weightUnit,
                chainLengthCm, widthMm, heightMm, thicknessMm, diameterMm, ringSize, stones, karat,
                origin, NULL, createdAt FROM items
            """.trimIndent()
        )
        // Wie beim JSON-Import dezimal runden, damit z. B. 1,005 € zu 101 Cent wird.
        db.compileStatement("UPDATE items_new SET valueCents = ? WHERE id = ?").use { update ->
            db.query("SELECT id, value FROM items WHERE value IS NOT NULL").use { rows ->
                while (rows.moveToNext()) {
                    val cents = java.math.BigDecimal.valueOf(rows.getDouble(1))
                        .movePointRight(2)
                        .setScale(0, java.math.RoundingMode.HALF_UP)
                        .longValueExact()
                    update.bindLong(1, cents)
                    update.bindLong(2, rows.getLong(0))
                    update.executeUpdateDelete()
                }
            }
        }
        db.execSQL("DROP TABLE items")
        db.execSQL("ALTER TABLE items_new RENAME TO items")
    }
}

@Database(entities = [Item::class], version = 4, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun itemDao(): ItemDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "jewelintory.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()
    }
}
