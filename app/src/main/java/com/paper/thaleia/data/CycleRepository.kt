package com.paper.thaleia.data

import androidx.room.withTransaction
import com.paper.thaleia.data.local.CycleEntity
import com.paper.thaleia.data.local.ThaleiaDatabase
import com.paper.thaleia.data.local.toDomain
import com.paper.thaleia.data.local.toEntity
import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.CycleRecord
import com.paper.thaleia.domain.DayLog
import com.paper.thaleia.domain.averageCycleLength
import com.paper.thaleia.domain.averagePeriodDuration
import com.paper.thaleia.domain.estimateNextStart
import com.paper.thaleia.domain.mergeCycle
import com.paper.thaleia.domain.removeDayFromCycles
import java.time.LocalDate

class CycleRepository(
    private val database: ThaleiaDatabase,
) {
    private val cycleDao = database.cycleDao()
    private val dayLogDao = database.dayLogDao()

    suspend fun getCycleRecords(): List<CycleRecord> =
        cycleDao.getCyclesOrderedByStartDate().map { entity ->
            CycleRecord(id = entity.id, cycle = entity.toDomain())
        }

    suspend fun getCycles(): List<Cycle> =
        getCycleRecords().map { it.cycle }

    suspend fun addCycle(cycle: Cycle): Long {
        requireValidRange(cycle)
        return database.withTransaction {
            val existing = cycleDao.getCyclesOrderedByStartDate()
            val result = mergeCycle(cycle, existing.map { it.toDomain() })
            deleteAbsorbed(existing, result.absorbed)
            cycleDao.insert(result.merged.toEntity())
        }
    }

    suspend fun updateCycle(id: Long, cycle: Cycle) {
        requireValidRange(cycle)
        database.withTransaction {
            cycleDao.getById(id) ?: throw IllegalArgumentException("Period not found")
            val others = cycleDao.getCyclesOrderedByStartDate().filter { it.id != id }
            val result = mergeCycle(cycle, others.map { it.toDomain() })
            deleteAbsorbed(others, result.absorbed)
            cycleDao.update(result.merged.toEntity(id = id))
        }
    }

    suspend fun removeDayFromPeriod(day: LocalDate): List<Cycle>? =
        database.withTransaction {
            val existing = cycleDao.getCyclesOrderedByStartDate()
            val previous = existing.map { it.toDomain() }
            val result = removeDayFromCycles(previous, day)
            if (result.removedPeriods.isEmpty()) return@withTransaction null

            val removedSet = result.removedPeriods.toSet()
            existing
                .filter { it.toDomain() in removedSet }
                .forEach { cycleDao.deleteById(it.id) }
            result.addedPeriods.forEach { cycleDao.insert(it.toEntity()) }
            previous
        }

    suspend fun deleteCycle(id: Long): List<Cycle>? =
        database.withTransaction {
            val existing = cycleDao.getCyclesOrderedByStartDate()
            if (existing.none { it.id == id }) return@withTransaction null
            cycleDao.deleteById(id)
            existing.map { it.toDomain() }
        }

    suspend fun restoreCycles(cycles: List<Cycle>) {
        database.withTransaction {
            cycleDao.deleteAll()
            cycles.forEach { cycleDao.insert(it.toEntity()) }
        }
    }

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

    private fun requireValidRange(cycle: Cycle) {
        val endDate = cycle.endDate
        require(endDate == null || !endDate.isBefore(cycle.startDate)) {
            "End date must not be before start date"
        }
    }

    private suspend fun deleteAbsorbed(existing: List<CycleEntity>, absorbed: List<Cycle>) {
        if (absorbed.isEmpty()) return
        val absorbedSet = absorbed.toSet()
        existing
            .filter { it.toDomain() in absorbedSet }
            .forEach { cycleDao.deleteById(it.id) }
    }
}
