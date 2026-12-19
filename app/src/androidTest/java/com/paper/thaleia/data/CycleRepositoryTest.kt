package com.paper.thaleia.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.paper.thaleia.data.local.CycleEntity
import com.paper.thaleia.data.local.ThaleiaDatabase
import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.DayLog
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
        repository = CycleRepository(database)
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
        repository.saveDayLog(DayLog(date, setOf("cramps"), "fake note"))

        val stored = repository.getDayLog(date)!!
        assertEquals(setOf("cramps"), stored.symptoms)
        assertEquals("fake note", stored.note)

        repository.deleteDayLog(date)
        assertNull(repository.getDayLog(date))
    }
}
