package com.paper.thaleia.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.CyclePhase
import com.paper.thaleia.domain.CycleRecord
import com.paper.thaleia.domain.monthDayMarks
import com.paper.thaleia.domain.monthGridDates
import com.paper.thaleia.ui.codeRes
import com.paper.thaleia.ui.formatForDisplay
import com.paper.thaleia.ui.labelRes
import kotlinx.coroutines.flow.distinctUntilChanged
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun CalendarRoute(
    viewModel: CalendarViewModel,
    onBack: () -> Unit,
    onLogPeriod: (LocalDate) -> Unit,
    onEditPeriod: (CycleRecord) -> Unit,
    onAddDetails: (LocalDate) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) { viewModel.refresh() }
    DisposableEffect(Unit) {
        onDispose { viewModel.onScreenLeft() }
    }
    CalendarScreen(
        uiState = uiState,
        onBack = onBack,
        onPreviousMonth = viewModel::showPreviousMonth,
        onNextMonth = viewModel::showNextMonth,
        onMonthSelected = viewModel::showMonth,
        onRetry = viewModel::refresh,
        onDaySelected = viewModel::onDaySelected,
        onDismissDialog = viewModel::dismissDialog,
        onLogPeriod = onLogPeriod,
        onEditPeriod = onEditPeriod,
        onAddDetails = onAddDetails,
        onRemoveDayRequested = viewModel::onRemoveDayRequested,
        onDeletePeriodRequested = viewModel::onDeletePeriodRequested,
        onConfirmRemoveDay = viewModel::confirmRemoveDay,
        onConfirmDeletePeriod = viewModel::confirmDeletePeriod,
        onUndo = viewModel::undoLastChange,
        onMessageHandled = viewModel::onMessageHandled,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    uiState: CalendarUiState,
    onBack: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onMonthSelected: (YearMonth) -> Unit,
    onRetry: () -> Unit,
    onDaySelected: (LocalDate) -> Unit,
    onDismissDialog: () -> Unit,
    onLogPeriod: (LocalDate) -> Unit,
    onEditPeriod: (CycleRecord) -> Unit,
    onAddDetails: (LocalDate) -> Unit,
    onRemoveDayRequested: (LocalDate) -> Unit,
    onDeletePeriodRequested: (CycleRecord) -> Unit,
    onConfirmRemoveDay: () -> Unit,
    onConfirmDeletePeriod: () -> Unit,
    onUndo: () -> Unit,
    onMessageHandled: (CalendarMessage) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarMessage = uiState.message?.let { message ->
        when (message) {
            CalendarMessage.DAY_REMOVED -> stringResource(R.string.calendar_day_removed)
            CalendarMessage.PERIOD_DELETED -> stringResource(R.string.calendar_period_deleted)
            CalendarMessage.UNDO_DONE -> stringResource(R.string.calendar_undo_done)
            CalendarMessage.UNDO_FAILED -> stringResource(R.string.calendar_undo_failed)
            CalendarMessage.ACTION_FAILED -> stringResource(R.string.calendar_action_failed)
        }
    }
    val snackbarActionLabel = when (uiState.message) {
        CalendarMessage.DAY_REMOVED, CalendarMessage.PERIOD_DELETED ->
            stringResource(R.string.action_undo)
        else -> null
    }

    LaunchedEffect(uiState.message, snackbarMessage) {
        val message = uiState.message ?: return@LaunchedEffect
        val text = snackbarMessage ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = text,
            actionLabel = snackbarActionLabel,
            duration = if (snackbarActionLabel != null) {
                SnackbarDuration.Long
            } else {
                SnackbarDuration.Short
            },
        )
        if (result == SnackbarResult.ActionPerformed) {
            onUndo()
        }
        onMessageHandled(message)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.calendar_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text(stringResource(R.string.action_back))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = stringResource(R.string.calendar_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }

            uiState.hasError -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.calendar_error),
                        color = MaterialTheme.colorScheme.error,
                    )
                    TextButton(onClick = onRetry) {
                        Text(stringResource(R.string.calendar_retry))
                    }
                }
            }

            else -> {
                CalendarContent(
                    uiState = uiState,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    onMonthSelected = onMonthSelected,
                    onDaySelected = onDaySelected,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                )
            }
        }
    }

    CalendarDialogs(
        dialog = uiState.dialog,
        onDismiss = onDismissDialog,
        onLogPeriod = { date ->
            onDismissDialog()
            onLogPeriod(date)
        },
        onEditPeriod = { record ->
            onDismissDialog()
            onEditPeriod(record)
        },
        onAddDetails = { date ->
            onDismissDialog()
            onAddDetails(date)
        },
        onRemoveDayRequested = onRemoveDayRequested,
        onDeletePeriodRequested = onDeletePeriodRequested,
        onConfirmRemoveDay = onConfirmRemoveDay,
        onConfirmDeletePeriod = onConfirmDeletePeriod,
    )
}

@Composable
private fun CalendarDialogs(
    dialog: CalendarDialog?,
    onDismiss: () -> Unit,
    onLogPeriod: (LocalDate) -> Unit,
    onEditPeriod: (CycleRecord) -> Unit,
    onAddDetails: (LocalDate) -> Unit,
    onRemoveDayRequested: (LocalDate) -> Unit,
    onDeletePeriodRequested: (CycleRecord) -> Unit,
    onConfirmRemoveDay: () -> Unit,
    onConfirmDeletePeriod: () -> Unit,
) {
    when (dialog) {
        null -> Unit
        is CalendarDialog.Actions -> {
            val record = dialog.record
            AlertDialog(
                onDismissRequest = onDismiss,
                title = {
                    Text(
                        stringResource(
                            if (record == null) {
                                R.string.calendar_day_actions_title_any
                            } else {
                                R.string.calendar_day_actions_title
                            },
                        ),
                    )
                },
                text = {
                    Text(
                        stringResource(
                            R.string.calendar_day_actions_message,
                            dialog.date.formatForDisplay(),
                        ),
                    )
                },
                confirmButton = {
                    Column(horizontalAlignment = Alignment.End) {
                        if (record == null) {
                            TextButton(onClick = { onLogPeriod(dialog.date) }) {
                                Text(stringResource(R.string.calendar_action_log_period))
                            }
                        } else {
                            TextButton(onClick = { onEditPeriod(record) }) {
                                Text(stringResource(R.string.calendar_action_edit_period))
                            }
                        }
                        TextButton(onClick = { onAddDetails(dialog.date) }) {
                            Text(stringResource(R.string.calendar_action_add_details))
                        }
                        if (record != null) {
                            TextButton(onClick = { onRemoveDayRequested(dialog.date) }) {
                                Text(stringResource(R.string.calendar_action_remove_day))
                            }
                            TextButton(onClick = { onDeletePeriodRequested(record) }) {
                                Text(
                                    text = stringResource(R.string.calendar_action_delete_period),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            )
        }

        is CalendarDialog.ConfirmRemoveDay -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.calendar_remove_day_confirm_title)) },
                text = {
                    Text(
                        stringResource(
                            R.string.calendar_remove_day_confirm,
                            dialog.date.formatForDisplay(),
                        ),
                    )
                },
                confirmButton = {
                    TextButton(onClick = onConfirmRemoveDay) {
                        Text(
                            text = stringResource(R.string.calendar_action_remove_day),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            )
        }

        is CalendarDialog.ConfirmDeletePeriod -> {
            val cycle = dialog.record.cycle
            val startLabel = cycle.startDate.formatForDisplay()
            val end = cycle.endDate?.takeIf { !it.isBefore(cycle.startDate) }
            val message = if (end == null || end == cycle.startDate) {
                stringResource(R.string.calendar_delete_period_confirm_single, startLabel)
            } else {
                stringResource(
                    R.string.calendar_delete_period_confirm_range,
                    startLabel,
                    end.formatForDisplay(),
                )
            }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.calendar_delete_period_confirm_title)) },
                text = { Text(message) },
                confirmButton = {
                    TextButton(onClick = onConfirmDeletePeriod) {
                        Text(
                            text = stringResource(R.string.calendar_action_delete_period),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            )
        }
    }
}

@Composable
private fun CalendarContent(
    uiState: CalendarUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onMonthSelected: (YearMonth) -> Unit,
    onDaySelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val monthLabel = uiState.month.formatMonthYear(locale)
    val weekdays = DayOfWeek.MONDAY.value.let { first ->
        (0..6).map { offset ->
            DayOfWeek.of(((first - 1 + offset) % 7) + 1).getDisplayName(TextStyle.SHORT, locale)
        }
    }
    val cycles = remember(uiState.periods) { uiState.periods.map { it.cycle } }
    val pagerState = rememberPagerState(
        initialPage = pageForMonth(uiState.month),
        pageCount = { Int.MAX_VALUE },
    )
    val currentMarks = remember(
        uiState.month,
        cycles,
        uiState.estimatedNextStart,
        uiState.averagePeriodDurationDays,
        uiState.averageCycleLengthDays,
    ) {
        monthDayMarks(
            cycles = cycles,
            estimatedNextStart = uiState.estimatedNextStart,
            averagePeriodDurationDays = uiState.averagePeriodDurationDays,
            month = uiState.month,
            averageCycleLengthDays = uiState.averageCycleLengthDays,
        )
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page -> onMonthSelected(monthForPage(page)) }
    }
    LaunchedEffect(uiState.month) {
        val targetPage = pageForMonth(uiState.month)
        if (pagerState.currentPage != targetPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onPreviousMonth) {
                Text(stringResource(R.string.calendar_previous_month))
            }
            Text(
                text = monthLabel,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onNextMonth) {
                Text(stringResource(R.string.calendar_next_month))
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            weekdays.forEach { weekday ->
                Text(
                    text = weekday,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            pageSpacing = 8.dp,
        ) { page ->
            CalendarMonthGrid(
                month = monthForPage(page),
                cycles = cycles,
                today = uiState.today,
                estimatedNextStart = uiState.estimatedNextStart,
                averagePeriodDurationDays = uiState.averagePeriodDurationDays,
                averageCycleLengthDays = uiState.averageCycleLengthDays,
                daysWithLogs = uiState.daysWithLogs,
                onDaySelected = onDaySelected,
            )
        }

        CalendarLegend(
            hasAnyMarks = currentMarks.loggedDays.isNotEmpty() ||
                currentMarks.predictedDays.isNotEmpty() ||
                uiState.daysWithLogs.isNotEmpty(),
            showPhases = uiState.averageCycleLengthDays != null &&
                uiState.averagePeriodDurationDays != null,
        )
    }
}

@Composable
private fun CalendarMonthGrid(
    month: YearMonth,
    cycles: List<Cycle>,
    today: LocalDate,
    estimatedNextStart: LocalDate?,
    averagePeriodDurationDays: Int?,
    averageCycleLengthDays: Int?,
    daysWithLogs: Set<LocalDate>,
    onDaySelected: (LocalDate) -> Unit,
) {
    val weeks = remember(month) { monthGridDates(month).chunked(7) }
    val marks = remember(
        month,
        cycles,
        estimatedNextStart,
        averagePeriodDurationDays,
        averageCycleLengthDays,
    ) {
        monthDayMarks(
            cycles = cycles,
            estimatedNextStart = estimatedNextStart,
            averagePeriodDurationDays = averagePeriodDurationDays,
            month = month,
            averageCycleLengthDays = averageCycleLengthDays,
        )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        weeks.forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    Box(modifier = Modifier.weight(1f)) {
                        if (date != null) {
                            DayCell(
                                date = date,
                                phase = marks.phaseDays[date],
                                isToday = date == today,
                                isLogged = date in marks.loggedDays,
                                isPredicted = date in marks.predictedDays,
                                hasDetails = date in daysWithLogs,
                                onClick = { onDaySelected(date) },
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    phase: CyclePhase?,
    isToday: Boolean,
    isLogged: Boolean,
    isPredicted: Boolean,
    hasDetails: Boolean,
    onClick: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val shape = RoundedCornerShape(8.dp)
    val background = when {
        isLogged -> MaterialTheme.colorScheme.primaryContainer
        isPredicted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        phase != null -> phaseColor(phase)
        else -> Color.Transparent
    }
    val borderColor = if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent

    val dateLabel = date.format(
        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale),
    )
    val todayLabel = if (isToday) stringResource(R.string.calendar_day_today) else null
    val loggedLabel = if (isLogged) stringResource(R.string.calendar_day_logged) else null
    val predictedLabel = if (isPredicted) stringResource(R.string.calendar_day_predicted) else null
    val phaseLabel = if (phase != null) stringResource(phase.labelRes()) else null
    val phaseCode = if (phase != null) stringResource(phase.codeRes()) else null
    val phaseDescription = if (phaseLabel != null) {
        stringResource(R.string.calendar_day_phase, phaseLabel)
    } else {
        null
    }
    val detailsLabel = if (hasDetails) stringResource(R.string.calendar_day_has_details) else null
    val description = listOfNotNull(
        dateLabel,
        todayLabel,
        loggedLabel,
        predictedLabel,
        phaseDescription,
        detailsLabel,
    ).joinToString(", ")

    Box(
        modifier = Modifier
            .padding(2.dp)
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(shape)
            .background(background)
            .border(2.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (phaseCode != null) {
            Text(
                text = phaseCode,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 4.dp),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isToday || isLogged) FontWeight.Bold else FontWeight.Normal,
                textDecoration = if (isToday) TextDecoration.Underline else null,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (isLogged) {
                    Text(
                        text = stringResource(R.string.calendar_marker_logged),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                if (isPredicted) {
                    Text(
                        text = stringResource(R.string.calendar_marker_predicted),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                if (hasDetails) {
                    Text(
                        text = stringResource(R.string.calendar_marker_details),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarLegend(
    hasAnyMarks: Boolean,
    showPhases: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        LegendRow(
            marker = stringResource(R.string.calendar_marker_logged),
            label = stringResource(R.string.calendar_legend_logged),
        )
        LegendRow(
            marker = stringResource(R.string.calendar_marker_predicted),
            label = stringResource(R.string.calendar_legend_predicted),
        )
        LegendRow(
            marker = stringResource(R.string.calendar_marker_details),
            label = stringResource(R.string.calendar_legend_details),
        )
        if (showPhases) {
            Text(
                text = stringResource(R.string.calendar_phases_title),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(top = 4.dp),
            )
            PhaseLegendRow(CyclePhase.MENSTRUAL)
            PhaseLegendRow(CyclePhase.FOLLICULAR)
            PhaseLegendRow(CyclePhase.MID_CYCLE)
            PhaseLegendRow(CyclePhase.LUTEAL)
            Text(
                text = stringResource(R.string.calendar_phases_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!hasAnyMarks) {
            Text(
                text = stringResource(R.string.calendar_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LegendRow(marker: String, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = marker,
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun PhaseLegendRow(phase: CyclePhase) {
    val shape = RoundedCornerShape(6.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(shape)
                .background(phaseColor(phase))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(phase.codeRes()),
                style = MaterialTheme.typography.labelSmall,
            )
        }
        Text(
            text = stringResource(phase.labelRes()),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun phaseColor(phase: CyclePhase): Color = when (phase) {
    CyclePhase.MENSTRUAL -> MaterialTheme.colorScheme.primaryContainer
    CyclePhase.FOLLICULAR -> MaterialTheme.colorScheme.secondaryContainer
    CyclePhase.MID_CYCLE -> MaterialTheme.colorScheme.tertiaryContainer
    CyclePhase.LUTEAL -> MaterialTheme.colorScheme.surfaceVariant
}

private const val PAGER_CENTER_PAGE = Int.MAX_VALUE / 2
private val PAGER_ANCHOR_MONTH: YearMonth = YearMonth.of(2000, 1)

private fun pageForMonth(month: YearMonth): Int =
    PAGER_CENTER_PAGE + ChronoUnit.MONTHS.between(PAGER_ANCHOR_MONTH, month).toInt()

private fun monthForPage(page: Int): YearMonth =
    PAGER_ANCHOR_MONTH.plusMonths((page - PAGER_CENTER_PAGE).toLong())

private fun YearMonth.formatMonthYear(locale: Locale): String {
    val formatted = DateTimeFormatter.ofPattern("MMMM yyyy", locale).format(this)
    return formatted.replaceFirstChar { first ->
        if (first.isLowerCase()) first.titlecase(locale) else first.toString()
    }
}
