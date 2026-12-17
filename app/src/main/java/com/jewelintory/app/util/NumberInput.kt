package com.jewelintory.app.util

/**
 * Bereinigt getippten oder eingefügten Text eines Zahlenfelds: nur Ziffern und höchstens ein Dezimalkomma.
 * Tausenderpunkte zeigt das Feld nur an ([groupThousands]), im Text stehen sie nie. Ein Punkt gilt deshalb als
 * Komma ("12.5" → "12,5"), außer der Text enthält schon ein Komma oder mehrere Punkte: Dann sind die Punkte
 * Tausenderpunkte ("1.234,5" → "1234,5", "1.234.567" → "1234567"). Ohne [decimals] bleiben nur Ziffern.
 */
fun validNumberEdit(text: String, decimals: Boolean): Boolean {
    val raw = text.trim().removeSuffix("€").trimEnd()
    if (raw.isEmpty()) return text.isEmpty()
    if (!decimals) return raw.all { it in '0'..'9' }
    return raw.matches(Regex("""[0-9]*[.,]?[0-9]*""")) ||
        raw.matches(Regex("""[0-9]{1,3}([. ][0-9]{3})+(,[0-9]*)?"""))
}

fun normalizeNumberInput(text: String, decimals: Boolean = true): String {
    val kept = text.filter { it.isDigit() || (decimals && (it == ',' || it == '.')) }
    val unified = when {
        ',' in kept -> kept.replace(".", "")
        kept.count { it == '.' } > 1 -> kept.replace(".", "")
        else -> kept.replace('.', ',')
    }
    val comma = unified.indexOf(',')
    return if (comma < 0) unified else unified.substring(0, comma + 1) + unified.substring(comma + 1).replace(",", "")
}

/**
 * Anzeige mit Tausenderpunkten ("1234567,5" → "1.234.567,5") und die Zuordnung der Cursorpositionen:
 * [toShown] von Position im Text zu Position in der Anzeige, [toRaw] umgekehrt. Ein Cursor vor einer Ziffer
 * steht in der Anzeige hinter dem Punkt davor.
 */
class GroupedNumber(val shown: String, val toShown: IntArray, val toRaw: IntArray)

fun groupThousands(raw: String): GroupedNumber {
    val intEnd = raw.indexOf(',').let { if (it < 0) raw.length else it }
    val out = StringBuilder()
    val toShown = IntArray(raw.length + 1)
    val toRaw = mutableListOf<Int>()
    raw.forEachIndexed { i, c ->
        if (i in 1 until intEnd && (intEnd - i) % 3 == 0 && raw[i - 1].isDigit()) {
            toRaw += i
            out.append('.')
        }
        toShown[i] = out.length
        toRaw += i
        out.append(c)
    }
    toShown[raw.length] = out.length
    toRaw += raw.length
    return GroupedNumber(out.toString(), toShown, toRaw.toIntArray())
}
