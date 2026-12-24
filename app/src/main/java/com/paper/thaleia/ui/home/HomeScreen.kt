package com.paper.thaleia.ui.home

import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.data.AppSkin
import com.paper.thaleia.domain.CalendarDateRange
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.ui.PhaseDescriptionText
import com.paper.thaleia.ui.PregnancyPhaseDescriptionText
import com.paper.thaleia.ui.core.HomeActions
import com.paper.thaleia.ui.descriptionRes
import com.paper.thaleia.ui.labelRes
import com.paper.thaleia.ui.pregnancyPhaseTitleRes
import com.paper.thaleia.ui.skins.aether.AetherHomeScreen
import com.paper.thaleia.ui.skins.botanical.BotanicalHomeScreen
import com.paper.thaleia.ui.skins.editorial.EditorialHomeScreen
import com.paper.thaleia.ui.skins.minimalist.MinimalistHomeScreen
import com.paper.thaleia.ui.skins.rosewater.RosewaterHomeScreen
import com.paper.thaleia.ui.skins.solstice.SolsticeHomeScreen
import com.paper.thaleia.ui.theme.LocalAppSkin

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    onOpenCalendar: () -> Unit,
    onShowOnCalendar: (CalendarDateRange) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenCyclePhases: () -> Unit,
    onOpenPregnancy: () -> Unit,
    onOpenJournal: () -> Unit = {},
    onOpenPregnancyPhases: () -> Unit = {},
    onOpenBaby: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) { viewModel.refresh() }
    HomeScreen(
        uiState = uiState,
        onOpenCalendar = onOpenCalendar,
        onShowOnCalendar = onShowOnCalendar,
        onOpenSettings = onOpenSettings,
        onOpenHelp = onOpenHelp,
        onOpenNotifications = onOpenNotifications,
        onOpenStatistics = onOpenStatistics,
        onOpenCyclePhases = onOpenCyclePhases,
        onOpenPregnancy = onOpenPregnancy,
        onOpenJournal = onOpenJournal,
        onOpenPregnancyPhases = onOpenPregnancyPhases,
        onOpenBaby = onOpenBaby,
        onExpandToday = viewModel::expandToday,
        onTodayPeriodDayChanged = viewModel::onTodayPeriodDayChanged,
        onTodayPregnancyDayChanged = viewModel::onTodayPregnancyDayChanged,
        onTodayFlowSelected = viewModel::onTodayFlowSelected,
        onTodayLabelToggled = viewModel::onTodayLabelToggled,
        onTodayCustomLabelToggled = viewModel::onTodayCustomLabelToggled,
        onTodayWeightChanged = viewModel::onTodayWeightChanged,
        onTodayNoteChanged = viewModel::onTodayNoteChanged,
        onSaveToday = viewModel::saveToday,
        onRetry = viewModel::refresh,
        onUseFoundBackup = viewModel::useFoundBackup,
        onSubmitFoundBackupPassphrase = viewModel::submitFoundBackupPassphrase,
        onDismissFoundBackupPassphrase = viewModel::dismissFoundBackupPassphrase,
        onDismissFoundBackup = viewModel::dismissFoundBackup,
        onDismissRestorePrompt = viewModel::dismissRestorePrompt,
        onImportBackup = viewModel::importBackupFrom,
        onKeepFoundBackup = viewModel::keepFoundBackup,
        onDeleteFoundBackup = viewModel::deleteFoundBackup,
        onDismissBackupError = viewModel::dismissBackupError,
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onOpenCalendar: () -> Unit,
    onShowOnCalendar: (CalendarDateRange) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenCyclePhases: () -> Unit,
    onOpenPregnancy: () -> Unit = {},
    onOpenJournal: () -> Unit = {},
    onOpenPregnancyPhases: () -> Unit = {},
    onOpenBaby: () -> Unit = {},
    onExpandToday: () -> Unit,
    onTodayPeriodDayChanged: (Boolean) -> Unit,
    onTodayPregnancyDayChanged: (Boolean) -> Unit = {},
    onTodayFlowSelected: (FlowLevel) -> Unit,
    onTodayLabelToggled: (LogLabel) -> Unit,
    onTodayCustomLabelToggled: (String) -> Unit = {},
    onTodayWeightChanged: (String) -> Unit,
    onTodayNoteChanged: (String) -> Unit,
    onSaveToday: () -> Unit,
    onRetry: () -> Unit,
    onUseFoundBackup: () -> Unit = {},
    onSubmitFoundBackupPassphrase: (String) -> Unit = {},
    onDismissFoundBackupPassphrase: () -> Unit = {},
    onDismissFoundBackup: () -> Unit = {},
    onDismissRestorePrompt: () -> Unit = {},
    onImportBackup: (Uri) -> Unit = {},
    onKeepFoundBackup: () -> Unit = {},
    onDeleteFoundBackup: () -> Unit = {},
    onDismissBackupError: () -> Unit = {},
) {
    var showPhaseInfo by rememberSaveable { mutableStateOf(false) }
    var showPregnancyInfo by rememberSaveable { mutableStateOf(false) }
    var backupPassphrase by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(uiState.foundBackupPassphrasePrompt) {
        if (!uiState.foundBackupPassphrasePrompt) {
            backupPassphrase = ""
        }
    }
    val context = LocalContext.current
    val backupDeleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { onDeleteFoundBackup() }
    val backupPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportBackup(uri)
    }

    val actions = HomeActions(
        onOpenCalendar = onOpenCalendar,
        onShowOnCalendar = onShowOnCalendar,
        onOpenSettings = onOpenSettings,
        onOpenHelp = onOpenHelp,
        onOpenNotifications = onOpenNotifications,
        onOpenStatistics = onOpenStatistics,
        onOpenCyclePhases = onOpenCyclePhases,
        onOpenPregnancy = onOpenPregnancy,
        onOpenJournal = onOpenJournal,
        onOpenBaby = onOpenBaby,
        onExpandToday = onExpandToday,
        onTodayPeriodDayChanged = onTodayPeriodDayChanged,
        onTodayPregnancyDayChanged = onTodayPregnancyDayChanged,
        onTodayFlowSelected = onTodayFlowSelected,
        onTodayLabelToggled = onTodayLabelToggled,
        onTodayCustomLabelToggled = onTodayCustomLabelToggled,
        onTodayWeightChanged = onTodayWeightChanged,
        onTodayNoteChanged = onTodayNoteChanged,
        onSaveToday = onSaveToday,
        onRetry = onRetry,
        onShowPhaseInfo = { showPhaseInfo = true },
        onShowPregnancyInfo = { showPregnancyInfo = true },
    )

    when (LocalAppSkin.current) {
        AppSkin.EDITORIAL -> EditorialHomeScreen(uiState, actions)
        AppSkin.BOTANICAL -> BotanicalHomeScreen(uiState, actions)
        AppSkin.MINIMALIST -> MinimalistHomeScreen(uiState, actions)
        AppSkin.ROSEWATER -> RosewaterHomeScreen(uiState, actions)
        AppSkin.AETHER -> AetherHomeScreen(uiState, actions)
        AppSkin.SOLSTICE -> SolsticeHomeScreen(uiState, actions)
    }

    uiState.foundBackup?.let { backup ->
        AlertDialog(
            onDismissRequest = onDismissFoundBackup,
            title = { Text(stringResource(R.string.backup_found_title)) },
            text = { Text(stringResource(R.string.backup_found_message, backup.name)) },
            confirmButton = {
                TextButton(onClick = onUseFoundBackup) {
                    Text(stringResource(R.string.backup_found_use))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissFoundBackup) {
                    Text(stringResource(R.string.backup_found_later))
                }
            },
        )
    }
    if (uiState.foundBackupPassphrasePrompt) {
        AlertDialog(
            onDismissRequest = {
                backupPassphrase = ""
                onDismissFoundBackupPassphrase()
            },
            title = { Text(stringResource(R.string.backup_passphrase_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.backup_passphrase_message))
                    OutlinedTextField(
                        value = backupPassphrase,
                        onValueChange = { backupPassphrase = it },
                        label = { Text(stringResource(R.string.backup_passphrase_label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        isError = uiState.foundBackupPassphraseError,
                    )
                    if (uiState.foundBackupPassphraseError) {
                        Text(
                            text = stringResource(R.string.backup_passphrase_wrong),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { onSubmitFoundBackupPassphrase(backupPassphrase) },
                    enabled = backupPassphrase.isNotEmpty(),
                ) {
                    Text(stringResource(R.string.backup_found_use))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        backupPassphrase = ""
                        onDismissFoundBackupPassphrase()
                    },
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
    if (uiState.showRestorePrompt) {
        AlertDialog(
            onDismissRequest = onDismissRestorePrompt,
            title = { Text(stringResource(R.string.backup_restore_title)) },
            text = { Text(stringResource(R.string.backup_restore_message)) },
            confirmButton = {
                TextButton(onClick = { backupPickerLauncher.launch(arrayOf("*/*")) }) {
                    Text(stringResource(R.string.backup_restore_choose))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRestorePrompt) {
                    Text(stringResource(R.string.backup_found_later))
                }
            },
        )
    }
    uiState.backupKeepPrompt?.let { backup ->
        AlertDialog(
            onDismissRequest = onKeepFoundBackup,
            title = { Text(stringResource(R.string.backup_keep_title)) },
            text = { Text(stringResource(R.string.backup_keep_message, backup.name)) },
            confirmButton = {
                TextButton(onClick = onKeepFoundBackup) {
                    Text(stringResource(R.string.backup_keep))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                            backup.uri.authority?.startsWith("media") == true
                        ) {
                            try {
                                backupDeleteLauncher.launch(
                                    IntentSenderRequest.Builder(
                                        MediaStore.createDeleteRequest(
                                            context.contentResolver,
                                            listOf(backup.uri),
                                        ).intentSender,
                                    ).build(),
                                )
                            } catch (_: Exception) {
                                onDeleteFoundBackup()
                            }
                        } else {
                            onDeleteFoundBackup()
                        }
                    },
                ) {
                    Text(stringResource(R.string.backup_delete))
                }
            },
        )
    }
    if (uiState.backupError) {
        AlertDialog(
            onDismissRequest = onDismissBackupError,
            title = { Text(stringResource(R.string.backup_error_title)) },
            text = { Text(stringResource(R.string.backup_error_message)) },
            confirmButton = {
                TextButton(onClick = onDismissBackupError) {
                    Text(stringResource(R.string.action_ok))
                }
            },
        )
    }

    val pregnancyPhaseIndex = uiState.pregnancyProgress?.phaseIndex
    if (showPregnancyInfo && pregnancyPhaseIndex != null) {
        AlertDialog(
            onDismissRequest = { showPregnancyInfo = false },
            title = { Text(stringResource(pregnancyPhaseTitleRes(pregnancyPhaseIndex))) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PregnancyPhaseDescriptionText(
                        phaseIndex = pregnancyPhaseIndex,
                        endWeeks = uiState.pregnancyPhaseEndWeeks,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPregnancyInfo = false
                        onOpenPregnancyPhases()
                    },
                ) {
                    Text(stringResource(R.string.pregnancy_phases_title))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPregnancyInfo = false }) {
                    Text(stringResource(R.string.action_ok))
                }
            },
        )
    }

    val phase = uiState.currentPhase
    if (showPhaseInfo && phase != null) {
        AlertDialog(
            onDismissRequest = { showPhaseInfo = false },
            title = { Text(stringResource(phase.labelRes())) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PhaseDescriptionText(phase.descriptionRes())
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPhaseInfo = false
                        onOpenCyclePhases()
                    },
                ) {
                    Text(stringResource(R.string.cycle_phases_title))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPhaseInfo = false }) {
                    Text(stringResource(R.string.action_ok))
                }
            },
        )
    }
}
