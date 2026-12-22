package com.paper.thaleia.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `day_logs` ADD COLUMN `flowLevel` TEXT")
    }
}

private data class MigratedDayEntry(
    val date: Long,
    val isPeriodDay: Boolean,
    val flowLevel: String?,
    val symptoms: String,
    val note: String?,
)

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `day_entries` (
                `date` INTEGER NOT NULL,
                `isPeriodDay` INTEGER NOT NULL,
                `flowLevel` TEXT,
                `symptoms` TEXT NOT NULL,
                `note` TEXT,
                PRIMARY KEY(`date`)
            )
            """.trimIndent(),
        )

        val entries = linkedMapOf<Long, MigratedDayEntry>()

        db.query("SELECT `startDate`, `endDate` FROM `cycles`").use { cursor ->
            val startIndex = cursor.getColumnIndexOrThrow("startDate")
            val endIndex = cursor.getColumnIndexOrThrow("endDate")
            while (cursor.moveToNext()) {
                val start = cursor.getLong(startIndex)
                val end = if (cursor.isNull(endIndex)) start else cursor.getLong(endIndex)
                var day = start
                while (day <= end) {
                    entries[day] = MigratedDayEntry(
                        date = day,
                        isPeriodDay = true,
                        flowLevel = "medium",
                        symptoms = "",
                        note = null,
                    )
                    day += 1
                }
            }
        }

        db.query("SELECT `date`, `symptoms`, `note`, `flowLevel` FROM `day_logs`").use { cursor ->
            val dateIndex = cursor.getColumnIndexOrThrow("date")
            val symptomsIndex = cursor.getColumnIndexOrThrow("symptoms")
            val noteIndex = cursor.getColumnIndexOrThrow("note")
            val flowIndex = cursor.getColumnIndexOrThrow("flowLevel")
            while (cursor.moveToNext()) {
                val date = cursor.getLong(dateIndex)
                val existing = entries[date]
                val symptoms = if (cursor.isNull(symptomsIndex)) {
                    existing?.symptoms.orEmpty()
                } else {
                    cursor.getString(symptomsIndex)
                }
                val note = if (cursor.isNull(noteIndex)) {
                    existing?.note
                } else {
                    cursor.getString(noteIndex)
                }
                val flowLevel = if (cursor.isNull(flowIndex)) {
                    existing?.flowLevel
                } else {
                    cursor.getString(flowIndex)
                }
                entries[date] = MigratedDayEntry(
                    date = date,
                    isPeriodDay = existing?.isPeriodDay ?: false,
                    flowLevel = flowLevel,
                    symptoms = symptoms,
                    note = note,
                )
            }
        }

        entries.values.forEach { entry ->
            db.execSQL(
                """
                INSERT OR REPLACE INTO `day_entries`
                    (`date`, `isPeriodDay`, `flowLevel`, `symptoms`, `note`)
                VALUES (?, ?, ?, ?, ?)
                """.trimIndent(),
                arrayOf<Any?>(
                    entry.date,
                    if (entry.isPeriodDay) 1 else 0,
                    entry.flowLevel,
                    entry.symptoms,
                    entry.note,
                ),
            )
        }
    }
}

// Per-day entries hold all data, so the old tables can be dropped.
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS `cycles`")
        db.execSQL("DROP TABLE IF EXISTS `day_logs`")
    }
}

// Labels and weight are new day details; old symptom keys stay valid label keys.
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `day_entries` ADD COLUMN `weightKg` REAL")
    }
}

@Database(
    entities = [DayEntry::class],
    version = 5,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class ThaleiaDatabase : RoomDatabase() {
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { instance = it }
            }
    }
}
