package com.paper.thaleia.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class DayLogDaoTest {
    private lateinit var database: ThaleiaDatabase
    private lateinit var dao: DayLogDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, ThaleiaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.dayLogDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun saveAndReadDayLog() = runBlocking {
        val date = LocalDate.of(2025, 3, 14)
        dao.save(
            DayLogEntity(
                date = date,
                symptoms = setOf("cramps", "fatigue"),
                note = "fake note",
            ),
        )

        val stored = dao.getDayLog(date)!!
        assertEquals(date, stored.date)
        assertEquals(setOf("cramps", "fatigue"), stored.symptoms)
        assertEquals("fake note", stored.note)
    }

    @Test
    fun saveUpdatesExistingDayLog() = runBlocking {
        val date = LocalDate.of(2025, 3, 14)
        dao.save(DayLogEntity(date = date, note = "first"))
        dao.save(DayLogEntity(date = date, symptoms = setOf("headache"), note = "second"))

        val stored = dao.getDayLog(date)!!
        assertEquals(setOf("headache"), stored.symptoms)
        assertEquals("second", stored.note)
    }

    @Test
    fun saveNullSymptomsAndNoteRoundTrips() = runBlocking {
        val date = LocalDate.of(2025, 3, 15)
        dao.save(DayLogEntity(date = date))

        val stored = dao.getDayLog(date)!!
        assertNull(stored.symptoms)
        assertNull(stored.note)
    }

    @Test
    fun deleteRemovesDayLog() = runBlocking {
        val date = LocalDate.of(2025, 3, 14)
        val log = DayLogEntity(date = date, note = "fake note")
        dao.save(log)
        dao.delete(log)

        assertNull(dao.getDayLog(date))
    }

    @Test
    fun deleteByDateRemovesDayLog() = runBlocking {
        val date = LocalDate.of(2025, 3, 14)
        dao.save(DayLogEntity(date = date, note = "fake note"))
        dao.deleteByDate(date)

        assertNull(dao.getDayLog(date))
    }

    @Test
    fun readMissingDayLogReturnsNull() = runBlocking {
        assertNull(dao.getDayLog(LocalDate.of(2025, 3, 14)))
    }
}
