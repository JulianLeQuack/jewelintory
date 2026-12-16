package com.jewelintory.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.jewelintory.app.data.BackupReminder
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupReminderTest {
    private var now = 1_000_000_000_000L
    private lateinit var reminder: BackupReminder
    private val day = TimeUnit.DAYS.toMillis(1)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences(BackupReminder.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        reminder = BackupReminder(prefs) { now }
    }

    @Test
    fun `erster Start erinnert nicht sofort, sondern nach 7 Tagen`() {
        assertFalse(reminder.isDue(hasItems = true))
        now += 7 * day - 1
        assertFalse(reminder.isDue(hasItems = true))
        now += 1
        assertTrue(reminder.isDue(hasItems = true))
    }

    @Test
    fun `ohne Artikel keine Erinnerung`() {
        reminder.isDue(hasItems = false)
        now += 30 * day
        assertFalse(reminder.isDue(hasItems = false))
    }

    @Test
    fun `Sicherung oder Spaeter schiebt die naechste Erinnerung um 7 Tage`() {
        reminder.isDue(hasItems = true)
        now += 8 * day
        assertTrue(reminder.isDue(hasItems = true))
        reminder.mark()
        assertFalse(reminder.isDue(hasItems = true))
        now += 6 * day
        assertFalse(reminder.isDue(hasItems = true))
        now += day
        assertTrue(reminder.isDue(hasItems = true))
    }

    @Test
    fun `zurueckgestellte Uhr schaltet die Erinnerung nicht ab`() {
        reminder.isDue(hasItems = true)
        now -= day
        assertTrue(reminder.isDue(hasItems = true))
    }
}
