package com.paper.thaleia.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface CycleDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(cycle: CycleEntity): Long

    @Update
    suspend fun update(cycle: CycleEntity)

    @Delete
    suspend fun delete(cycle: CycleEntity)

    @Query("DELETE FROM cycles WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM cycles")
    suspend fun deleteAll()

    @Query("SELECT * FROM cycles ORDER BY startDate ASC")
    suspend fun getCyclesOrderedByStartDate(): List<CycleEntity>

    @Query("SELECT * FROM cycles WHERE id = :id")
    suspend fun getById(id: Long): CycleEntity?
}
