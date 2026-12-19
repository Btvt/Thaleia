package com.paper.thaleia.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "day_logs")
data class DayLogEntity(
    @PrimaryKey val date: LocalDate,
    val symptoms: Set<String>? = null,
    val note: String? = null,
)
