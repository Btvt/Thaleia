package com.paper.thaleia.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.paper.thaleia.data.local.ThaleiaDatabase
import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.DayLog
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.ImportMode
import com.paper.thaleia.domain.Symptom
import com.paper.thaleia.domain.ThaleiaExport
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class CycleRepositoryTest {
    private lateinit var database: ThaleiaDatabase
    private lateinit var repository: CycleRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, ThaleiaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CycleRepository(database, SettingsStore(context))
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun exportImportReplaceAndDeleteAll() = runBlocking {
        val period = Cycle(LocalDate.of(2025, 3, 1), LocalDate.of(2025, 3, 4))
        val logDate = LocalDate.of(2025, 3, 2)
        (0L..3L).forEach { offset ->
            repository.markPeriodDay(LocalDate.of(2025, 3, 1).plusDays(offset))
        }
        repository.saveDayDetails(
            date = logDate,
            isPeriodDay = true,
            flow = FlowLevel.LIGHT,
            symptoms = setOf(Symptom.CRAMPS),
            note = "fake note",
        )

        val export = repository.exportData("2025-03-15T10:30:00Z")
        assertEquals("2025-03-15T10:30:00Z", export.exportDate)
        assertEquals(4, export.dayEntries.size)
        assertEquals(1, export.dayLogCount)

        repository.markPeriodDay(LocalDate.of(2025, 4, 1))
        repository.saveDayDetails(
            date = LocalDate.of(2025, 4, 1),
            isPeriodDay = false,
            note = "extra fake note",
        )
        repository.importData(export, ImportMode.REPLACE)

        assertEquals(listOf(period), repository.getCycles())
        val stored = repository.getDayEntry(logDate)!!
        assertTrue(stored.isPeriodDay)
        assertEquals(FlowLevel.LIGHT, stored.flowLevel)
        assertEquals(setOf(Symptom.CRAMPS), stored.symptoms)
        assertEquals("fake note", stored.note)
        assertNull(repository.getDayEntry(LocalDate.of(2025, 4, 1)))

        repository.deleteAllData()

        assertTrue(repository.getCycles().isEmpty())
        assertTrue(repository.getDayEntries().isEmpty())
    }

    @Test
    fun importMergeUsesPeriodMergeRulesAndKeepsOtherLogs() = runBlocking {
        (0L..3L).forEach { offset ->
            repository.markPeriodDay(LocalDate.of(2025, 3, 1).plusDays(offset))
        }
        repository.saveDayDetails(
            date = LocalDate.of(2025, 3, 2),
            isPeriodDay = true,
            note = "existing fake note",
        )

        repository.importData(
            ThaleiaExport(
                exportDate = "2025-03-15T10:30:00Z",
                periods = listOf(Cycle(LocalDate.of(2025, 3, 3), LocalDate.of(2025, 3, 7))),
                dayLogs = listOf(
                    DayLog(
                        date = LocalDate.of(2025, 3, 2),
                        symptoms = setOf(Symptom.FATIGUE),
                        flow = FlowLevel.MEDIUM,
                    ),
                    DayLog(LocalDate.of(2025, 3, 5), note = "imported fake note"),
                ),
            ),
            ImportMode.MERGE,
        )

        assertEquals(
            listOf(Cycle(LocalDate.of(2025, 3, 1), LocalDate.of(2025, 3, 7))),
            repository.getCycles(),
        )
        val mergedLog = repository.getDayEntry(LocalDate.of(2025, 3, 2))!!
        assertEquals(setOf(Symptom.FATIGUE), mergedLog.symptoms)
        assertEquals(FlowLevel.MEDIUM, mergedLog.flowLevel)
        assertNull(mergedLog.note)
        assertEquals(
            "imported fake note",
            repository.getDayEntry(LocalDate.of(2025, 3, 5))!!.note,
        )
    }
}
