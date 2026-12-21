package com.paper.thaleia.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.Symptom
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @Test
    fun migration1To2AddsFlowColumnAndPreservesExistingDayLog() = runBlocking {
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
                .addMigrations(MIGRATION_1_2)
                .allowMainThreadQueries()
                .build()
            try {
                val entity = database.dayLogDao().getDayLog(date)
                assertNotNull(entity)
                assertNull(entity?.flowLevel)

                val repository = CycleRepository(database, com.paper.thaleia.data.SettingsStore(context))
                val stored = repository.getDayLog(date)!!
                assertEquals(setOf(Symptom.CRAMPS, Symptom.MOOD_CHANGES), stored.symptoms)
                assertEquals(FlowLevel.NONE, stored.flow)
                assertEquals("fake note", stored.note)

                repository.saveDayLog(stored.copy(flow = FlowLevel.HEAVY))
                assertEquals(FlowLevel.HEAVY, repository.getDayLog(date)!!.flow)
            } finally {
                database.close()
            }
        } finally {
            context.deleteDatabase(dbName)
        }
    }
}
