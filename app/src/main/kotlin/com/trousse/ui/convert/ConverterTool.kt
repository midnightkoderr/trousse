package com.trousse.ui.convert

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.trousse.R
import com.trousse.convert.MeasureUnit
import com.trousse.convert.UnitCategory
import com.trousse.convert.formatNumber
import com.trousse.convert.isNumberInput
import com.trousse.convert.parseNumber
import com.trousse.ui.tool.ChoiceChips
import com.trousse.ui.tool.ToolViewModel

/** Shows a value in all units of a category at once. A tap on a unit makes it the one of the typed value. */
@Composable
fun ConverterTool(
    modifier: Modifier = Modifier,
    viewModel: ToolViewModel = viewModel(factory = ToolViewModel.Factory),
) {
    val haptics = LocalHapticFeedback.current
    val locale = LocalConfiguration.current.locales[0]
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val stored = preferences ?: return
    val category = stored.unitCategory
    val source = stored.units[category] ?: category.units.first()
    var input by rememberSaveable { mutableStateOf("1") }
    val value = parseNumber(input)

    Column(modifier) {
        ChoiceChips(
            options = UnitCategory.entries,
            selected = category,
            onSelect = viewModel::setUnitCategory,
            modifier = Modifier.padding(horizontal = 16.dp),
            label = { stringResource(it.title) },
        )
        OutlinedTextField(
            value = input,
            onValueChange = { if (isNumberInput(it)) input = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            textStyle = MaterialTheme.typography.headlineSmall,
            label = { Text(stringResource(source.title)) },
            suffix = { Text(source.symbol) },
            trailingIcon = if (category == UnitCategory.TEMPERATURE) {
                { SignButton(onClick = { input = if (input.startsWith("-")) input.drop(1) else "-$input" }) }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
        )
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(category.units, key = MeasureUnit::id) { unit ->
                UnitRow(
                    unit = unit,
                    value = value?.let { source.convert(it, unit) }?.let { formatNumber(it, locale) } ?: "–",
                    selected = unit == source,
                    onSelect = {
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        viewModel.setUnit(unit)
                    },
                )
            }
        }
    }
}

/** Number keyboards often have no minus sign. */
@Composable
private fun SignButton(onClick: () -> Unit) {
    val label = stringResource(R.string.converter_sign)
    TextButton(onClick = onClick, modifier = Modifier.semantics { contentDescription = label }) {
        Text("±", style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun UnitRow(unit: MeasureUnit, value: String, selected: Boolean, onSelect: () -> Unit) {
    ListItem(
        headlineContent = { Text("$value ${unit.symbol}", style = MaterialTheme.typography.titleLarge) },
        modifier = Modifier.selectable(selected, role = Role.RadioButton, onClick = onSelect),
        supportingContent = { Text(stringResource(unit.title)) },
        colors = if (selected) {
            ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        } else {
            ListItemDefaults.colors()
        },
    )
}
