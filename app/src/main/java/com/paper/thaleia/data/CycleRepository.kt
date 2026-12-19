package com.paper.thaleia.data

import com.paper.thaleia.data.local.CycleDao
import com.paper.thaleia.data.local.DayLogDao
import com.paper.thaleia.data.local.toDomain
import com.paper.thaleia.data.local.toEntity
import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.DayLog
import com.paper.thaleia.domain.averageCycleLength
import com.paper.thaleia.domain.averagePeriodDuration
import com.paper.thaleia.domain.estimateNextStart
import java.time.LocalDate

class CycleRepository(
    private val cycleDao: CycleDao,
    private val dayLogDao: DayLogDao,
) {
    suspend fun getCycles(): List<Cycle> =
        cycleDao.getCyclesOrderedByStartDate().map { it.toDomain() }

    suspend fun addCycle(cycle: Cycle): Long =
        cycleDao.insert(cycle.toEntity())

    suspend fun updateCycle(id: Long, cycle: Cycle) =
        cycleDao.update(cycle.toEntity(id = id))

    suspend fun deleteCycle(id: Long) =
        cycleDao.deleteById(id)

    suspend fun getAverageCycleLength(): Int? =
        averageCycleLength(getCycles())

    suspend fun getEstimatedNextStart(): LocalDate? =
        estimateNextStart(getCycles())

    suspend fun getAveragePeriodDuration(): Int? =
        averagePeriodDuration(getCycles())

    suspend fun getDayLog(date: LocalDate): DayLog? =
        dayLogDao.getDayLog(date)?.toDomain()

    suspend fun saveDayLog(dayLog: DayLog) =
        dayLogDao.save(dayLog.toEntity())

    suspend fun deleteDayLog(date: LocalDate) =
        dayLogDao.deleteByDate(date)
}
