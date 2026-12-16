package com.jewelintory.app.data

import java.text.Collator
import java.util.Locale

/** Auswahl "Andere": Dann gilt der Text aus dem Freitextfeld darunter. */
const val OTHER_CHOICE = "Andere"

/** Maße eines Artikels. Länge in cm (wie bisher die Kettenlänge), alle anderen in mm, die Ringgröße nach EU-Norm. */
enum class Measure(val label: String, val unit: String, val read: (Item) -> Double?) {
    LENGTH("Länge", "cm", { it.chainLengthCm }),
    WIDTH("Breite", "mm", { it.widthMm }),
    HEIGHT("Höhe", "mm", { it.heightMm }),
    THICKNESS("Dicke", "mm", { it.thicknessMm }),
    DIAMETER("Durchmesser", "mm", { it.diameterMm }),
    RING_SIZE("Ringgröße", "EU", { it.ringSize })
}

/** Gruppe einer Art: bestimmt, welche Maße das Formular anbietet. */
enum class TypeGroup(val measures: List<Measure>) {
    RING(listOf(Measure.RING_SIZE, Measure.DIAMETER, Measure.HEIGHT, Measure.THICKNESS)),
    BANGLE(listOf(Measure.DIAMETER, Measure.HEIGHT, Measure.THICKNESS)),
    CHAIN(listOf(Measure.LENGTH, Measure.WIDTH, Measure.THICKNESS)),
    HOOP(listOf(Measure.DIAMETER, Measure.THICKNESS)),
    PIECE(listOf(Measure.HEIGHT, Measure.WIDTH, Measure.THICKNESS)),
    WATCH(listOf(Measure.DIAMETER, Measure.HEIGHT, Measure.LENGTH)),
    ANY(Measure.entries)
}

private fun names(group: TypeGroup, vararg names: String) = names.map { it to group }

/** Wählbare Schmuckarten mit ihrer Gruppe. */
private val TYPE_GROUPS: Map<String, TypeGroup> = listOf(
    names(
        TypeGroup.RING,
        "Ring", "Bandring", "Beisteckring", "Cocktailring", "Daumenring", "Doppelring", "Drehring", "Ehering",
        "Eternity-Ring", "Freundschaftsring", "Gliederring", "Herrenring", "Kinderring", "Memoirering",
        "Midi-Ring", "Offener Ring", "Partnerring", "Perlenring", "Siegelring", "Solitärring", "Stapelring",
        "Statementring", "Trauring", "Verlobungsring", "Vorsteckring", "Wickelring", "Zehenring"
    ),
    names(
        TypeGroup.BANGLE,
        "Armreif",
        "Armspange",
        "Fußreif",
        "Halsreif",
        "Kinderarmreif",
        "Manschettenarmreif",
        "Oberarmreif"
    ),
    names(
        TypeGroup.CHAIN,
        "Kette", "Ankerkette", "Anhängerkette", "Armband", "Bauchkette", "Bettelarmband", "Brillenkette",
        "Byzantinerkette", "Choker", "Collier", "Erbskette", "Figarokette", "Freundschaftsarmband", "Fußkettchen",
        "Gliederarmband", "Gliederkette", "Haarkette", "Halskette", "Handkette", "Kinderarmband", "Königskette",
        "Kordelkette", "Körperkette", "Kugelkette", "Lariat (Y-Kette)", "Lederarmband", "Namensarmband",
        "Panzerkette", "Perlenarmband", "Perlenkette", "Sautoir", "Schlangenkette", "Singapurkette",
        "Tennisarmband", "Tenniskette", "Uhrenkette", "Venezianerkette"
    ),
    names(TypeGroup.HOOP, "Creole", "Nasenring", "Piercing-Ring", "Septumring"),
    names(
        TypeGroup.PIECE,
        "Amulett", "Anhänger", "Anstecknadel", "Barren", "Bauchnabelpiercing", "Brosche", "Buchstabenanhänger",
        "Charm", "Diadem", "Ear Climber", "Ear Cuff", "Edelstein (lose)", "Gürtelschnalle", "Haarnadel",
        "Haarschmuck", "Haarspange", "Hutnadel", "Kreuzanhänger", "Krawattenklammer", "Krawattennadel",
        "Manschettenknöpfe", "Medaille", "Medaillon", "Münze", "Nasenstecker", "Ohrclip", "Ohrhänger",
        "Ohrklemme", "Ohrring", "Ohrschmuck", "Ohrstecker", "Perle (lose)", "Piercing", "Schlüsselanhänger",
        "Tiara", "Tuchring"
    ),
    names(TypeGroup.WATCH, "Armbanduhr", "Damenuhr", "Herrenuhr", "Taschenuhr", "Uhr"),
    names(TypeGroup.ANY, "Schmuckset")
).flatten().toMap()

private val GERMAN_ORDER = Collator.getInstance(Locale.GERMANY)

/** Alle wählbaren Arten, alphabetisch; "Andere" steht im Drop-down zusätzlich am Ende. */
val JEWELRY_TYPES: List<String> = TYPE_GROUPS.keys.sortedWith(GERMAN_ORDER)

/** Eine Legierung oder ein Material mit Kürzel, wie es Juweliere schreiben. */
data class Alloy(val code: String, val name: String) {
    val label: String get() = "$code · $name"
}

/** Wählbare Legierungen und Materialien; gespeichert wird das Kürzel. */
val ALLOYS: List<Alloy> = listOf(
    Alloy("Au", "Gold"),
    Alloy("GG", "Gelbgold"),
    Alloy("WG", "Weißgold"),
    Alloy("RG", "Rotgold"),
    Alloy("RosG", "Roségold"),
    Alloy("GrG", "Grüngold"),
    Alloy("BiG", "Bicolor-Gold"),
    Alloy("TriG", "Tricolor-Gold"),
    Alloy("Dou", "Doublé (Golddoublé)"),
    Alloy("GF", "Gold-Filled"),
    Alloy("Vg", "Vergoldet"),
    Alloy("AG", "Silber"),
    Alloy("AG925", "Sterlingsilber (925)"),
    Alloy("AG999", "Feinsilber (999)"),
    Alloy("AGv", "Silber vergoldet"),
    Alloy("AGrh", "Silber rhodiniert"),
    Alloy("Vs", "Versilbert"),
    Alloy("Pt", "Platin"),
    Alloy("Pd", "Palladium"),
    Alloy("Rh", "Rhodiniert"),
    Alloy("St", "Stahl / Edelstahl"),
    Alloy("Ti", "Titan"),
    Alloy("Ta", "Tantal"),
    Alloy("W", "Wolfram / Wolframcarbid"),
    Alloy("Co", "Kobalt-Chrom"),
    Alloy("Zr", "Zirkonium"),
    Alloy("Cu", "Kupfer"),
    Alloy("Ms", "Messing"),
    Alloy("Bz", "Bronze"),
    Alloy("Ns", "Neusilber / Alpaka"),
    Alloy("Sn", "Zinn"),
    Alloy("Al", "Aluminium"),
    Alloy("Fe", "Eisen"),
    Alloy("Le", "Leder"),
    Alloy("Hz", "Holz"),
    Alloy("Ke", "Keramik"),
    Alloy("Gl", "Glas"),
    Alloy("Ks", "Kunststoff / Harz"),
    Alloy("Tx", "Textil / Kordel")
)

private fun String.norm(): String = trim().lowercase(Locale.ROOT)

/** "Ohrringe" und "Ketten" treffen "Ohrring" und "Kette": Mehrzahl alter Freitext-Einträge zählt mit. */
private fun sameWord(text: String, name: String): Boolean {
    val t = text.norm()
    val n = name.norm()
    return t == n || t == n + "e" || t == n + "n" || t == n + "en" || t == n + "s"
}

/** Art aus der Liste in ihrer Schreibweise, oder null, wenn der Text keine wählbare Art ist. */
fun canonicalType(text: String): String? = JEWELRY_TYPES.firstOrNull { sameWord(text, it) }

/** Maße, die das Formular für diese Art anbietet. Leer, "Andere" und unbekannt: alle. */
fun measuresFor(type: String): List<Measure> =
    canonicalType(type)?.let { TYPE_GROUPS.getValue(it).measures } ?: Measure.entries

/** Legierung zu Kürzel, Name oder Beschriftung ("GG", "Gelbgold", "GG · Gelbgold"), ohne Groß-/Kleinschreibung. */
fun findAlloy(text: String): Alloy? {
    val t = text.norm()
    if (t.isEmpty()) return null
    return ALLOYS.firstOrNull { t == it.code.norm() || t == it.name.norm() || t == it.label.norm() }
}

/** Anzeige einer gespeicherten Legierung: "GG · Gelbgold", Freitext unverändert. */
fun alloyLabel(stored: String): String = findAlloy(stored)?.label ?: stored.trim()

/**
 * Vorschläge zum eingetippten Text: genauer Treffer zuerst, dann Einträge, die so beginnen ("Oh" → Ohrclip,
 * Ohrring …), dann Treffer am Anfang eines späteren Wortes ("Offener Ring"), zuletzt mitten im Wort ("Ohrring"
 * für "ring"). Leer: alle. Innerhalb einer Stufe bleibt die Reihenfolge der Liste.
 */
fun suggest(options: List<String>, typed: String): List<String> {
    val t = typed.norm()
    if (t.isEmpty()) return options
    val words = Regex("[\\s(/·-]+")
    fun rank(option: String): Int {
        val o = option.norm()
        return when {
            o == t -> 0
            o.startsWith(t) -> 1
            o.split(words).any { it.startsWith(t) } -> 2
            else -> 3
        }
    }
    return options.filter { it.norm().contains(t) }.sortedBy(::rank)
}

/** Feingehalt zu Gold-Karat, z. B. 14 → 585 (Promille, wie im Schmuck gestempelt). */
fun finenessForKarat(karat: Int): Int = when (karat) {
    8 -> 333
    9 -> 375
    10 -> 417
    14 -> 585
    18 -> 750
    22 -> 916
    24 -> 999
    else -> Math.round(karat * 1000.0 / MAX_KARAT).toInt()
}
