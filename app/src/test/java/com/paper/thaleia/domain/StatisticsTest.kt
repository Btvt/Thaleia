package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class StatisticsTest {

    @Test
    fun monthlyStatisticsComputesFlowAndSymptoms() {
        val today = LocalDate.of(2026, 3, 15)
        val entries = listOf(
            DayEntryValues(
                date = LocalDate.of(2026, 3, 1),
                isPeriodDay = true,
                flowLevel = FlowLevel.LIGHT,
                symptoms = setOf(Symptom.CRAMPS),
            ),
            DayEntryValues(
                date = LocalDate.of(2026, 3, 2),
                isPeriodDay = true,
                flowLevel = FlowLevel.HEAVY,
                symptoms = setOf(Symptom.CRAMPS, Symptom.HEADACHE),
            ),
            DayEntryValues(
                date = LocalDate.of(2026, 2, 10),
                isPeriodDay = false,
                symptoms = setOf(Symptom.HEADACHE),
            ),
            DayEntryValues(
                date = LocalDate.of(2025, 1, 1),
                isPeriodDay = true,
                flowLevel = FlowLevel.MEDIUM,
            ),
        )

        val months = monthlyStatistics(entries, today, StatisticsRange.SIX_MONTHS)

        assertEquals(6, months.size)
        assertEquals(2025, months.first().month.year)
        assertEquals(10, months.first().month.monthValue)
        assertEquals(2026, months.last().month.year)
        assertEquals(3, months.last().month.monthValue)

        val march = months.last()
        assertEquals(2, march.periodDays)
        assertEquals(2f, march.averageFlow!!, 0.001f)
        assertEquals(2, march.symptomDays)
        assertEquals(2, march.symptomCounts[Symptom.CRAMPS])
        assertEquals(1, march.symptomCounts[Symptom.HEADACHE])

        val february = months[months.lastIndex - 1]
        assertEquals(0, february.periodDays)
        assertNull(february.averageFlow)
        assertEquals(1, february.symptomDays)
        assertEquals(1, february.symptomCounts[Symptom.HEADACHE])

        val older = months.first()
        assertEquals(0, older.periodDays)
        assertNull(older.averageFlow)
    }
}
