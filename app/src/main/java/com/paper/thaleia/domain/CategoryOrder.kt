package com.paper.thaleia.domain

val DEFAULT_LOG_CATEGORY_ORDER: List<LogCategory> = listOf(
    LogCategory.MOOD,
    LogCategory.SYMPTOMS,
    LogCategory.DISCHARGE,
    LogCategory.DIGESTION,
    LogCategory.CONTRACEPTION,
    LogCategory.FLOW,
    LogCategory.WEIGHT,
)

fun normalizeCategoryOrder(categories: List<LogCategory>): List<LogCategory> {
    val distinct = categories.distinct()
    return distinct + DEFAULT_LOG_CATEGORY_ORDER.filterNot { it in distinct }
}

fun parseCategoryOrder(value: String?): List<LogCategory> =
    normalizeCategoryOrder(
        value.orEmpty()
            .split(',')
            .mapNotNull(LogCategory::fromKey),
    )

fun encodeCategoryOrder(order: List<LogCategory>): String =
    normalizeCategoryOrder(order).joinToString(",") { it.key }

fun parseHiddenCategories(value: String?): Set<LogCategory> =
    value.orEmpty()
        .split(',')
        .mapNotNull(LogCategory::fromKey)
        .toSet()

fun encodeHiddenCategories(categories: Set<LogCategory>): String =
    categories.sortedBy { it.ordinal }.joinToString(",") { it.key }

fun visibleCategoryOrder(
    order: List<LogCategory>,
    hiddenCategories: Set<LogCategory>,
): List<LogCategory> = normalizeCategoryOrder(order).filterNot { it in hiddenCategories }
