package com.paper.thaleia.ui.settings

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.data.AppCompatLanguagePreference
import com.paper.thaleia.data.AppLanguage
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.LanguagePreference
import com.paper.thaleia.data.NoOpReminderScheduler
import com.paper.thaleia.data.ReminderScheduler
import com.paper.thaleia.data.SettingsStore
import com.paper.thaleia.domain.ExportDecodeResult
import com.paper.thaleia.domain.ImportMode
import com.paper.thaleia.domain.ThaleiaExport
import com.paper.thaleia.domain.decodeDataExport
import com.paper.thaleia.domain.encodeDataExport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.Instant

data class PendingImport(
    val periodCount: Int,
    val dayLogCount: Int,
)

enum class SettingsError {
    EXPORT_FAILED,
    IMPORT_READ_FAILED,
    IMPORT_INVALID_FILE,
    IMPORT_UNSUPPORTED_VERSION,
    IMPORT_FAILED,
    DELETE_FAILED,
}

enum class SettingsMessage {
    EXPORTED,
    IMPORTED,
    DELETED,
}

data class SettingsUiState(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val isBusy: Boolean = false,
    val pendingImport: PendingImport? = null,
    val showDeleteFirstDialog: Boolean = false,
    val showDeleteTypedDialog: Boolean = false,
    val deleteTypedText: String = "",
    val error: SettingsError? = null,
    val message: SettingsMessage? = null,
)

class SettingsViewModel(
    private val repository: CycleRepository,
    private val contentResolver: ContentResolver,
    private val settingsStore: SettingsStore,
    private val reminderScheduler: ReminderScheduler,
    private val languagePreference: LanguagePreference,
    private val now: () -> Instant = Instant::now,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        SettingsUiState(language = languagePreference.current()),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private var pendingExport: ThaleiaExport? = null

    fun refreshLanguage() {
        val current = languagePreference.current()
        if (_uiState.value.language != current) {
            _uiState.update { it.copy(language = current) }
        }
    }

    fun setLanguage(language: AppLanguage) {
        if (_uiState.value.language == language) return
        _uiState.update { it.copy(language = language) }
        languagePreference.set(language)
    }

    fun exportTo(uri: Uri) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, error = null, message = null) }
        viewModelScope.launch {
            try {
                val export = repository.exportData(now().toString())
                val json = encodeDataExport(export)
                withContext(Dispatchers.IO) {
                    val stream = contentResolver.openOutputStream(uri, "wt")
                        ?: throw IOException("Could not open export destination")
                    stream.bufferedWriter(Charsets.UTF_8).use { it.write(json) }
                }
                _uiState.update {
                    it.copy(isBusy = false, message = SettingsMessage.EXPORTED)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, error = SettingsError.EXPORT_FAILED)
                }
            }
        }
    }

    fun importFrom(uri: Uri) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, error = null, message = null) }
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val stream = contentResolver.openInputStream(uri)
                        ?: throw IOException("Could not open import source")
                    val text = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    decodeDataExport(text)
                }
                when (result) {
                    is ExportDecodeResult.Success -> {
                        pendingExport = result.export
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                pendingImport = PendingImport(
                                    periodCount = result.export.periods.size,
                                    dayLogCount = result.export.dayLogs.size,
                                ),
                            )
                        }
                    }
                    ExportDecodeResult.InvalidFile -> _uiState.update {
                        it.copy(isBusy = false, error = SettingsError.IMPORT_INVALID_FILE)
                    }
                    ExportDecodeResult.UnsupportedVersion -> _uiState.update {
                        it.copy(
                            isBusy = false,
                            error = SettingsError.IMPORT_UNSUPPORTED_VERSION,
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, error = SettingsError.IMPORT_READ_FAILED)
                }
            }
        }
    }

    fun dismissImport() {
        pendingExport = null
        _uiState.update { it.copy(pendingImport = null) }
    }

    fun confirmImport(mode: ImportMode) {
        val export = pendingExport ?: return
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, pendingImport = null, error = null) }
        viewModelScope.launch {
            try {
                repository.importData(export, mode)
                pendingExport = null
                _uiState.update {
                    it.copy(isBusy = false, message = SettingsMessage.IMPORTED)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                pendingExport = null
                _uiState.update {
                    it.copy(isBusy = false, error = SettingsError.IMPORT_FAILED)
                }
            }
        }
    }

    fun requestDelete() {
        if (_uiState.value.isBusy) return
        _uiState.update {
            it.copy(showDeleteFirstDialog = true, error = null)
        }
    }

    fun dismissDeleteDialogs() {
        _uiState.update {
            it.copy(
                showDeleteFirstDialog = false,
                showDeleteTypedDialog = false,
                deleteTypedText = "",
            )
        }
    }

    fun confirmDeleteFirstStep() {
        if (_uiState.value.isBusy) return
        _uiState.update {
            it.copy(
                showDeleteFirstDialog = false,
                showDeleteTypedDialog = true,
                deleteTypedText = "",
            )
        }
    }

    fun onDeleteTextChanged(value: String) {
        _uiState.update { it.copy(deleteTypedText = value.take(MAX_DELETE_INPUT_LENGTH)) }
    }

    fun confirmDeleteTyped() {
        val state = _uiState.value
        if (state.isBusy || state.deleteTypedText != DELETE_CONFIRMATION_WORD) return
        _uiState.update {
            it.copy(
                isBusy = true,
                showDeleteTypedDialog = false,
                deleteTypedText = "",
                error = null,
            )
        }
        viewModelScope.launch {
            try {
                repository.deleteAllData()
                settingsStore.clear()
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        language = AppLanguage.SYSTEM,
                        message = SettingsMessage.DELETED,
                    )
                }
                languagePreference.set(AppLanguage.SYSTEM)
                reminderScheduler.cancelAll()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, error = SettingsError.DELETE_FAILED)
                }
            }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }

    companion object {
        const val DELETE_CONFIRMATION_WORD = "DELETE"
        private const val MAX_DELETE_INPUT_LENGTH = 32

        fun factory(repository: CycleRepository, context: Context): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val appContext = context.applicationContext
                    SettingsViewModel(
                        repository = repository,
                        contentResolver = appContext.contentResolver,
                        settingsStore = SettingsStore(appContext),
                        reminderScheduler = NoOpReminderScheduler,
                        languagePreference = AppCompatLanguagePreference,
                    )
                }
            }
    }
}
