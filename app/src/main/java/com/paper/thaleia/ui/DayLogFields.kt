package com.paper.thaleia.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.CustomLabel
import com.paper.thaleia.domain.LogCategory
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.domain.LogLabelItem
import com.paper.thaleia.ui.core.SkinChip
import kotlin.math.roundToInt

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
                val scaleLabels = items.mapNotNull { item ->
                    (item as? LogLabelItem.BuiltIn)?.label?.takeIf { it.scaleValue != null }
                }.sortedBy { it.scaleValue }
                val chipItems = items.filterNot { item ->
                    item is LogLabelItem.BuiltIn && item.label.scaleValue != null
                }
                if (scaleLabels.isNotEmpty()) {
                    ScaleLabelSlider(
                        labels = scaleLabels,
                        selectedLabels = selectedLabels,
                        enabled = enabled,
                        onLabelToggled = onLabelToggled,
                    )
                }
                if (chipItems.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        chipItems.forEach { item ->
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
}

/** Slider for 1..10 label categories. Position 0 means not logged and clears the value. */
@Composable
private fun ScaleLabelSlider(
    labels: List<LogLabel>,
    selectedLabels: Set<LogLabel>,
    enabled: Boolean,
    onLabelToggled: (LogLabel) -> Unit,
) {
    val selected = labels.firstOrNull { it in selectedLabels }
    val selectedIndex = selected?.let { labels.indexOf(it) + 1 } ?: 0
    val steps = (labels.size - 1).coerceAtLeast(0)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = selected?.scaleValue?.let {
                    stringResource(R.string.day_log_level_value, it)
                } ?: stringResource(R.string.day_log_level_not_set),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected != null) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected != null) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.weight(1f),
            )
            if (selected != null) {
                TextButton(
                    onClick = { onLabelToggled(selected) },
                    enabled = enabled,
                ) {
                    Text(stringResource(R.string.day_log_level_clear))
                }
            }
        }
        Slider(
            value = selectedIndex.toFloat(),
            onValueChange = { raw ->
                val index = raw.roundToInt().coerceIn(0, labels.size)
                if (index == 0) {
                    if (selected != null) onLabelToggled(selected)
                } else {
                    val label = labels[index - 1]
                    if (label != selected) onLabelToggled(label)
                }
            },
            valueRange = 0f..labels.size.toFloat(),
            steps = steps,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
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
