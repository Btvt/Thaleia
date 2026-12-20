package com.paper.thaleia.data.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.Symptom
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class DayEntryMigrationTest {

    private lateinit var database: ThaleiaDatabase
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun setUp() {
        // Create a database with version 2 schema (before migration)
        database = Room.inMemoryDatabaseBuilder(context, ThaleiaDatabase::class.java)
            .addMigrations(MIGRATION_1_2)
            .build()
        
        // Insert test data into the old tables
        insertTestData()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun insertTestData() {
        // Insert some test cycles (periods) - both single-day and multi-day
        database.cycleDao().insert(CycleEntity(0, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 3)))
        database.cycleDao().insert(CycleEntity(0, LocalDate.of(2025, 1, 10), LocalDate.of(2025, 1, 10)))
        database.cycleDao().insert(CycleEntity(0, LocalDate.of(2025, 1, 20))) // Open period (no end date)

        // Insert some day logs
        database.dayLogDao().upsert(DayLogEntity(LocalDate.of(2025, 1, 2), setOf(Symptom.CRAMPS), "Cramps note", FlowLevel.HEAVY))
        database.dayLogDao().upsert(DayLogEntity(LocalDate.of(2025, 1, 15), null, "Another note"))
        database.dayLogDao().upsert(DayLogEntity(LocalDate.of(2025, 1, 25), setOf(Symptom.HEADACHE), null, FlowLevel.LIGHT))
    }

    @Test
    fun testMigration() {
        // Close the current database and reopen with version 3 to trigger migration
        database.close()
        
        database = Room.inMemoryDatabaseBuilder(context, ThaleiaDatabase::class.java)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .build()
        
        // Verify that the data was migrated correctly
        val dayEntries = database.dayEntryDao().getDateRange(
            LocalDate.of(2025, 1, 1),
            LocalDate.of(2025, 1, 31)
        )
        
        // Should have entries for all dates involved in periods and logs
        assertEquals(7, dayEntries.size) // 3 days from first period + 1 single-day period + 1 open period + 3 log days
        
        // Check that period days are marked correctly
        val periodDays = dayEntries.filter { it.isPeriodDay }
        assertEquals(4, periodDays.size) // Days 1, 2, 3 from first period and day 10 from single-day period
        
        // Check the open period (day 20)
        val openPeriodEntry = dayEntries.find { it.date == LocalDate.of(2025, 1, 20) }
        assertEquals(true, openPeriodEntry?.isPeriodDay)
        assertEquals(FlowLevel.MEDIUM, openPeriodEntry?.flowLevel)
        
        // Check that day logs data was merged properly
        val logDayEntry = dayEntries.find { it.date == LocalDate.of(2025, 1, 2) }
        assertEquals(true, logDayEntry?.isPeriodDay) // Should be marked as period day from the period
        assertEquals(setOf(Symptom.CRAMPS), logDayEntry?.symptoms)
        assertEquals("Cramps note", logDayEntry?.note)
        assertEquals(FlowLevel.HEAVY, logDayEntry?.flowLevel)
        
        val logDayEntry2 = dayEntries.find { it.date == LocalDate.of(2025, 1, 15) }
        assertEquals(false, logDayEntry2?.isPeriodDay) // Should not be a period day
        assertEquals(emptySet<Symptom>(), logDayEntry2?.symptoms)
        assertEquals("Another note", logDayEntry2?.note)
        assertEquals(null, logDayEntry2?.flowLevel)
    }
}