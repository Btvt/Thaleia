package com.paper.thaleia.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.LogCategory
import com.paper.thaleia.domain.LogLabel

/** Editor for every label category except flow amount, plus the weight field. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayLogLabelEditor(
    selectedLabels: Set<LogLabel>,
    onLabelToggled: (LogLabel) -> Unit,
    weightText: String,
    onWeightChanged: (String) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val categoryOrder = LocalCategoryOrder.current
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        categoryOrder.forEach { category ->
            if (category == LogCategory.FLOW) return@forEach
            if (category == LogCategory.WEIGHT) {
                SectionHeader(title = stringResource(R.string.log_category_weight))
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { value ->
                        onWeightChanged(
                            value.filter { it.isDigit() || it == '.' || it == ',' }.take(6),
                        )
                    },
                    enabled = enabled,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    suffix = { Text(stringResource(R.string.log_weight_unit)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                return@forEach
            }
            val labels = LogLabel.inCategory(category)
            if (labels.isNotEmpty()) {
                SectionHeader(title = stringResource(category.labelRes()))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    labels.forEach { label ->
                        LogLabelChip(
                            label = label,
                            selected = label in selectedLabels,
                            enabled = enabled,
                            onToggle = { onLabelToggled(label) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LogLabelChip(
    label: LogLabel,
    selected: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onToggle,
        enabled = enabled,
        label = { Text(stringResource(label.labelRes())) },
        leadingIcon = {
            Icon(
                painter = painterResource(label.iconRes()),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        },
    )
}

fun formatWeightKgInput(value: Float): String =
    if (value == value.toInt().toFloat()) value.toInt().toString() else value.toString()
