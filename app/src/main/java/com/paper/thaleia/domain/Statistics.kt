package com.paper.thaleia.domain

import java.time.LocalDate
import java.time.YearMonth

enum class StatisticsRange(val months: Int) {
    SIX_MONTHS(6),
    TWELVE_MONTHS(12),
}

data class MonthlyStatistics(
    val month: YearMonth,
    val periodDays: Int,
    val averageFlow: Float?,
    val symptomDays: Int,
    val symptomCounts: Map<Symptom, Int>,
)

private fun FlowLevel.weight(): Int = when (this) {
    FlowLevel.NONE -> 0
    FlowLevel.LIGHT -> 1
    FlowLevel.MEDIUM -> 2
    FlowLevel.HEAVY -> 3
}

fun monthlyStatistics(
    entries: List<DayEntryValues>,
    today: LocalDate,
    range: StatisticsRange,
): List<MonthlyStatistics> {
    val currentMonth = YearMonth.from(today)
    val startMonth = currentMonth.minusMonths((range.months - 1).toLong())
    val startDate = startMonth.atDay(1)
    val endDate = currentMonth.atEndOfMonth()

    val flowSums = mutableMapOf<YearMonth, Int>()
    val flowCounts = mutableMapOf<YearMonth, Int>()
    val periodDays = mutableMapOf<YearMonth, Int>()
    val symptomDays = mutableMapOf<YearMonth, Int>()
    val symptomCounts = mutableMapOf<YearMonth, MutableMap<Symptom, Int>>()

    entries.forEach { entry ->
        if (entry.date.isBefore(startDate) || entry.date.isAfter(endDate)) return@forEach
        val month = YearMonth.from(entry.date)
        if (entry.isPeriodDay) {
            periodDays[month] = (periodDays[month] ?: 0) + 1
            val flow = entry.flowLevel
            if (flow != null && flow != FlowLevel.NONE) {
                flowSums[month] = (flowSums[month] ?: 0) + flow.weight()
                flowCounts[month] = (flowCounts[month] ?: 0) + 1
            }
        }
        if (entry.symptoms.isNotEmpty()) {
            symptomDays[month] = (symptomDays[month] ?: 0) + 1
            val counts = symptomCounts.getOrPut(month) { mutableMapOf() }
            entry.symptoms.forEach { symptom ->
                counts[symptom] = (counts[symptom] ?: 0) + 1
            }
        }
    }

    return (0 until range.months).map { offset ->
        val month = startMonth.plusMonths(offset.toLong())
        val count = flowCounts[month] ?: 0
        val averageFlow = if (count == 0) {
            null
        } else {
            (flowSums[month] ?: 0).toFloat() / count
        }
        MonthlyStatistics(
            month = month,
            periodDays = periodDays[month] ?: 0,
            averageFlow = averageFlow,
            symptomDays = symptomDays[month] ?: 0,
            symptomCounts = symptomCounts[month].orEmpty(),
        )
    }
}
