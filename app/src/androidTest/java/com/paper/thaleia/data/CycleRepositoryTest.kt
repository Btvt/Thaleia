package com.paper.thaleia.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.paper.thaleia.data.local.ThaleiaDatabase
import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.DayLog
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
        repository = CycleRepository(database.cycleDao(), database.dayLogDao())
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
