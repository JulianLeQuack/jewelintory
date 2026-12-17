package com.jewelintory.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.jewelintory.app.data.AppDatabase
import com.jewelintory.app.data.MIGRATION_1_2
import com.jewelintory.app.data.MIGRATION_2_3
import com.jewelintory.app.data.MIGRATION_3_4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Dasselbe wie der Robolectric-Test, aber mit dem echten SQLite und der echten Room-Schemaprüfung des Geräts. */
class MigrationInstrumentedTest {
    @Test
    fun migrationVonVersion1BehaeltArtikelUndErgaenztNameArtUndEinheit() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-emulator-test.db"
        context.deleteDatabase(name)
        context.getDatabasePath(name).parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name), null).use { old ->
            old.execSQL(
                "CREATE TABLE items (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, photoFile TEXT, " +
                    "alloy TEXT NOT NULL, weightGrams REAL, chainLengthCm REAL, stones TEXT NOT NULL, " +
                    "karat INTEGER, origin TEXT NOT NULL, value REAL, createdAt INTEGER NOT NULL)"
            )
            old.execSQL("INSERT INTO items VALUES (1, 'a.jpg', 'Gold', 5.5, NULL, 'Diamant', 18, 'Wien', 1200.0, 42)")
            old.version = 1
        }
        val db = Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            name
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build()
        try {
            val item = db.itemDao().getAll().single()
            assertEquals("Gold", item.alloy)
            assertEquals(5.5, item.weightGrams!!, 0.0)
            assertEquals("a.jpg", item.photoFile)
            assertEquals("", item.name)
            assertEquals("", item.type)
            assertEquals("g", item.weightUnit)
            assertNull(item.diameterMm)
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }
}
