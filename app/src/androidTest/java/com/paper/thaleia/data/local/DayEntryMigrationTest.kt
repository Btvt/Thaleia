package com.paper.thaleia.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.Symptom
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class DayEntryMigrationTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun migration2To4MigratesPeriodsAndDayLogsAndDropsOldTables() = runBlocking {
        val dbName = "day-entry-migration-test-${System.nanoTime()}.db"
        context.deleteDatabase(dbName)

        try {
            createVersion2Database(dbName)

            val database = Room.databaseBuilder(context, ThaleiaDatabase::class.java, dbName)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .allowMainThreadQueries()
                .build()
            try {
                val allEntries = database.dayEntryDao().getDateRange(
                    LocalDate.of(2025, 1, 1),
                    LocalDate.of(2025, 1, 31),
                )
                assertEquals(
                    listOf(
                        LocalDate.of(2025, 1, 1),
                        LocalDate.of(2025, 1, 2),
                        LocalDate.of(2025, 1, 3),
                        LocalDate.of(2025, 1, 10),
                        LocalDate.of(2025, 1, 15),
                        LocalDate.of(2025, 1, 16),
                        LocalDate.of(2025, 1, 20),
                    ),
                    allEntries.map { it.date },
                )

                val periodDays = database.dayEntryDao().getAllPeriodDays()
                assertEquals(
                    listOf(
                        LocalDate.of(2025, 1, 1),
                        LocalDate.of(2025, 1, 2),
                        LocalDate.of(2025, 1, 3),
                        LocalDate.of(2025, 1, 10),
                        LocalDate.of(2025, 1, 20),
                    ),
                    periodDays.map { it.date },
                )

                val multiDayFirst = database.dayEntryDao().get(LocalDate.of(2025, 1, 1))!!
                assertTrue(multiDayFirst.isPeriodDay)
                assertEquals(FlowLevel.MEDIUM, multiDayFirst.flowLevel)
                assertEquals(emptySet<Symptom>(), multiDayFirst.symptoms)
                assertNull(multiDayFirst.note)

                // Day log inside a period keeps its flow, symptoms and note.
                val logInsidePeriod = database.dayEntryDao().get(LocalDate.of(2025, 1, 2))!!
                assertTrue(logInsidePeriod.isPeriodDay)
                assertEquals(FlowLevel.HEAVY, logInsidePeriod.flowLevel)
                assertEquals(setOf(Symptom.CRAMPS, Symptom.MOOD_CHANGES), logInsidePeriod.symptoms)
                assertEquals("inside period", logInsidePeriod.note)

                // A day log without a flow must not erase the period's medium flow.
                val periodLogWithoutFlow = database.dayEntryDao().get(LocalDate.of(2025, 1, 3))!!
                assertTrue(periodLogWithoutFlow.isPeriodDay)
                assertEquals(FlowLevel.MEDIUM, periodLogWithoutFlow.flowLevel)
                assertEquals(emptySet<Symptom>(), periodLogWithoutFlow.symptoms)
                assertEquals("period log without flow", periodLogWithoutFlow.note)

                val singleDayPeriod = database.dayEntryDao().get(LocalDate.of(2025, 1, 10))!!
                assertTrue(singleDayPeriod.isPeriodDay)
                assertEquals(FlowLevel.MEDIUM, singleDayPeriod.flowLevel)
                assertEquals(emptySet<Symptom>(), singleDayPeriod.symptoms)
                assertNull(singleDayPeriod.note)

                val openPeriod = database.dayEntryDao().get(LocalDate.of(2025, 1, 20))!!
                assertTrue(openPeriod.isPeriodDay)
                assertEquals(FlowLevel.MEDIUM, openPeriod.flowLevel)
                assertEquals(emptySet<Symptom>(), openPeriod.symptoms)
                assertNull(openPeriod.note)

                val logOutsidePeriod = database.dayEntryDao().get(LocalDate.of(2025, 1, 15))!!
                assertFalse(logOutsidePeriod.isPeriodDay)
                assertEquals(FlowLevel.LIGHT, logOutsidePeriod.flowLevel)
                assertEquals(setOf(Symptom.HEADACHE), logOutsidePeriod.symptoms)
                assertEquals("outside period", logOutsidePeriod.note)

                val noteOnlyLog = database.dayEntryDao().get(LocalDate.of(2025, 1, 16))!!
                assertFalse(noteOnlyLog.isPeriodDay)
                assertNull(noteOnlyLog.flowLevel)
                assertEquals(emptySet<Symptom>(), noteOnlyLog.symptoms)
                assertEquals("note only", noteOnlyLog.note)

                // Old tables are dropped after their data is migrated.
                assertFalse(tableExists(database, "cycles"))
                assertFalse(tableExists(database, "day_logs"))
            } finally {
                database.close()
            }
        } finally {
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun dayEntryDaoUpsertsEmptySymptomsAndDeletesByDate() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(context, ThaleiaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val date = LocalDate.of(2025, 2, 1)
            val entry = DayEntry(date = date, isPeriodDay = true, flowLevel = FlowLevel.MEDIUM)
            database.dayEntryDao().upsert(entry)
            assertEquals(entry, database.dayEntryDao().get(date))

            database.dayEntryDao().upsert(
                entry.copy(flowLevel = FlowLevel.HEAVY, symptoms = setOf(Symptom.CRAMPS), note = "fake"),
            )
            assertEquals(
                DayEntry(
                    date = date,
                    isPeriodDay = true,
                    flowLevel = FlowLevel.HEAVY,
                    symptoms = setOf(Symptom.CRAMPS),
                    note = "fake",
                ),
                database.dayEntryDao().get(date),
            )

            database.dayEntryDao().delete(date)
            assertNull(database.dayEntryDao().get(date))
        } finally {
            database.close()
        }
    }

    private fun tableExists(database: ThaleiaDatabase, name: String): Boolean =
        database.openHelper.readableDatabase
            .query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = ?", arrayOf(name))
            .use { cursor -> cursor.moveToFirst() }

    private fun createVersion2Database(dbName: String) {
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()
        val sqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        try {
            sqlite.execSQL(
                "CREATE TABLE IF NOT EXISTS `cycles` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`startDate` INTEGER NOT NULL, " +
                    "`endDate` INTEGER)",
            )
            sqlite.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_cycles_startDate` " +
                    "ON `cycles` (`startDate`)",
            )
            sqlite.execSQL(
                "CREATE TABLE IF NOT EXISTS `day_logs` (" +
                    "`date` INTEGER NOT NULL, " +
                    "`symptoms` TEXT, " +
                    "`note` TEXT, " +
                    "`flowLevel` TEXT, " +
                    "PRIMARY KEY(`date`))",
            )
            sqlite.execSQL(
                "CREATE TABLE IF NOT EXISTS room_master_table " +
                    "(id INTEGER PRIMARY KEY,identity_hash TEXT)",
            )
            sqlite.execSQL(
                "INSERT OR REPLACE INTO room_master_table (id,identity_hash) " +
                    "VALUES(42, '9cd8d9c0698a5d318058f97813ccb419')",
            )

            insertCycle(sqlite, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 3))
            insertCycle(sqlite, LocalDate.of(2025, 1, 10), LocalDate.of(2025, 1, 10))
            insertCycle(sqlite, LocalDate.of(2025, 1, 20), null)

            insertDayLog(sqlite, LocalDate.of(2025, 1, 2), "cramps,mood_changes", "inside period", "heavy")
            insertDayLog(sqlite, LocalDate.of(2025, 1, 3), null, "period log without flow", null)
            insertDayLog(sqlite, LocalDate.of(2025, 1, 15), "headache", "outside period", "light")
            insertDayLog(sqlite, LocalDate.of(2025, 1, 16), null, "note only", null)

            sqlite.version = 2
        } finally {
            sqlite.close()
        }
    }

    private fun insertCycle(sqlite: SQLiteDatabase, start: LocalDate, end: LocalDate?) {
        sqlite.execSQL(
            "INSERT INTO `cycles` (`startDate`, `endDate`) VALUES (?, ?)",
            arrayOf<Any?>(start.toEpochDay(), end?.toEpochDay()),
        )
    }

    private fun insertDayLog(
        sqlite: SQLiteDatabase,
        date: LocalDate,
        symptoms: String?,
        note: String?,
        flowLevel: String?,
    ) {
        sqlite.execSQL(
            "INSERT INTO `day_logs` (`date`, `symptoms`, `note`, `flowLevel`) VALUES (?, ?, ?, ?)",
            arrayOf<Any?>(date.toEpochDay(), symptoms, note, flowLevel),
        )
    }
}
