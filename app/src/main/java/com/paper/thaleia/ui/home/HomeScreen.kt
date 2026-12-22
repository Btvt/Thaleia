package com.paper.thaleia.ui.home

import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.CalendarDateRange
import com.paper.thaleia.domain.CyclePhase
import com.paper.thaleia.domain.CycleProgression
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.LateCycleStatus
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.domain.MAX_DAYS_SINCE_LAST_START_FOR_LATE_COUNT
import com.paper.thaleia.ui.PhaseDescriptionText
import com.paper.thaleia.ui.nextCyclePhaseWarmMessage
import com.paper.thaleia.ui.randomCyclePhaseWarmMessage
import com.paper.thaleia.ui.descriptionRes
import com.paper.thaleia.ui.formatForDisplay
import com.paper.thaleia.ui.formatShortForDisplay
import com.paper.thaleia.ui.labelRes
import com.paper.thaleia.ui.personalityRes
import com.paper.thaleia.ui.phaseColor
import com.paper.thaleia.ui.theme.LocalSkin
import com.paper.thaleia.ui.theme.phaseIcon
import kotlinx.coroutines.delay
import java.time.LocalDate

private const val MESSAGE_ROTATION_MILLIS = 4 * 60 * 60 * 1000L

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
        onExpandToday = viewModel::expandToday,
        onTodayPeriodDayChanged = viewModel::onTodayPeriodDayChanged,
        onTodayFlowSelected = viewModel::onTodayFlowSelected,
        onTodayLabelToggled = viewModel::onTodayLabelToggled,
        onTodayWeightChanged = viewModel::onTodayWeightChanged,
        onTodayNoteChanged = viewModel::onTodayNoteChanged,
        onSaveToday = viewModel::saveToday,
        onRetry = viewModel::refresh,
        onUseFoundBackup = viewModel::useFoundBackup,
        onDismissFoundBackup = viewModel::dismissFoundBackup,
        onDismissRestorePrompt = viewModel::dismissRestorePrompt,
        onImportBackup = viewModel::importBackupFrom,
        onKeepFoundBackup = viewModel::keepFoundBackup,
        onDeleteFoundBackup = viewModel::deleteFoundBackup,
        onDismissBackupError = viewModel::dismissBackupError,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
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
    onExpandToday: () -> Unit,
    onTodayPeriodDayChanged: (Boolean) -> Unit,
    onTodayFlowSelected: (FlowLevel) -> Unit,
    onTodayLabelToggled: (LogLabel) -> Unit,
    onTodayWeightChanged: (String) -> Unit,
    onTodayNoteChanged: (String) -> Unit,
    onSaveToday: () -> Unit,
    onRetry: () -> Unit,
    onUseFoundBackup: () -> Unit = {},
    onDismissFoundBackup: () -> Unit = {},
    onDismissRestorePrompt: () -> Unit = {},
    onImportBackup: (Uri) -> Unit = {},
    onKeepFoundBackup: () -> Unit = {},
    onDeleteFoundBackup: () -> Unit = {},
    onDismissBackupError: () -> Unit = {},
) {
    var showPhaseInfo by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val backupDeleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { onDeleteFoundBackup() }
    val backupPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportBackup(uri)
    }
    val showOnCalendarLabel = stringResource(R.string.home_cell_show_on_calendar)
    val locale = LocalConfiguration.current.locales[0]

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.home_title)) },
                actions = {
                    IconButton(onClick = onOpenNotifications) {
                        Icon(
                            painter = painterResource(LocalSkin.current.icons.notifications),
                            contentDescription = stringResource(R.string.home_open_notifications),
                        )
                    }
                    IconButton(onClick = onOpenStatistics) {
                        Icon(
                            painter = painterResource(LocalSkin.current.icons.graph),
                            contentDescription = stringResource(R.string.home_open_statistics),
                        )
                    }
                    IconButton(onClick = onOpenHelp) {
                        Icon(
                            painter = painterResource(LocalSkin.current.icons.help),
                            contentDescription = stringResource(R.string.home_open_help),
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            painter = painterResource(LocalSkin.current.icons.settings),
                            contentDescription = stringResource(R.string.home_open_settings),
                        )
                    }
                },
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

            if (!uiState.isLoading && !uiState.hasError) {
                TodayQuickUpdateCard(
                    uiState = uiState,
                    onExpand = onExpandToday,
                    onPeriodDayChanged = onTodayPeriodDayChanged,
                    onFlowSelected = onTodayFlowSelected,
                    onLabelToggled = onTodayLabelToggled,
                    onWeightChanged = onTodayWeightChanged,
                    onNoteChanged = onTodayNoteChanged,
                    onSave = onSaveToday,
                )
            }

            when {
                uiState.isLoading -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = stringResource(R.string.home_loading),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                uiState.hasError -> {
                    Text(
                        text = stringResource(R.string.home_error),
                        color = MaterialTheme.colorScheme.error,
                    )
                    TextButton(onClick = onRetry) {
                        Text(stringResource(R.string.home_retry))
                    }
                }

                !uiState.hasCycles -> {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.home_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = stringResource(R.string.home_empty_body),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }

                else -> {
                    uiState.currentPhase?.let { phase ->
                        val phaseRange = uiState.highlights.phase
                        Card(
                            modifier = if (phaseRange != null) {
                                Modifier
                                    .fillMaxWidth()
                                    .clickable(onClickLabel = showOnCalendarLabel) {
                                        onShowOnCalendar(phaseRange)
                                    }
                            } else {
                                Modifier.fillMaxWidth()
                            },
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.home_phase_title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        painter = painterResource(LocalSkin.current.icons.phaseIcon(phase)),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(phase.labelRes()),
                                            style = MaterialTheme.typography.headlineSmall,
                                        )
                                        Text(
                                            text = stringResource(phase.personalityRes()),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        uiState.cycleDay?.let { cycleDay ->
                                            Text(
                                                text = stringResource(R.string.home_phase_days_single, cycleDay),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    IconButton(onClick = { showPhaseInfo = true }) {
                                        Icon(
                                            painter = painterResource(LocalSkin.current.icons.info),
                                            contentDescription = stringResource(R.string.home_phase_about),
                                        )
                                    }
                                }
                                if (uiState.lateCycleStatus == null && uiState.hasCycles) {
                                    var messageRes by rememberSaveable(phase) {
                                        mutableIntStateOf(randomCyclePhaseWarmMessage(phase))
                                    }
                                    LaunchedEffect(phase) {
                                        while (true) {
                                            delay(MESSAGE_ROTATION_MILLIS)
                                            messageRes = nextCyclePhaseWarmMessage(phase, messageRes)
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = stringResource(messageRes, LocalDate.now().year),
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(top = 4.dp),
                                        )
                                        IconButton(
                                            onClick = {
                                                messageRes = nextCyclePhaseWarmMessage(phase, messageRes)
                                            },
                                        ) {
                                            Icon(
                                                painter = painterResource(LocalSkin.current.icons.refresh),
                                                contentDescription = stringResource(R.string.home_phase_new_message),
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = stringResource(R.string.home_phase_neutral_message),
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                }
                            }
                        }
                    }

                    uiState.fertileWindow?.let { fertileWindow ->
                        val fertileRange = uiState.highlights.fertileWindow
                        Card(
                            modifier = if (fertileRange != null) {
                                Modifier
                                    .fillMaxWidth()
                                    .clickable(onClickLabel = showOnCalendarLabel) {
                                        onShowOnCalendar(fertileRange)
                                    }
                            } else {
                                Modifier.fillMaxWidth()
                            },
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.home_fertile_window_title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "${fertileWindow.start.formatForDisplay(locale)} - ${fertileWindow.endInclusive.formatForDisplay(locale)}",
                                    style = MaterialTheme.typography.headlineMedium,
                                )
                                uiState.fertileWindowReason?.let { reason ->
                                    Text(
                                        text = reason,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    }

                    val estimateDate = uiState.estimateDate
                    if (estimateDate != null) {
                        val estimateRange = uiState.highlights.estimatedPeriod
                        Card(
                            modifier = if (estimateRange != null) {
                                Modifier
                                    .fillMaxWidth()
                                    .clickable(onClickLabel = showOnCalendarLabel) {
                                        onShowOnCalendar(estimateRange)
                                    }
                            } else {
                                Modifier.fillMaxWidth()
                            },
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.home_estimate_title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = estimateDate.formatForDisplay(locale),
                                    style = MaterialTheme.typography.headlineMedium,
                                )
                                val average = uiState.averageCycleLengthDays
                                if (average != null) {
                                    Text(
                                        text = if (uiState.usesCustomCycleLength) {
                                            stringResource(
                                                R.string.home_estimate_basis_custom,
                                                average,
                                            )
                                        } else {
                                            pluralStringResource(
                                                R.plurals.home_estimate_basis,
                                                uiState.cyclesInAverage,
                                                uiState.cyclesInAverage,
                                                average,
                                            )
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                                uiState.lastCycleStart?.let { start ->
                                    val end = uiState.lastCycleEnd
                                    val lastCycleText = if (end != null) {
                                        stringResource(
                                            R.string.home_last_cycle,
                                            start.formatShortForDisplay(locale),
                                            end.formatShortForDisplay(locale),
                                        )
                                    } else {
                                        stringResource(
                                            R.string.home_last_cycle_start_only,
                                            start.formatShortForDisplay(locale),
                                        )
                                    }
                                    Text(
                                        text = lastCycleText,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                                when (val late = uiState.lateCycleStatus) {
                                    null -> Unit
                                    is LateCycleStatus.Late -> Text(
                                        text = pluralStringResource(
                                            R.plurals.home_late_days,
                                            late.daysLate,
                                            late.daysLate,
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )

                                    LateCycleStatus.TooLongSinceLastStart -> Text(
                                        text = stringResource(
                                            R.string.home_late_too_long,
                                            MAX_DAYS_SINCE_LAST_START_FOR_LATE_COUNT,
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.home_estimate_unavailable),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    uiState.cycleDay?.let { cycleDay ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stringResource(R.string.home_cycle_day, cycleDay),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                IconButton(onClick = onOpenCalendar) {
                                    Icon(
                                        painter = painterResource(LocalSkin.current.icons.calendar),
                                        contentDescription = stringResource(R.string.home_open_calendar_description),
                                    )
                                }
                            }
                            uiState.progression?.let { progression ->
                                CycleProgressionRow(
                                    progression = progression,
                                    cycleDay = cycleDay,
                                    averageCycleLengthDays = uiState.averageCycleLengthDays,
                                    currentPhase = uiState.currentPhase,
                                    onClick = onOpenCalendar,
                                )
                            }
                        }
                    }
                }
            }

            if (!uiState.isLoading && !uiState.hasError) {
                Button(
                    onClick = onOpenCalendar,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        painter = painterResource(LocalSkin.current.icons.calendar),
                        contentDescription = null,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.home_log_period))
                }
            }
        }
    }

    val phase = uiState.currentPhase
    if (showPhaseInfo && phase != null) {
        AlertDialog(
            onDismissRequest = { showPhaseInfo = false },
            title = { Text(stringResource(phase.labelRes())) },
            text = { PhaseDescriptionText(phase.descriptionRes()) },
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

@Composable
private fun CycleProgressionRow(
    progression: CycleProgression,
    cycleDay: Int,
    averageCycleLengthDays: Int?,
    currentPhase: CyclePhase?,
    onClick: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val startLabel = progression.startDate.formatShortForDisplay(locale)
    val endLabel = progression.endDate.formatShortForDisplay(locale)
    val average = averageCycleLengthDays ?: progression.days.size
    val description = if (currentPhase != null) {
        stringResource(
            R.string.home_progression_description,
            cycleDay,
            average,
            stringResource(currentPhase.labelRes()),
        )
    } else {
        stringResource(R.string.home_progression_description_no_phase, cycleDay, average)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = description
            },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            progression.days.forEach { day ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(
                                if (day.isToday) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    Color.Transparent
                                },
                            ),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .background(phaseColor(day.phase)),
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = startLabel,
                style = MaterialTheme.typography.labelSmall,
            )
            Text(
                text = stringResource(R.string.home_progression_end_label, endLabel),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}
