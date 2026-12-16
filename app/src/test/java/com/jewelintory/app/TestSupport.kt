package com.jewelintory.app

import android.os.Looper
import org.robolectric.Shadows.shadowOf

/** Arbeitet den Hauptthread ab, bis [condition] gilt; Room und Dispatchers.IO laufen dabei im Hintergrund weiter. */
fun waitUntil(timeoutMillis: Long = 5_000, condition: () -> Boolean) {
    val deadline = System.currentTimeMillis() + timeoutMillis
    while (!condition()) {
        check(System.currentTimeMillis() < deadline) { "Bedingung nicht rechtzeitig erfüllt" }
        shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(10)
    }
}

/** Gibt laufender Hintergrundarbeit Zeit und arbeitet danach den Hauptthread ab. */
fun settle(millis: Long = 300) {
    Thread.sleep(millis)
    shadowOf(Looper.getMainLooper()).idle()
}
