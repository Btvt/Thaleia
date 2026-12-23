package com.paper.thaleia.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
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
import com.paper.thaleia.domain.CustomLabel
import com.paper.thaleia.domain.LogCategory
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.domain.LogLabelItem
import com.paper.thaleia.ui.core.SkinChip

/** Editor for every label category except flow amount, plus the weight field. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayLogLabelEditor(
    selectedLabels: Set<LogLabel>,
    onLabelToggled: (LogLabel) -> Unit,
    selectedCustomLabels: Set<String> = emptySet(),
    onCustomLabelToggled: (String) -> Unit = {},
    weightText: String,
    onWeightChanged: (String) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val categoryOrder = LocalCategoryOrder.current
    val catalog = LocalCustomLogCatalog.current
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        combinedCategoryOrderKeys(categoryOrder, catalog).forEach { categoryKey ->
            val category = LogCategory.fromKey(categoryKey)
            if (category != null) {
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
            } else if (catalog.isCategoryHidden(categoryKey)) {
                return@forEach
            }
            val items = catalog.orderedLabelItems(categoryKey)
                .filterNot { item ->
                    item is LogLabelItem.BuiltIn && item.label in catalog.hiddenBuiltInLabels
                }
            if (items.isNotEmpty()) {
                val title = if (category != null) {
                    stringResource(category.labelRes())
                } else {
                    catalog.category(categoryKey)?.name.orEmpty()
                }
                SectionHeader(title = title)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items.forEach { item ->
                        when (item) {
                            is LogLabelItem.BuiltIn -> LogLabelChip(
                                label = item.label,
                                selected = item.label in selectedLabels,
                                enabled = enabled,
                                onToggle = { onLabelToggled(item.label) },
                            )
                            is LogLabelItem.Custom -> CustomLabelChip(
                                label = item.label,
                                selected = item.label.id in selectedCustomLabels,
                                enabled = enabled,
                                onToggle = { onCustomLabelToggled(item.label.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomLabelChip(
    label: CustomLabel,
    selected: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    SkinChip(
        label = label.name,
        selected = selected,
        onClick = onToggle,
        enabled = enabled,
    )
}

@Composable
fun LogLabelChip(
    label: LogLabel,
    selected: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    val isScale = label.scaleValue != null
    SkinChip(
        label = stringResource(label.labelRes()),
        selected = selected,
        onClick = onToggle,
        enabled = enabled,
        minWidth = if (isScale) 54.dp else null,
        horizontalPadding = if (isScale) 6.dp else null,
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
