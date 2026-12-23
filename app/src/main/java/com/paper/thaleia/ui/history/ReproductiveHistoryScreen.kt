package com.paper.thaleia.ui.history

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.paper.thaleia.R
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.domain.MAX_REPRODUCTIVE_EVENT_NOTE_LENGTH
import com.paper.thaleia.domain.ReproductiveEvent
import com.paper.thaleia.domain.ReproductiveEventType
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinChip
import com.paper.thaleia.ui.core.SkinOutlinedButton
import com.paper.thaleia.ui.core.SkinPageScaffold
import com.paper.thaleia.ui.core.SkinPrimaryButton
import com.paper.thaleia.ui.core.SkinSectionTitle
import com.paper.thaleia.ui.formatDdMmYyyy
import com.paper.thaleia.ui.formatForDisplay
import com.paper.thaleia.ui.parseDateInput
import com.paper.thaleia.ui.toPickerDate
import com.paper.thaleia.ui.toPickerMillis
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ReproductiveHistoryUiState(
    val events: List<ReproductiveEvent> = emptyList(),
    val today: LocalDate = LocalDate.now(),
)

class ReproductiveHistoryViewModel(
    private val repository: CycleRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ReproductiveHistoryUiState())
    val uiState: StateFlow<ReproductiveHistoryUiState> = _uiState.asStateFlow()

    fun refresh() {
        _uiState.update {
            it.copy(events = repository.getReproductiveEvents(), today = LocalDate.now())
        }
    }

    fun addEvent(type: ReproductiveEventType, startDate: LocalDate, endDate: LocalDate?, note: String) {
        val events = repository.getReproductiveEvents() + ReproductiveEvent(
            id = repository.allocateReproductiveEventId(),
            type = type,
            startDate = startDate,
            endDate = endDate,
            note = note.trim().take(MAX_REPRODUCTIVE_EVENT_NOTE_LENGTH),
        )
        repository.saveReproductiveEvents(events)
        refresh()
    }

    fun removeEvent(id: Long) {
        repository.saveReproductiveEvents(repository.getReproductiveEvents().filterNot { it.id == id })
        refresh()
    }

    companion object {
        fun factory(repository: CycleRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { ReproductiveHistoryViewModel(repository) }
        }
    }
}

@Composable
fun ReproductiveHistoryRoute(
    viewModel: ReproductiveHistoryViewModel,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    androidx.compose.runtime.LaunchedEffect(Unit) { viewModel.refresh() }
    ReproductiveHistoryScreen(
        uiState = uiState,
        onBack = onBack,
        onAddEvent = viewModel::addEvent,
        onRemoveEvent = viewModel::removeEvent,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReproductiveHistoryScreen(
    uiState: ReproductiveHistoryUiState,
    onBack: () -> Unit,
    onAddEvent: (ReproductiveEventType, LocalDate, LocalDate?, String) -> Unit,
    onRemoveEvent: (Long) -> Unit,
) {
    var typeKey by rememberSaveable { mutableStateOf(ReproductiveEventType.PERIOD.key) }
    var startInput by rememberSaveable { mutableStateOf(uiState.today.formatDdMmYyyy()) }
    var endInput by rememberSaveable { mutableStateOf("") }
    var noteInput by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val selectedType = ReproductiveEventType.fromKey(typeKey) ?: ReproductiveEventType.PERIOD

    SkinPageScaffold(
        title = stringResource(R.string.reproductive_history_title),
        kicker = stringResource(R.string.reproductive_history_kicker),
        onBack = onBack,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.reproductive_history_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SkinCard(modifier = Modifier.fillMaxWidth()) {
                SkinSectionTitle(title = stringResource(R.string.reproductive_history_add_title))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ReproductiveEventType.entries.forEach { type ->
                        SkinChip(
                            label = stringResource(type.labelRes()),
                            selected = type == selectedType,
                            onClick = { typeKey = type.key },
                            compact = true,
                        )
                    }
                }
                HistoryDateField(
                    value = startInput,
                    onValueChange = { startInput = it.take(10) },
                    label = stringResource(R.string.reproductive_history_start_date),
                    onDatePicked = { startInput = it },
                )
                HistoryDateField(
                    value = endInput,
                    onValueChange = { endInput = it.take(10) },
                    label = stringResource(R.string.reproductive_history_end_date),
                    onDatePicked = { endInput = it },
                )
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it.take(MAX_REPRODUCTIVE_EVENT_NOTE_LENGTH) },
                    label = { Text(stringResource(R.string.reproductive_history_note)) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                )
                if (error) {
                    Text(
                        text = stringResource(R.string.reproductive_history_invalid_date),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                SkinPrimaryButton(
                    onClick = {
                        val start = parseDateInput(startInput)
                        val end = parseDateInput(endInput)
                        if (start == null || (endInput.isNotBlank() && end == null) ||
                            (end != null && end.isBefore(start))
                        ) {
                            error = true
                        } else {
                            error = false
                            onAddEvent(selectedType, start, end, noteInput)
                            noteInput = ""
                            endInput = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.reproductive_history_add_action))
                }
            }

            if (uiState.events.isEmpty()) {
                Text(
                    text = stringResource(R.string.reproductive_history_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                uiState.events.forEach { event ->
                    SkinCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(event.type.labelRes()),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        val dateText = if (event.endDate != null) {
                            stringResource(
                                R.string.reproductive_history_date_range,
                                event.startDate.formatForDisplay(),
                                event.endDate.formatForDisplay(),
                            )
                        } else {
                            stringResource(
                                R.string.reproductive_history_date_start,
                                event.startDate.formatForDisplay(),
                            )
                        }
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (event.note.isNotBlank()) {
                            Text(
                                text = event.note,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        SkinOutlinedButton(
                            onClick = { onRemoveEvent(event.id) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.reproductive_history_remove))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryDateField(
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

@StringRes
fun ReproductiveEventType.labelRes(): Int = when (this) {
    ReproductiveEventType.PERIOD -> R.string.reproductive_event_period
    ReproductiveEventType.PREGNANCY -> R.string.reproductive_event_pregnancy
    ReproductiveEventType.PREGNANCY_LOSS -> R.string.reproductive_event_pregnancy_loss
    ReproductiveEventType.POSTPARTUM -> R.string.reproductive_event_postpartum
    ReproductiveEventType.BREASTFEEDING -> R.string.reproductive_event_breastfeeding
    ReproductiveEventType.HORMONAL_CONTRACEPTION -> R.string.reproductive_event_hormonal_contraception
    ReproductiveEventType.STOPPED_CONTRACEPTION -> R.string.reproductive_event_stopped_contraception
    ReproductiveEventType.PERIMENOPAUSE -> R.string.reproductive_event_perimenopause
    ReproductiveEventType.MENOPAUSE -> R.string.reproductive_event_menopause
    ReproductiveEventType.OTHER -> R.string.reproductive_event_other
}
