package com.paper.thaleia.ui.pregnancy

import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.paper.thaleia.R
import com.paper.thaleia.domain.DEFAULT_PREGNANCY_PHASE_END_WEEKS
import com.paper.thaleia.domain.PREGNANCY_PHASE_COUNT
import com.paper.thaleia.domain.PREGNANCY_TERM_WEEKS_FRANCE
import com.paper.thaleia.domain.PREGNANCY_TERM_WEEKS_STANDARD
import com.paper.thaleia.ui.baby.rememberBabyStageTitle
import com.paper.thaleia.ui.core.PregnancyWarmMessage
import com.paper.thaleia.ui.core.QuickToastHost
import com.paper.thaleia.ui.core.SkinActionButton
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinChip
import com.paper.thaleia.ui.core.SkinCollapseTriangle
import com.paper.thaleia.ui.core.SkinOutlinedButton
import com.paper.thaleia.ui.core.SkinPageScaffold
import com.paper.thaleia.ui.core.SkinPrimaryButton
import com.paper.thaleia.ui.core.SkinSectionTitle
import com.paper.thaleia.ui.core.BabyPillButton
import com.paper.thaleia.ui.core.JournalPillButton
import com.paper.thaleia.ui.core.SkinPregnancyRing
import com.paper.thaleia.ui.PregnancyPhaseDescriptionText
import com.paper.thaleia.ui.formatDdMmYyyy
import com.paper.thaleia.ui.formatForDisplay
import com.paper.thaleia.ui.parseDateInput
import com.paper.thaleia.ui.pregnancyPhaseOptionLabel
import com.paper.thaleia.ui.pregnancyPhaseTitleRes
import com.paper.thaleia.ui.pregnancyTrimesterRes
import com.paper.thaleia.ui.theme.LocalSkin
import com.paper.thaleia.ui.toPickerDate
import com.paper.thaleia.ui.toPickerMillis
import java.io.File
import java.util.Locale
import kotlinx.coroutines.delay

/** Emergency numbers for the region of the device locale. */
fun emergencyNumbersForLocale(locale: Locale): List<String> =
    when (locale.country.uppercase(Locale.ROOT)) {
        "FR" -> listOf("15", "112")
        "GB", "UK" -> listOf("999", "112")
        "US" -> listOf("911")
        else -> listOf("112")
    }

@Composable
fun PregnancyRoute(
    viewModel: PregnancyViewModel,
    onBack: () -> Unit,
    onOpenJournal: () -> Unit = {},
    onOpenPregnancyPhases: () -> Unit = {},
    onOpenBaby: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.addDocument(uri)
    }
    PregnancyScreen(
        uiState = uiState,
        onBack = onBack,
        onPickDocument = { documentPicker.launch(arrayOf("*/*")) },
        onDocumentDateChanged = viewModel::onDocumentDateChanged,
        onDocumentDescriptionChanged = viewModel::onDocumentDescriptionChanged,
        onRemoveDocument = viewModel::removeDocument,
        onOpenJournal = onOpenJournal,
        onOpenPregnancyPhases = onOpenPregnancyPhases,
        onOpenBaby = onOpenBaby,
        onActiveChanged = viewModel::setPregnancyActive,
        onDueDateChanged = viewModel::onDueDateInputChanged,
        onLmpChanged = viewModel::onLmpInputChanged,
        onSaveDueDate = viewModel::saveDueDate,
        onSaveFromLmp = viewModel::saveFromLmp,
        onStartDateChanged = viewModel::onStartDateInputChanged,
        onSaveStartDate = viewModel::saveStartDate,
        onTermSelected = viewModel::setTermWeeks,
        onAppointmentTitleChanged = viewModel::onAppointmentTitleChanged,
        onAppointmentDateChanged = viewModel::onAppointmentDateChanged,
        onAppointmentTimeChanged = viewModel::onAppointmentTimeChanged,
        onAppointmentReminderChanged = viewModel::onAppointmentReminderChanged,
        onAddAppointment = viewModel::addAppointment,
        onRemoveAppointment = viewModel::removeAppointment,
        onRequestEnd = viewModel::requestEndPregnancy,
        onDismissEnd = viewModel::dismissEndPregnancy,
        onConfirmEnd = viewModel::confirmEndPregnancy,
        onRequestDelivered = viewModel::requestDeliveredPregnancy,
        onDismissDelivered = viewModel::dismissDeliveredPregnancy,
        onConfirmDelivered = viewModel::confirmDeliveredPregnancy,
        onMessageShown = viewModel::onMessageShown,
        onAutoAdvanceChanged = viewModel::setAutoAdvancePhase,
        onPreviousPhase = viewModel::selectPreviousPhase,
        onNextPhase = viewModel::selectNextPhase,
        onSelectPhase = viewModel::selectPhase,
        onBabyNameChanged = viewModel::onBabyNameInputChanged,
        onSaveBabyName = viewModel::saveBabyName,
    )
}

@Composable
fun PregnancyScreen(
    uiState: PregnancyUiState,
    onBack: () -> Unit,
    onPickDocument: () -> Unit = {},
    onDocumentDateChanged: (String) -> Unit = {},
    onDocumentDescriptionChanged: (String) -> Unit = {},
    onRemoveDocument: (Long) -> Unit = {},
    onOpenJournal: () -> Unit = {},
    onOpenPregnancyPhases: () -> Unit = {},
    onOpenBaby: () -> Unit = {},
    onActiveChanged: (Boolean) -> Unit,
    onDueDateChanged: (String) -> Unit,
    onLmpChanged: (String) -> Unit,
    onSaveDueDate: () -> Unit,
    onSaveFromLmp: () -> Unit,
    onStartDateChanged: (String) -> Unit = {},
    onSaveStartDate: () -> Unit = {},
    onTermSelected: (Int) -> Unit,
    onAppointmentTitleChanged: (String) -> Unit,
    onAppointmentDateChanged: (String) -> Unit,
    onAppointmentTimeChanged: (String) -> Unit,
    onAppointmentReminderChanged: (Boolean) -> Unit,
    onAddAppointment: () -> Unit,
    onRemoveAppointment: (Long) -> Unit,
    onRequestEnd: () -> Unit,
    onDismissEnd: () -> Unit,
    onConfirmEnd: () -> Unit,
    onRequestDelivered: () -> Unit = {},
    onDismissDelivered: () -> Unit = {},
    onConfirmDelivered: () -> Unit = {},
    onMessageShown: () -> Unit,
    onAutoAdvanceChanged: (Boolean) -> Unit = {},
    onPreviousPhase: () -> Unit = {},
    onNextPhase: () -> Unit = {},
    onSelectPhase: (Int) -> Unit = {},
    onBabyNameChanged: (String) -> Unit = {},
    onSaveBabyName: () -> Unit = {},
) {
    val locale = LocalConfiguration.current.locales[0]
    val context = LocalContext.current
    val active = uiState.state.active
    var showPhaseInfo by rememberSaveable { mutableStateOf(false) }
    var showTermPicker by rememberSaveable { mutableStateOf(false) }
    var termPickerInteraction by rememberSaveable { mutableStateOf(0) }
    // Everything starts collapsed except the pregnancy summary card.
    var collapsedRaw by rememberSaveable {
        mutableStateOf("phase,dates,appointments,documents,finish")
    }
    val collapsedKeys = remember(collapsedRaw) {
        collapsedRaw.split(',').filter { it.isNotBlank() }.toSet()
    }
    fun toggleCard(key: String) {
        val next = if (key in collapsedKeys) collapsedKeys - key else collapsedKeys + key
        collapsedRaw = next.joinToString(",")
    }
    LaunchedEffect(showTermPicker, termPickerInteraction) {
        if (showTermPicker) {
            delay(4_000L)
            showTermPicker = false
        }
    }
    val toastMessage = uiState.messageRes?.let { stringResource(it) }
    SkinPageScaffold(
        title = stringResource(R.string.pregnancy_title),
        kicker = stringResource(R.string.pregnancy_kicker),
        titleActions = {
            SkinActionButton(
                onClick = onOpenJournal,
                contentDescription = stringResource(R.string.journal_title),
                iconRes = LocalSkin.current.icons.note,
            )
            SkinActionButton(
                onClick = onOpenBaby,
                contentDescription = stringResource(R.string.baby_title),
                iconRes = R.drawable.ic_baby,
            )
        },
        onBack = onBack,
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SkinCard(modifier = Modifier.fillMaxWidth()) {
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
                                text = stringResource(R.string.pregnancy_mode_toggle),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = stringResource(
                                    if (active) R.string.pregnancy_mode_on_help
                                    else R.string.pregnancy_mode_off_help,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = active,
                            onCheckedChange = onActiveChanged,
                            modifier = Modifier.semantics {
                                contentDescription = "Pregnancy mode"
                            },
                        )
                    }
                }

                if (active) {
                    uiState.progress?.let { progress ->
                        val phaseIndex = progress.phaseIndex
                        PregnancyCollapsibleCard(
                            title = stringResource(R.string.pregnancy_progress_title),
                            collapsed = "progress" in collapsedKeys,
                            onToggle = { toggleCard("progress") },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                SkinPregnancyRing(progress = progress)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = stringResource(pregnancyTrimesterRes(progress.trimester)),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = stringResource(pregnancyPhaseTitleRes(phaseIndex)),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f),
                                        )
                                        SkinActionButton(
                                            onClick = { showPhaseInfo = true },
                                            contentDescription = stringResource(R.string.pregnancy_phase_about),
                                            iconRes = LocalSkin.current.icons.info,
                                        )
                                    }
                                    Text(
                                        text = if (progress.dayInWeek > 0) {
                                            stringResource(
                                                R.string.pregnancy_week_summary,
                                                progress.week,
                                                progress.dayInWeek,
                                            )
                                        } else {
                                            stringResource(R.string.home_pregnancy_week, progress.week)
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    rememberBabyStageTitle(
                                        week = progress.week,
                                        isPastDueDate = progress.daysUntilDue < 0,
                                    )?.let { stageTitle ->
                                        Text(
                                            text = stringResource(R.string.baby_stage_line, stageTitle),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    uiState.state.dueDate?.let { due ->
                                        Text(
                                            text = stringResource(
                                                R.string.pregnancy_due_summary,
                                                due.formatForDisplay(locale),
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = if (progress.daysUntilDue >= 0) {
                                                stringResource(
                                                    R.string.pregnancy_days_left,
                                                    progress.daysUntilDue.toInt(),
                                                )
                                            } else {
                                                stringResource(
                                                    R.string.pregnancy_days_over,
                                                    (-progress.daysUntilDue).toInt(),
                                                )
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            PregnancyWarmMessage(
                                phaseIndex = phaseIndex,
                                babyName = uiState.state.babyName,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                            ) {
                                JournalPillButton(onClick = onOpenJournal)
                                BabyPillButton(onClick = onOpenBaby)
                            }
                        }
                    }

                    uiState.progress?.let { progress ->
                        val phaseIndex = progress.phaseIndex
                        PregnancyCollapsibleCard(
                            title = stringResource(R.string.pregnancy_phase_display_title),
                            collapsed = "phase" in collapsedKeys,
                            onToggle = { toggleCard("phase") },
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
                                        text = stringResource(R.string.pregnancy_phase_auto),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                    Text(
                                        text = stringResource(
                                            if (uiState.state.autoAdvancePhase) {
                                                R.string.pregnancy_phase_auto_help
                                            } else {
                                                R.string.pregnancy_phase_manual_help
                                            },
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = uiState.state.autoAdvancePhase,
                                    onCheckedChange = onAutoAdvanceChanged,
                                )
                            }
                            if (!uiState.state.autoAdvancePhase) {
                                val phaseOptions = remember { (0 until PREGNANCY_PHASE_COUNT).toList() }
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(118.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                ) {
                                    itemsIndexed(phaseOptions) { _, index ->
                                        PregnancyPickerRow(
                                            label = pregnancyPhaseOptionLabel(
                                                index = index,
                                                endWeeks = DEFAULT_PREGNANCY_PHASE_END_WEEKS,
                                            ),
                                            selected = index == phaseIndex,
                                            onClick = { onSelectPhase(index) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                PregnancyCollapsibleCard(
                    title = stringResource(R.string.pregnancy_details_title),
                    collapsed = "dates" in collapsedKeys,
                    onToggle = { toggleCard("dates") },
                ) {
                    Text(
                        text = stringResource(R.string.pregnancy_term_title),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    val termLabel = stringResource(
                        if (uiState.state.termWeeks == PREGNANCY_TERM_WEEKS_STANDARD) {
                            R.string.pregnancy_term_standard
                        } else {
                            R.string.pregnancy_term_france
                        },
                    )
                    Text(
                        text = termLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showTermPicker = !showTermPicker
                                termPickerInteraction++
                            }
                            .padding(vertical = 10.dp),
                    )
                    if (showTermPicker) {
                        val terms = remember { listOf(PREGNANCY_TERM_WEEKS_FRANCE, PREGNANCY_TERM_WEEKS_STANDARD) }
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(112.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        ) {
                            itemsIndexed(terms) { _, weeks ->
                                PregnancyPickerRow(
                                    label = stringResource(
                                        if (weeks == PREGNANCY_TERM_WEEKS_STANDARD) {
                                            R.string.pregnancy_term_standard
                                        } else {
                                            R.string.pregnancy_term_france
                                        },
                                    ),
                                    selected = uiState.state.termWeeks == weeks,
                                    onClick = {
                                        termPickerInteraction++
                                        showTermPicker = false
                                        onTermSelected(weeks)
                                    },
                                )
                            }
                        }
                    }
                    PregnancyDateField(
                        value = uiState.dueDateInput,
                        onValueChange = onDueDateChanged,
                        label = stringResource(R.string.pregnancy_due_date_label),
                        onDatePicked = {
                            onDueDateChanged(it)
                            onSaveDueDate()
                        },
                    )
                    SkinOutlinedButton(onClick = onSaveDueDate, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.pregnancy_use_due))
                    }
                    PregnancyDateField(
                        value = uiState.lmpInput,
                        onValueChange = onLmpChanged,
                        label = stringResource(R.string.pregnancy_lmp_label),
                        onDatePicked = {
                            onLmpChanged(it)
                            onSaveFromLmp()
                        },
                    )
                    SkinOutlinedButton(onClick = onSaveFromLmp, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.pregnancy_use_lmp))
                    }
                    PregnancyDateField(
                        value = uiState.startDateInput,
                        onValueChange = onStartDateChanged,
                        label = stringResource(R.string.pregnancy_start_date_label),
                        onDatePicked = {
                            onStartDateChanged(it)
                            onSaveStartDate()
                        },
                    )
                    SkinOutlinedButton(onClick = onSaveStartDate, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.pregnancy_use_start_date))
                    }
                    Text(
                        text = stringResource(R.string.pregnancy_baby_name_label),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedTextField(
                        value = uiState.babyNameInput,
                        onValueChange = onBabyNameChanged,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SkinOutlinedButton(onClick = onSaveBabyName, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.pregnancy_baby_name_save))
                    }
                }

                if (active) {
                    PregnancyCollapsibleCard(
                        title = stringResource(R.string.pregnancy_appointments_title),
                        collapsed = "appointments" in collapsedKeys,
                        onToggle = { toggleCard("appointments") },
                    ) {
                        if (uiState.appointments.isEmpty()) {
                            Text(
                                text = stringResource(R.string.pregnancy_no_appointments),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            uiState.appointments.forEach { appointment ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = appointment.title,
                                            style = MaterialTheme.typography.bodyLarge,
                                        )
                                        Text(
                                            text = "${appointment.date.formatForDisplay(locale)} · ${appointment.time}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    TextButton(onClick = { onRemoveAppointment(appointment.id) }) {
                                        Text(stringResource(R.string.pregnancy_appointment_remove))
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = uiState.appointmentTitle,
                            onValueChange = onAppointmentTitleChanged,
                            label = { Text(stringResource(R.string.pregnancy_appointment_title_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PregnancyDateField(
                                value = uiState.appointmentDate,
                                onValueChange = onAppointmentDateChanged,
                                label = stringResource(R.string.pregnancy_appointment_date_label),
                                onDatePicked = onAppointmentDateChanged,
                                modifier = Modifier.weight(1f),
                            )
                            PregnancyTimeField(
                                value = uiState.appointmentTime,
                                onValueChange = onAppointmentTimeChanged,
                                label = stringResource(R.string.pregnancy_appointment_time_label),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.pregnancy_appointment_reminder),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = uiState.appointmentReminder,
                                onCheckedChange = onAppointmentReminderChanged,
                            )
                        }
                        SkinOutlinedButton(onClick = onAddAppointment, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.pregnancy_add_appointment))
                        }
                    }

                }

                PregnancyCollapsibleCard(
                    title = stringResource(R.string.documents_title),
                    collapsed = "documents" in collapsedKeys,
                    onToggle = { toggleCard("documents") },
                ) {
                    Text(
                        text = stringResource(R.string.documents_help),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (uiState.documents.isEmpty()) {
                        Text(
                            text = stringResource(R.string.documents_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        uiState.documents.forEach { document ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = document.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                    val meta = buildString {
                                        document.date?.let { append(it.formatForDisplay(locale)) }
                                        if (document.description.isNotBlank()) {
                                            if (isNotEmpty()) append(" · ")
                                            append(document.description)
                                        }
                                    }
                                    if (meta.isNotBlank()) {
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                TextButton(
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
                                ) {
                                    Text(stringResource(R.string.documents_open))
                                }
                                TextButton(onClick = { onRemoveDocument(document.id) }) {
                                    Text(stringResource(R.string.documents_remove))
                                }
                            }
                        }
                    }
                    PregnancyDateField(
                        value = uiState.documentDateInput,
                        onValueChange = onDocumentDateChanged,
                        label = stringResource(R.string.documents_date_label),
                        onDatePicked = onDocumentDateChanged,
                    )
                    OutlinedTextField(
                        value = uiState.documentDescriptionInput,
                        onValueChange = onDocumentDescriptionChanged,
                        label = { Text(stringResource(R.string.documents_description_label)) },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3,
                    )
                    SkinOutlinedButton(onClick = onPickDocument, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.documents_add))
                    }
                }

                if (active) {
                    PregnancyCollapsibleCard(
                        title = stringResource(R.string.pregnancy_finish_title),
                        collapsed = "finish" in collapsedKeys,
                        onToggle = { toggleCard("finish") },
                    ) {
                        Text(
                            text = stringResource(R.string.pregnancy_finish_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        SkinPrimaryButton(
                            onClick = onRequestDelivered,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.pregnancy_finish_delivered))
                        }
                        TextButton(
                            onClick = onRequestEnd,
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        ) {
                            Text(
                                text = stringResource(R.string.pregnancy_finish_loss_action),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                PregnancyDisclaimerFooter()
            }
        }
        QuickToastHost(message = toastMessage, onDismiss = onMessageShown)
        }
    }

    val phaseIndex = uiState.progress?.phaseIndex
    if (showPhaseInfo && phaseIndex != null) {
        AlertDialog(
            onDismissRequest = { showPhaseInfo = false },
            title = { Text(stringResource(pregnancyPhaseTitleRes(phaseIndex))) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PregnancyPhaseDescriptionText(
                        phaseIndex = phaseIndex,
                        endWeeks = DEFAULT_PREGNANCY_PHASE_END_WEEKS,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPhaseInfo = false
                        onOpenPregnancyPhases()
                    },
                ) {
                    Text(stringResource(R.string.pregnancy_phases_title))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPhaseInfo = false }) {
                    Text(stringResource(R.string.action_ok))
                }
            },
        )
    }

    if (uiState.showEndDialog) {
        AlertDialog(
            onDismissRequest = onDismissEnd,
            title = { Text(stringResource(R.string.pregnancy_end_title)) },
            text = { Text(stringResource(R.string.pregnancy_end_message)) },
            confirmButton = {
                TextButton(onClick = onConfirmEnd) {
                    Text(stringResource(R.string.pregnancy_end_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissEnd) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (uiState.showDeliveredDialog) {
        AlertDialog(
            onDismissRequest = onDismissDelivered,
            title = { Text(stringResource(R.string.pregnancy_finish_delivered_title)) },
            text = { Text(stringResource(R.string.pregnancy_finish_delivered_message)) },
            confirmButton = {
                TextButton(onClick = onConfirmDelivered) {
                    Text(stringResource(R.string.pregnancy_finish_delivered_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelivered) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun PregnancyDisclaimerFooter() {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val numbers = emergencyNumbersForLocale(locale)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        HorizontalDivider()
        Text(
            text = stringResource(R.string.pregnancy_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(R.string.pregnancy_emergency_label),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            numbers.forEachIndexed { index, number ->
                if (index > 0) {
                    Text(
                        text = stringResource(R.string.pregnancy_emergency_or),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 2.dp),
                    )
                }
                val callLabel = stringResource(R.string.pregnancy_call_number, number)
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 40.dp, minHeight = 44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button) {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
                            runCatching { context.startActivity(intent) }
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .semantics { contentDescription = callLabel },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = number,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textDecoration = TextDecoration.Underline,
                    )
                }
            }
        }
    }
}

@Composable
private fun PregnancyCollapsibleCard(
    title: String,
    collapsed: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    SkinCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .clickable(role = Role.Button, onClick = onToggle),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            SkinCollapseTriangle(expanded = !collapsed)
        }
        if (!collapsed) {
            content()
        }
    }
}

@Composable
private fun PregnancyTimeField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val parts = value.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
    val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    OutlinedTextField(
        value = value,
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        singleLine = true,
        trailingIcon = {
            IconButton(
                onClick = {
                    TimePickerDialog(
                        context,
                        { _, selectedHour, selectedMinute ->
                            onValueChange(
                                String.format(Locale.US, "%02d:%02d", selectedHour, selectedMinute),
                            )
                        },
                        hour,
                        minute,
                        DateFormat.is24HourFormat(context),
                    ).show()
                },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_time),
                    contentDescription = stringResource(R.string.pregnancy_pick_time),
                )
            }
        },
        modifier = modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PregnancyDateField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    onDatePicked: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        trailingIcon = {
            IconButton(onClick = { showPicker = true }) {
                Icon(
                    painter = painterResource(R.drawable.ic_calendar),
                    contentDescription = stringResource(R.string.pregnancy_pick_date),
                )
            }
        },
        modifier = modifier.fillMaxWidth(),
    )
    if (showPicker) {
        val initial = parseDateInput(value)
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initial?.toPickerMillis(),
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onDatePicked(millis.toPickerDate().formatDdMmYyyy())
                        }
                        showPicker = false
                    },
                ) {
                    Text(stringResource(R.string.action_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun PregnancyPickerRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
        )
    }
}

private fun formatWeight(value: Float): String =
    if (value == value.toInt().toFloat()) value.toInt().toString() else value.toString()
