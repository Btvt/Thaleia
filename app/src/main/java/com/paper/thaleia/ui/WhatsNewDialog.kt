package com.paper.thaleia.ui

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.paper.thaleia.BuildConfig
import com.paper.thaleia.R
import com.paper.thaleia.data.SettingsStore

/**
 * One-time dialog shown after an app update.
 * Update R.string.whats_new_body (English and French) and PatchNotesScreen before a new tag.
 */
@Composable
fun WhatsNewDialog(settingsStore: SettingsStore) {
    val currentVersion = BuildConfig.VERSION_NAME
    var show by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val lastSeen = settingsStore.lastSeenWhatsNewVersion()
        if (lastSeen == null) {
            if (settingsStore.hasExistingInstallSettings()) {
                show = true
            } else {
                settingsStore.saveLastSeenWhatsNewVersion(currentVersion)
            }
        } else if (lastSeen != currentVersion) {
            show = true
        }
    }

    if (show) {
        val dismiss = {
            settingsStore.saveLastSeenWhatsNewVersion(currentVersion)
            show = false
        }
        AlertDialog(
            onDismissRequest = dismiss,
            title = { Text(stringResource(R.string.whats_new_title, currentVersion)) },
            text = {
                Text(
                    text = stringResource(R.string.whats_new_body),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = {
                TextButton(onClick = dismiss) {
                    Text(stringResource(R.string.action_ok))
                }
            },
        )
    }
}
