package com.jewelintory.app.data

import android.content.SharedPreferences
import java.util.concurrent.TimeUnit

/**
 * Wöchentliche Erinnerung an eine Sicherung. Gespeichert wird nur ein Zeitpunkt: die letzte erfolgreiche
 * Sicherung oder das letzte "Später". Beim allerersten Aufruf beginnt die Frist, damit eine neue Installation
 * nicht sofort erinnert.
 */
class BackupReminder(private val prefs: SharedPreferences, private val now: () -> Long = System::currentTimeMillis) {
    /** Fällig, wenn es Artikel gibt und der letzte Zeitpunkt mindestens 7 Tage zurückliegt (oder in der Zukunft). */
    fun isDue(hasItems: Boolean): Boolean {
        val last = prefs.getLong(KEY_LAST, NEVER)
        if (last == NEVER) {
            mark()
            return false
        }
        val elapsed = now() - last
        // Eine zurückgestellte Uhr soll die Erinnerung nicht für lange Zeit abschalten.
        return hasItems && (elapsed >= INTERVAL_MILLIS || elapsed < 0)
    }

    /** Nach einer erfolgreichen Sicherung oder "Später": die nächste Erinnerung frühestens in 7 Tagen. */
    fun mark() {
        prefs.edit().putLong(KEY_LAST, now()).apply()
    }

    companion object {
        const val PREFS_NAME = "backup_reminder"
        const val KEY_LAST = "last_backup_or_postpone"
        val INTERVAL_MILLIS = TimeUnit.DAYS.toMillis(7)
        private const val NEVER = -1L
    }
}
