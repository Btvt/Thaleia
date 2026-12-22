package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DayRemovalTest {

    private fun date(month: Int, day: Int): LocalDate = LocalDate.of(2025, month, day)

    @Test
    fun `removing first day shrinks the period`() {
        val period = Cycle(date(12, 11), date(12, 15))

        val result = removeDayFromCycles(listOf(period), date(12, 11))

        assertEquals(
            listOf(Cycle(date(12, 12), date(12, 15))),
            result.remainingPeriods,
        )
        assertEquals(listOf(period), result.removedPeriods)
        assertEquals(listOf(Cycle(date(12, 12), date(12, 15))), result.addedPeriods)
    }

    @Test
    fun `removing last day shrinks the period`() {
        val period = Cycle(date(12, 11), date(12, 15))

        val result = removeDayFromCycles(listOf(period), date(12, 15))

        assertEquals(
            listOf(Cycle(date(12, 11), date(12, 14))),
            result.remainingPeriods,
        )
        assertEquals(listOf(period), result.removedPeriods)
        assertEquals(listOf(Cycle(date(12, 11), date(12, 14))), result.addedPeriods)
    }

    @Test
    fun `removing middle day splits the period around it`() {
        val period = Cycle(date(12, 11), date(12, 15))

        val result = removeDayFromCycles(listOf(period), date(12, 13))

        assertEquals(
            listOf(
                Cycle(date(12, 11), date(12, 12)),
                Cycle(date(12, 14), date(12, 15)),
            ),
            result.remainingPeriods,
        )
        assertEquals(listOf(period), result.removedPeriods)
        assertEquals(
            listOf(
                Cycle(date(12, 11), date(12, 12)),
                Cycle(date(12, 14), date(12, 15)),
            ),
            result.addedPeriods,
        )
    }

    @Test
    fun `removing the only day deletes the period`() {
        val period = Cycle(date(12, 11), date(12, 11))

        val result = removeDayFromCycles(listOf(period), date(12, 11))

        assertTrue(result.remainingPeriods.isEmpty())
        assertEquals(listOf(period), result.removedPeriods)
        assertTrue(result.addedPeriods.isEmpty())
    }

    @Test
    fun `removing the start of an open period deletes it`() {
        val period = Cycle(date(12, 11))

        val result = removeDayFromCycles(listOf(period), date(12, 11))

        assertTrue(result.remainingPeriods.isEmpty())
        assertEquals(listOf(period), result.removedPeriods)
        assertTrue(result.addedPeriods.isEmpty())
    }

    @Test
    fun `removing a day outside all periods changes nothing`() {
        val periods = listOf(
            Cycle(date(12, 11), date(12, 15)),
            Cycle(date(12, 20), date(12, 22)),
        )

        val result = removeDayFromCycles(periods, date(12, 18))

        assertEquals(periods, result.remainingPeriods)
        assertTrue(result.removedPeriods.isEmpty())
        assertTrue(result.addedPeriods.isEmpty())
    }

    @Test
    fun `days removed from periods reports only newly uncovered days`() {
        val previous = listOf(Cycle(date(12, 11), date(12, 15)))
        val current = listOf(
            Cycle(date(12, 11), date(12, 12)),
            Cycle(date(12, 14), date(12, 15)),
        )

        assertEquals(
            setOf(date(12, 13)),
            daysRemovedFromPeriods(previous, current),
        )
    }

    @Test
    fun `other periods remain and the result stays sorted`() {
        val target = Cycle(date(12, 11), date(12, 15))
        val later = Cycle(date(12, 20), date(12, 22))
        val earlier = Cycle(date(12, 1), date(12, 3))

        val result = removeDayFromCycles(listOf(later, target, earlier), date(12, 13))

        assertEquals(
            listOf(
                earlier,
                Cycle(date(12, 11), date(12, 12)),
                Cycle(date(12, 14), date(12, 15)),
                later,
            ),
            result.remainingPeriods,
        )
        assertEquals(listOf(target), result.removedPeriods)
    }
}
