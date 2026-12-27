package com.paper.thaleia.ui.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.paper.thaleia.R
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.SettingsStore

/**
 * Asks the user to register a profile on first start and after an update.
 * The default profile already owns any data migrated from older versions.
 */
@Composable
fun ProfileOnboardingHost(
    settingsStore: SettingsStore,
    repository: CycleRepository,
) {
    val setupDone by settingsStore.profileSetupDone.collectAsState()
    if (setupDone) return
    val context = LocalContext.current.applicationContext
    val viewModel: ProfileViewModel = viewModel(
        factory = ProfileViewModel.factory(repository, context),
    )
    val active = settingsStore.activeProfile()
    ProfileSetupDialog(
        title = stringResource(R.string.profile_setup_title),
        confirmLabel = stringResource(R.string.profile_setup_confirm),
        initialName = active.name,
        initialSeed = active.avatarSeed,
        initialPhoto = remember(active.photoFileName) { viewModel.loadPhoto(active) },
        dismissible = false,
        onDismiss = {},
        onConfirm = { draft -> viewModel.completeSetup(draft) },
    )
}
