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
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MigrationTest {
    @Test
    fun `Migration von Version 1 behaelt Artikel und setzt Name, Art und Einheit`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-test.db"
        context.deleteDatabase(name)
        // Datenbank im Zustand von Version 1 (Release v1.0.4).
        context.getDatabasePath(name).parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name), null).use { old ->
            old.execSQL(
                "CREATE TABLE items (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, photoFile TEXT, " +
                    "alloy TEXT NOT NULL, weightGrams REAL, chainLengthCm REAL, stones TEXT NOT NULL, " +
                    "karat INTEGER, origin TEXT NOT NULL, value REAL, createdAt INTEGER NOT NULL)"
            )
            old.execSQL(
                "INSERT INTO items VALUES (1, 'a.jpg', 'Gold', 5.5, NULL, 'Diamant', 18, 'Wien', 1200.0, 42)"
            )
            old.version = 1
        }
        val db = Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            name
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build()
        try {
            val item = db.itemDao().getAll().single()
            assertEquals(120000L, item.valueCents)
            assertEquals("Gold", item.alloy)
            assertEquals(5.5, item.weightGrams!!, 0.0)
            assertEquals("a.jpg", item.photoFile)
            assertEquals(42L, item.createdAt)
            assertEquals("", item.name)
            assertEquals("", item.type)
            assertEquals("g", item.weightUnit)
            assertNull(item.diameterMm)
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test
    fun `Migration von Version 2 behaelt Artikel und ergaenzt leere Masse`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-test-2.db"
        context.deleteDatabase(name)
        // Datenbank im Zustand von Version 2 (Name, Art, Gewichtseinheit).
        context.getDatabasePath(name).parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name), null).use { old ->
            old.execSQL(
                "CREATE TABLE items (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, photoFile TEXT, " +
                    "alloy TEXT NOT NULL, weightGrams REAL, chainLengthCm REAL, stones TEXT NOT NULL, " +
                    "karat INTEGER, origin TEXT NOT NULL, value REAL, createdAt INTEGER NOT NULL, " +
                    "name TEXT NOT NULL DEFAULT '', type TEXT NOT NULL DEFAULT '', " +
                    "weightUnit TEXT NOT NULL DEFAULT 'g')"
            )
            old.execSQL(
                "INSERT INTO items VALUES (1, NULL, 'Gold', 2.0, 45.0, '', 14, 'Wien', 300.0, 7, " +
                    "'Omas Kette', 'Ketten', 'ct')"
            )
            old.version = 2
        }
        val db = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
            .build()
        try {
            val item = db.itemDao().getAll().single()
            assertEquals("Omas Kette", item.name)
            assertEquals("Ketten", item.type)
            assertEquals("ct", item.weightUnit)
            assertEquals(45.0, item.chainLengthCm!!, 0.0)
            assertNull(item.widthMm)
            assertNull(item.heightMm)
            assertNull(item.thicknessMm)
            assertNull(item.diameterMm)
            assertNull(item.ringSize)
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }
}
