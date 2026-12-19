package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CycleMergeTest {

    private fun date(month: Int, day: Int): LocalDate = LocalDate.of(2025, month, day)

    @Test
    fun `overlapping period merges into one range`() {
        val existing = Cycle(date(12, 11), date(12, 14))
        val candidate = Cycle(date(12, 13), date(12, 16))

        val result = mergeCycle(candidate, listOf(existing))

        assertEquals(Cycle(date(12, 11), date(12, 16)), result.merged)
        assertEquals(listOf(existing), result.absorbed)
    }

    @Test
    fun `adjacent periods merge on both sides`() {
        val existing = Cycle(date(12, 11), date(12, 14))

        val after = mergeCycle(Cycle(date(12, 15), date(12, 16)), listOf(existing))
        assertEquals(Cycle(date(12, 11), date(12, 16)), after.merged)
        assertEquals(listOf(existing), after.absorbed)

        val before = mergeCycle(Cycle(date(12, 9), date(12, 10)), listOf(existing))
        assertEquals(Cycle(date(12, 9), date(12, 14)), before.merged)
        assertEquals(listOf(existing), before.absorbed)
    }

    @Test
    fun `fully contained range keeps the existing boundaries`() {
        val existing = Cycle(date(12, 1), date(12, 10))
        val candidate = Cycle(date(12, 3), date(12, 4))

        val result = mergeCycle(candidate, listOf(existing))

        assertEquals(Cycle(date(12, 1), date(12, 10)), result.merged)
        assertEquals(listOf(existing), result.absorbed)
    }

    @Test
    fun `several periods are merged at once`() {
        val existing = listOf(
            Cycle(date(12, 1), date(12, 2)),
            Cycle(date(12, 5), date(12, 6)),
            Cycle(date(12, 8), date(12, 9)),
        )
        val candidate = Cycle(date(12, 3), date(12, 7))

        val result = mergeCycle(candidate, existing)

        assertEquals(Cycle(date(12, 1), date(12, 9)), result.merged)
        assertEquals(existing.toSet(), result.absorbed.toSet())
    }

    @Test
    fun `same start date merges without duplicating periods`() {
        val existing = Cycle(date(12, 11), date(12, 14))

        val result = mergeCycle(Cycle(date(12, 11)), listOf(existing))

        assertEquals(Cycle(date(12, 11), date(12, 14)), result.merged)
        assertEquals(listOf(existing), result.absorbed)
    }

    @Test
    fun `no existing periods returns the candidate unchanged`() {
        val closed = Cycle(date(12, 11), date(12, 16))
        val closedResult = mergeCycle(closed, emptyList())
        assertEquals(closed, closedResult.merged)
        assertTrue(closedResult.absorbed.isEmpty())

        val open = Cycle(date(12, 11))
        val openResult = mergeCycle(open, emptyList())
        assertEquals(Cycle(date(12, 11), null), openResult.merged)
        assertTrue(openResult.absorbed.isEmpty())
    }

    @Test
    fun `single day next to existing period extends it`() {
        val existing = Cycle(date(12, 11), date(12, 11))
        val candidate = Cycle(date(12, 12), date(12, 12))

        val result = mergeCycle(candidate, listOf(existing))

        assertEquals(Cycle(date(12, 11), date(12, 12)), result.merged)
        assertEquals(listOf(existing), result.absorbed)
    }

    @Test
    fun `open ended single day extends an existing period`() {
        val existing = Cycle(date(12, 11), date(12, 14))
        val candidate = Cycle(date(12, 15))

        val result = mergeCycle(candidate, listOf(existing))

        assertEquals(Cycle(date(12, 11), date(12, 15)), result.merged)
        assertEquals(listOf(existing), result.absorbed)
    }

    @Test
    fun `non touching periods are left alone`() {
        val existing = Cycle(date(12, 20), date(12, 22))
        val candidate = Cycle(date(12, 11), date(12, 16))

        val result = mergeCycle(candidate, listOf(existing))

        assertEquals(candidate, result.merged)
        assertTrue(result.absorbed.isEmpty())
    }

    @Test
    fun `unsorted existing periods are merged correctly`() {
        val existing = listOf(
            Cycle(date(12, 15), date(12, 16)),
            Cycle(date(12, 11), date(12, 12)),
        )
        val candidate = Cycle(date(12, 13), date(12, 14))

        val result = mergeCycle(candidate, existing)

        assertEquals(Cycle(date(12, 11), date(12, 16)), result.merged)
        assertEquals(existing.toSet(), result.absorbed.toSet())
    }

    @Test
    fun `predictions see one entry per real period after merging`() {
        val previous = Cycle(LocalDate.of(2025, 11, 13))
        val legacyPeriods = listOf(
            Cycle(date(12, 11)),
            Cycle(date(12, 13)),
            Cycle(date(12, 14)),
        )
        val candidate = Cycle(date(12, 11), date(12, 16))

        val result = mergeCycle(candidate, legacyPeriods)
        val mergedCycles = listOf(previous) + (legacyPeriods - result.absorbed.toSet()) + result.merged

        assertEquals(2, mergedCycles.size)
        assertEquals(listOf(28), recentCycleLengths(mergedCycles))
        assertEquals(28, averageCycleLength(mergedCycles))
        assertEquals(LocalDate.of(2026, 1, 8), estimateNextStart(mergedCycles))
    }
}
