package com.paper.thaleia.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import java.time.LocalDate

@Dao
interface DayEntryDao {
    @Query("SELECT * FROM day_entries WHERE date = :date")
    suspend fun get(date: LocalDate): DayEntry?

    @Query("SELECT * FROM day_entries WHERE isPeriodDay = 1 ORDER BY date ASC")
    suspend fun getAllPeriodDays(): List<DayEntry>

    @Query("SELECT * FROM day_entries WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC")
    suspend fun getDateRange(startDate: LocalDate, endDate: LocalDate): List<DayEntry>

    @Query("SELECT * FROM day_entries ORDER BY date ASC")
    suspend fun getAll(): List<DayEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(dayEntry: DayEntry)

    @Query("DELETE FROM day_entries WHERE date = :date")
    suspend fun delete(date: LocalDate)

    @Query("DELETE FROM day_entries")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM day_entries")
    suspend fun count(): Int
}