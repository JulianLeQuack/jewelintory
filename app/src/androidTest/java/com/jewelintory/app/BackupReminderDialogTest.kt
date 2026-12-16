package com.jewelintory.app

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.jewelintory.app.data.BackupReminder
import com.jewelintory.app.data.Item
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Wöchentliche Erinnerung an eine Sicherung als Dialog beim App-Start. */
class BackupReminderDialogTest {
    @get:Rule
    val env = AppTestRule()
    private val compose get() = env.compose

    @Before
    fun seed() = runBlocking { app.repository.save(Item(name = "Omas Kette"), null) }

    private fun lastBackupDaysAgo(days: Long) {
        val time = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days)
        reminderPrefs().edit().putLong(BackupReminder.KEY_LAST, time).commit()
    }

    private fun markedJustNow(): Boolean {
        val last = reminderPrefs().getLong(BackupReminder.KEY_LAST, 0)
        return System.currentTimeMillis() - last < TimeUnit.MINUTES.toMillis(1)
    }

    @Test
    fun nachEinerWocheErscheintDialogUndSpaeterSchiebtAuf() {
        lastBackupDaysAgo(8)
        env.launch()
        compose.waitUntilExists(hasText("Sicherung empfohlen"))
        compose.onNodeWithText("Später").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Sicherung empfohlen").fetchSemanticsNodes().isEmpty() }
        assertTrue("Später speichert keinen neuen Zeitpunkt", markedJustNow())
    }

    @Test
    fun jetztExportierenSichertUndSetztDieFristZurueck() {
        lastBackupDaysAgo(8)
        val backup = sharedFile("erinnerung.json").apply { delete() }
        stubExternalAction(Intent.ACTION_CREATE_DOCUMENT) { okWithData(Uri.fromFile(backup)) }
        env.launch()
        compose.waitUntilExists(hasText("Sicherung empfohlen"))
        compose.onNodeWithText("Jetzt exportieren").performClick()
        compose.waitUntilExists(hasText("1 Artikel exportiert"))
        compose.onAllNodesWithText("Sicherung empfohlen").assertCountEquals(0)
        assertTrue("Sicherungsdatei fehlt", backup.isFile)
        assertTrue("Export speichert keinen neuen Zeitpunkt", markedJustNow())
    }

    @Test
    fun innerhalbEinerWocheKeinDialog() {
        lastBackupDaysAgo(6)
        env.launch()
        compose.waitUntilExists(hasText("Omas Kette"))
        compose.waitForIdle()
        compose.onAllNodesWithText("Sicherung empfohlen").assertCountEquals(0)
    }
}
