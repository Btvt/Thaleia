package com.paper.thaleia.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.paper.thaleia.domain.CustomLogCatalog
import com.paper.thaleia.domain.DEFAULT_LOG_CATEGORY_ORDER
import com.paper.thaleia.domain.LogCategory

val LocalCategoryOrder = staticCompositionLocalOf<List<LogCategory>> {
    DEFAULT_LOG_CATEGORY_ORDER
}

val LocalCustomLogCatalog = staticCompositionLocalOf<CustomLogCatalog> {
    CustomLogCatalog()
}

/** Built-in category keys and custom category ids together, in the chosen order. */
fun combinedCategoryOrderKeys(
    builtInOrder: List<LogCategory>,
    catalog: CustomLogCatalog,
): List<String> {
    val builtInKeys = builtInOrder.map { it.key }
    val customKeys = catalog.categories.map { it.id }
    val all = builtInKeys + customKeys
    val stored = catalog.categoryOrder.filter { it in all }.distinct()
    return stored + all.filterNot { it in stored }
}
