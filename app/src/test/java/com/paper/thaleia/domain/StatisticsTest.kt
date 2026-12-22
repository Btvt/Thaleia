package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StatisticsTest {

    @Test
    fun dailyStatisticsBuildsOnePointPerDayForTheRange() {
        val today = LocalDate.of(2026, 3, 15)
        val entries = listOf(
            DayEntryValues(
                date = LocalDate.of(2026, 3, 1),
                isPeriodDay = true,
                flowLevel = FlowLevel.LIGHT,
                labels = setOf(LogLabel.CRAMPS),
                weightKg = 61.5f,
            ),
            DayEntryValues(
                date = LocalDate.of(2026, 3, 2),
                isPeriodDay = true,
                flowLevel = FlowLevel.HEAVY,
                labels = setOf(LogLabel.CRAMPS, LogLabel.HEADACHE),
            ),
            DayEntryValues(
                date = LocalDate.of(2026, 2, 10),
                isPeriodDay = false,
                labels = setOf(LogLabel.HEADACHE),
            ),
            DayEntryValues(
                date = LocalDate.of(2025, 1, 1),
                isPeriodDay = true,
                flowLevel = FlowLevel.MEDIUM,
            ),
        )

        val stats = dailyStatistics(entries, today, StatisticsRange.SIX_MONTHS)

        // Six whole months up to today: October 1st 2025 to March 15th 2026.
        assertEquals(LocalDate.of(2025, 10, 1), stats.startDate)
        assertEquals(today, stats.endDate)
        assertEquals(166, stats.dates.size)
        assertEquals(stats.dates.size, stats.flowValues.size)
        assertTrue(stats.hasAnyData)

        val indexMarch1 = stats.dates.indexOf(LocalDate.of(2026, 3, 1))
        val indexMarch2 = indexMarch1 + 1
        val indexMarch3 = indexMarch2 + 1
        assertEquals(1f, stats.flowValues[indexMarch1])
        assertEquals(3f, stats.flowValues[indexMarch2])
        assertNull(stats.flowValues[indexMarch3])
        assertEquals(61.5f, stats.weightValues[indexMarch1])
        assertNull(stats.weightValues[indexMarch2])

        val cramps = stats.labelValues(LogLabel.CRAMPS)
        assertEquals(1f, cramps[indexMarch1])
        assertEquals(1f, cramps[indexMarch2])
        assertEquals(0f, cramps[indexMarch3])
        val headache = stats.labelValues(LogLabel.HEADACHE)
        val indexFeb10 = stats.dates.indexOf(LocalDate.of(2026, 2, 10))
        assertEquals(1f, headache[indexFeb10])
        assertEquals(0f, headache[indexMarch1])
    }

    @Test
    fun rangesUseOneThreeSixAndTwelveMonths() {
        val today = LocalDate.of(2026, 3, 15)

        val oneMonth = dailyStatistics(emptyList(), today, StatisticsRange.ONE_MONTH)
        assertEquals(LocalDate.of(2026, 3, 1), oneMonth.startDate)
        assertEquals(15, oneMonth.dates.size)
        assertFalse(oneMonth.hasAnyData)

        val threeMonths = dailyStatistics(emptyList(), today, StatisticsRange.THREE_MONTHS)
        assertEquals(LocalDate.of(2026, 1, 1), threeMonths.startDate)

        val twelveMonths = dailyStatistics(emptyList(), today, StatisticsRange.TWELVE_MONTHS)
        assertEquals(LocalDate.of(2025, 4, 1), twelveMonths.startDate)
    }

    @Test
    fun labelCountsAndCategoryLoggedDaysUseWholeDays() {
        val today = LocalDate.of(2026, 3, 15)
        val entries = listOf(
            DayEntryValues(
                date = LocalDate.of(2026, 3, 1),
                isPeriodDay = true,
                flowLevel = FlowLevel.LIGHT,
                labels = setOf(LogLabel.CRAMPS, LogLabel.CALM),
                weightKg = 60f,
            ),
            DayEntryValues(
                date = LocalDate.of(2026, 3, 2),
                labels = setOf(LogLabel.CRAMPS, LogLabel.HEADACHE),
            ),
        )
        val stats = dailyStatistics(entries, today, StatisticsRange.ONE_MONTH)

        assertEquals(2, stats.labelDayCount(LogLabel.CRAMPS))
        assertEquals(1, stats.labelDayCount(LogLabel.HEADACHE))
        assertEquals(0, stats.labelDayCount(LogLabel.SAD))
        assertEquals(2, stats.categoryLoggedDays(LogCategory.SYMPTOMS))
        assertEquals(1, stats.categoryLoggedDays(LogCategory.FLOW))
        assertEquals(1, stats.categoryLoggedDays(LogCategory.MOOD))
        assertEquals(1, stats.categoryLoggedDays(LogCategory.WEIGHT))
        assertEquals(0, stats.categoryLoggedDays(LogCategory.DIGESTION))
    }

    @Test
    fun filtersMatchDays() {
        val today = LocalDate.of(2026, 3, 15)
        val entries = listOf(
            DayEntryValues(
                date = LocalDate.of(2026, 3, 1),
                isPeriodDay = true,
                flowLevel = FlowLevel.LIGHT,
                labels = setOf(LogLabel.CALM),
                weightKg = 60f,
            ),
            DayEntryValues(
                date = LocalDate.of(2026, 3, 2),
                isPeriodDay = true,
                flowLevel = FlowLevel.HEAVY,
            ),
        )
        val stats = dailyStatistics(entries, today, StatisticsRange.ONE_MONTH)
        val index1 = stats.dates.indexOf(LocalDate.of(2026, 3, 1))
        val index2 = index1 + 1

        assertTrue(stats.matches(StatisticsFilter.PERIOD_DAY)[index1])
        assertTrue(stats.matches(StatisticsFilter.PERIOD_DAY)[index2])
        assertFalse(stats.matches(StatisticsFilter.WEIGHT_LOGGED)[index2])
        assertTrue(stats.matches(StatisticsFilter.FLOW_LEVEL(FlowLevel.LIGHT))[index1])
        assertFalse(stats.matches(StatisticsFilter.FLOW_LEVEL(FlowLevel.LIGHT))[index2])
        assertTrue(stats.matches(StatisticsFilter.LABEL(LogLabel.CALM))[index1])
        assertFalse(stats.matches(StatisticsFilter.LABEL(LogLabel.CALM))[index2])
    }
}
