package com.paper.thaleia.ui.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.Profile
import com.paper.thaleia.domain.randomAvatarSeed
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinOutlinedButton
import com.paper.thaleia.ui.core.SkinPageScaffold
import com.paper.thaleia.ui.core.SkinPrimaryButton
import com.paper.thaleia.ui.core.SkinSectionTitle

@Composable
fun ProfileRoute(
    viewModel: ProfileViewModel,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    ProfileScreen(
        uiState = uiState,
        loadPhoto = viewModel::loadPhoto,
        onBack = onBack,
        onUpdateActive = viewModel::updateActiveProfile,
        onCreateProfile = viewModel::createProfile,
        onSelectProfile = viewModel::selectProfile,
        onDeleteProfile = viewModel::deleteProfile,
    )
}

@Composable
private fun ProfileScreen(
    uiState: ProfileUiState,
    loadPhoto: (Profile) -> android.graphics.Bitmap?,
    onBack: () -> Unit,
    onUpdateActive: (ProfileDraft) -> Unit,
    onCreateProfile: (ProfileDraft) -> Unit,
    onSelectProfile: (String) -> Unit,
    onDeleteProfile: (Profile) -> Unit,
) {
    var showEditActive by remember { mutableStateOf(false) }
    var showCreate by remember { mutableStateOf(false) }
    var profileToDelete by remember { mutableStateOf<Profile?>(null) }
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }

    SkinPageScaffold(
        title = stringResource(R.string.profile_title),
        kicker = stringResource(R.string.app_name),
        onBack = onBack,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            uiState.activeProfile?.let { active ->
                SkinCard(modifier = Modifier.fillMaxWidth()) {
                    SkinSectionTitle(title = stringResource(R.string.profile_current_title))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ProfileAvatar(profile = active, size = 64.dp)
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = active.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringResource(R.string.profile_active_label),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    SkinOutlinedButton(
                        onClick = { showEditActive = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.profile_edit_action))
                    }
                    Text(
                        text = stringResource(R.string.profile_switch_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SkinPrimaryButton(
                onClick = { showCreate = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.profile_create_action))
            }

            if (uiState.otherProfiles.isNotEmpty()) {
                SkinCard(modifier = Modifier.fillMaxWidth()) {
                    SkinSectionTitle(title = stringResource(R.string.profile_others_title))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.otherProfiles.forEach { profile ->
                            val expanded = expandedId == profile.id
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedId = if (expanded) null else profile.id }
                                    .padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ProfileAvatar(profile = profile, size = 40.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = profile.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = { profileToDelete = profile }) {
                                        Text(
                                            text = stringResource(R.string.profile_delete_action),
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                                if (expanded) {
                                    SkinOutlinedButton(
                                        onClick = { onSelectProfile(profile.id) },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(stringResource(R.string.profile_use_action))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditActive) {
        val active = uiState.activeProfile
        if (active != null) {
            ProfileSetupDialog(
                title = stringResource(R.string.profile_edit_title),
                confirmLabel = stringResource(R.string.action_save),
                initialName = active.name,
                initialSeed = active.avatarSeed,
                initialPhoto = remember(active.photoFileName) { loadPhoto(active) },
                onDismiss = { showEditActive = false },
                onConfirm = { draft ->
                    showEditActive = false
                    onUpdateActive(draft)
                },
            )
        } else {
            showEditActive = false
        }
    }

    if (showCreate) {
        val defaultSeed = remember { randomAvatarSeed() }
        ProfileSetupDialog(
            title = stringResource(R.string.profile_create_title),
            confirmLabel = stringResource(R.string.profile_create_confirm),
            initialName = stringResource(R.string.profile_default_name),
            initialSeed = defaultSeed,
            initialPhoto = null,
            onDismiss = { showCreate = false },
            onConfirm = { draft ->
                showCreate = false
                onCreateProfile(draft)
            },
        )
    }

    profileToDelete?.let { profile ->
        AlertDialog(
            onDismissRequest = { profileToDelete = null },
            title = { Text(stringResource(R.string.profile_delete_title)) },
            text = {
                Text(stringResource(R.string.profile_delete_message, profile.name))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        profileToDelete = null
                        onDeleteProfile(profile)
                    },
                ) {
                    Text(
                        text = stringResource(R.string.profile_delete_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { profileToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}
