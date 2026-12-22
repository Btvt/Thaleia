package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DataImportTest {

    private fun date(month: Int, day: Int): LocalDate = LocalDate.of(2025, month, day)

    private fun export(
        periods: List<Cycle> = emptyList(),
        dayLogs: List<DayLog> = emptyList(),
    ): ThaleiaExport = ThaleiaExport(
        exportDate = "2025-03-15T10:30:00Z",
        periods = periods,
        dayLogs = dayLogs,
    )

    @Test
    fun `replace uses imported data and merges duplicate periods`() {
        val existingPeriods = listOf(Cycle(date(1, 1), date(1, 5)))
        val existingLogs = listOf(DayLog(date(1, 2), note = "existing fake note"))
        val importedPeriods = listOf(
            Cycle(date(2, 1), date(2, 5)),
            Cycle(date(2, 1), date(2, 5)),
            Cycle(date(2, 5), date(2, 7)),
        )

        val plan = planDataImport(
            existingPeriods = existingPeriods,
            existingDayLogs = existingLogs,
            export = export(periods = importedPeriods),
            mode = ImportMode.REPLACE,
        )

        assertEquals(listOf(Cycle(date(2, 1), date(2, 7))), plan.periods)
        assertTrue(plan.dayLogs.isEmpty())
    }

    @Test
    fun `merge applies period merge rules and combines day logs`() {
        val plan = planDataImport(
            existingPeriods = listOf(
                Cycle(date(1, 1), date(1, 5)),
                Cycle(date(2, 1), date(2, 4)),
            ),
            existingDayLogs = listOf(
                DayLog(date(1, 2), symptoms = setOf(Symptom.CRAMPS), note = "kept fake note"),
                DayLog(date(1, 3), note = "old fake note"),
            ),
            export = export(
                periods = listOf(
                    Cycle(date(1, 4), date(1, 8)),
                    Cycle(date(2, 6), date(2, 9)),
                ),
                dayLogs = listOf(
                    DayLog(
                        date = date(1, 3),
                        symptoms = setOf(Symptom.HEADACHE),
                        flow = FlowLevel.HEAVY,
                        note = "new fake note",
                    ),
                    DayLog(date(1, 9), symptoms = setOf(Symptom.FATIGUE)),
                ),
            ),
            mode = ImportMode.MERGE,
        )

        assertEquals(
            listOf(
                Cycle(date(1, 1), date(1, 8)),
                Cycle(date(2, 1), date(2, 4)),
                Cycle(date(2, 6), date(2, 9)),
            ),
            plan.periods,
        )
        assertEquals(
            listOf(
                DayLog(date(1, 2), symptoms = setOf(Symptom.CRAMPS), note = "kept fake note"),
                DayLog(
                    date(1, 3),
                    symptoms = setOf(Symptom.HEADACHE),
                    flow = FlowLevel.HEAVY,
                    note = "new fake note",
                ),
                DayLog(date(1, 9), symptoms = setOf(Symptom.FATIGUE)),
            ),
            plan.dayLogs,
        )
    }

    @Test
    fun `empty import keeps existing data on merge and clears it on replace`() {
        val existingPeriods = listOf(Cycle(date(1, 1), date(1, 5)))
        val existingLogs = listOf(DayLog(date(1, 2), note = "existing fake note"))

        val merged = planDataImport(
            existingPeriods = existingPeriods,
            existingDayLogs = existingLogs,
            export = export(),
            mode = ImportMode.MERGE,
        )
        val replaced = planDataImport(
            existingPeriods = existingPeriods,
            existingDayLogs = existingLogs,
            export = export(),
            mode = ImportMode.REPLACE,
        )

        assertEquals(existingPeriods, merged.periods)
        assertEquals(existingLogs, merged.dayLogs)
        assertTrue(replaced.periods.isEmpty())
        assertTrue(replaced.dayLogs.isEmpty())
    }

    @Test
    fun `merge collapses touching periods`() {
        val plan = planDataImport(
            existingPeriods = listOf(Cycle(date(1, 1), date(1, 5))),
            existingDayLogs = emptyList(),
            export = export(periods = listOf(Cycle(date(1, 6), date(1, 8)))),
            mode = ImportMode.MERGE,
        )

        assertEquals(listOf(Cycle(date(1, 1), date(1, 8))), plan.periods)
    }
}
