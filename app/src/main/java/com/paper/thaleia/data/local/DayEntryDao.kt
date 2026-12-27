package com.paper.thaleia.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import java.time.LocalDate

@Dao
interface DayEntryDao {
    @Query("SELECT * FROM day_entries WHERE profileId = :profileId AND date = :date")
    suspend fun get(profileId: String, date: LocalDate): DayEntry?

    @Query("SELECT * FROM day_entries WHERE profileId = :profileId AND isPeriodDay = 1 ORDER BY date ASC")
    suspend fun getAllPeriodDays(profileId: String): List<DayEntry>

    @Query(
        "SELECT * FROM day_entries WHERE profileId = :profileId AND date BETWEEN :startDate AND :endDate ORDER BY date ASC",
    )
    suspend fun getDateRange(profileId: String, startDate: LocalDate, endDate: LocalDate): List<DayEntry>

    @Query("SELECT * FROM day_entries WHERE profileId = :profileId ORDER BY date ASC")
    suspend fun getAll(profileId: String): List<DayEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(dayEntry: DayEntry)

    @Query("DELETE FROM day_entries WHERE profileId = :profileId AND date = :date")
    suspend fun delete(profileId: String, date: LocalDate)

    @Query("DELETE FROM day_entries WHERE profileId = :profileId")
    suspend fun deleteAll(profileId: String)

    @Query("DELETE FROM day_entries")
    suspend fun deleteEverything()

    @Query("SELECT COUNT(*) FROM day_entries WHERE profileId = :profileId")
    suspend fun count(profileId: String): Int
}
