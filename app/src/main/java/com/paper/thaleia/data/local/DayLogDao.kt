package com.paper.thaleia.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import java.time.LocalDate

@Dao
interface DayLogDao {
    @Query("SELECT * FROM day_logs WHERE date = :date")
    suspend fun getDayLog(date: LocalDate): DayLogEntity?

    @Upsert
    suspend fun save(dayLog: DayLogEntity)

    @Delete
    suspend fun delete(dayLog: DayLogEntity)

    @Query("DELETE FROM day_logs WHERE date = :date")
    suspend fun deleteByDate(date: LocalDate)

    @Query("SELECT date FROM day_logs")
    suspend fun getDates(): List<LocalDate>

    @Query("SELECT * FROM day_logs ORDER BY date ASC")
    suspend fun getAll(): List<DayLogEntity>

    @Query("DELETE FROM day_logs")
    suspend fun deleteAll()
}
