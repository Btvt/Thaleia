package com.paper.thaleia.ui.logperiod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class LogPeriodValidationTest {

    private val start = LocalDate.of(2025, 3, 10)

    @Test
    fun `optional end date is valid when absent`() {
        assertNull(validatePeriodDates(start, null))
    }

    @Test
    fun `end date equal to start date is valid`() {
        assertNull(validatePeriodDates(start, start))
    }

    @Test
    fun `end date after start date is valid`() {
        assertNull(validatePeriodDates(start, start.plusDays(4)))
    }

    @Test
    fun `end date before start date is rejected`() {
        assertEquals(
            LogPeriodError.END_BEFORE_START,
            validatePeriodDates(start, start.minusDays(1)),
        )
    }
}
