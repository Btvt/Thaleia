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

@Database(
    entities = [CycleEntity::class, DayLogEntity::class],
    version = 2,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class ThaleiaDatabase : RoomDatabase() {
    abstract fun cycleDao(): CycleDao

    abstract fun dayLogDao(): DayLogDao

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
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}
