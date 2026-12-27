package com.paper.thaleia.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paper.thaleia.BuildConfig
import com.paper.thaleia.R
import com.paper.thaleia.data.SettingsStore
import com.paper.thaleia.ui.core.MarkedBodyText

/**
 * One-time dialog shown after an update, or a welcome dialog on a fresh install.
 * Update R.string.whats_new_body (English and French) before a new tag.
 */
@Composable
fun WhatsNewDialog(settingsStore: SettingsStore) {
    val currentVersion = BuildConfig.VERSION_NAME
    var showWelcome by remember { mutableStateOf(false) }
    var releaseNotes by remember { mutableStateOf<List<ReleaseNote>>(emptyList()) }

    LaunchedEffect(Unit) {
        try {
            val lastSeen = settingsStore.lastSeenWhatsNewVersion()
            when {
                lastSeen == null -> {
                    if (settingsStore.hasExistingInstallSettings()) {
                        releaseNotes = releaseNotesForUpdate(currentVersion, null)
                    } else {
                        showWelcome = true
                    }
                }
                lastSeen != currentVersion -> {
                    releaseNotes = releaseNotesForUpdate(currentVersion, lastSeen)
                }
            }
        } catch (_: Exception) {
        }
    }

    if (showWelcome) {
        val dismiss = {
            runCatching { settingsStore.saveLastSeenWhatsNewVersion(currentVersion) }
            showWelcome = false
        }
        AlertDialog(
            onDismissRequest = dismiss,
            title = { Text(stringResource(R.string.welcome_title)) },
            text = { Text(stringResource(R.string.welcome_body)) },
            confirmButton = {
                TextButton(onClick = dismiss) {
                    Text(stringResource(R.string.action_ok))
                }
            },
        )
    }

    if (releaseNotes.isNotEmpty()) {
        val dismiss = {
            runCatching { settingsStore.saveLastSeenWhatsNewVersion(currentVersion) }
            releaseNotes = emptyList()
        }
        AlertDialog(
            onDismissRequest = dismiss,
            title = { Text(stringResource(R.string.whats_new_title, currentVersion)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    releaseNotes.forEach { release ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "v${release.version}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.semantics { heading() },
                            )
                            MarkedBodyText(
                                text = stringResource(release.bodyRes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = dismiss) {
                    Text(stringResource(R.string.action_ok))
                }
            },
        )
    }
}
