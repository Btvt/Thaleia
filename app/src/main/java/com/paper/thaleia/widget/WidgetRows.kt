package com.paper.thaleia.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.paper.thaleia.R
import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.domain.CustomLogCatalog
import com.paper.thaleia.domain.LogCategory
import com.paper.thaleia.domain.LogLabelItem
import com.paper.thaleia.ui.combinedCategoryOrderKeys
import com.paper.thaleia.ui.iconRes
import com.paper.thaleia.ui.labelRes

internal sealed interface WidgetRow {
    data class Header(val title: String) : WidgetRow
    data class Label(
        val id: String,
        val name: String,
        val iconRes: Int,
        val selected: Boolean,
        val custom: Boolean,
    ) : WidgetRow
}

internal fun buildWidgetRows(
    context: Context,
    entry: DayEntry?,
    categoryOrder: List<LogCategory>,
    catalog: CustomLogCatalog,
): List<WidgetRow> {
    val selectedBuiltIn = entry?.labels.orEmpty()
    val selectedCustom = entry?.customLabels.orEmpty()
    val result = mutableListOf<WidgetRow>()
    combinedCategoryOrderKeys(categoryOrder, catalog).forEach { categoryKey ->
        val builtIn = LogCategory.fromKey(categoryKey)
        val customCategory = if (builtIn == null) catalog.category(categoryKey) else null
        if (builtIn == null && (customCategory == null || catalog.isCategoryHidden(categoryKey))) {
            return@forEach
        }
        if (builtIn == LogCategory.WEIGHT) return@forEach
        val items = catalog.orderedLabelItems(categoryKey).filterNot { item ->
            item is LogLabelItem.BuiltIn && item.label in catalog.hiddenBuiltInLabels
        }
        if (items.isEmpty()) return@forEach
        val title = if (builtIn != null) {
            context.getString(builtIn.labelRes())
        } else {
            customCategory?.name.orEmpty()
        }
        result += WidgetRow.Header(title)
        items.forEach { item ->
            when (item) {
                is LogLabelItem.BuiltIn -> result += WidgetRow.Label(
                    id = item.label.key,
                    name = context.getString(item.label.labelRes()),
                    iconRes = item.label.iconRes(),
                    selected = item.label in selectedBuiltIn,
                    custom = false,
                )
                is LogLabelItem.Custom -> result += WidgetRow.Label(
                    id = item.label.id,
                    name = item.label.name,
                    iconRes = R.drawable.ic_graph,
                    selected = item.label.id in selectedCustom,
                    custom = true,
                )
            }
        }
    }
    return result
}

internal fun widgetHeaderViews(context: Context, title: String, style: WidgetStyle): RemoteViews =
    RemoteViews(context.packageName, R.layout.widget_list_header).apply {
        setTextViewText(R.id.widget_list_header, title)
        setTextColor(R.id.widget_list_header, style.muted)
    }

internal fun widgetLabelViews(
    context: Context,
    row: WidgetRow.Label,
    style: WidgetStyle,
): RemoteViews = RemoteViews(context.packageName, R.layout.widget_list_label).apply {
    setInt(R.id.widget_list_item, "setBackgroundResource", style.chipRes)
    setImageViewResource(R.id.widget_list_icon, row.iconRes)
    setTextViewText(
        R.id.widget_list_text,
        if (row.selected) "✓ ${row.name}" else row.name,
    )
    setTextColor(
        R.id.widget_list_text,
        if (row.selected) style.accent else style.text,
    )
}

internal fun labelFillInIntent(row: WidgetRow.Label): Intent = Intent().apply {
    if (row.custom) {
        putExtra(TodayWidgetProvider.EXTRA_CUSTOM_LABEL, row.id)
    } else {
        putExtra(TodayWidgetProvider.EXTRA_SYMPTOM, row.id)
    }
}
