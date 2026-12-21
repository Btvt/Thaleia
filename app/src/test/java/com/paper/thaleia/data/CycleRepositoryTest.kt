package com.paper.thaleia.data

import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.ImportMode
import com.paper.thaleia.domain.Symptom
import com.paper.thaleia.domain.ThaleiaExport
import com.paper.thaleia.domain.planDayEntryImport
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class CycleRepositoryTest {

    private fun date(month: Int, day: Int): LocalDate = LocalDate.of(2025, month, day)

    private fun export(entries: List<DayEntry>): ThaleiaExport = ThaleiaExport(
        exportDate = "2025-03-15T10:30:00Z",
        dayEntries = entries,
    )

    @Test
    fun `replace uses imported day entries`() {
        val existing = listOf(DayEntry(date(1, 1), isPeriodDay = true))
        val imported = listOf(
            DayEntry(date(2, 1), isPeriodDay = true, flowLevel = FlowLevel.MEDIUM),
            DayEntry(
                date = date(2, 2),
                symptoms = setOf(Symptom.CRAMPS),
                note = "fake note",
            ),
        )

        val plan = planDayEntryImport(existing, export(imported), ImportMode.REPLACE)

        assertEquals(imported, plan.dayEntries)
    }

    @Test
    fun `merge keeps period day when incoming adds details`() {
        val existing = listOf(
            DayEntry(date(1, 1), isPeriodDay = true, flowLevel = FlowLevel.MEDIUM),
            DayEntry(
                date = date(1, 2),
                isPeriodDay = true,
                flowLevel = FlowLevel.MEDIUM,
                note = "existing fake note",
            ),
        )
        val incoming = listOf(
            DayEntry(
                date = date(1, 2),
                symptoms = setOf(Symptom.FATIGUE),
                flowLevel = FlowLevel.LIGHT,
            ),
        )

        val plan = planDayEntryImport(existing, export(incoming), ImportMode.MERGE)

        assertEquals(
            listOf(
                DayEntry(date(1, 1), isPeriodDay = true, flowLevel = FlowLevel.MEDIUM),
                DayEntry(
                    date = date(1, 2),
                    isPeriodDay = true,
                    flowLevel = FlowLevel.LIGHT,
                    symptoms = setOf(Symptom.FATIGUE),
                ),
            ),
            plan.dayEntries,
        )
    }
}
