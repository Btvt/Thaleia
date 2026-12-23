package com.paper.thaleia.ui.settings

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.paper.thaleia.R
import com.paper.thaleia.domain.CustomLogCatalog
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.domain.LogLabelItem
import com.paper.thaleia.ui.core.SkinChip
import com.paper.thaleia.ui.iconRes
import com.paper.thaleia.ui.labelRes

/**
 * Shows the labels of one category as pills. Long-press a pill to drag it to a new place.
 * Custom labels have an (x) at the side to remove them.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReorderableLabelFlow(
    categoryKey: String,
    items: List<LogLabelItem>,
    catalog: CustomLogCatalog,
    onBuiltInLabelEnabledChanged: (LogLabel, Boolean) -> Unit,
    onCustomLabelRemoved: (String) -> Unit,
    onOrderChanged: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Only holds a local order while a drag is active. Otherwise the saved list is shown.
    var dragItems by remember(categoryKey) { mutableStateOf<List<LogLabelItem>?>(null) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragPointer by remember { mutableStateOf(Offset.Zero) }
    val bounds = remember { mutableStateMapOf<String, Rect>() }
    val displayItems = dragItems ?: items

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        displayItems.forEach { item ->
            key(item.id) {
                val dragModifier = Modifier
                    .onGloballyPositioned { bounds[item.id] = it.boundsInRoot() }
                    .zIndex(if (draggingId == item.id) 1f else 0f)
                    .graphicsLayer { alpha = if (draggingId == item.id) 0.6f else 1f }
                    .pointerInput(categoryKey, item.id) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { offset ->
                                draggingId = item.id
                                dragItems = items
                                dragPointer = (bounds[item.id]?.topLeft ?: Offset.Zero) + offset
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val current = dragItems ?: return@detectDragGesturesAfterLongPress
                                if (draggingId != item.id) return@detectDragGesturesAfterLongPress
                                dragPointer += dragAmount
                                val target = current.firstOrNull { candidate ->
                                    candidate.id != item.id &&
                                        bounds[candidate.id]?.contains(dragPointer) == true
                                } ?: return@detectDragGesturesAfterLongPress
                                val from = current.indexOfFirst { it.id == item.id }
                                val to = current.indexOfFirst { it.id == target.id }
                                if (from >= 0 && to >= 0 && from != to) {
                                    dragItems = current.toMutableList().apply {
                                        add(to, removeAt(from))
                                    }
                                }
                            },
                            onDragEnd = {
                                val ordered = (dragItems ?: items).map { it.id }
                                draggingId = null
                                dragItems = null
                                onOrderChanged(ordered)
                            },
                            onDragCancel = {
                                draggingId = null
                                dragItems = null
                            },
                        )
                    }
                when (item) {
                    is LogLabelItem.BuiltIn -> {
                        val label = item.label
                        val shown = label !in catalog.hiddenBuiltInLabels
                        SkinChip(
                            label = stringResource(label.labelRes()),
                            selected = shown,
                            onClick = { onBuiltInLabelEnabledChanged(label, !shown) },
                            modifier = dragModifier,
                            compact = true,
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(label.iconRes()),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                        )
                    }
                    is LogLabelItem.Custom -> {
                        SkinChip(
                            label = item.label.name,
                            selected = true,
                            onClick = null,
                            modifier = dragModifier,
                            compact = true,
                            trailingIcon = {
                                Text(
                                    text = "×",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            },
                            onTrailingClick = { onCustomLabelRemoved(item.label.id) },
                            trailingContentDescription = stringResource(
                                R.string.settings_category_remove_label,
                                item.label.name,
                            ),
                        )
                    }
                }
            }
        }
    }
}
