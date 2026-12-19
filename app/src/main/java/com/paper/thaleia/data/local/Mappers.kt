package com.paper.thaleia.data.local

import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.DayLog

fun CycleEntity.toDomain(): Cycle = Cycle(
    startDate = startDate,
    endDate = endDate,
)

fun Cycle.toEntity(id: Long = 0): CycleEntity = CycleEntity(
    id = id,
    startDate = startDate,
    endDate = endDate,
)

fun DayLogEntity.toDomain(): DayLog = DayLog(
    date = date,
    symptoms = symptoms.orEmpty(),
    note = note,
)

fun DayLog.toEntity(): DayLogEntity = DayLogEntity(
    date = date,
    symptoms = symptoms.ifEmpty { null },
    note = note,
)
