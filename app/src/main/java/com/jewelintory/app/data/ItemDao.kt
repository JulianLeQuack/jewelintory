package com.jewelintory.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ItemDao {
    @Query("SELECT * FROM items ORDER BY createdAt DESC, id DESC")
    abstract fun observeAll(): Flow<List<Item>>

    @Query("SELECT * FROM items ORDER BY id")
    abstract suspend fun getAll(): List<Item>

    @Query("SELECT * FROM items WHERE id = :id")
    abstract suspend fun get(id: Long): Item?

    /** Legt neu an (id 0) oder aktualisiert in place, ohne die Zeile zu löschen. */
    @Upsert
    abstract suspend fun upsert(item: Item)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(items: List<Item>)

    @Query("DELETE FROM items WHERE id = :id")
    abstract suspend fun delete(id: Long)

    @Query("DELETE FROM items")
    abstract suspend fun deleteAll()

    @Transaction
    open suspend fun replaceAll(items: List<Item>) {
        deleteAll()
        insertAll(items)
    }
}
