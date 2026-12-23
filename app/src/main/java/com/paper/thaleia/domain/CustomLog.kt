package com.paper.thaleia.domain

import java.net.URLDecoder
import java.net.URLEncoder
import java.util.UUID

const val MAX_CUSTOM_NAME_LENGTH = 30
const val MAX_CUSTOM_CATEGORIES = 20
const val MAX_CUSTOM_LABELS = 100

/** Built-in labels hidden on a fresh install. Turning them off keeps logged data. */
val DEFAULT_HIDDEN_BUILT_IN_LABELS: Set<LogLabel> = setOf(
    LogLabel.BLOOD_CLOTS,
    LogLabel.GUILT,
    LogLabel.OBSESSIVE_THOUGHTS,
    LogLabel.LOST,
    LogLabel.SELF_CRITICAL,
    LogLabel.LETHARGIC,
    LogLabel.ACNE,
    LogLabel.VAGINAL_ITCHING,
    LogLabel.VAGINAL_DRYNESS,
)

/** Categories that only hold built-in labels and do not accept custom labels. */
val NO_CUSTOM_LABEL_CATEGORIES: Set<LogCategory> = setOf(
    LogCategory.WEIGHT,
    LogCategory.PAIN,
)

data class CustomCategory(val id: String, val name: String)

/** A user label. [categoryKey] is a built-in [LogCategory.key] or a [CustomCategory.id]. */
data class CustomLabel(val id: String, val name: String, val categoryKey: String)

sealed interface LogLabelItem {
    val id: String

    data class BuiltIn(val label: LogLabel) : LogLabelItem {
        override val id: String = label.key
    }

    data class Custom(val label: CustomLabel) : LogLabelItem {
        override val id: String = label.id
    }
}

data class CustomLogCatalog(
    val categories: List<CustomCategory> = emptyList(),
    val labels: List<CustomLabel> = emptyList(),
    val hiddenBuiltInLabels: Set<LogLabel> = emptySet(),
    val hiddenCategoryIds: Set<String> = emptySet(),
    val labelOrder: Map<String, List<String>> = emptyMap(),
    /** Full category order: built-in keys and custom category ids together. */
    val categoryOrder: List<String> = emptyList(),
) {
    fun category(id: String): CustomCategory? = categories.firstOrNull { it.id == id }

    fun labelsFor(categoryKey: String): List<CustomLabel> =
        labels.filter { it.categoryKey == categoryKey }

    fun isCategoryHidden(id: String): Boolean = id in hiddenCategoryIds

    /** Built-in and custom labels of [categoryKey], in the order chosen by the user. */
    fun orderedLabelItems(categoryKey: String): List<LogLabelItem> {
        val builtInCategory = LogCategory.fromKey(categoryKey)
        val customItems = labelsFor(categoryKey).map(LogLabelItem::Custom)
        val natural = if (builtInCategory != null) {
            LogLabel.inCategory(builtInCategory).map(LogLabelItem::BuiltIn) +
                if (builtInCategory in NO_CUSTOM_LABEL_CATEGORIES) emptyList() else customItems
        } else {
            customItems
        }
        val order = labelOrder[categoryKey].orEmpty()
        return natural.sortedBy { item ->
            val index = order.indexOf(item.id)
            if (index < 0) Int.MAX_VALUE else index
        }
    }

    fun label(id: String): CustomLabel? = labels.firstOrNull { it.id == id }

    fun isCategoryConfigured(categoryKey: String): Boolean =
        LogCategory.fromKey(categoryKey) != null || category(categoryKey) != null

    fun withCategoryAdded(rawName: String): CustomLogCatalog {
        val name = rawName.trim().take(MAX_CUSTOM_NAME_LENGTH)
        if (name.isEmpty() || categories.size >= MAX_CUSTOM_CATEGORIES) return this
        if (categories.any { it.name.equals(name, ignoreCase = true) }) return this
        return copy(categories = categories + CustomCategory(newId("cc"), name))
    }

    fun withCategoryRemoved(id: String): CustomLogCatalog = copy(
        categories = categories.filterNot { it.id == id },
        labels = labels.filterNot { it.categoryKey == id },
        hiddenCategoryIds = hiddenCategoryIds - id,
        labelOrder = labelOrder - id,
    )

    fun withCategoryHidden(id: String, hidden: Boolean): CustomLogCatalog {
        if (category(id) == null) return this
        val updated = if (hidden) hiddenCategoryIds + id else hiddenCategoryIds - id
        if (updated == hiddenCategoryIds) return this
        return copy(hiddenCategoryIds = updated)
    }

    fun withCategoryOrder(orderedKeys: List<String>): CustomLogCatalog {
        val byId = categories.associateBy { it.id }
        val ordered = orderedKeys.mapNotNull(byId::get).distinct() +
            categories.filterNot { it.id in orderedKeys }
        val cleanedKeys = orderedKeys.distinct()
        if (ordered == categories && cleanedKeys == categoryOrder) return this
        return copy(categories = ordered, categoryOrder = cleanedKeys)
    }

    /** Saves the label order of [categoryKey]. Unknown and duplicate ids are ignored. */
    fun withLabelOrder(categoryKey: String, orderedIds: List<String>): CustomLogCatalog {
        val validIds = orderedLabelItems(categoryKey).map { it.id }.toSet()
        val cleaned = orderedIds.filter { it in validIds }.distinct() +
            orderedLabelItems(categoryKey).map { it.id }.filterNot { it in orderedIds }
        if (labelOrder[categoryKey].orEmpty() == cleaned) return this
        return copy(labelOrder = labelOrder + (categoryKey to cleaned))
    }

    fun withLabelAdded(categoryKey: String, rawName: String): CustomLogCatalog {
        val name = rawName.trim().take(MAX_CUSTOM_NAME_LENGTH)
        if (name.isEmpty() || labels.size >= MAX_CUSTOM_LABELS) return this
        if (LogCategory.fromKey(categoryKey) in NO_CUSTOM_LABEL_CATEGORIES) return this
        if (!isCategoryConfigured(categoryKey)) return this
        if (labels.any { it.categoryKey == categoryKey && it.name.equals(name, ignoreCase = true) }) {
            return this
        }
        return copy(labels = labels + CustomLabel(newId("cl"), name, categoryKey))
    }

    fun withLabelRemoved(id: String): CustomLogCatalog = copy(
        labels = labels.filterNot { it.id == id },
        labelOrder = labelOrder.mapValues { (_, ids) -> ids.filterNot { it == id } }
            .filterValues { it.isNotEmpty() },
    )

    fun withBuiltInLabelHidden(label: LogLabel, hidden: Boolean): CustomLogCatalog = copy(
        hiddenBuiltInLabels = if (hidden) hiddenBuiltInLabels + label else hiddenBuiltInLabels - label,
    )

    private fun newId(prefix: String): String =
        prefix + "_" + UUID.randomUUID().toString().replace("-", "").take(10)
}

fun encodeCustomLogCatalog(catalog: CustomLogCatalog): String = buildString {
    catalog.categories.forEach { category ->
        append("c|").append(category.id).append('|').append(encodePart(category.name)).append('\n')
    }
    catalog.labels.forEach { label ->
        append("l|")
            .append(label.id)
            .append('|')
            .append(label.categoryKey)
            .append('|')
            .append(encodePart(label.name))
            .append('\n')
    }
    catalog.hiddenBuiltInLabels.sortedBy { it.ordinal }.forEach { label ->
        append("h|").append(label.key).append('\n')
    }
    catalog.hiddenCategoryIds.sorted().forEach { id ->
        append("hc|").append(id).append('\n')
    }
    catalog.labelOrder.forEach { (categoryKey, ids) ->
        if (ids.isNotEmpty()) {
            append("o|").append(categoryKey).append('|').append(ids.joinToString(",")).append('\n')
        }
    }
    if (catalog.categoryOrder.isNotEmpty()) {
        append("k|").append(catalog.categoryOrder.joinToString(",")).append('\n')
    }
}

fun parseCustomLogCatalog(value: String?): CustomLogCatalog {
    if (value.isNullOrBlank()) return CustomLogCatalog()
    val categories = mutableListOf<CustomCategory>()
    val labels = mutableListOf<CustomLabel>()
    val hidden = mutableSetOf<LogLabel>()
    val hiddenCategoryIds = mutableSetOf<String>()
    val labelOrder = mutableMapOf<String, List<String>>()
    var categoryOrder: List<String> = emptyList()
    val seenCategoryIds = mutableSetOf<String>()
    val seenLabelIds = mutableSetOf<String>()
    value.split('\n').forEach { line ->
        val parts = line.trim().split('|')
        when (parts.firstOrNull()) {
            "c" -> if (parts.size >= 3) {
                val id = parts[1].trim()
                val name = decodePart(parts[2]).trim().take(MAX_CUSTOM_NAME_LENGTH)
                if (id.isNotEmpty() && name.isNotEmpty() && seenCategoryIds.add(id)) {
                    categories += CustomCategory(id, name)
                }
            }
            "l" -> if (parts.size >= 4) {
                val id = parts[1].trim()
                val categoryKey = parts[2].trim()
                val name = decodePart(parts[3]).trim().take(MAX_CUSTOM_NAME_LENGTH)
                if (id.isNotEmpty() && categoryKey.isNotEmpty() && name.isNotEmpty() &&
                    LogCategory.fromKey(categoryKey) !in NO_CUSTOM_LABEL_CATEGORIES &&
                    seenLabelIds.add(id)
                ) {
                    labels += CustomLabel(id, name, categoryKey)
                }
            }
            "h" -> LogLabel.fromKey(parts.getOrNull(1))?.let { hidden += it }
            "hc" -> parts.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }?.let { hiddenCategoryIds += it }
            "o" -> if (parts.size >= 3) {
                val categoryKey = parts[1].trim()
                val ids = parts[2].split(',').map { it.trim() }.filter { it.isNotEmpty() }
                if (categoryKey.isNotEmpty() && ids.isNotEmpty()) labelOrder[categoryKey] = ids
            }
            "k" -> parts.getOrNull(1)?.let { raw ->
                val keys = raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                if (keys.isNotEmpty()) categoryOrder = keys
            }
        }
    }
    val trimmedCategories = categories.take(MAX_CUSTOM_CATEGORIES)
    return CustomLogCatalog(
        categories = trimmedCategories,
        labels = labels.filter { label ->
            if (LogCategory.fromKey(label.categoryKey) in NO_CUSTOM_LABEL_CATEGORIES) return@filter false
            LogCategory.fromKey(label.categoryKey) != null ||
                trimmedCategories.any { it.id == label.categoryKey }
        }.take(MAX_CUSTOM_LABELS),
        hiddenBuiltInLabels = hidden,
        hiddenCategoryIds = hiddenCategoryIds.filterTo(mutableSetOf()) { id ->
            trimmedCategories.any { it.id == id }
        },
        labelOrder = labelOrder.filterKeys { categoryKey ->
            LogCategory.fromKey(categoryKey) !in NO_CUSTOM_LABEL_CATEGORIES &&
                (LogCategory.fromKey(categoryKey) != null ||
                    trimmedCategories.any { it.id == categoryKey })
        },
        categoryOrder = categoryOrder.filter { key ->
            LogCategory.fromKey(key) != null || trimmedCategories.any { it.id == key }
        }.distinct(),
    )
}

private fun encodePart(value: String): String = URLEncoder.encode(value, "UTF-8")

private fun decodePart(value: String): String =
    try {
        URLDecoder.decode(value, "UTF-8")
    } catch (_: IllegalArgumentException) {
        ""
    }
