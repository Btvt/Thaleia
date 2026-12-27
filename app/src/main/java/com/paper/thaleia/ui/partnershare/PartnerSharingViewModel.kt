package com.paper.thaleia.ui.partnershare

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.PartnerShareCrypto
import com.paper.thaleia.data.ProfileAvatarStore
import com.paper.thaleia.data.SettingsStore
import com.paper.thaleia.domain.PartnerShareCategory
import com.paper.thaleia.domain.PartnerSharePayload
import com.paper.thaleia.domain.decodePartnerShare
import com.paper.thaleia.domain.encodePartnerShare
import com.paper.thaleia.ui.profile.ProfileDraft
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

enum class PartnerSharingError {
    SELECT_ONE,
    TOO_LARGE,
    INVALID_QR,
    GENERATE_FAILED,
    IMPORT_FAILED,
}

data class PartnerSharingUiState(
    val selectedCategories: Set<PartnerShareCategory> = emptySet(),
    val isBusy: Boolean = false,
    val qrContent: String? = null,
    val incoming: PartnerSharePayload? = null,
    val partnerExpectedPeriod: LocalDate? = null,
    val imported: Boolean = false,
    val error: PartnerSharingError? = null,
    val showNewProfilePrompt: Boolean = false,
)

class PartnerSharingViewModel(
    private val repository: CycleRepository,
    private val settingsStore: SettingsStore,
    private val avatarStore: ProfileAvatarStore,
    private val now: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        PartnerSharingUiState(partnerExpectedPeriod = settingsStore.loadPartnerExpectedPeriod()),
    )
    val uiState: StateFlow<PartnerSharingUiState> = _uiState.asStateFlow()

    fun setSelected(category: PartnerShareCategory, selected: Boolean) {
        _uiState.update { state ->
            state.copy(
                selectedCategories = if (selected) {
                    state.selectedCategories + category
                } else {
                    state.selectedCategories - category
                },
                qrContent = null,
                imported = false,
                error = null,
            )
        }
    }

    fun generateQr() {
        val state = _uiState.value
        if (state.isBusy) return
        if (state.selectedCategories.isEmpty()) {
            _uiState.update { it.copy(error = PartnerSharingError.SELECT_ONE, qrContent = null) }
            return
        }
        val categories = state.selectedCategories
        _uiState.update { it.copy(isBusy = true, error = null, imported = false, qrContent = null) }
        viewModelScope.launch {
            try {
                val payload = repository.buildPartnerShare(categories, now())
                val plain = encodePartnerShare(payload)
                val qr = withContext(Dispatchers.Default) { PartnerShareCrypto.encode(plain) }
                if (qr == null) {
                    _uiState.update {
                        it.copy(isBusy = false, error = PartnerSharingError.TOO_LARGE)
                    }
                } else {
                    _uiState.update {
                        it.copy(isBusy = false, qrContent = qr, error = null)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, error = PartnerSharingError.GENERATE_FAILED)
                }
            }
        }
    }

    fun dismissQr() {
        _uiState.update { it.copy(qrContent = null) }
    }

    fun onQrScanned(contents: String) {
        if (_uiState.value.isBusy) return
        val plain = PartnerShareCrypto.decode(contents)
        val payload = plain?.let(::decodePartnerShare)
        if (payload == null) {
            _uiState.update {
                it.copy(incoming = null, error = PartnerSharingError.INVALID_QR, imported = false)
            }
        } else {
            _uiState.update {
                it.copy(
                    incoming = payload,
                    error = null,
                    qrContent = null,
                    imported = false,
                )
            }
        }
    }

    fun dismissIncoming() {
        _uiState.update { it.copy(incoming = null) }
    }

    fun importIncoming() {
        val payload = _uiState.value.incoming ?: return
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, error = null) }
        viewModelScope.launch {
            try {
                repository.importPartnerShare(payload, now())
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        incoming = null,
                        imported = true,
                        error = null,
                        partnerExpectedPeriod = settingsStore.loadPartnerExpectedPeriod(),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, error = PartnerSharingError.IMPORT_FAILED)
                }
            }
        }
    }

    fun startImportIntoNewProfile() {
        if (_uiState.value.incoming == null || _uiState.value.isBusy) return
        _uiState.update { it.copy(showNewProfilePrompt = true) }
    }

    fun dismissNewProfilePrompt() {
        _uiState.update { it.copy(showNewProfilePrompt = false) }
    }

    /** Creates a new profile, switches to it and imports the partner share there. */
    fun confirmImportIntoNewProfile(draft: ProfileDraft) {
        val payload = _uiState.value.incoming ?: return
        if (_uiState.value.isBusy) return
        _uiState.update {
            it.copy(isBusy = true, showNewProfilePrompt = false, error = null)
        }
        viewModelScope.launch {
            try {
                withContext(NonCancellable + Dispatchers.IO) {
                    val created = settingsStore.createProfile(
                        name = draft.name,
                        avatarSeed = draft.avatarSeed,
                    )
                    val photoFileName = when {
                        draft.photo != null -> {
                            val fileName = ProfileAvatarStore.photoFileNameFor(created.id)
                            avatarStore.save(fileName, draft.photo)
                            fileName
                        }
                        draft.removePhoto -> null
                        else -> created.photoFileName
                    }
                    if (photoFileName != created.photoFileName) {
                        settingsStore.updateProfile(created.copy(photoFileName = photoFileName))
                    }
                    settingsStore.activateProfile(created.id)
                    repository.importPartnerShare(payload, now())
                }
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        incoming = null,
                        imported = true,
                        error = null,
                        partnerExpectedPeriod = settingsStore.loadPartnerExpectedPeriod(),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isBusy = false, error = PartnerSharingError.IMPORT_FAILED)
                }
            }
        }
    }

    companion object {
        fun factory(repository: CycleRepository, context: Context): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val appContext = context.applicationContext
                    PartnerSharingViewModel(
                        repository = repository,
                        settingsStore = SettingsStore(appContext),
                        avatarStore = ProfileAvatarStore(appContext),
                    )
                }
            }
    }
}
