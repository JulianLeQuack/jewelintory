package com.jewelintory.app.ui

import android.os.Bundle
import com.jewelintory.app.data.Item
import com.jewelintory.app.data.MAX_KARAT
import com.jewelintory.app.data.Measure
import com.jewelintory.app.data.OTHER_CHOICE
import com.jewelintory.app.data.WEIGHT_UNIT_G
import com.jewelintory.app.data.canonicalType
import com.jewelintory.app.data.findAlloy
import com.jewelintory.app.data.measuresFor
import com.jewelintory.app.util.gramsToWeight
import com.jewelintory.app.util.toDecimalOrNull
import com.jewelintory.app.util.toInputText
import com.jewelintory.app.util.weightToGrams

/** Eingaben als Text. Art und Legierung sind der Text im Drop-down; bei "Andere" gilt der Freitext darunter. */
data class EditForm(
    val photoFile: String? = null,
    val name: String = "",
    val type: String = "",
    val otherType: String = "",
    val alloy: String = "",
    val otherAlloy: String = "",
    val weight: String = "",
    val weightUnit: String = WEIGHT_UNIT_G,
    val measures: Map<Measure, String> = emptyMap(),
    val stones: String = "",
    val karat: String = "",
    val origin: String = "",
    val value: String = ""
) {
    fun withUnit(unit: String): EditForm {
        val number = weight.toDecimalOrNull() ?: return copy(weightUnit = unit)
        val converted = gramsToWeight(weightToGrams(number, weightUnit), unit)
        return if (converted.isFinite()) copy(weight = converted.toInputText(), weightUnit = unit) else this
    }

    val typeIsOther: Boolean get() = isOther(type)
    val alloyIsOther: Boolean get() = isOther(alloy)

    fun measure(m: Measure): String = measures[m].orEmpty()

    fun withMeasure(m: Measure, text: String): EditForm = copy(measures = measures + (m to text))

    /** Maße im Formular: die der gewählten Art, dazu alle bereits ausgefüllten, damit nichts verdeckt wird. */
    val shownMeasures: List<Measure>
        get() {
            val forType = measuresFor(if (isOther(type)) "" else type)
            return forType + Measure.entries.filter { it !in forType && measure(it).isNotBlank() }
        }
}

data class EditErrors(
    val name: Boolean = false,
    val type: Boolean = false,
    val otherType: Boolean = false,
    val alloy: Boolean = false,
    val weight: Boolean = false,
    val measures: Set<Measure> = emptySet(),
    val karat: Boolean = false,
    val value: Boolean = false
) {
    val any: Boolean
        get() = name || type || otherType || alloy || weight || measures.isNotEmpty() || karat || value
}

internal fun isOther(text: String) = text.trim().equals(OTHER_CHOICE, ignoreCase = true)

/** Prüft das Formular. Gibt den fertigen Artikel zurück oder die Fehler. Name und Art sind Pflicht. */
fun EditForm.validate(base: Item): Pair<Item?, EditErrors> {
    val weightValue = weight.toDecimalOrNull()
    val measureValues = Measure.entries.associateWith { measure(it).toDecimalOrNull() }
    val valueValue = try {
        value.replace(',', '.').toBigDecimalOrNull()?.movePointRight(2)?.longValueExact()?.takeIf { it >= 0 }
    } catch (_: ArithmeticException) {
        null
    }
    val karatValue = karat.trim().toIntOrNull()
    val typeValue = if (isOther(type)) otherType.trim() else canonicalType(type)
    val alloyValue = when {
        alloy.isBlank() -> ""
        isOther(alloy) -> otherAlloy.trim()
        else -> findAlloy(alloy)?.code
    }
    val errors = EditErrors(
        name = name.isBlank(),
        type = !isOther(type) && typeValue == null,
        otherType = isOther(type) && typeValue.isNullOrEmpty(),
        alloy = alloyValue == null,
        weight = weight.isNotBlank() && weightValue == null,
        measures = Measure.entries.filter { measure(it).isNotBlank() && measureValues[it] == null }.toSet(),
        karat = karat.isNotBlank() && (karatValue == null || karatValue !in 1..MAX_KARAT),
        value = value.isNotBlank() && valueValue == null
    )
    if (errors.any) return null to errors
    val item = base.copy(
        photoFile = photoFile,
        name = name.trim(),
        type = typeValue.orEmpty(),
        alloy = alloyValue.orEmpty(),
        weightGrams = weightValue?.let { weightToGrams(it, weightUnit) },
        weightUnit = weightUnit,
        chainLengthCm = measureValues[Measure.LENGTH],
        widthMm = measureValues[Measure.WIDTH],
        heightMm = measureValues[Measure.HEIGHT],
        thicknessMm = measureValues[Measure.THICKNESS],
        diameterMm = measureValues[Measure.DIAMETER],
        ringSize = measureValues[Measure.RING_SIZE],
        stones = stones.trim(),
        karat = karatValue,
        origin = origin.trim(),
        valueCents = valueValue
    )
    return item to errors
}

/** Formular zu einem gespeicherten Artikel. Art oder Legierung außerhalb der Liste erscheinen als "Andere". */
fun Item.toEditForm(): EditForm {
    val listedType = canonicalType(type)
    val listedAlloy = findAlloy(alloy)
    return EditForm(
        photoFile = photoFile,
        name = name,
        type = listedType ?: if (type.isBlank()) "" else OTHER_CHOICE,
        otherType = if (listedType == null) type.trim() else "",
        alloy = listedAlloy?.label ?: if (alloy.isBlank()) "" else OTHER_CHOICE,
        otherAlloy = if (listedAlloy == null) alloy.trim() else "",
        weight = weightGrams?.let { gramsToWeight(it, weightUnit) }.toInputText(),
        weightUnit = weightUnit,
        measures = Measure.entries.mapNotNull { m -> m.read(this)?.let { m to it.toInputText() } }.toMap(),
        stones = stones,
        karat = karat?.toString().orEmpty(),
        origin = origin,
        value = valueCents?.let { java.math.BigDecimal.valueOf(it, 2).stripTrailingZeros().toPlainString() }
            ?.replace('.', ',').orEmpty()
    )
}

/** Bleibt bei Neuaufbau und Prozess-Tod erhalten, damit Eingaben und Fotos nicht verloren gehen. */
internal const val KEY_FORM = "form"

internal fun EditForm.toBundle(): Bundle = Bundle().apply {
    putString("photoFile", photoFile)
    putString("name", name)
    putString("type", type)
    putString("otherType", otherType)
    putString("alloy", alloy)
    putString("otherAlloy", otherAlloy)
    putString("weight", weight)
    putString("weightUnit", weightUnit)
    measures.forEach { (m, text) -> putString("measure_${m.name}", text) }
    putString("stones", stones)
    putString("karat", karat)
    putString("origin", origin)
    putString("value", value)
}

internal fun Bundle.toEditForm(): EditForm = EditForm(
    photoFile = getString("photoFile"),
    name = getString("name").orEmpty(),
    type = getString("type").orEmpty(),
    otherType = getString("otherType").orEmpty(),
    alloy = getString("alloy").orEmpty(),
    otherAlloy = getString("otherAlloy").orEmpty(),
    weight = getString("weight").orEmpty(),
    weightUnit = getString("weightUnit") ?: WEIGHT_UNIT_G,
    measures = Measure.entries.mapNotNull { m -> getString("measure_${m.name}")?.let { m to it } }.toMap(),
    stones = getString("stones").orEmpty(),
    karat = getString("karat").orEmpty(),
    origin = getString("origin").orEmpty(),
    value = getString("value").orEmpty()
)
