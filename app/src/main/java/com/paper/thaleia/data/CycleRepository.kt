package com.paper.thaleia.data

import androidx.room.withTransaction
import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.data.local.ThaleiaDatabase
import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.CycleDurationSettings
import com.paper.thaleia.domain.CycleRecord
import com.paper.thaleia.domain.DayEntryValues
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.ImportMode
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.domain.Period
import com.paper.thaleia.domain.ThaleiaExport
import com.paper.thaleia.domain.effectiveCycleLength
import com.paper.thaleia.domain.effectivePeriodDuration
import com.paper.thaleia.domain.estimateNextStart
import com.paper.thaleia.domain.groupPeriodDays
import com.paper.thaleia.domain.markPeriodDayValues
import com.paper.thaleia.domain.periodContaining
import com.paper.thaleia.domain.planDayEntryImport
import com.paper.thaleia.domain.saveDayEntryValues
import com.paper.thaleia.domain.unmarkPeriodDayValues
import kotlinx.coroutines.CancellationException
import java.time.LocalDate

class CycleRepository(
    private val database: ThaleiaDatabase,
    private val settingsStore: SettingsStore,
    private val onCyclesChanged: suspend () -> Unit = {},
) {
    private val dayEntryDao = database.dayEntryDao()

    suspend fun getCycleRecords(): List<CycleRecord> =
        getCycles().mapIndexed { index, cycle ->
            CycleRecord(id = -(index + 1L), cycle = cycle)
        }

    suspend fun getCycles(): List<Cycle> =
        database.withTransaction {
            if (dayEntryDao.count() == 0) return@withTransaction emptyList()
            derivedPeriods().map { period -> Cycle(startDate = period.start, endDate = period.end) }
        }

    suspend fun getCycleDurationSettings(): CycleDurationSettings =
        settingsStore.loadCycleDurationSettings()

    suspend fun isShowCycleDayNumbers(): Boolean =
        settingsStore.loadShowCycleDayNumbers()

    suspend fun getAverageCycleLength(): Int? {
        val cycles = getCycles()
        return effectiveCycleLength(cycles, settingsStore.loadCycleDurationSettings())
    }

    suspend fun getEstimatedNextStart(): LocalDate? {
        val cycles = getCycles()
        return estimateNextStart(cycles, settingsStore.loadCycleDurationSettings())
    }

    suspend fun getAveragePeriodDuration(): Int? {
        val cycles = getCycles()
        return effectivePeriodDuration(cycles, settingsStore.loadCycleDurationSettings())
    }

    suspend fun isPauseTracking(): Boolean = settingsStore.loadReminderSettings().pauseTracking

    suspend fun getDayEntry(date: LocalDate): DayEntry? = dayEntryDao.get(date)

    suspend fun getDayEntries(): List<DayEntry> = dayEntryDao.getAll()

    suspend fun markPeriodDay(date: LocalDate, flow: FlowLevel = FlowLevel.MEDIUM): DayEntry? {
        val previousState = database.withTransaction {
            val previous = dayEntryDao.get(date)
            val updated = markPeriodDayValues(previous?.toValues(), date, flow)
            dayEntryDao.upsert(updated.toEntity())
            previous
        }
        notifyCyclesChanged()
        return previousState
    }

    suspend fun unmarkPeriodDay(date: LocalDate): DayEntry? {
        val previousState = database.withTransaction {
            val previous = dayEntryDao.get(date)
            val updated = unmarkPeriodDayValues(previous?.toValues())
            if (updated != null) {
                dayEntryDao.upsert(updated.toEntity())
            } else if (previous != null) {
                dayEntryDao.delete(date)
            }
            previous
        }
        if (previousState != null) notifyCyclesChanged()
        return previousState
    }

    /**
     * Removes the whole consecutive period that contains [date] in one transaction.
     * Returns the previous state of every changed day so the UI can undo.
     */
    suspend fun unmarkPeriod(date: LocalDate): List<DayEntry> {
        val previousStates = database.withTransaction {
            val periodDays = dayEntryDao.getAllPeriodDays()
            val period = periodContaining(periodDays.map { it.date }.toSet(), date)
                ?: return@withTransaction emptyList()
            val entriesByDate = periodDays.associateBy { it.date }
            val previous = mutableListOf<DayEntry>()
            var current = period.start
            while (!current.isAfter(period.end)) {
                val entry = entriesByDate[current]
                if (entry != null) {
                    previous.add(entry)
                    val updated = unmarkPeriodDayValues(entry.toValues())
                    if (updated != null) {
                        dayEntryDao.upsert(updated.toEntity())
                    } else {
                        dayEntryDao.delete(current)
                    }
                }
                current = current.plusDays(1)
            }
            previous
        }
        if (previousStates.isNotEmpty()) notifyCyclesChanged()
        return previousStates
    }

    suspend fun saveDayDetails(
        date: LocalDate,
        isPeriodDay: Boolean,
        flow: FlowLevel? = null,
        labels: Set<LogLabel> = emptySet(),
        customLabels: Set<String> = emptySet(),
        note: String? = null,
        weightKg: Float? = null,
    ): DayEntry? {
        val previousState = database.withTransaction {
            val previous = dayEntryDao.get(date)
            dayEntryDao.upsert(
                saveDayEntryValues(
                    date = date,
                    isPeriodDay = isPeriodDay,
                    flow = flow,
                    labels = labels,
                    customLabels = customLabels,
                    note = note,
                    weightKg = weightKg,
                ).toEntity(),
            )
            previous
        }
        notifyCyclesChanged()
        return previousState
    }

    suspend fun deleteDayDetails(date: LocalDate): DayEntry? {
        val previousState = database.withTransaction {
            val previous = dayEntryDao.get(date)
            if (previous != null) {
                dayEntryDao.delete(date)
            }
            previous
        }
        if (previousState != null) notifyCyclesChanged()
        return previousState
    }

    suspend fun restoreDayEntry(date: LocalDate, previous: DayEntry?) {
        restoreDayEntries(listOf(date to previous))
    }

    suspend fun restoreDayEntries(changes: List<Pair<LocalDate, DayEntry?>>) {
        database.withTransaction {
            changes.forEach { (date, previous) ->
                if (previous == null) {
                    dayEntryDao.delete(date)
                } else {
                    dayEntryDao.upsert(previous)
                }
            }
        }
        notifyCyclesChanged()
    }

    suspend fun getDerivedPeriods(): List<Period> =
        database.withTransaction {
            groupPeriodDays(periodDaysSet())
        }

    private suspend fun periodDaysSet(): Set<LocalDate> =
        dayEntryDao.getAllPeriodDays().map { it.date }.toSet()

    private suspend fun derivedPeriods(): List<Period> =
        groupPeriodDays(periodDaysSet())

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
            val plan = planDayEntryImport(
                existingDayEntries = dayEntryDao.getAll(),
                export = export,
                mode = mode,
            )
            dayEntryDao.deleteAll()
            plan.dayEntries.forEach { dayEntryDao.upsert(it) }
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
        }
        notifyCyclesChanged()
    }

    suspend fun replaceAllDayEntries(entries: List<DayEntry>) {
        database.withTransaction {
            dayEntryDao.deleteAll()
            entries.forEach { dayEntryDao.upsert(it) }
        }
        notifyCyclesChanged()
    }

    private suspend fun notifyCyclesChanged() {
        try {
            onCyclesChanged()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    private fun DayEntry.toValues(): DayEntryValues = DayEntryValues(
        date = date,
        isPeriodDay = isPeriodDay,
        flowLevel = flowLevel,
        labels = labels,
        customLabels = customLabels,
        note = note,
        weightKg = weightKg,
    )

    private fun DayEntryValues.toEntity(): DayEntry = DayEntry(
        date = date,
        isPeriodDay = isPeriodDay,
        flowLevel = flowLevel,
        labels = labels,
        customLabels = customLabels,
        note = note,
        weightKg = weightKg,
    )
}
