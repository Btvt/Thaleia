package com.paper.thaleia.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [CycleEntity::class, DayLogEntity::class],
    version = 1,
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
                ).build().also { instance = it }
            }
    }
}
