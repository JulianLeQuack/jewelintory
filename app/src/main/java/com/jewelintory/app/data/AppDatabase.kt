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

@Database(entities = [Item::class], version = 3, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun itemDao(): ItemDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "jewelintory.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
    }
}
