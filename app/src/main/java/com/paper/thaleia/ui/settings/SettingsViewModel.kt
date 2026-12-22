package com.paper.thaleia.ui.settings

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.BuildConfig
import com.paper.thaleia.data.AppCompatLanguagePreference
import com.paper.thaleia.data.AppLanguage
import com.paper.thaleia.data.AppSkin
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.GitHubUpdateChecker
import com.paper.thaleia.data.LanguagePreference
import com.paper.thaleia.data.ReminderScheduler
import com.paper.thaleia.data.SettingsStore
import com.paper.thaleia.data.UpdateChecker
import com.paper.thaleia.data.WorkManagerReminderScheduler
import com.paper.thaleia.domain.ExportDecodeResult
import com.paper.thaleia.domain.ImportMode
import com.paper.thaleia.domain.ReleaseInfo
import com.paper.thaleia.domain.ThaleiaExport
import com.paper.thaleia.domain.decodeDataExport
import com.paper.thaleia.domain.encodeDataExport
import com.paper.thaleia.domain.isNewerVersion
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
    UPDATE_CHECK_FAILED,
}

enum class SettingsMessage {
    EXPORTED,
    IMPORTED,
    DELETED,
    UPDATE_UP_TO_DATE,
}

data class SettingsUiState(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val skin: AppSkin = AppSkin.WARM,
    val updateChecksEnabled: Boolean = false,
    val isBusy: Boolean = false,
    val pendingImport: PendingImport? = null,
    val showDeleteFirstDialog: Boolean = false,
    val showDeleteTypedDialog: Boolean = false,
    val deleteTypedText: String = "",
    val error: SettingsError? = null,
    val message: SettingsMessage? = null,
    val isCheckingForUpdates: Boolean = false,
    val availableUpdate: ReleaseInfo? = null,
)

class SettingsViewModel(
    private val repository: CycleRepository,
    private val contentResolver: ContentResolver,
    private val settingsStore: SettingsStore,
    private val reminderScheduler: ReminderScheduler,
    private val languagePreference: LanguagePreference,
    private val updateChecker: UpdateChecker,
    private val now: () -> Instant = Instant::now,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        SettingsUiState(
            language = languagePreference.current(),
            skin = settingsStore.loadSkin(),
            updateChecksEnabled = settingsStore.loadUpdateChecksEnabled(),
        ),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private var pendingExport: ThaleiaExport? = null

    fun refresh() {
        refreshLanguage()
        val skin = settingsStore.loadSkin()
        val updateChecksEnabled = settingsStore.loadUpdateChecksEnabled()
        _uiState.update { state ->
            if (state.skin == skin && state.updateChecksEnabled == updateChecksEnabled) {
                state
            } else {
                state.copy(skin = skin, updateChecksEnabled = updateChecksEnabled)
            }
        }
    }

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

    fun setSkin(skin: AppSkin) {
        if (_uiState.value.skin == skin) return
        _uiState.update { it.copy(skin = skin) }
        settingsStore.saveSkin(skin)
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
                                    periodCount = result.export.periodCount,
                                    dayLogCount = result.export.dayLogCount,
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
                    it.copy(
                        isBusy = false,
                        message = SettingsMessage.IMPORTED,
                    )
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
                languagePreference.set(AppLanguage.SYSTEM)
                reminderScheduler.cancelAll()
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        language = AppLanguage.SYSTEM,
                        skin = AppSkin.WARM,
                        updateChecksEnabled = false,
                        availableUpdate = null,
                        message = SettingsMessage.DELETED,
                    )
                }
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

    fun setUpdateChecksEnabled(enabled: Boolean) {
        if (_uiState.value.updateChecksEnabled == enabled) return
        settingsStore.saveUpdateChecksEnabled(enabled)
        _uiState.update {
            it.copy(
                updateChecksEnabled = enabled,
                availableUpdate = if (enabled) it.availableUpdate else null,
            )
        }
        if (enabled) checkForUpdates()
    }

    fun checkForUpdates() {
        if (_uiState.value.isCheckingForUpdates) return
        if (!_uiState.value.updateChecksEnabled) return
        _uiState.update {
            it.copy(
                isCheckingForUpdates = true,
                error = null,
                message = null,
                availableUpdate = null,
            )
        }
        viewModelScope.launch {
            val release = try {
                updateChecker.fetchLatestRelease()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (release == null) {
                _uiState.update {
                    it.copy(isCheckingForUpdates = false, error = SettingsError.UPDATE_CHECK_FAILED)
                }
            } else if (isNewerVersion(release.tagName, BuildConfig.VERSION_NAME)) {
                _uiState.update {
                    it.copy(isCheckingForUpdates = false, availableUpdate = release)
                }
            } else {
                _uiState.update {
                    it.copy(isCheckingForUpdates = false, message = SettingsMessage.UPDATE_UP_TO_DATE)
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        _uiState.update { it.copy(availableUpdate = null) }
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
                        reminderScheduler = WorkManagerReminderScheduler(appContext),
                        languagePreference = AppCompatLanguagePreference,
                        updateChecker = GitHubUpdateChecker(),
                    )
                }
            }
    }
}
