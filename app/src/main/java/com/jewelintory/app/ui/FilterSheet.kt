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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.jewelintory.app.data.ItemFilter
import com.jewelintory.app.data.formatPlain
import com.jewelintory.app.util.toDecimalOrNull

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterSheet(filter: ItemFilter, onApply: (ItemFilter) -> Unit, onDismiss: () -> Unit) {
    var alloy by remember { mutableStateOf(filter.alloy) }
    var stones by remember { mutableStateOf(filter.stones) }
    var origin by remember { mutableStateOf(filter.origin) }
    var karatMin by remember { mutableStateOf(filter.karatMin?.toString().orEmpty()) }
    var karatMax by remember { mutableStateOf(filter.karatMax?.toString().orEmpty()) }
    var weightMin by remember { mutableStateOf(filter.weightMin?.let(::formatPlain).orEmpty()) }
    var weightMax by remember { mutableStateOf(filter.weightMax?.let(::formatPlain).orEmpty()) }
    var valueMin by remember { mutableStateOf(filter.valueMin?.let(::formatPlain).orEmpty()) }
    var valueMax by remember { mutableStateOf(filter.valueMax?.let(::formatPlain).orEmpty()) }
    var onlyWithPhoto by remember { mutableStateOf(filter.onlyWithPhoto) }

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
            TextFilterField("Legierung", alloy) { alloy = it }
            TextFilterField("Art der Steine", stones) { stones = it }
            TextFilterField("Herkunft", origin) { origin = it }
            RangeRow("Karat", karatMin, karatMax, KeyboardType.Number, { karatMin = it }, { karatMax = it })
            RangeRow("Gewicht (g)", weightMin, weightMax, KeyboardType.Decimal, { weightMin = it }, { weightMax = it })
            RangeRow("Wert (€)", valueMin, valueMax, KeyboardType.Decimal, { valueMin = it }, { valueMax = it })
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
                        onApply(
                            ItemFilter(
                                alloy = alloy.trim(),
                                stones = stones.trim(),
                                origin = origin.trim(),
                                karatMin = karatMin.trim().toIntOrNull(),
                                karatMax = karatMax.trim().toIntOrNull(),
                                weightMin = weightMin.toDecimalOrNull(),
                                weightMax = weightMax.toDecimalOrNull(),
                                valueMin = valueMin.toDecimalOrNull(),
                                valueMax = valueMax.toDecimalOrNull(),
                                onlyWithPhoto = onlyWithPhoto
                            )
                        )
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
    keyboardType: KeyboardType,
    onMin: (String) -> Unit,
    onMax: (String) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = min,
            onValueChange = onMin,
            label = { Text("$label von") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = max,
            onValueChange = onMax,
            label = { Text("$label bis") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier.weight(1f)
        )
    }
}
