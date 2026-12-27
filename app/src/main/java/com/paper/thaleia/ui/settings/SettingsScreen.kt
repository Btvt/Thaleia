package com.paper.thaleia.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.paper.thaleia.BuildConfig
import com.paper.thaleia.R
import com.paper.thaleia.data.AppLanguage
import com.paper.thaleia.data.AppSkin
import com.paper.thaleia.data.AppTextSize
import com.paper.thaleia.data.AppThemeMode
import com.paper.thaleia.data.AutoBackupFrequency
import com.paper.thaleia.data.openNotificationSettings
import com.paper.thaleia.domain.ImportMode
import com.paper.thaleia.domain.LogCategory
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.domain.MAX_CUSTOM_CYCLE_LENGTH_DAYS
import com.paper.thaleia.domain.MAX_CUSTOM_NAME_LENGTH
import com.paper.thaleia.domain.MAX_CUSTOM_PERIOD_DURATION_DAYS
import com.paper.thaleia.domain.MAX_CUSTOM_PHASE_DAYS
import com.paper.thaleia.domain.NO_CUSTOM_LABEL_CATEGORIES
import com.paper.thaleia.domain.MIN_CUSTOM_CYCLE_LENGTH_DAYS
import com.paper.thaleia.domain.MIN_CUSTOM_PERIOD_DURATION_DAYS
import com.paper.thaleia.domain.MIN_CUSTOM_PHASE_DAYS
import com.paper.thaleia.ui.SectionHeader
import com.paper.thaleia.ui.UpdateAvailableDialog
import com.paper.thaleia.ui.combinedCategoryOrderKeys
import com.paper.thaleia.ui.core.SkinActionButton
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinChip
import com.paper.thaleia.ui.core.SkinOutlinedButton
import com.paper.thaleia.ui.core.SkinPageScaffold
import com.paper.thaleia.ui.core.SkinPrimaryButton
import com.paper.thaleia.ui.profile.ProfileDraft
import com.paper.thaleia.ui.profile.ProfileSetupDialog
import com.paper.thaleia.domain.randomAvatarSeed
import com.paper.thaleia.domain.sanitizeFileName
import com.paper.thaleia.ui.core.SkinSectionTitle
import com.paper.thaleia.ui.formatDateTimeForDisplay
import com.paper.thaleia.ui.labelRes
import com.paper.thaleia.ui.openUrl
import com.paper.thaleia.ui.theme.LocalSkin
import com.paper.thaleia.ui.theme.SkinManager
import com.paper.thaleia.domain.updateDownloadUrl
import java.time.LocalDate

@Composable
private fun SettingsTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            )
            .border(
                width = 1.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                shape = shape,
            )
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Tab,
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.SemiBold else androidx.compose.ui.text.font.FontWeight.Normal,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    onOpenHelp: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenPatchNotes: () -> Unit,
    onOpenPregnancy: () -> Unit = {},
    onOpenJournal: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenPartnerSharing: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    var pendingExportPassphrase by remember { mutableStateOf("") }
    var pendingExportFormat by remember { mutableStateOf(ExportFormat.JSON) }
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        if (uri != null) viewModel.exportTo(uri, pendingExportPassphrase, pendingExportFormat)
        pendingExportPassphrase = ""
    }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.importFrom(uri)
    }
    val exportFileNameBase = remember(uiState.activeProfileName) {
        "thaleia-backup-${sanitizeFileName(uiState.activeProfileName)}-${LocalDate.now()}"
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    DisposableEffect(lifecycle, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refresh()
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val messageText = uiState.message?.let { message ->
        stringResource(
            when (message) {
                SettingsMessage.EXPORTED -> R.string.settings_exported
                SettingsMessage.IMPORTED -> R.string.settings_imported
                SettingsMessage.DELETED -> R.string.settings_deleted
                SettingsMessage.UPDATE_UP_TO_DATE -> R.string.settings_up_to_date
                SettingsMessage.SAMPLE_LOADED -> R.string.settings_sample_loaded
                SettingsMessage.ORIGINAL_RESTORED -> R.string.settings_original_restored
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
        onOpenAppearance = onOpenAppearance,
        onLanguageSelected = viewModel::setLanguage,
        onSkinSelected = viewModel::setSkin,
        onThemeModeSelected = viewModel::setThemeMode,
        onTextSizeSelected = viewModel::setTextSize,
        onAutoBackupFrequencySelected = viewModel::setAutoBackupFrequency,
        onRestoreAutoBackup = viewModel::restoreLatestAutoBackup,
        onCategoryKeyOrderChanged = viewModel::setCategoryKeyOrder,
        onCategoryEnabledChanged = viewModel::setCategoryEnabled,
        onCustomCategoryAdded = viewModel::addCustomCategory,
        onCustomCategoryRemoved = viewModel::removeCustomCategory,
        onCustomCategoryEnabledChanged = viewModel::setCustomCategoryEnabled,
        onCustomLabelAdded = viewModel::addCustomLabel,
        onCustomLabelRemoved = viewModel::removeCustomLabel,
        onLabelOrderChanged = viewModel::setLabelOrder,
        onBuiltInLabelEnabledChanged = viewModel::setBuiltInLabelEnabled,
        onOpenHelp = onOpenHelp,
        onOpenPatchNotes = onOpenPatchNotes,
        onOpenPregnancy = onOpenPregnancy,
        onOpenJournal = onOpenJournal,
        onOpenPrivacy = onOpenPrivacy,
        onOpenPartnerSharing = onOpenPartnerSharing,
        onOpenHistory = onOpenHistory,
        onOpenProfile = onOpenProfile,
        onExport = { passphrase, format ->
            pendingExportPassphrase = passphrase
            pendingExportFormat = format
            val extension = when {
                format == ExportFormat.PDF -> "pdf"
                passphrase.isEmpty() -> format.extension
                else -> "thaleia"
            }
            exportLauncher.launch("$exportFileNameBase.$extension")
        },
        onImport = { importLauncher.launch(arrayOf("*/*")) },
        onSubmitImportPassphrase = viewModel::submitImportPassphrase,
        onDismissImportPassphrase = viewModel::dismissImportPassphrase,
        onConfirmImport = viewModel::confirmImport,
        onDismissImport = viewModel::dismissImport,
        onStartImportIntoNewProfile = viewModel::startImportIntoNewProfile,
        onDismissNewProfilePrompt = viewModel::dismissNewProfilePrompt,
        onConfirmImportIntoNewProfile = viewModel::confirmImportIntoNewProfile,
        onRequestDelete = viewModel::requestDelete,
        onDismissDeleteDialogs = viewModel::dismissDeleteDialogs,
        onConfirmDeleteFirstStep = viewModel::confirmDeleteFirstStep,
        onDeleteTextChanged = viewModel::onDeleteTextChanged,
        onConfirmDeleteTyped = viewModel::confirmDeleteTyped,
        onDismissError = viewModel::dismissError,
        onUpdateChecksEnabledChanged = viewModel::setUpdateChecksEnabled,
        onCheckForUpdates = viewModel::checkForUpdates,
        onDismissUpdateDialog = viewModel::dismissUpdateDialog,
        onCycleLengthDaysChanged = viewModel::setCycleLengthDays,
        onPeriodDurationDaysChanged = viewModel::setPeriodDurationDays,
        onFollicularPhaseDaysChanged = viewModel::setFollicularPhaseDays,
        onOvulatoryPhaseDaysChanged = viewModel::setOvulatoryPhaseDays,
        onLutealPhaseDaysChanged = viewModel::setLutealPhaseDays,
        onShowCycleDayNumbersChanged = viewModel::setShowCycleDayNumbers,
        onShowFertileWindowChanged = viewModel::setShowFertileWindow,
        onShowPredictionsChanged = viewModel::setShowPredictions,
        onPauseTrackingChanged = viewModel::setPauseTracking,
        onOpenNotificationSettings = { openNotificationSettings(context) },
        onLoadSampleData = viewModel::loadSampleData,
        onRestoreOriginalData = viewModel::restoreOriginalData,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
      uiState: SettingsUiState,
      snackbarHostState: SnackbarHostState,
      onOpenAppearance: () -> Unit = {},
      onLanguageSelected: (AppLanguage) -> Unit,
      onSkinSelected: (AppSkin) -> Unit,
      onThemeModeSelected: (AppThemeMode) -> Unit = {},
      onTextSizeSelected: (AppTextSize) -> Unit = {},
      onAutoBackupFrequencySelected: (AutoBackupFrequency) -> Unit = {},
      onRestoreAutoBackup: () -> Unit = {},
      onCategoryKeyOrderChanged: (List<String>) -> Unit = {},
      onCategoryEnabledChanged: (LogCategory, Boolean) -> Unit = { _, _ -> },
      onCustomCategoryAdded: (String) -> Unit = {},
      onCustomCategoryRemoved: (String) -> Unit = {},
      onCustomCategoryEnabledChanged: (String, Boolean) -> Unit = { _, _ -> },
      onCustomLabelAdded: (String, String) -> Unit = { _, _ -> },
      onCustomLabelRemoved: (String) -> Unit = {},
      onLabelOrderChanged: (String, List<String>) -> Unit = { _, _ -> },
      onBuiltInLabelEnabledChanged: (LogLabel, Boolean) -> Unit = { _, _ -> },
      onOpenHelp: () -> Unit,
      onOpenPatchNotes: () -> Unit = {},
      onOpenPregnancy: () -> Unit = {},
      onOpenJournal: () -> Unit = {},
      onOpenPrivacy: () -> Unit = {},
      onOpenPartnerSharing: () -> Unit = {},
      onOpenHistory: () -> Unit = {},
      onOpenProfile: () -> Unit = {},
      onExport: (String, ExportFormat) -> Unit,
      onImport: () -> Unit,
      onSubmitImportPassphrase: (String) -> Unit = {},
      onDismissImportPassphrase: () -> Unit = {},
      onConfirmImport: (ImportMode) -> Unit,
      onDismissImport: () -> Unit,
      onStartImportIntoNewProfile: () -> Unit = {},
      onDismissNewProfilePrompt: () -> Unit = {},
      onConfirmImportIntoNewProfile: (ProfileDraft) -> Unit = {},
      onRequestDelete: () -> Unit,
      onDismissDeleteDialogs: () -> Unit,
      onConfirmDeleteFirstStep: () -> Unit,
      onDeleteTextChanged: (String) -> Unit,
      onConfirmDeleteTyped: () -> Unit,
      onDismissError: () -> Unit,
      onUpdateChecksEnabledChanged: (Boolean) -> Unit,
      onCheckForUpdates: () -> Unit,
      onDismissUpdateDialog: () -> Unit,
      onCycleLengthDaysChanged: (Int?) -> Unit,
      onPeriodDurationDaysChanged: (Int?) -> Unit,
      onFollicularPhaseDaysChanged: (Int?) -> Unit,
      onOvulatoryPhaseDaysChanged: (Int?) -> Unit,
      onLutealPhaseDaysChanged: (Int?) -> Unit,
      onShowCycleDayNumbersChanged: (Boolean) -> Unit,
      onShowFertileWindowChanged: (Boolean) -> Unit = {},
      onShowPredictionsChanged: (Boolean) -> Unit = {},
      onPauseTrackingChanged: (Boolean) -> Unit = {},
      onOpenNotificationSettings: () -> Unit,
      onLoadSampleData: () -> Unit,
      onRestoreOriginalData: () -> Unit,
) {
    val context = LocalContext.current
    var showExportChoiceDialog by remember { mutableStateOf(false) }
    var showExportEncryptionDialog by remember { mutableStateOf(false) }
    var pendingExportFormat by remember { mutableStateOf(ExportFormat.JSON) }
    var showExportPassphraseDialog by remember { mutableStateOf(false) }
    var exportPassphrase by remember { mutableStateOf("") }
    var exportPassphraseConfirm by remember { mutableStateOf("") }
    var importPassphrase by remember { mutableStateOf("") }
    var selectedSettingsTab by rememberSaveable { mutableStateOf(SettingsTab.CUSTOMISATION) }
    var expandedCategoryKey by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var addLabelCategoryKey by remember { mutableStateOf<String?>(null) }
    var newLabelName by remember { mutableStateOf("") }
    var categoryToRemoveId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState.showImportPassphraseDialog) {
        if (!uiState.showImportPassphraseDialog) {
            importPassphrase = ""
        }
    }

    SkinPageScaffold(
        title = stringResource(R.string.settings_title),
        kicker = stringResource(R.string.app_name),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        actions = {
            SkinActionButton(
                onClick = onOpenHelp,
                contentDescription = stringResource(R.string.settings_help_action),
                iconRes = LocalSkin.current.icons.help,
            )
        },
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SettingsTabPill(
                    label = stringResource(R.string.settings_tab_customisation),
                    selected = selectedSettingsTab == SettingsTab.CUSTOMISATION,
                    onClick = { selectedSettingsTab = SettingsTab.CUSTOMISATION },
                    modifier = Modifier.weight(1f),
                )
                SettingsTabPill(
                    label = stringResource(R.string.settings_tab_system),
                    selected = selectedSettingsTab == SettingsTab.SYSTEM,
                    onClick = { selectedSettingsTab = SettingsTab.SYSTEM },
                    modifier = Modifier.weight(1f),
                )
            }

            if (selectedSettingsTab == SettingsTab.CUSTOMISATION) {
            SkinCard(modifier = Modifier.fillMaxWidth()) {
                SkinSectionTitle(title = stringResource(R.string.settings_language_title))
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
            }

            SkinCard(modifier = Modifier.fillMaxWidth()) {
                SkinSectionTitle(title = stringResource(R.string.settings_appearance_title))
                Text(
                    text = stringResource(R.string.settings_appearance_help),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        R.string.settings_appearance_current,
                        stringResource(SkinManager.info(uiState.skin).nameRes),
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                SkinPrimaryButton(
                    onClick = onOpenAppearance,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        painter = painterResource(LocalSkin.current.icons.appearance),
                        contentDescription = null,
                        modifier = Modifier.width(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.appearance_title),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.settings_theme_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    text = stringResource(R.string.settings_theme_help),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(
                    modifier = Modifier.selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(
                                    selected = uiState.themeMode == mode,
                                    onClick = { onThemeModeSelected(mode) },
                                    role = Role.RadioButton,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = uiState.themeMode == mode,
                                onClick = null,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(mode.labelRes()),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.settings_text_size_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    text = stringResource(R.string.settings_text_size_help),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(
                    modifier = Modifier.selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AppTextSize.entries.forEach { size ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(
                                    selected = uiState.textSize == size,
                                    onClick = { onTextSizeSelected(size) },
                                    role = Role.RadioButton,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = uiState.textSize == size,
                                onClick = null,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(size.labelRes()),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            }

            SkinCard(modifier = Modifier.fillMaxWidth()) {
            SkinSectionTitle(title = stringResource(R.string.settings_category_order_title))
            Text(
                text = stringResource(R.string.settings_category_order_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val moveUpLabel = stringResource(R.string.settings_category_move_up)
            val moveDownLabel = stringResource(R.string.settings_category_move_down)
            val catalog = uiState.customCatalog
            val categoryKeys = combinedCategoryOrderKeys(uiState.categoryOrder, catalog)
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            categoryKeys.forEachIndexed { index, categoryKey ->
                val builtInCategory = LogCategory.fromKey(categoryKey)
                val customCategory = if (builtInCategory == null) catalog.category(categoryKey) else null
                if (builtInCategory == null && customCategory == null) return@forEachIndexed
                val categoryName = if (builtInCategory != null) {
                    stringResource(builtInCategory.labelRes())
                } else {
                    customCategory!!.name
                }
                val isShown = if (builtInCategory != null) {
                    builtInCategory !in uiState.hiddenCategories
                } else {
                    !catalog.isCategoryHidden(customCategory!!.id)
                }
                val toggleLabel = stringResource(R.string.settings_category_toggle, categoryName)
                val labelsExpanded = expandedCategoryKey == categoryKey
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 36.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = categoryName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isShown) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            Text(
                                text = stringResource(
                                    if (isShown) R.string.settings_category_shown else R.string.settings_category_hidden,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (customCategory != null) {
                            val removeLabel = stringResource(
                                R.string.settings_category_remove_category,
                                customCategory.name,
                            )
                            IconButton(
                                onClick = { categoryToRemoveId = customCategory.id },
                                modifier = Modifier
                                    .size(32.dp)
                                    .semantics { contentDescription = removeLabel },
                            ) {
                                Text(
                                    "×",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        androidx.compose.material3.Switch(
                            checked = isShown,
                            onCheckedChange = { enabled ->
                                if (builtInCategory != null) {
                                    onCategoryEnabledChanged(builtInCategory, enabled)
                                } else if (customCategory != null) {
                                    onCustomCategoryEnabledChanged(customCategory.id, enabled)
                                }
                            },
                            modifier = Modifier.semantics { contentDescription = toggleLabel },
                        )
                        IconButton(
                            onClick = {
                                onCategoryKeyOrderChanged(moveId(categoryKeys, index, index - 1))
                            },
                            enabled = index > 0,
                            modifier = Modifier
                                .size(32.dp)
                                .semantics { contentDescription = moveUpLabel },
                        ) {
                            Text("↑", style = MaterialTheme.typography.bodyLarge)
                        }
                        IconButton(
                            onClick = {
                                onCategoryKeyOrderChanged(moveId(categoryKeys, index, index + 1))
                            },
                            enabled = index < categoryKeys.lastIndex,
                            modifier = Modifier
                                .size(32.dp)
                                .semantics { contentDescription = moveDownLabel },
                        ) {
                            Text("↓", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    if (builtInCategory == null || builtInCategory !in NO_CUSTOM_LABEL_CATEGORIES) {
                        TextButton(
                            onClick = {
                                expandedCategoryKey = if (labelsExpanded) null else categoryKey
                            },
                            modifier = Modifier.heightIn(min = 28.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.settings_category_labels_title),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        if (labelsExpanded) {
                            ReorderableLabelFlow(
                                categoryKey = categoryKey,
                                items = catalog.orderedLabelItems(categoryKey),
                                catalog = catalog,
                                onBuiltInLabelEnabledChanged = onBuiltInLabelEnabledChanged,
                                onCustomLabelRemoved = onCustomLabelRemoved,
                                onOrderChanged = { ids -> onLabelOrderChanged(categoryKey, ids) },
                            )
                            SkinOutlinedButton(
                                onClick = {
                                    addLabelCategoryKey = categoryKey
                                    newLabelName = ""
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                            ) {
                                Text(stringResource(R.string.settings_category_add_label))
                            }
                        }
                    }
                }
            }
            }
            OutlinedButton(
                onClick = {
                    newCategoryName = ""
                    showAddCategoryDialog = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp, max = 44.dp),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_category_add_category),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            }

            SkinCard(modifier = Modifier.fillMaxWidth()) {
            SkinSectionTitle(title = stringResource(R.string.settings_cycle_duration_title))
            Text(
                text = stringResource(R.string.settings_cycle_duration_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DurationDropdown(
                title = stringResource(R.string.settings_cycle_length_title),
                value = uiState.cycleDurationSettings.cycleLengthDays,
                range = MIN_CUSTOM_CYCLE_LENGTH_DAYS..MAX_CUSTOM_CYCLE_LENGTH_DAYS,
                onSelected = onCycleLengthDaysChanged,
            )
            DurationDropdown(
                title = stringResource(R.string.settings_period_duration_title),
                value = uiState.cycleDurationSettings.periodDurationDays,
                range = MIN_CUSTOM_PERIOD_DURATION_DAYS..MAX_CUSTOM_PERIOD_DURATION_DAYS,
                onSelected = onPeriodDurationDaysChanged,
            )
            DurationDropdown(
                title = stringResource(R.string.settings_follicular_phase_title),
                value = uiState.cycleDurationSettings.follicularPhaseDays,
                range = MIN_CUSTOM_PHASE_DAYS..MAX_CUSTOM_PHASE_DAYS,
                onSelected = onFollicularPhaseDaysChanged,
            )
            DurationDropdown(
                title = stringResource(R.string.settings_ovulatory_phase_title),
                value = uiState.cycleDurationSettings.ovulatoryPhaseDays,
                range = MIN_CUSTOM_PHASE_DAYS..MAX_CUSTOM_PHASE_DAYS,
                onSelected = onOvulatoryPhaseDaysChanged,
            )
            DurationDropdown(
                title = stringResource(R.string.settings_luteal_phase_title),
                value = uiState.cycleDurationSettings.lutealPhaseDays,
                range = MIN_CUSTOM_PHASE_DAYS..MAX_CUSTOM_PHASE_DAYS,
                onSelected = onLutealPhaseDaysChanged,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_show_cycle_day_numbers_title),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = stringResource(R.string.settings_show_cycle_day_numbers_help),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                androidx.compose.material3.Switch(
                    checked = uiState.showCycleDayNumbers,
                    onCheckedChange = onShowCycleDayNumbersChanged,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_show_fertile_window_title),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = stringResource(R.string.settings_show_fertile_window_help),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                androidx.compose.material3.Switch(
                    checked = uiState.showFertileWindow,
                    onCheckedChange = onShowFertileWindowChanged,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_show_predictions_title),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = stringResource(R.string.settings_show_predictions_help),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                androidx.compose.material3.Switch(
                    checked = uiState.showPredictions,
                    onCheckedChange = onShowPredictionsChanged,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_no_menses_title),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = stringResource(R.string.settings_no_menses_help),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                androidx.compose.material3.Switch(
                    checked = uiState.pauseTracking,
                    onCheckedChange = onPauseTrackingChanged,
                )
            }
            }

            SkinCard(modifier = Modifier.fillMaxWidth()) {
                SkinSectionTitle(title = stringResource(R.string.settings_pregnancy_title))
                Text(
                    text = stringResource(R.string.settings_pregnancy_help),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SkinOutlinedButton(
                    onClick = onOpenPregnancy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.settings_pregnancy_open))
                }
                SkinOutlinedButton(
                    onClick = onOpenJournal,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.journal_open))
                }
                SkinOutlinedButton(
                    onClick = onOpenHistory,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.reproductive_history_open))
                }
            }

            } else {
            SkinCard(modifier = Modifier.fillMaxWidth()) {
                SkinSectionTitle(title = stringResource(R.string.settings_privacy_title))
                Text(
                    text = stringResource(R.string.settings_privacy_help),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SkinOutlinedButton(
                    onClick = onOpenPrivacy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.settings_privacy_open))
                }
            }

            SkinCard(modifier = Modifier.fillMaxWidth()) {
                SkinSectionTitle(title = stringResource(R.string.settings_profile_title))
                Text(
                    text = stringResource(R.string.settings_profile_help),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SkinOutlinedButton(
                    onClick = onOpenProfile,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.settings_profile_open))
                }
            }

            SkinCard(modifier = Modifier.fillMaxWidth()) {
                SkinSectionTitle(title = stringResource(R.string.settings_partner_sharing_title))
                Text(
                    text = stringResource(R.string.settings_partner_sharing_help),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SkinOutlinedButton(
                    onClick = onOpenPartnerSharing,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.settings_partner_sharing_open))
                }
            }

            SkinCard(modifier = Modifier.fillMaxWidth()) {
            SkinSectionTitle(title = stringResource(R.string.settings_data_title))

            Text(
                text = stringResource(R.string.settings_backup_frequency_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.settings_backup_frequency_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            var backupFrequencyExpanded by remember { mutableStateOf(false) }
            Box {
                SkinOutlinedButton(
                    onClick = { backupFrequencyExpanded = true },
                    enabled = !uiState.isBusy,
                ) {
                    Text(stringResource(uiState.autoBackupFrequency.labelRes()))
                }
                DropdownMenu(
                    expanded = backupFrequencyExpanded,
                    onDismissRequest = { backupFrequencyExpanded = false },
                ) {
                    AutoBackupFrequency.entries.forEach { frequency ->
                        DropdownMenuItem(
                            text = { Text(stringResource(frequency.labelRes())) },
                            onClick = {
                                backupFrequencyExpanded = false
                                onAutoBackupFrequencySelected(frequency)
                            },
                        )
                    }
                }
            }
            SkinOutlinedButton(
                onClick = onRestoreAutoBackup,
                enabled = uiState.hasAutoBackup && !uiState.isBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.settings_backup_restore_action))
            }
            val autoBackupSavedAt = uiState.autoBackupSavedAt
            Text(
                text = when {
                    uiState.hasAutoBackup && autoBackupSavedAt != null -> stringResource(
                        R.string.settings_backup_last_saved,
                        autoBackupSavedAt.formatDateTimeForDisplay(),
                    )
                    uiState.hasAutoBackup -> stringResource(R.string.settings_backup_restore_help)
                    else -> stringResource(R.string.settings_backup_restore_none)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SkinPrimaryButton(
                onClick = {
                    exportPassphrase = ""
                    exportPassphraseConfirm = ""
                    showExportChoiceDialog = true
                },
                enabled = !uiState.isBusy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.settings_export_action))
            }
            Text(
                text = stringResource(R.string.settings_export_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SkinOutlinedButton(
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

            SkinOutlinedButton(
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
            }

            if (BuildConfig.DEBUG) {
                SkinCard(modifier = Modifier.fillMaxWidth()) {
                SkinSectionTitle(title = stringResource(R.string.settings_debug_title))
                val sampleActive = uiState.debugSampleActive
                SkinOutlinedButton(
                    onClick = if (sampleActive) onRestoreOriginalData else onLoadSampleData,
                    enabled = !uiState.isBusy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        stringResource(
                            if (sampleActive) {
                                R.string.settings_debug_restore_action
                            } else {
                                R.string.settings_debug_sample_action
                            },
                        ),
                    )
                }
                Text(
                    text = stringResource(
                        if (sampleActive) {
                            R.string.settings_debug_restore_help
                        } else {
                            R.string.settings_debug_sample_help
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                }
            }

            SkinCard(modifier = Modifier.fillMaxWidth()) {
            SkinSectionTitle(title = stringResource(R.string.settings_authorizations_title))
            if (BuildConfig.UPDATE_CHECK_ENABLED) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_update_checks_title),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = stringResource(R.string.settings_update_checks_help),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                androidx.compose.material3.Switch(
                    checked = uiState.updateChecksEnabled,
                    onCheckedChange = onUpdateChecksEnabledChanged,
                )
            }
            }
            Text(
                text = stringResource(R.string.settings_notifications_authorization_title),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(
                    if (uiState.notificationsAllowed) {
                        R.string.settings_notifications_authorization_allowed
                    } else {
                        R.string.settings_notifications_authorization_blocked
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = if (uiState.notificationsAllowed) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
            SkinOutlinedButton(
                onClick = onOpenNotificationSettings,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.notifications_open_settings_action))
            }
            }

            SkinCard(modifier = Modifier.fillMaxWidth()) {
            SkinSectionTitle(title = stringResource(R.string.settings_updates_title))
            Text(
                text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (BuildConfig.UPDATE_CHECK_ENABLED) {
            SkinOutlinedButton(
                onClick = onCheckForUpdates,
                enabled = !uiState.isCheckingForUpdates && uiState.updateChecksEnabled,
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
            SkinOutlinedButton(
                onClick = onOpenPatchNotes,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.patch_notes_open_action))
            }
            }
            }
        }
    }

    if (showAddCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text(stringResource(R.string.settings_category_add_category_title)) },
            text = {
                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it.take(MAX_CUSTOM_NAME_LENGTH) },
                    label = { Text(stringResource(R.string.settings_category_add_category_label)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCustomCategoryAdded(newCategoryName)
                        showAddCategoryDialog = false
                    },
                    enabled = newCategoryName.isNotBlank(),
                ) {
                    Text(stringResource(R.string.day_edit_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    addLabelCategoryKey?.let { categoryKey ->
        AlertDialog(
            onDismissRequest = { addLabelCategoryKey = null },
            title = { Text(stringResource(R.string.settings_category_add_label_title)) },
            text = {
                OutlinedTextField(
                    value = newLabelName,
                    onValueChange = { newLabelName = it.take(MAX_CUSTOM_NAME_LENGTH) },
                    label = { Text(stringResource(R.string.settings_category_add_label_label)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCustomLabelAdded(categoryKey, newLabelName)
                        addLabelCategoryKey = null
                    },
                    enabled = newLabelName.isNotBlank(),
                ) {
                    Text(stringResource(R.string.day_edit_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { addLabelCategoryKey = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    categoryToRemoveId?.let { categoryId ->
        AlertDialog(
            onDismissRequest = { categoryToRemoveId = null },
            title = { Text(stringResource(R.string.settings_category_remove_confirm_title)) },
            text = { Text(stringResource(R.string.settings_category_remove_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCustomCategoryRemoved(categoryId)
                        categoryToRemoveId = null
                    },
                ) {
                    Text(
                        text = stringResource(R.string.settings_category_remove),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryToRemoveId = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showExportChoiceDialog) {
        AlertDialog(
            onDismissRequest = { showExportChoiceDialog = false },
            title = { Text(stringResource(R.string.settings_export_format_title)) },
            text = { Text(stringResource(R.string.settings_export_format_message)) },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(
                        onClick = {
                            pendingExportFormat = ExportFormat.JSON
                            showExportChoiceDialog = false
                            showExportEncryptionDialog = true
                        },
                        enabled = !uiState.isBusy,
                    ) {
                        Text(stringResource(R.string.settings_export_format_json))
                    }
                    TextButton(
                        onClick = {
                            pendingExportFormat = ExportFormat.CSV
                            showExportChoiceDialog = false
                            showExportEncryptionDialog = true
                        },
                        enabled = !uiState.isBusy,
                    ) {
                        Text(stringResource(R.string.settings_export_format_csv))
                    }
                    TextButton(
                        onClick = {
                            showExportChoiceDialog = false
                            onExport("", ExportFormat.PDF)
                        },
                        enabled = !uiState.isBusy,
                    ) {
                        Text(stringResource(R.string.settings_export_format_pdf))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportChoiceDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showExportEncryptionDialog) {
        AlertDialog(
            onDismissRequest = { showExportEncryptionDialog = false },
            title = { Text(stringResource(R.string.settings_export_choice_title)) },
            text = { Text(stringResource(R.string.settings_export_choice_message)) },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(
                        onClick = {
                            showExportEncryptionDialog = false
                            exportPassphrase = ""
                            exportPassphraseConfirm = ""
                            showExportPassphraseDialog = true
                        },
                        enabled = !uiState.isBusy,
                    ) {
                        Text(stringResource(R.string.settings_export_choice_encrypted))
                    }
                    TextButton(
                        onClick = {
                            showExportEncryptionDialog = false
                            onExport("", pendingExportFormat)
                        },
                        enabled = !uiState.isBusy,
                    ) {
                        Text(stringResource(R.string.settings_export_choice_unencrypted))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportEncryptionDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showExportPassphraseDialog) {
        val tooShort = exportPassphrase.length < SettingsViewModel.MIN_EXPORT_PASSPHRASE_LENGTH
        val mismatch = exportPassphraseConfirm.isNotEmpty() && exportPassphrase != exportPassphraseConfirm
        val valid = !tooShort && exportPassphrase == exportPassphraseConfirm
        AlertDialog(
            onDismissRequest = { showExportPassphraseDialog = false },
            title = { Text(stringResource(R.string.settings_export_passphrase_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.settings_export_passphrase_message))
                    OutlinedTextField(
                        value = exportPassphrase,
                        onValueChange = { exportPassphrase = it },
                        label = { Text(stringResource(R.string.settings_passphrase_label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        isError = exportPassphrase.isNotEmpty() && tooShort,
                    )
                    OutlinedTextField(
                        value = exportPassphraseConfirm,
                        onValueChange = { exportPassphraseConfirm = it },
                        label = { Text(stringResource(R.string.settings_passphrase_confirm_label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        isError = mismatch,
                    )
                    if (exportPassphrase.isNotEmpty() && tooShort) {
                        Text(
                            text = stringResource(
                                R.string.settings_passphrase_too_short,
                                SettingsViewModel.MIN_EXPORT_PASSPHRASE_LENGTH,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else if (mismatch) {
                        Text(
                            text = stringResource(R.string.settings_passphrase_mismatch),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val passphrase = exportPassphrase
                        exportPassphrase = ""
                        exportPassphraseConfirm = ""
                        showExportPassphraseDialog = false
                        onExport(passphrase, pendingExportFormat)
                    },
                    enabled = valid && !uiState.isBusy,
                ) {
                    Text(stringResource(R.string.settings_export_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        exportPassphrase = ""
                        exportPassphraseConfirm = ""
                        showExportPassphraseDialog = false
                    },
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (uiState.showImportPassphraseDialog) {
        AlertDialog(
            onDismissRequest = {
                importPassphrase = ""
                onDismissImportPassphrase()
            },
            title = { Text(stringResource(R.string.settings_import_passphrase_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.settings_import_passphrase_message))
                    OutlinedTextField(
                        value = importPassphrase,
                        onValueChange = { importPassphrase = it },
                        label = { Text(stringResource(R.string.settings_passphrase_label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        isError = uiState.importPassphraseError,
                    )
                    if (uiState.importPassphraseError) {
                        Text(
                            text = stringResource(R.string.settings_passphrase_wrong),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { onSubmitImportPassphrase(importPassphrase) },
                    enabled = importPassphrase.isNotEmpty() && !uiState.isBusy,
                ) {
                    Text(stringResource(R.string.settings_import_unlock))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        importPassphrase = ""
                        onDismissImportPassphrase()
                    },
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    uiState.pendingImport?.let { pendingImport ->
        AlertDialog(
            onDismissRequest = onDismissImport,
            title = { Text(stringResource(R.string.settings_import_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(
                            R.string.settings_import_dialog_message,
                            pendingImport.periodCount,
                            pendingImport.dayLogCount,
                            pendingImport.eventCount,
                        ),
                    )
                    Text(
                        text = stringResource(
                            R.string.settings_import_target_message,
                            uiState.activeProfileName,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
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
                    TextButton(onClick = onStartImportIntoNewProfile) {
                        Text(stringResource(R.string.settings_import_into_new_profile))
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

    if (uiState.showNewProfilePrompt) {
        val newProfileSeed = remember(uiState.showNewProfilePrompt) { randomAvatarSeed() }
        ProfileSetupDialog(
            title = stringResource(R.string.profile_create_title),
            confirmLabel = stringResource(R.string.settings_import_into_new_profile_confirm),
            initialName = stringResource(R.string.profile_default_name),
            initialSeed = newProfileSeed,
            initialPhoto = null,
            onDismiss = onDismissNewProfilePrompt,
            onConfirm = onConfirmImportIntoNewProfile,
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
                openUrl(context, updateDownloadUrl(release, BuildConfig.DEBUG))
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

private enum class SettingsTab {
    CUSTOMISATION,
    SYSTEM,
}

private fun moveCategory(
    order: List<LogCategory>,
    from: Int,
    to: Int,
): List<LogCategory> {
    if (from !in order.indices || to !in order.indices) return order
    return order.toMutableList().apply { add(to, removeAt(from)) }
}

private fun moveId(order: List<String>, from: Int, to: Int): List<String> {
    if (from !in order.indices || to !in order.indices) return order
    return order.toMutableList().apply { add(to, removeAt(from)) }
}

@Composable
private fun DurationDropdown(
    title: String,
    value: Int?,
    range: IntRange,
    onSelected: (Int?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val guessLabel = stringResource(R.string.settings_duration_guess)
    val valueLabel = value?.let {
        pluralStringResource(R.plurals.settings_duration_days, it, it)
    } ?: guessLabel
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Box {
            SkinOutlinedButton(onClick = { expanded = true }) {
                Text(valueLabel)
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.heightIn(max = 260.dp),
            ) {
                DropdownMenuItem(
                    text = { Text(guessLabel) },
                    onClick = {
                        expanded = false
                        onSelected(null)
                    },
                )
                range.forEach { days ->
                    DropdownMenuItem(
                        text = {
                            Text(pluralStringResource(R.plurals.settings_duration_days, days, days))
                        },
                        onClick = {
                            expanded = false
                            onSelected(days)
                        },
                    )
                }
            }
        }
    }
}

@StringRes
private fun AppLanguage.labelRes(): Int = when (this) {
    AppLanguage.SYSTEM -> R.string.settings_language_system
    AppLanguage.ENGLISH -> R.string.settings_language_english
    AppLanguage.FRENCH -> R.string.settings_language_french
}

@StringRes
private fun AppThemeMode.labelRes(): Int = when (this) {
    AppThemeMode.SYSTEM -> R.string.settings_theme_system
    AppThemeMode.LIGHT -> R.string.settings_theme_light
    AppThemeMode.DARK -> R.string.settings_theme_dark
}

@StringRes
private fun AppTextSize.labelRes(): Int = when (this) {
    AppTextSize.SMALL -> R.string.settings_text_size_small
    AppTextSize.DEFAULT -> R.string.settings_text_size_default
    AppTextSize.LARGE -> R.string.settings_text_size_large
    AppTextSize.EXTRA_LARGE -> R.string.settings_text_size_extra_large
}

@StringRes
private fun AutoBackupFrequency.labelRes(): Int = when (this) {
    AutoBackupFrequency.OFF -> R.string.settings_backup_frequency_off
    AutoBackupFrequency.DAILY -> R.string.settings_backup_frequency_daily
    AutoBackupFrequency.WEEKLY -> R.string.settings_backup_frequency_weekly
    AutoBackupFrequency.MONTHLY -> R.string.settings_backup_frequency_monthly
}

@StringRes
private fun SettingsError.titleRes(): Int = when (this) {
    SettingsError.EXPORT_FAILED -> R.string.settings_export_failed_title
    SettingsError.IMPORT_READ_FAILED -> R.string.settings_import_read_failed_title
    SettingsError.IMPORT_INVALID_FILE -> R.string.settings_import_invalid_title
    SettingsError.IMPORT_UNSUPPORTED_VERSION -> R.string.settings_import_unsupported_title
    SettingsError.IMPORT_FAILED -> R.string.settings_import_failed_title
    SettingsError.DELETE_FAILED -> R.string.settings_delete_failed_title
    SettingsError.UPDATE_CHECK_FAILED -> R.string.settings_update_check_failed_title
    SettingsError.SAMPLE_LOAD_FAILED -> R.string.settings_sample_load_failed_title
    SettingsError.SAMPLE_RESTORE_FAILED -> R.string.settings_sample_restore_failed_title
    SettingsError.AUTO_BACKUP_UNREADABLE -> R.string.settings_backup_unreadable_title
}

@StringRes
private fun SettingsError.messageRes(): Int = when (this) {
    SettingsError.EXPORT_FAILED -> R.string.settings_export_failed_message
    SettingsError.IMPORT_READ_FAILED -> R.string.settings_import_read_failed_message
    SettingsError.IMPORT_INVALID_FILE -> R.string.settings_import_invalid_message
    SettingsError.IMPORT_UNSUPPORTED_VERSION -> R.string.settings_import_unsupported_message
    SettingsError.IMPORT_FAILED -> R.string.settings_import_failed_message
    SettingsError.DELETE_FAILED -> R.string.settings_delete_failed_message
    SettingsError.UPDATE_CHECK_FAILED -> R.string.settings_update_check_failed_message
    SettingsError.SAMPLE_LOAD_FAILED -> R.string.settings_sample_load_failed_message
    SettingsError.SAMPLE_RESTORE_FAILED -> R.string.settings_sample_restore_failed_message
    SettingsError.AUTO_BACKUP_UNREADABLE -> R.string.settings_backup_unreadable_message
}
