package com.paper.thaleia.data

import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.data.local.DayEntryDao
import com.paper.thaleia.data.local.ThaleiaDatabase
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.Symptom
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations
import java.time.LocalDate

class CycleRepositoryTest {

    @Mock
    private lateinit var mockDatabase: ThaleiaDatabase

    @Mock
    private lateinit var mockDayEntryDao: DayEntryDao

    private lateinit var repository: CycleRepository

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        `when`(mockDatabase.dayEntryDao()).thenReturn(mockDayEntryDao)
        repository = CycleRepository(mockDatabase)
    }

    @Test
    fun testMarkPeriodDay_NewDay() = runTest {
        val date = LocalDate.now()
        
        // Mock that there's no existing day entry
        `when`(mockDayEntryDao.get(date)).thenReturn(null)

        // Call the function
        val result = repository.markPeriodDay(date, FlowLevel.HIGH)

        // Verify it returns null (no previous state)
        assert(result == null)

        // Verify DAO was called correctly
        verify(mockDayEntryDao).get(date)
        verify(mockDayEntryDao).upsert(
            DayEntry(
                date = date,
                isPeriodDay = true,
                flowLevel = FlowLevel.HIGH,
                symptoms = emptySet(),
                note = null
            )
        )
        verifyNoMoreInteractions(mockDayEntryDao)
    }

    @Test
    fun testMarkPeriodDay_ExistingDay() = runTest {
        val date = LocalDate.now()
        val existingEntry = DayEntry(
            date = date,
            isPeriodDay = false,
            flowLevel = FlowLevel.LOW,
            symptoms = setOf(Symptom.ACRIDITY),
            note = "Test note"
        )

        // Mock that there's an existing day entry
        `when`(mockDayEntryDao.get(date)).thenReturn(existingEntry)

        // Call the function
        val result = repository.markPeriodDay(date, FlowLevel.HIGH)

        // Verify it returns the previous state
        assert(result == existingEntry)

        // Verify DAO was called correctly
        verify(mockDayEntryDao).get(date)
        verify(mockDayEntryDao).upsert(
            DayEntry(
                date = date,
                isPeriodDay = true,
                flowLevel = FlowLevel.HIGH,
                symptoms = setOf(Symptom.ACRIDITY),
                note = "Test note"
            )
        )
        verifyNoMoreInteractions(mockDayEntryDao)
    }

    @Test
    fun testUnmarkPeriodDay_NewDay() = runTest {
        val date = LocalDate.now()
        
        // Mock that there's no existing day entry
        `when`(mockDayEntryDao.get(date)).thenReturn(null)

        // Call the function
        val result = repository.unmarkPeriodDay(date)

        // Verify it returns null (no previous state)
        assert(result == null)

        // Verify DAO was called correctly
        verify(mockDayEntryDao).get(date)
        verifyNoMoreInteractions(mockDayEntryDao)
    }

    @Test
    fun testUnmarkPeriodDay_ExistingPeriodDay() = runTest {
        val date = LocalDate.now()
        val existingEntry = DayEntry(
            date = date,
            isPeriodDay = true,
            flowLevel = FlowLevel.MEDIUM,
            symptoms = setOf(Symptom.ACRIDITY),
            note = "Test note"
        )

        // Mock that there's an existing day entry
        `when`(mockDayEntryDao.get(date)).thenReturn(existingEntry)

        // Call the function
        val result = repository.unmarkPeriodDay(date)

        // Verify it returns the previous state
        assert(result == existingEntry)

        // Verify DAO was called correctly
        verify(mockDayEntryDao).get(date)
        verify(mockDayEntryDao).upsert(
            DayEntry(
                date = date,
                isPeriodDay = false,
                flowLevel = FlowLevel.MEDIUM,
                symptoms = setOf(Symptom.ACRIDITY),
                note = "Test note"
            )
        )
        verifyNoMoreInteractions(mockDayEntryDao)
    }

    @Test
    fun testSaveDayDetails_NewDay() = runTest {
        val date = LocalDate.now()
        
        // Mock that there's no existing day entry
        `when`(mockDayEntryDao.get(date)).thenReturn(null)

        // Call the function
        val result = repository.saveDayDetails(
            date = date,
            isPeriodDay = true,
            flow = FlowLevel.HIGH,
            note = "Test note"
        )

        // Verify it returns null (no previous state)
        assert(result == null)

        // Verify DAO was called correctly
        verify(mockDayEntryDao).get(date)
        verify(mockDayEntryDao).upsert(
            DayEntry(
                date = date,
                isPeriodDay = true,
                flowLevel = FlowLevel.HIGH,
                symptoms = emptySet(),
                note = "Test note"
            )
        )
        verifyNoMoreInteractions(mockDayEntryDao)
    }

    @Test
    fun testSaveDayDetails_ExistingDay() = runTest {
        val date = LocalDate.now()
        val existingEntry = DayEntry(
            date = date,
            isPeriodDay = false,
            flowLevel = FlowLevel.LOW,
            symptoms = emptySet(),
            note = "Test note"
        )

        // Mock that there's an existing day entry
        `when`(mockDayEntryDao.get(date)).thenReturn(existingEntry)

        // Call the function
        val result = repository.saveDayDetails(
            date = date,
            isPeriodDay = true,
            flow = FlowLevel.HIGH,
            note = "Updated note"
        )

        // Verify it returns the previous state
        assert(result == existingEntry)

        // Verify DAO was called correctly
        verify(mockDayEntryDao).get(date)
        verify(mockDayEntryDao).upsert(
            DayEntry(
                date = date,
                isPeriodDay = true,
                flowLevel = FlowLevel.HIGH,
                symptoms = emptySet(),
                note = "Updated note"
            )
        )
        verifyNoMoreInteractions(mockDayEntryDao)
    }

    @Test
    fun testSaveDayDetails_WithDefaultFlow() = runTest {
        val date = LocalDate.now()
        val existingEntry = DayEntry(
            date = date,
            isPeriodDay = false,
            flowLevel = FlowLevel.LOW,
            symptoms = emptySet(),
            note = "Test note"
        )

        // Mock that there's an existing day entry
        `when`(mockDayEntryDao.get(date)).thenReturn(existingEntry)

        // Call the function with null flow (should default to MEDIUM)
        val result = repository.saveDayDetails(
            date = date,
            isPeriodDay = true,
            flow = null,
            note = "Updated note"
        )

        // Verify it returns the previous state
        assert(result == existingEntry)

        // Verify DAO was called correctly (flow should be MEDIUM)
        verify(mockDayEntryDao).get(date)
        verify(mockDayEntryDao).upsert(
            DayEntry(
                date = date,
                isPeriodDay = true,
                flowLevel = FlowLevel.MEDIUM,
                symptoms = emptySet(),
                note = "Updated note"
            )
        )
        verifyNoMoreInteractions(mockDayEntryDao)
    }

    @Test
    fun testDeleteDayDetails_NewDay() = runTest {
        val date = LocalDate.now()
        
        // Mock that there's no existing day entry
        `when`(mockDayEntryDao.get(date)).thenReturn(null)

        // Call the function
        val result = repository.deleteDayDetails(date)

        // Verify it returns null (no previous state)
        assert(result == null)

        // Verify DAO was called correctly
        verify(mockDayEntryDao).get(date)
        verifyNoMoreInteractions(mockDayEntryDao)
    }

    @Test
    fun testDeleteDayDetails_ExistingDay() = runTest {
        val date = LocalDate.now()
        val existingEntry = DayEntry(
            date = date,
            isPeriodDay = true,
            flowLevel = FlowLevel.MEDIUM,
            symptoms = setOf(Symptom.ACRIDITY),
            note = "Test note"
        )

        // Mock that there's an existing day entry
        `when`(mockDayEntryDao.get(date)).thenReturn(existingEntry)

        // Call the function
        val result = repository.deleteDayDetails(date)

        // Verify it returns the previous state
        assert(result == existingEntry)

        // Verify DAO was called correctly
        verify(mockDayEntryDao).get(date)
        verify(mockDayEntryDao).delete(date)
        verifyNoMoreInteractions(mockDayEntryDao)
    }

    @Test
    fun testGetDerivedPeriods() = runTest {
        val periodDays = setOf(
            LocalDate.of(2023, 1, 1),
            LocalDate.of(2023, 1, 2),
            LocalDate.of(2023, 1, 3)
        )
        
        // Mock that we get the period days from DAO
        `when`(mockDayEntryDao.getAllPeriodDays()).thenReturn(
            periodDays.map { 
                DayEntry(
                    date = it,
                    isPeriodDay = true,
                    flowLevel = FlowLevel.MEDIUM,
                    symptoms = emptySet(),
                    note = null
                )
            }
        )

        // Call the function
        val result = repository.getDerivedPeriods()

        // Verify DAO was called correctly and we got a proper result
        verify(mockDayEntryDao).getAllPeriodDays()
        assert(result.isNotEmpty())
        verifyNoMoreInteractions(mockDayEntryDao)
    }
}