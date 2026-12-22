package com.paper.thaleia.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.data.local.ThaleiaDatabase
import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.LateCycleStatus
import com.paper.thaleia.domain.Period
import com.paper.thaleia.domain.Symptom
import com.paper.thaleia.domain.averageCycleLength
import com.paper.thaleia.domain.averagePeriodDuration
import com.paper.thaleia.domain.cyclePhaseForDate
import com.paper.thaleia.domain.estimateNextStart
import com.paper.thaleia.domain.fertileWindow
import com.paper.thaleia.domain.lateCycleStatus
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class DayEntryRepositoryTest {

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
    fun markPeriodDayUsesMediumDefaultAndReturnsPreviousState() = runBlocking {
        val date = LocalDate.of(2025, 6, 1)

        assertNull(repository.markPeriodDay(date))
        assertEquals(
            DayEntry(date = date, isPeriodDay = true, flowLevel = FlowLevel.MEDIUM),
            database.dayEntryDao().get(date),
        )

        val previous = repository.markPeriodDay(date, FlowLevel.HEAVY)
        assertEquals(
            DayEntry(date = date, isPeriodDay = true, flowLevel = FlowLevel.MEDIUM),
            previous,
        )
        assertEquals(
            DayEntry(date = date, isPeriodDay = true, flowLevel = FlowLevel.HEAVY),
            database.dayEntryDao().get(date),
        )
    }

    @Test
    fun markPeriodDayKeepsExistingFlowSymptomsAndNote() = runBlocking {
        val date = LocalDate.of(2025, 6, 2)
        repository.saveDayDetails(
            date = date,
            isPeriodDay = false,
            flow = FlowLevel.LIGHT,
            symptoms = setOf(Symptom.CRAMPS),
            note = "fake note",
        )

        val previous = repository.markPeriodDay(date)

        val expectedPrevious = DayEntry(
            date = date,
            isPeriodDay = false,
            flowLevel = FlowLevel.LIGHT,
            symptoms = setOf(Symptom.CRAMPS),
            note = "fake note",
        )
        assertEquals(expectedPrevious, previous)
        assertEquals(
            expectedPrevious.copy(isPeriodDay = true),
            database.dayEntryDao().get(date),
        )
    }

    @Test
    fun unmarkPeriodDayReturnsPreviousStateAndKeepsDetails() = runBlocking {
        val date = LocalDate.of(2025, 6, 3)
        repository.saveDayDetails(
            date = date,
            isPeriodDay = true,
            flow = FlowLevel.HEAVY,
            symptoms = setOf(Symptom.HEADACHE),
            note = "fake note",
        )

        val previous = repository.unmarkPeriodDay(date)

        assertEquals(
            DayEntry(
                date = date,
                isPeriodDay = true,
                flowLevel = FlowLevel.HEAVY,
                symptoms = setOf(Symptom.HEADACHE),
                note = "fake note",
            ),
            previous,
        )
        val current = database.dayEntryDao().get(date)!!
        assertFalse(current.isPeriodDay)
        assertNull(current.flowLevel)
        assertEquals(setOf(Symptom.HEADACHE), current.symptoms)
        assertEquals("fake note", current.note)
        assertNull(repository.unmarkPeriodDay(LocalDate.of(2025, 6, 4)))
    }

    @Test
    fun unmarkPeriodDayWithFlowOnlyDeletesTheEntry() = runBlocking {
        val date = LocalDate.of(2025, 6, 4)
        repository.markPeriodDay(date, FlowLevel.HEAVY)

        val previous = repository.unmarkPeriodDay(date)

        assertEquals(
            DayEntry(date = date, isPeriodDay = true, flowLevel = FlowLevel.HEAVY),
            previous,
        )
        assertNull(database.dayEntryDao().get(date))
    }

    @Test
    fun unmarkPeriodRemovesWholePeriodWithDetailsAndUndoRestoresAll() = runBlocking {
        val day1 = LocalDate.of(2025, 7, 1)
        val day2 = LocalDate.of(2025, 7, 2)
        val day3 = LocalDate.of(2025, 7, 3)
        val otherDay = LocalDate.of(2025, 7, 6)
        repository.markPeriodDay(day1, FlowLevel.LIGHT)
        repository.saveDayDetails(
            date = day2,
            isPeriodDay = true,
            flow = FlowLevel.HEAVY,
            symptoms = setOf(Symptom.CRAMPS),
            note = "fake note",
        )
        repository.markPeriodDay(day3, FlowLevel.MEDIUM)
        repository.markPeriodDay(otherDay, FlowLevel.MEDIUM)

        val previous = repository.unmarkPeriod(day2)

        assertEquals(listOf(day1, day2, day3), previous.map { it.date })
        assertNull(database.dayEntryDao().get(day1))
        assertEquals(
            DayEntry(
                date = day2,
                isPeriodDay = false,
                flowLevel = null,
                symptoms = setOf(Symptom.CRAMPS),
                note = "fake note",
            ),
            database.dayEntryDao().get(day2),
        )
        assertNull(database.dayEntryDao().get(day3))
        assertEquals(
            DayEntry(date = otherDay, isPeriodDay = true, flowLevel = FlowLevel.MEDIUM),
            database.dayEntryDao().get(otherDay),
        )
        assertEquals(
            listOf(Period(start = otherDay, end = otherDay, length = 1)),
            repository.getDerivedPeriods(),
        )

        repository.restoreDayEntries(previous.map { it.date to it })

        assertEquals(
            listOf(
                Period(start = day1, end = day3, length = 3),
                Period(start = otherDay, end = otherDay, length = 1),
            ),
            repository.getDerivedPeriods(),
        )
        assertEquals(
            DayEntry(
                date = day2,
                isPeriodDay = true,
                flowLevel = FlowLevel.HEAVY,
                symptoms = setOf(Symptom.CRAMPS),
                note = "fake note",
            ),
            database.dayEntryDao().get(day2),
        )
    }

    @Test
    fun unmarkPeriodReturnsEmptyForDayOutsideAnyPeriod() = runBlocking {
        repository.markPeriodDay(LocalDate.of(2025, 7, 1))

        val previous = repository.unmarkPeriod(LocalDate.of(2025, 7, 2))

        assertTrue(previous.isEmpty())
        assertEquals(
            DayEntry(
                date = LocalDate.of(2025, 7, 1),
                isPeriodDay = true,
                flowLevel = FlowLevel.MEDIUM,
            ),
            database.dayEntryDao().get(LocalDate.of(2025, 7, 1)),
        )
    }

    @Test
    fun quickToggleMarkUnmarkAndUndoRestoresTheDay() = runBlocking {
        val date = LocalDate.of(2025, 6, 8)
        repository.saveDayDetails(
            date = date,
            isPeriodDay = false,
            symptoms = setOf(Symptom.CRAMPS),
            note = "fake note",
        )
        val beforeMark = DayEntry(
            date = date,
            isPeriodDay = false,
            symptoms = setOf(Symptom.CRAMPS),
            note = "fake note",
        )

        val markPrevious = repository.markPeriodDay(date)
        assertEquals(beforeMark, markPrevious)
        assertTrue(database.dayEntryDao().get(date)!!.isPeriodDay)
        repository.restoreDayEntry(date, markPrevious)
        assertEquals(beforeMark, database.dayEntryDao().get(date))

        repository.markPeriodDay(date, FlowLevel.HEAVY)
        val unmarkPrevious = repository.unmarkPeriodDay(date)
        assertEquals(
            DayEntry(
                date = date,
                isPeriodDay = true,
                flowLevel = FlowLevel.HEAVY,
                symptoms = setOf(Symptom.CRAMPS),
                note = "fake note",
            ),
            unmarkPrevious,
        )
        assertFalse(database.dayEntryDao().get(date)!!.isPeriodDay)
        repository.restoreDayEntry(date, unmarkPrevious)
        assertEquals(true, database.dayEntryDao().get(date)!!.isPeriodDay)
    }

    @Test
    fun saveDayDetailsWithDefaultsOnlyCreatesMediumPeriodDay() = runBlocking {
        val date = LocalDate.of(2025, 6, 5)

        assertNull(repository.saveDayDetails(date = date, isPeriodDay = true))

        assertEquals(
            DayEntry(
                date = date,
                isPeriodDay = true,
                flowLevel = FlowLevel.MEDIUM,
                symptoms = emptySet(),
                note = null,
            ),
            database.dayEntryDao().get(date),
        )
    }

    @Test
    fun saveDayDetailsStoresAllFieldsAndReturnsPreviousState() = runBlocking {
        val date = LocalDate.of(2025, 6, 6)
        repository.saveDayDetails(date = date, isPeriodDay = true)

        val previous = repository.saveDayDetails(
            date = date,
            isPeriodDay = false,
            flow = FlowLevel.LIGHT,
            symptoms = setOf(Symptom.CRAMPS, Symptom.FATIGUE),
            note = "fake note",
        )

        assertEquals(
            DayEntry(date = date, isPeriodDay = true, flowLevel = FlowLevel.MEDIUM),
            previous,
        )
        assertEquals(
            DayEntry(
                date = date,
                isPeriodDay = false,
                flowLevel = FlowLevel.LIGHT,
                symptoms = setOf(Symptom.CRAMPS, Symptom.FATIGUE),
                note = "fake note",
            ),
            database.dayEntryDao().get(date),
        )
    }

    @Test
    fun deleteDayDetailsReturnsPreviousStateAndRemovesRow() = runBlocking {
        val date = LocalDate.of(2025, 6, 7)
        val stored = DayEntry(
            date = date,
            isPeriodDay = true,
            flowLevel = FlowLevel.HEAVY,
            symptoms = setOf(Symptom.BLOATING),
            note = "fake note",
        )
        repository.saveDayDetails(
            date = date,
            isPeriodDay = true,
            flow = FlowLevel.HEAVY,
            symptoms = setOf(Symptom.BLOATING),
            note = "fake note",
        )

        assertEquals(stored, repository.deleteDayDetails(date))
        assertNull(database.dayEntryDao().get(date))
        assertNull(repository.deleteDayDetails(date))
    }

    @Test
    fun derivedPeriodsGroupConsecutivePeriodDays() = runBlocking {
        val jan1 = LocalDate.of(2025, 1, 1)
        val jan2 = LocalDate.of(2025, 1, 2)
        val jan3 = LocalDate.of(2025, 1, 3)
        val jan5 = LocalDate.of(2025, 1, 5)
        listOf(jan1, jan2, jan3, jan5).forEach { repository.markPeriodDay(it) }

        assertEquals(
            listOf(
                Period(start = jan1, end = jan3, length = 3),
                Period(start = jan5, end = jan5, length = 1),
            ),
            repository.getDerivedPeriods(),
        )

        repository.unmarkPeriodDay(jan2)
        assertEquals(
            listOf(
                Period(start = jan1, end = jan1, length = 1),
                Period(start = jan3, end = jan3, length = 1),
                Period(start = jan5, end = jan5, length = 1),
            ),
            repository.getDerivedPeriods(),
        )
    }

    @Test
    fun derivedPeriodsMatchLegacyCyclePredictions() = runBlocking {
        val fakeCycles = listOf(
            Cycle(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 5)),
            Cycle(LocalDate.of(2025, 1, 29), LocalDate.of(2025, 2, 2)),
            Cycle(LocalDate.of(2025, 2, 27), LocalDate.of(2025, 3, 3)),
            Cycle(LocalDate.of(2025, 3, 27), LocalDate.of(2025, 3, 31)),
        )
        seedPeriodDays(fakeCycles)

        val phaseDate = LocalDate.of(2025, 4, 10)
        val lateDate = LocalDate.of(2025, 5, 26)

        val oldAverage = averageCycleLength(fakeCycles)
        val oldEstimate = estimateNextStart(fakeCycles)
        val oldDuration = averagePeriodDuration(fakeCycles)
        val oldPhase = cyclePhaseForDate(fakeCycles, oldAverage, oldDuration, phaseDate)
        val oldLate = lateCycleStatus(fakeCycles, lateDate)
        val oldFertile = fertileWindow(fakeCycles, phaseDate)

        val newCycles = repository.getCycles()
        val newAverage = repository.getAverageCycleLength()
        val newEstimate = repository.getEstimatedNextStart()
        val newDuration = repository.getAveragePeriodDuration()
        val newPhase = cyclePhaseForDate(newCycles, newAverage, newDuration, phaseDate)
        val newLate = lateCycleStatus(newCycles, lateDate)
        val newFertile = fertileWindow(newCycles, phaseDate)

        assertEquals(fakeCycles, newCycles)
        assertEquals(oldAverage, newAverage)
        assertEquals(oldEstimate, newEstimate)
        assertEquals(oldDuration, newDuration)
        assertEquals(oldPhase, newPhase)
        assertEquals(oldLate, newLate)
        assertEquals(oldFertile, newFertile)
        assertEquals(29, newAverage)
        assertEquals(LocalDate.of(2025, 5, 24), newEstimate)
        assertTrue(newLate is LateCycleStatus.Late)
    }

    private suspend fun seedPeriodDays(cycles: List<Cycle>) {
        cycles.forEach { cycle ->
            val end = cycle.endDate ?: cycle.startDate
            var day = cycle.startDate
            while (!day.isAfter(end)) {
                database.dayEntryDao().upsert(
                    DayEntry(
                        date = day,
                        isPeriodDay = true,
                        flowLevel = FlowLevel.MEDIUM,
                    ),
                )
                day = day.plusDays(1)
            }
        }
    }
}
