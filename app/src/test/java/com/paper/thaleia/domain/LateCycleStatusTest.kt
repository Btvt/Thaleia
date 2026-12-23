package com.paper.thaleia.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class LateCycleStatusTest {

    private fun date(year: Int, month: Int, day: Int) = LocalDate.of(year, month, day)

    private val normalCycles = listOf(
        Cycle(date(2025, 1, 1)),
        Cycle(date(2025, 1, 29)),
    )

    @Test
    fun `no data gives no late status`() {
        assertNull(lateCycleStatus(emptyList(), date(2025, 2, 27)))
    }

    @Test
    fun `no prediction gives no late status`() {
        assertNull(lateCycleStatus(listOf(Cycle(date(2025, 1, 1))), date(2025, 2, 27)))
    }

    @Test
    fun `before the estimated start gives no late status`() {
        assertNull(lateCycleStatus(normalCycles, date(2025, 2, 25)))
    }

    @Test
    fun `one day past the estimated start is one day late`() {
        assertEquals(
            LateCycleStatus.Late(daysLate = 1),
            lateCycleStatus(normalCycles, date(2025, 2, 27)),
        )
    }

    @Test
    fun `many days past the estimated start counts each day`() {
        assertEquals(
            LateCycleStatus.Late(daysLate = 17),
            lateCycleStatus(normalCycles, date(2025, 3, 15)),
        )
    }

    @Test
    fun `a new period logged during the late period resets the status`() {
        val cycles = normalCycles + Cycle(date(2025, 3, 15))

        assertNull(lateCycleStatus(cycles, date(2025, 3, 15)))
    }

    @Test
    fun `exactly sixty days after the last start still counts`() {
        assertEquals(
            LateCycleStatus.Late(daysLate = 32),
            lateCycleStatus(normalCycles, date(2025, 3, 30)),
        )
    }

    @Test
    fun `irregular recent cycles do not show a late warning`() {
        val irregularCycles = listOf(
            Cycle(date(2025, 1, 1)),
            Cycle(date(2025, 1, 29)),
            Cycle(date(2025, 3, 15)),
        )

        assertNull(lateCycleStatus(irregularCycles, date(2025, 4, 20)))
    }

    @Test
    fun `beyond sixty days after the last start stops counting`() {
        assertEquals(
            LateCycleStatus.TooLongSinceLastStart,
            lateCycleStatus(normalCycles, date(2025, 3, 31)),
        )
    }
}
