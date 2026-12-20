package com.paper.thaleia.ui.calendar

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.CalendarDayDisplay
import com.paper.thaleia.domain.CalendarRangeSelection
import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.CyclePhase
import com.paper.thaleia.domain.CycleRecord
import com.paper.thaleia.domain.DayLog
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.Symptom
import com.paper.thaleia.domain.calendarDayDisplay
import com.paper.thaleia.domain.containsDay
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
    onOpenHelp: () -> Unit,
    onOpenSettings: () -> Unit,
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
        onRangeDragStart = viewModel::onRangeDragStart,
        onRangeDragUpdate = viewModel::onRangeDragUpdate,
        onRangeDragEnd = viewModel::onRangeDragEnd,
        onRangeDragCancel = viewModel::onRangeDragCancel,
        onClearSelection = viewModel::clearSelection,
        onDismissDialog = viewModel::dismissDialog,
        onLogPeriod = onLogPeriod,
        onEditPeriod = onEditPeriod,
        onAddDetails = onAddDetails,
        onOpenHelp = onOpenHelp,
        onOpenSettings = onOpenSettings,
        onRemoveDayRequested = viewModel::onRemoveDayRequested,
        onDeletePeriodRequested = viewModel::onDeletePeriodRequested,
        onConfirmRemoveDay = viewModel::confirmRemoveDay,
        onConfirmDeletePeriod = viewModel::confirmDeletePeriod,
        onConfirmLogRange = viewModel::confirmLogRange,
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
    onRangeDragStart: (LocalDate) -> Unit,
    onRangeDragUpdate: (LocalDate) -> Unit,
    onRangeDragEnd: () -> Unit,
    onRangeDragCancel: () -> Unit,
    onClearSelection: () -> Unit,
    onDismissDialog: () -> Unit,
    onLogPeriod: (LocalDate) -> Unit,
    onEditPeriod: (CycleRecord) -> Unit,
    onAddDetails: (LocalDate) -> Unit,
    onOpenHelp: () -> Unit,
    onOpenSettings: () -> Unit,
    onRemoveDayRequested: (LocalDate) -> Unit,
    onDeletePeriodRequested: (CycleRecord) -> Unit,
    onConfirmRemoveDay: () -> Unit,
    onConfirmDeletePeriod: () -> Unit,
    onConfirmLogRange: () -> Unit,
    onUndo: () -> Unit,
    onMessageHandled: (CalendarMessage) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarMessage = uiState.message?.let { message ->
        when (message) {
            CalendarMessage.DAY_REMOVED -> stringResource(R.string.calendar_day_removed)
            CalendarMessage.PERIOD_DELETED -> stringResource(R.string.calendar_period_deleted)
            CalendarMessage.RANGE_LOGGED -> stringResource(R.string.calendar_range_logged)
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
                actions = {
                    IconButton(onClick = onOpenHelp) {
                        Icon(
                            painter = painterResource(R.drawable.ic_help),
                            contentDescription = stringResource(R.string.home_open_help),
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings),
                            contentDescription = stringResource(R.string.home_open_settings),
                        )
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
                    onRangeDragStart = onRangeDragStart,
                    onRangeDragUpdate = onRangeDragUpdate,
                    onRangeDragEnd = onRangeDragEnd,
                    onRangeDragCancel = onRangeDragCancel,
                    onClearSelection = onClearSelection,
                    onLogPeriod = onLogPeriod,
                    onEditPeriod = onEditPeriod,
                    onAddDetails = onAddDetails,
                    onRemoveDayRequested = onRemoveDayRequested,
                    onDeletePeriodRequested = onDeletePeriodRequested,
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
        onRemoveDayRequested = onRemoveDayRequested,
        onDeletePeriodRequested = onDeletePeriodRequested,
        onConfirmRemoveDay = onConfirmRemoveDay,
        onConfirmDeletePeriod = onConfirmDeletePeriod,
        onConfirmLogRange = onConfirmLogRange,
    )
}

@Composable
private fun CalendarDialogs(
    dialog: CalendarDialog?,
    onDismiss: () -> Unit,
    onRemoveDayRequested: (LocalDate) -> Unit,
    onDeletePeriodRequested: (CycleRecord) -> Unit,
    onConfirmRemoveDay: () -> Unit,
    onConfirmDeletePeriod: () -> Unit,
    onConfirmLogRange: () -> Unit,
) {
    when (dialog) {
        null -> Unit
        is CalendarDialog.ConfirmLogRange -> {
            val range = dialog.range
            val startLabel = range.startDate.formatForDisplay()
            val endLabel = range.endDate.formatForDisplay()
            val message = if (range.startDate == range.endDate) {
                stringResource(R.string.calendar_range_confirm_single, startLabel)
            } else {
                stringResource(R.string.calendar_range_confirm_range, startLabel, endLabel)
            }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.calendar_range_confirm_title)) },
                text = {
                    Column {
                        Text(message)
                        Text(
                            text = stringResource(R.string.calendar_range_confirm_merge_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = onConfirmLogRange) {
                        Text(stringResource(R.string.log_period_save))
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
    onRangeDragStart: (LocalDate) -> Unit,
    onRangeDragUpdate: (LocalDate) -> Unit,
    onRangeDragEnd: () -> Unit,
    onRangeDragCancel: () -> Unit,
    onClearSelection: () -> Unit,
    onLogPeriod: (LocalDate) -> Unit,
    onEditPeriod: (CycleRecord) -> Unit,
    onAddDetails: (LocalDate) -> Unit,
    onRemoveDayRequested: (LocalDate) -> Unit,
    onDeletePeriodRequested: (CycleRecord) -> Unit,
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
    val selectedDate = uiState.selectedDate
    val selectedRecord = remember(uiState.periods, selectedDate) {
        selectedDate?.let { date -> uiState.periods.firstOrNull { it.cycle.containsDay(date) } }
    }
    val selectedDayLog = selectedDate?.let { uiState.dayLogs[it] }
    val selectedMonthMarks = remember(
        uiState.month,
        uiState.periods,
        uiState.estimatedNextStart,
        uiState.averagePeriodDurationDays,
        uiState.averageCycleLengthDays,
    ) {
        monthDayMarks(
            cycles = uiState.periods.map { it.cycle },
            estimatedNextStart = uiState.estimatedNextStart,
            averagePeriodDurationDays = uiState.averagePeriodDurationDays,
            month = uiState.month,
            averageCycleLengthDays = uiState.averageCycleLengthDays,
        )
    }
    val selectedIsPredicted = selectedDate != null && selectedDate in selectedMonthMarks.predictedDays
    val selectedPhase = selectedDate?.let { selectedMonthMarks.phaseDays[it] }
    val pagerState = rememberPagerState(
        initialPage = pageForMonth(uiState.month),
        pageCount = { Int.MAX_VALUE },
    )
    var showLegend by rememberSaveable { mutableStateOf(false) }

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
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                IconButton(onClick = { showLegend = true }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_info),
                        contentDescription = stringResource(R.string.calendar_legend_open),
                    )
                }
            }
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
                dayLogs = uiState.dayLogs,
                onDaySelected = onDaySelected,
                onRangeDragStart = onRangeDragStart,
                onRangeDragUpdate = onRangeDragUpdate,
                onRangeDragEnd = onRangeDragEnd,
                onRangeDragCancel = onRangeDragCancel,
                selectedDate = uiState.selectedDate,
                rangeSelection = uiState.rangeSelection,
            )
        }

        CalendarDayDetailsPanel(
            selectedDate = uiState.selectedDate,
            selectedRecord = selectedRecord,
            selectedDayLog = selectedDayLog,
            selectedPhase = selectedPhase,
            selectedIsPredicted = selectedIsPredicted,
            isToday = selectedDate != null && selectedDate == uiState.today,
            onLogPeriod = onLogPeriod,
            onEditPeriod = onEditPeriod,
            onAddDetails = onAddDetails,
            onRemoveDayRequested = onRemoveDayRequested,
            onDeletePeriodRequested = onDeletePeriodRequested,
            onClearSelection = onClearSelection,
        )

    }

    if (showLegend) {
        CalendarLegendSheet(onDismiss = { showLegend = false })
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
    dayLogs: Map<LocalDate, DayLog>,
    onDaySelected: (LocalDate) -> Unit,
    onRangeDragStart: (LocalDate) -> Unit,
    onRangeDragUpdate: (LocalDate) -> Unit,
    onRangeDragEnd: () -> Unit,
    onRangeDragCancel: () -> Unit,
    selectedDate: LocalDate?,
    rangeSelection: CalendarRangeSelection?,
) {
    val weeks = remember(month) {
        val filledWeeks = monthGridDates(month).chunked(7)
        filledWeeks + List(6 - filledWeeks.size) {
            List<LocalDate?>(7) { null }
        }
    }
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(month) {
                var gestureActive = false
                var currentFocus: LocalDate? = null

                detectDragGesturesAfterLongPress(
                    onDragStart = { offset ->
                        val date = dateAtOffset(offset, weeks, size.width.toFloat(), size.height.toFloat())
                        if (date != null) {
                            gestureActive = true
                            currentFocus = date
                            onRangeDragStart(date)
                        }
                    },
                    onDrag = { change, _ ->
                        if (!gestureActive) return@detectDragGesturesAfterLongPress
                        val date = dateAtOffset(change.position, weeks, size.width.toFloat(), size.height.toFloat())
                        if (date != null && date != currentFocus) {
                            currentFocus = date
                            onRangeDragUpdate(date)
                        }
                    },
                    onDragEnd = {
                        if (gestureActive) {
                            gestureActive = false
                            currentFocus = null
                            onRangeDragEnd()
                        }
                    },
                    onDragCancel = {
                        if (gestureActive) {
                            gestureActive = false
                            currentFocus = null
                            onRangeDragCancel()
                        }
                    },
                )
            },
    ) {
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
                                display = calendarDayDisplay(dayLogs[date]),
                                selectedDate = selectedDate,
                                rangeSelection = rangeSelection,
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
    display: CalendarDayDisplay,
    selectedDate: LocalDate?,
    rangeSelection: CalendarRangeSelection?,
    onClick: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val shape = RoundedCornerShape(8.dp)
    val dateLabel = date.format(
        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale),
    )
    val inRange = rangeSelection != null && date in rangeSelection
    val isRangeStart = rangeSelection != null && date == rangeSelection.startDate
    val isRangeEnd = rangeSelection != null && date == rangeSelection.endDate
    val isSelected = date == selectedDate

    val background = when {
        inRange -> MaterialTheme.colorScheme.tertiaryContainer
        isSelected -> MaterialTheme.colorScheme.secondaryContainer
        isLogged -> MaterialTheme.colorScheme.primaryContainer
        isPredicted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        phase != null -> phaseColor(phase)
        else -> Color.Transparent
    }
    val borderWidth = if (inRange || isSelected || isToday) 2.dp else 0.dp
    val borderColor = when {
        inRange -> MaterialTheme.colorScheme.tertiary
        isSelected || isToday -> MaterialTheme.colorScheme.primary
        else -> Color.Transparent
    }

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
    val flowLabel = if (display.flow != FlowLevel.NONE) {
        stringResource(
            R.string.calendar_day_flow,
            stringResource(display.flow.labelRes()),
        )
    } else {
        null
    }
    val symptomLabels = display.visibleSymptoms.map { symptom ->
        stringResource(
            R.string.calendar_day_symptom,
            stringResource(symptom.labelRes()),
        )
    }
    val hiddenSymptomsLabel = if (display.hiddenSymptomCount > 0) {
        pluralStringResource(
            R.plurals.calendar_day_more_symptoms,
            display.hiddenSymptomCount,
            display.hiddenSymptomCount,
        )
    } else {
        null
    }
    val noteLabel = if (display.hasNote) {
        stringResource(R.string.calendar_day_note)
    } else {
        null
    }
    val selectionLabel = when {
        inRange -> if (isRangeStart && isRangeEnd) {
            stringResource(R.string.calendar_day_single_day)
        } else if (isRangeStart) {
            stringResource(R.string.calendar_day_range_start)
        } else if (isRangeEnd) {
            stringResource(R.string.calendar_day_range_end)
        } else {
            stringResource(R.string.calendar_day_in_range)
        }
        isSelected -> stringResource(R.string.calendar_day_selected)
        else -> null
    }
    val description = buildList {
        add(dateLabel)
        todayLabel?.let { add(it) }
        loggedLabel?.let { add(it) }
        predictedLabel?.let { add(it) }
        phaseDescription?.let { add(it) }
        flowLabel?.let { add(it) }
        addAll(symptomLabels)
        hiddenSymptomsLabel?.let { add(it) }
        noteLabel?.let { add(it) }
        selectionLabel?.let { add(it) }
    }.joinToString(", ")

    Box(
        modifier = Modifier
            .padding(2.dp)
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(shape)
            .background(background)
            .border(borderWidth, borderColor, shape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (isLogged) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
        } else if (isPredicted) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.primary, CircleShape),
            )
        }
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
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isToday || isLogged) FontWeight.Bold else FontWeight.Normal,
                    textDecoration = if (isToday) TextDecoration.Underline else null,
                )
                if (display.flow != FlowLevel.NONE) {
                    Icon(
                        painter = painterResource(display.flow.iconRes()),
                        contentDescription = null,
                        modifier = Modifier.size(10.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (display.visibleSymptoms.isNotEmpty() ||
                display.hiddenSymptomCount > 0 ||
                display.hasNote
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    display.visibleSymptoms.forEach { symptom ->
                        Icon(
                            painter = painterResource(symptom.iconRes()),
                            contentDescription = null,
                            modifier = Modifier.size(10.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (display.hiddenSymptomCount > 0) {
                        Text(
                            text = stringResource(
                                R.string.calendar_day_more_symptoms_short,
                                display.hiddenSymptomCount,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                        )
                    }
                    if (display.hasNote) {
                        Icon(
                            painter = painterResource(R.drawable.ic_note),
                            contentDescription = null,
                            modifier = Modifier.size(8.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarLegendSheet(onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.calendar_legend_title),
                style = MaterialTheme.typography.titleLarge,
            )
            LegendSectionTitle(R.string.calendar_legend_days_title)
            DayLegendRow(
                isLogged = true,
                label = stringResource(R.string.calendar_legend_logged),
            )
            DayLegendRow(
                isLogged = false,
                label = stringResource(R.string.calendar_legend_predicted),
            )
            LegendSectionTitle(R.string.calendar_phases_title)
            PhaseLegendRow(CyclePhase.MENSTRUAL)
            PhaseLegendRow(CyclePhase.FOLLICULAR)
            PhaseLegendRow(CyclePhase.MID_CYCLE)
            PhaseLegendRow(CyclePhase.LUTEAL)
            LegendSectionTitle(R.string.calendar_legend_flow_title)
            FlowLegendRow(FlowLevel.LIGHT)
            FlowLegendRow(FlowLevel.MEDIUM)
            FlowLegendRow(FlowLevel.HEAVY)
            Text(
                text = stringResource(R.string.calendar_legend_flow_none),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LegendSectionTitle(R.string.calendar_legend_symptoms_title)
            Symptom.entries.forEach { symptom ->
                SymptomLegendRow(symptom)
            }
            LegendSectionTitle(R.string.calendar_legend_note_title)
            NoteLegendRow()
            Text(
                text = stringResource(R.string.calendar_phases_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.home_estimate_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CalendarDayDetailsPanel(
    selectedDate: LocalDate?,
    selectedRecord: CycleRecord?,
    selectedDayLog: DayLog?,
    selectedPhase: CyclePhase?,
    selectedIsPredicted: Boolean,
    isToday: Boolean,
    onLogPeriod: (LocalDate) -> Unit,
    onEditPeriod: (CycleRecord) -> Unit,
    onAddDetails: (LocalDate) -> Unit,
    onRemoveDayRequested: (LocalDate) -> Unit,
    onDeletePeriodRequested: (CycleRecord) -> Unit,
    onClearSelection: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (selectedDate == null) {
                Text(
                    text = stringResource(R.string.calendar_details_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.calendar_details_empty),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                val locale = LocalConfiguration.current.locales[0]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = selectedDate.format(
                            DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale),
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    TextButton(onClick = onClearSelection) {
                        Text(stringResource(R.string.calendar_action_close))
                    }
                }

                val statusLabels = buildList {
                    selectedRecord?.let { record ->
                        val end = record.cycle.endDate?.takeIf { !it.isBefore(record.cycle.startDate) }
                        add(
                            if (end == null || end == record.cycle.startDate) {
                                stringResource(R.string.calendar_day_logged, record.cycle.startDate.formatForDisplay())
                            } else {
                                stringResource(
                                    R.string.calendar_day_logged_range,
                                    record.cycle.startDate.formatForDisplay(),
                                    end.formatForDisplay(),
                                )
                            }
                        )
                    }
                    if (selectedIsPredicted) {
                        add(stringResource(R.string.calendar_day_predicted))
                    }
                    selectedPhase?.let { phase ->
                        add(stringResource(R.string.calendar_day_phase, stringResource(phase.labelRes())))
                    }
                    if (isToday) {
                        add(stringResource(R.string.calendar_day_today))
                    }
                }
                if (statusLabels.isNotEmpty()) {
                    Text(
                        text = statusLabels.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                val hasLogData = selectedDayLog?.flow != FlowLevel.NONE ||
                    selectedDayLog?.symptoms?.isNotEmpty() == true ||
                    selectedDayLog?.note?.isNotBlank() == true
                if (selectedDayLog != null) {
                    selectedDayLog.flow?.let { flow ->
                        if (flow != FlowLevel.NONE) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    painter = painterResource(flow.iconRes()),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = stringResource(R.string.calendar_day_flow, stringResource(flow.labelRes())),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.calendar_details_symptoms_label),
                            style = MaterialTheme.typography.labelMedium,
                        )
                        val symptoms = Symptom.entries.filter { it in selectedDayLog.symptoms }
                        if (symptoms.isEmpty()) {
                            Text(
                                text = stringResource(R.string.day_log_flow_none),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            symptoms.forEach { symptom ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(symptom.iconRes()),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = stringResource(symptom.labelRes()),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    }
                    selectedDayLog.note?.let { note ->
                        if (note.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.calendar_details_note_label),
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Text(
                                text = note,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    if (!hasLogData) {
                        Text(
                            text = stringResource(R.string.calendar_details_no_data),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.calendar_details_no_data),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (selectedIsPredicted || selectedPhase != null) {
                    Text(
                        text = stringResource(R.string.home_estimate_disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    if (selectedRecord == null) {
                        TextButton(onClick = { onLogPeriod(selectedDate) }) {
                            Text(stringResource(R.string.calendar_action_log_period))
                        }
                        TextButton(onClick = { onAddDetails(selectedDate) }) {
                            Text(stringResource(R.string.calendar_action_add_details))
                        }
                    } else {
                        TextButton(onClick = { onEditPeriod(selectedRecord) }) {
                            Text(stringResource(R.string.calendar_action_edit_period))
                        }
                        TextButton(onClick = { onAddDetails(selectedDate) }) {
                            Text(stringResource(R.string.calendar_action_edit_details))
                        }
                        TextButton(
                            onClick = { onRemoveDayRequested(selectedDate) },
                        ) {
                            Text(
                                text = stringResource(R.string.calendar_action_remove_day),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        TextButton(
                            onClick = { onDeletePeriodRequested(selectedRecord) },
                        ) {
                            Text(
                                text = stringResource(R.string.calendar_action_delete_period),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendSectionTitle(@StringRes titleRes: Int) {
    Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun DayLegendRow(
    isLogged: Boolean,
    label: String,
) {
    val shape = RoundedCornerShape(6.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(shape)
                .background(
                    if (isLogged) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    },
                )
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
        ) {
            if (isLogged) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.primary, CircleShape),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun FlowLegendRow(flow: FlowLevel) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painter = painterResource(flow.iconRes()),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(flow.labelRes()),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun SymptomLegendRow(symptom: Symptom) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painter = painterResource(symptom.iconRes()),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(symptom.labelRes()),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun NoteLegendRow() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_note),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.calendar_legend_note),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun PhaseLegendRow(phase: CyclePhase) {
    val shape = RoundedCornerShape(6.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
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

@StringRes
private fun Symptom.labelRes(): Int = when (this) {
    Symptom.CRAMPS -> R.string.symptom_cramps
    Symptom.HEADACHE -> R.string.symptom_headache
    Symptom.FATIGUE -> R.string.symptom_fatigue
    Symptom.MOOD_CHANGES -> R.string.symptom_mood_changes
    Symptom.BLOATING -> R.string.symptom_bloating
    Symptom.BACK_PAIN -> R.string.symptom_back_pain
    Symptom.NAUSEA -> R.string.symptom_nausea
}

@StringRes
private fun FlowLevel.labelRes(): Int = when (this) {
    FlowLevel.NONE -> R.string.day_log_flow_none
    FlowLevel.LIGHT -> R.string.day_log_flow_light
    FlowLevel.MEDIUM -> R.string.day_log_flow_medium
    FlowLevel.HEAVY -> R.string.day_log_flow_heavy
}

@DrawableRes
private fun Symptom.iconRes(): Int = when (this) {
    Symptom.CRAMPS -> R.drawable.ic_symptom_cramps
    Symptom.HEADACHE -> R.drawable.ic_symptom_headache
    Symptom.FATIGUE -> R.drawable.ic_symptom_fatigue
    Symptom.MOOD_CHANGES -> R.drawable.ic_symptom_mood
    Symptom.BLOATING -> R.drawable.ic_symptom_bloating
    Symptom.BACK_PAIN -> R.drawable.ic_symptom_back_pain
    Symptom.NAUSEA -> R.drawable.ic_symptom_nausea
}

@DrawableRes
private fun FlowLevel.iconRes(): Int = when (this) {
    FlowLevel.NONE -> R.drawable.ic_flow_light
    FlowLevel.LIGHT -> R.drawable.ic_flow_light
    FlowLevel.MEDIUM -> R.drawable.ic_flow_medium
    FlowLevel.HEAVY -> R.drawable.ic_flow_heavy
}

private const val PAGER_CENTER_PAGE = Int.MAX_VALUE / 2
private val PAGER_ANCHOR_MONTH: YearMonth = YearMonth.of(2000, 1)

private fun dateAtOffset(
    offset: Offset,
    weeks: List<List<LocalDate?>>,
    width: Float,
    height: Float,
): LocalDate? {
    if (width <= 0f || height <= 0f) return null
    val col = (offset.x / width * 7).toInt().coerceIn(0, 6)
    val row = (offset.y / height * 6).toInt().coerceIn(0, 5)
    return weeks.getOrNull(row)?.getOrNull(col)
}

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
