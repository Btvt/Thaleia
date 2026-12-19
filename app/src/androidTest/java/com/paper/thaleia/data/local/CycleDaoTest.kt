package com.paper.thaleia.data.local

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class CycleDaoTest {
    private lateinit var database: ThaleiaDatabase
    private lateinit var dao: CycleDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, ThaleiaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.cycleDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertAndReadCyclesOrderedByStartDate() = runBlocking {
        val march = CycleEntity(startDate = LocalDate.of(2025, 3, 1))
        val january = CycleEntity(startDate = LocalDate.of(2025, 1, 1))
        val february = CycleEntity(startDate = LocalDate.of(2025, 2, 1))

        dao.insert(march)
        dao.insert(january)
        dao.insert(february)

        val starts = dao.getCyclesOrderedByStartDate().map { it.startDate }
        assertEquals(
            listOf(
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 2, 1),
                LocalDate.of(2025, 3, 1),
            ),
            starts,
        )
    }

    @Test
    fun insertAndReadRoundTripsOptionalEndDate() = runBlocking {
        val id = dao.insert(
            CycleEntity(
                startDate = LocalDate.of(2025, 1, 1),
                endDate = LocalDate.of(2025, 1, 5),
            ),
        )
        dao.insert(CycleEntity(startDate = LocalDate.of(2025, 1, 29)))

        val cycles = dao.getCyclesOrderedByStartDate()
        assertEquals(LocalDate.of(2025, 1, 5), cycles[0].endDate)
        assertNull(cycles[1].endDate)
        assertEquals(1L, id)
    }

    @Test
    fun updateCycleChangesEndDate() = runBlocking {
        val id = dao.insert(CycleEntity(startDate = LocalDate.of(2025, 1, 1)))
        dao.update(
            CycleEntity(
                id = id,
                startDate = LocalDate.of(2025, 1, 1),
                endDate = LocalDate.of(2025, 1, 4),
            ),
        )

        val stored = dao.getById(id)
        assertEquals(LocalDate.of(2025, 1, 4), stored?.endDate)
    }

    @Test
    fun deleteCycleRemovesOnlyThatRow() = runBlocking {
        val id = dao.insert(CycleEntity(startDate = LocalDate.of(2025, 1, 1)))
        val kept = CycleEntity(startDate = LocalDate.of(2025, 1, 29))
        dao.insert(kept)

        val stored = dao.getById(id)!!
        dao.delete(stored)

        val remaining = dao.getCyclesOrderedByStartDate()
        assertEquals(1, remaining.size)
        assertEquals(LocalDate.of(2025, 1, 29), remaining.first().startDate)
    }

    @Test
    fun deleteByIdRemovesRow() = runBlocking {
        val id = dao.insert(CycleEntity(startDate = LocalDate.of(2025, 1, 1)))
        dao.deleteById(id)
        assertTrue(dao.getCyclesOrderedByStartDate().isEmpty())
    }

    @Test
    fun duplicateStartDateIsRejected() = runBlocking {
        dao.insert(CycleEntity(startDate = LocalDate.of(2025, 1, 1)))
        assertThrows(SQLiteConstraintException::class.java) {
            runBlocking {
                dao.insert(CycleEntity(startDate = LocalDate.of(2025, 1, 1)))
            }
        }
    }

    @Test
    fun readEmptyDatabaseReturnsEmptyList() = runBlocking {
        assertTrue(dao.getCyclesOrderedByStartDate().isEmpty())
        assertNull(dao.getById(42L))
    }
}
