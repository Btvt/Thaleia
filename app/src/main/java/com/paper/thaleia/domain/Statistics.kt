package com.paper.thaleia.domain

import java.time.LocalDate
import java.time.YearMonth

enum class StatisticsRange(val months: Int) {
    ONE_MONTH(1),
    THREE_MONTHS(3),
    SIX_MONTHS(6),
    TWELVE_MONTHS(12),
}

/** Daily statistics over the selected range, from the first day of the oldest month to today. */
data class DailyStatistics(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val dates: List<LocalDate>,
    val entriesByDate: Map<LocalDate, DayEntryValues>,
    val flowValues: List<Float?>,
    val weightValues: List<Float?>,
    val hasAnyData: Boolean,
) {
    fun labelValues(label: LogLabel): List<Float> = labelValues(label.key)

    /** [key] is a built-in label key or a custom label id. */
    fun labelValues(key: String): List<Float> = dates.map { date ->
        val entry = entriesByDate[date]
        val logged = if (LogLabel.fromKey(key) != null) {
            entry?.labels.orEmpty().any { it.key == key }
        } else {
            key in entry?.customLabels.orEmpty()
        }
        if (logged) 1f else 0f
    }

    fun periodValues(): List<Float> =
        dates.map { date -> if (entriesByDate[date]?.isPeriodDay == true) 1f else 0f }

    fun pregnancyValues(): List<Float> =
        dates.map { date -> if (entriesByDate[date]?.isPregnancyDay == true) 1f else 0f }

    fun flowLevelValues(level: FlowLevel): List<Float> = dates.map { date ->
        val entry = entriesByDate[date]
        val flow = entry?.flowLevel?.takeUnless { it == FlowLevel.NONE }
            ?: if (entry?.isPeriodDay == true) FlowLevel.MEDIUM else null
        if (entry?.isPeriodDay == true && flow == level && level != FlowLevel.NONE) 1f else 0f
    }

    fun labelDayCount(label: LogLabel): Int = labelDayCount(label.key)

    fun labelDayCount(key: String): Int = labelValues(key).count { it > 0f }

    fun categoryLoggedDays(category: LogCategory): Int = categoryLoggedDays(category.key, null)

    /** Counts days with a built-in category key or a custom category id. */
    fun categoryLoggedDays(categoryKey: String, catalog: CustomLogCatalog? = null): Int {
        val category = LogCategory.fromKey(categoryKey)
        if (category == LogCategory.WEIGHT) return weightValues.count { it != null }
        val customIds = catalog?.labelsFor(categoryKey)?.map { it.id }?.toSet().orEmpty()
        return dates.count { date ->
            val entry = entriesByDate[date] ?: return@count false
            val builtInLogged = when (category) {
                LogCategory.FLOW -> entry.isPeriodDay ||
                    entry.flowLevel?.let { it != FlowLevel.NONE } == true ||
                    LogLabel.BLOOD_CLOTS in entry.labels
                null -> false
                else -> entry.labels.any { it.category == category }
            }
            builtInLogged || entry.customLabels.any { it in customIds }
        }
    }

    fun matches(filter: StatisticsFilter): List<Boolean> = dates.map { date ->
        val entry = entriesByDate[date]
        when (filter) {
            StatisticsFilter.PERIOD_DAY -> entry?.isPeriodDay == true
            StatisticsFilter.PREGNANCY_DAY -> entry?.isPregnancyDay == true
            StatisticsFilter.WEIGHT_LOGGED -> entry?.weightKg != null
            is StatisticsFilter.FLOW_LEVEL -> {
                val flow = entry?.flowLevel?.takeUnless { it == FlowLevel.NONE }
                    ?: if (entry?.isPeriodDay == true) FlowLevel.MEDIUM else null
                entry?.isPeriodDay == true && flow == filter.level && filter.level != FlowLevel.NONE
            }
            is StatisticsFilter.LABEL -> filter.label in entry?.labels.orEmpty()
            is StatisticsFilter.CUSTOM_LABEL -> filter.id in entry?.customLabels.orEmpty()
        }
    }
}

sealed interface StatisticsFilter {
    data object PERIOD_DAY : StatisticsFilter
    data object PREGNANCY_DAY : StatisticsFilter
    data object WEIGHT_LOGGED : StatisticsFilter
    data class FLOW_LEVEL(val level: FlowLevel) : StatisticsFilter
    data class LABEL(val label: LogLabel) : StatisticsFilter
    data class CUSTOM_LABEL(val id: String) : StatisticsFilter
}

private fun FlowLevel.weight(): Int = when (this) {
    FlowLevel.NONE -> 0
    FlowLevel.LIGHT -> 1
    FlowLevel.MEDIUM -> 2
    FlowLevel.HEAVY -> 3
}

fun dailyStatistics(
    entries: List<DayEntryValues>,
    today: LocalDate,
    range: StatisticsRange,
): DailyStatistics {
    val endDate = today
    val startDate = YearMonth.from(today).minusMonths((range.months - 1).toLong()).atDay(1)
    val byDate = entries
        .filter { !it.date.isBefore(startDate) && !it.date.isAfter(endDate) }
        .associateBy { it.date }
    val dates = mutableListOf<LocalDate>()
    var date = startDate
    while (!date.isAfter(endDate)) {
        dates.add(date)
        date = date.plusDays(1)
    }
    val flowValues = dates.map { day ->
        val entry = byDate[day]
        if (entry?.isPeriodDay == true) {
            val flow = entry.flowLevel?.takeUnless { it == FlowLevel.NONE } ?: FlowLevel.MEDIUM
            flow.weight().toFloat()
        } else {
            null
        }
    }
    val weightValues = dates.map { day -> byDate[day]?.weightKg }
    val hasData = byDate.values.any { entry ->
        entry.isPeriodDay || entry.isPregnancyDay || entry.labels.isNotEmpty() ||
            entry.customLabels.isNotEmpty() || entry.weightKg != null
    }
    return DailyStatistics(
        startDate = startDate,
        endDate = endDate,
        dates = dates,
        entriesByDate = byDate,
        flowValues = flowValues,
        weightValues = weightValues,
        hasAnyData = hasData,
    )
}
