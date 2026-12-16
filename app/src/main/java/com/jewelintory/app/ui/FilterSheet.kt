package com.jewelintory.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.jewelintory.app.data.ItemFilter
import com.jewelintory.app.data.MAX_KARAT
import com.jewelintory.app.util.toDecimalOrNull
import com.jewelintory.app.util.toInputText

/** Eingaben im Filter-Sheet als Text, wie sie in den Feldern stehen. */
data class FilterForm(
    val name: String = "",
    val type: String = "",
    val alloy: String = "",
    val stones: String = "",
    val origin: String = "",
    val karatMin: String = "",
    val karatMax: String = "",
    val weightMin: String = "",
    val weightMax: String = "",
    val chainMin: String = "",
    val chainMax: String = "",
    val valueMin: String = "",
    val valueMax: String = "",
    val onlyWithPhoto: Boolean = false
)

data class FilterErrors(
    val karat: Boolean = false,
    val weight: Boolean = false,
    val chain: Boolean = false,
    val value: Boolean = false
) {
    val any: Boolean get() = karat || weight || chain || value
}

private class Range<T : Comparable<T>>(val min: T?, val max: T?, val error: Boolean)

/** Leer heißt offen. Fehler: ungültige Zahl oder "von" größer als "bis". */
private fun <T : Comparable<T>> range(min: String, max: String, parse: (String) -> T?): Range<T> {
    val lo = min.takeIf { it.isNotBlank() }?.let(parse)
    val hi = max.takeIf { it.isNotBlank() }?.let(parse)
    val invalid = (min.isNotBlank() && lo == null) || (max.isNotBlank() && hi == null)
    val reversed = lo != null && hi != null && lo > hi
    return Range(lo, hi, invalid || reversed)
}

private fun parseKarat(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in 1..MAX_KARAT }

/** Prüft die Eingaben. Gibt den fertigen Filter zurück oder die Fehler. */
fun FilterForm.validate(): Pair<ItemFilter?, FilterErrors> {
    val karat = range(karatMin, karatMax, ::parseKarat)
    val weight = range(weightMin, weightMax) { it.toDecimalOrNull() }
    val chain = range(chainMin, chainMax) { it.toDecimalOrNull() }
    val value = range(valueMin, valueMax) { it.toDecimalOrNull() }
    val errors = FilterErrors(karat = karat.error, weight = weight.error, chain = chain.error, value = value.error)
    if (errors.any) return null to errors
    val filter = ItemFilter(
        name = name.trim(),
        type = type.trim(),
        alloy = alloy.trim(),
        stones = stones.trim(),
        origin = origin.trim(),
        karatMin = karat.min,
        karatMax = karat.max,
        weightMin = weight.min,
        weightMax = weight.max,
        chainMin = chain.min,
        chainMax = chain.max,
        valueMin = value.min,
        valueMax = value.max,
        onlyWithPhoto = onlyWithPhoto
    )
    return filter to errors
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterSheet(filter: ItemFilter, onApply: (ItemFilter) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(filter.name) }
    var type by rememberSaveable { mutableStateOf(filter.type) }
    var alloy by rememberSaveable { mutableStateOf(filter.alloy) }
    var stones by rememberSaveable { mutableStateOf(filter.stones) }
    var origin by rememberSaveable { mutableStateOf(filter.origin) }
    var karatMin by rememberSaveable { mutableStateOf(filter.karatMin?.toString().orEmpty()) }
    var karatMax by rememberSaveable { mutableStateOf(filter.karatMax?.toString().orEmpty()) }
    var weightMin by rememberSaveable { mutableStateOf(filter.weightMin.toInputText()) }
    var weightMax by rememberSaveable { mutableStateOf(filter.weightMax.toInputText()) }
    var chainMin by rememberSaveable { mutableStateOf(filter.chainMin.toInputText()) }
    var chainMax by rememberSaveable { mutableStateOf(filter.chainMax.toInputText()) }
    var valueMin by rememberSaveable { mutableStateOf(filter.valueMin.toInputText()) }
    var valueMax by rememberSaveable { mutableStateOf(filter.valueMax.toInputText()) }
    var onlyWithPhoto by rememberSaveable { mutableStateOf(filter.onlyWithPhoto) }
    var errors by remember { mutableStateOf(FilterErrors()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Filter", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            TextFilterField("Name", name) { name = it }
            TextFilterField("Art", type) { type = it }
            TextFilterField("Legierung", alloy) { alloy = it }
            TextFilterField("Art der Steine", stones) { stones = it }
            TextFilterField("Herkunft", origin) { origin = it }
            RangeRow("Karat", karatMin, karatMax, errors.karat, { karatMin = it }, { karatMax = it }, integer = true)
            RangeRow("Gewicht (g)", weightMin, weightMax, errors.weight, { weightMin = it }, { weightMax = it })
            RangeRow("Kettenlänge (cm)", chainMin, chainMax, errors.chain, { chainMin = it }, { chainMax = it })
            RangeRow("Wert (€)", valueMin, valueMax, errors.value, { valueMin = it }, { valueMax = it })
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Nur Artikel mit Foto")
                Switch(checked = onlyWithPhoto, onCheckedChange = { onlyWithPhoto = it })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onApply(ItemFilter()) },
                    modifier = Modifier.weight(1f)
                ) { Text("Zurücksetzen") }
                Button(
                    onClick = {
                        val (result, found) = FilterForm(
                            name = name,
                            type = type,
                            alloy = alloy,
                            stones = stones,
                            origin = origin,
                            karatMin = karatMin,
                            karatMax = karatMax,
                            weightMin = weightMin,
                            weightMax = weightMax,
                            chainMin = chainMin,
                            chainMax = chainMax,
                            valueMin = valueMin,
                            valueMax = valueMax,
                            onlyWithPhoto = onlyWithPhoto
                        ).validate()
                        errors = found
                        if (result != null) onApply(result)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier.weight(1f)
                ) { Text("Anwenden") }
            }
        }
    }
}

@Composable
private fun TextFilterField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun RangeRow(
    label: String,
    min: String,
    max: String,
    error: Boolean,
    onMin: (String) -> Unit,
    onMax: (String) -> Unit,
    integer: Boolean = false
) {
    val keyboardType = if (integer) KeyboardType.Number else KeyboardType.Decimal
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = min,
                onValueChange = onMin,
                label = { Text("$label von") },
                singleLine = true,
                isError = error,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = max,
                onValueChange = onMax,
                label = { Text("$label bis") },
                singleLine = true,
                isError = error,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier.weight(1f)
            )
        }
        if (error) {
            Text(
                "Ungültige Zahl oder \"von\" größer als \"bis\"",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
