package com.paper.thaleia.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AutoBackupFrequencyTest {
    @Test
    fun `backup runs every day by default`() {
        assertEquals(AutoBackupFrequency.DAILY, AutoBackupFrequency.DEFAULT)
        assertEquals(AutoBackupFrequency.DAILY, AutoBackupFrequency.fromKey(null))
        assertEquals(AutoBackupFrequency.DAILY, AutoBackupFrequency.fromKey("unknown"))
    }

    @Test
    fun `every stored key maps back to its frequency`() {
        AutoBackupFrequency.entries.forEach { frequency ->
            assertEquals(frequency, AutoBackupFrequency.fromKey(frequency.storageKey))
        }
    }

    @Test
    fun `intervals match the labels`() {
        assertEquals(0, AutoBackupFrequency.OFF.intervalDays)
        assertEquals(1, AutoBackupFrequency.DAILY.intervalDays)
        assertEquals(7, AutoBackupFrequency.WEEKLY.intervalDays)
        assertEquals(30, AutoBackupFrequency.MONTHLY.intervalDays)
    }
}
