package com.paper.thaleia

import com.paper.thaleia.domain.LogCategory
import com.paper.thaleia.domain.LogLabel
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
    fun `sample data is deterministic`() {
        assertEquals(DebugSampleData.sampleEntries(), DebugSampleData.sampleEntries())
    }
}
