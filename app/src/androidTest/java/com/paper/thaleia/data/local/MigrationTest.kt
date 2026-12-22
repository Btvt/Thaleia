package com.paper.thaleia.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.LogLabel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @Test
    fun migration1To4MigratesDayLogsAndDropsOldTables() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration-test-${System.nanoTime()}.db"
        val date = LocalDate.of(2025, 3, 14)
        context.deleteDatabase(dbName)

        try {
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
                        "PRIMARY KEY(`date`))",
                )
                sqlite.execSQL(
                    "CREATE TABLE IF NOT EXISTS room_master_table " +
                        "(id INTEGER PRIMARY KEY,identity_hash TEXT)",
                )
                sqlite.execSQL(
                    "INSERT OR REPLACE INTO room_master_table (id,identity_hash) " +
                        "VALUES(42, 'c2c841ed43cb38b686cb7d4f93dc8317')",
                )
                sqlite.execSQL(
                    "INSERT INTO `day_logs` (`date`, `symptoms`, `note`) VALUES (?, ?, ?)",
                    arrayOf<Any?>(date.toEpochDay(), "cramps,mood_changes", "fake note"),
                )
                sqlite.version = 1
            } finally {
                sqlite.close()
            }

            val database = Room.databaseBuilder(context, ThaleiaDatabase::class.java, dbName)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                .allowMainThreadQueries()
                .build()
            try {
                val entity = database.dayEntryDao().get(date)
                assertNotNull(entity)
                assertNull(entity?.flowLevel)
                assertFalse(entity!!.isPeriodDay)
                assertEquals(setOf(LogLabel.CRAMPS, LogLabel.MOOD_CHANGES), entity.labels)
                assertEquals("fake note", entity.note)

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
    fun migration3To4DropsOldTablesAndPreservesDayEntries() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration-drop-legacy-test-${System.nanoTime()}.db"
        context.deleteDatabase(dbName)

        val expectedEntries = listOf(
            DayEntry(
                date = LocalDate.of(2025, 1, 1),
                isPeriodDay = true,
                flowLevel = FlowLevel.MEDIUM,
            ),
            DayEntry(
                date = LocalDate.of(2025, 1, 2),
                isPeriodDay = true,
                flowLevel = FlowLevel.HEAVY,
                labels = setOf(LogLabel.CRAMPS, LogLabel.MOOD_CHANGES),
                note = "fake note inside period",
            ),
            DayEntry(
                date = LocalDate.of(2025, 1, 3),
                isPeriodDay = true,
                flowLevel = FlowLevel.MEDIUM,
            ),
            DayEntry(
                date = LocalDate.of(2025, 1, 4),
                isPeriodDay = true,
                flowLevel = FlowLevel.MEDIUM,
            ),
            DayEntry(
                date = LocalDate.of(2025, 1, 15),
                isPeriodDay = false,
                flowLevel = FlowLevel.LIGHT,
                labels = setOf(LogLabel.HEADACHE),
                note = "fake note outside period",
            ),
            DayEntry(
                date = LocalDate.of(2025, 1, 20),
                isPeriodDay = false,
                flowLevel = null,
                labels = emptySet(),
                note = "fake note only",
            ),
            DayEntry(
                date = LocalDate.of(2025, 1, 29),
                isPeriodDay = true,
                flowLevel = FlowLevel.MEDIUM,
            ),
        )

        try {
            createVersion3DatabaseWithLegacyData(dbName, expectedEntries)

            val database = Room.databaseBuilder(context, ThaleiaDatabase::class.java, dbName)
                .addMigrations(MIGRATION_3_4, MIGRATION_4_5)
                .allowMainThreadQueries()
                .build()
            try {
                assertEquals(expectedEntries, database.dayEntryDao().getAll())
                assertFalse(tableExists(database, "cycles"))
                assertFalse(tableExists(database, "day_logs"))
                assertTrue(tableExists(database, "day_entries"))
            } finally {
                database.close()
            }
        } finally {
            context.deleteDatabase(dbName)
        }
    }

    private fun createVersion3DatabaseWithLegacyData(
        dbName: String,
        entries: List<DayEntry>,
    ) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()
        val sqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        try {
            sqlite.execSQL(
                "CREATE TABLE IF NOT EXISTS `cycles` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`startDate` INTEGER NOT NULL, `endDate` INTEGER)",
            )
            sqlite.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_cycles_startDate` " +
                    "ON `cycles` (`startDate`)",
            )
            sqlite.execSQL(
                "CREATE TABLE IF NOT EXISTS `day_logs` (" +
                    "`date` INTEGER NOT NULL, `symptoms` TEXT, `note` TEXT, " +
                    "`flowLevel` TEXT, PRIMARY KEY(`date`))",
            )
            sqlite.execSQL(
                "CREATE TABLE IF NOT EXISTS `day_entries` (" +
                    "`date` INTEGER NOT NULL, `isPeriodDay` INTEGER NOT NULL, " +
                    "`flowLevel` TEXT, `symptoms` TEXT NOT NULL, `note` TEXT, " +
                    "PRIMARY KEY(`date`))",
            )
            sqlite.execSQL(
                "CREATE TABLE IF NOT EXISTS room_master_table " +
                    "(id INTEGER PRIMARY KEY,identity_hash TEXT)",
            )
            sqlite.execSQL(
                "INSERT OR REPLACE INTO room_master_table (id,identity_hash) " +
                    "VALUES(42, 'd9c0e32b618a7a32631e7faba77fac4c')",
            )

            sqlite.execSQL(
                "INSERT INTO `cycles` (`startDate`, `endDate`) VALUES (?, ?)",
                arrayOf<Any?>(LocalDate.of(2025, 1, 1).toEpochDay(), LocalDate.of(2025, 1, 4).toEpochDay()),
            )
            sqlite.execSQL(
                "INSERT INTO `cycles` (`startDate`, `endDate`) VALUES (?, ?)",
                arrayOf<Any?>(LocalDate.of(2025, 1, 29).toEpochDay(), null),
            )
            sqlite.execSQL(
                "INSERT INTO `day_logs` (`date`, `symptoms`, `note`, `flowLevel`) VALUES (?, ?, ?, ?)",
                arrayOf<Any?>(
                    LocalDate.of(2025, 1, 2).toEpochDay(),
                    "cramps,mood_changes",
                    "fake note inside period",
                    "heavy",
                ),
            )
            sqlite.execSQL(
                "INSERT INTO `day_logs` (`date`, `symptoms`, `note`, `flowLevel`) VALUES (?, ?, ?, ?)",
                arrayOf<Any?>(
                    LocalDate.of(2025, 1, 15).toEpochDay(),
                    "headache",
                    "fake note outside period",
                    "light",
                ),
            )

            entries.forEach { entry ->
                sqlite.execSQL(
                    "INSERT INTO `day_entries` " +
                        "(`date`, `isPeriodDay`, `flowLevel`, `symptoms`, `note`) " +
                        "VALUES (?, ?, ?, ?, ?)",
                    arrayOf<Any?>(
                        entry.date.toEpochDay(),
                        if (entry.isPeriodDay) 1 else 0,
                        entry.flowLevel?.key,
                        entry.labels.map { it.key }.sorted().joinToString(","),
                        entry.note,
                    ),
                )
            }

            sqlite.version = 3
        } finally {
            sqlite.close()
        }
    }

    private fun tableExists(database: ThaleiaDatabase, name: String): Boolean =
        database.openHelper.readableDatabase
            .query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = ?", arrayOf(name))
            .use { cursor -> cursor.moveToFirst() }
}
