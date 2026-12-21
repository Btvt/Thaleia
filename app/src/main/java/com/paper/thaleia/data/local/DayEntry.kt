package com.paper.thaleia.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.Symptom
import java.time.LocalDate

@Entity(tableName = "day_entries")
data class DayEntry(
    @PrimaryKey val date: LocalDate,
    val isPeriodDay: Boolean = false,
    val flowLevel: FlowLevel? = null,
    val symptoms: Set<Symptom> = emptySet(),
    val note: String? = null,
) : java.io.Serializable