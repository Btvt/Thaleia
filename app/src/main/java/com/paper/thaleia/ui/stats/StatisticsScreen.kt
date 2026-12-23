package com.paper.thaleia.ui.stats

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.paper.thaleia.R
import com.paper.thaleia.domain.AdvancedStatistics
import com.paper.thaleia.domain.CustomLogCatalog
import com.paper.thaleia.domain.CycleRegularity
import com.paper.thaleia.domain.DailyStatistics
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.LogCategory
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.domain.LogLabelItem
import com.paper.thaleia.domain.StatisticsFilter
import com.paper.thaleia.domain.StatisticsRange
import com.paper.thaleia.ui.LocalCategoryOrder
import com.paper.thaleia.ui.LocalCustomLogCatalog
import com.paper.thaleia.ui.LogLabelChip
import com.paper.thaleia.ui.combinedCategoryOrderKeys
import com.paper.thaleia.ui.core.SkinActionButton
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinChip
import com.paper.thaleia.ui.core.SkinCollapseTriangle
import com.paper.thaleia.ui.core.SkinPageScaffold
import com.paper.thaleia.ui.iconRes
import com.paper.thaleia.ui.labelRes
import com.paper.thaleia.ui.theme.LocalSkin
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

internal enum class StatisticsView {
    GRAPHS,
    NUMBERS,
    CALENDAR,
    ADVANCED,
}

internal enum class AdvancedTab {
    CYCLE,
    PREGNANCY,
}

private val labelColorsLight = listOf(
    Color(0xFF9A452B),
    Color(0xFF6750A4),
    Color(0xFF2E7D32),
    Color(0xFF00838F),
    Color(0xFFC2185B),
    Color(0xFFEF6C00),
    Color(0xFF5D4037),
    Color(0xFF3949AB),
    Color(0xFF00796B),
)

private val labelColorsDark = listOf(
    Color(0xFFFFAB91),
    Color(0xFFCFBDFE),
    Color(0xFFA5D6A7),
    Color(0xFF80DEEA),
    Color(0xFFF48FB1),
    Color(0xFFFFB74D),
    Color(0xFFBCAAA4),
    Color(0xFF9FA8DA),
    Color(0xFF80CBC4),
)

private fun labelColor(label: LogLabel, darkTheme: Boolean): Color =
    labelColor(label.ordinal, darkTheme)

private fun labelColor(label: LogLabelItem, darkTheme: Boolean): Color = when (label) {
    is LogLabelItem.BuiltIn -> labelColor(label.label, darkTheme)
    is LogLabelItem.Custom -> labelColor(kotlin.math.abs(label.id.hashCode()), darkTheme)
}

private fun labelColor(index: Int, darkTheme: Boolean): Color {
    val colors = if (darkTheme) labelColorsDark else labelColorsLight
    return colors[index % colors.size]
}

private fun encodeKeySet(keys: Set<String>): String = keys.sorted().joinToString(",")

private fun decodeKeySet(raw: String): Set<String> =
    raw.split(',').filter { it.isNotBlank() }.toSet()

@Composable
private fun CollapseTriangle(
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String,
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(32.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        SkinCollapseTriangle(expanded = expanded)
    }
}

@Composable
private fun CollapsibleTitle(
    title: String,
    collapsed: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        CollapseTriangle(
            expanded = !collapsed,
            onToggle = onToggle,
            contentDescription = stringResource(R.string.statistics_toggle_section),
        )
    }
}

@Composable
private fun CollapsibleCard(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    SkinCard(modifier = modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        CollapsibleTitle(title = title, collapsed = !expanded, onToggle = onToggle)
        if (expanded) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = content,
            )
        }
    }
}

private fun visibleLabelItems(catalog: CustomLogCatalog, categoryKey: String): List<LogLabelItem> =
    catalog.orderedLabelItems(categoryKey).filterNot { item ->
        item is LogLabelItem.BuiltIn && item.label in catalog.hiddenBuiltInLabels
    }

@Composable
private fun labelItemName(item: LogLabelItem): String = when (item) {
    is LogLabelItem.BuiltIn -> stringResource(item.label.labelRes())
    is LogLabelItem.Custom -> item.label.name
}

@Composable
private fun StatsLabelChip(
    item: LogLabelItem,
    selected: Boolean,
    onToggle: (LogLabelItem) -> Unit,
) {
    when (item) {
        is LogLabelItem.BuiltIn -> LogLabelChip(
            label = item.label,
            selected = selected,
            enabled = true,
            onToggle = { onToggle(item) },
        )
        is LogLabelItem.Custom -> SkinChip(
            label = item.label.name,
            selected = selected,
            onClick = { onToggle(item) },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_graph),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            },
        )
    }
}

private data class ChartSeries(
    val values: List<Float?>,
    val color: Color,
)

private data class AxisLabel(
    val value: Float,
    val text: String,
)

@StringRes
internal fun StatisticsRange.labelRes(): Int = when (this) {
    StatisticsRange.ONE_MONTH -> R.string.statistics_range_1_month
    StatisticsRange.THREE_MONTHS -> R.string.statistics_range_3_months
    StatisticsRange.SIX_MONTHS -> R.string.statistics_range_6_months
    StatisticsRange.TWELVE_MONTHS -> R.string.statistics_range_12_months
}

@Composable
fun StatisticsRoute(
    viewModel: StatisticsViewModel,
) {
    val uiState by viewModel.uiState.collectAsState()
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
    LaunchedEffect(Unit) { viewModel.refresh() }
    StatisticsScreen(
        uiState = uiState,
        onRangeSelected = viewModel::setRange,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StatisticsScreen(
    uiState: StatisticsUiState,
    onRangeSelected: (StatisticsRange) -> Unit,
) {
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val categoryOrder = LocalCategoryOrder.current
    val catalog = LocalCustomLogCatalog.current
    val filterGroups = calendarFilterGroups(categoryOrder, catalog)
    var exporting by remember { mutableStateOf(false) }
    var selectedKeys by rememberSaveable { mutableStateOf("") }
    var viewName by rememberSaveable { mutableStateOf(StatisticsView.GRAPHS.name) }
    var advancedTabName by rememberSaveable { mutableStateOf(AdvancedTab.CYCLE.name) }
    var calendarFilterKey by rememberSaveable { mutableStateOf("") }
    val selectedIds = selectedKeys
        .split(',')
        .filter { it.isNotBlank() }
        .toSet()
    val view = StatisticsView.entries.firstOrNull { it.name == viewName } ?: StatisticsView.GRAPHS
    val advancedTab = AdvancedTab.entries.firstOrNull { it.name == advancedTabName } ?: AdvancedTab.CYCLE
    val exportErrorMessage = stringResource(R.string.statistics_export_failed)
    val saveSuccessMessage = stringResource(R.string.statistics_save_success)
    val canExport = uiState.hasData && uiState.statistics != null && !uiState.isLoading && !uiState.hasError
    var pendingSaveFile by remember { mutableStateOf<File?>(null) }
    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        val file = pendingSaveFile
        pendingSaveFile = null
        if (uri == null || file == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                saveStatisticsPdf(context, file, uri)
            }
            snackbarHostState.showSnackbar(
                if (saved) saveSuccessMessage else exportErrorMessage,
            )
        }
    }

    fun exportPdf(save: Boolean) {
        val statistics = uiState.statistics ?: return
        if (!canExport || exporting) return
        exporting = true
        val filter = filterGroups
            .asSequence()
            .flatMap { it.entries.asSequence() }
            .firstOrNull { it.key == calendarFilterKey }
            ?.filter
        scope.launch {
            val file = withContext(Dispatchers.IO) {
                runCatching {
                    StatisticsPdfExporter.export(
                        context = context,
                        statistics = statistics,
                        range = uiState.range,
                        view = view,
                        selectedLabels = selectedIds,
                        selectedFilter = filter,
                        categoryOrder = categoryOrder,
                        catalog = catalog,
                        advanced = uiState.advanced,
                    )
                }.getOrNull()
            }
            exporting = false
            if (file == null) {
                snackbarHostState.showSnackbar(exportErrorMessage)
            } else if (save) {
                pendingSaveFile = file
                saveLauncher.launch(file.name)
            } else {
                shareStatisticsPdf(context, file)
            }
        }
    }

    fun toggleLabel(item: LogLabelItem) {
        // Read the latest selection from the state so an older callback never uses a stale set.
        val current = selectedKeys
            .split(',')
            .filter { it.isNotBlank() }
            .toSet()
        val next = if (item.id in current) current - item.id else current + item.id
        selectedKeys = next.sorted().joinToString(",")
    }

    SkinPageScaffold(
        title = stringResource(R.string.statistics_title),
        kicker = stringResource(R.string.appearance_preview_insights),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        actions = {
            SkinActionButton(
                onClick = { exportPdf(save = false) },
                enabled = canExport && !exporting,
                contentDescription = stringResource(R.string.statistics_export_pdf),
                iconRes = LocalSkin.current.icons.export,
            )
            SkinActionButton(
                onClick = { exportPdf(save = true) },
                enabled = canExport && !exporting,
                contentDescription = stringResource(R.string.statistics_save_pdf),
                iconRes = LocalSkin.current.icons.save,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                StatisticsSection(titleRes = R.string.statistics_section_range) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        StatisticsRange.entries.forEach { range ->
                            SkinChip(
                                label = stringResource(range.labelRes()),
                                selected = uiState.range == range,
                                onClick = { onRangeSelected(range) },
                            )
                        }
                    }
                }
                StatisticsSection(titleRes = R.string.statistics_section_view) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        SkinChip(
                            label = stringResource(R.string.statistics_view_graphs),
                            selected = view == StatisticsView.GRAPHS,
                            onClick = { viewName = StatisticsView.GRAPHS.name },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_graph),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                        SkinChip(
                            label = stringResource(R.string.statistics_view_numbers),
                            selected = view == StatisticsView.NUMBERS,
                            onClick = { viewName = StatisticsView.NUMBERS.name },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_numbers),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                        SkinChip(
                            label = stringResource(R.string.statistics_view_calendar),
                            selected = view == StatisticsView.CALENDAR,
                            onClick = { viewName = StatisticsView.CALENDAR.name },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_calendar),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                        SkinChip(
                            label = stringResource(R.string.statistics_view_advanced),
                            selected = view == StatisticsView.ADVANCED,
                            onClick = { viewName = StatisticsView.ADVANCED.name },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_graph),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                    }
                }
            }

            when {
                uiState.isLoading -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                uiState.hasError -> {
                    Text(
                        text = stringResource(R.string.statistics_error),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(24.dp),
                    )
                }

                else -> {
                    val statistics = uiState.statistics
                    if (statistics == null || (!uiState.hasData && view != StatisticsView.ADVANCED)) {
                        Text(
                            text = stringResource(R.string.statistics_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp),
                        )
                    } else if (view == StatisticsView.GRAPHS) {
                        GraphsView(
                            statistics = statistics,
                            selectedIds = selectedIds,
                            darkTheme = darkTheme,
                            onToggleLabel = ::toggleLabel,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 8.dp),
                        )
                    } else if (view == StatisticsView.NUMBERS) {
                        NumbersView(
                            statistics = statistics,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 8.dp),
                        )
                    } else if (view == StatisticsView.ADVANCED) {
                        AdvancedStatisticsView(
                            advanced = uiState.advanced,
                            tab = advancedTab,
                            onSelectTab = { advancedTabName = it.name },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 8.dp),
                        )
                    } else {
                        CalendarBandView(
                            statistics = statistics,
                            groups = filterGroups,
                            selectedKey = calendarFilterKey,
                            onSelectKey = { key ->
                                calendarFilterKey = if (calendarFilterKey == key) "" else key
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdvancedStatisticsView(
    advanced: AdvancedStatistics?,
    tab: AdvancedTab,
    onSelectTab: (AdvancedTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SkinChip(
                label = stringResource(R.string.advanced_tab_cycle),
                selected = tab == AdvancedTab.CYCLE,
                onClick = { onSelectTab(AdvancedTab.CYCLE) },
            )
            SkinChip(
                label = stringResource(R.string.advanced_tab_pregnancy),
                selected = tab == AdvancedTab.PREGNANCY,
                onClick = { onSelectTab(AdvancedTab.PREGNANCY) },
            )
        }
        if (advanced == null) {
            Text(
                text = stringResource(R.string.advanced_no_data),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else if (tab == AdvancedTab.CYCLE) {
            AdvancedCycleView(advanced)
        } else {
            AdvancedPregnancyView(advanced)
        }
    }
}

@Composable
private fun AdvancedCycleView(advanced: AdvancedStatistics) {
    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember(locale) { DateTimeFormatter.ofPattern("d MMM yyyy", locale) }
    val monthFormatter = remember(locale) { DateTimeFormatter.ofPattern("MMM yyyy", locale) }
    var collapsedRaw by rememberSaveable { mutableStateOf("") }
    val collapsedKeys = remember(collapsedRaw) { decodeKeySet(collapsedRaw) }
    fun toggle(key: String) {
        val next = if (key in collapsedKeys) collapsedKeys - key else collapsedKeys + key
        collapsedRaw = encodeKeySet(next)
    }
    val hasCycles = advanced.cycleLengths.isNotEmpty()
    if (!hasCycles) {
        Text(
            text = stringResource(R.string.advanced_no_data),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (hasCycles) {
        CollapsibleCard(
            title = stringResource(R.string.advanced_cycle_summary_title),
            expanded = "summary" !in collapsedKeys,
            onToggle = { toggle("summary") },
        ) {
            AdvancedStatRow(
                stringResource(R.string.advanced_average_cycle),
                stringResource(R.string.advanced_days_value, advanced.averageCycleLengthDays ?: 0),
            )
            AdvancedStatRow(
                stringResource(R.string.advanced_shortest_cycle),
                stringResource(R.string.advanced_days_value, advanced.shortestCycleDays ?: 0),
            )
            AdvancedStatRow(
                stringResource(R.string.advanced_longest_cycle),
                stringResource(R.string.advanced_days_value, advanced.longestCycleDays ?: 0),
            )
            advanced.averagePeriodDurationDays?.let { days ->
                AdvancedStatRow(
                    stringResource(R.string.advanced_average_period),
                    stringResource(R.string.advanced_days_value, days),
                )
            }
            AdvancedStatRow(
                stringResource(R.string.advanced_regularity),
                stringResource(
                    when (advanced.regularity) {
                        CycleRegularity.REGULAR -> R.string.advanced_regularity_regular
                        CycleRegularity.SLIGHTLY_IRREGULAR -> R.string.advanced_regularity_slightly
                        CycleRegularity.IRREGULAR -> R.string.advanced_regularity_irregular
                        CycleRegularity.UNKNOWN -> R.string.advanced_regularity_unknown
                    },
                ),
            )
            if (advanced.variabilityDays != null && advanced.regularity != CycleRegularity.UNKNOWN) {
                Text(
                    text = stringResource(
                        R.string.advanced_variability,
                        advanced.variabilityDays,
                        String.format(locale, "%.1f", advanced.variabilityStdDev ?: 0.0),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (advanced.regularity == CycleRegularity.UNKNOWN) {
                Text(
                    text = stringResource(R.string.advanced_regularity_missing_data),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        CollapsibleCard(
            title = stringResource(R.string.advanced_history_title),
            expanded = "history" !in collapsedKeys,
            onToggle = { toggle("history") },
        ) {
            val recentLengths = advanced.cycleLengths.takeLast(10)
            val maxLength = recentLengths.maxOf { it.lengthDays }.coerceAtLeast(1)
            recentLengths.forEach { entry ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = entry.startDate.format(monthFormatter),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.width(72.dp),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((entry.lengthDays.toFloat() / maxLength).coerceIn(0.05f, 1f))
                                .height(10.dp)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                    Text(
                        text = stringResource(R.string.advanced_days_value, entry.lengthDays),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.width(56.dp),
                        textAlign = TextAlign.End,
                    )
                }
            }
        }

        CollapsibleCard(
            title = stringResource(R.string.advanced_monthly_title),
            expanded = "monthly" !in collapsedKeys,
            onToggle = { toggle("monthly") },
        ) {
            advanced.monthComparisons.forEach { month ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = month.month.format(monthFormatter),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MonthMetric(month.loggedDays, R.string.advanced_month_logged)
                        MonthMetric(month.periodDays, R.string.advanced_month_period)
                        MonthMetric(month.cycleStarts, R.string.advanced_month_starts)
                    }
                }
            }
        }

        CollapsibleCard(
            title = stringResource(R.string.advanced_symptoms_title),
            expanded = "symptoms" !in collapsedKeys,
            onToggle = { toggle("symptoms") },
        ) {
            if (advanced.symptomPhaseFrequencies.isEmpty()) {
                Text(
                    text = stringResource(R.string.advanced_symptoms_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                advanced.symptomPhaseFrequencies.forEach { row ->
                    Text(
                        text = stringResource(
                            R.string.advanced_symptom_row,
                            stringResource(row.label.labelRes()),
                            stringResource(row.phase.labelRes()),
                            row.cyclesWithLabel,
                            row.totalCycles,
                            row.percent,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }

    val prediction = advanced.prediction
    CollapsibleCard(
        title = stringResource(R.string.advanced_prediction_title),
        expanded = "prediction" !in collapsedKeys,
        onToggle = { toggle("prediction") },
    ) {
        when {
            !advanced.predictionsEnabled -> Text(
                text = stringResource(R.string.advanced_prediction_disabled),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            prediction == null -> Text(
                text = stringResource(R.string.advanced_not_enough_data),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> {
                Text(
                    text = stringResource(
                        R.string.advanced_prediction_range,
                        prediction.earliest.format(dateFormatter),
                        prediction.latest.format(dateFormatter),
                        prediction.basedOnCycles,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.advanced_prediction_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MonthMetric(count: Int, @StringRes labelRes: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AdvancedPregnancyView(advanced: AdvancedStatistics) {
    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember(locale) { DateTimeFormatter.ofPattern("d MMM yyyy", locale) }
    val pregnancy = advanced.pregnancy
    var collapsedRaw by rememberSaveable { mutableStateOf("") }
    val collapsedKeys = remember(collapsedRaw) { decodeKeySet(collapsedRaw) }
    fun toggle(key: String) {
        val next = if (key in collapsedKeys) collapsedKeys - key else collapsedKeys + key
        collapsedRaw = encodeKeySet(next)
    }
    if (!pregnancy.active) {
        Text(
            text = stringResource(R.string.advanced_pregnancy_none),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    CollapsibleCard(
        title = stringResource(R.string.advanced_pregnancy_title),
        expanded = "overview" !in collapsedKeys,
        onToggle = { toggle("overview") },
    ) {
        if (pregnancy.week != null && pregnancy.dayInWeek != null && pregnancy.trimester != null) {
            Text(
                text = stringResource(
                    R.string.advanced_pregnancy_week,
                    pregnancy.week,
                    pregnancy.dayInWeek,
                    pregnancy.trimester,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        pregnancy.dueDate?.let { due ->
            AdvancedStatRow(
                stringResource(R.string.advanced_pregnancy_due),
                due.format(dateFormatter),
            )
        }
        pregnancy.startDate?.let { start ->
            AdvancedStatRow(
                stringResource(R.string.advanced_pregnancy_start),
                start.format(dateFormatter),
            )
        }
        Text(
            text = stringResource(
                R.string.advanced_pregnancy_logs,
                pregnancy.loggedDays,
                pregnancy.appointmentCount,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    CollapsibleCard(
        title = stringResource(R.string.advanced_pregnancy_weight_title),
        expanded = "weight" !in collapsedKeys,
        onToggle = { toggle("weight") },
    ) {
        if (pregnancy.weightCount == 0) {
            Text(
                text = stringResource(R.string.advanced_pregnancy_no_weight),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            val first = pregnancy.firstWeightKg
            val latest = pregnancy.latestWeightKg
            if (first != null && latest != null) {
                Text(
                    text = stringResource(
                        R.string.advanced_pregnancy_weight_values,
                        formatWeight(locale, first),
                        formatWeight(locale, latest),
                        formatWeight(locale, latest - first, signed = true),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            val average = pregnancy.averageWeightKg
            val min = pregnancy.minWeightKg
            val max = pregnancy.maxWeightKg
            if (average != null && min != null && max != null) {
                Text(
                    text = stringResource(
                        R.string.advanced_pregnancy_weight_stats,
                        formatWeight(locale, average),
                        formatWeight(locale, min),
                        formatWeight(locale, max),
                        pregnancy.weightCount,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AdvancedStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.End,
        )
    }
}

private fun formatWeight(locale: Locale, value: Float, signed: Boolean = false): String {
    val pattern = if (signed) "%+.1f" else "%.1f"
    return String.format(locale, pattern, value)
}

@Composable
private fun StatisticsSection(
    @StringRes titleRes: Int,
    content: @Composable () -> Unit,
) {
    var expanded by rememberSaveable(titleRes) { mutableStateOf(true) }
    SkinCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(end = 28.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (expanded) content()
            }
            CollapseTriangle(
                expanded = expanded,
                onToggle = { expanded = !expanded },
                modifier = Modifier.align(Alignment.TopEnd),
                contentDescription = stringResource(R.string.statistics_toggle_section),
            )
        }
    }
}

@Composable
private fun GraphsView(
    statistics: DailyStatistics,
    selectedIds: Set<String>,
    darkTheme: Boolean,
    onToggleLabel: (LogLabelItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val categoryOrder = LocalCategoryOrder.current
    val catalog = LocalCustomLogCatalog.current
    val categoryKeys = combinedCategoryOrderKeys(categoryOrder, catalog)
    var collapsedRaw by rememberSaveable { mutableStateOf("") }
    val collapsedKeys = remember(collapsedRaw) { decodeKeySet(collapsedRaw) }
    fun toggle(key: String) {
        val next = if (key in collapsedKeys) collapsedKeys - key else collapsedKeys + key
        collapsedRaw = encodeKeySet(next)
    }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        categoryKeys.forEach { categoryKey ->
            val category = LogCategory.fromKey(categoryKey)
            val collapsed = categoryKey in collapsedKeys
            val onToggle = { toggle(categoryKey) }
            when {
                category == LogCategory.FLOW -> FlowCard(
                    statistics = statistics,
                    selectedIds = selectedIds,
                    darkTheme = darkTheme,
                    onToggleLabel = onToggleLabel,
                    items = visibleLabelItems(catalog, categoryKey),
                    collapsed = collapsed,
                    onToggle = onToggle,
                )
                category == LogCategory.WEIGHT -> WeightCard(
                    statistics = statistics,
                    collapsed = collapsed,
                    onToggle = onToggle,
                )
                category != null -> LabelCategoryCard(
                    title = stringResource(category.labelRes()),
                    statistics = statistics,
                    items = visibleLabelItems(catalog, categoryKey),
                    selectedIds = selectedIds,
                    darkTheme = darkTheme,
                    onToggleLabel = onToggleLabel,
                    collapsed = collapsed,
                    onToggle = onToggle,
                )
                else -> {
                    val customCategory = catalog.category(categoryKey) ?: return@forEach
                    if (catalog.isCategoryHidden(categoryKey)) return@forEach
                    val items = visibleLabelItems(catalog, categoryKey)
                    if (items.isNotEmpty()) {
                        LabelCategoryCard(
                            title = customCategory.name,
                            statistics = statistics,
                            items = items,
                            selectedIds = selectedIds,
                            darkTheme = darkTheme,
                            onToggleLabel = onToggleLabel,
                            collapsed = collapsed,
                            onToggle = onToggle,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NumbersView(
    statistics: DailyStatistics,
    modifier: Modifier = Modifier,
) {
    val categoryOrder = LocalCategoryOrder.current
    val catalog = LocalCustomLogCatalog.current
    val categoryKeys = combinedCategoryOrderKeys(categoryOrder, catalog)
    val days = statistics.dates.size
    var collapsedRaw by rememberSaveable { mutableStateOf("") }
    val collapsedKeys = remember(collapsedRaw) { decodeKeySet(collapsedRaw) }
    fun toggle(key: String) {
        val next = if (key in collapsedKeys) collapsedKeys - key else collapsedKeys + key
        collapsedRaw = encodeKeySet(next)
    }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        categoryKeys.forEach { categoryKey ->
            val category = LogCategory.fromKey(categoryKey)
            val customCategory = if (category == null) catalog.category(categoryKey) else null
            if (customCategory != null && catalog.isCategoryHidden(categoryKey)) return@forEach
            val items = if (category == null) visibleLabelItems(catalog, categoryKey) else emptyList()
            if (customCategory != null && items.isEmpty()) return@forEach
            val title = if (category != null) stringResource(category.labelRes()) else customCategory!!.name
            val collapsed = categoryKey in collapsedKeys
            SkinCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CollapsibleTitle(
                        title = title,
                        collapsed = collapsed,
                        onToggle = { toggle(categoryKey) },
                    )
                    if (!collapsed) {
                        val loggedDays = statistics.categoryLoggedDays(categoryKey, catalog)
                        val notLoggedDays = (days - loggedDays).coerceAtLeast(0)
                        Text(
                            text = pluralStringResource(
                                R.plurals.statistics_days_not_logged,
                                notLoggedDays,
                                notLoggedDays,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (category == LogCategory.WEIGHT) {
                            NumberStatRow(
                                iconRes = R.drawable.ic_graph,
                                label = stringResource(R.string.statistics_numbers_weight_logged),
                                count = loggedDays,
                                days = days,
                            )
                        } else {
                            val labelItems = if (category != null) visibleLabelItems(catalog, categoryKey) else items
                            labelItems.forEach { item ->
                                NumberStatRow(
                                    iconRes = when (item) {
                                        is LogLabelItem.BuiltIn -> item.label.iconRes()
                                        is LogLabelItem.Custom -> R.drawable.ic_graph
                                    },
                                    label = labelItemName(item),
                                    count = statistics.labelDayCount(item.id),
                                    days = days,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumberStatRow(
    iconRes: Int,
    label: String,
    count: Int,
    days: Int,
) {
    val locale = LocalConfiguration.current.locales[0]
    val percent = if (days > 0) count * 100f / days else 0f
    val percentText = String.format(locale, "%.1f", percent)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = pluralStringResource(
                R.plurals.statistics_numbers_value,
                count,
                count,
                percentText,
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowCard(
    statistics: DailyStatistics,
    selectedIds: Set<String>,
    darkTheme: Boolean,
    onToggleLabel: (LogLabelItem) -> Unit,
    items: List<LogLabelItem>,
    collapsed: Boolean,
    onToggle: () -> Unit,
) {
    val flowLabels = listOf(
        AxisLabel(0f, ""),
        AxisLabel(1f, stringResource(R.string.day_log_flow_light)),
        AxisLabel(2f, stringResource(R.string.day_log_flow_medium)),
        AxisLabel(3f, stringResource(R.string.day_log_flow_heavy)),
    )
    SkinCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CollapsibleTitle(
                title = stringResource(R.string.log_category_flow),
                collapsed = collapsed,
                onToggle = onToggle,
            )
            if (!collapsed) {
                DailyLineChart(
                    dates = statistics.dates,
                    series = listOf(
                        ChartSeries(
                            values = statistics.flowValues,
                            color = MaterialTheme.colorScheme.primary,
                        ),
                    ),
                    maxValue = 3f,
                    yLabels = flowLabels,
                    contentDescription = stringResource(R.string.statistics_flow_chart_description),
                    showLines = false,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items.forEach { item ->
                        StatsLabelChip(
                            item = item,
                            selected = item.id in selectedIds,
                            onToggle = onToggleLabel,
                        )
                    }
                }
                val flowSelected = items.filter { it.id in selectedIds }
                if (flowSelected.isNotEmpty()) {
                    LabelLineChart(
                        statistics = statistics,
                        items = flowSelected,
                        darkTheme = darkTheme,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LabelCategoryCard(
    title: String,
    statistics: DailyStatistics,
    items: List<LogLabelItem>,
    selectedIds: Set<String>,
    darkTheme: Boolean,
    onToggleLabel: (LogLabelItem) -> Unit,
    collapsed: Boolean,
    onToggle: () -> Unit,
) {
    SkinCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CollapsibleTitle(title = title, collapsed = collapsed, onToggle = onToggle)
            if (!collapsed) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items.forEach { item ->
                        StatsLabelChip(
                            item = item,
                            selected = item.id in selectedIds,
                            onToggle = onToggleLabel,
                        )
                    }
                }
                val categorySelected = items.filter { it.id in selectedIds }
                if (categorySelected.isEmpty()) {
                    Text(
                        text = stringResource(R.string.statistics_select_labels),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LabelLineChart(
                        statistics = statistics,
                        items = categorySelected,
                        darkTheme = darkTheme,
                    )
                }
            }
        }
    }
}

@Composable
private fun LabelLineChart(
    statistics: DailyStatistics,
    items: List<LogLabelItem>,
    darkTheme: Boolean,
) {
    val series = items.map { item ->
        ChartSeries(
            values = statistics.labelValues(item.id).map { if (it > 0f) it else null },
            color = labelColor(item, darkTheme),
        )
    }
    DailyLineChart(
        dates = statistics.dates,
        series = series,
        maxValue = 1f,
        yLabels = emptyList(),
        contentDescription = stringResource(R.string.statistics_label_chart_description),
        showGrid = false,
        showLines = false,
        dotLanes = true,
    )
    FlowRowLegend(items = items, darkTheme = darkTheme)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowLegend(items: List<LogLabelItem>, darkTheme: Boolean) {
    if (items.isEmpty()) return
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items.forEach { item ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    painter = painterResource(
                        when (item) {
                            is LogLabelItem.BuiltIn -> item.label.iconRes()
                            is LogLabelItem.Custom -> R.drawable.ic_graph
                        },
                    ),
                    contentDescription = null,
                    tint = labelColor(item, darkTheme),
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = labelItemName(item),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun WeightCard(
    statistics: DailyStatistics,
    collapsed: Boolean,
    onToggle: () -> Unit,
) {
    val values = statistics.weightValues
    val present = values.filterNotNull()
    SkinCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CollapsibleTitle(
                title = stringResource(R.string.log_category_weight),
                collapsed = collapsed,
                onToggle = onToggle,
            )
            if (!collapsed) {
                if (present.isEmpty()) {
                    Text(
                        text = stringResource(R.string.statistics_weight_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    val minWeight = floor(present.min()).toFloat()
                    val maxWeight = ceil(present.max()).toFloat()
                    val minValue = if (maxWeight - minWeight < 2f) minWeight - 1f else minWeight
                    val maxValue = if (maxWeight - minWeight < 2f) maxWeight + 1f else maxWeight
                    val midValue = (minValue + maxValue) / 2f
                    // Carry the last weight forward so the line stays continuous across gaps.
                    val filledValues = values.runningFold<Float?, Float?>(null) { last, value ->
                        value ?: last
                    }.drop(1)
                    DailyLineChart(
                        dates = statistics.dates,
                        series = listOf(
                            ChartSeries(
                                values = filledValues,
                                color = MaterialTheme.colorScheme.primary,
                            ),
                        ),
                        minValue = minValue,
                        maxValue = maxValue,
                        yLabels = listOf(
                            AxisLabel(minValue, formatKgLabel(minValue)),
                            AxisLabel(midValue, formatKgLabel(midValue)),
                            AxisLabel(maxValue, formatKgLabel(maxValue)),
                        ),
                        contentDescription = stringResource(R.string.statistics_weight_chart_description),
                    )
                }
            }
        }
    }
}

private fun formatKgLabel(value: Float): String {
    val rounded = (value * 10f).roundToInt() / 10f
    val text = if (rounded == rounded.toInt().toFloat()) {
        rounded.toInt().toString()
    } else {
        rounded.toString()
    }
    return "$text kg"
}

private data class HitPoint(
    val position: Offset,
    val date: LocalDate,
)

@Composable
private fun DailyLineChart(
    dates: List<LocalDate>,
    series: List<ChartSeries>,
    maxValue: Float,
    yLabels: List<AxisLabel>,
    contentDescription: String,
    minValue: Float = 0f,
    showGrid: Boolean = true,
    showLines: Boolean = true,
    dotLanes: Boolean = false,
) {
    val locale = LocalConfiguration.current.locales[0]
    val monthFormatter = DateTimeFormatter.ofPattern("MMM", locale)
    val dateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", locale)
    val textMeasurer = rememberTextMeasurer()
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val labelStyle = TextStyle(fontSize = 10.sp, color = labelColor)
    val density = LocalDensity.current
    val hitPoints = remember { mutableListOf<HitPoint>() }
    var selectedHit by remember { mutableStateOf<HitPoint?>(null) }

    LaunchedEffect(selectedHit) {
        if (selectedHit != null) {
            delay(2500)
            selectedHit = null
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp),
    ) {
        val bubbleMaxX = maxWidth - 76.dp
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .semantics { this.contentDescription = contentDescription }
                .pointerInput(dates, series) {
                    detectTapGestures { tap ->
                        val nearest = hitPoints.minByOrNull {
                            (it.position - tap).getDistance()
                        }
                        selectedHit = nearest?.takeIf {
                            (it.position - tap).getDistance() <= 24.dp.toPx()
                        }
                    }
                },
        ) {
            val leftPadding = if (showGrid) 36.dp.toPx() else 8.dp.toPx()
            val bottomPadding = 24.dp.toPx()
            val topPadding = 8.dp.toPx()
            val rightPadding = 8.dp.toPx()
            val chartWidth = size.width - leftPadding - rightPadding
            val chartHeight = size.height - topPadding - bottomPadding
            val range = (maxValue - minValue).takeIf { it > 0f } ?: 1f
            val pointCount = dates.size
            val plotTop = topPadding
            val plotBottom = topPadding + chartHeight
            hitPoints.clear()

            fun yFor(value: Float): Float {
                val ratio = ((value - minValue) / range).coerceIn(0f, 1f)
                return plotTop + (plotBottom - plotTop) * (1f - ratio)
            }

            fun laneY(seriesIndex: Int): Float =
                plotTop + chartHeight * (seriesIndex + 0.5f) / series.size

            fun xFor(index: Int): Float {
                if (pointCount <= 1) return leftPadding + chartWidth / 2f
                return leftPadding + chartWidth * index / (pointCount - 1)
            }

            if (showGrid) {
                val gridSteps = 3
                for (step in 0..gridSteps) {
                    val value = minValue + range * step / gridSteps
                    val y = yFor(value)
                    drawLine(
                        color = gridColor,
                        start = Offset(leftPadding, y),
                        end = Offset(size.width - rightPadding, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }

            // Y labels at their values.
            yLabels.forEach { label ->
                if (label.text.isNotEmpty()) {
                    val measured = textMeasurer.measure(label.text, labelStyle)
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            x = leftPadding - measured.size.width - 4.dp.toPx(),
                            y = yFor(label.value) - measured.size.height / 2f,
                        ),
                    )
                }
            }

            // X labels: one per month, every other month when there are many months.
            val monthStarts = dates.indices.filter { index ->
                index == 0 || dates[index].dayOfMonth == 1
            }
            val labelStep = if (monthStarts.size > 6) 2 else 1
            monthStarts.forEachIndexed { order, dateIndex ->
                if (order % labelStep == 0 || dateIndex == dates.lastIndex) {
                    val label = dates[dateIndex].format(monthFormatter)
                    val measured = textMeasurer.measure(label, labelStyle)
                    val x = (xFor(dateIndex) - measured.size.width / 2f)
                        .coerceIn(leftPadding, size.width - rightPadding - measured.size.width)
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(x, size.height - bottomPadding + 6.dp.toPx()),
                    )
                }
            }

            // Lines and points for each series.
            val pointRadius = when {
                pointCount > 120 -> 1.6.dp.toPx()
                series.size > 1 -> 2.5.dp.toPx()
                else -> 3.5.dp.toPx()
            }
            val haloRadius = if (pointCount <= 60) pointRadius + 3.dp.toPx() else pointRadius
            val drawHalos = pointCount <= 60
            series.forEachIndexed { seriesIndex, chartSeries ->
                fun pointY(value: Float): Float =
                    if (dotLanes) laneY(seriesIndex) else yFor(value)

                if (showLines) {
                    val path = Path()
                    var started = false
                    chartSeries.values.forEachIndexed { index, value ->
                        if (value == null || index >= pointCount) {
                            started = false
                            return@forEachIndexed
                        }
                        val point = Offset(xFor(index), pointY(value))
                        if (!started) {
                            path.moveTo(point.x, point.y)
                            started = true
                        } else {
                            path.lineTo(point.x, point.y)
                        }
                    }
                    if (started) {
                        drawPath(
                            path = path,
                            color = chartSeries.color,
                            style = Stroke(width = if (pointCount > 120) 1.5.dp.toPx() else 2.dp.toPx()),
                        )
                    }
                }
                chartSeries.values.forEachIndexed { index, value ->
                    if (value == null || index >= pointCount) return@forEachIndexed
                    val point = Offset(xFor(index), pointY(value))
                    hitPoints.add(HitPoint(point, dates[index]))
                    if (drawHalos && !dotLanes) {
                        drawCircle(
                            color = chartSeries.color.copy(alpha = 0.25f),
                            radius = haloRadius,
                            center = point,
                        )
                    }
                    drawCircle(
                        color = chartSeries.color,
                        radius = pointRadius,
                        center = point,
                    )
                }
            }
        }
        selectedHit?.let { hit ->
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(
                        x = with(density) { hit.position.x.toDp() }
                            .minus(34.dp)
                            .coerceIn(0.dp, bubbleMaxX.coerceAtLeast(0.dp)),
                        y = with(density) { hit.position.y.toDp() }
                            .minus(30.dp)
                            .coerceAtLeast(0.dp),
                    ),
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                tonalElevation = 2.dp,
            ) {
                Text(
                    text = hit.date.format(dateFormatter),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                )
            }
        }
    }
}

private data class CalendarFilterEntry(
    val key: String,
    val label: String,
    val filter: StatisticsFilter,
    val iconRes: Int? = null,
)

private data class CalendarFilterGroup(
    val title: String,
    val entries: List<CalendarFilterEntry>,
)

@Composable
private fun calendarFilterGroups(
    categoryOrder: List<LogCategory>,
    catalog: CustomLogCatalog,
): List<CalendarFilterGroup> {
    val groups = mutableListOf<CalendarFilterGroup>()
    combinedCategoryOrderKeys(categoryOrder, catalog).forEach { categoryKey ->
        val category = LogCategory.fromKey(categoryKey)
        when {
            category == LogCategory.FLOW -> groups += CalendarFilterGroup(
                title = stringResource(R.string.log_category_flow),
                entries = listOf(
                    CalendarFilterEntry(
                        "period",
                        stringResource(R.string.statistics_filter_period),
                        StatisticsFilter.PERIOD_DAY,
                        R.drawable.ic_phase_menstrual,
                    ),
                    CalendarFilterEntry(
                        "pregnancy",
                        stringResource(R.string.statistics_filter_pregnancy),
                        StatisticsFilter.PREGNANCY_DAY,
                        R.drawable.ic_baby,
                    ),
                    CalendarFilterEntry(
                        "flow_light",
                        stringResource(R.string.day_log_flow_light),
                        StatisticsFilter.FLOW_LEVEL(FlowLevel.LIGHT),
                        R.drawable.ic_flow_light,
                    ),
                    CalendarFilterEntry(
                        "flow_medium",
                        stringResource(R.string.day_log_flow_medium),
                        StatisticsFilter.FLOW_LEVEL(FlowLevel.MEDIUM),
                        R.drawable.ic_flow_medium,
                    ),
                    CalendarFilterEntry(
                        "flow_heavy",
                        stringResource(R.string.day_log_flow_heavy),
                        StatisticsFilter.FLOW_LEVEL(FlowLevel.HEAVY),
                        R.drawable.ic_flow_heavy,
                    ),
                ),
            )
            category == LogCategory.WEIGHT -> groups += CalendarFilterGroup(
                title = stringResource(R.string.log_category_weight),
                entries = listOf(
                    CalendarFilterEntry(
                        "weight",
                        stringResource(R.string.log_category_weight),
                        StatisticsFilter.WEIGHT_LOGGED,
                        R.drawable.ic_graph,
                    ),
                ),
            )
            else -> {
                val customCategory = if (category == null) catalog.category(categoryKey) else null
                if (category == null && (customCategory == null || catalog.isCategoryHidden(categoryKey))) {
                    return@forEach
                }
                val entries = visibleLabelItems(catalog, categoryKey).map { item ->
                    val label = when (item) {
                        is LogLabelItem.BuiltIn -> stringResource(item.label.labelRes())
                        is LogLabelItem.Custom -> item.label.name
                    }
                    CalendarFilterEntry(
                        key = "label_${item.id}",
                        label = label,
                        filter = when (item) {
                            is LogLabelItem.BuiltIn -> StatisticsFilter.LABEL(item.label)
                            is LogLabelItem.Custom -> StatisticsFilter.CUSTOM_LABEL(item.label.id)
                        },
                        iconRes = when (item) {
                            is LogLabelItem.BuiltIn -> item.label.iconRes()
                            is LogLabelItem.Custom -> R.drawable.ic_graph
                        },
                    )
                }
                if (entries.isNotEmpty()) {
                    groups += CalendarFilterGroup(
                        title = if (category != null) {
                            stringResource(category.labelRes())
                        } else {
                            customCategory!!.name
                        },
                        entries = entries,
                    )
                }
            }
        }
    }
    return groups
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarBandView(
    statistics: DailyStatistics,
    groups: List<CalendarFilterGroup>,
    selectedKey: String,
    onSelectKey: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val selectedFilter = groups
        .asSequence()
        .flatMap { it.entries.asSequence() }
        .firstOrNull { it.key == selectedKey }
        ?.filter
    val matchedDates = remember(statistics, selectedFilter) {
        if (selectedFilter == null) {
            emptySet()
        } else {
            statistics.matches(selectedFilter)
                .mapIndexedNotNull { index, matched -> statistics.dates[index].takeIf { matched } }
                .toSet()
        }
    }
    val bandItems = remember(statistics.startDate, statistics.endDate) {
        buildCalendarBandItems(statistics.startDate, statistics.endDate)
    }
    val weekdays = remember(locale) {
        (0..6).map { offset ->
            DayOfWeek.MONDAY.plus(offset.toLong()).getDisplayName(JavaTextStyle.SHORT, locale)
        }
    }
    val matchedColor = MaterialTheme.colorScheme.primary
    val plainColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    val monthFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("LLLL yyyy", locale)
    }

    BoxWithConstraints(modifier = modifier) {
        val filterMaxHeight = maxHeight * 0.40f
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = filterMaxHeight)
                    .verticalScroll(rememberScrollState()),
            ) {
                groups.forEach { group ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = group.title,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(78.dp),
                        )
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            items(group.entries, key = { it.key }) { entry ->
                                CalendarFilterChip(
                                    label = entry.label,
                                    iconRes = entry.iconRes,
                                    selected = entry.key == selectedKey,
                                    onClick = { onSelectKey(entry.key) },
                                )
                            }
                        }
                    }
                }
                if (selectedFilter == null) {
                    Text(
                        text = stringResource(R.string.statistics_select_filter),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 2.dp),
            ) {
                weekdays.forEach { weekday ->
                    Text(
                        text = weekday,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp),
                    )
                }
            }
            val listState = rememberLazyListState(
                initialFirstVisibleItemIndex = (bandItems.size - 6).coerceAtLeast(0),
            )
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 20.dp),
            ) {
            items(bandItems) { item ->
                when (item) {
                    is CalendarBandItem.MonthHeader -> Text(
                        text = item.month.format(monthFormatter),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 4.dp),
                    )
                    is CalendarBandItem.Week -> Row(modifier = Modifier.fillMaxWidth()) {
                        item.days.forEach { day ->
                            val background = when {
                                day == null -> Color.Transparent
                                day in matchedDates -> matchedColor
                                else -> plainColor
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(2.dp)
                                    .height(20.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(background)
                                    .semantics {
                                        if (day != null) contentDescription = day.toString()
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun CalendarFilterChip(
    label: String,
    iconRes: Int?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(50)
    val background = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = Modifier
            .height(26.dp)
            .clip(shape)
            .background(background)
            .border(
                width = 1.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = contentColor,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                lineHeight = 12.sp,
            ),
            color = contentColor,
            maxLines = 1,
        )
    }
}

private sealed interface CalendarBandItem {
    data class MonthHeader(val month: YearMonth) : CalendarBandItem
    data class Week(val days: List<LocalDate?>) : CalendarBandItem
}

private fun buildCalendarBandItems(
    startDate: LocalDate,
    endDate: LocalDate,
): List<CalendarBandItem> {
    val items = mutableListOf<CalendarBandItem>()
    var weekStart = startDate.with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    while (!weekStart.isAfter(endDate)) {
        val days = (0..6).map { offset ->
            val date = weekStart.plusDays(offset.toLong())
            date.takeIf { !it.isBefore(startDate) && !it.isAfter(endDate) }
        }
        val firstDayOfMonth = days.filterNotNull().firstOrNull { it.dayOfMonth == 1 }
        if (firstDayOfMonth != null) {
            items.add(CalendarBandItem.MonthHeader(YearMonth.from(firstDayOfMonth)))
        }
        items.add(CalendarBandItem.Week(days))
        weekStart = weekStart.plusWeeks(1)
    }
    return items
}
