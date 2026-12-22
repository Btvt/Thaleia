package com.paper.thaleia.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.paper.thaleia.BuildConfig
import com.paper.thaleia.R
import com.paper.thaleia.data.AppLanguage
import com.paper.thaleia.data.AppSkin
import com.paper.thaleia.domain.ImportMode
import com.paper.thaleia.ui.SectionHeader
import com.paper.thaleia.ui.UpdateAvailableDialog
import com.paper.thaleia.ui.openUrl
import com.paper.thaleia.ui.theme.LocalSkin
import com.paper.thaleia.domain.updateDownloadUrl
import java.time.LocalDate

@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenHelp: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) viewModel.exportTo(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.importFrom(uri)
    }
    val exportFileName = remember { "thaleia-backup-${LocalDate.now()}.json" }
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingPermissionAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val allowed = viewModel.onNotificationPermissionResult(granted)
        val pendingAction = pendingPermissionAction
        pendingPermissionAction = null
        if (allowed) pendingAction?.invoke()
    }
    fun runWithNotificationPermission(required: Boolean, action: () -> Unit) {
        if (!required || uiState.notificationsAllowed) {
            action()
            return
        }
        pendingPermissionAction = action
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            pendingPermissionAction = null
            viewModel.onNotificationPermissionResult(false)
        }
    }
    val messageText = uiState.message?.let { message ->
        stringResource(
            when (message) {
                SettingsMessage.EXPORTED -> R.string.settings_exported
                SettingsMessage.IMPORTED -> R.string.settings_imported
                SettingsMessage.DELETED -> R.string.settings_deleted
                SettingsMessage.UPDATE_UP_TO_DATE -> R.string.settings_up_to_date
            },
        )
    }

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    LaunchedEffect(uiState.message, messageText) {
        val message = uiState.message ?: return@LaunchedEffect
        val text = messageText ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.onMessageShown()
    }

    SettingsScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onLanguageSelected = viewModel::setLanguage,
        onSkinSelected = viewModel::setSkin,
        onDailyEnabledChanged = { enabled ->
            runWithNotificationPermission(enabled) { viewModel.setDailyEnabled(enabled) }
        },
        onDailyTimeChanged = viewModel::setDailyTime,
        onShowDetailsChanged = viewModel::setShowDetailsOnLockScreen,
        onAddReminder = viewModel::openAddReminder,
        onEditReminder = viewModel::openEditReminder,
        onUpcomingEnabledChanged = { id, enabled ->
            runWithNotificationPermission(enabled) { viewModel.setUpcomingEnabled(id, enabled) }
        },
        onRequestDeleteReminder = viewModel::requestDeleteReminder,
        onReminderOffsetChanged = viewModel::onReminderOffsetChanged,
        onReminderLabelChanged = viewModel::onReminderLabelChanged,
        onReminderEditorEnabledChanged = viewModel::onReminderEditorEnabledChanged,
        onReminderEditorTimeChanged = viewModel::onReminderEditorTimeChanged,
        onSaveReminder = {
            val enabled = uiState.reminderEditor?.enabled == true
            runWithNotificationPermission(enabled) { viewModel.saveReminder() }
        },
        onDismissReminderEditor = viewModel::dismissReminderEditor,
        onConfirmDeleteReminder = viewModel::confirmDeleteReminder,
        onDismissDeleteReminder = viewModel::dismissDeleteReminder,
        onOpenHelp = onOpenHelp,
        onExport = { exportLauncher.launch(exportFileName) },
        onImport = { importLauncher.launch(arrayOf("*/*")) },
        onConfirmImport = viewModel::confirmImport,
        onDismissImport = viewModel::dismissImport,
        onRequestDelete = viewModel::requestDelete,
        onDismissDeleteDialogs = viewModel::dismissDeleteDialogs,
        onConfirmDeleteFirstStep = viewModel::confirmDeleteFirstStep,
        onDeleteTextChanged = viewModel::onDeleteTextChanged,
        onConfirmDeleteTyped = viewModel::confirmDeleteTyped,
        onDismissError = viewModel::dismissError,
        onSetPauseTrackingChanged = { enabled -> 
            viewModel.setPauseTracking(enabled)
        },
        onCheckForUpdates = viewModel::checkForUpdates,
        onDismissUpdateDialog = viewModel::dismissUpdateDialog,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
      uiState: SettingsUiState,
      snackbarHostState: SnackbarHostState,
      onBack: () -> Unit,
      onLanguageSelected: (AppLanguage) -> Unit,
      onSkinSelected: (AppSkin) -> Unit,
      onDailyEnabledChanged: (Boolean) -> Unit,
      onDailyTimeChanged: (Int, Int) -> Unit,
      onShowDetailsChanged: (Boolean) -> Unit,
      onAddReminder: () -> Unit,
      onEditReminder: (Long) -> Unit,
      onUpcomingEnabledChanged: (Long, Boolean) -> Unit,
      onRequestDeleteReminder: (Long) -> Unit,
      onReminderOffsetChanged: (String) -> Unit,
      onReminderLabelChanged: (String) -> Unit,
      onReminderEditorEnabledChanged: (Boolean) -> Unit,
      onReminderEditorTimeChanged: (Int, Int) -> Unit,
      onSaveReminder: () -> Unit,
      onDismissReminderEditor: () -> Unit,
      onConfirmDeleteReminder: () -> Unit,
      onDismissDeleteReminder: () -> Unit,
      onOpenHelp: () -> Unit,
      onExport: () -> Unit,
      onImport: () -> Unit,
      onConfirmImport: (ImportMode) -> Unit,
      onDismissImport: () -> Unit,
      onRequestDelete: () -> Unit,
      onDismissDeleteDialogs: () -> Unit,
      onConfirmDeleteFirstStep: () -> Unit,
      onDeleteTextChanged: (String) -> Unit,
      onConfirmDeleteTyped: () -> Unit,
      onDismissError: () -> Unit,
      onSetPauseTrackingChanged: (Boolean) -> Unit,
      onCheckForUpdates: () -> Unit,
      onDismissUpdateDialog: () -> Unit,
) {
    var skinMenuExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text(stringResource(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(onClick = onOpenHelp) {
                        Icon(
                            painter = painterResource(LocalSkin.current.icons.help),
                            contentDescription = stringResource(R.string.settings_help_action),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_privacy_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (uiState.isBusy) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = stringResource(R.string.settings_working),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            SectionHeader(title = stringResource(R.string.settings_language_title))
            Column(
                modifier = Modifier.selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AppLanguage.entries.forEach { language ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = uiState.language == language,
                                onClick = { onLanguageSelected(language) },
                                role = Role.RadioButton,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = uiState.language == language,
                            onClick = null,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(language.labelRes()),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }

            SectionHeader(title = stringResource(R.string.settings_skin_title))
            Box {
                OutlinedButton(
                    onClick = { skinMenuExpanded = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(uiState.skin.labelRes()),
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_drop_down),
                        contentDescription = null,
                    )
                }
                DropdownMenu(
                    expanded = skinMenuExpanded,
                    onDismissRequest = { skinMenuExpanded = false },
                ) {
                    AppSkin.entries.forEach { skin ->
                        DropdownMenuItem(
                            text = { Text(stringResource(skin.labelRes())) },
                            onClick = {
                                skinMenuExpanded = false
                                onSkinSelected(skin)
                            },
                        )
                    }
                }
            }

            ReminderSettingsSection(
                uiState = uiState,
                onDailyEnabledChanged = onDailyEnabledChanged,
                onDailyTimeChanged = onDailyTimeChanged,
                onShowDetailsChanged = onShowDetailsChanged,
                onAddReminder = onAddReminder,
                onEditReminder = onEditReminder,
                onUpcomingEnabledChanged = onUpcomingEnabledChanged,
                onRequestDeleteReminder = onRequestDeleteReminder,
                onReminderOffsetChanged = onReminderOffsetChanged,
                onReminderLabelChanged = onReminderLabelChanged,
                onReminderEditorEnabledChanged = onReminderEditorEnabledChanged,
                onReminderEditorTimeChanged = onReminderEditorTimeChanged,
                onSaveReminder = onSaveReminder,
                onDismissReminderEditor = onDismissReminderEditor,
                onConfirmDeleteReminder = onConfirmDeleteReminder,
                onDismissDeleteReminder = onDismissDeleteReminder,
                onPauseTrackingChanged = { enabled ->
                    onSetPauseTrackingChanged(enabled)
                },
            )

            SectionHeader(title = stringResource(R.string.settings_data_title))

            Button(
                onClick = onExport,
                enabled = !uiState.isBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.settings_export_action))
            }
            Text(
                text = stringResource(R.string.settings_export_unencrypted_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedButton(
                onClick = onImport,
                enabled = !uiState.isBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.settings_import_action))
            }
            Text(
                text = stringResource(R.string.settings_import_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedButton(
                onClick = onRequestDelete,
                enabled = !uiState.isBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.settings_delete_action),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Text(
                text = stringResource(R.string.settings_delete_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SectionHeader(title = stringResource(R.string.settings_updates_title))
            Text(
                text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onCheckForUpdates,
                enabled = !uiState.isCheckingForUpdates,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    stringResource(
                        if (uiState.isCheckingForUpdates) {
                            R.string.settings_checking_updates
                        } else {
                            R.string.settings_check_updates_action
                        },
                    ),
                )
            }
        }
    }

    uiState.pendingImport?.let { pendingImport ->
        AlertDialog(
            onDismissRequest = onDismissImport,
            title = { Text(stringResource(R.string.settings_import_dialog_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.settings_import_dialog_message,
                        pendingImport.periodCount,
                        pendingImport.dayLogCount,
                    ),
                )
            },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(onClick = { onConfirmImport(ImportMode.REPLACE) }) {
                        Text(
                            text = stringResource(R.string.settings_import_replace),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    TextButton(onClick = { onConfirmImport(ImportMode.MERGE) }) {
                        Text(stringResource(R.string.settings_import_merge))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissImport) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (uiState.showDeleteFirstDialog) {
        AlertDialog(
            onDismissRequest = onDismissDeleteDialogs,
            title = { Text(stringResource(R.string.settings_delete_first_title)) },
            text = { Text(stringResource(R.string.settings_delete_first_message)) },
            confirmButton = {
                TextButton(onClick = onConfirmDeleteFirstStep) {
                    Text(
                        text = stringResource(R.string.settings_delete_continue),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteDialogs) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (uiState.showDeleteTypedDialog) {
        AlertDialog(
            onDismissRequest = onDismissDeleteDialogs,
            title = { Text(stringResource(R.string.settings_delete_typed_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.settings_delete_typed_message))
                    OutlinedTextField(
                        value = uiState.deleteTypedText,
                        onValueChange = onDeleteTextChanged,
                        label = { Text(stringResource(R.string.settings_delete_typed_label)) },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmDeleteTyped,
                    enabled = uiState.deleteTypedText == SettingsViewModel.DELETE_CONFIRMATION_WORD,
                ) {
                    Text(
                        text = stringResource(R.string.settings_delete_typed_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteDialogs) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    uiState.availableUpdate?.let { release ->
        UpdateAvailableDialog(
            release = release,
            onDismiss = onDismissUpdateDialog,
            onUpdate = {
                openUrl(context, updateDownloadUrl(release))
                onDismissUpdateDialog()
            },
        )
    }

    uiState.error?.let { error ->
        AlertDialog(
            onDismissRequest = onDismissError,
            title = { Text(stringResource(error.titleRes())) },
            text = { Text(stringResource(error.messageRes())) },
            confirmButton = {
                TextButton(onClick = onDismissError) {
                    Text(stringResource(R.string.action_ok))
                }
            },
        )
    }
}

@StringRes
private fun AppLanguage.labelRes(): Int = when (this) {
    AppLanguage.SYSTEM -> R.string.settings_language_system
    AppLanguage.ENGLISH -> R.string.settings_language_english
    AppLanguage.FRENCH -> R.string.settings_language_french
}

@StringRes
private fun AppSkin.labelRes(): Int = when (this) {
    AppSkin.DEFAULT -> R.string.settings_skin_default
    AppSkin.WARM -> R.string.settings_skin_warm
    AppSkin.HIGH_CONTRAST -> R.string.settings_skin_high_contrast
}

@StringRes
private fun SettingsError.titleRes(): Int = when (this) {
    SettingsError.EXPORT_FAILED -> R.string.settings_export_failed_title
    SettingsError.IMPORT_READ_FAILED -> R.string.settings_import_read_failed_title
    SettingsError.IMPORT_INVALID_FILE -> R.string.settings_import_invalid_title
    SettingsError.IMPORT_UNSUPPORTED_VERSION -> R.string.settings_import_unsupported_title
    SettingsError.IMPORT_FAILED -> R.string.settings_import_failed_title
    SettingsError.DELETE_FAILED -> R.string.settings_delete_failed_title
    SettingsError.REMINDER_SAVE_FAILED -> R.string.settings_reminder_save_failed_title
    SettingsError.UPDATE_CHECK_FAILED -> R.string.settings_update_check_failed_title
}

@StringRes
private fun SettingsError.messageRes(): Int = when (this) {
    SettingsError.EXPORT_FAILED -> R.string.settings_export_failed_message
    SettingsError.IMPORT_READ_FAILED -> R.string.settings_import_read_failed_message
    SettingsError.IMPORT_INVALID_FILE -> R.string.settings_import_invalid_message
    SettingsError.IMPORT_UNSUPPORTED_VERSION -> R.string.settings_import_unsupported_message
    SettingsError.IMPORT_FAILED -> R.string.settings_import_failed_message
    SettingsError.DELETE_FAILED -> R.string.settings_delete_failed_message
    SettingsError.REMINDER_SAVE_FAILED -> R.string.settings_reminder_save_failed_message
    SettingsError.UPDATE_CHECK_FAILED -> R.string.settings_update_check_failed_message
}
