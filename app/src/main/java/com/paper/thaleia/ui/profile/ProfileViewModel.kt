package com.paper.thaleia.ui.profile

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.data.AutoBackupStore
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.ProfileAvatarStore
import com.paper.thaleia.data.SettingsStore
import com.paper.thaleia.domain.Profile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ProfileUiState(
    val profiles: List<Profile> = emptyList(),
    val activeId: String = "",
) {
    val activeProfile: Profile?
        get() = profiles.firstOrNull { it.id == activeId } ?: profiles.firstOrNull()
    val otherProfiles: List<Profile>
        get() = profiles.filterNot { it.id == activeId }
}

class ProfileViewModel(
    private val repository: CycleRepository,
    private val settingsStore: SettingsStore,
    private val avatarStore: ProfileAvatarStore,
    private val autoBackupStore: AutoBackupStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        ProfileUiState(
            profiles = settingsStore.profiles.value,
            activeId = settingsStore.activeProfileId.value,
        ),
    )
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsStore.profiles.collect { profiles ->
                _uiState.update { it.copy(profiles = profiles) }
            }
        }
        viewModelScope.launch {
            settingsStore.activeProfileId.collect { id ->
                _uiState.update { it.copy(activeId = id) }
            }
        }
    }

    fun loadPhoto(profile: Profile): Bitmap? = avatarStore.load(profile.photoFileName)

    /** Saves the edited name and picture of the active profile. */
    fun updateActiveProfile(draft: ProfileDraft) {
        val active = _uiState.value.activeProfile ?: return
        val photoFileName = applyPhotoChange(active, draft)
        settingsStore.updateProfile(
            active.copy(
                name = draft.name.ifBlank { active.name },
                avatarSeed = draft.avatarSeed,
                photoFileName = photoFileName,
            ),
        )
    }

    /** Creates a new profile, stores its picture, then switches to it. */
    fun createProfile(draft: ProfileDraft) {
        val created = settingsStore.createProfile(
            name = draft.name,
            avatarSeed = draft.avatarSeed,
        )
        val photoFileName = applyPhotoChange(created, draft)
        if (photoFileName != created.photoFileName) {
            settingsStore.updateProfile(created.copy(photoFileName = photoFileName))
        }
        settingsStore.activateProfile(created.id)
    }

    private fun applyPhotoChange(profile: Profile, draft: ProfileDraft): String? {
        return when {
            draft.photo != null -> {
                // A new file name makes Compose reload the new picture at once.
                val fileName = "${profile.id}-${System.currentTimeMillis()}.png"
                avatarStore.save(fileName, draft.photo)
                avatarStore.delete(profile.photoFileName)
                fileName
            }
            draft.removePhoto -> {
                avatarStore.delete(profile.photoFileName)
                null
            }
            else -> profile.photoFileName
        }
    }

    /** Saves the first registered profile and closes the setup prompt. */
    fun completeSetup(draft: ProfileDraft) {
        updateActiveProfile(draft)
        settingsStore.completeProfileSetup()
    }

    fun selectProfile(id: String) {
        settingsStore.activateProfile(id)
    }

    fun deleteProfile(profile: Profile) {
        viewModelScope.launch {
            repository.deleteProfileData(profile.id)
            withContext(Dispatchers.IO) { autoBackupStore.deleteForProfile(profile.name) }
            settingsStore.deleteProfile(profile.id)
        }
    }

    companion object {
        fun factory(repository: CycleRepository, context: Context): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val appContext = context.applicationContext
                    ProfileViewModel(
                        repository = repository,
                        settingsStore = SettingsStore(appContext),
                        avatarStore = ProfileAvatarStore(appContext),
                        autoBackupStore = AutoBackupStore(appContext),
                    )
                }
            }
    }
}
