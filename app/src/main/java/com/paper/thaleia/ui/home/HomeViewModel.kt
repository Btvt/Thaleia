package com.paper.thaleia.ui.home

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.data.AndroidBackupDiscovery
import com.paper.thaleia.data.BackupCrypto
import com.paper.thaleia.data.BackupDiscovery
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.FoundBackup
import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.CycleDurationSettings
import com.paper.thaleia.domain.CyclePhase
import com.paper.thaleia.domain.CycleProgression
import com.paper.thaleia.domain.ExportDecodeResult
import com.paper.thaleia.domain.FertileWindowResult
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.HomeHighlightRanges
import com.paper.thaleia.domain.ImportMode
import com.paper.thaleia.domain.LateCycleStatus
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.domain.DEFAULT_PREGNANCY_PHASE_END_WEEKS
import com.paper.thaleia.domain.PregnancyProgress
import com.paper.thaleia.domain.PregnancyState
import com.paper.thaleia.domain.pregnancyProgress
import com.paper.thaleia.domain.MAX_DAY_LOG_NOTE_LENGTH
import com.paper.thaleia.domain.currentCycleDay
import com.paper.thaleia.domain.cyclePhaseForDate
import com.paper.thaleia.domain.cycleProgression
import com.paper.thaleia.domain.decodeDataExport
import com.paper.thaleia.domain.effectiveCycleLength
import com.paper.thaleia.domain.effectivePeriodDuration
import com.paper.thaleia.domain.fertileWindow
import com.paper.thaleia.domain.homeHighlightRanges
import com.paper.thaleia.domain.lateCycleStatus as computeLateCycleStatus
import com.paper.thaleia.domain.parseWeightKg
import com.paper.thaleia.domain.recentCycleLengths
import com.paper.thaleia.domain.toggleLogLabel
import com.paper.thaleia.ui.formatWeightKgInput
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class HomeUiState(
    val isLoading: Boolean = true,
    val hasCycles: Boolean = false,
    val estimateDate: LocalDate? = null,
    val averageCycleLengthDays: Int? = null,
    val averagePeriodDurationDays: Int? = null,
    val cyclesInAverage: Int = 0,
    val usesCustomCycleLength: Boolean = false,
    val cycleDay: Int? = null,
    val currentPhase: CyclePhase? = null,
    val lateCycleStatus: LateCycleStatus? = null,
    val hasError: Boolean = false,
    val fertileWindow: ClosedRange<LocalDate>? = null,
    val fertileWindowReason: String? = null,
    val paused: Boolean = false,
    val lastCycleStart: LocalDate? = null,
    val lastCycleEnd: LocalDate? = null,
    val highlights: HomeHighlightRanges = HomeHighlightRanges(),
    val progression: CycleProgression? = null,
    val todayDate: LocalDate? = null,
    val todayIsPeriodDay: Boolean = false,
    val todayIsPregnancyDay: Boolean = false,
    val todayFlow: FlowLevel = FlowLevel.MEDIUM,
    val todayLabels: Set<LogLabel> = emptySet(),
    val todayCustomLabels: Set<String> = emptySet(),
    val todayWeightKg: Float? = null,
    val todayNote: String = "",
    val todayDraftIsPeriodDay: Boolean = false,
    val todayDraftIsPregnancyDay: Boolean = false,
    val todayDraftFlow: FlowLevel = FlowLevel.MEDIUM,
    val todayDraftLabels: Set<LogLabel> = emptySet(),
    val todayDraftCustomLabels: Set<String> = emptySet(),
    val todayDraftWeightText: String = "",
    val todayDraftNote: String = "",
    val todayExpanded: Boolean = false,
    val todaySaving: Boolean = false,
    val todayError: Boolean = false,
    val foundBackup: FoundBackup? = null,
    val showRestorePrompt: Boolean = false,
    val backupKeepPrompt: FoundBackup? = null,
    val backupError: Boolean = false,
    val foundBackupPassphrasePrompt: Boolean = false,
    val foundBackupPassphraseError: Boolean = false,
    val pregnancyActive: Boolean = false,
    val pregnancyProgress: PregnancyProgress? = null,
    val pregnancyDueDate: LocalDate? = null,
    val pregnancyPhaseEndWeeks: List<Int> = DEFAULT_PREGNANCY_PHASE_END_WEEKS,
    val pregnancyBabyName: String = "",
    val showFertileWindow: Boolean = true,
    val predictionsEnabled: Boolean = true,
)

fun homeUiState(
    cycles: List<Cycle>,
    estimateDate: LocalDate?,
    averageCycleLengthDays: Int?,
    today: LocalDate,
    paused: Boolean = false,
    settings: CycleDurationSettings = CycleDurationSettings(),
    todayEntry: DayEntry? = null,
    pregnancy: PregnancyState? = null,
    showFertileWindow: Boolean = true,
    manualCyclePhase: CyclePhase? = null,
    predictionsEnabled: Boolean = true,
): HomeUiState {
    val sanitized = settings.sanitized()
    val pregnancyActive = pregnancy?.active == true
    val effectivePaused = paused || pregnancyActive
    val estimatesAllowed = !effectivePaused && predictionsEnabled
    val cycleLength = effectiveCycleLength(cycles, sanitized) ?: averageCycleLengthDays
    val periodDuration = effectivePeriodDuration(cycles, sanitized)
    val fertileWindowResult = fertileWindow(cycles, today, sanitized)
    val lastCycle = cycles.maxByOrNull { it.startDate }
    val savedIsPeriodDay = todayEntry?.isPeriodDay == true
    val savedIsPregnancyDay = todayEntry?.isPregnancyDay == true
    val savedFlow = todayEntry?.flowLevel?.takeUnless { it == FlowLevel.NONE } ?: FlowLevel.MEDIUM
    val savedLabels = todayEntry?.labels.orEmpty()
    val savedCustomLabels = todayEntry?.customLabels.orEmpty()
    val savedWeight = todayEntry?.weightKg
    val savedNote = todayEntry?.note.orEmpty()
    return HomeUiState(
        isLoading = false,
        hasCycles = cycles.isNotEmpty(),
        estimateDate = if (estimatesAllowed) estimateDate else null,
        averageCycleLengthDays = cycleLength,
        averagePeriodDurationDays = periodDuration,
        cyclesInAverage = if (sanitized.hasCustomCycleLength) 0 else recentCycleLengths(cycles).size,
        usesCustomCycleLength = sanitized.hasCustomCycleLength,
        cycleDay = if (pregnancyActive) null else currentCycleDay(cycles, today),
        currentPhase = if (pregnancyActive) null else {
            manualCyclePhase ?: cyclePhaseForDate(
                cycles = cycles,
                averageCycleLengthDays = cycleLength,
                averagePeriodDurationDays = periodDuration,
                date = today,
                settings = sanitized,
            )
        },
        lateCycleStatus = if (estimatesAllowed) computeLateCycleStatus(cycles, today, sanitized) else null,
        fertileWindow = if (!estimatesAllowed || !showFertileWindow) null else fertileWindowResult.fertileWindow,
        fertileWindowReason = if (!estimatesAllowed || !showFertileWindow) null else fertileWindowResult.reason,
        paused = effectivePaused,
        lastCycleStart = lastCycle?.startDate,
        lastCycleEnd = lastCycle?.endDate,
        highlights = if (pregnancyActive) HomeHighlightRanges() else homeHighlightRanges(
            cycles = cycles,
            averageCycleLengthDays = cycleLength,
            averagePeriodDurationDays = periodDuration,
            today = today,
            paused = effectivePaused,
            settings = sanitized,
        ).let {
            val base = if (showFertileWindow) it else it.copy(fertileWindow = null)
            if (manualCyclePhase != null) base.copy(phase = null) else base
        },
        progression = if (pregnancyActive) null else cycleProgression(
            cycles = cycles,
            averageCycleLengthDays = cycleLength,
            averagePeriodDurationDays = periodDuration,
            today = today,
            paused = effectivePaused,
            settings = sanitized,
        ),
        pregnancyActive = pregnancyActive,
        pregnancyProgress = pregnancy?.let { pregnancyProgress(it, today) },
        pregnancyDueDate = pregnancy?.dueDate,
        pregnancyPhaseEndWeeks = pregnancy?.phaseEndWeeks ?: DEFAULT_PREGNANCY_PHASE_END_WEEKS,
        pregnancyBabyName = pregnancy?.babyName.orEmpty(),
        showFertileWindow = showFertileWindow,
        predictionsEnabled = predictionsEnabled,
        todayDate = today,
        todayIsPeriodDay = savedIsPeriodDay,
        todayIsPregnancyDay = savedIsPregnancyDay,
        todayFlow = savedFlow,
        todayLabels = savedLabels,
        todayCustomLabels = savedCustomLabels,
        todayWeightKg = savedWeight,
        todayNote = savedNote,
        todayDraftIsPeriodDay = savedIsPeriodDay,
        todayDraftIsPregnancyDay = savedIsPregnancyDay,
        todayDraftFlow = savedFlow,
        todayDraftLabels = savedLabels,
        todayDraftCustomLabels = savedCustomLabels,
        todayDraftWeightText = savedWeight?.let(::formatWeightKgInput).orEmpty(),
        todayDraftNote = savedNote,
    )
}

class HomeViewModel(
    private val repository: CycleRepository,
    private val backupDiscovery: BackupDiscovery? = null,
    private val contentResolver: ContentResolver? = null,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var backupPromptChecked = false
    private var pendingFoundBackup: FoundBackup? = null
    private var restorePromptPending = false
    private var pendingEncryptedRestore: PendingEncryptedRestore? = null
    private var foundBackupPassphraseError = false

    fun refresh() {
        _uiState.update { it.copy(hasError = false) }
        viewModelScope.launch {
            try {
                _uiState.value = loadHomeState(LocalDate.now())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = HomeUiState(isLoading = false, hasError = true)
            }
        }
    }

    fun expandToday() {
        val state = _uiState.value
        if (state.todayDate == null) return
        _uiState.update {
            it.copy(
                todayExpanded = true,
                todayDraftIsPeriodDay = it.todayIsPeriodDay,
                todayDraftIsPregnancyDay = it.todayIsPregnancyDay,
                todayDraftFlow = it.todayFlow,
                todayDraftLabels = it.todayLabels,
                todayDraftCustomLabels = it.todayCustomLabels,
                todayDraftWeightText = it.todayWeightKg?.let(::formatWeightKgInput).orEmpty(),
                todayDraftNote = it.todayNote,
                todayError = false,
            )
        }
    }

    fun onTodayPeriodDayChanged(isPeriodDay: Boolean) {
        val state = _uiState.value
        if (state.todaySaving || state.todayDate == null) return
        _uiState.update {
            it.copy(
                todayDraftIsPeriodDay = isPeriodDay,
                todayDraftIsPregnancyDay = if (isPeriodDay) false else it.todayDraftIsPregnancyDay,
                todayError = false,
            )
        }
    }

    fun onTodayPregnancyDayChanged(isPregnancyDay: Boolean) {
        val state = _uiState.value
        if (state.todaySaving || state.todayDate == null) return
        _uiState.update {
            it.copy(
                todayDraftIsPregnancyDay = isPregnancyDay,
                todayDraftIsPeriodDay = if (isPregnancyDay) false else it.todayDraftIsPeriodDay,
                todayError = false,
            )
        }
    }

    fun onTodayFlowSelected(flow: FlowLevel) {
        val state = _uiState.value
        if (state.todaySaving || state.todayDate == null) return
        if (flow == FlowLevel.NONE || !state.todayDraftIsPeriodDay) return
        _uiState.update { it.copy(todayDraftFlow = flow, todayError = false) }
    }

    fun onTodayLabelToggled(label: LogLabel) {
        val state = _uiState.value
        if (state.todaySaving || state.todayDate == null) return
        _uiState.update {
            it.copy(
                todayDraftLabels = toggleLogLabel(it.todayDraftLabels, label),
                todayError = false,
            )
        }
    }

    fun onTodayCustomLabelToggled(labelId: String) {
        val state = _uiState.value
        if (state.todaySaving || state.todayDate == null) return
        _uiState.update {
            val selected = it.todayDraftCustomLabels
            it.copy(
                todayDraftCustomLabels = if (labelId in selected) selected - labelId else selected + labelId,
                todayError = false,
            )
        }
    }

    fun onTodayWeightChanged(text: String) {
        val state = _uiState.value
        if (state.todaySaving || state.todayDate == null) return
        _uiState.update { it.copy(todayDraftWeightText = text.take(6), todayError = false) }
    }

    fun onTodayNoteChanged(note: String) {
        val state = _uiState.value
        if (state.todaySaving || state.todayDate == null) return
        _uiState.update {
            it.copy(todayDraftNote = note.take(MAX_DAY_LOG_NOTE_LENGTH), todayError = false)
        }
    }

    fun saveToday() {
        val state = _uiState.value
        if (state.todaySaving || state.todayDate == null || !state.todayExpanded) return
        val isPeriodDay = state.todayDraftIsPeriodDay
        val isPregnancyDay = state.todayDraftIsPregnancyDay
        val flow = state.todayDraftFlow
        val labels = state.todayDraftLabels
        val customLabels = state.todayDraftCustomLabels
        val weightKg = parseWeightKg(state.todayDraftWeightText)
        val note = state.todayDraftNote
        val today = state.todayDate
        _uiState.update { it.copy(todaySaving = true, todayError = false) }
        viewModelScope.launch {
            try {
                if (!isPeriodDay && !isPregnancyDay && labels.isEmpty() && customLabels.isEmpty() &&
                    note.isBlank() && weightKg == null
                ) {
                    repository.deleteDayDetails(today)
                } else {
                    repository.saveDayDetails(
                        date = today,
                        isPeriodDay = isPeriodDay,
                        isPregnancyDay = isPregnancyDay,
                        flow = if (isPeriodDay) flow else null,
                        labels = labels,
                        customLabels = customLabels,
                        note = note,
                        weightKg = weightKg,
                    )
                }
                _uiState.value = loadHomeState(today)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(todaySaving = false, todayError = true) }
            }
        }
    }

    fun useFoundBackup() {
        val backup = pendingFoundBackup ?: return
        val discovery = backupDiscovery ?: return
        if (_uiState.value.isLoading || _uiState.value.todaySaving) return
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) { discovery.read(backup) }
            if (text != null && BackupCrypto.isEncrypted(text)) {
                pendingFoundBackup = null
                pendingEncryptedRestore = PendingEncryptedRestore(text, backup)
                foundBackupPassphraseError = false
                _uiState.update {
                    it.copy(
                        foundBackup = null,
                        foundBackupPassphrasePrompt = true,
                        foundBackupPassphraseError = false,
                    )
                }
                return@launch
            }
            val decoded = withContext(Dispatchers.IO) { text?.let(::decodeDataExport) }
            val export = (decoded as? ExportDecodeResult.Success)?.export
            if (export == null) {
                pendingFoundBackup = null
                _uiState.update {
                    it.copy(foundBackup = null, backupKeepPrompt = null, backupError = true)
                }
                return@launch
            }
            try {
                repository.importData(export, ImportMode.REPLACE)
                pendingFoundBackup = null
                _uiState.value = loadHomeState(LocalDate.now()).copy(
                    foundBackup = null,
                    backupKeepPrompt = backup,
                    backupError = false,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                pendingFoundBackup = null
                _uiState.update {
                    it.copy(foundBackup = null, backupKeepPrompt = null, backupError = true)
                }
            }
        }
    }

    fun submitFoundBackupPassphrase(passphrase: String) {
        val pending = pendingEncryptedRestore ?: return
        if (_uiState.value.isLoading || _uiState.value.todaySaving) return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                BackupCrypto.decrypt(pending.text, passphrase.toCharArray())
            }
            val plain = when (result) {
                is BackupCrypto.DecryptResult.Success -> result.plain
                BackupCrypto.DecryptResult.WrongPassphrase -> {
                    foundBackupPassphraseError = true
                    _uiState.update { it.copy(foundBackupPassphraseError = true) }
                    return@launch
                }
                BackupCrypto.DecryptResult.Invalid -> {
                    pendingEncryptedRestore = null
                    foundBackupPassphraseError = false
                    _uiState.update {
                        it.copy(
                            foundBackupPassphrasePrompt = false,
                            foundBackupPassphraseError = false,
                            backupError = true,
                        )
                    }
                    return@launch
                }
            }
            val decoded = withContext(Dispatchers.IO) { decodeDataExport(plain) }
            val export = (decoded as? ExportDecodeResult.Success)?.export
            if (export == null) {
                pendingEncryptedRestore = null
                foundBackupPassphraseError = false
                _uiState.update {
                    it.copy(
                        foundBackupPassphrasePrompt = false,
                        foundBackupPassphraseError = false,
                        backupError = true,
                    )
                }
                return@launch
            }
            try {
                repository.importData(export, ImportMode.REPLACE)
                pendingEncryptedRestore = null
                foundBackupPassphraseError = false
                _uiState.value = loadHomeState(LocalDate.now()).copy(
                    foundBackup = null,
                    showRestorePrompt = false,
                    foundBackupPassphrasePrompt = false,
                    foundBackupPassphraseError = false,
                    backupKeepPrompt = pending.keepBackup,
                    backupError = false,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                pendingEncryptedRestore = null
                foundBackupPassphraseError = false
                _uiState.update {
                    it.copy(
                        foundBackupPassphrasePrompt = false,
                        foundBackupPassphraseError = false,
                        backupError = true,
                    )
                }
            }
        }
    }

    fun dismissFoundBackupPassphrase() {
        pendingEncryptedRestore = null
        pendingFoundBackup = null
        foundBackupPassphraseError = false
        _uiState.update {
            it.copy(
                foundBackup = null,
                showRestorePrompt = false,
                foundBackupPassphrasePrompt = false,
                foundBackupPassphraseError = false,
            )
        }
    }

    fun dismissFoundBackup() {
        pendingFoundBackup = null
        restorePromptPending = false
        _uiState.update { it.copy(foundBackup = null, showRestorePrompt = false) }
    }

    fun dismissRestorePrompt() {
        restorePromptPending = false
        _uiState.update { it.copy(showRestorePrompt = false) }
    }

    /** Restores an exported backup picked by the user from the system file picker. */
    fun importBackupFrom(uri: Uri) {
        val resolver = contentResolver ?: return
        if (_uiState.value.isLoading || _uiState.value.todaySaving) return
        restorePromptPending = false
        _uiState.update { it.copy(showRestorePrompt = false, backupKeepPrompt = null) }
        viewModelScope.launch {
            val name = withContext(Dispatchers.IO) { displayName(resolver, uri) }
            val text = withContext(Dispatchers.IO) {
                try {
                    resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                } catch (_: Exception) {
                    null
                }
            }
            if (text != null && BackupCrypto.isEncrypted(text)) {
                pendingEncryptedRestore = PendingEncryptedRestore(text, FoundBackup(uri, name))
                foundBackupPassphraseError = false
                _uiState.update {
                    it.copy(
                        foundBackup = null,
                        showRestorePrompt = false,
                        foundBackupPassphrasePrompt = true,
                        foundBackupPassphraseError = false,
                    )
                }
                return@launch
            }
            val decoded = withContext(Dispatchers.IO) { text?.let(::decodeDataExport) }
            val export = (decoded as? ExportDecodeResult.Success)?.export
            if (export == null) {
                _uiState.update {
                    it.copy(foundBackup = null, showRestorePrompt = false, backupError = true)
                }
                return@launch
            }
            try {
                repository.importData(export, ImportMode.REPLACE)
                pendingFoundBackup = null
                _uiState.value = loadHomeState(LocalDate.now()).copy(
                    foundBackup = null,
                    showRestorePrompt = false,
                    backupKeepPrompt = FoundBackup(uri, name),
                    backupError = false,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(foundBackup = null, showRestorePrompt = false, backupError = true)
                }
            }
        }
    }

    private fun displayName(resolver: ContentResolver, uri: Uri): String {
        val fromProvider = try {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
        return fromProvider ?: uri.lastPathSegment ?: uri.toString()
    }

    fun keepFoundBackup() {
        _uiState.update { it.copy(backupKeepPrompt = null) }
    }

    fun deleteFoundBackup() {
        val backup = _uiState.value.backupKeepPrompt
        _uiState.update { it.copy(backupKeepPrompt = null) }
        val discovery = backupDiscovery ?: return
        if (backup == null) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { discovery.delete(backup) }
        }
    }

    fun dismissBackupError() {
        _uiState.update { it.copy(backupError = false) }
    }

    private suspend fun loadHomeState(today: LocalDate): HomeUiState {
        val cycles = repository.getCycles()
        val settings = repository.getCycleDurationSettings()
        val estimate = repository.getEstimatedNextStart()
        val average = repository.getAverageCycleLength()
        val paused = repository.isPauseTracking()
        val pregnancy = repository.getPregnancyState()
        val manualCyclePhase = repository.getManualCyclePhase()
        val showFertileWindow = repository.isShowFertileWindow()
        val predictionsEnabled = repository.isPredictionsEnabled()
        val entry = repository.getDayEntry(today)
        if (!backupPromptChecked && backupDiscovery != null) {
            backupPromptChecked = true
            val entriesEmpty = repository.getDayEntries().isEmpty()
            if (entriesEmpty) {
                pendingFoundBackup = withContext(Dispatchers.IO) { backupDiscovery.findLatest() }
                restorePromptPending = pendingFoundBackup == null
            }
        }
        return homeUiState(
            cycles = cycles,
            estimateDate = estimate,
            averageCycleLengthDays = average,
            today = today,
            paused = paused,
            settings = settings,
            todayEntry = entry,
            pregnancy = pregnancy,
            showFertileWindow = showFertileWindow,
            manualCyclePhase = manualCyclePhase,
            predictionsEnabled = predictionsEnabled,
        ).copy(
            foundBackup = pendingFoundBackup,
            showRestorePrompt = pendingFoundBackup == null && restorePromptPending,
            foundBackupPassphrasePrompt = pendingEncryptedRestore != null,
            foundBackupPassphraseError = foundBackupPassphraseError,
        )
    }

    private data class PendingEncryptedRestore(
        val text: String,
        val keepBackup: FoundBackup,
    )

    companion object {
        fun factory(repository: CycleRepository, context: Context): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val appContext = context.applicationContext
                    HomeViewModel(
                        repository = repository,
                        backupDiscovery = AndroidBackupDiscovery(appContext),
                        contentResolver = appContext.contentResolver,
                    )
                }
            }
    }
}
