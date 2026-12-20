package com.paper.thaleia.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.LocalDate as JavaLocalDate

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `day_logs` ADD COLUMN `flowLevel` TEXT")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Create the new day_entries table
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `day_entries` (
                `date` INTEGER NOT NULL,
                `isPeriodDay` INTEGER NOT NULL DEFAULT 0,
                `flowLevel` TEXT,
                `symptoms` TEXT,
                `note` TEXT,
                PRIMARY KEY(`date`)
            )
        """.trimIndent())

        // Migrate existing periods to day_entries
        // First, process all cycles (periods) into day_entries
        db.query("SELECT * FROM cycles").use { cursor ->
            while (cursor.moveToNext()) {
                val startDate = JavaLocalDate.ofEpochDay(cursor.getLong(2)) // startDate column
                val endDate = cursor.getString(3)?.let { JavaLocalDate.parse(it) } // endDate column
                
                if (endDate != null) {
                    // Process full period: each day gets isPeriodDay = true, flow = medium
                    var currentDate = startDate
                    while (!currentDate.isAfter(endDate)) {
                        db.execSQL("""
                            INSERT OR REPLACE INTO day_entries 
                            (date, isPeriodDay, flowLevel) 
                            VALUES (?, ?, ?)
                        """.trimIndent(), arrayOf(
                            currentDate.toEpochDay(),
                            1,
                            "medium"
                        ))
                        currentDate = currentDate.plusDays(1)
                    }
                } else {
                    // Process open period: only start date gets isPeriodDay = true, flow = medium
                    db.execSQL("""
                        INSERT OR REPLACE INTO day_entries 
                        (date, isPeriodDay, flowLevel) 
                        VALUES (?, ?, ?)
                    """.trimIndent(), arrayOf(
                        startDate.toEpochDay(),
                        1,
                        "medium"
                    ))
                }
            }
        }

        // Migrate existing day_log entries into day_entries
        db.query("SELECT * FROM day_logs").use { cursor ->
            while (cursor.moveToNext()) {
                val date = JavaLocalDate.ofEpochDay(cursor.getLong(1)) // date column
                val symptoms = cursor.getString(2)
                val note = cursor.getString(3)
                val flowLevel = cursor.getString(4)
                
                // Check if this day already has a period entry
                db.query("SELECT isPeriodDay FROM day_entries WHERE date = ?", arrayOf(date.toEpochDay())).use { existingCursor ->
                    val isPeriodDay = if (existingCursor.moveToNext()) {
                        existingCursor.getInt(0) == 1
                    } else {
                        false
                    }
                    
                    // Update the entry with data from day_logs, keeping existing period info
                    db.execSQL("""
                        INSERT OR REPLACE INTO day_entries 
                        (date, isPeriodDay, flowLevel, symptoms, note) 
                        VALUES (?, ?, ?, ?, ?)
                    """.trimIndent(), arrayOf(
                        date.toEpochDay(),
                        if (isPeriodDay) 1 else 0,
                        flowLevel,
                        symptoms,
                        note
                    ))
                }
            }
        }

        // Drop old tables (but keep them for now as per instructions)
        // db.execSQL("DROP TABLE IF EXISTS day_logs")
        // db.execSQL("DROP TABLE IF EXISTS cycles")
    }
}

@Database(
    entities = [CycleEntity::class, DayLogEntity::class, DayEntry::class],
    version = 3,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class ThaleiaDatabase : RoomDatabase() {
    abstract fun cycleDao(): CycleDao
    abstract fun dayLogDao(): DayLogDao
    abstract fun dayEntryDao(): DayEntryDao

    companion object {
        @Volatile
        private var instance: ThaleiaDatabase? = null

        fun getInstance(context: Context): ThaleiaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ThaleiaDatabase::class.java,
                    "thaleia.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
    }
}
