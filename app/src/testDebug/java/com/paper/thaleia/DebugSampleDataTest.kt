package com.paper.thaleia

import com.paper.thaleia.domain.LogCategory
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.domain.ReproductiveEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DebugSampleDataTest {

    @Test
    fun `sample data covers the whole year with every label and weight`() {
        val entries = DebugSampleData.sampleEntries()

        assertEquals(LocalDate.of(2026, 1, 1), entries.first().date)
        assertEquals(LocalDate.of(2026, 12, 31), entries.last().date)
        assertEquals(365, entries.size)
        assertEquals(LogLabel.entries.toSet(), entries.flatMap { it.labels }.toSet())
        assertTrue(entries.count { it.weightKg != null } > 100)
        assertTrue(entries.all { it.weightKg == null || it.weightKg in 40f..80f })

        LogLabel.entries.forEach { label ->
            val count = entries.count { label in it.labels }
            assertTrue("${label.key} appears only $count times", count >= 5)
        }

        entries.forEach { entry ->
            assertTrue(
                "More than one discharge label on ${entry.date}",
                entry.labels.count { it.category == LogCategory.DISCHARGE } <= 1,
            )
            assertTrue(
                "More than one contraception label on ${entry.date}",
                entry.labels.count { it.category == LogCategory.CONTRACEPTION } <= 1,
            )
            listOf(LogCategory.PAIN, LogCategory.SLEEP, LogCategory.LIBIDO).forEach { category ->
                assertTrue(
                    "More than one ${category.key} level on ${entry.date}",
                    entry.labels.count { it.category == category && it.scaleValue != null } <= 1,
                )
            }
            if (LogLabel.ALL_GOOD in entry.labels) {
                assertTrue(
                    "All good mixed with symptoms on ${entry.date}: ${entry.labels}",
                    entry.labels.none {
                        it.category == LogCategory.SYMPTOMS && it != LogLabel.ALL_GOOD
                    },
                )
            }
            if (LogLabel.BLOOD_CLOTS in entry.labels) {
                assertTrue("Blood clots outside a period day on ${entry.date}", entry.isPeriodDay)
            }
        }

        // The random data varies from day to day instead of using a fixed pattern.
        assertTrue(entries.any { it.labels.any { label -> label.category == LogCategory.MOOD } })
        assertTrue(entries.any { it.labels.none { label -> label.category == LogCategory.DISCHARGE } })
        assertTrue(entries.any { LogLabel.PILL_ON_TIME in it.labels })
        assertTrue(entries.any { LogLabel.PILL_LATE in it.labels })
        assertFalse(entries.all { it.labels.isNotEmpty() && it.weightKg != null })
    }

    @Test
    fun `sample data covers custom categories, custom labels and pregnancy days`() {
        val entries = DebugSampleData.sampleEntries()
        val catalog = DebugSampleData.sampleCustomCatalog()
        val customIds = catalog.labels.map { it.id }.toSet()

        assertEquals(listOf(DebugSampleData.CUSTOM_CATEGORY_ID), catalog.categories.map { it.id })
        assertEquals(customIds, entries.flatMap { it.customLabels }.toSet())
        assertEquals(emptySet<String>(), entries.flatMap { it.customLabels }.toSet() - customIds)
        customIds.forEach { id ->
            assertTrue("$id should appear on several days", entries.count { id in it.customLabels } >= 5)
        }

        val pregnancyStart = LocalDate.of(2026, 8, 3)
        entries.forEach { entry ->
            assertEquals(
                "Pregnancy day flag on ${entry.date}",
                !entry.date.isBefore(pregnancyStart),
                entry.isPregnancyDay,
            )
            if (entry.date.isBefore(pregnancyStart)) {
                assertFalse(entry.isPregnancyDay)
            } else {
                assertFalse("Period day during pregnancy on ${entry.date}", entry.isPeriodDay)
            }
        }
        assertTrue(entries.any { it.isPregnancyDay })
        assertTrue(entries.any { !it.isPregnancyDay && it.isPeriodDay })
    }

    @Test
    fun `sample data covers pregnancy mode, appointments and reproductive history`() {
        val state = DebugSampleData.samplePregnancyState()
        assertTrue(state.active)
        assertEquals(LocalDate.of(2026, 8, 3), state.startDate)
        assertEquals(LocalDate.of(2027, 5, 17), state.dueDate)
        assertEquals(41, state.termWeeks)

        val logs = DebugSampleData.samplePregnancyLogs()
        assertTrue(logs.size >= 10)
        assertEquals(logs.sortedBy { it.date }, logs)
        assertTrue(logs.all { it.date >= LocalDate.of(2026, 8, 3) && it.date <= LocalDate.of(2026, 12, 31) })
        assertTrue(logs.all { it.symptoms.isNotBlank() && it.note.isNotBlank() && it.weightKg != null })

        val appointments = DebugSampleData.samplePregnancyAppointments()
        assertTrue(appointments.size >= 5)
        assertTrue(appointments.all { it.title.isNotBlank() })
        assertTrue(appointments.any { it.date.isAfter(LocalDate.of(2026, 12, 31)) })

        val events = DebugSampleData.sampleReproductiveEvents()
        assertTrue(events.any { it.type == ReproductiveEventType.PREGNANCY && it.isOngoing })
        assertTrue(events.any { it.type == ReproductiveEventType.BREASTFEEDING })
        assertTrue(events.any { it.type == ReproductiveEventType.HORMONAL_CONTRACEPTION })
        assertTrue(events.all { it.startDate <= (it.endDate ?: it.startDate) })
    }

    @Test
    fun `sample data is deterministic`() {
        assertEquals(DebugSampleData.sampleEntries(), DebugSampleData.sampleEntries())
        assertEquals(DebugSampleData.sampleCustomCatalog(), DebugSampleData.sampleCustomCatalog())
        assertEquals(DebugSampleData.samplePregnancyState(), DebugSampleData.samplePregnancyState())
        assertEquals(DebugSampleData.samplePregnancyLogs(), DebugSampleData.samplePregnancyLogs())
        assertEquals(
            DebugSampleData.samplePregnancyAppointments(),
            DebugSampleData.samplePregnancyAppointments(),
        )
        assertEquals(
            DebugSampleData.sampleReproductiveEvents(),
            DebugSampleData.sampleReproductiveEvents(),
        )
    }
}
