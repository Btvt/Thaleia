package com.paper.thaleia.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.paper.thaleia.data.local.CycleEntity
import com.paper.thaleia.data.local.ThaleiaDatabase
import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.DayLog
import com.paper.thaleia.domain.EndPeriodTodayResult
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.ImportMode
import com.paper.thaleia.domain.StartPeriodTodayResult
import com.paper.thaleia.domain.Symptom
import com.paper.thaleia.domain.ThaleiaExport
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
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
        repository = CycleRepository(database, com.paper.thaleia.data.SettingsStore(context))
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun fakeCycles(): List<Cycle> = listOf(
        Cycle(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 5)),
        Cycle(LocalDate.of(2025, 1, 29), LocalDate.of(2025, 2, 2)),
        Cycle(LocalDate.of(2025, 2, 27), LocalDate.of(2025, 3, 3)),
        Cycle(LocalDate.of(2025, 3, 27), LocalDate.of(2025, 3, 31)),
    )

    @Test
    fun predictionsUseStoredCycles() = runBlocking {
        fakeCycles().forEach { repository.addCycle(it) }

        assertEquals(29, repository.getAverageCycleLength())
        assertEquals(LocalDate.of(2025, 5, 24), repository.getEstimatedNextStart())
        assertEquals(5, repository.getAveragePeriodDuration())
    }

    @Test
    fun updateAndDeleteCycleById() = runBlocking {
        val id = repository.addCycle(Cycle(LocalDate.of(2025, 1, 1)))
        repository.updateCycle(id, Cycle(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 4)))

        assertEquals(LocalDate.of(2025, 1, 4), repository.getCycles().single().endDate)

        repository.deleteCycle(id)
        assertNull(repository.getAverageCycleLength())
        assertNull(repository.getEstimatedNextStart())
    }

    @Test
    fun addingOverlappingRangeMergesLegacySingleDayPeriods() = runBlocking {
        val dao = database.cycleDao()
        dao.insert(CycleEntity(startDate = LocalDate.of(2025, 11, 13)))
        dao.insert(CycleEntity(startDate = LocalDate.of(2025, 12, 11)))
        dao.insert(CycleEntity(startDate = LocalDate.of(2025, 12, 13)))
        dao.insert(CycleEntity(startDate = LocalDate.of(2025, 12, 14)))

        repository.addCycle(
            Cycle(LocalDate.of(2025, 12, 11), LocalDate.of(2025, 12, 16)),
        )

        val cycles = repository.getCycles()
        assertEquals(2, cycles.size)
        assertEquals(
            Cycle(LocalDate.of(2025, 12, 11), LocalDate.of(2025, 12, 16)),
            cycles.last(),
        )
        assertEquals(28, repository.getAverageCycleLength())
        assertEquals(LocalDate.of(2026, 1, 8), repository.getEstimatedNextStart())
    }

    @Test
    fun singleDayNextToExistingPeriodExtendsIt() = runBlocking {
        repository.addCycle(Cycle(LocalDate.of(2025, 12, 11), LocalDate.of(2025, 12, 11)))
        repository.addCycle(Cycle(LocalDate.of(2025, 12, 12), LocalDate.of(2025, 12, 12)))

        assertEquals(
            listOf(Cycle(LocalDate.of(2025, 12, 11), LocalDate.of(2025, 12, 12))),
            repository.getCycles(),
        )
    }

    @Test
    fun sameStartDateMergesWithoutConflict() = runBlocking {
        repository.addCycle(Cycle(LocalDate.of(2025, 12, 11), LocalDate.of(2025, 12, 14)))
        repository.addCycle(Cycle(LocalDate.of(2025, 12, 11), LocalDate.of(2025, 12, 16)))

        assertEquals(
            listOf(Cycle(LocalDate.of(2025, 12, 11), LocalDate.of(2025, 12, 16))),
            repository.getCycles(),
        )
    }

    @Test
    fun updateCycleMergesWithNeighbours() = runBlocking {
        repository.addCycle(Cycle(LocalDate.of(2025, 12, 1), LocalDate.of(2025, 12, 2)))
        val middleId = repository.addCycle(Cycle(LocalDate.of(2025, 12, 5), LocalDate.of(2025, 12, 6)))
        repository.addCycle(Cycle(LocalDate.of(2025, 12, 8), LocalDate.of(2025, 12, 9)))

        repository.updateCycle(
            middleId,
            Cycle(LocalDate.of(2025, 12, 3), LocalDate.of(2025, 12, 7)),
        )

        assertEquals(
            listOf(Cycle(LocalDate.of(2025, 12, 1), LocalDate.of(2025, 12, 9))),
            repository.getCycles(),
        )
    }

    @Test
    fun invalidRangeIsRejectedWithoutWriting() = runBlocking {
        try {
            repository.addCycle(
                Cycle(LocalDate.of(2025, 12, 16), LocalDate.of(2025, 12, 11)),
            )
            fail("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertTrue(repository.getCycles().isEmpty())
        }
    }

    @Test
    fun removingMiddleDaySplitsPeriodAndSnapshotRestoresIt() = runBlocking {
        repository.addCycle(
            Cycle(LocalDate.of(2025, 12, 1), LocalDate.of(2025, 12, 5)),
        )

        val snapshot = repository.removeDayFromPeriod(LocalDate.of(2025, 12, 3))

        assertEquals(
            listOf(
                Cycle(LocalDate.of(2025, 12, 1), LocalDate.of(2025, 12, 2)),
                Cycle(LocalDate.of(2025, 12, 4), LocalDate.of(2025, 12, 5)),
            ),
            repository.getCycles(),
        )

        repository.restoreCycles(snapshot!!)
        assertEquals(
            listOf(Cycle(LocalDate.of(2025, 12, 1), LocalDate.of(2025, 12, 5))),
            repository.getCycles(),
        )
    }

    @Test
    fun removingUnloggedDayReturnsNullAndKeepsPeriods() = runBlocking {
        repository.addCycle(
            Cycle(LocalDate.of(2025, 12, 1), LocalDate.of(2025, 12, 5)),
        )

        assertNull(repository.removeDayFromPeriod(LocalDate.of(2025, 12, 7)))
        assertEquals(
            listOf(Cycle(LocalDate.of(2025, 12, 1), LocalDate.of(2025, 12, 5))),
            repository.getCycles(),
        )
    }

    @Test
    fun deleteCycleReturnsSnapshotForUndo() = runBlocking {
        val firstId = repository.addCycle(
            Cycle(LocalDate.of(2025, 12, 1), LocalDate.of(2025, 12, 2)),
        )
        repository.addCycle(
            Cycle(LocalDate.of(2025, 12, 27), LocalDate.of(2025, 12, 28)),
        )

        val snapshot = repository.deleteCycle(firstId)

        assertEquals(
            listOf(Cycle(LocalDate.of(2025, 12, 27), LocalDate.of(2025, 12, 28))),
            repository.getCycles(),
        )

        repository.restoreCycles(snapshot!!)
        assertEquals(
            listOf(
                Cycle(LocalDate.of(2025, 12, 1), LocalDate.of(2025, 12, 2)),
                Cycle(LocalDate.of(2025, 12, 27), LocalDate.of(2025, 12, 28)),
            ),
            repository.getCycles(),
        )
    }

    @Test
    fun dayLogRoundTripsThroughRepository() = runBlocking {
        val date = LocalDate.of(2025, 3, 14)
        repository.saveDayLog(
            DayLog(
                date = date,
                symptoms = setOf(Symptom.CRAMPS, Symptom.MOOD_CHANGES),
                flow = FlowLevel.LIGHT,
                note = "fake note",
            ),
        )

        val stored = repository.getDayLog(date)!!
        assertEquals(setOf(Symptom.CRAMPS, Symptom.MOOD_CHANGES), stored.symptoms)
        assertEquals(FlowLevel.LIGHT, stored.flow)
        assertEquals("fake note", stored.note)
        assertEquals(setOf(date), repository.getDayLogDates())

        repository.deleteDayLog(date)
        assertNull(repository.getDayLog(date))
        assertTrue(repository.getDayLogDates().isEmpty())
    }

    @Test
    fun savingUpdatedDayLogReplacesExistingValues() = runBlocking {
        val date = LocalDate.of(2025, 3, 14)
        repository.saveDayLog(
            DayLog(date = date, symptoms = setOf(Symptom.CRAMPS), note = "first fake note"),
        )
        repository.saveDayLog(
            DayLog(
                date = date,
                symptoms = setOf(Symptom.NAUSEA),
                flow = FlowLevel.HEAVY,
                note = "second fake note",
            ),
        )

        val stored = repository.getDayLog(date)!!
        assertEquals(setOf(Symptom.NAUSEA), stored.symptoms)
        assertEquals(FlowLevel.HEAVY, stored.flow)
        assertEquals("second fake note", stored.note)
    }

    @Test
    fun savingEmptyDayLogDeletesExistingLog() = runBlocking {
        val date = LocalDate.of(2025, 3, 14)
        repository.saveDayLog(DayLog(date = date, note = "fake note"))
        assertEquals(setOf(date), repository.getDayLogDates())

        repository.saveDayLog(DayLog(date = date, note = "   "))

        assertNull(repository.getDayLog(date))
        assertTrue(repository.getDayLogDates().isEmpty())
    }

    @Test
    fun removingDayFromPeriodClearsFlowButKeepsSymptomsAndNote() = runBlocking {
        val day = LocalDate.of(2025, 12, 3)
        repository.addCycle(
            Cycle(LocalDate.of(2025, 12, 1), LocalDate.of(2025, 12, 5)),
        )
        repository.saveDayLog(
            DayLog(
                date = day,
                symptoms = setOf(Symptom.BLOATING),
                flow = FlowLevel.MEDIUM,
                note = "fake note",
            ),
        )

        repository.removeDayFromPeriod(day)

        val stored = repository.getDayLog(day)!!
        assertEquals(setOf(Symptom.BLOATING), stored.symptoms)
        assertEquals(FlowLevel.NONE, stored.flow)
        assertEquals("fake note", stored.note)
        assertEquals(setOf(day), repository.getDayLogDates())
    }

    @Test
    fun removingFlowOnlyDayFromPeriodDeletesEmptyLog() = runBlocking {
        val day = LocalDate.of(2025, 12, 3)
        repository.addCycle(
            Cycle(LocalDate.of(2025, 12, 1), LocalDate.of(2025, 12, 5)),
        )
        repository.saveDayLog(DayLog(date = day, flow = FlowLevel.MEDIUM))

        repository.removeDayFromPeriod(day)

        assertNull(repository.getDayLog(day))
        assertTrue(repository.getDayLogDates().isEmpty())
    }

    @Test
    fun deletingPeriodClearsFlowButKeepsDayDetails() = runBlocking {
        val day = LocalDate.of(2025, 12, 3)
        val id = repository.addCycle(
            Cycle(LocalDate.of(2025, 12, 1), LocalDate.of(2025, 12, 5)),
        )
        repository.saveDayLog(
            DayLog(
                date = day,
                symptoms = setOf(Symptom.HEADACHE),
                flow = FlowLevel.LIGHT,
                note = "fake note",
            ),
        )

        repository.deleteCycle(id)

        val stored = repository.getDayLog(day)!!
        assertEquals(setOf(Symptom.HEADACHE), stored.symptoms)
        assertEquals(FlowLevel.NONE, stored.flow)
        assertEquals("fake note", stored.note)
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
        assertEquals(setOf(logDate), repository.getDayLogDates())
        assertEquals("fake note", repository.getDayLog(logDate)!!.note)

        repository.deleteAllData()

        assertTrue(repository.getCycles().isEmpty())
        assertTrue(repository.getDayLogDates().isEmpty())
    }

    @Test
    fun importMergeUsesPeriodMergeRulesAndKeepsOtherLogs() = runBlocking {
        repository.addCycle(Cycle(LocalDate.of(2025, 3, 1), LocalDate.of(2025, 3, 4)))
        repository.saveDayLog(DayLog(LocalDate.of(2025, 3, 2), note = "existing fake note"))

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
        val mergedLog = repository.getDayLog(LocalDate.of(2025, 3, 2))!!
        assertEquals(setOf(Symptom.FATIGUE), mergedLog.symptoms)
        assertEquals(FlowLevel.MEDIUM, mergedLog.flow)
        assertNull(mergedLog.note)
        assertEquals("imported fake note", repository.getDayLog(LocalDate.of(2025, 3, 5))!!.note)
    }

    @Test
    fun startPeriodTodayCreatesOnceAndReportsAlreadyCovered() = runBlocking {
        val today = LocalDate.of(2025, 3, 10)

        val first = repository.startPeriodToday(today)
        val second = repository.startPeriodToday(today)

        assertTrue(first is StartPeriodTodayResult.Applied)
        assertEquals(StartPeriodTodayResult.AlreadyCovered, second)
        assertEquals(listOf(Cycle(today, null)), repository.getCycles())
    }

    @Test
    fun endPeriodTodayClosesOpenPeriodAndReportsWhenNoneIsOpen() = runBlocking {
        val today = LocalDate.of(2025, 3, 10)
        repository.addCycle(Cycle(LocalDate.of(2025, 3, 1)))

        val first = repository.endPeriodToday(today)
        val second = repository.endPeriodToday(today)

        assertTrue(first is EndPeriodTodayResult.Applied)
        assertEquals(EndPeriodTodayResult.NoOpenPeriod, second)
        assertEquals(
            listOf(Cycle(LocalDate.of(2025, 3, 1), today)),
            repository.getCycles(),
        )
    }
}
