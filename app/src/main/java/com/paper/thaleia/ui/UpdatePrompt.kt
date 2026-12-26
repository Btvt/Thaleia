package com.paper.thaleia.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.paper.thaleia.BuildConfig
import com.paper.thaleia.R
import com.paper.thaleia.data.UpdateCheckerProvider
import com.paper.thaleia.data.SettingsStore
import com.paper.thaleia.domain.ReleaseInfo
import com.paper.thaleia.domain.isNewerVersion
import com.paper.thaleia.domain.updateDownloadUrl
import java.time.LocalDate

@Composable
fun UpdatePrompts(settingsStore: SettingsStore) {
    val context = LocalContext.current.applicationContext
    if (!BuildConfig.UPDATE_CHECK_ENABLED) return
    val updateChecker = remember { UpdateCheckerProvider.create() }
    var consentAsked by remember { mutableStateOf(settingsStore.hasUpdateCheckConsent()) }
    var updateChecksEnabled by remember { mutableStateOf(settingsStore.loadUpdateChecksEnabled()) }
    var availableUpdate by remember { mutableStateOf<ReleaseInfo?>(null) }

    LaunchedEffect(updateChecksEnabled) {
        if (!updateChecksEnabled) return@LaunchedEffect
        val today = LocalDate.now().toEpochDay()
        if (settingsStore.lastUpdateCheckDay() == today) return@LaunchedEffect
        val release = updateChecker.fetchLatestRelease()
        settingsStore.setLastUpdateCheckDay(today)
        if (release != null && isNewerVersion(release.tagName, BuildConfig.VERSION_NAME)) {
            availableUpdate = release
        }
    }

    if (!consentAsked) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.update_consent_title)) },
            text = { Text(stringResource(R.string.update_consent_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        settingsStore.saveUpdateChecksEnabled(true)
                        consentAsked = true
                        updateChecksEnabled = true
                    },
                ) {
                    Text(stringResource(R.string.update_consent_allow))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        settingsStore.saveUpdateChecksEnabled(false)
                        consentAsked = true
                        updateChecksEnabled = false
                    },
                ) {
                    Text(stringResource(R.string.update_consent_decline))
                }
            },
        )
    }

    availableUpdate?.let { release ->
        UpdateAvailableDialog(
            release = release,
            onDismiss = { availableUpdate = null },
            onUpdate = {
                openUrl(context, updateDownloadUrl(release, BuildConfig.DEBUG))
                availableUpdate = null
            },
        )
    }
}

@Composable
fun UpdateAvailableDialog(
    release: ReleaseInfo,
    onDismiss: () -> Unit,
    onUpdate: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.update_available_title)) },
        text = {
            Text(
                stringResource(
                    R.string.update_available_message,
                    release.tagName,
                    BuildConfig.VERSION_NAME,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = onUpdate) {
                Text(stringResource(R.string.update_action_update))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.update_action_later))
            }
        },
    )
}

fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
    }
}
