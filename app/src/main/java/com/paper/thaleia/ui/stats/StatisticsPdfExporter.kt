package com.paper.thaleia.ui.stats

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.paper.thaleia.R
import com.paper.thaleia.domain.AdvancedStatistics
import com.paper.thaleia.domain.CustomLogCatalog
import com.paper.thaleia.domain.DailyStatistics
import com.paper.thaleia.domain.LogCategory
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.domain.LogLabelItem
import com.paper.thaleia.domain.StatisticsFilter
import com.paper.thaleia.domain.StatisticsRange
import com.paper.thaleia.ui.combinedCategoryOrderKeys
import com.paper.thaleia.ui.labelRes
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JavaTextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor

internal fun shareStatisticsPdf(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val title = context.getString(R.string.statistics_pdf_title)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, title)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        clipData = ClipData.newUri(context.contentResolver, file.name, uri)
    }
    val chooser = Intent.createChooser(send, context.getString(R.string.statistics_export_pdf))
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(chooser)
}

internal fun saveStatisticsPdf(context: Context, file: File, uri: Uri): Boolean =
    runCatching {
        val output = context.contentResolver.openOutputStream(uri) ?: return false
        output.use { stream -> file.inputStream().use { input -> input.copyTo(stream) } }
        true
    }.getOrDefault(false)

private const val PAGE_WIDTH = 595
private const val PAGE_HEIGHT = 842
private const val MARGIN = 36f
private const val FOOTER_HEIGHT = 22f
private val INK = Color.rgb(28, 27, 31)
private val MUTED = Color.rgb(73, 69, 79)
private val DIVIDER = Color.rgb(202, 196, 208)
private val PRIMARY = Color.rgb(102, 80, 164)

internal object StatisticsPdfExporter {
    private val labelColors = listOf(
        Color.rgb(154, 69, 43),
        Color.rgb(103, 80, 164),
        Color.rgb(46, 125, 50),
        Color.rgb(0, 131, 143),
        Color.rgb(194, 24, 91),
        Color.rgb(239, 108, 0),
        Color.rgb(93, 64, 55),
        Color.rgb(57, 73, 171),
        Color.rgb(0, 121, 107),
    )

    fun export(
        context: Context,
        statistics: DailyStatistics,
        range: StatisticsRange,
        view: StatisticsView,
        selectedLabels: Set<String>,
        selectedFilter: StatisticsFilter?,
        categoryOrder: List<LogCategory>,
        catalog: CustomLogCatalog,
        advanced: AdvancedStatistics? = null,
    ): File {
        val locale = context.resources.configuration.locales[0]
        val dir = File(context.cacheDir, "statistics")
        if (dir.exists()) {
            dir.listFiles()?.forEach { it.delete() }
        } else {
            dir.mkdirs()
        }
        val file = File(dir, "thaleia-statistics-${view.name.lowercase()}-${statistics.endDate}.pdf")
        val document = PdfDocument()
        try {
            val writer = PdfWriter(document, context, locale, statistics, range)
            writer.beginPage()
            writer.drawHeader(view)
            when (view) {
                StatisticsView.GRAPHS -> drawGraphs(
                    writer,
                    statistics,
                    context,
                    locale,
                    selectedLabels,
                    categoryOrder,
                    catalog,
                )
                StatisticsView.NUMBERS -> drawNumbers(
                    writer,
                    statistics,
                    context,
                    locale,
                    categoryOrder,
                    catalog,
                )
                StatisticsView.CALENDAR -> drawCalendar(
                    writer,
                    statistics,
                    context,
                    selectedFilter,
                    catalog,
                )
                StatisticsView.ADVANCED -> drawAdvanced(
                    writer,
                    advanced,
                    context,
                    locale,
                )
            }
            writer.finish()
            file.outputStream().use { document.writeTo(it) }
        } finally {
            document.close()
        }
        return file
    }

    private fun drawGraphs(
        writer: PdfWriter,
        statistics: DailyStatistics,
        context: Context,
        locale: Locale,
        selectedLabels: Set<String>,
        categoryOrder: List<LogCategory>,
        catalog: CustomLogCatalog,
    ) {
        combinedCategoryOrderKeys(categoryOrder, catalog).forEach { categoryKey ->
            val category = LogCategory.fromKey(categoryKey)
            when (category) {
                LogCategory.FLOW -> {
                    writer.ensureSpace(24f)
                    writer.text(context.getString(R.string.log_category_flow), size = 13f, bold = true)
                    writer.spacer(2f)
                    val yLabels = listOf(
                        1f to context.getString(R.string.day_log_flow_light),
                        2f to context.getString(R.string.day_log_flow_medium),
                        3f to context.getString(R.string.day_log_flow_heavy),
                    )
                    drawChart(
                        writer = writer,
                        dates = statistics.dates,
                        series = listOf(ChartData(statistics.flowValues, PRIMARY)),
                        minValue = 0f,
                        maxValue = 3f,
                        yLabels = yLabels,
                        showGrid = true,
                        lanes = false,
                        locale = locale,
                    )
                    val flowSelected = pdfVisibleItems(catalog, categoryKey)
                        .filter { it.id in selectedLabels }
                    if (flowSelected.isNotEmpty()) {
                        drawLabelCharts(writer, statistics, flowSelected, context)
                    }
                    writer.spacer(8f)
                }
                LogCategory.WEIGHT -> {
                    writer.ensureSpace(24f)
                    writer.text(context.getString(R.string.log_category_weight), size = 13f, bold = true)
                    writer.spacer(2f)
                    val values = statistics.weightValues
                    val present = values.filterNotNull()
                    if (present.isEmpty()) {
                        writer.text(
                            context.getString(R.string.statistics_weight_empty),
                            size = 9f,
                            color = MUTED,
                        )
                    } else {
                        val minWeight = floor(present.min()).toFloat()
                        val maxWeight = ceil(present.max()).toFloat()
                        val minValue = if (maxWeight - minWeight < 2f) minWeight - 1f else minWeight
                        val maxValue = if (maxWeight - minWeight < 2f) maxWeight + 1f else maxWeight
                        val midValue = (minValue + maxValue) / 2f
                        val filled = values.runningFold<Float?, Float?>(null) { last, value ->
                            value ?: last
                        }.drop(1)
                        drawChart(
                            writer = writer,
                            dates = statistics.dates,
                            series = listOf(ChartData(filled, PRIMARY)),
                            minValue = minValue,
                            maxValue = maxValue,
                            yLabels = listOf(
                                minValue to formatKg(minValue),
                                midValue to formatKg(midValue),
                                maxValue to formatKg(maxValue),
                            ),
                            showGrid = true,
                            lanes = false,
                            locale = locale,
                            showLines = true,
                        )
                    }
                    writer.spacer(8f)
                }
                else -> {
                    val items = if (category == null) {
                        val customCategory = catalog.category(categoryKey)
                        if (customCategory == null || catalog.isCategoryHidden(categoryKey)) {
                            emptyList()
                        } else {
                            pdfVisibleItems(catalog, categoryKey)
                        }
                    } else {
                        pdfVisibleItems(catalog, categoryKey)
                    }
                    if (category != null || items.isNotEmpty()) {
                        writer.ensureSpace(24f)
                        val title = if (category != null) {
                            context.getString(category.labelRes())
                        } else {
                            catalog.category(categoryKey)?.name.orEmpty()
                        }
                        writer.text(title, size = 13f, bold = true)
                        writer.spacer(2f)
                        val categorySelected = items.filter { it.id in selectedLabels }
                        if (categorySelected.isEmpty()) {
                            writer.text(
                                context.getString(R.string.statistics_select_labels),
                                size = 9f,
                                color = MUTED,
                            )
                        } else {
                            drawLabelCharts(writer, statistics, categorySelected, context)
                        }
                        writer.spacer(8f)
                    }
                }
            }
        }
    }

    private fun drawLabelCharts(
        writer: PdfWriter,
        statistics: DailyStatistics,
        labels: List<LogLabelItem>,
        context: Context,
    ) {
        labels.forEach { item ->
            writer.ensureSpace(12f)
            val canvas = writer.canvas ?: return@forEach
            val color = pdfLabelColor(item)
            canvas.drawCircle(MARGIN + 3f, writer.y + 6f, 2.5f, fillPaint(color))
            val labelPaint = textPaint(9f, INK)
            val name = when (item) {
                is LogLabelItem.BuiltIn -> context.getString(item.label.labelRes())
                is LogLabelItem.Custom -> item.label.name
            }
            canvas.drawText(name, MARGIN + 10f, writer.y + 9f, labelPaint)
            writer.advance(12f)
        }
        writer.spacer(2f)
        drawChart(
            writer = writer,
            dates = statistics.dates,
            series = labels.map { item ->
                ChartData(
                    values = statistics.labelValues(item.id).map { if (it > 0f) 1f else null },
                    color = pdfLabelColor(item),
                )
            },
            minValue = 0f,
            maxValue = 1f,
            yLabels = emptyList(),
            showGrid = false,
            lanes = true,
        )
    }

    private fun drawAdvanced(
        writer: PdfWriter,
        advanced: AdvancedStatistics?,
        context: Context,
        locale: Locale,
    ) {
        if (advanced == null) {
            writer.text(context.getString(R.string.advanced_no_data), size = 10f, color = MUTED)
            return
        }
        val dateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", locale)
        val monthFormatter = DateTimeFormatter.ofPattern("MMM yyyy", locale)
        if (advanced.cycleLengths.isNotEmpty()) {
            writer.text(context.getString(R.string.advanced_cycle_summary_title), size = 13f, bold = true)
            writer.spacer(2f)
            writer.text(
                context.getString(R.string.advanced_average_cycle) + ": " +
                    context.getString(R.string.advanced_days_value, advanced.averageCycleLengthDays ?: 0),
                size = 10f,
            )
            writer.text(
                context.getString(R.string.advanced_shortest_cycle) + ": " +
                    context.getString(R.string.advanced_days_value, advanced.shortestCycleDays ?: 0) + " · " +
                    context.getString(R.string.advanced_longest_cycle) + ": " +
                    context.getString(R.string.advanced_days_value, advanced.longestCycleDays ?: 0),
                size = 10f,
            )
            advanced.averagePeriodDurationDays?.let { days ->
                writer.text(
                    context.getString(R.string.advanced_average_period) + ": " +
                        context.getString(R.string.advanced_days_value, days),
                    size = 10f,
                )
            }
            val regularity = when (advanced.regularity) {
                com.paper.thaleia.domain.CycleRegularity.REGULAR -> R.string.advanced_regularity_regular
                com.paper.thaleia.domain.CycleRegularity.SLIGHTLY_IRREGULAR -> R.string.advanced_regularity_slightly
                com.paper.thaleia.domain.CycleRegularity.IRREGULAR -> R.string.advanced_regularity_irregular
                com.paper.thaleia.domain.CycleRegularity.UNKNOWN -> R.string.advanced_regularity_unknown
            }
            writer.text(
                context.getString(R.string.advanced_regularity) + ": " + context.getString(regularity),
                size = 10f,
            )
            if (advanced.variabilityDays != null) {
                writer.text(
                    context.getString(
                        R.string.advanced_variability,
                        advanced.variabilityDays,
                        String.format(locale, "%.1f", advanced.variabilityStdDev ?: 0.0),
                    ),
                    size = 9f,
                    color = MUTED,
                )
            }
            writer.spacer(6f)

            writer.text(context.getString(R.string.advanced_prediction_title), size = 12f, bold = true)
            val prediction = advanced.prediction
            if (!advanced.predictionsEnabled) {
                writer.text(context.getString(R.string.advanced_prediction_disabled), size = 9f, color = MUTED)
            } else if (prediction == null) {
                writer.text(context.getString(R.string.advanced_not_enough_data), size = 9f, color = MUTED)
            } else {
                writer.text(
                    context.getString(
                        R.string.advanced_prediction_range,
                        prediction.earliest.format(dateFormatter),
                        prediction.latest.format(dateFormatter),
                        prediction.basedOnCycles,
                    ),
                    size = 10f,
                )
                writer.text(
                    context.getString(R.string.advanced_prediction_note),
                    size = 9f,
                    color = MUTED,
                )
            }
            writer.spacer(6f)

            writer.text(context.getString(R.string.advanced_history_title), size = 12f, bold = true)
            advanced.cycleLengths.takeLast(12).forEach { entry ->
                writer.text(
                    entry.startDate.format(monthFormatter) + ": " +
                        context.getString(R.string.advanced_days_value, entry.lengthDays),
                    size = 9f,
                )
            }
            writer.spacer(6f)

            writer.text(context.getString(R.string.advanced_monthly_title), size = 12f, bold = true)
            advanced.monthComparisons.forEach { month ->
                writer.text(
                    month.month.format(monthFormatter) + ": " +
                        context.getString(R.string.advanced_month_logged) + " " + month.loggedDays + " · " +
                        context.getString(R.string.advanced_month_period) + " " + month.periodDays + " · " +
                        context.getString(R.string.advanced_month_starts) + " " + month.cycleStarts,
                    size = 9f,
                )
            }
            writer.spacer(6f)

            writer.text(context.getString(R.string.advanced_symptoms_title), size = 12f, bold = true)
            if (advanced.symptomPhaseFrequencies.isEmpty()) {
                writer.text(context.getString(R.string.advanced_symptoms_empty), size = 9f, color = MUTED)
            } else {
                advanced.symptomPhaseFrequencies.forEach { row ->
                    writer.text(
                        context.getString(
                            R.string.advanced_symptom_row,
                            context.getString(row.label.labelRes()),
                            context.getString(row.phase.labelRes()),
                            row.cyclesWithLabel,
                            row.totalCycles,
                            row.percent,
                        ),
                        size = 9f,
                    )
                }
            }
            writer.spacer(8f)
        } else {
            writer.text(context.getString(R.string.advanced_no_data), size = 10f, color = MUTED)
            writer.spacer(6f)
        }

        val pregnancy = advanced.pregnancy
        writer.text(context.getString(R.string.advanced_pregnancy_title), size = 13f, bold = true)
        if (!pregnancy.active) {
            writer.text(context.getString(R.string.advanced_pregnancy_none), size = 9f, color = MUTED)
        } else {
            if (pregnancy.week != null && pregnancy.dayInWeek != null && pregnancy.trimester != null) {
                writer.text(
                    context.getString(
                        R.string.advanced_pregnancy_week,
                        pregnancy.week,
                        pregnancy.dayInWeek,
                        pregnancy.trimester,
                    ),
                    size = 10f,
                )
            }
            pregnancy.dueDate?.let { due ->
                writer.text(
                    context.getString(R.string.advanced_pregnancy_due) + " " + due.format(dateFormatter),
                    size = 10f,
                )
            }
            pregnancy.startDate?.let { start ->
                writer.text(
                    context.getString(R.string.advanced_pregnancy_start) + " " + start.format(dateFormatter),
                    size = 10f,
                )
            }
            writer.text(
                context.getString(
                    R.string.advanced_pregnancy_logs,
                    pregnancy.loggedDays,
                    pregnancy.appointmentCount,
                ),
                size = 9f,
                color = MUTED,
            )
            if (pregnancy.weightCount > 0) {
                val first = pregnancy.firstWeightKg
                val latest = pregnancy.latestWeightKg
                if (first != null && latest != null) {
                    writer.text(
                        context.getString(
                            R.string.advanced_pregnancy_weight_values,
                            String.format(locale, "%.1f", first),
                            String.format(locale, "%.1f", latest),
                            String.format(locale, "%+.1f", latest - first),
                        ),
                        size = 10f,
                    )
                }
                val average = pregnancy.averageWeightKg
                val min = pregnancy.minWeightKg
                val max = pregnancy.maxWeightKg
                if (average != null && min != null && max != null) {
                    writer.text(
                        context.getString(
                            R.string.advanced_pregnancy_weight_stats,
                            String.format(locale, "%.1f", average),
                            String.format(locale, "%.1f", min),
                            String.format(locale, "%.1f", max),
                            pregnancy.weightCount,
                        ),
                        size = 9f,
                        color = MUTED,
                    )
                }
            } else {
                writer.text(context.getString(R.string.advanced_pregnancy_no_weight), size = 9f, color = MUTED)
            }
        }
    }

    private fun drawNumbers(
        writer: PdfWriter,
        statistics: DailyStatistics,
        context: Context,
        locale: Locale,
        categoryOrder: List<LogCategory>,
        catalog: CustomLogCatalog,
    ) {
        val days = statistics.dates.size
        combinedCategoryOrderKeys(categoryOrder, catalog).forEach { categoryKey ->
            val category = LogCategory.fromKey(categoryKey)
            val customCategory = if (category == null) catalog.category(categoryKey) else null
            if (customCategory != null && catalog.isCategoryHidden(categoryKey)) return@forEach
            val items = if (category == null) pdfVisibleItems(catalog, categoryKey) else emptyList()
            if (customCategory != null && items.isEmpty()) return@forEach
            val title = if (category != null) {
                context.getString(category.labelRes())
            } else {
                customCategory?.name.orEmpty()
            }
            writer.ensureSpace(40f)
            writer.text(title, size = 13f, bold = true)
            val loggedDays = statistics.categoryLoggedDays(categoryKey, catalog)
            val notLoggedDays = (days - loggedDays).coerceAtLeast(0)
            writer.text(
                text = context.resources.getQuantityString(
                    R.plurals.statistics_days_not_logged,
                    notLoggedDays,
                    notLoggedDays,
                ),
                size = 9f,
                color = MUTED,
            )
            writer.spacer(2f)
            if (category == LogCategory.WEIGHT) {
                drawStatRow(
                    writer = writer,
                    context = context,
                    label = context.getString(R.string.statistics_numbers_weight_logged),
                    count = loggedDays,
                    days = days,
                    locale = locale,
                )
            } else {
                val labelItems = if (category != null) pdfVisibleItems(catalog, categoryKey) else items
                labelItems.forEach { item ->
                    val name = when (item) {
                        is LogLabelItem.BuiltIn -> context.getString(item.label.labelRes())
                        is LogLabelItem.Custom -> item.label.name
                    }
                    drawStatRow(
                        writer = writer,
                        context = context,
                        label = name,
                        count = statistics.labelDayCount(item.id),
                        days = days,
                        locale = locale,
                    )
                }
            }
            writer.spacer(10f)
        }
    }

    private fun drawStatRow(
        writer: PdfWriter,
        context: Context,
        label: String,
        count: Int,
        days: Int,
        locale: Locale,
    ) {
        writer.ensureSpace(14f)
        val canvas = writer.canvas ?: return
        val percent = if (days > 0) count * 100f / days else 0f
        val percentText = String.format(locale, "%.1f", percent)
        val valueText = context.resources.getQuantityString(
            R.plurals.statistics_numbers_value,
            count,
            count,
            percentText,
        )
        val labelPaint = textPaint(9f, INK)
        val valuePaint = textPaint(9f, MUTED)
        canvas.drawText(label, MARGIN, writer.y + 9f, labelPaint)
        canvas.drawText(
            valueText,
            PAGE_WIDTH - MARGIN - valuePaint.measureText(valueText),
            writer.y + 9f,
            valuePaint,
        )
        writer.advance(13f)
    }

    private fun drawCalendar(
        writer: PdfWriter,
        statistics: DailyStatistics,
        context: Context,
        selectedFilter: StatisticsFilter?,
        catalog: CustomLogCatalog,
    ) {
        if (selectedFilter == null) {
            writer.text(
                context.getString(R.string.statistics_select_filter),
                size = 10f,
                color = MUTED,
            )
            return
        }
        val locale = writer.locale
        val filterLabel = when (selectedFilter) {
            StatisticsFilter.PERIOD_DAY -> context.getString(R.string.statistics_filter_period)
            StatisticsFilter.PREGNANCY_DAY -> context.getString(R.string.statistics_filter_pregnancy)
            StatisticsFilter.WEIGHT_LOGGED -> context.getString(R.string.log_category_weight)
            is StatisticsFilter.FLOW_LEVEL -> context.getString(selectedFilter.level.labelRes())
            is StatisticsFilter.LABEL -> context.getString(selectedFilter.label.labelRes())
            is StatisticsFilter.CUSTOM_LABEL -> catalog.label(selectedFilter.id)?.name
                ?: selectedFilter.id
        }
        val matches = statistics.matches(selectedFilter)
        val matchedDates = statistics.dates
            .filterIndexed { index, _ -> matches[index] }
            .toSet()
        writer.text(
            context.getString(R.string.statistics_pdf_filter, filterLabel),
            size = 13f,
            bold = true,
        )
        writer.text(
            context.resources.getQuantityString(
                R.plurals.statistics_pdf_matched_days,
                matchedDates.size,
                matchedDates.size,
            ),
            size = 9f,
            color = MUTED,
        )
        writer.text(
            context.getString(R.string.statistics_pdf_calendar_hint),
            size = 8f,
            color = MUTED,
        )
        writer.spacer(6f)

        val months = mutableListOf<YearMonth>()
        var month = YearMonth.from(statistics.startDate)
        val lastMonth = YearMonth.from(statistics.endDate)
        while (!month.isAfter(lastMonth)) {
            months.add(month)
            month = month.plusMonths(1)
        }
        val columns = 3
        val gap = 10f
        val blockWidth = (writer.contentWidth - gap * (columns - 1)) / columns
        val cellWidth = blockWidth / 7f
        val rowHeight = 12f
        val weekdays = (0..6).map { offset ->
            DayOfWeek.MONDAY.plus(offset.toLong()).getDisplayName(JavaTextStyle.SHORT, locale)
        }
        val monthFormatter = DateTimeFormatter.ofPattern("LLLL yyyy", locale)
        val blockHeight = 25f + 6 * rowHeight + 4f
        months.chunked(columns).forEach { rowMonths ->
            writer.ensureSpace(blockHeight + 4f)
            val canvas = writer.canvas ?: return
            val rowTop = writer.y
            rowMonths.forEachIndexed { column, currentMonth ->
                val x0 = MARGIN + column * (blockWidth + gap)
                val titlePaint = textPaint(9f, INK, bold = true)
                canvas.drawText(currentMonth.format(monthFormatter), x0, rowTop + 9f, titlePaint)
                val weekdayPaint = textPaint(6f, MUTED)
                weekdays.forEachIndexed { weekdayIndex, name ->
                    val textWidth = weekdayPaint.measureText(name)
                    canvas.drawText(
                        name,
                        x0 + weekdayIndex * cellWidth + (cellWidth - textWidth) / 2f,
                        rowTop + 21f,
                        weekdayPaint,
                    )
                }
                val gridTop = rowTop + 25f
                val weeks = monthWeeks(currentMonth)
                weeks.forEachIndexed { weekIndex, week ->
                    week.forEachIndexed { dayIndex, date ->
                        if (
                            date == null ||
                            date.isBefore(statistics.startDate) ||
                            date.isAfter(statistics.endDate)
                        ) {
                            return@forEachIndexed
                        }
                        val cellX = x0 + dayIndex * cellWidth
                        val cellY = gridTop + weekIndex * rowHeight
                        val isMatched = date in matchedDates
                        if (isMatched) {
                            canvas.drawRoundRect(
                                RectF(cellX + 1f, cellY, cellX + cellWidth - 1f, cellY + rowHeight - 1f),
                                2f,
                                2f,
                                fillPaint(PRIMARY),
                            )
                        }
                        val dayPaint = textPaint(7f, if (isMatched) Color.WHITE else INK)
                        val dayText = date.dayOfMonth.toString()
                        canvas.drawText(
                            dayText,
                            cellX + (cellWidth - dayPaint.measureText(dayText)) / 2f,
                            cellY + 9f,
                            dayPaint,
                        )
                    }
                }
            }
            writer.advance(blockHeight + 4f)
        }
    }

    private fun drawChart(
        writer: PdfWriter,
        dates: List<LocalDate>,
        series: List<ChartData>,
        minValue: Float,
        maxValue: Float,
        yLabels: List<Pair<Float, String>>,
        showGrid: Boolean,
        lanes: Boolean,
        locale: Locale = Locale.getDefault(),
        showLines: Boolean = false,
    ) {
        val chartHeight = 105f
        val topPad = 6f
        val bottomPad = 18f
        val leftPad = if (showGrid) 42f else 8f
        val rightPad = 8f
        writer.ensureSpace(chartHeight + topPad + bottomPad + 8f)
        val canvas = writer.canvas ?: return
        val top = writer.y + topPad
        val bottom = top + chartHeight
        val left = MARGIN + leftPad
        val right = PAGE_WIDTH - MARGIN - rightPad
        val chartWidth = right - left
        val range = (maxValue - minValue).takeIf { it > 0f } ?: 1f
        val pointCount = dates.size
        val monthFormatter = DateTimeFormatter.ofPattern("MMM", locale)

        fun xFor(index: Int): Float {
            if (pointCount <= 1) return left + chartWidth / 2f
            return left + chartWidth * index / (pointCount - 1)
        }
        fun yFor(value: Float): Float {
            val ratio = ((value - minValue) / range).coerceIn(0f, 1f)
            return top + chartHeight * (1f - ratio)
        }
        fun laneY(index: Int): Float = top + chartHeight * (index + 0.5f) / series.size

        if (showGrid) {
            val gridPaint = strokePaint(0.6f, DIVIDER)
            val steps = 3
            for (step in 0..steps) {
                val value = minValue + range * step / steps
                val gridY = yFor(value)
                canvas.drawLine(left, gridY, right, gridY, gridPaint)
            }
            yLabels.forEach { (value, text) ->
                val labelPaint = textPaint(7f, MUTED)
                canvas.drawText(
                    text,
                    left - 4f - labelPaint.measureText(text),
                    yFor(value) + 2.5f,
                    labelPaint,
                )
            }
        }

        val monthLabelPaint = textPaint(7f, MUTED)
        val monthStarts = dates.indices.filter { index ->
            index == 0 || dates[index].dayOfMonth == 1
        }
        val labelStep = if (monthStarts.size > 6) 2 else 1
        monthStarts.forEachIndexed { order, dateIndex ->
            if (order % labelStep == 0 || dateIndex == dates.lastIndex) {
                val label = dates[dateIndex].format(monthFormatter)
                val textWidth = monthLabelPaint.measureText(label)
                val x = (xFor(dateIndex) - textWidth / 2f)
                    .coerceIn(MARGIN, PAGE_WIDTH - MARGIN - textWidth)
                canvas.drawText(label, x, bottom + 12f, monthLabelPaint)
            }
        }

        val radius = if (pointCount > 120) 1.1f else 1.8f
        series.forEachIndexed { seriesIndex, data ->
            fun pointY(value: Float): Float = if (lanes) laneY(seriesIndex) else yFor(value)
            if (showLines) {
                val linePaint = strokePaint(1.4f, data.color)
                var started = false
                var lastX = 0f
                var lastY = 0f
                data.values.forEachIndexed { index, value ->
                    if (value == null || index >= pointCount) {
                        started = false
                        return@forEachIndexed
                    }
                    val x = xFor(index)
                    val y = pointY(value)
                    if (started) {
                        canvas.drawLine(lastX, lastY, x, y, linePaint)
                    }
                    started = true
                    lastX = x
                    lastY = y
                }
            }
            val dotPaint = fillPaint(data.color)
            data.values.forEachIndexed { index, value ->
                if (value == null || index >= pointCount) return@forEachIndexed
                canvas.drawCircle(xFor(index), pointY(value), radius, dotPaint)
            }
        }
        writer.advance(chartHeight + topPad + bottomPad + 4f)
    }
}

private fun pdfVisibleItems(catalog: CustomLogCatalog, categoryKey: String): List<LogLabelItem> =
    catalog.orderedLabelItems(categoryKey).filterNot { item ->
        item is LogLabelItem.BuiltIn && item.label in catalog.hiddenBuiltInLabels
    }

private fun pdfLabelColor(item: LogLabelItem): Int = when (item) {
    is LogLabelItem.BuiltIn -> pdfLabelColors[item.label.ordinal % pdfLabelColors.size]
    is LogLabelItem.Custom -> pdfLabelColors[kotlin.math.abs(item.id.hashCode()) % pdfLabelColors.size]
}

private val pdfLabelColors = listOf(
    Color.rgb(154, 69, 43),
    Color.rgb(103, 80, 164),
    Color.rgb(46, 125, 50),
    Color.rgb(0, 131, 143),
    Color.rgb(194, 24, 91),
    Color.rgb(239, 108, 0),
    Color.rgb(93, 64, 55),
    Color.rgb(57, 73, 171),
    Color.rgb(0, 121, 107),
)

private data class ChartData(
    val values: List<Float?>,
    val color: Int,
)

private class PdfWriter(
    private val document: PdfDocument,
    private val context: Context,
    val locale: Locale,
    private val statistics: DailyStatistics,
    private val range: StatisticsRange,
) {
    private var page: PdfDocument.Page? = null
    private var pageNumber = 0
    var canvas: Canvas? = null
        private set
    var y: Float = MARGIN
        private set

    val contentWidth: Float
        get() = PAGE_WIDTH - 2 * MARGIN

    fun beginPage() {
        finishPage()
        pageNumber++
        val newPage = document.startPage(
            PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create(),
        )
        page = newPage
        canvas = newPage.canvas
        newPage.canvas.drawColor(Color.WHITE)
        y = MARGIN
        if (pageNumber > 1) {
            text(
                text = context.getString(R.string.statistics_pdf_title),
                size = 9f,
                color = MUTED,
                bold = true,
            )
            spacer(4f)
        }
    }

    fun finishPage() {
        val current = page ?: return
        val currentCanvas = current.canvas
        val footerPaint = textPaint(8f, MUTED)
        val baseline = PAGE_HEIGHT - 16f
        val pageText = context.getString(R.string.statistics_pdf_page, pageNumber)
        currentCanvas.drawText(
            pageText,
            PAGE_WIDTH - MARGIN - footerPaint.measureText(pageText),
            baseline,
            footerPaint,
        )
        val notePaint = textPaint(7.5f, MUTED)
        currentCanvas.drawText(
            context.getString(R.string.statistics_pdf_footer),
            MARGIN,
            baseline,
            notePaint,
        )
        document.finishPage(current)
        page = null
        canvas = null
    }

    fun finish() {
        finishPage()
    }

    fun ensureSpace(height: Float) {
        val limit = PAGE_HEIGHT - MARGIN - FOOTER_HEIGHT
        if (canvas == null || y + height > limit) {
            beginPage()
        }
    }

    fun spacer(height: Float) {
        y += height
    }

    fun advance(delta: Float) {
        y += delta
    }

    fun line() {
        ensureSpace(10f)
        val currentCanvas = canvas ?: return
        currentCanvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, strokePaint(0.6f, DIVIDER))
        y += 8f
    }

    fun text(
        text: String,
        size: Float = 10f,
        color: Int = INK,
        bold: Boolean = false,
        x: Float = MARGIN,
        maxWidth: Float = contentWidth,
        lineHeight: Float = size * 1.35f,
    ) {
        val paint = textPaint(size, color, bold)
        val lines = wrapText(text, paint, maxWidth)
        ensureSpace(lines.size * lineHeight)
        val currentCanvas = canvas ?: return
        lines.forEach { line ->
            currentCanvas.drawText(line, x, y + size, paint)
            y += lineHeight
        }
    }

    fun drawHeader(view: StatisticsView) {
        val dateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", locale)
        val startText = statistics.startDate.format(dateFormatter)
        val endText = statistics.endDate.format(dateFormatter)
        text(context.getString(R.string.statistics_pdf_title), size = 18f, bold = true)
        spacer(2f)
        text(
            context.getString(
                R.string.statistics_pdf_range,
                context.getString(range.labelRes()),
                startText,
                endText,
            ),
            size = 10f,
            color = MUTED,
        )
        val viewLabel = context.getString(
            when (view) {
                StatisticsView.GRAPHS -> R.string.statistics_view_graphs
                StatisticsView.NUMBERS -> R.string.statistics_view_numbers
                StatisticsView.CALENDAR -> R.string.statistics_view_calendar
                StatisticsView.ADVANCED -> R.string.statistics_view_advanced
            },
        )
        text(context.getString(R.string.statistics_pdf_view, viewLabel), size = 10f, color = MUTED)
        spacer(6f)
        line()
    }
}

private fun monthWeeks(month: YearMonth): List<List<LocalDate?>> {
    val first = month.atDay(1)
    val last = month.atEndOfMonth()
    var cursor = first.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val weeks = mutableListOf<List<LocalDate?>>()
    while (!cursor.isAfter(last)) {
        weeks.add(
            (0..6).map { offset ->
                val date = cursor.plusDays(offset.toLong())
                date.takeIf { YearMonth.from(it) == month }
            },
        )
        cursor = cursor.plusWeeks(1)
    }
    return weeks
}

private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
    if (paint.measureText(text) <= maxWidth) return listOf(text)
    val lines = mutableListOf<String>()
    val current = StringBuilder()
    text.split('\n').forEach { paragraph ->
        if (paragraph.isBlank()) {
            lines.add("")
            return@forEach
        }
        paragraph.split(' ').forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (current.isNotEmpty() && paint.measureText(candidate) > maxWidth) {
                lines.add(current.toString())
                current.clear()
                current.append(word)
            } else {
                if (current.isEmpty()) current.append(word) else current.append(' ').append(word)
            }
        }
        if (current.isNotEmpty()) {
            lines.add(current.toString())
            current.clear()
        }
    }
    return lines
}

private fun formatKg(value: Float): String {
    val rounded = kotlin.math.round(value * 10f) / 10f
    val text = if (rounded == rounded.toInt().toFloat()) {
        rounded.toInt().toString()
    } else {
        rounded.toString()
    }
    return "$text kg"
}

private fun textPaint(size: Float, color: Int, bold: Boolean = false): Paint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = Typeface.create(
            Typeface.SANS_SERIF,
            if (bold) Typeface.BOLD else Typeface.NORMAL,
        )
    }

private fun fillPaint(color: Int): Paint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }

private fun strokePaint(width: Float, color: Int): Paint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
    }
