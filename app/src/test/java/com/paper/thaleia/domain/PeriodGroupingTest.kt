package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PeriodGroupingTest {

    private fun date(year: Int, month: Int, day: Int) = LocalDate.of(year, month, day)

    @Test
    fun `empty set returns empty list`() {
        val result = groupPeriodDays(emptySet())
        assertEquals(emptyList<Period>(), result)
    }

    @Test
    fun `single day forms one period`() {
        val days = setOf(date(2025, 1, 1))
        val result = groupPeriodDays(days)
        assertEquals(1, result.size)
        assertEquals(date(2025, 1, 1), result[0].start)
        assertEquals(date(2025, 1, 1), result[0].end)
        assertEquals(1, result[0].length)
    }

    @Test
    fun `consecutive days form one period`() {
        val days = setOf(
            date(2025, 1, 1),
            date(2025, 1, 2),
            date(2025, 1, 3)
        )
        val result = groupPeriodDays(days)
        assertEquals(1, result.size)
        assertEquals(date(2025, 1, 1), result[0].start)
        assertEquals(date(2025, 1, 3), result[0].end)
        assertEquals(3, result[0].length)
    }

    @Test
    fun `two separate periods`() {
        val days = setOf(
            date(2025, 1, 1),
            date(2025, 1, 2),
            date(2025, 1, 10),
            date(2025, 1, 11)
        )
        val result = groupPeriodDays(days)
        assertEquals(2, result.size)
        assertEquals(date(2025, 1, 1), result[0].start)
        assertEquals(date(2025, 1, 2), result[0].end)
        assertEquals(2, result[0].length)
        assertEquals(date(2025, 1, 10), result[1].start)
        assertEquals(date(2025, 1, 11), result[1].end)
        assertEquals(2, result[1].length)
    }

    @Test
    fun `unsorted input is handled correctly`() {
        val days = setOf(
            date(2025, 1, 10),
            date(2025, 1, 1),
            date(2025, 1, 2),
            date(2025, 1, 3)
        )
        val result = groupPeriodDays(days)
        assertEquals(2, result.size)
        assertEquals(date(2025, 1, 1), result[0].start)
        assertEquals(date(2025, 1, 3), result[0].end)
        assertEquals(3, result[0].length)
        assertEquals(date(2025, 1, 10), result[1].start)
        assertEquals(date(2025, 1, 10), result[1].end)
        assertEquals(1, result[1].length)
    }

    @Test
    fun `gap of exactly one day starts new period`() {
        val days = setOf(
            date(2025, 1, 1),
            date(2025, 1, 2),
            date(2025, 1, 4),
            date(2025, 1, 5)
        )
        val result = groupPeriodDays(days)
        assertEquals(2, result.size)
        assertEquals(date(2025, 1, 1), result[0].start)
        assertEquals(date(2025, 1, 2), result[0].end)
        assertEquals(2, result[0].length)
        assertEquals(date(2025, 1, 4), result[1].start)
        assertEquals(date(2025, 1, 5), result[1].end)
        assertEquals(2, result[1].length)
    }

    @Test
    fun `month and year boundaries`() {
        val days = setOf(
            date(2025, 1, 31),
            date(2025, 2, 1),
            date(2025, 2, 2)
        )
        val result = groupPeriodDays(days)
        assertEquals(1, result.size)
        assertEquals(date(2025, 1, 31), result[0].start)
        assertEquals(date(2025, 2, 2), result[0].end)
        assertEquals(3, result[0].length)
    }

    @Test
    fun `complex case with multiple periods and boundaries`() {
        val days = setOf(
            date(2025, 1, 1),
            date(2025, 1, 2),
            date(2025, 1, 5),
            date(2025, 1, 6),
            date(2025, 2, 1),
            date(2025, 2, 2)
        )
        val result = groupPeriodDays(days)
        assertEquals(3, result.size)
        assertEquals(date(2025, 1, 1), result[0].start)
        assertEquals(date(2025, 1, 2), result[0].end)
        assertEquals(2, result[0].length)
        assertEquals(date(2025, 1, 5), result[1].start)
        assertEquals(date(2025, 1, 6), result[1].end)
        assertEquals(2, result[1].length)
        assertEquals(date(2025, 2, 1), result[2].start)
        assertEquals(date(2025, 2, 2), result[2].end)
        assertEquals(2, result[2].length)
    }
}