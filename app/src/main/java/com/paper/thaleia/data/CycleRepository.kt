package com.paper.thaleia.data

import androidx.room.withTransaction
import com.paper.thaleia.data.local.CycleEntity
import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.data.local.ThaleiaDatabase
import com.paper.thaleia.data.local.toDomain
import com.paper.thaleia.data.local.toEntity
import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.CycleRecord
import com.paper.thaleia.domain.DayLog
import com.paper.thaleia.domain.EndPeriodTodayResult
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.ImportMode
import com.paper.thaleia.domain.Period
import com.paper.thaleia.domain.StartPeriodTodayResult
import com.paper.thaleia.domain.Symptom
import com.paper.thaleia.domain.ThaleiaExport
import com.paper.thaleia.domain.averageCycleLength
import com.paper.thaleia.domain.averagePeriodDuration
import com.paper.thaleia.domain.convertLegacyToDayEntries
import com.paper.thaleia.domain.daysRemovedFromPeriods
import com.paper.thaleia.domain.endPeriodToday as planEndPeriodToday
import com.paper.thaleia.domain.estimateNextStart
import com.paper.thaleia.domain.groupPeriodDays
import com.paper.thaleia.domain.isEmpty
import com.paper.thaleia.domain.mergeCycle
import com.paper.thaleia.domain.normalized
import com.paper.thaleia.domain.planDayEntryImport
import com.paper.thaleia.domain.removeDayFromCycles
import com.paper.thaleia.domain.startPeriodToday as planStartPeriodToday
import kotlinx.coroutines.CancellationException
import java.time.LocalDate

class CycleRepository(
    private val database: ThaleiaDatabase,
    private val settingsStore: SettingsStore,
    private val onCyclesChanged: suspend () -> Unit = {},
) {
    private val cycleDao = database.cycleDao()
    private val dayLogDao = database.dayLogDao()
    private val dayEntryDao = database.dayEntryDao()

    suspend fun getCycleRecords(): List<CycleRecord> {
        val derived = derivedCyclesOrNull()
        if (derived != null) {
            return derived.mapIndexed { index, cycle ->
                CycleRecord(id = -(index + 1L), cycle = cycle)
            }
        }
        return cycleDao.getCyclesOrderedByStartDate().map { entity ->
            CycleRecord(id = entity.id, cycle = entity.toDomain())
        }
    }

    suspend fun getCycles(): List<Cycle> =
        derivedCyclesOrNull()
            ?: cycleDao.getCyclesOrderedByStartDate().map { it.toDomain() }

    suspend fun addCycle(cycle: Cycle): Long {
        requireValidRange(cycle)
        val id = database.withTransaction {
            val existing = cycleDao.getCyclesOrderedByStartDate()
            val result = mergeCycle(cycle, existing.map { it.toDomain() })
            deleteAbsorbed(existing, result.absorbed)
            cycleDao.insert(result.merged.toEntity())
        }
        notifyCyclesChanged()
        return id
    }

    suspend fun updateCycle(id: Long, cycle: Cycle) {
        requireValidRange(cycle)
        database.withTransaction {
            val existing = cycleDao.getCyclesOrderedByStartDate()
            if (existing.none { it.id == id }) {
                throw IllegalArgumentException("Period not found")
            }
            val previous = existing.map { it.toDomain() }
            val others = existing.filter { it.id != id }
            val otherCycles = others.map { it.toDomain() }
            val result = mergeCycle(cycle, otherCycles)
            deleteAbsorbed(others, result.absorbed)
            cycleDao.update(result.merged.toEntity(id = id))
            val current = otherCycles - result.absorbed.toSet() + result.merged
            clearFlowOnRemovedDays(previous, current)
        }
        notifyCyclesChanged()
    }

    suspend fun removeDayFromPeriod(day: LocalDate): List<Cycle>? {
        val snapshot = database.withTransaction {
            val existing = cycleDao.getCyclesOrderedByStartDate()
            val previous = existing.map { it.toDomain() }
            val result = removeDayFromCycles(previous, day)
            if (result.removedPeriods.isEmpty()) return@withTransaction null

            val removedSet = result.removedPeriods.toSet()
            existing
                .filter { it.toDomain() in removedSet }
                .forEach { cycleDao.deleteById(it.id) }
            result.addedPeriods.forEach { cycleDao.insert(it.toEntity()) }
            clearFlowOnRemovedDays(previous, result.remainingPeriods)
            previous
        }
        if (snapshot != null) notifyCyclesChanged()
        return snapshot
    }

    suspend fun deleteCycle(id: Long): List<Cycle>? {
        val snapshot = database.withTransaction {
            val existing = cycleDao.getCyclesOrderedByStartDate()
            if (existing.none { it.id == id }) return@withTransaction null
            val previous = existing.map { it.toDomain() }
            cycleDao.deleteById(id)
            val current = existing.filter { it.id != id }.map { it.toDomain() }
            clearFlowOnRemovedDays(previous, current)
            previous
        }
        if (snapshot != null) notifyCyclesChanged()
        return snapshot
    }

    suspend fun restoreCycles(cycles: List<Cycle>) {
        database.withTransaction {
            cycleDao.deleteAll()
            cycles.forEach { cycleDao.insert(it.toEntity()) }
        }
        notifyCyclesChanged()
    }

    suspend fun startPeriodToday(today: LocalDate = LocalDate.now()): StartPeriodTodayResult {
        val result = database.withTransaction {
            val existing = cycleDao.getCyclesOrderedByStartDate()
            val previous = existing.map { it.toDomain() }
            when (val plan = planStartPeriodToday(previous, today)) {
                StartPeriodTodayResult.AlreadyCovered -> plan
                is StartPeriodTodayResult.Applied -> {
                    deleteAbsorbed(existing, plan.absorbed)
                    cycleDao.insert(plan.merged.toEntity())
                    plan
                }
            }
        }
        if (result is StartPeriodTodayResult.Applied) notifyCyclesChanged()
        return result
    }

    suspend fun endPeriodToday(today: LocalDate = LocalDate.now()): EndPeriodTodayResult {
        val result = database.withTransaction {
            val existing = cycleDao.getCyclesOrderedByStartDate()
            val previous = existing.map { it.toDomain() }
            when (val plan = planEndPeriodToday(previous, today)) {
                EndPeriodTodayResult.NoOpenPeriod,
                EndPeriodTodayResult.EndBeforeStart -> plan
                is EndPeriodTodayResult.Applied -> {
                    val affected = (plan.absorbed + plan.target).toSet()
                    existing
                        .filter { it.toDomain() in affected }
                        .forEach { cycleDao.deleteById(it.id) }
                    cycleDao.insert(plan.merged.toEntity())
                    clearFlowOnRemovedDays(previous, previous - affected + plan.merged)
                    plan
                }
            }
        }
        if (result is EndPeriodTodayResult.Applied) notifyCyclesChanged()
        return result
    }

    suspend fun getAverageCycleLength(): Int? =
        averageCycleLength(getCycles())

    suspend fun getEstimatedNextStart(): LocalDate? =
        estimateNextStart(getCycles())

    suspend fun getAveragePeriodDuration(): Int? =
        averagePeriodDuration(getCycles())

    suspend fun getDayLog(date: LocalDate): DayLog? =
        dayLogDao.getDayLog(date)?.toDomain()

    suspend fun getDayLogDates(): Set<LocalDate> =
        dayLogDao.getDates().toSet()

    suspend fun getDayLogs(): List<DayLog> =
        dayLogDao.getAll().map { it.toDomain() }

    suspend fun saveDayLog(dayLog: DayLog) {
        val normalized = dayLog.normalized()
        database.withTransaction {
            if (normalized.isEmpty()) {
                dayLogDao.deleteByDate(normalized.date)
            } else {
                dayLogDao.save(normalized.toEntity())
            }
        }
    }

    suspend fun deleteDayLog(date: LocalDate) =
        dayLogDao.deleteByDate(date)

    suspend fun markPeriodDay(date: LocalDate, flow: FlowLevel = FlowLevel.MEDIUM): DayEntry? =
        database.withTransaction {
            val previousState = dayEntryDao.get(date)
            val existingFlow = previousState?.flowLevel?.takeUnless { it == FlowLevel.NONE }
            val nextFlow = when {
                flow != FlowLevel.MEDIUM -> flow
                existingFlow != null -> existingFlow
                else -> flow
            }
            val updated = previousState?.copy(
                isPeriodDay = true,
                flowLevel = nextFlow,
            ) ?: DayEntry(
                date = date,
                isPeriodDay = true,
                flowLevel = nextFlow,
            )
            dayEntryDao.upsert(updated)
            previousState
        }

    suspend fun unmarkPeriodDay(date: LocalDate): DayEntry? =
        database.withTransaction {
            val previousState = dayEntryDao.get(date)
            if (previousState != null) {
                dayEntryDao.upsert(previousState.copy(isPeriodDay = false))
            }
            previousState
        }

    suspend fun saveDayDetails(
        date: LocalDate,
        isPeriodDay: Boolean,
        flow: FlowLevel? = null,
        symptoms: Set<Symptom> = emptySet(),
        note: String? = null,
    ): DayEntry? =
        database.withTransaction {
            val previousState = dayEntryDao.get(date)
            val finalFlow = if (isPeriodDay) flow ?: FlowLevel.MEDIUM else flow
            dayEntryDao.upsert(
                DayEntry(
                    date = date,
                    isPeriodDay = isPeriodDay,
                    flowLevel = finalFlow,
                    symptoms = symptoms,
                    note = note,
                )
            )
            previousState
        }

    suspend fun deleteDayDetails(date: LocalDate): DayEntry? =
        database.withTransaction {
            val previousState = dayEntryDao.get(date)
            if (previousState != null) {
                dayEntryDao.delete(date)
            }
            previousState
        }

    suspend fun getDerivedPeriods(): List<Period> =
        database.withTransaction {
            groupPeriodDays(periodDaysSet())
        }

    private suspend fun periodDaysSet(): Set<LocalDate> =
        dayEntryDao.getAllPeriodDays().map { it.date }.toSet()

    private suspend fun derivedPeriods(): List<Period> =
        groupPeriodDays(periodDaysSet())

    private suspend fun derivedCyclesOrNull(): List<Cycle>? =
        database.withTransaction {
            if (dayEntryDao.count() == 0) return@withTransaction null
            derivedPeriods().map { period -> Cycle(startDate = period.start, endDate = period.end) }
        }

    suspend fun exportData(exportDate: String): ThaleiaExport =
        database.withTransaction {
            val settings = settingsStore.loadReminderSettings()
            ThaleiaExport(
                exportDate = exportDate,
                dayEntries = dayEntryDao.getAll(),
                pauseTracking = settings.pauseTracking,
            )
        }

    suspend fun importData(export: ThaleiaExport, mode: ImportMode) {
        database.withTransaction {
            val existingEntries = if (dayEntryDao.count() == 0) {
                convertLegacyToDayEntries(
                    periods = cycleDao.getCyclesOrderedByStartDate().map { it.toDomain() },
                    dayLogs = dayLogDao.getAll().map { it.toDomain() },
                )
            } else {
                dayEntryDao.getAll()
            }
            val plan = planDayEntryImport(
                existingDayEntries = existingEntries,
                export = export,
                mode = mode,
            )
            dayEntryDao.deleteAll()
            plan.dayEntries.forEach { dayEntryDao.upsert(it) }
            syncLegacyTables(plan.dayEntries)
        }
        notifyCyclesChanged()

        if (export.formatVersion >= 2) {
            val currentSettings = settingsStore.loadReminderSettings()
            val updatedSettings = currentSettings.copy(pauseTracking = export.pauseTracking)
            settingsStore.saveReminderSettings(updatedSettings)
        }
    }

    suspend fun deleteAllData() {
        database.withTransaction {
            dayEntryDao.deleteAll()
            cycleDao.deleteAll()
            dayLogDao.deleteAll()
        }
    }

    private suspend fun syncLegacyTables(entries: List<DayEntry>) {
        cycleDao.deleteAll()
        val periods = groupPeriodDays(
            entries.filter { it.isPeriodDay }.mapTo(mutableSetOf()) { it.date },
        )
        periods.forEach { period ->
            cycleDao.insert(Cycle(startDate = period.start, endDate = period.end).toEntity())
        }

        dayLogDao.deleteAll()
        entries.mapNotNull { entry ->
            val flow = entry.flowLevel ?: FlowLevel.NONE
            val hasCustomFlow = entry.flowLevel != null &&
                entry.flowLevel != FlowLevel.NONE &&
                !(entry.isPeriodDay && entry.flowLevel == FlowLevel.MEDIUM)
            val hasDetails = entry.symptoms.isNotEmpty() || entry.note != null || hasCustomFlow
            if (hasDetails) {
                DayLog(
                    date = entry.date,
                    symptoms = entry.symptoms,
                    flow = flow,
                    note = entry.note,
                )
            } else {
                null
            }
        }.forEach { dayLog ->
            dayLogDao.save(dayLog.toEntity())
        }
    }

    private fun requireValidRange(cycle: Cycle) {
        val endDate = cycle.endDate
        require(endDate == null || !endDate.isBefore(cycle.startDate)) {
            "End date must not be before start date"
        }
    }

    private suspend fun notifyCyclesChanged() {
        try {
            onCyclesChanged()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    private suspend fun deleteAbsorbed(existing: List<CycleEntity>, absorbed: List<Cycle>) {
        if (absorbed.isEmpty()) return
        val absorbedSet = absorbed.toSet()
        existing
            .filter { it.toDomain() in absorbedSet }
            .forEach { cycleDao.deleteById(it.id) }
    }

    private suspend fun clearFlowOnRemovedDays(previous: List<Cycle>, current: List<Cycle>) {
        daysRemovedFromPeriods(previous, current).forEach { day ->
            val existing = dayLogDao.getDayLog(day)?.toDomain() ?: return@forEach
            if (existing.flow == FlowLevel.NONE) return@forEach
            val cleared = existing.copy(flow = FlowLevel.NONE)
            if (cleared.isEmpty()) {
                dayLogDao.deleteByDate(day)
            } else {
                dayLogDao.save(cleared.toEntity())
            }
        }
    }
}
