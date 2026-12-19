package com.paper.thaleia.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.Symptom
import java.time.LocalDate

@Entity(tableName = "day_logs")
data class DayLogEntity(
    @PrimaryKey val date: LocalDate,
    val symptoms: Set<Symptom>? = null,
    val note: String? = null,
    val flowLevel: FlowLevel? = null,
)
