package com.jewelintory.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class ItemRepository(private val dao: ItemDao, private val photos: PhotoStore) {
    val items: Flow<List<Item>> = dao.observeAll()

    suspend fun get(id: Long): Item? = dao.get(id)

    /** Speichert den Artikel; war vorher ein anderes Foto hinterlegt, wird dessen Datei gelöscht. */
    suspend fun save(item: Item, previousPhoto: String?): Long {
        val id = dao.upsert(item)
        if (previousPhoto != null && previousPhoto != item.photoFile) {
            withContext(Dispatchers.IO) { photos.delete(previousPhoto) }
        }
        return id
    }

    suspend fun delete(item: Item) {
        dao.delete(item.id)
        withContext(Dispatchers.IO) { photos.delete(item.photoFile) }
    }
}
