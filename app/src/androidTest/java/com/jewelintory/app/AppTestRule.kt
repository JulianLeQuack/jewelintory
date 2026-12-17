package com.jewelintory.app

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.isInternal
import androidx.test.espresso.intent.rule.IntentsRule
import com.jewelintory.app.data.BackupReminder
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.hamcrest.Matcher
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.not
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement

/** Zugriff auf die laufende App im Testprozess. */
val app: JewelintoryApp
    get() = ApplicationProvider.getApplicationContext<Context>() as JewelintoryApp

/**
 * Gemeinsame Testumgebung: leert Datenbank und Fotos vor jedem Test, bringt Espresso-Intents mit
 * und startet [MainActivity] erst auf Aufruf von [launch], damit Tests vorher Daten anlegen können.
 */
class AppTestRule : TestRule {
    val compose: ComposeTestRule = createEmptyComposeRule()
    private var scenario: ActivityScenario<MainActivity>? = null

    fun launch() {
        scenario?.close()
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    override fun apply(base: Statement, description: Description): Statement {
        val clean = object : TestRule {
            override fun apply(base: Statement, description: Description) = object : Statement() {
                override fun evaluate() {
                    wipe()
                    try {
                        base.evaluate()
                    } finally {
                        scenario?.close()
                        wipe()
                    }
                }
            }
        }
        return RuleChain.outerRule(IntentsRule()).around(compose).around(clean).apply(base, description)
    }

    private fun wipe() = runBlocking {
        app.repository.items.first().forEach { app.repository.delete(it) }
        app.photos.clearAll()
        // Frische Frist für die Sicherungs-Erinnerung: Ohne eigenen Zeitpunkt erscheint der Dialog nicht.
        reminderPrefs().edit().clear().commit()
    }
}

fun reminderPrefs(): SharedPreferences = app.getSharedPreferences(BackupReminder.PREFS_NAME, Context.MODE_PRIVATE)

/** Wählt im offenen Drop-down-Menü den Eintrag [option] (nicht gleichnamigen Text in der Liste dahinter). */
fun ComposeTestRule.pickFromMenu(option: String) {
    // Lange Menüs (z. B. Arten) scrollen; der Eintrag muss sichtbar sein, sonst trifft der Klick daneben.
    onNode(hasText(option) and hasAnyAncestor(isPopup())).performScrollTo().performClick()
}

/** Tippt [typed] in ein Drop-down mit Suche und wählt dann [option] aus den Vorschlägen. */
fun ComposeTestRule.choose(label: String, typed: String, option: String) {
    onNodeWithText(label).performScrollTo().performTextInput(typed)
    pickFromMenu(option)
}

/** Labels der Pflichtfelder im Formular. */
const val NAME_LABEL = "Name * (z. B. Omas Perlenkette)"
const val TYPE_LABEL = "Art * (tippen zum Suchen)"
const val ALLOY_LABEL = "Legierung (z. B. GG, AG, Pt)"

/** Füllt die Pflichtfelder Name und Art aus. */
fun ComposeTestRule.fillRequired(name: String, typed: String = "Ring", type: String = "Ring") {
    fill(NAME_LABEL, name)
    choose(TYPE_LABEL, typed, type)
}

/** Antwortet auf alle Intents mit [action] (Kamera, Galerie, Dateidialoge), ohne eine andere App zu starten. */
fun stubExternal(action: Matcher<Intent>, respond: (Intent) -> Instrumentation.ActivityResult) {
    Intents.intending(allOf(action, not(isInternal()))).respondWithFunction(respond)
}

fun stubExternalAction(action: String, respond: (Intent) -> Instrumentation.ActivityResult) =
    stubExternal(hasAction(action), respond)

fun okWithData(uri: Uri): Instrumentation.ActivityResult =
    Instrumentation.ActivityResult(Activity.RESULT_OK, Intent().setData(uri))

fun outputUri(intent: Intent): Uri =
    requireNotNull(IntentCompat.getParcelableExtra(intent, "output", Uri::class.java)) { "EXTRA_OUTPUT fehlt" }

fun contentUri(file: File): Uri {
    val context = ApplicationProvider.getApplicationContext<Context>()
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

/** Legt eine Datei im freigegebenen Cache-Verzeichnis ("capture/") ab, das der FileProvider der App ausliefert. */
fun sharedFile(name: String): File {
    val context = ApplicationProvider.getApplicationContext<Context>()
    return File(context.cacheDir, "capture").apply { mkdirs() }.resolve(name)
}

/**
 * Echtes JPEG im Querformat (3000 x 2000), mit EXIF-Drehung 90°: Nach dem Import muss es hochkant und
 * höchstens 1280 px lang sein. Das prüft die echte Bitmap-Verarbeitung, die Robolectric nur vortäuscht.
 */
fun writeTestJpeg(
    file: File,
    width: Int = 3000,
    height: Int = 2000,
    exifOrientation: Int = ExifInterface.ORIENTATION_ROTATE_90
) {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(Color.rgb(20, 90, 50))
    canvas.drawRect(0f, 0f, width / 2f, height / 2f, Paint().apply { color = Color.rgb(212, 175, 55) })
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
    bitmap.recycle()
    ExifInterface(file.absolutePath).apply {
        setAttribute(ExifInterface.TAG_ORIENTATION, exifOrientation.toString())
        saveAttributes()
    }
}

/** Scrollt zum Feld mit diesem Label und tippt den Text ein. */
fun ComposeTestRule.fill(label: String, text: String) {
    onNodeWithText(label).performScrollTo().performTextInput(text)
}

/**
 * Wartet, bis ein passendes Element im Baum steht (Speichern, Import und Navigation laufen asynchron).
 * Bei Zeitüberschreitung steht der aktuelle Semantik-Baum in der Fehlermeldung, damit CI-Logs reichen.
 */
fun ComposeTestRule.waitUntilExists(matcher: SemanticsMatcher, timeoutMillis: Long = 20_000) {
    try {
        waitUntil(timeoutMillis) { onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    } catch (e: ComposeTimeoutException) {
        // ComposeTimeoutException ist kein Exception, sondern ein Throwable: ohne diesen Fang fehlte der Baum im Log.
        val tree = onRoot(useUnmergedTree = true).printToString()
        throw AssertionError("Nicht gefunden: ${matcher.description}\n$tree", e)
    }
}
