package com.paper.thaleia.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.paper.thaleia.R
import com.paper.thaleia.domain.MonthlyStatistics
import com.paper.thaleia.domain.StatisticsRange
import com.paper.thaleia.domain.Symptom
import com.paper.thaleia.ui.labelRes
import java.time.format.DateTimeFormatter

private val symptomColorsLight = listOf(
    Color(0xFF9A452B),
    Color(0xFF6750A4),
    Color(0xFF2E7D32),
    Color(0xFF00838F),
    Color(0xFFC2185B),
    Color(0xFFEF6C00),
    Color(0xFF5D4037),
)

private val symptomColorsDark = listOf(
    Color(0xFFFFAB91),
    Color(0xFFCFBDFE),
    Color(0xFFA5D6A7),
    Color(0xFF80DEEA),
    Color(0xFFF48FB1),
    Color(0xFFFFB74D),
    Color(0xFFBCAAA4),
)

private fun symptomColor(symptom: Symptom, darkTheme: Boolean): Color {
    val colors = if (darkTheme) symptomColorsDark else symptomColorsLight
    return colors[symptom.ordinal % colors.size]
}

private data class ChartSeries(
    val values: List<Float?>,
    val color: Color,
)

private data class AxisLabel(
    val value: Float,
    val text: String,
)

@Composable
fun StatisticsRoute(
    viewModel: StatisticsViewModel,
    onBack: () -> Unit,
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
        onBack = onBack,
        onRangeSelected = viewModel::setRange,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StatisticsScreen(
    uiState: StatisticsUiState,
    onBack: () -> Unit,
    onRangeSelected: (StatisticsRange) -> Unit,
) {
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var selectedKeys by rememberSaveable { mutableStateOf(Symptom.CRAMPS.key) }
    val selectedSymptoms = selectedKeys
        .split(',')
        .mapNotNull(Symptom::fromKey)
        .sortedBy { it.ordinal }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.statistics_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text(stringResource(R.string.action_back))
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatisticsRange.entries.forEach { range ->
                    FilterChip(
                        selected = uiState.range == range,
                        onClick = { onRangeSelected(range) },
                        label = {
                            Text(
                                stringResource(
                                    if (range == StatisticsRange.SIX_MONTHS) {
                                        R.string.statistics_range_6_months
                                    } else {
                                        R.string.statistics_range_12_months
                                    },
                                ),
                            )
                        },
                    )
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
                    )
                }

                else -> {
                    val months = uiState.months
                    val flowValues = months.map { it.averageFlow }
                    val flowLabels = listOf(
                        AxisLabel(0f, ""),
                        AxisLabel(1f, stringResource(R.string.day_log_flow_light)),
                        AxisLabel(2f, stringResource(R.string.day_log_flow_medium)),
                        AxisLabel(3f, stringResource(R.string.day_log_flow_heavy)),
                    )

                    if (!uiState.hasData) {
                        Text(
                            text = stringResource(R.string.statistics_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.statistics_flow_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            StatisticsLineChart(
                                months = months,
                                series = listOf(
                                    ChartSeries(
                                        values = flowValues,
                                        color = MaterialTheme.colorScheme.primary,
                                    ),
                                ),
                                maxValue = 3f,
                                yLabels = flowLabels,
                                contentDescription = stringResource(
                                    R.string.statistics_flow_chart_description,
                                ),
                            )
                        }
                    }

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.statistics_symptoms_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Symptom.entries.forEach { entry ->
                                    FilterChip(
                                        selected = entry in selectedSymptoms,
                                        onClick = {
                                            val next = if (entry in selectedSymptoms) {
                                                selectedSymptoms - entry
                                            } else {
                                                selectedSymptoms + entry
                                            }
                                            selectedKeys = next
                                                .sortedBy { it.ordinal }
                                                .joinToString(",") { it.key }
                                        },
                                        label = { Text(stringResource(entry.labelRes())) },
                                    )
                                }
                            }
                            if (selectedSymptoms.isNotEmpty()) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    selectedSymptoms.forEach { symptom ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .background(symptomColor(symptom, darkTheme), CircleShape),
                                            )
                                            Text(
                                                text = stringResource(symptom.labelRes()),
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        }
                                    }
                                }
                            }
                            val series = selectedSymptoms.map { symptom ->
                                ChartSeries(
                                    values = months.map { month ->
                                        val count = month.symptomCounts[symptom] ?: 0
                                        val daysInMonth = month.month.lengthOfMonth()
                                        (count.toFloat() / daysInMonth).coerceIn(0f, 1f)
                                    },
                                    color = symptomColor(symptom, darkTheme),
                                )
                            }
                            StatisticsLineChart(
                                months = months,
                                series = series,
                                maxValue = 1f,
                                yLabels = listOf(
                                    AxisLabel(0f, "0%"),
                                    AxisLabel(0.5f, "50%"),
                                    AxisLabel(1f, "100%"),
                                ),
                                contentDescription = stringResource(
                                    R.string.statistics_symptom_chart_description,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatisticsLineChart(
    months: List<MonthlyStatistics>,
    series: List<ChartSeries>,
    maxValue: Float,
    yLabels: List<AxisLabel>,
    contentDescription: String,
) {
    val locale = LocalConfiguration.current.locales[0]
    val monthFormatter = DateTimeFormatter.ofPattern("MMM", locale)
    val textMeasurer = rememberTextMeasurer()
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val labelStyle = TextStyle(fontSize = 10.sp, color = labelColor)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .semantics { this.contentDescription = contentDescription },
    ) {
        val leftPadding = 28.dp.toPx()
        val bottomPadding = 24.dp.toPx()
        val topPadding = 8.dp.toPx()
        val rightPadding = 8.dp.toPx()
        val chartWidth = size.width - leftPadding - rightPadding
        val chartHeight = size.height - topPadding - bottomPadding
        // Shift overlapping series apart vertically so each line stays visible.
        val seriesSpacing = 5.dp.toPx()
        val maxOffset = if (series.size > 1) {
            seriesSpacing * (series.size - 1) / 2f
        } else {
            0f
        }
        val plotTop = topPadding + maxOffset
        val plotBottom = topPadding + chartHeight - maxOffset

        fun yFor(value: Float): Float {
            val ratio = (value / maxValue).coerceIn(0f, 1f)
            return plotTop + (plotBottom - plotTop) * (1f - ratio)
        }

        fun seriesOffset(index: Int): Float =
            (index - (series.size - 1) / 2f) * seriesSpacing

        fun xFor(index: Int): Float {
            if (months.size <= 1) return leftPadding + chartWidth / 2f
            return leftPadding + chartWidth * index / (months.size - 1)
        }

        // Horizontal grid lines.
        val gridSteps = 3
        for (step in 0..gridSteps) {
            val value = maxValue * step / gridSteps
            val y = yFor(value)
            drawLine(
                color = gridColor,
                start = Offset(leftPadding, y),
                end = Offset(size.width - rightPadding, y),
                strokeWidth = 1.dp.toPx(),
            )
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

        // X labels: every month for 6 months, every other month for 12 months.
        val labelStep = if (months.size > 8) 2 else 1
        months.forEachIndexed { index, month ->
            if (index % labelStep == 0 || index == months.lastIndex) {
                val label = month.month.format(monthFormatter)
                val measured = textMeasurer.measure(label, labelStyle)
                val x = (xFor(index) - measured.size.width / 2f)
                    .coerceIn(leftPadding, size.width - rightPadding - measured.size.width)
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(x, size.height - bottomPadding + 6.dp.toPx()),
                )
            }
        }

        // Lines and points for each series.
        val pointRadius = if (series.size > 1) 3.dp.toPx() else 4.dp.toPx()
        val haloRadius = if (series.size > 1) 5.dp.toPx() else 7.dp.toPx()
        series.forEachIndexed { seriesIndex, chartSeries ->
            val offsetY = seriesOffset(seriesIndex)
            val path = Path()
            var started = false
            chartSeries.values.forEachIndexed { index, value ->
                if (value == null) return@forEachIndexed
                val point = Offset(xFor(index), yFor(value) + offsetY)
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
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
            chartSeries.values.forEachIndexed { index, value ->
                if (value == null) return@forEachIndexed
                val point = Offset(xFor(index), yFor(value) + offsetY)
                drawCircle(
                    color = chartSeries.color.copy(alpha = 0.25f),
                    radius = haloRadius,
                    center = point,
                )
                drawCircle(
                    color = chartSeries.color,
                    radius = pointRadius,
                    center = point,
                )
            }
        }
    }
}
