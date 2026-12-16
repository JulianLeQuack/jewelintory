package com.jewelintory.app

import android.app.Application
import com.jewelintory.app.data.AppDatabase
import com.jewelintory.app.data.BackupManager
import com.jewelintory.app.data.BackupReminder
import com.jewelintory.app.data.ItemRepository
import com.jewelintory.app.data.PdfExporter
import com.jewelintory.app.data.PhotoStore

class JewelintoryApp : Application() {
    val photos: PhotoStore by lazy { PhotoStore(this) }
    private val database: AppDatabase by lazy { AppDatabase.create(this) }
    val repository: ItemRepository by lazy { ItemRepository(database.itemDao(), photos) }
    val backup: BackupManager by lazy { BackupManager(database, photos) }
    val pdf: PdfExporter by lazy { PdfExporter(photos) }
    val backupReminder: BackupReminder by lazy {
        BackupReminder(getSharedPreferences(BackupReminder.PREFS_NAME, MODE_PRIVATE))
    }
}
