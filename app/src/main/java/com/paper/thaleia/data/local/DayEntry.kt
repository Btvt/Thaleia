package com.paper.thaleia.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.LogLabel
import java.time.LocalDate

@Entity(tableName = "day_entries")
data class DayEntry(
    @PrimaryKey val date: LocalDate,
    val isPeriodDay: Boolean = false,
    val isPregnancyDay: Boolean = false,
    val flowLevel: FlowLevel? = null,
    // The column name stays "symptoms" so older databases keep working.
    @ColumnInfo(name = "symptoms")
    val labels: Set<LogLabel> = emptySet(),
    val note: String? = null,
    val weightKg: Float? = null,
    val customLabels: Set<String> = emptySet(),
) : java.io.Serializable
