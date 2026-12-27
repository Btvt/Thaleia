package com.paper.thaleia.data

import androidx.room.withTransaction
import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.data.local.ThaleiaDatabase
import com.paper.thaleia.domain.BackupSettings
import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.CycleDurationSettings
import com.paper.thaleia.domain.CycleRecord
import com.paper.thaleia.domain.DayEntryValues
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.ImportMode
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.domain.PARTNER_SHARE_HISTORY_DAYS
import com.paper.thaleia.domain.PARTNER_SHARE_MAX_APPOINTMENTS
import com.paper.thaleia.domain.PARTNER_SHARE_PERIOD_MONTHS
import com.paper.thaleia.domain.PartnerShareAppointment
import com.paper.thaleia.domain.PartnerShareCategory
import com.paper.thaleia.domain.PartnerShareNote
import com.paper.thaleia.domain.PartnerSharePayload
import com.paper.thaleia.domain.PartnerSharePeriod
import com.paper.thaleia.domain.PartnerShareSymptoms
import com.paper.thaleia.domain.Period
import com.paper.thaleia.domain.PregnancyAppointment
import com.paper.thaleia.domain.PregnancyLogEntry
import com.paper.thaleia.domain.PregnancyState
import com.paper.thaleia.domain.ReproductiveEvent
import com.paper.thaleia.domain.StoredDocument
import com.paper.thaleia.domain.ThaleiaExport
import com.paper.thaleia.domain.cyclePhaseForDate
import com.paper.thaleia.domain.currentCycleDay
import com.paper.thaleia.domain.effectiveCycleLength
import com.paper.thaleia.domain.effectivePeriodDuration
import com.paper.thaleia.domain.effectiveStartDate
import com.paper.thaleia.domain.estimateNextStart
import com.paper.thaleia.domain.groupPeriodDays
import com.paper.thaleia.domain.markPeriodDayValues
import com.paper.thaleia.domain.markPregnancyDayValues
import com.paper.thaleia.domain.mergePartnerShareEntries
import com.paper.thaleia.domain.periodContaining
import com.paper.thaleia.domain.planDayEntryImport
import com.paper.thaleia.domain.planReproductiveEventImport
import com.paper.thaleia.domain.pregnancyDueDateFromLmp
import com.paper.thaleia.domain.pregnancyFillDates
import com.paper.thaleia.domain.pregnancyStartClearDates
import com.paper.thaleia.domain.pregnancyStartFillDates
import com.paper.thaleia.domain.saveDayEntryValues
import com.paper.thaleia.domain.unmarkPeriodDayValues
import com.paper.thaleia.domain.unmarkPregnancyDayValues
import kotlinx.coroutines.CancellationException
import java.time.LocalDate

data class PregnancyCancelResult(
    val dayChanges: List<Pair<LocalDate, DayEntry?>>,
    val previousState: PregnancyState,
    val previousPauseTracking: Boolean,
    val previousLogs: List<PregnancyLogEntry>,
    val previousAppointments: List<PregnancyAppointment>,
)

class CycleRepository(
    private val database: ThaleiaDatabase,
    private val settingsStore: SettingsStore,
    private val onCyclesChanged: suspend () -> Unit = {},
    private val onPregnancyChanged: suspend () -> Unit = {},
) {
    private val dayEntryDao = database.dayEntryDao()

    private fun activeProfileId(): String = settingsStore.activeProfileId.value

    suspend fun getCycleRecords(): List<CycleRecord> =
        getCycles().mapIndexed { index, cycle ->
            CycleRecord(id = -(index + 1L), cycle = cycle)
        }

    suspend fun getCycles(): List<Cycle> =
        database.withTransaction {
            if (dayEntryDao.count(activeProfileId()) == 0) return@withTransaction emptyList()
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

    suspend fun isPregnancyActive(): Boolean = settingsStore.loadPregnancyState().active

    suspend fun getPregnancyState(): PregnancyState = settingsStore.loadPregnancyState()

    suspend fun savePregnancyState(state: PregnancyState) {
        settingsStore.savePregnancyState(state)
        notifyCyclesChanged()
    }

    /** Lets widgets and reminders refresh after a pregnancy state change. */
    suspend fun notifyPregnancyStateChanged() {
        notifyCyclesChanged()
    }

    fun getPregnancyLogs(): List<PregnancyLogEntry> = settingsStore.loadPregnancyLogs()

    fun savePregnancyLogs(logs: List<PregnancyLogEntry>) = settingsStore.savePregnancyLogs(logs)

    fun getPregnancyAppointments(): List<PregnancyAppointment> =
        settingsStore.loadPregnancyAppointments()

    fun savePregnancyAppointments(appointments: List<PregnancyAppointment>) = 
        settingsStore.savePregnancyAppointments(appointments)

    fun allocatePregnancyAppointmentId(): Long = settingsStore.allocatePregnancyAppointmentId()

    suspend fun isShowFertileWindow(): Boolean = settingsStore.loadShowFertileWindow()

    fun isPredictionsEnabled(): Boolean = settingsStore.loadPredictionsEnabled()

    fun getReproductiveEvents(): List<ReproductiveEvent> = settingsStore.loadReproductiveEvents()

    fun saveReproductiveEvents(events: List<ReproductiveEvent>) =
        settingsStore.saveReproductiveEvents(events)

    fun allocateReproductiveEventId(): Long = settingsStore.allocateReproductiveEventId()

    fun getDocuments(): List<StoredDocument> = settingsStore.loadDocuments()

    fun saveDocuments(documents: List<StoredDocument>) = settingsStore.saveDocuments(documents)

    fun allocateDocumentId(): Long = settingsStore.allocateDocumentId()

    fun getManualCyclePhase(): com.paper.thaleia.domain.CyclePhase? = settingsStore.loadManualCyclePhase()

    fun saveManualCyclePhase(phase: com.paper.thaleia.domain.CyclePhase?) =
        settingsStore.saveManualCyclePhase(phase)

    suspend fun getDayEntry(date: LocalDate): DayEntry? = dayEntryDao.get(activeProfileId(), date)

    suspend fun getDayEntries(): List<DayEntry> = dayEntryDao.getAll(activeProfileId())

    suspend fun markPeriodDay(date: LocalDate, flow: FlowLevel = FlowLevel.MEDIUM): DayEntry? {
        val profileId = activeProfileId()
        val previousState = database.withTransaction {
            val previous = dayEntryDao.get(profileId, date)
            val updated = markPeriodDayValues(previous?.toValues(), date, flow)
            dayEntryDao.upsert(updated.toEntity(profileId))
            previous
        }
        if (previousState?.isPregnancyDay == true) {
            syncPregnancyStartFromEntries(fallbackAfter = date)
        }
        notifyCyclesChanged()
        return previousState
    }

    suspend fun unmarkPeriodDay(date: LocalDate): DayEntry? {
        val profileId = activeProfileId()
        val previousState = database.withTransaction {
            val previous = dayEntryDao.get(profileId, date)
            val updated = unmarkPeriodDayValues(previous?.toValues())
            if (updated != null) {
                dayEntryDao.upsert(updated.toEntity(profileId))
            } else if (previous != null) {
                dayEntryDao.delete(profileId, date)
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
        val profileId = activeProfileId()
        val previousStates = database.withTransaction {
            val periodDays = dayEntryDao.getAllPeriodDays(profileId)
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
                        dayEntryDao.upsert(updated.toEntity(profileId))
                    } else {
                        dayEntryDao.delete(profileId, current)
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
        isPregnancyDay: Boolean = false,
        flow: FlowLevel? = null,
        labels: Set<LogLabel> = emptySet(),
        customLabels: Set<String> = emptySet(),
        note: String? = null,
        weightKg: Float? = null,
        today: LocalDate = LocalDate.now(),
    ): DayEntry? {
        val profileId = activeProfileId()
        val previousState = database.withTransaction {
            val previous = dayEntryDao.get(profileId, date)
            dayEntryDao.upsert(
                saveDayEntryValues(
                    date = date,
                    isPeriodDay = isPeriodDay,
                    isPregnancyDay = isPregnancyDay,
                    flow = flow,
                    labels = labels,
                    customLabels = customLabels,
                    note = note,
                    weightKg = weightKg,
                ).toEntity(profileId),
            )
            previous
        }
        if (isPregnancyDay && previousState?.isPregnancyDay != true) {
            fillPregnancyDaysFrom(date, today)
        }
        if (previousState?.isPregnancyDay == true || isPregnancyDay) {
            syncPregnancyStartFromEntries(
                fallbackAfter = if (!isPregnancyDay && previousState?.isPregnancyDay == true) date else null,
            )
        }
        notifyCyclesChanged()
        return previousState
    }

    suspend fun markPregnancyDay(
        date: LocalDate,
        today: LocalDate = LocalDate.now(),
    ): List<Pair<LocalDate, DayEntry?>> {
        val profileId = activeProfileId()
        val previousState = database.withTransaction {
            val previous = dayEntryDao.get(profileId, date)
            val updated = markPregnancyDayValues(previous?.toValues(), date)
            dayEntryDao.upsert(updated.toEntity(profileId))
            previous
        }
        val fillChanges = fillPregnancyDaysFrom(date, today, skipDate = date)
        val syncChanges = syncPregnancyStartFromEntries()
        notifyCyclesChanged()
        return mergeChanges(
            listOf(date to previousState),
            mergeChanges(fillChanges, syncChanges),
        )
    }

    /**
     * Marks every day from [date] up to today as a pregnancy day, limited to the pregnancy
     * phase: it stops at the due date when the pregnancy is already over. Days that are
     * already pregnancy days stay unchanged.
     */
    private suspend fun fillPregnancyDaysFrom(
        date: LocalDate,
        today: LocalDate,
        skipDate: LocalDate? = null,
    ): List<Pair<LocalDate, DayEntry?>> {
        val profileId = activeProfileId()
        val state = settingsStore.loadPregnancyState()
        if (!state.active) return emptyList()
        val currentStart = state.effectiveStartDate()
        val currentDue = state.dueDate
            ?: currentStart?.let { pregnancyDueDateFromLmp(it, state.termWeeks) }
        val due = if (currentStart != null && date.isBefore(currentStart)) {
            pregnancyDueDateFromLmp(date, state.termWeeks)
        } else {
            currentDue
        }
        val fillDates = pregnancyFillDates(date, due, today)
        val entriesByDate = dayEntryDao.getAll(profileId).associateBy { it.date }
        val changes = mutableListOf<Pair<LocalDate, DayEntry?>>()
        database.withTransaction {
            fillDates.forEach { day ->
                if (day == skipDate) return@forEach
                val previous = entriesByDate[day]
                if (previous?.isPregnancyDay != true) {
                    dayEntryDao.upsert(
                        markPregnancyDayValues(previous?.toValues(), day).toEntity(profileId),
                    )
                    changes.add(day to previous)
                }
            }
        }
        return changes
    }

    suspend fun unmarkPregnancyDay(date: LocalDate): List<Pair<LocalDate, DayEntry?>> {
        val profileId = activeProfileId()
        val previousState = database.withTransaction {
            val previous = dayEntryDao.get(profileId, date)
            val updated = unmarkPregnancyDayValues(previous?.toValues())
            if (updated != null) {
                dayEntryDao.upsert(updated.toEntity(profileId))
            } else if (previous != null) {
                dayEntryDao.delete(profileId, date)
            }
            previous
        }
        if (previousState == null) return emptyList()
        val syncChanges = syncPregnancyStartFromEntries(fallbackAfter = date)
        notifyCyclesChanged()
        return mergeChanges(listOf(date to previousState), syncChanges)
    }

    private fun mergeChanges(
        first: List<Pair<LocalDate, DayEntry?>>,
        second: List<Pair<LocalDate, DayEntry?>>,
    ): List<Pair<LocalDate, DayEntry?>> {
        val byDate = LinkedHashMap<LocalDate, DayEntry?>()
        first.forEach { (date, entry) -> byDate[date] = entry }
        second.forEach { (date, entry) -> if (date !in byDate) byDate[date] = entry }
        return byDate.map { it.key to it.value }
    }

    suspend fun deleteDayDetails(date: LocalDate): DayEntry? {
        val profileId = activeProfileId()
        val previousState = database.withTransaction {
            val previous = dayEntryDao.get(profileId, date)
            if (previous != null) {
                dayEntryDao.delete(profileId, date)
            }
            previous
        }
        if (previousState != null) {
            if (previousState.isPregnancyDay) {
                syncPregnancyStartFromEntries(fallbackAfter = date)
            }
            notifyCyclesChanged()
        }
        return previousState
    }

    suspend fun restoreDayEntry(date: LocalDate, previous: DayEntry?) {
        restoreDayEntries(listOf(date to previous))
    }

    suspend fun restoreDayEntries(changes: List<Pair<LocalDate, DayEntry?>>) {
        val profileId = activeProfileId()
        database.withTransaction {
            changes.forEach { (date, previous) ->
                if (previous == null) {
                    dayEntryDao.delete(profileId, date)
                } else {
                    dayEntryDao.upsert(previous.copy(profileId = profileId))
                }
            }
        }
        syncPregnancyStartFromEntries(
            fallbackAfter = changes.firstOrNull { it.second == null }?.first,
        )
        notifyCyclesChanged()
    }

    /**
     * Keeps the pregnancy start in sync with the earliest day marked as a pregnancy day.
     * Marking a day before the current start moves the start earlier and marks every day in
     * between as a pregnancy day. Moving the start later clears the days in between.
     * Returns the previous state of each day changed by the start alignment.
     */
    private suspend fun syncPregnancyStartFromEntries(
        fallbackAfter: LocalDate? = null,
    ): List<Pair<LocalDate, DayEntry?>> {
        val profileId = activeProfileId()
        val state = settingsStore.loadPregnancyState()
        if (!state.active) return emptyList()
        val entries = dayEntryDao.getAll(profileId)
        val earliestMarked = entries
            .filter { it.isPregnancyDay }
            .minOfOrNull { it.date }
        val currentStart = state.effectiveStartDate()
        val target = earliestMarked
            ?: fallbackAfter?.plusDays(1)
            ?: return emptyList()
        val changes = mutableListOf<Pair<LocalDate, DayEntry?>>()
        if (currentStart != null && target != currentStart) {
            val entriesByDate = entries.associateBy { it.date }
            val fillDates = pregnancyStartFillDates(currentStart, target)
            val clearDates = pregnancyStartClearDates(currentStart, target)
            database.withTransaction {
                fillDates.forEach { day ->
                    val previous = entriesByDate[day]
                    if (previous?.isPregnancyDay != true) {
                        dayEntryDao.upsert(
                            markPregnancyDayValues(previous?.toValues(), day).toEntity(profileId),
                        )
                        changes.add(day to previous)
                    }
                }
                clearDates.forEach { day ->
                    val previous = entriesByDate[day]
                    if (previous?.isPregnancyDay == true) {
                        val updated = unmarkPregnancyDayValues(previous.toValues())
                        if (updated != null) {
                            dayEntryDao.upsert(updated.toEntity(profileId))
                        } else {
                            dayEntryDao.delete(profileId, day)
                        }
                        changes.add(day to previous)
                    }
                }
            }
        }
        if (target != currentStart) {
            settingsStore.savePregnancyState(
                state.copy(
                    startDate = target,
                    dueDate = pregnancyDueDateFromLmp(target, state.termWeeks),
                ),
            )
        }
        return changes
    }

    /** Marks or clears the pregnancy days between the old and new pregnancy start dates. */
    suspend fun syncPregnancyStartChange(previous: PregnancyState, updated: PregnancyState) {
        if (!updated.active) return
        val oldStart = previous.effectiveStartDate()
        val newStart = updated.effectiveStartDate()
        if (oldStart == null || newStart == null || oldStart == newStart) return
        val fillDates = pregnancyStartFillDates(oldStart, newStart)
        val clearDates = pregnancyStartClearDates(oldStart, newStart)
        if (fillDates.isEmpty() && clearDates.isEmpty()) return
        val profileId = activeProfileId()
        val entriesByDate = dayEntryDao.getAll(profileId).associateBy { it.date }
        database.withTransaction {
            fillDates.forEach { day ->
                val previousEntry = entriesByDate[day]
                if (previousEntry?.isPregnancyDay != true) {
                    dayEntryDao.upsert(
                        markPregnancyDayValues(previousEntry?.toValues(), day).toEntity(profileId),
                    )
                }
            }
            clearDates.forEach { day ->
                val previousEntry = entriesByDate[day]
                if (previousEntry?.isPregnancyDay == true) {
                    val updatedEntry = unmarkPregnancyDayValues(previousEntry.toValues())
                    if (updatedEntry != null) {
                        dayEntryDao.upsert(updatedEntry.toEntity(profileId))
                    } else {
                        dayEntryDao.delete(profileId, day)
                    }
                }
            }
        }
        notifyCyclesChanged()
    }

    suspend fun restorePregnancyState(state: PregnancyState) {
        settingsStore.savePregnancyState(state)
        onPregnancyChanged()
        notifyCyclesChanged()
    }

    /**
     * Cancels a pregnancy started by mistake: turns pregnancy mode off, clears the pregnancy day
     * marks and the pregnancy data, and restores the previous reminder pause setting. Returns
     * everything needed to undo the cancellation, or null when no pregnancy is active.
     */
    suspend fun cancelPregnancy(today: LocalDate = LocalDate.now()): PregnancyCancelResult? {
        val profileId = activeProfileId()
        val state = settingsStore.loadPregnancyState()
        if (!state.active) return null
        val reminders = settingsStore.loadReminderSettings()
        val previousLogs = settingsStore.loadPregnancyLogs()
        val previousAppointments = settingsStore.loadPregnancyAppointments()
        val dayChanges = mutableListOf<Pair<LocalDate, DayEntry?>>()
        database.withTransaction {
            dayEntryDao.getAll(profileId)
                .filter { it.isPregnancyDay }
                .forEach { entry ->
                    val updated = unmarkPregnancyDayValues(entry.toValues())
                    if (updated != null) {
                        dayEntryDao.upsert(updated.toEntity(profileId))
                    } else {
                        dayEntryDao.delete(profileId, entry.date)
                    }
                    dayChanges.add(entry.date to entry)
                }
        }
        settingsStore.savePregnancyLogs(emptyList())
        settingsStore.savePregnancyAppointments(emptyList())
        settingsStore.saveReminderSettings(
            reminders.copy(pauseTracking = state.previousPauseTracking),
        )
        settingsStore.savePregnancyState(
            state.copy(
                active = false,
                endedOn = today,
                dueDate = null,
                startDate = null,
                babyName = "",
            ),
        )
        onPregnancyChanged()
        notifyCyclesChanged()
        return PregnancyCancelResult(
            dayChanges = dayChanges,
            previousState = state,
            previousPauseTracking = reminders.pauseTracking,
            previousLogs = previousLogs,
            previousAppointments = previousAppointments,
        )
    }

    /** Puts back a pregnancy cancelled with [cancelPregnancy]. */
    suspend fun restoreCancelledPregnancy(result: PregnancyCancelResult) {
        restoreDayEntries(result.dayChanges)
        settingsStore.savePregnancyLogs(result.previousLogs)
        settingsStore.savePregnancyAppointments(result.previousAppointments)
        val reminders = settingsStore.loadReminderSettings()
        settingsStore.saveReminderSettings(
            reminders.copy(pauseTracking = result.previousPauseTracking),
        )
        settingsStore.savePregnancyState(result.previousState)
        onPregnancyChanged()
        notifyCyclesChanged()
    }

    suspend fun getDerivedPeriods(): List<Period> =
        database.withTransaction {
            groupPeriodDays(periodDaysSet())
        }

    private suspend fun periodDaysSet(): Set<LocalDate> =
        dayEntryDao.getAllPeriodDays(activeProfileId()).map { it.date }.toSet()

    private suspend fun derivedPeriods(): List<Period> =
        groupPeriodDays(periodDaysSet())

    suspend fun exportData(exportDate: String, profileId: String? = null): ThaleiaExport =
        database.withTransaction {
            val targetProfileId = profileId ?: activeProfileId()
            val settings = settingsStore.loadReminderSettings(profileId)
            ThaleiaExport(
                exportDate = exportDate,
                dayEntries = dayEntryDao.getAll(targetProfileId),
                pauseTracking = settings.pauseTracking,
                reproductiveEvents = settingsStore.loadReproductiveEvents(profileId),
                pregnancyState = settingsStore.loadPregnancyState(profileId),
                pregnancyLogs = settingsStore.loadPregnancyLogs(profileId),
                pregnancyAppointments = settingsStore.loadPregnancyAppointments(profileId),
                backupSettings = BackupSettings(
                    categoryOrder = settingsStore.loadCategoryOrder(profileId),
                    hiddenCategories = settingsStore.loadHiddenCategories(profileId),
                    customLogCatalog = settingsStore.loadCustomLogCatalog(profileId),
                    cycleDurationSettings = settingsStore.loadCycleDurationSettings(profileId),
                    showCycleDayNumbers = settingsStore.loadShowCycleDayNumbers(profileId),
                    showFertileWindow = settingsStore.loadShowFertileWindow(profileId),
                    showPredictions = settingsStore.loadPredictionsEnabled(profileId),
                    manualCyclePhase = settingsStore.loadManualCyclePhase(profileId),
                ),
            )
        }

    suspend fun importData(export: ThaleiaExport, mode: ImportMode) {
        val profileId = activeProfileId()
        database.withTransaction {
            val plan = planDayEntryImport(
                existingDayEntries = dayEntryDao.getAll(profileId),
                export = export,
                mode = mode,
            )
            dayEntryDao.deleteAll(profileId)
            plan.dayEntries.forEach { dayEntryDao.upsert(it.copy(profileId = profileId)) }
        }
        notifyCyclesChanged()

        if (export.formatVersion >= 2) {
            val currentSettings = settingsStore.loadReminderSettings()
            val updatedSettings = currentSettings.copy(pauseTracking = export.pauseTracking)
            settingsStore.saveReminderSettings(updatedSettings)
        }
        val eventsToSave = planReproductiveEventImport(
            existing = settingsStore.loadReproductiveEvents(),
            incoming = export.reproductiveEvents,
            mode = mode,
        ).map { event ->
            event.copy(id = settingsStore.allocateReproductiveEventId())
        }
        settingsStore.saveReproductiveEvents(eventsToSave)

        if (export.formatVersion >= 8) {
            importPregnancyData(export, mode)
            notifyPregnancyStateChanged()
        }
        if (export.formatVersion >= 9) {
            importBackupSettings(export.backupSettings, mode)
            notifyCyclesChanged()
        }
    }

    private fun importBackupSettings(settings: BackupSettings, mode: ImportMode) {
        when (mode) {
            ImportMode.REPLACE -> {
                settingsStore.saveCategoryOrder(settings.categoryOrder)
                settingsStore.saveHiddenCategories(settings.hiddenCategories)
                settingsStore.saveCustomLogCatalog(settings.customLogCatalog)
                settingsStore.saveCycleDurationSettings(settings.cycleDurationSettings)
                settingsStore.saveShowCycleDayNumbers(settings.showCycleDayNumbers)
                settingsStore.saveShowFertileWindow(settings.showFertileWindow)
                settingsStore.savePredictionsEnabled(settings.showPredictions)
                settingsStore.saveManualCyclePhase(settings.manualCyclePhase)
            }
            ImportMode.MERGE -> {
                val existing = settingsStore.loadCustomLogCatalog()
                val incoming = settings.customLogCatalog
                val existingCategoryIds = existing.categories.mapTo(mutableSetOf()) { it.id }
                val existingLabelIds = existing.labels.mapTo(mutableSetOf()) { it.id }
                val merged = existing.copy(
                    categories = existing.categories + incoming.categories.filterNot {
                        it.id in existingCategoryIds
                    },
                    labels = existing.labels + incoming.labels.filterNot {
                        it.id in existingLabelIds
                    },
                )
                settingsStore.saveCustomLogCatalog(merged)
            }
        }
    }

    private fun importPregnancyData(export: ThaleiaExport, mode: ImportMode) {
        when (mode) {
            ImportMode.REPLACE -> {
                settingsStore.savePregnancyState(export.pregnancyState)
                settingsStore.savePregnancyLogs(export.pregnancyLogs)
                settingsStore.savePregnancyAppointments(
                    export.pregnancyAppointments.map { appointment ->
                        appointment.copy(id = settingsStore.allocatePregnancyAppointmentId())
                    },
                )
            }
            ImportMode.MERGE -> {
                if (export.pregnancyState.active) {
                    settingsStore.savePregnancyState(export.pregnancyState)
                }
                val logsByDate = settingsStore.loadPregnancyLogs()
                    .associateBy { it.date }
                    .toMutableMap()
                export.pregnancyLogs.forEach { log -> logsByDate[log.date] = log }
                settingsStore.savePregnancyLogs(logsByDate.values.sortedBy { it.date })

                val existingAppointments = settingsStore.loadPregnancyAppointments()
                fun key(appointment: PregnancyAppointment) =
                    Triple(appointment.title, appointment.date, appointment.time)
                val seenKeys = existingAppointments.map(::key).toMutableSet()
                val mergedAppointments = existingAppointments.toMutableList()
                export.pregnancyAppointments.forEach { appointment ->
                    if (seenKeys.add(key(appointment))) {
                        mergedAppointments += appointment.copy(
                            id = settingsStore.allocatePregnancyAppointmentId(),
                        )
                    }
                }
                settingsStore.savePregnancyAppointments(
                    mergedAppointments.sortedWith(compareBy({ it.date }, { it.time })),
                )
            }
        }
    }

    /**
     * Builds an opt-in partner share package. Data is limited to fit in one QR code:
     * period dates from the last 12 months, and symptoms and notes from the last 90 days.
     */
    suspend fun buildPartnerShare(
        categories: Set<PartnerShareCategory>,
        today: LocalDate,
    ): PartnerSharePayload {
        val cycles = getCycles()
        val durationSettings = getCycleDurationSettings()
        val pregnancy = getPregnancyState()
        val paused = isPauseTracking()
        val historyStart = today.minusDays(PARTNER_SHARE_HISTORY_DAYS)
        val periodStart = today.minusMonths(PARTNER_SHARE_PERIOD_MONTHS)
        val dayEntries = dayEntryDao.getAll(activeProfileId())

        val expectedPeriod = if (
            PartnerShareCategory.EXPECTED_PERIOD in categories && !pregnancy.active && !paused
        ) {
            estimateNextStart(cycles, durationSettings)
        } else {
            null
        }

        val cyclePhase = if (
            PartnerShareCategory.CYCLE_PHASE in categories && !pregnancy.active
        ) {
            getManualCyclePhase() ?: cyclePhaseForDate(
                cycles = cycles,
                averageCycleLengthDays = effectiveCycleLength(cycles, durationSettings),
                averagePeriodDurationDays = effectivePeriodDuration(cycles, durationSettings),
                date = today,
                settings = durationSettings,
            )
        } else {
            null
        }
        val cycleDay = if (
            PartnerShareCategory.CYCLE_PHASE in categories && !pregnancy.active
        ) {
            currentCycleDay(cycles, today)
        } else {
            null
        }

        val periods = if (PartnerShareCategory.PERIOD_DATES in categories) {
            cycles.filter { !it.startDate.isBefore(periodStart) && !it.startDate.isAfter(today) }
                .mapNotNull { cycle ->
                    val end = cycle.endDate ?: cycle.startDate
                    if (end.isBefore(cycle.startDate)) null else PartnerSharePeriod(cycle.startDate, end)
                }
        } else {
            emptyList()
        }

        val symptoms = if (PartnerShareCategory.SYMPTOMS in categories) {
            dayEntries.filter { entry ->
                !entry.date.isBefore(historyStart) && !entry.date.isAfter(today) &&
                    (entry.labels.isNotEmpty() || entry.customLabels.isNotEmpty() || entry.isPregnancyDay)
            }.map {
                PartnerShareSymptoms(
                    date = it.date,
                    labels = it.labels,
                    customLabels = it.customLabels,
                    isPregnancyDay = it.isPregnancyDay,
                )
            }
        } else {
            emptyList()
        }

        val notes = if (PartnerShareCategory.CUSTOM_NOTES in categories) {
            dayEntries.filter { entry ->
                !entry.date.isBefore(historyStart) && !entry.date.isAfter(today) &&
                    !entry.note.isNullOrBlank()
            }.map { PartnerShareNote(it.date, it.note.orEmpty()) }
        } else {
            emptyList()
        }

        val dueDate = if (PartnerShareCategory.DUE_DATE in categories) {
            pregnancy.dueDate ?: if (pregnancy.active) {
                pregnancy.effectiveStartDate()?.let {
                    pregnancyDueDateFromLmp(it, pregnancy.termWeeks)
                }
            } else {
                null
            }
        } else {
            null
        }

        val appointments = if (PartnerShareCategory.APPOINTMENTS in categories) {
            settingsStore.loadPregnancyAppointments()
                .filter { !it.date.isBefore(today.minusDays(30)) && !it.date.isAfter(today.plusMonths(12)) }
                .take(PARTNER_SHARE_MAX_APPOINTMENTS)
                .map { PartnerShareAppointment(it.title, it.date, it.time) }
        } else {
            emptyList()
        }

        return PartnerSharePayload(
            generatedOn = today,
            categories = categories,
            expectedPeriod = expectedPeriod,
            cyclePhase = cyclePhase,
            cycleDay = cycleDay,
            cyclePhaseDate = if (PartnerShareCategory.CYCLE_PHASE in categories) today else null,
            periods = periods,
            symptoms = symptoms,
            pregnancyActive = if (PartnerShareCategory.PREGNANCY_STATUS in categories) {
                pregnancy.active
            } else {
                null
            },
            pregnancyStartDate = if (
                PartnerShareCategory.PREGNANCY_STATUS in categories &&
                PartnerShareCategory.DUE_DATE in categories
            ) {
                pregnancy.effectiveStartDate()
            } else {
                null
            },
            dueDate = dueDate,
            appointments = appointments,
            notes = notes,
        )
    }

    /** Merges selected data from a partner share into this device without deleting local data. */
    suspend fun importPartnerShare(payload: PartnerSharePayload, today: LocalDate) {
        val categories = payload.categories
        val profileId = activeProfileId()
        database.withTransaction {
            mergePartnerShareEntries(dayEntryDao.getAll(profileId), payload).forEach { entry ->
                dayEntryDao.upsert(entry.copy(profileId = profileId))
            }
        }

        if (PartnerShareCategory.EXPECTED_PERIOD in categories && payload.expectedPeriod != null) {
            settingsStore.savePartnerExpectedPeriod(payload.expectedPeriod)
        }
        if (PartnerShareCategory.CYCLE_PHASE in categories && payload.cyclePhase != null) {
            saveManualCyclePhase(payload.cyclePhase)
        }

        var pregnancy = settingsStore.loadPregnancyState()
        var pregnancyChanged = false
        if (
            PartnerShareCategory.PREGNANCY_STATUS in categories &&
            payload.pregnancyActive == true
        ) {
            pregnancy = pregnancy.copy(
                active = true,
                dueDate = if (PartnerShareCategory.DUE_DATE in categories) {
                    payload.dueDate ?: pregnancy.dueDate
                } else {
                    pregnancy.dueDate
                },
                startDate = if (PartnerShareCategory.DUE_DATE in categories) {
                    payload.pregnancyStartDate ?: pregnancy.startDate
                } else {
                    pregnancy.startDate
                },
                startedOn = pregnancy.startedOn ?: today,
                endedOn = null,
            )
            pregnancyChanged = true
        }
        if (PartnerShareCategory.DUE_DATE in categories && payload.dueDate != null) {
            pregnancy = pregnancy.copy(
                dueDate = payload.dueDate,
                startDate = payload.pregnancyStartDate ?: pregnancy.startDate,
            )
            pregnancyChanged = true
        }
        if (pregnancyChanged) {
            settingsStore.savePregnancyState(pregnancy)
        }

        if (PartnerShareCategory.APPOINTMENTS in categories && payload.appointments.isNotEmpty()) {
            val existing = settingsStore.loadPregnancyAppointments()
            val additions = payload.appointments
                .filter { shared -> existing.none {
                    it.title == shared.title && it.date == shared.date && it.time == shared.time
                } }
                .map { shared ->
                    PregnancyAppointment(
                        id = settingsStore.allocatePregnancyAppointmentId(),
                        title = shared.title,
                        date = shared.date,
                        time = shared.time,
                        reminder = true,
                    )
                }
            if (additions.isNotEmpty()) {
                settingsStore.savePregnancyAppointments(existing + additions)
            }
        }

        notifyCyclesChanged()
    }

    suspend fun deleteAllData() {
        database.withTransaction {
            dayEntryDao.deleteEverything()
        }
        notifyCyclesChanged()
    }

    suspend fun deleteProfileData(profileId: String) {
        database.withTransaction {
            dayEntryDao.deleteAll(profileId)
        }
        notifyCyclesChanged()
    }

    suspend fun replaceAllDayEntries(entries: List<DayEntry>) {
        val profileId = activeProfileId()
        database.withTransaction {
            dayEntryDao.deleteAll(profileId)
            entries.forEach { dayEntryDao.upsert(it.copy(profileId = profileId)) }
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
        isPregnancyDay = isPregnancyDay,
        flowLevel = flowLevel,
        labels = labels,
        customLabels = customLabels,
        note = note,
        weightKg = weightKg,
    )

    private fun DayEntryValues.toEntity(profileId: String): DayEntry = DayEntry(
        profileId = profileId,
        date = date,
        isPeriodDay = isPeriodDay,
        isPregnancyDay = isPregnancyDay,
        flowLevel = flowLevel,
        labels = labels,
        customLabels = customLabels,
        note = note,
        weightKg = weightKg,
    )
}
