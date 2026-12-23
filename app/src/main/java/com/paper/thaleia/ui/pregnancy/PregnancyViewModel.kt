package com.paper.thaleia.ui.pregnancy

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.R
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.PregnancyReminderScheduler
import com.paper.thaleia.data.ReminderScheduler
import com.paper.thaleia.data.SettingsStore
import com.paper.thaleia.data.WorkManagerReminderScheduler
import com.paper.thaleia.domain.DEFAULT_PREGNANCY_PHASE_END_WEEKS
import com.paper.thaleia.domain.PREGNANCY_PHASE_COUNT
import com.paper.thaleia.domain.PregnancyAppointment
import com.paper.thaleia.domain.PregnancyLogEntry
import com.paper.thaleia.domain.PregnancyProgress
import com.paper.thaleia.domain.PregnancyState
import com.paper.thaleia.domain.StoredDocument
import com.paper.thaleia.domain.effectiveStartDate
import com.paper.thaleia.domain.parseWeightKg
import com.paper.thaleia.domain.pregnancyDueDateFromLmp
import com.paper.thaleia.domain.pregnancyPhaseIndexForWeek
import com.paper.thaleia.domain.pregnancyLmpFromDueDate
import com.paper.thaleia.domain.pregnancyProgress
import com.paper.thaleia.domain.sanitizePregnancyPhaseEndWeeks
import com.paper.thaleia.ui.formatDdMmYyyy
import com.paper.thaleia.ui.parseDateInput
import com.paper.thaleia.widget.CyclePhaseWidgetProvider
import com.paper.thaleia.widget.TodayWidgetProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.LocalTime

data class PregnancyUiState(
    val state: PregnancyState = PregnancyState(),
    val progress: PregnancyProgress? = null,
    val logs: List<PregnancyLogEntry> = emptyList(),
    val appointments: List<PregnancyAppointment> = emptyList(),
    val today: LocalDate = LocalDate.now(),
    val dueDateInput: String = "",
    val lmpInput: String = "",
    val startDateInput: String = "",
    val babyNameInput: String = "",
    val symptomInput: String = "",
    val weightInput: String = "",
    val noteInput: String = "",
    val appointmentTitle: String = "",
    val appointmentDate: String = "",
    val appointmentTime: String = "09:00",
    val appointmentReminder: Boolean = true,
    val showEndDialog: Boolean = false,
    val documents: List<StoredDocument> = emptyList(),
    val documentDateInput: String = "",
    val documentDescriptionInput: String = "",
    val messageRes: Int? = null,
)

class PregnancyViewModel(
    private val repository: CycleRepository,
    private val settingsStore: SettingsStore,
    private val reminderScheduler: ReminderScheduler,
    private val pregnancyReminderScheduler: PregnancyReminderScheduler,
    private val appContext: Context,
    private val now: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {
    private val _uiState = MutableStateFlow(PregnancyUiState())
    val uiState: StateFlow<PregnancyUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        val today = now()
        val state = settingsStore.loadPregnancyState()
        val logs = settingsStore.loadPregnancyLogs()
        val appointments = settingsStore.loadPregnancyAppointments()
        val todayLog = logs.firstOrNull { it.date == today }
        val due = state.dueDate
        _uiState.update { current ->
            current.copy(
                state = state,
                progress = pregnancyProgress(state, today),
                logs = logs,
                appointments = appointments,
                today = today,
                dueDateInput = due?.formatDdMmYyyy().orEmpty(),
                lmpInput = due?.let { pregnancyLmpFromDueDate(it, state.termWeeks).formatDdMmYyyy() }.orEmpty(),
                startDateInput = state.startDate?.formatDdMmYyyy().orEmpty(),
                babyNameInput = state.babyName,
                symptomInput = todayLog?.symptoms ?: current.symptomInput,
                weightInput = todayLog?.weightKg?.let { formatWeight(it) } ?: current.weightInput,
                noteInput = todayLog?.note ?: current.noteInput,
                documents = repository.getDocuments(),
            )
        }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(messageRes = null) }
    }

    fun onDueDateInputChanged(value: String) {
        _uiState.update { it.copy(dueDateInput = value.take(10)) }
    }

    fun onLmpInputChanged(value: String) {
        _uiState.update { it.copy(lmpInput = value.take(10)) }
    }

    fun onStartDateInputChanged(value: String) {
        _uiState.update { it.copy(startDateInput = value.take(10)) }
    }

    fun saveStartDate() {
        val date = parseDateInput(_uiState.value.startDateInput)
        if (date == null) {
            _uiState.update { it.copy(messageRes = R.string.pregnancy_invalid_date) }
            return
        }
        val previous = _uiState.value.state
        val updated = previous.copy(startDate = date)
        saveState(updated)
        syncStartChange(previous, updated)
        _uiState.update {
            it.copy(
                state = updated,
                startDateInput = date.formatDdMmYyyy(),
                messageRes = R.string.pregnancy_saved,
            )
        }
    }

    fun setTermWeeks(weeks: Int) {
        val state = _uiState.value.state
        val newState = if (state.dueDate != null) {
            val lmp = pregnancyLmpFromDueDate(state.dueDate, state.termWeeks)
            state.copy(termWeeks = weeks, dueDate = pregnancyDueDateFromLmp(lmp, weeks))
        } else {
            state.copy(termWeeks = weeks)
        }
        saveState(newState)
        _uiState.update { current ->
            current.copy(
                state = newState,
                progress = pregnancyProgress(newState, current.today),
                dueDateInput = newState.dueDate?.formatDdMmYyyy().orEmpty(),
                lmpInput = newState.dueDate?.let {
                    pregnancyLmpFromDueDate(it, newState.termWeeks).formatDdMmYyyy()
                }.orEmpty(),
                messageRes = R.string.pregnancy_saved,
            )
        }
    }

    fun saveDueDate() {
        val date = parseDateInput(_uiState.value.dueDateInput)
        if (date == null) {
            _uiState.update { it.copy(messageRes = R.string.pregnancy_invalid_date) }
            return
        }
        val previous = _uiState.value.state
        val state = previous.copy(dueDate = date, active = previous.active)
        saveState(state)
        syncStartChange(previous, state)
        _uiState.update { current ->
            current.copy(
                state = state,
                progress = pregnancyProgress(state, current.today),
                dueDateInput = date.formatDdMmYyyy(),
                lmpInput = pregnancyLmpFromDueDate(date, state.termWeeks).formatDdMmYyyy(),
                messageRes = R.string.pregnancy_saved,
            )
        }
    }

    fun saveFromLmp() {
        val lmp = parseDateInput(_uiState.value.lmpInput)
        if (lmp == null) {
            _uiState.update { it.copy(messageRes = R.string.pregnancy_invalid_date) }
            return
        }
        val previous = _uiState.value.state
        val due = pregnancyDueDateFromLmp(lmp, previous.termWeeks)
        val updated = previous.copy(dueDate = due, startDate = lmp)
        saveState(updated)
        syncStartChange(previous, updated)
        _uiState.update { current ->
            current.copy(
                state = updated,
                progress = pregnancyProgress(updated, current.today),
                dueDateInput = due.formatDdMmYyyy(),
                lmpInput = lmp.formatDdMmYyyy(),
                startDateInput = lmp.formatDdMmYyyy(),
                messageRes = R.string.pregnancy_saved,
            )
        }
    }

    fun setPregnancyActive(enabled: Boolean) {
        if (enabled == _uiState.value.state.active) return
        if (enabled) startPregnancy() else endPregnancy()
    }

    private fun startPregnancy() {
        val today = now()
        val current = _uiState.value.state
        val term = current.termWeeks
        val due = current.dueDate ?: pregnancyDueDateFromLmp(today.minusDays(28), term)
        val previousPause = settingsStore.loadReminderSettings().pauseTracking
        val updated = PregnancyState(
            active = true,
            dueDate = due,
            startDate = current.startDate,
            termWeeks = term,
            startedOn = today,
            endedOn = null,
            previousPauseTracking = previousPause,
            babyName = current.babyName,
            autoAdvancePhase = current.autoAdvancePhase,
            manualPhaseIndex = current.manualPhaseIndex,
            phaseEndWeeks = current.phaseEndWeeks,
        )
        saveState(updated)
        viewModelScope.launch {
            try {
                val reminders = settingsStore.loadReminderSettings()
                val paused = reminders.copy(pauseTracking = true)
                settingsStore.saveReminderSettings(paused)
                reminderScheduler.reschedule(paused, null)
                pregnancyReminderScheduler.reschedule(updated, settingsStore.loadPregnancyAppointments())
                refresh()
                _uiState.update { it.copy(messageRes = R.string.pregnancy_saved) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    fun requestEndPregnancy() {
        _uiState.update { it.copy(showEndDialog = true) }
    }

    fun dismissEndPregnancy() {
        _uiState.update { it.copy(showEndDialog = false) }
    }

    fun confirmEndPregnancy() {
        _uiState.update { it.copy(showEndDialog = false) }
        endPregnancy()
    }

    private fun endPregnancy() {
        val today = now()
        val current = _uiState.value.state
        val updated = current.copy(
            active = false,
            endedOn = today,
            dueDate = null,
            startDate = null,
            babyName = "",
        )
        saveState(updated)
        settingsStore.savePregnancyLogs(emptyList())
        settingsStore.savePregnancyAppointments(emptyList())
        _uiState.update {
            it.copy(
                state = updated,
                progress = null,
                logs = emptyList(),
                appointments = emptyList(),
                symptomInput = "",
                weightInput = "",
                noteInput = "",
                dueDateInput = "",
                lmpInput = "",
                startDateInput = "",
                babyNameInput = "",
            )
        }
        viewModelScope.launch {
            try {
                pregnancyReminderScheduler.cancelAll()
                val reminders = settingsStore.loadReminderSettings()
                val restored = reminders.copy(pauseTracking = current.previousPauseTracking)
                settingsStore.saveReminderSettings(restored)
                val estimate = if (restored.pauseTracking) null else repository.getEstimatedNextStart()
                reminderScheduler.reschedule(restored, estimate)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    fun onBabyNameInputChanged(value: String) {
        _uiState.update { it.copy(babyNameInput = value.take(MAX_NAME)) }
    }

    fun saveBabyName() {
        val current = _uiState.value
        val name = current.babyNameInput.trim()
        val updated = current.state.copy(babyName = name)
        saveState(updated)
        _uiState.update {
            it.copy(
                state = updated,
                babyNameInput = name,
                messageRes = R.string.pregnancy_saved,
            )
        }
    }

    fun setAutoAdvancePhase(enabled: Boolean) {
        val current = _uiState.value
        val state = current.state
        val manualIndex = if (enabled) {
            state.manualPhaseIndex
        } else {
            val week = current.progress?.week ?: 0
            pregnancyPhaseIndexForWeek(week, state.phaseEndWeeks)
        }
        val updated = state.copy(autoAdvancePhase = enabled, manualPhaseIndex = manualIndex)
        saveState(updated)
        _uiState.update { ui ->
            ui.copy(state = updated, progress = pregnancyProgress(updated, ui.today))
        }
    }

    fun selectPreviousPhase() {
        stepManualPhase(-1)
    }

    fun selectNextPhase() {
        stepManualPhase(1)
    }

    fun selectPhase(index: Int) {
        val current = _uiState.value
        val target = index.coerceIn(0, PREGNANCY_PHASE_COUNT - 1)
        val updated = current.state.copy(autoAdvancePhase = false, manualPhaseIndex = target)
        saveState(updated)
        _uiState.update { ui ->
            ui.copy(
                state = updated,
                progress = pregnancyProgress(updated, ui.today),
                messageRes = R.string.pregnancy_saved,
            )
        }
    }

    private fun stepManualPhase(delta: Int) {
        val current = _uiState.value
        val state = current.state
        val base = if (state.autoAdvancePhase) {
            val week = current.progress?.week ?: 0
            pregnancyPhaseIndexForWeek(week, state.phaseEndWeeks)
        } else {
            state.manualPhaseIndex
        }
        val target = (base + delta).coerceIn(0, PREGNANCY_PHASE_COUNT - 1)
        val updated = state.copy(autoAdvancePhase = false, manualPhaseIndex = target)
        saveState(updated)
        _uiState.update { ui ->
            ui.copy(state = updated, progress = pregnancyProgress(updated, ui.today))
        }
    }

    fun adjustPhaseEndWeek(index: Int, delta: Int) {
        val current = _uiState.value
        val state = current.state
        val ends = state.phaseEndWeeks.toMutableList()
        if (index !in ends.indices) return
        ends[index] = (ends[index] + delta).coerceIn(0, com.paper.thaleia.domain.MAX_PREGNANCY_PHASE_END_WEEK)
        val updated = state.copy(phaseEndWeeks = sanitizePregnancyPhaseEndWeeks(ends))
        saveState(updated)
        _uiState.update { ui ->
            ui.copy(state = updated, progress = pregnancyProgress(updated, ui.today))
        }
    }

    fun resetPhaseEndWeeks() {
        val current = _uiState.value
        val updated = current.state.copy(phaseEndWeeks = DEFAULT_PREGNANCY_PHASE_END_WEEKS)
        saveState(updated)
        _uiState.update { ui ->
            ui.copy(state = updated, progress = pregnancyProgress(updated, ui.today))
        }
    }

    fun onSymptomInputChanged(value: String) {
        _uiState.update { it.copy(symptomInput = value.take(MAX_TEXT)) }
    }

    fun onWeightInputChanged(value: String) {
        _uiState.update {
            it.copy(
                weightInput = value.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(6),
            )
        }
    }

    fun onNoteInputChanged(value: String) {
        _uiState.update { it.copy(noteInput = value.take(MAX_TEXT)) }
    }

    fun saveTodayLog() {
        val current = _uiState.value
        val entry = PregnancyLogEntry(
            date = current.today,
            symptoms = current.symptomInput.trim(),
            weightKg = parseWeightKg(current.weightInput),
            note = current.noteInput.trim(),
        )
        val updated = current.logs.filterNot { it.date == current.today } + entry
        settingsStore.savePregnancyLogs(updated)
        _uiState.update {
            it.copy(
                logs = updated.sortedBy { log -> log.date },
                messageRes = R.string.pregnancy_saved,
            )
        }
    }

    fun onAppointmentTitleChanged(value: String) {
        _uiState.update { it.copy(appointmentTitle = value.take(MAX_TEXT)) }
    }

    fun onAppointmentDateChanged(value: String) {
        _uiState.update { it.copy(appointmentDate = value.take(10)) }
    }

    fun onAppointmentTimeChanged(value: String) {
        _uiState.update { it.copy(appointmentTime = value.take(5)) }
    }

    fun onAppointmentReminderChanged(enabled: Boolean) {
        _uiState.update { it.copy(appointmentReminder = enabled) }
    }

    fun addAppointment() {
        val current = _uiState.value
        val title = current.appointmentTitle.trim()
        val date = parseDateInput(current.appointmentDate)
        if (title.isEmpty() || date == null) {
            _uiState.update { it.copy(messageRes = R.string.pregnancy_invalid_date) }
            return
        }
        val time = parseTime(current.appointmentTime)
        if (time == null) {
            _uiState.update { it.copy(messageRes = R.string.pregnancy_invalid_time) }
            return
        }
        val appointment = PregnancyAppointment(
            id = repository.allocatePregnancyAppointmentId(),
            title = title,
            date = date,
            time = time,
            reminder = current.appointmentReminder,
        )
        val updated = (current.appointments + appointment).sortedWith(
            compareBy({ it.date }, { it.time }),
        )
        settingsStore.savePregnancyAppointments(updated)
        _uiState.update {
            it.copy(
                appointments = updated,
                appointmentTitle = "",
                appointmentDate = "",
                appointmentTime = "09:00",
                appointmentReminder = true,
                messageRes = R.string.pregnancy_saved,
            )
        }
        viewModelScope.launch {
            pregnancyReminderScheduler.reschedule(current.state, updated)
        }
    }

    fun removeAppointment(id: Long) {
        val current = _uiState.value
        val updated = current.appointments.filterNot { it.id == id }
        settingsStore.savePregnancyAppointments(updated)
        _uiState.update { it.copy(appointments = updated) }
        viewModelScope.launch {
            pregnancyReminderScheduler.reschedule(current.state, updated)
        }
    }

    private fun saveState(state: PregnancyState) {
        settingsStore.savePregnancyState(state)
        viewModelScope.launch {
            try {
                repository.notifyPregnancyStateChanged()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
            try {
                CyclePhaseWidgetProvider.updateAll(appContext)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
            try {
                TodayWidgetProvider.updateAll(appContext)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    private fun syncStartChange(previous: PregnancyState, updated: PregnancyState) {
        if (previous.effectiveStartDate() == updated.effectiveStartDate()) return
        viewModelScope.launch {
            try {
                repository.syncPregnancyStartChange(previous, updated)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    fun onDocumentDateChanged(value: String) {
        _uiState.update { it.copy(documentDateInput = value.take(10)) }
    }

    fun onDocumentDescriptionChanged(value: String) {
        _uiState.update { it.copy(documentDescriptionInput = value.take(300)) }
    }

    fun addDocument(uri: Uri) {
        val current = _uiState.value
        val dateText = current.documentDateInput.trim()
        val date = if (dateText.isEmpty()) null else parseDateInput(dateText)
        if (dateText.isNotEmpty() && date == null) {
            _uiState.update { it.copy(messageRes = R.string.pregnancy_invalid_date) }
            return
        }
        val description = current.documentDescriptionInput.trim()
        viewModelScope.launch {
            try {
                val document = withContext(Dispatchers.IO) {
                    val resolver = appContext.contentResolver
                    val name = resolveDisplayName(uri) ?: "document"
                    val mime = resolver.getType(uri) ?: "application/octet-stream"
                    val id = repository.allocateDocumentId()
                    val dir = File(appContext.filesDir, "documents").apply { mkdirs() }
                    val safeName = name.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80)
                    val target = File(dir, "${id}_$safeName")
                    resolver.openInputStream(uri)?.use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    } ?: throw IllegalStateException("Could not read document")
                    StoredDocument(
                        id = id,
                        name = name,
                        mimeType = mime,
                        storedPath = target.absolutePath,
                        date = date,
                        description = description,
                    )
                }
                repository.saveDocuments(repository.getDocuments() + document)
                _uiState.update { state ->
                    state.copy(
                        documents = repository.getDocuments(),
                        documentDateInput = "",
                        documentDescriptionInput = "",
                        messageRes = R.string.document_saved,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(messageRes = R.string.document_save_failed) }
            }
        }
    }

    fun removeDocument(id: Long) {
        val document = repository.getDocuments().firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                runCatching { File(document.storedPath).delete() }
            }
            repository.saveDocuments(repository.getDocuments().filterNot { it.id == id })
            _uiState.update { it.copy(documents = repository.getDocuments()) }
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        val fromProvider = runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        }.getOrNull()
        return fromProvider ?: uri.lastPathSegment
    }

    private fun parseTime(text: String): LocalTime? {
        val parts = text.trim().split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return LocalTime.of(hour, minute)
    }

    private fun formatWeight(value: Float): String =
        if (value == value.toInt().toFloat()) value.toInt().toString() else value.toString()

    companion object {
        private const val MAX_TEXT = 500
        private const val MAX_NAME = 30

        fun factory(repository: CycleRepository, context: Context): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val appContext = context.applicationContext
                    PregnancyViewModel(
                        repository = repository,
                        settingsStore = SettingsStore(appContext),
                        reminderScheduler = WorkManagerReminderScheduler(appContext),
                        pregnancyReminderScheduler = PregnancyReminderScheduler(appContext),
                        appContext = appContext,
                    )
                }
            }
    }
}
