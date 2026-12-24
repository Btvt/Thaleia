package com.paper.thaleia.ui.journal

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.paper.thaleia.R
import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.domain.CyclePhase
import com.paper.thaleia.domain.DEFAULT_PREGNANCY_PHASE_END_WEEKS
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.LogCategory
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.domain.StoredDocument
import com.paper.thaleia.domain.currentCycleDay
import com.paper.thaleia.domain.effectiveCycleLength
import com.paper.thaleia.domain.effectivePeriodDuration
import com.paper.thaleia.domain.pregnancyLmpFromDueDate
import com.paper.thaleia.domain.pregnancyProgress
import com.paper.thaleia.domain.resolvedCyclePhaseForDate
import com.paper.thaleia.ui.LocalCategoryOrder
import com.paper.thaleia.ui.PhaseDescriptionText
import com.paper.thaleia.ui.PregnancyPhaseDescriptionText
import com.paper.thaleia.ui.codeRes
import com.paper.thaleia.ui.core.QuickToastHost
import com.paper.thaleia.ui.core.SkinActionButton
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinOutlinedButton
import com.paper.thaleia.ui.core.SkinPageScaffold
import com.paper.thaleia.ui.core.SkinSectionTitle
import com.paper.thaleia.ui.dayedit.DayEditOutcome
import com.paper.thaleia.ui.dayedit.DayEditOutcomeAction
import com.paper.thaleia.ui.descriptionRes
import com.paper.thaleia.ui.formatForDisplay
import com.paper.thaleia.ui.formatWeightKgInput
import com.paper.thaleia.ui.iconRes
import com.paper.thaleia.ui.labelRes
import com.paper.thaleia.ui.pregnancyTrimesterRes
import com.paper.thaleia.ui.theme.LocalSkin
import com.paper.thaleia.ui.toPickerDate
import com.paper.thaleia.ui.toPickerMillis
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit

@Composable
fun JournalRoute(
    viewModel: JournalViewModel,
    onBack: () -> Unit,
    onEditDay: (LocalDate) -> Unit,
    onOpenHistory: () -> Unit = {},
    dayEditOutcome: DayEditOutcome? = null,
    onDayEditOutcomeHandled: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) { viewModel.refresh() }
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
    JournalScreen(
        uiState = uiState,
        onBack = onBack,
        onRetry = viewModel::refresh,
        onEditDay = onEditDay,
        onOpenHistory = onOpenHistory,
        dayEditOutcome = dayEditOutcome,
        onDayEditOutcomeHandled = onDayEditOutcomeHandled,
    )
}

@Composable
fun JournalScreen(
    uiState: JournalUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onEditDay: (LocalDate) -> Unit,
    onOpenHistory: () -> Unit = {},
    dayEditOutcome: DayEditOutcome? = null,
    onDayEditOutcomeHandled: () -> Unit = {},
) {
    var toastText by remember { mutableStateOf<String?>(null) }
    var pickerDate by remember { mutableStateOf<LocalDate?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    val pagerScope = rememberCoroutineScope()
    val savedMessage = stringResource(R.string.toast_saved)
    LaunchedEffect(dayEditOutcome) {
        val outcome = dayEditOutcome ?: return@LaunchedEffect
        if (outcome.action == DayEditOutcomeAction.SAVED) {
            toastText = savedMessage
        }
        onDayEditOutcomeHandled()
    }
    SkinPageScaffold(
        title = stringResource(R.string.journal_title),
        kicker = stringResource(R.string.journal_kicker),
        onBack = onBack,
        actions = {
            SkinActionButton(
                onClick = onOpenHistory,
                contentDescription = stringResource(R.string.reproductive_history_title),
                iconRes = LocalSkin.current.icons.history,
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
        when {
            uiState.isLoading -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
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

            uiState.hasError -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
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

            else -> {
                val pagerState = rememberPagerState(
                    initialPage = uiState.initialPage,
                    pageCount = { uiState.pageCount },
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        pageSpacing = 24.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    ) { page ->
                        val date = uiState.startDate.plusDays(page.toLong())
                        val cycles = uiState.cycles
                        val settings = uiState.cycleDurationSettings
                        val pregnancy = uiState.pregnancy
                        val pregnancyActive = pregnancy.active
                        val cycleLength = effectiveCycleLength(cycles, settings)
                        val periodDuration = effectivePeriodDuration(cycles, settings)
                        val pregnancyStart = if (pregnancyActive) {
                            pregnancy.startDate ?: pregnancy.dueDate?.let {
                                pregnancyLmpFromDueDate(it, pregnancy.termWeeks)
                            }
                        } else {
                            null
                        }
                        val pregnancyEnd = if (pregnancyActive) {
                            pregnancy.dueDate?.let { maxOf(it, uiState.today) }
                        } else {
                            null
                        }
                        val inPregnancy = pregnancyStart != null &&
                            pregnancyEnd != null &&
                            !date.isBefore(pregnancyStart) &&
                            !date.isAfter(pregnancyEnd)
                        val dayEntry = uiState.entries[date]
                        val pregnancyDay = inPregnancy || (pregnancyActive && dayEntry?.isPregnancyDay == true)
                        val dayPregnancyProgress = if (pregnancyDay) {
                            pregnancyProgress(pregnancy, date)
                        } else {
                            null
                        }
                        val pregnancyPhaseIndex = dayPregnancyProgress?.phaseIndex
                        val pregnancyTrimester = dayPregnancyProgress?.trimester
                        val cycleDay = if (pregnancyDay) null else currentCycleDay(cycles, date)
                        val cyclePhase = if (pregnancyDay) {
                            null
                        } else {
                            resolvedCyclePhaseForDate(
                                cycles = cycles,
                                averageCycleLengthDays = cycleLength,
                                averagePeriodDurationDays = periodDuration,
                                date = date,
                                today = uiState.today,
                                manualPhase = uiState.manualCyclePhase,
                                settings = settings,
                            )
                        }
                        JournalDayPage(
                            date = date,
                            entry = dayEntry,
                            isToday = date == uiState.today,
                            cycleDay = cycleDay,
                            cyclePhase = cyclePhase,
                            pregnancyPhaseIndex = pregnancyPhaseIndex,
                            pregnancyTrimester = pregnancyTrimester,
                            pregnancyEndWeeks = DEFAULT_PREGNANCY_PHASE_END_WEEKS,
                            documents = uiState.documentsByDate[date].orEmpty(),
                            onEditDay = { onEditDay(date) },
                            onDateClick = {
                                pickerDate = date
                                showDatePicker = true
                            },
                        )
                    }
                    Text(
                        text = stringResource(R.string.journal_swipe_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
                val dateToPick = pickerDate
                if (showDatePicker && dateToPick != null) {
                    val pickerState = rememberDatePickerState(
                        initialSelectedDateMillis = dateToPick.toPickerMillis(),
                    )
                    DatePickerDialog(
                        onDismissRequest = { showDatePicker = false },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    pickerState.selectedDateMillis?.let { millis ->
                                        val picked = millis.toPickerDate()
                                        val page = ChronoUnit.DAYS.between(uiState.startDate, picked)
                                            .toInt()
                                            .coerceIn(0, uiState.pageCount - 1)
                                        pagerScope.launch {
                                            pagerState.animateScrollToPage(page)
                                        }
                                    }
                                    showDatePicker = false
                                },
                            ) {
                                Text(stringResource(R.string.action_ok))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDatePicker = false }) {
                                Text(stringResource(R.string.action_cancel))
                            }
                        },
                    ) {
                        DatePicker(state = pickerState)
                    }
                }
            }
        }
        QuickToastHost(message = toastText, onDismiss = { toastText = null })
        }
    }
}

@Composable
private fun JournalDayPage(
    date: LocalDate,
    entry: DayEntry?,
    isToday: Boolean,
    cycleDay: Int?,
    cyclePhase: CyclePhase?,
    pregnancyPhaseIndex: Int?,
    pregnancyTrimester: Int?,
    pregnancyEndWeeks: List<Int>,
    documents: List<StoredDocument> = emptyList(),
    onEditDay: () -> Unit,
    onDateClick: () -> Unit = {},
) {
    val locale = LocalConfiguration.current.locales[0]
    val context = LocalContext.current
    val visibleCategories = LocalCategoryOrder.current
    val flow = entry?.flowLevel?.takeUnless { it == FlowLevel.NONE }
    val labels = entry?.labels.orEmpty()
    val weight = entry?.weightKg
    val note = entry?.note?.takeIf { it.isNotBlank() }
    val hasContent = flow != null || labels.isNotEmpty() || weight != null || note != null
    val dateText = date.format(
        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clickable(onClick = onDateClick)
                        .padding(vertical = 4.dp),
                )
                if (isToday) {
                    Text(
                        text = stringResource(R.string.journal_today),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (cycleDay != null && cycleDay >= 1) {
                    Text(
                        text = stringResource(R.string.calendar_day_cycle_day, cycleDay),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            documents.forEach { document ->
                IconButton(
                    onClick = {
                        runCatching {
                            val file = File(document.storedPath)
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                file,
                            )
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(uri, document.mimeType)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(intent)
                        }
                    },
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_attachment),
                        contentDescription = stringResource(
                            R.string.journal_attached_document,
                            document.name,
                        ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        cyclePhase?.let { phase ->
            SkinCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(
                        R.string.journal_phase_label,
                        stringResource(phase.labelRes()),
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
                PhaseDescriptionText(phase.descriptionRes())
            }
        }

        if (pregnancyPhaseIndex != null && pregnancyTrimester != null) {
            SkinCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(pregnancyTrimesterRes(pregnancyTrimester)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                PregnancyPhaseDescriptionText(
                    phaseIndex = pregnancyPhaseIndex,
                    endWeeks = pregnancyEndWeeks,
                )
            }
        }

        Box(modifier = Modifier.fillMaxWidth()) {
        if (!hasContent) {
            SkinCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.journal_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SkinOutlinedButton(onClick = onEditDay, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.journal_add_details))
                }
            }
        } else {
            SkinCard(modifier = Modifier.fillMaxWidth()) {
                if (LogCategory.FLOW in visibleCategories && flow != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            painter = painterResource(flow.iconRes()),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(
                                R.string.calendar_day_flow,
                                stringResource(flow.labelRes()),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                visibleCategories
                    .filter { it != LogCategory.WEIGHT }
                    .forEach { category ->
                        val categoryLabels = LogLabel.inCategory(category).filter { it in labels }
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

                if (LogCategory.WEIGHT in visibleCategories && weight != null) {
                    SkinSectionTitle(title = stringResource(R.string.log_category_weight))
                    Text(
                        text = stringResource(
                            R.string.home_today_weight_summary,
                            formatWeightKgInput(weight),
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
        }
        IconButton(
            onClick = onEditDay,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(2.dp)
                .size(40.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_edit),
                contentDescription = stringResource(R.string.journal_edit_day),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(18.dp),
            )
        }
        }

        entry?.let { dayEntry ->
            if (dayEntry.isPregnancyDay) {
                Text(
                    text = stringResource(R.string.calendar_day_pregnancy),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
