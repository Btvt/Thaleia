package com.paper.thaleia.ui.calendar

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paper.thaleia.R
import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.domain.CALENDAR_EDGE_DELAY_MILLIS
import com.paper.thaleia.domain.CalendarDateRange
import com.paper.thaleia.domain.CalendarDayDisplay
import com.paper.thaleia.domain.CalendarDragEdge
import com.paper.thaleia.domain.CalendarRangeSelection
import com.paper.thaleia.domain.CalendarZoom
import com.paper.thaleia.domain.MonthDayMarks
import com.paper.thaleia.domain.calendarYearMonths
import com.paper.thaleia.domain.calendarWeekDates
import com.paper.thaleia.domain.calendarWeekNumber
import com.paper.thaleia.domain.calendarWeekStart
import com.paper.thaleia.domain.calendarWeekYear
import com.paper.thaleia.domain.calendarWeeksInYear
import com.paper.thaleia.domain.monthGridDates
import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.CycleDurationSettings
import com.paper.thaleia.domain.CyclePhase
import com.paper.thaleia.domain.DEFAULT_PREGNANCY_PHASE_END_WEEKS
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.LogCategory
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.domain.calendarDayDisplay
import com.paper.thaleia.domain.calendarDragEdge
import com.paper.thaleia.domain.calendarGridWeeks
import com.paper.thaleia.domain.dateAtCalendarOffset
import com.paper.thaleia.domain.monthDayMarks
import com.paper.thaleia.domain.pregnancyProgress
import com.paper.thaleia.ui.LocalCategoryOrder
import com.paper.thaleia.ui.PhaseDescriptionText
import com.paper.thaleia.ui.PregnancyPhaseDescriptionText
import com.paper.thaleia.ui.SectionHeader
import com.paper.thaleia.ui.core.QuickToastHost
import com.paper.thaleia.ui.core.SkinActionButton
import com.paper.thaleia.ui.core.SkinCalendarCell
import com.paper.thaleia.ui.core.SkinCalendarHeader
import com.paper.thaleia.ui.core.SkinPageScaffold
import com.paper.thaleia.ui.core.SkinPrimaryButton
import com.paper.thaleia.ui.core.SkinSectionTitle
import com.paper.thaleia.ui.codeRes
import com.paper.thaleia.ui.descriptionRes
import com.paper.thaleia.ui.dayedit.DayEditOutcome
import com.paper.thaleia.ui.formatForDisplay
import com.paper.thaleia.ui.formatWeightKgInput
import com.paper.thaleia.ui.iconRes
import com.paper.thaleia.ui.labelRes
import com.paper.thaleia.ui.phaseColor
import com.paper.thaleia.ui.theme.LocalSkin
import com.paper.thaleia.ui.toDayLog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withTimeoutOrNull
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun CalendarRoute(
    viewModel: CalendarViewModel,
    onEditDay: (LocalDate) -> Unit,
    onOpenHelp: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit = {},
    onOpenStatistics: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    initialMonth: YearMonth? = null,
    initialHighlight: CalendarDateRange? = null,
    dayEditOutcome: DayEditOutcome? = null,
    onDayEditOutcomeHandled: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) {
        if (initialMonth != null || initialHighlight != null) {
            viewModel.applyInitialHighlight(initialMonth, initialHighlight)
        }
        viewModel.refresh()
    }
    LaunchedEffect(dayEditOutcome) {
        if (dayEditOutcome != null) {
            viewModel.onDayEditOutcome(dayEditOutcome)
            onDayEditOutcomeHandled()
        }
    }
    DisposableEffect(Unit) {
        onDispose { viewModel.onScreenLeft() }
    }
    CalendarScreen(
        uiState = uiState,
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
        onEditDay = onEditDay,
        onOpenHelp = onOpenHelp,
        onOpenSettings = onOpenSettings,
        onOpenNotifications = onOpenNotifications,
        onOpenStatistics = onOpenStatistics,
        onOpenHistory = onOpenHistory,
        onConfirmLogRange = viewModel::confirmLogRange,
        onConfirmRemoveDay = viewModel::confirmRemoveDay,
        onConfirmRemovePeriod = viewModel::confirmRemovePeriod,
        onConfirmRemovePregnancy = viewModel::confirmRemovePregnancy,
        onTogglePeriodDay = viewModel::onTogglePeriodDay,
        onTogglePregnancyDay = viewModel::onTogglePregnancyDay,
        onUndo = viewModel::undoLastChange,
        onMessageHandled = viewModel::onMessageHandled,
        onSavedConfirmationShown = viewModel::onSavedConfirmationShown,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    uiState: CalendarUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onMonthSelected: (YearMonth) -> Unit,
    onRetry: () -> Unit,
    onDaySelected: (LocalDate) -> Unit,
    onRangeDragStart: (LocalDate) -> Unit,
    onRangeDragUpdate: (LocalDate) -> Unit,
    onRangeDragEnd: (Boolean) -> Unit,
    onRangeDragCancel: () -> Unit,
    onClearSelection: () -> Unit,
    onDismissDialog: () -> Unit,
    onEditDay: (LocalDate) -> Unit,
    onOpenHelp: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenHistory: () -> Unit = {},
    onConfirmLogRange: () -> Unit,
    onConfirmRemoveDay: () -> Unit,
    onConfirmRemovePeriod: () -> Unit,
    onConfirmRemovePregnancy: () -> Unit = {},
    onTogglePeriodDay: (Boolean) -> Unit,
    onTogglePregnancyDay: (Boolean) -> Unit = {},
    onUndo: () -> Unit,
    onMessageHandled: (CalendarMessage) -> Unit,
    onSavedConfirmationShown: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarMessage = uiState.message?.let { message ->
        when (message) {
            CalendarMessage.DAY_REMOVED -> stringResource(R.string.calendar_day_removed)
            CalendarMessage.DAY_MARKED -> stringResource(R.string.calendar_day_marked)
            CalendarMessage.DAY_DETAILS_DELETED -> stringResource(R.string.calendar_details_deleted)
            CalendarMessage.RANGE_LOGGED -> stringResource(R.string.calendar_range_logged)
            CalendarMessage.PERIOD_REMOVED -> stringResource(R.string.calendar_period_removed)
            CalendarMessage.PREGNANCY_REMOVED -> stringResource(R.string.calendar_pregnancy_removed)
            CalendarMessage.UNDO_DONE -> stringResource(R.string.calendar_undo_done)
            CalendarMessage.UNDO_FAILED -> stringResource(R.string.calendar_undo_failed)
            CalendarMessage.ACTION_FAILED -> stringResource(R.string.calendar_action_failed)
        }
    }
    val snackbarActionLabel = when (uiState.message) {
        CalendarMessage.DAY_REMOVED,
        CalendarMessage.DAY_MARKED,
        CalendarMessage.DAY_DETAILS_DELETED,
        CalendarMessage.PERIOD_REMOVED,
        CalendarMessage.PREGNANCY_REMOVED,
        -> stringResource(R.string.action_undo)
        else -> null
    }

    LaunchedEffect(uiState.message, snackbarMessage) {
        val message = uiState.message ?: return@LaunchedEffect
        val text = snackbarMessage ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = text,
            actionLabel = snackbarActionLabel,
            withDismissAction = snackbarActionLabel != null,
            duration = if (
                snackbarActionLabel != null &&
                message != CalendarMessage.DAY_MARKED &&
                message != CalendarMessage.DAY_REMOVED
            ) {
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

    SkinPageScaffold(
        title = stringResource(R.string.calendar_title),
        kicker = stringResource(R.string.appearance_preview_calendar),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        actions = {
            SkinActionButton(
                onClick = onOpenNotifications,
                contentDescription = stringResource(R.string.home_open_notifications),
                iconRes = LocalSkin.current.icons.notifications,
            )
            SkinActionButton(
                onClick = onOpenHelp,
                contentDescription = stringResource(R.string.home_open_help),
                iconRes = LocalSkin.current.icons.help,
            )
        },
        titleActions = {
            SkinActionButton(
                onClick = onOpenHistory,
                contentDescription = stringResource(R.string.cycle_history_title),
                iconRes = LocalSkin.current.icons.history,
            )
        },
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
                    onEditDay = onEditDay,
                    onTogglePeriodDay = onTogglePeriodDay,
                    onTogglePregnancyDay = onTogglePregnancyDay,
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
        onConfirmLogRange = onConfirmLogRange,
        onConfirmRemoveDay = onConfirmRemoveDay,
        onConfirmRemovePeriod = onConfirmRemovePeriod,
        onConfirmRemovePregnancy = onConfirmRemovePregnancy,
    )

    QuickToastHost(
        message = if (uiState.savedConfirmation) stringResource(R.string.toast_saved) else null,
        onDismiss = onSavedConfirmationShown,
    )
}

@Composable
private fun CalendarDialogs(
    dialog: CalendarDialog?,
    onDismiss: () -> Unit,
    onConfirmLogRange: () -> Unit,
    onConfirmRemoveDay: () -> Unit,
    onConfirmRemovePeriod: () -> Unit,
    onConfirmRemovePregnancy: () -> Unit,
) {
    when (dialog) {
        null -> Unit
        is CalendarDialog.RemovePeriodDay -> {
            val dateLabel = dialog.date.formatForDisplay()
            val period = dialog.period
            val isMultiDay = period.startDate != period.endDate
            val startLabel = period.startDate.formatForDisplay()
            val endLabel = period.endDate.formatForDisplay()
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.calendar_remove_dialog_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.calendar_remove_dialog_message, dateLabel))
                        if (isMultiDay) {
                            Text(
                                stringResource(
                                    R.string.calendar_remove_dialog_period,
                                    startLabel,
                                    endLabel,
                                ),
                            )
                        }
                    }
                },
                confirmButton = {
                    Column(horizontalAlignment = Alignment.End) {
                        TextButton(onClick = onConfirmRemoveDay) {
                            Text(stringResource(R.string.calendar_remove_this_day))
                        }
                        if (isMultiDay) {
                            TextButton(onClick = onConfirmRemovePeriod) {
                                Text(stringResource(R.string.calendar_remove_whole_period))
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
        is CalendarDialog.RemovePregnancy -> {
            val startLabel = dialog.range.startDate.formatForDisplay()
            val endLabel = dialog.range.endDate.formatForDisplay()
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.calendar_remove_pregnancy_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.calendar_remove_pregnancy_message))
                        Text(
                            stringResource(
                                R.string.calendar_remove_pregnancy_range,
                                startLabel,
                                endLabel,
                            ),
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = onConfirmRemovePregnancy) {
                        Text(
                            text = stringResource(R.string.calendar_remove_pregnancy_confirm),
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
                    }
                },
                confirmButton = {
                    TextButton(onClick = onConfirmLogRange) {
                        Text(stringResource(R.string.day_edit_save))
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
    onRangeDragEnd: (Boolean) -> Unit,
    onRangeDragCancel: () -> Unit,
    onClearSelection: () -> Unit,
    onEditDay: (LocalDate) -> Unit,
    onTogglePeriodDay: (Boolean) -> Unit,
    onTogglePregnancyDay: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    var zoom by rememberSaveable { mutableStateOf(CalendarZoom.MONTH) }
    var anchorEpochDay by rememberSaveable { mutableStateOf(uiState.month.atDay(1).toEpochDay()) }
    val anchorDate = LocalDate.ofEpochDay(anchorEpochDay)
    val monthLabel = when (zoom) {
        CalendarZoom.MONTH -> uiState.month.formatMonthYear(locale)
        CalendarZoom.WEEK -> {
            val weekStart = calendarWeekStart(anchorDate)
            stringResource(
                R.string.calendar_week_title,
                calendarWeekNumber(weekStart),
                calendarWeekYear(weekStart),
            )
        }
        CalendarZoom.YEAR -> stringResource(
            R.string.calendar_year_title,
            anchorDate.year,
        )
    }
    val weekMonthBanner = calendarWeekDates(calendarWeekStart(anchorDate))
        .map { YearMonth.from(it) }
        .distinct()
        .joinToString(" – ") { it.formatMonthYear(locale) }
    val selectMonthLabel = stringResource(R.string.calendar_select_month)
    val weekdays = DayOfWeek.MONDAY.value.let { first ->
        (0..6).map { offset ->
            DayOfWeek.of(((first - 1 + offset) % 7) + 1).getDisplayName(TextStyle.SHORT, locale)
        }
    }
    val cycles = remember(uiState.periods) { uiState.periods.map { it.cycle } }
    val selectedDate = uiState.selectedDate
    val selectedDayEntry = selectedDate?.let { uiState.dayEntries[it] }
    val selectedMonthMarks = remember(
        selectedDate,
        uiState.month,
        uiState.periods,
        uiState.estimatedNextStart,
        uiState.averagePeriodDurationDays,
        uiState.averageCycleLengthDays,
        uiState.cycleDurationSettings,
        uiState.isPaused,
        uiState.showFertileWindow,
        uiState.manualCyclePhase,
    ) {
        monthDayMarks(
            cycles = uiState.periods.map { it.cycle },
            estimatedNextStart = uiState.estimatedNextStart,
            averagePeriodDurationDays = uiState.averagePeriodDurationDays,
            month = selectedDate?.let { YearMonth.from(it) } ?: uiState.month,
            averageCycleLengthDays = uiState.averageCycleLengthDays,
            paused = uiState.isPaused,
            settings = uiState.cycleDurationSettings,
        ).let { marks ->
            if (uiState.showFertileWindow) marks else marks.copy(fertileDays = emptySet())
        }
    }
    val pregnancyRange = uiState.pregnancyRange
    val selectedIsMarkedPregnancy = uiState.pregnancyActive && selectedDayEntry?.isPregnancyDay == true
    val selectedIsPregnancy = selectedDate != null &&
        (pregnancyRange?.contains(selectedDate) == true || selectedIsMarkedPregnancy)
    val selectedIsPredicted = !selectedIsPregnancy && selectedDate != null && selectedDate in selectedMonthMarks.predictedDays
    val selectedPhase = if (selectedIsPregnancy) {
        null
    } else {
        selectedDate?.let { date ->
            if (date == uiState.today) {
                uiState.manualCyclePhase ?: selectedMonthMarks.phaseDays[date]
            } else {
                selectedMonthMarks.phaseDays[date]
            }
        }
    }
    val selectedPregnancyPhaseIndex = if (
        selectedIsPregnancy && uiState.pregnancyActive && selectedDate != null
    ) {
        pregnancyProgress(uiState.pregnancyState, selectedDate)?.phaseIndex
    } else {
        null
    }
    val pagerState = key(zoom) {
        rememberPagerState(
            initialPage = pageForZoom(zoom, anchorDate),
            pageCount = { Int.MAX_VALUE },
        )
    }
    var showLegend by rememberSaveable { mutableStateOf(false) }
    var showMonthPicker by rememberSaveable { mutableStateOf(false) }
    var pickerYear by rememberSaveable { mutableStateOf(uiState.month.year) }
    var pendingMonth by remember { mutableStateOf<YearMonth?>(null) }
    val scope = rememberCoroutineScope()
    val zoomAnimation = remember { Animatable(1f) }
    var zoomAnimatedOnce by remember { mutableStateOf(false) }
    LaunchedEffect(zoom) {
        if (!zoomAnimatedOnce) {
            zoomAnimatedOnce = true
            return@LaunchedEffect
        }
        zoomAnimation.snapTo(0f)
        zoomAnimation.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = ZOOM_TRANSITION_MILLIS,
                easing = FastOutSlowInEasing,
            ),
        )
    }
    var pickerInteraction by remember { mutableStateOf(0) }
    var dragEdge by remember { mutableStateOf(CalendarDragEdge.NONE) }
    var dragPaged by remember { mutableStateOf(false) }
    val latestWeeks by rememberUpdatedState(
        remember(uiState.month) { calendarGridWeeks(uiState.month) },
    )

    LaunchedEffect(showMonthPicker, pickerInteraction) {
        if (showMonthPicker) {
            delay(MONTH_PICKER_HIDE_MILLIS)
            showMonthPicker = false
        }
    }

    LaunchedEffect(dragEdge) {
        val edge = dragEdge
        if (edge == CalendarDragEdge.NONE) return@LaunchedEffect
        delay(CALENDAR_EDGE_DELAY_MILLIS)
        dragPaged = true
        dragEdge = CalendarDragEdge.NONE
        when (edge) {
            CalendarDragEdge.PREVIOUS -> if (zoom == CalendarZoom.WEEK) {
                val target = pagerState.currentPage - 1
                scope.launch { pagerState.scrollToPage(target) }
                onRangeDragUpdate(weekForPage(target).plusDays(6))
            } else {
                onPreviousMonth()
            }
            CalendarDragEdge.NEXT -> if (zoom == CalendarZoom.WEEK) {
                val target = pagerState.currentPage + 1
                scope.launch { pagerState.scrollToPage(target) }
                onRangeDragUpdate(weekForPage(target))
            } else {
                onNextMonth()
            }
            CalendarDragEdge.NONE -> Unit
        }
    }

    LaunchedEffect(pagerState) {
        var firstSettle = true
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                if (firstSettle) {
                    firstSettle = false
                    return@collect
                }
                anchorEpochDay = anchorDateForPage(zoom, page).toEpochDay()
                if (zoom == CalendarZoom.MONTH) onMonthSelected(monthForPage(page))
            }
    }
    LaunchedEffect(uiState.month, zoom) {
        if (zoom == CalendarZoom.MONTH) {
            val targetPage = pageForMonth(uiState.month)
            if (pagerState.currentPage != targetPage) {
                pagerState.animateScrollToPage(targetPage)
            }
        }
    }
    LaunchedEffect(uiState.month) {
        if (zoom != CalendarZoom.MONTH && YearMonth.from(anchorDate) != uiState.month) {
            anchorEpochDay = uiState.month.atDay(1).toEpochDay()
            scope.launch { pagerState.scrollToPage(pageForZoom(zoom, uiState.month.atDay(1))) }
        }
    }
    LaunchedEffect(pendingMonth) {
        val month = pendingMonth ?: return@LaunchedEffect
        delay(YEAR_SELECT_DELAY_MILLIS)
        anchorEpochDay = month.atDay(1).toEpochDay()
        onMonthSelected(month)
        pendingMonth = null
        zoom = CalendarZoom.MONTH
    }

    fun changeZoom(target: CalendarZoom) {
        if (target == zoom) return
        when (target) {
            CalendarZoom.WEEK -> {
                val selected = selectedDate?.takeIf { YearMonth.from(it) == YearMonth.from(anchorDate) }
                if (selected != null) anchorEpochDay = selected.toEpochDay()
            }
            CalendarZoom.MONTH -> onMonthSelected(YearMonth.from(anchorDate))
            CalendarZoom.YEAR -> {
                anchorEpochDay = YearMonth.of(anchorDate.year, 1).atDay(1).toEpochDay()
                onClearSelection()
            }
        }
        showMonthPicker = false
        pendingMonth = null
        zoom = target
    }
    val zoomInAction by rememberUpdatedState({ changeZoom(zoomedIn(zoom)) })
    val zoomOutAction by rememberUpdatedState({ changeZoom(zoomedOut(zoom)) })

    Column(
        modifier = modifier
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .pointerInput(Unit) {
                detectCalendarPinch(
                    onPinchIn = { zoomInAction() },
                    onPinchOut = { zoomOutAction() },
                )
            },
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        val previousAction: () -> Unit = if (zoom == CalendarZoom.MONTH) onPreviousMonth else {
            { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } }
        }
        val nextAction: () -> Unit = if (zoom == CalendarZoom.MONTH) onNextMonth else {
            { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } }
        }
        SkinCalendarHeader(
            monthLabel = monthLabel,
            onPreviousMonth = previousAction,
            onNextMonth = nextAction,
            onMonthClick = {
                showMonthPicker = !showMonthPicker
                pickerYear = anchorDate.year
                pickerInteraction++
            },
            onLegendClick = { showLegend = true },
            modifier = Modifier.fillMaxWidth(),
        )

        if (showMonthPicker) {
            CalendarTitlePicker(
                zoom = zoom,
                currentMonth = uiState.month,
                anchorDate = anchorDate,
                pickerYear = pickerYear,
                onPickerYearChange = { year ->
                    pickerInteraction++
                    pickerYear = year
                },
                onMonthSelected = { month ->
                    pickerInteraction++
                    showMonthPicker = false
                    onMonthSelected(month)
                },
                onWeekSelected = { monday ->
                    pickerInteraction++
                    showMonthPicker = false
                    anchorEpochDay = monday.toEpochDay()
                    onMonthSelected(YearMonth.from(monday))
                    scope.launch { pagerState.scrollToPage(pageForWeek(monday)) }
                },
                onYearSelected = { year ->
                    pickerInteraction++
                    showMonthPicker = false
                    val target = YearMonth.of(year, anchorDate.monthValue)
                    anchorEpochDay = target.atDay(1).toEpochDay()
                    onMonthSelected(target)
                    scope.launch { pagerState.scrollToPage(pageForYear(target)) }
                },
                onInteraction = { pickerInteraction++ },
            )
        }

        CalendarViewToggle(
            zoom = zoom,
            onZoomSelected = { target -> changeZoom(target) },
        )

        AnimatedVisibility(
            visible = zoom == CalendarZoom.WEEK,
            enter = fadeIn(tween(ZOOM_TRANSITION_MILLIS)) +
                expandVertically(tween(ZOOM_TRANSITION_MILLIS)),
            exit = fadeOut(tween(ZOOM_TRANSITION_EXIT_MILLIS)) +
                shrinkVertically(tween(ZOOM_TRANSITION_EXIT_MILLIS)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = weekMonthBanner,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            RoundedCornerShape(50),
                        )
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = zoom == CalendarZoom.MONTH || zoom == CalendarZoom.WEEK,
            enter = fadeIn(tween(ZOOM_TRANSITION_MILLIS)) +
                expandVertically(tween(ZOOM_TRANSITION_MILLIS)),
            exit = fadeOut(tween(ZOOM_TRANSITION_EXIT_MILLIS)) +
                shrinkVertically(tween(ZOOM_TRANSITION_EXIT_MILLIS)),
        ) {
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
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val progress = zoomAnimation.value
                    alpha = 0.25f + 0.75f * progress
                    val scale = 0.94f + 0.06f * progress
                    scaleX = scale
                    scaleY = scale
                }
                .then(
                    if (zoom == CalendarZoom.MONTH || zoom == CalendarZoom.WEEK) {
                        Modifier.pointerInput(zoom) {
                            var dragActive = false
                            fun dateAt(offset: Offset): LocalDate? {
                                val width = size.width.toFloat()
                                val height = size.height.toFloat()
                                return if (zoom == CalendarZoom.MONTH) {
                                    dateAtCalendarOffset(
                                        offsetX = offset.x,
                                        offsetY = offset.y,
                                        weeks = latestWeeks,
                                        width = width,
                                        height = height,
                                    )
                                } else {
                                    val col = (offset.x / width * 7).toInt().coerceIn(0, 6)
                                    val start = weekForPage(pagerState.currentPage)
                                    start.plusDays(col.toLong())
                                }
                            }
                            detectCalendarDrag(
                                onStart = { offset ->
                                    val date = dateAt(offset)
                                    if (date != null) {
                                        dragActive = true
                                        dragPaged = false
                                        onRangeDragStart(date)
                                        dragEdge = calendarDragEdge(offset.x, size.width.toFloat())
                                    }
                                    date != null
                                },
                                onDrag = { offset ->
                                    if (!dragActive) return@detectCalendarDrag
                                    dragEdge = if (dragPaged) {
                                        CalendarDragEdge.NONE
                                    } else {
                                        calendarDragEdge(offset.x, size.width.toFloat())
                                    }
                                    val date = dateAt(offset)
                                    if (date != null) onRangeDragUpdate(date)
                                },
                                onEnd = { moved ->
                                    if (dragActive) {
                                        dragActive = false
                                        dragPaged = false
                                        dragEdge = CalendarDragEdge.NONE
                                        onRangeDragEnd(moved)
                                    }
                                },
                                onCancel = {
                                    if (dragActive) {
                                        dragActive = false
                                        dragPaged = false
                                        dragEdge = CalendarDragEdge.NONE
                                        onRangeDragCancel()
                                    }
                                },
                            )
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth(),
                pageSpacing = 8.dp,
            ) { page ->
                when (zoom) {
                    CalendarZoom.MONTH -> CalendarMonthGrid(
                        month = monthForPage(page),
                        cycles = cycles,
                        today = uiState.today,
                        estimatedNextStart = uiState.estimatedNextStart,
                        averagePeriodDurationDays = uiState.averagePeriodDurationDays,
                        averageCycleLengthDays = uiState.averageCycleLengthDays,
                        cycleDurationSettings = uiState.cycleDurationSettings,
                        showCycleDayNumbers = uiState.showCycleDayNumbers,
                        manualCyclePhase = uiState.manualCyclePhase,
                        dayEntries = uiState.dayEntries,
                        onDaySelected = onDaySelected,
                        selectedDate = uiState.selectedDate,
                        rangeSelection = uiState.rangeSelection,
                        highlightRange = uiState.highlightRange,
                        isPaused = uiState.isPaused,
                        showFertileWindow = uiState.showFertileWindow,
                        pregnancyRange = pregnancyRange,
                        pregnancyActive = uiState.pregnancyActive,
                    )
                    CalendarZoom.WEEK -> CalendarWeekGrid(
                        weekStart = weekForPage(page),
                        cycles = cycles,
                        today = uiState.today,
                        estimatedNextStart = uiState.estimatedNextStart,
                        averagePeriodDurationDays = uiState.averagePeriodDurationDays,
                        averageCycleLengthDays = uiState.averageCycleLengthDays,
                        cycleDurationSettings = uiState.cycleDurationSettings,
                        showCycleDayNumbers = uiState.showCycleDayNumbers,
                        manualCyclePhase = uiState.manualCyclePhase,
                        dayEntries = uiState.dayEntries,
                        onDaySelected = onDaySelected,
                        selectedDate = uiState.selectedDate,
                        rangeSelection = uiState.rangeSelection,
                        highlightRange = uiState.highlightRange,
                        isPaused = uiState.isPaused,
                        showFertileWindow = uiState.showFertileWindow,
                        pregnancyRange = pregnancyRange,
                        pregnancyActive = uiState.pregnancyActive,
                    )
                    CalendarZoom.YEAR -> CalendarYearGrid(
                        year = yearForPage(page),
                        cycles = cycles,
                        today = uiState.today,
                        estimatedNextStart = uiState.estimatedNextStart,
                        averagePeriodDurationDays = uiState.averagePeriodDurationDays,
                        averageCycleLengthDays = uiState.averageCycleLengthDays,
                        cycleDurationSettings = uiState.cycleDurationSettings,
                        manualCyclePhase = uiState.manualCyclePhase,
                        dayEntries = uiState.dayEntries,
                        isPaused = uiState.isPaused,
                        showFertileWindow = uiState.showFertileWindow,
                        pregnancyRange = pregnancyRange,
                        pregnancyActive = uiState.pregnancyActive,
                        selectedMonth = pendingMonth,
                        onMonthSelected = { month -> pendingMonth = month },
                    )
                }
            }
        }

        CalendarDetailsZone(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            date = selectedDate,
            entry = selectedDayEntry,
            isPeriodDay = selectedDayEntry?.isPeriodDay == true ||
                (selectedDate != null && selectedDate in selectedMonthMarks.loggedDays),
            isPredicted = selectedIsPredicted,
            phase = selectedPhase,
            isPregnancyDay = selectedIsPregnancy,
            isPregnancyDayMarked = selectedIsMarkedPregnancy,
            pregnancyActive = uiState.pregnancyActive,
            pregnancyPhaseIndex = selectedPregnancyPhaseIndex,
            pregnancyEndWeeks = DEFAULT_PREGNANCY_PHASE_END_WEEKS,
            emptyHint = if (zoom == CalendarZoom.YEAR) {
                stringResource(R.string.calendar_select_month_hint)
            } else {
                stringResource(R.string.calendar_select_day_hint)
            },
            onAddDetails = { selectedDate?.let(onEditDay) },
            onTogglePeriodDay = onTogglePeriodDay,
            onTogglePregnancyDay = onTogglePregnancyDay,
        )
    }

    if (showLegend) {
        CalendarLegendSheet(
            showPregnancy = uiState.pregnancyActive,
            onDismiss = { showLegend = false },
        )
    }
}

@Composable
private fun CalendarDetailsZone(
    date: LocalDate?,
    entry: DayEntry?,
    isPeriodDay: Boolean,
    isPredicted: Boolean,
    phase: CyclePhase?,
    isPregnancyDay: Boolean = false,
    isPregnancyDayMarked: Boolean = false,
    pregnancyActive: Boolean = false,
    pregnancyPhaseIndex: Int? = null,
    pregnancyEndWeeks: List<Int> = emptyList(),
    emptyHint: String,
    onAddDetails: () -> Unit,
    onTogglePeriodDay: (Boolean) -> Unit,
    onTogglePregnancyDay: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        if (date == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = emptyHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            return@Column
        }

        val locale = LocalConfiguration.current.locales[0]
        val flow = entry?.flowLevel?.takeUnless { it == FlowLevel.NONE }
        val entryLabels = entry?.labels.orEmpty()
        val weight = entry?.weightKg
        val note = entry?.note?.takeIf { it.isNotBlank() }
        val visibleCategories = LocalCategoryOrder.current

        Column(
                            modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 1.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
            SkinSectionTitle(
                title = date.format(
                    DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale),
                ),
            )

            if (isPregnancyDay) {
                Text(
                    text = stringResource(R.string.calendar_day_pregnancy),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                pregnancyPhaseIndex?.let { phaseIndex ->
                    PregnancyPhaseDescriptionText(
                        phaseIndex = phaseIndex,
                        endWeeks = pregnancyEndWeeks,
                    )
                }
            }

            if (isPredicted) {
                Text(
                    text = stringResource(R.string.calendar_details_estimate),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            phase?.let { selectedPhase ->
                Text(
                    text = stringResource(
                        R.string.calendar_day_phase,
                        stringResource(selectedPhase.labelRes()),
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
                PhaseDescriptionText(selectedPhase.descriptionRes())
            }

            if (LogCategory.FLOW in visibleCategories) flow?.let { flowLevel ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        painter = painterResource(flowLevel.iconRes()),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(
                            R.string.calendar_day_flow,
                            stringResource(flowLevel.labelRes()),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            if (entryLabels.isNotEmpty()) {
                LocalCategoryOrder.current
                    .filter { it != LogCategory.WEIGHT }
                    .forEach { category ->
                        val categoryLabels = LogLabel.inCategory(category)
                            .filter { it in entryLabels }
                        if (categoryLabels.isNotEmpty()) {
                            SkinSectionTitle(title = stringResource(category.labelRes()))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                categoryLabels.forEach { label ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            painter = painterResource(label.iconRes()),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = stringResource(label.labelRes()),
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                    }
                                }
                            }
                        }
                    }
            }

            if (LogCategory.WEIGHT in visibleCategories) weight?.let { weightKg ->
                SkinSectionTitle(title = stringResource(R.string.log_category_weight))
                Text(
                    text = stringResource(
                        R.string.home_today_weight_summary,
                        formatWeightKgInput(weightKg),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            note?.let { noteText ->
                SkinSectionTitle(title = stringResource(R.string.calendar_details_note_label))
                Text(
                    text = noteText,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val periodDayLabel = stringResource(R.string.day_edit_period_day)
            val pregnancyDayLabel = stringResource(R.string.calendar_day_pregnancy)
            if (pregnancyActive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DayToggleCell(
                        label = periodDayLabel,
                        checked = isPeriodDay,
                        onCheckedChange = onTogglePeriodDay,
                        modifier = Modifier.weight(1f),
                    )
                    DayToggleCell(
                        label = pregnancyDayLabel,
                        checked = isPregnancyDayMarked,
                        onCheckedChange = onTogglePregnancyDay,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                DayToggleCell(
                    label = periodDayLabel,
                    checked = isPeriodDay,
                    onCheckedChange = onTogglePeriodDay,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SkinPrimaryButton(
                onClick = onAddDetails,
                compact = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
            ) {
                Icon(
                    painter = painterResource(LocalSkin.current.icons.add),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.day_sheet_add_or_edit),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

/** Compact label and switch cell so both day toggles can share one row. */
@Composable
private fun DayToggleCell(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.semantics {
                contentDescription = label
            },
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
    cycleDurationSettings: CycleDurationSettings,
    showCycleDayNumbers: Boolean,
    manualCyclePhase: CyclePhase? = null,
    dayEntries: Map<LocalDate, DayEntry>,
    onDaySelected: (LocalDate) -> Unit,
    selectedDate: LocalDate?,
    rangeSelection: CalendarRangeSelection?,
    highlightRange: CalendarDateRange?,
    isPaused: Boolean,
    showFertileWindow: Boolean = true,
    pregnancyRange: ClosedRange<LocalDate>? = null,
    pregnancyActive: Boolean = false,
) {
    val weeks = remember(month) { calendarGridWeeks(month) }
    val marks = remember(
        month,
        cycles,
        estimatedNextStart,
        averagePeriodDurationDays,
        averageCycleLengthDays,
        cycleDurationSettings,
        isPaused,
        showFertileWindow,
    ) {
        monthDayMarks(
            cycles = cycles,
            estimatedNextStart = estimatedNextStart,
            averagePeriodDurationDays = averagePeriodDurationDays,
            month = month,
            averageCycleLengthDays = averageCycleLengthDays,
            paused = isPaused,
            settings = cycleDurationSettings,
        ).let { marks ->
            if (showFertileWindow) marks else marks.copy(fertileDays = emptySet())
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        weeks.forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    Box(modifier = Modifier.weight(1f)) {
                        if (date != null) {
                            val isPregnancyDay = pregnancyRange?.contains(date) == true ||
                                (pregnancyActive && dayEntries[date]?.isPregnancyDay == true)
                            val isFertile = !isPregnancyDay && date in marks.fertileDays
                            SkinDayCell(
                                date = date,
                                phase = if (isPregnancyDay) {
                                    null
                                } else if (date == today) {
                                    manualCyclePhase ?: marks.phaseDays[date]
                                } else {
                                    marks.phaseDays[date]
                                },
                                isToday = date == today,
                                isLogged = date in marks.loggedDays,
                                isPredicted = !isPregnancyDay && date in marks.predictedDays,
                                cycleDayNumber = if (isPregnancyDay) null else marks.cycleDayNumbers[date],
                                showCycleDayNumber = showCycleDayNumbers && !isPregnancyDay,
                                isHighlighted = highlightRange != null && date in highlightRange,
                                isPregnancyDay = isPregnancyDay,
                                display = calendarDayDisplay(
                                    dayLog = dayEntries[date]?.toDayLog(),
                                    inFertileWindow = isFertile,
                                ),
                                selectedDate = selectedDate,
                                rangeSelection = rangeSelection,
                                onClick = { onDaySelected(date) },
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.2f),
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
    cycleDayNumber: Int?,
    showCycleDayNumber: Boolean,
    isHighlighted: Boolean,
    isPregnancyDay: Boolean = false,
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
        isHighlighted -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
        isLogged -> MaterialTheme.colorScheme.primaryContainer
        isPredicted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        phase != null -> phaseColor(phase)
        else -> Color.Transparent
    }
    val borderWidth = if (inRange || isSelected || isToday || isHighlighted) 2.dp else 0.dp
    val borderColor = when {
        inRange -> MaterialTheme.colorScheme.tertiary
        isSelected || isToday -> MaterialTheme.colorScheme.primary
        isHighlighted -> MaterialTheme.colorScheme.secondary
        else -> Color.Transparent
    }
    val dragIndicatorColor = if (inRange) {
        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
    } else {
        Color.Transparent
    }

    val todayLabel = if (isToday) stringResource(R.string.calendar_day_today) else null
    val loggedLabel = if (isLogged) stringResource(R.string.calendar_day_logged) else null
    val predictedLabel = if (isPredicted) stringResource(R.string.calendar_day_predicted) else null
    val fertileLabel = if (display.inFertileWindow) stringResource(R.string.calendar_day_fertile) else null
    val highlightedLabel = if (isHighlighted) stringResource(R.string.calendar_day_highlighted) else null
    val pregnancyLabel = if (isPregnancyDay) stringResource(R.string.calendar_day_pregnancy) else null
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
    val symptomLabels = display.visibleLabels.map { label ->
        stringResource(
            R.string.calendar_day_symptom,
            stringResource(label.labelRes()),
        )
    }
    val hiddenSymptomsLabel = if (display.hiddenLabelCount > 0) {
        pluralStringResource(
            R.plurals.calendar_day_more_symptoms,
            display.hiddenLabelCount,
            display.hiddenLabelCount,
        )
    } else {
        null
    }
    val noteLabel = if (display.hasNote) {
        stringResource(R.string.calendar_day_note)
    } else {
        null
    }
    val cycleDayLabel = if (showCycleDayNumber && cycleDayNumber != null) {
        stringResource(R.string.calendar_day_cycle_day, cycleDayNumber)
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
        fertileLabel?.let { add(it) }
        highlightedLabel?.let { add(it) }
        pregnancyLabel?.let { add(it) }
        phaseDescription?.let { add(it) }
        flowLabel?.let { add(it) }
        addAll(symptomLabels)
        hiddenSymptomsLabel?.let { add(it) }
        noteLabel?.let { add(it) }
        cycleDayLabel?.let { add(it) }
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
        if (inRange) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(dragIndicatorColor),
            )
        }

        if (showCycleDayNumber && cycleDayNumber != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(1.dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = cycleDayNumber.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.sp,
                        lineHeight = 8.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        } else if (isLogged) {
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
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 3.dp),
            )
        }
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isToday || isLogged) FontWeight.Bold else FontWeight.Normal,
            textDecoration = if (isToday) TextDecoration.Underline else null,
            modifier = Modifier.align(Alignment.Center),
        )
        if (display.flow != FlowLevel.NONE ||
            display.hasNote ||
            display.inFertileWindow ||
            display.visibleLabels.isNotEmpty() ||
            display.hiddenLabelCount > 0
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 2.dp, end = 2.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(1.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                    if (display.flow != FlowLevel.NONE) {
                        Icon(
                            painter = painterResource(display.flow.iconRes()),
                            contentDescription = null,
                            modifier = Modifier.size(10.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (display.hasNote) {
                        Icon(
                            painter = painterResource(LocalSkin.current.icons.note),
                            contentDescription = null,
                            modifier = Modifier.size(8.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    display.visibleLabels.forEach { label ->
                        Icon(
                            painter = painterResource(label.iconRes()),
                            contentDescription = null,
                            modifier = Modifier.size(10.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (display.inFertileWindow) {
                        Icon(
                            painter = painterResource(LocalSkin.current.icons.fertile),
                            contentDescription = null,
                            modifier = Modifier.size(9.dp),
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    if (display.hiddenLabelCount > 0) {
                        Text(
                            text = stringResource(R.string.calendar_day_more_symptoms_short),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                        )
                    }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarLegendSheet(
    showPregnancy: Boolean = false,
    onDismiss: () -> Unit,
) {
    val visibleCategories = LocalCategoryOrder.current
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
            FertileLegendRow()
            if (showPregnancy) PregnancyLegendRow()
            LegendSectionTitle(R.string.calendar_phases_title)
            PhaseLegendRow(CyclePhase.MENSTRUAL)
            PhaseLegendRow(CyclePhase.FOLLICULAR)
            PhaseLegendRow(CyclePhase.OVULATORY)
            PhaseLegendRow(CyclePhase.LUTEAL)
            if (LogCategory.FLOW in visibleCategories) {
                LegendSectionTitle(R.string.calendar_legend_flow_title)
                FlowLegendRow(FlowLevel.LIGHT)
                FlowLegendRow(FlowLevel.MEDIUM)
                FlowLegendRow(FlowLevel.HEAVY)
                Text(
                    text = stringResource(R.string.calendar_legend_flow_none),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LocalCategoryOrder.current
                .filter { it != LogCategory.FLOW && it != LogCategory.WEIGHT }
                .forEach { category ->
                val labels = LogLabel.inCategory(category)
                if (labels.isNotEmpty()) {
                    LegendSectionTitle(category.labelRes())
                    val scaleLabels = labels.filter { it.scaleValue != null }
                    if (scaleLabels.isNotEmpty()) {
                        SymptomLegendRow(
                            label = scaleLabels.first(),
                            text = stringResource(R.string.log_label_scale_range),
                        )
                        labels.filter { it.scaleValue == null }
                            .forEach { label -> SymptomLegendRow(label) }
                    } else {
                        labels.forEach { label -> SymptomLegendRow(label) }
                    }
                }
            }
            LegendSectionTitle(R.string.calendar_legend_note_title)
            NoteLegendRow()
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
private fun FertileLegendRow() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painter = painterResource(LocalSkin.current.icons.fertile),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.secondary,
        )
        Text(
            text = stringResource(R.string.calendar_legend_fertile),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun PregnancyLegendRow() {
    val shape = RoundedCornerShape(6.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
        )
        Text(
            text = stringResource(R.string.calendar_legend_pregnancy),
            style = MaterialTheme.typography.bodySmall,
        )
    }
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
private fun SymptomLegendRow(label: LogLabel, text: String? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painter = painterResource(label.iconRes()),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = text ?: stringResource(label.labelRes()),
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
            painter = painterResource(LocalSkin.current.icons.note),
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
private fun CalendarTitlePicker(
    zoom: CalendarZoom,
    currentMonth: YearMonth,
    anchorDate: LocalDate,
    pickerYear: Int,
    onPickerYearChange: (Int) -> Unit,
    onMonthSelected: (YearMonth) -> Unit,
    onWeekSelected: (LocalDate) -> Unit,
    onYearSelected: (Int) -> Unit,
    onInteraction: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val years = remember { (PICKER_YEAR_RANGE.first..PICKER_YEAR_RANGE.last).toList() }
    val selectedYear = if (zoom == CalendarZoom.MONTH) currentMonth.year else pickerYear
    val yearListState = rememberLazyListState(
        initialFirstVisibleItemIndex = (selectedYear - PICKER_YEAR_RANGE.first - 1)
            .coerceIn(0, years.lastIndex),
    )
    LaunchedEffect(yearListState) {
        snapshotFlow { yearListState.isScrollInProgress }.collect { scrolling ->
            if (scrolling) onInteraction()
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .height(168.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (zoom) {
            CalendarZoom.MONTH -> {
                val currentMonthIndex = currentMonth.monthValue - 1
                val monthListState = rememberLazyListState(
                    initialFirstVisibleItemIndex = (currentMonthIndex - 1).coerceAtLeast(0),
                )
                LaunchedEffect(monthListState) {
                    snapshotFlow { monthListState.isScrollInProgress }.collect { scrolling ->
                        if (scrolling) onInteraction()
                    }
                }
                PickerListColumn(
                    state = monthListState,
                    modifier = Modifier.weight(1f),
                ) {
                    itemsIndexed(Month.entries) { _, month ->
                        PickerItem(
                            label = month.getDisplayName(TextStyle.FULL, locale),
                            selected = month.value == currentMonth.monthValue,
                            onClick = {
                                onInteraction()
                                onMonthSelected(YearMonth.of(currentMonth.year, month.value))
                            },
                        )
                    }
                }
            }
            CalendarZoom.WEEK -> {
                val weeks = remember(pickerYear) { calendarWeeksInYear(pickerYear) }
                val currentMonday = calendarWeekStart(anchorDate)
                val currentWeekIndex = weeks.indexOf(currentMonday).coerceAtLeast(0)
                key(pickerYear) {
                    val weekListState = rememberLazyListState(
                        initialFirstVisibleItemIndex = (currentWeekIndex - 1).coerceAtLeast(0),
                    )
                    LaunchedEffect(weekListState) {
                        snapshotFlow { weekListState.isScrollInProgress }.collect { scrolling ->
                            if (scrolling) onInteraction()
                        }
                    }
                    PickerListColumn(
                        state = weekListState,
                        modifier = Modifier.weight(1f),
                    ) {
                        itemsIndexed(weeks) { index, monday ->
                            PickerItem(
                                label = stringResource(
                                    R.string.calendar_week_picker_item,
                                    index + 1,
                                ),
                                selected = monday == currentMonday &&
                                    calendarWeekYear(anchorDate) == pickerYear,
                                onClick = {
                                    onInteraction()
                                    onWeekSelected(monday)
                                },
                            )
                        }
                    }
                }
            }
            CalendarZoom.YEAR -> Unit
        }
        PickerListColumn(
            state = yearListState,
            modifier = Modifier.weight(1f),
        ) {
            items(years) { year ->
                PickerItem(
                    label = year.toString(),
                    selected = year == selectedYear,
                    onClick = {
                        onInteraction()
                        when (zoom) {
                            CalendarZoom.MONTH ->
                                onMonthSelected(YearMonth.of(year, currentMonth.monthValue))
                            CalendarZoom.WEEK -> onPickerYearChange(year)
                            CalendarZoom.YEAR -> onYearSelected(year)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun PickerListColumn(
    state: LazyListState,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    LazyColumn(
        state = state,
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        content = content,
    )
}

@Composable
private fun CalendarWeekGrid(
    weekStart: LocalDate,
    cycles: List<Cycle>,
    today: LocalDate,
    estimatedNextStart: LocalDate?,
    averagePeriodDurationDays: Int?,
    averageCycleLengthDays: Int?,
    cycleDurationSettings: CycleDurationSettings,
    showCycleDayNumbers: Boolean,
    manualCyclePhase: CyclePhase? = null,
    dayEntries: Map<LocalDate, DayEntry>,
    onDaySelected: (LocalDate) -> Unit,
    selectedDate: LocalDate?,
    rangeSelection: CalendarRangeSelection?,
    highlightRange: CalendarDateRange?,
    isPaused: Boolean,
    showFertileWindow: Boolean = true,
    pregnancyRange: ClosedRange<LocalDate>? = null,
    pregnancyActive: Boolean = false,
) {
    val dates = remember(weekStart) { calendarWeekDates(weekStart) }
    val months = remember(weekStart) { dates.map { YearMonth.from(it) }.distinct() }
    val marksByMonth = remember(
        months,
        cycles,
        estimatedNextStart,
        averagePeriodDurationDays,
        averageCycleLengthDays,
        cycleDurationSettings,
        isPaused,
        showFertileWindow,
    ) {
        months.associateWith { month ->
            monthDayMarks(
                cycles = cycles,
                estimatedNextStart = estimatedNextStart,
                averagePeriodDurationDays = averagePeriodDurationDays,
                month = month,
                averageCycleLengthDays = averageCycleLengthDays,
                paused = isPaused,
                settings = cycleDurationSettings,
            ).let { marks -> if (showFertileWindow) marks else marks.copy(fertileDays = emptySet()) }
        }
    }
    Row(modifier = Modifier.fillMaxWidth()) {
        dates.forEach { date ->
            val marks = marksByMonth[YearMonth.from(date)] ?: return@forEach
            Box(modifier = Modifier.weight(1f)) {
                val isPregnancyDay = pregnancyRange?.contains(date) == true ||
                    (pregnancyActive && dayEntries[date]?.isPregnancyDay == true)
                val isFertile = !isPregnancyDay && date in marks.fertileDays
                SkinDayCell(
                    date = date,
                    phase = if (isPregnancyDay) {
                        null
                    } else if (date == today) {
                        manualCyclePhase ?: marks.phaseDays[date]
                    } else {
                        marks.phaseDays[date]
                    },
                    isToday = date == today,
                    isLogged = date in marks.loggedDays,
                    isPredicted = !isPregnancyDay && date in marks.predictedDays,
                    cycleDayNumber = if (isPregnancyDay) null else marks.cycleDayNumbers[date],
                    showCycleDayNumber = showCycleDayNumbers && !isPregnancyDay,
                    isHighlighted = highlightRange != null && date in highlightRange,
                    isPregnancyDay = isPregnancyDay,
                    display = calendarDayDisplay(
                        dayLog = dayEntries[date]?.toDayLog(),
                        inFertileWindow = isFertile,
                        maxVisibleLabels = WEEK_MAX_VISIBLE_CALENDAR_LABELS,
                    ),
                    selectedDate = selectedDate,
                    rangeSelection = rangeSelection,
                    aspectRatio = WEEK_CELL_ASPECT_RATIO,
                    iconSize = WEEK_ICON_SIZE,
                    wrapLabels = true,
                    onClick = { onDaySelected(date) },
                )
            }
        }
    }
}

@Composable
private fun CalendarYearGrid(
    year: Int,
    cycles: List<Cycle>,
    today: LocalDate,
    estimatedNextStart: LocalDate?,
    averagePeriodDurationDays: Int?,
    averageCycleLengthDays: Int?,
    cycleDurationSettings: CycleDurationSettings,
    manualCyclePhase: CyclePhase?,
    dayEntries: Map<LocalDate, DayEntry>,
    isPaused: Boolean,
    showFertileWindow: Boolean,
    pregnancyRange: ClosedRange<LocalDate>?,
    pregnancyActive: Boolean,
    selectedMonth: YearMonth?,
    onMonthSelected: (YearMonth) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val months = remember(year) { calendarYearMonths(year) }
    val marksByMonth = remember(
        months,
        cycles,
        estimatedNextStart,
        averagePeriodDurationDays,
        averageCycleLengthDays,
        cycleDurationSettings,
        isPaused,
        showFertileWindow,
    ) {
        months.associateWith { month ->
            monthDayMarks(
                cycles = cycles,
                estimatedNextStart = estimatedNextStart,
                averagePeriodDurationDays = averagePeriodDurationDays,
                month = month,
                averageCycleLengthDays = averageCycleLengthDays,
                paused = isPaused,
                settings = cycleDurationSettings,
            ).let { marks -> if (showFertileWindow) marks else marks.copy(fertileDays = emptySet()) }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        months.chunked(4).forEach { rowMonths ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowMonths.forEach { month ->
                    val marks = marksByMonth.getValue(month)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .clickable { onMonthSelected(month) }
                                .semantics {
                                    contentDescription = month.formatMonthYear(locale)
                                },
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(3.dp),
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                            ) {
                                monthGridDates(month).chunked(7).forEach { week ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(1.dp),
                                    ) {
                                        week.forEach { date ->
                                            val color = if (date == null) {
                                                Color.Transparent
                                            } else {
                                                val isPregnancyDay = pregnancyRange?.contains(date) == true ||
                                                    (pregnancyActive && dayEntries[date]?.isPregnancyDay == true)
                                                miniMonthDayColor(
                                                    date = date,
                                                    marks = marks,
                                                    today = today,
                                                    manualCyclePhase = manualCyclePhase,
                                                    isPregnancyDay = isPregnancyDay,
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(1.dp))
                                                    .background(color),
                                            )
                                        }
                                    }
                                }
                            }
                            if (selectedMonth == month) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.White.copy(alpha = 0.45f)),
                                )
                            }
                        }
                        Text(
                            text = month.month.getDisplayName(TextStyle.SHORT, locale),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun miniMonthDayColor(
    date: LocalDate,
    marks: MonthDayMarks,
    today: LocalDate,
    manualCyclePhase: CyclePhase?,
    isPregnancyDay: Boolean = false,
): Color {
    val phase = if (date == today) {
        manualCyclePhase ?: marks.phaseDays[date]
    } else {
        marks.phaseDays[date]
    }
    return when {
        isPregnancyDay -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
        date in marks.loggedDays -> MaterialTheme.colorScheme.primary
        date in marks.predictedDays -> MaterialTheme.colorScheme.primaryContainer
        date in marks.fertileDays -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
        phase != null -> phaseColor(phase)
        else -> Color.Transparent
    }
}

/** Detects a two-finger pinch before the pager consumes the gesture. */
private suspend fun PointerInputScope.detectCalendarPinch(
    onPinchIn: () -> Unit,
    onPinchOut: () -> Unit,
) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var previousDistance = 0f
        var active = false
        var pressed = true
        while (pressed) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val downPointers = event.changes.filter { it.pressed }
            pressed = downPointers.isNotEmpty()
            if (downPointers.size < 2) {
                active = false
                previousDistance = 0f
                continue
            }
            val distance = (downPointers[0].position - downPointers[1].position).getDistance()
            if (!active || previousDistance <= 0f) {
                active = true
                previousDistance = distance
                continue
            }
            val ratio = distance / previousDistance
            if (ratio > PINCH_ZOOM_THRESHOLD) {
                downPointers.forEach { it.consume() }
                onPinchIn()
                break
            }
            if (ratio < 1f / PINCH_ZOOM_THRESHOLD) {
                downPointers.forEach { it.consume() }
                onPinchOut()
                break
            }
        }
    }
}

@Composable
private fun CalendarViewToggle(
    zoom: CalendarZoom,
    onZoomSelected: (CalendarZoom) -> Unit,
) {
    val options = listOf(
        CalendarZoom.YEAR to R.string.calendar_zoom_year,
        CalendarZoom.MONTH to R.string.calendar_zoom_month,
        CalendarZoom.WEEK to R.string.calendar_zoom_week,
    )
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .height(34.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), shape)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEach { (target, labelRes) ->
            val selected = zoom == target
            val itemBackground by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color.Transparent
                },
                animationSpec = tween(ZOOM_TRANSITION_MILLIS),
                label = "zoomToggleBackground",
            )
            val itemColor by animateColorAsState(
                targetValue = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(ZOOM_TRANSITION_MILLIS),
                label = "zoomToggleColor",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(shape)
                    .background(itemBackground)
                    .clickable { onZoomSelected(target) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = itemColor,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PickerItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val background = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        Color.Transparent
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Text(
        text = label,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        color = contentColor,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    )
}

private const val PAGER_CENTER_PAGE = Int.MAX_VALUE / 2
private const val MONTH_PICKER_HIDE_MILLIS = 4_000L
private const val YEAR_SELECT_DELAY_MILLIS = 180L
private const val ZOOM_TRANSITION_MILLIS = 240
private const val ZOOM_TRANSITION_EXIT_MILLIS = 140
private const val WEEK_MAX_VISIBLE_CALENDAR_LABELS = 5
private const val WEEK_CELL_ASPECT_RATIO = 0.85f
private val WEEK_ICON_SIZE = 11.dp
private const val PINCH_ZOOM_THRESHOLD = 1.2f
private val PICKER_YEAR_RANGE = 1900..2100
private val PAGER_ANCHOR_MONTH: YearMonth = YearMonth.of(2000, 1)
private val PAGER_ANCHOR_WEEK: LocalDate = LocalDate.of(2000, 1, 3)
private val PAGER_ANCHOR_YEAR: YearMonth = YearMonth.of(2000, 1)

/**
 * Long-press drag detector that runs before children see pointer events, so the
 * pager and day clicks do not steal a drag selection. Short taps and swipes are
 * left untouched. Returns whether the drag started on a real day.
 */
private suspend fun PointerInputScope.detectCalendarDrag(
    onStart: (Offset) -> Boolean,
    onDrag: (Offset) -> Unit,
    onEnd: (Boolean) -> Unit,
    onCancel: () -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val longPressed = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            var cancelled = false
            while (!cancelled) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id }
                cancelled = change == null || !change.pressed ||
                    (change.position - down.position).getDistance() > viewConfiguration.touchSlop
            }
            false
        } ?: true
        if (!longPressed) return@awaitEachGesture
        if (!onStart(down.position)) return@awaitEachGesture
        down.consume()
        var moved = false

        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id }
            if (change == null) {
                onCancel()
                break
            }
            change.consume()
            if (!change.pressed) {
                onEnd(moved)
                break
            }
            if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                moved = true
            }
            onDrag(change.position)
        }
    }
}

@Composable
private fun SkinDayCell(
    date: LocalDate,
    phase: CyclePhase?,
    isToday: Boolean,
    isLogged: Boolean,
    isPredicted: Boolean,
    cycleDayNumber: Int?,
    showCycleDayNumber: Boolean,
    isHighlighted: Boolean,
    isPregnancyDay: Boolean = false,
    display: CalendarDayDisplay,
    selectedDate: LocalDate?,
    rangeSelection: CalendarRangeSelection?,
    aspectRatio: Float = 1.2f,
    iconSize: Dp = 10.dp,
    wrapLabels: Boolean = false,
    onClick: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val visibleCategories = LocalCategoryOrder.current
    val dateLabel = date.format(
        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale),
    )
    val inRange = rangeSelection != null && date in rangeSelection
    val isRangeStart = rangeSelection != null && date == rangeSelection.startDate
    val isRangeEnd = rangeSelection != null && date == rangeSelection.endDate
    val isSelected = date == selectedDate
    val todayLabel = if (isToday) stringResource(R.string.calendar_day_today) else null
    val loggedLabel = if (isLogged) stringResource(R.string.calendar_day_logged) else null
    val predictedLabel = if (isPredicted) stringResource(R.string.calendar_day_predicted) else null
    val fertileLabel = if (display.inFertileWindow) stringResource(R.string.calendar_day_fertile) else null
    val highlightedLabel = if (isHighlighted) stringResource(R.string.calendar_day_highlighted) else null
    val pregnancyLabel = if (isPregnancyDay) stringResource(R.string.calendar_day_pregnancy) else null
    val phaseLabel = if (phase != null) stringResource(phase.labelRes()) else null
    val phaseDescription = if (phaseLabel != null) {
        stringResource(R.string.calendar_day_phase, phaseLabel)
    } else {
        null
    }
    val displayedLabels = display.visibleLabels.filter { it.category in visibleCategories }
    val flowLabel = if (display.flow != FlowLevel.NONE && LogCategory.FLOW in visibleCategories) {
        stringResource(R.string.calendar_day_flow, stringResource(display.flow.labelRes()))
    } else {
        null
    }
    val symptomLabels = displayedLabels.map { label ->
        stringResource(R.string.calendar_day_symptom, stringResource(label.labelRes()))
    }
    val hiddenCount = display.hiddenLabelCount + (display.visibleLabels.size - displayedLabels.size)
    val hiddenSymptomsLabel = if (hiddenCount > 0) {
        pluralStringResource(
            R.plurals.calendar_day_more_symptoms,
            hiddenCount,
            hiddenCount,
        )
    } else {
        null
    }
    val noteLabel = if (display.hasNote) stringResource(R.string.calendar_day_note) else null
    val cycleDayLabel = if (showCycleDayNumber && cycleDayNumber != null) {
        stringResource(R.string.calendar_day_cycle_day, cycleDayNumber)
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
        fertileLabel?.let { add(it) }
        highlightedLabel?.let { add(it) }
        pregnancyLabel?.let { add(it) }
        phaseDescription?.let { add(it) }
        flowLabel?.let { add(it) }
        addAll(symptomLabels)
        hiddenSymptomsLabel?.let { add(it) }
        noteLabel?.let { add(it) }
        cycleDayLabel?.let { add(it) }
        selectionLabel?.let { add(it) }
    }.joinToString(", ")
    SkinCalendarCell(
        date = date,
        phase = phase,
        isToday = isToday,
        isLogged = isLogged,
        isPredicted = isPredicted,
        cycleDayNumber = cycleDayNumber,
        showCycleDayNumber = showCycleDayNumber,
        isHighlighted = isHighlighted,
        isPregnancyDay = isPregnancyDay,
        inRange = inRange,
        isSelected = isSelected,
        display = display,
        description = description,
        aspectRatio = aspectRatio,
        iconSize = iconSize,
        wrapLabels = wrapLabels,
        onClick = onClick,
    )
}

private fun pageForMonth(month: YearMonth): Int =
    PAGER_CENTER_PAGE + ChronoUnit.MONTHS.between(PAGER_ANCHOR_MONTH, month).toInt()

private fun monthForPage(page: Int): YearMonth =
    PAGER_ANCHOR_MONTH.plusMonths((page - PAGER_CENTER_PAGE).toLong())

private fun pageForWeek(date: LocalDate): Int =
    PAGER_CENTER_PAGE + ChronoUnit.WEEKS.between(PAGER_ANCHOR_WEEK, calendarWeekStart(date)).toInt()

private fun weekForPage(page: Int): LocalDate =
    PAGER_ANCHOR_WEEK.plusWeeks((page - PAGER_CENTER_PAGE).toLong())

private fun pageForYear(month: YearMonth): Int =
    PAGER_CENTER_PAGE + (month.year - PAGER_ANCHOR_YEAR.year)

private fun yearForPage(page: Int): Int =
    PAGER_ANCHOR_YEAR.year + (page - PAGER_CENTER_PAGE)

private fun pageForZoom(zoom: CalendarZoom, date: LocalDate): Int = when (zoom) {
    CalendarZoom.WEEK -> pageForWeek(date)
    CalendarZoom.MONTH -> pageForMonth(YearMonth.from(date))
    CalendarZoom.YEAR -> pageForYear(YearMonth.from(date))
}

private fun anchorDateForPage(zoom: CalendarZoom, page: Int): LocalDate = when (zoom) {
    CalendarZoom.WEEK -> weekForPage(page)
    CalendarZoom.MONTH -> monthForPage(page).atDay(1)
    CalendarZoom.YEAR -> YearMonth.of(yearForPage(page), 1).atDay(1)
}

private fun zoomedIn(zoom: CalendarZoom): CalendarZoom = when (zoom) {
    CalendarZoom.YEAR -> CalendarZoom.MONTH
    CalendarZoom.MONTH -> CalendarZoom.WEEK
    CalendarZoom.WEEK -> CalendarZoom.WEEK
}

private fun zoomedOut(zoom: CalendarZoom): CalendarZoom = when (zoom) {
    CalendarZoom.WEEK -> CalendarZoom.MONTH
    CalendarZoom.MONTH -> CalendarZoom.YEAR
    CalendarZoom.YEAR -> CalendarZoom.YEAR
}

private fun YearMonth.formatMonthYear(locale: Locale): String {
    val formatted = DateTimeFormatter.ofPattern("MMMM yyyy", locale).format(this)
    return formatted.replaceFirstChar { first ->
        if (first.isLowerCase()) first.titlecase(locale) else first.toString()
    }
}
