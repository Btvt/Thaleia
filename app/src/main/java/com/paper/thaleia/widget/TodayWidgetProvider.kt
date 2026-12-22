package com.paper.thaleia.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.paper.thaleia.MainActivity
import com.paper.thaleia.R
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.ReminderRescheduler
import com.paper.thaleia.data.SettingsStore
import com.paper.thaleia.data.WorkManagerReminderScheduler
import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.data.local.ThaleiaDatabase
import com.paper.thaleia.domain.DayEntryValues
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.LogCategory
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.domain.markPeriodDayValues
import com.paper.thaleia.domain.toggleLogLabel
import com.paper.thaleia.domain.unmarkPeriodDayValues
import com.paper.thaleia.ui.formatForDisplay
import com.paper.thaleia.ui.iconRes
import com.paper.thaleia.ui.labelRes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Home-screen widget for today's day details.
 *
 * Small: compact period toggle with today's day number.
 * Medium: date, period toggle, flow choices, and a link to edit details.
 * Tall: adds label categories and labels that fit the widget size.
 */
class TodayWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val shouldRefresh = action == AppWidgetManager.ACTION_APPWIDGET_UPDATE ||
            action == AppWidgetManager.ACTION_APPWIDGET_OPTIONS_CHANGED ||
            action == ACTION_TOGGLE_PERIOD ||
            action == ACTION_SET_FLOW ||
            action == ACTION_TOGGLE_SYMPTOM ||
            action == ACTION_CATEGORY_PAGE
        if (!shouldRefresh) {
            super.onReceive(context, intent)
            return
        }
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                handleAction(appContext, intent)
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleAction(context: Context, intent: Intent) {
        val today = LocalDate.now()
        when (intent.action) {
            ACTION_TOGGLE_PERIOD -> togglePeriod(context, today)
            ACTION_SET_FLOW -> setFlow(context, today, intent.getStringExtra(EXTRA_FLOW))
            ACTION_TOGGLE_SYMPTOM -> toggleSymptom(
                context = context,
                today = today,
                key = intent.getStringExtra(EXTRA_SYMPTOM),
            )
            ACTION_CATEGORY_PAGE -> cycleCategoryPage(context, intent)
        }
        updateAll(context)
    }

    private fun cycleCategoryPage(context: Context, intent: Intent) {
        val widgetId = intent.getIntExtra(EXTRA_WIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val category = LogCategory.fromKey(intent.getStringExtra(EXTRA_CATEGORY)) ?: return
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val labels = LogLabel.inCategory(category)
        if (labels.isEmpty()) return
        val manager = AppWidgetManager.getInstance(context)
        val options = manager.getAppWidgetOptions(widgetId)
        val columns = columnsFor(options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0))
        val pageCount = (labels.size + columns - 1) / columns
        if (pageCount <= 1) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = pageKey(widgetId, category)
        val next = (prefs.getInt(key, 0) + 1) % pageCount
        prefs.edit().putInt(key, next).apply()
    }

    private suspend fun togglePeriod(context: Context, today: LocalDate) {
        val repository = createRepository(context)
        val existing = repository.getDayEntry(today)
        val current = existing?.toValues()
        if (existing?.isPeriodDay == true) {
            val updated = unmarkPeriodDayValues(current)
            if (updated == null) {
                repository.deleteDayDetails(today)
            } else {
                repository.saveDayDetails(
                    date = today,
                    isPeriodDay = updated.isPeriodDay,
                    flow = updated.flowLevel,
                    labels = updated.labels,
                    note = updated.note,
                    weightKg = updated.weightKg,
                )
            }
        } else {
            val updated = markPeriodDayValues(current, today)
            repository.saveDayDetails(
                date = today,
                isPeriodDay = updated.isPeriodDay,
                flow = updated.flowLevel,
                labels = updated.labels,
                note = updated.note,
                weightKg = updated.weightKg,
            )
        }
    }

    private suspend fun setFlow(context: Context, today: LocalDate, key: String?) {
        val flow = FlowLevel.fromKey(key) ?: return
        if (flow == FlowLevel.NONE) return
        val repository = createRepository(context)
        val existing = repository.getDayEntry(today) ?: return
        if (!existing.isPeriodDay) return
        repository.saveDayDetails(
            date = today,
            isPeriodDay = true,
            flow = flow,
            labels = existing.labels,
            note = existing.note,
            weightKg = existing.weightKg,
        )
    }

    private suspend fun toggleSymptom(context: Context, today: LocalDate, key: String?) {
        val label = LogLabel.fromKey(key) ?: return
        val repository = createRepository(context)
        val existing = repository.getDayEntry(today)
        val labels = toggleLogLabel(existing?.labels.orEmpty(), label)
        val isPeriodDay = existing?.isPeriodDay == true
        val note = existing?.note
        val weightKg = existing?.weightKg
        if (!isPeriodDay && labels.isEmpty() && note.isNullOrBlank() && weightKg == null) {
            repository.deleteDayDetails(today)
        } else {
            repository.saveDayDetails(
                date = today,
                isPeriodDay = isPeriodDay,
                flow = existing?.flowLevel,
                labels = labels,
                note = note,
                weightKg = weightKg,
            )
        }
    }

    private fun DayEntry.toValues(): DayEntryValues = DayEntryValues(
        date = date,
        isPeriodDay = isPeriodDay,
        flowLevel = flowLevel,
        labels = labels,
        note = note,
        weightKg = weightKg,
    )

    companion object {
        const val ACTION_TOGGLE_PERIOD = "com.paper.thaleia.action.WIDGET_TOGGLE_PERIOD"
        const val ACTION_SET_FLOW = "com.paper.thaleia.action.WIDGET_SET_FLOW"
        const val ACTION_TOGGLE_SYMPTOM = "com.paper.thaleia.action.WIDGET_TOGGLE_SYMPTOM"
        const val ACTION_CATEGORY_PAGE = "com.paper.thaleia.action.WIDGET_CATEGORY_PAGE"
        const val EXTRA_FLOW = "flow"
        const val EXTRA_SYMPTOM = "symptom"
        const val EXTRA_CATEGORY = "category"
        const val EXTRA_WIDGET_ID = "widgetId"

        suspend fun updateAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, TodayWidgetProvider::class.java),
            )
            if (ids.isEmpty()) return
            val today = LocalDate.now()
            val entry = createRepository(appContext).getDayEntry(today)
            val categoryOrder = SettingsStore(appContext).loadVisibleCategoryOrder()
            ids.forEach { widgetId ->
                val options = manager.getAppWidgetOptions(widgetId)
                manager.updateAppWidget(
                    widgetId,
                    buildRemoteViews(appContext, options, today, entry, categoryOrder, widgetId),
                )
            }
        }

        private fun createRepository(context: Context): CycleRepository {
            val appContext = context.applicationContext
            val settingsStore = SettingsStore(appContext)
            val reminderRescheduler = ReminderRescheduler(
                settingsStore = settingsStore,
                scheduler = WorkManagerReminderScheduler(appContext),
            )
            lateinit var repository: CycleRepository
            repository = CycleRepository(
                database = ThaleiaDatabase.getInstance(appContext),
                settingsStore = settingsStore,
                onCyclesChanged = {
                    reminderRescheduler.reschedule(repository.getEstimatedNextStart())
                },
            )
            return repository
        }

        private fun buildRemoteViews(
            context: Context,
            options: Bundle,
            today: LocalDate,
            entry: DayEntry?,
            categoryOrder: List<LogCategory>,
            widgetId: Int,
        ): RemoteViews {
            val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
            return when {
                minWidth >= 109 && minHeight >= TALL_MIN_HEIGHT_DP ->
                    buildTall(context, today, entry, minWidth, minHeight, categoryOrder, widgetId)
                minWidth >= 109 && minHeight >= MEDIUM_MIN_HEIGHT_DP -> buildMedium(
                    context,
                    today,
                    entry,
                    showFlow = LogCategory.FLOW in categoryOrder,
                )
                else -> buildSmall(context, today, entry)
            }
        }

        private fun buildSmall(context: Context, today: LocalDate, entry: DayEntry?): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_today_small)
            val isPeriod = entry?.isPeriodDay == true
            val dayText = if (isPeriod) {
                "✓ ${today.dayOfMonth}"
            } else {
                today.dayOfMonth.toString()
            }
            views.setTextViewText(R.id.widget_period_toggle, dayText)
            views.setTextColor(
                R.id.widget_period_toggle,
                context.getColor(if (isPeriod) R.color.widget_accent else R.color.widget_text),
            )
            val status = context.getString(
                if (isPeriod) R.string.widget_period_status_on else R.string.widget_period_status_off,
            )
            val dateLabel = today.formatForDisplay(context.resources.configuration.locales[0])
            views.setContentDescription(
                R.id.widget_period_toggle,
                context.getString(R.string.widget_small_content_description, dateLabel, status),
            )
            views.setOnClickPendingIntent(
                R.id.widget_period_toggle,
                broadcastPendingIntent(context, REQUEST_TOGGLE_PERIOD, ACTION_TOGGLE_PERIOD),
            )
            return views
        }

        private fun buildMedium(
            context: Context,
            today: LocalDate,
            entry: DayEntry?,
            showFlow: Boolean,
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_today_medium)
            bindHeader(views, context, today, entry)
            if (showFlow) {
                bindFlow(views, context, entry)
            }
            views.setOnClickPendingIntent(
                R.id.widget_date,
                openTodayDetailsPendingIntent(context, REQUEST_OPEN_DATE),
            )
            views.setOnClickPendingIntent(
                R.id.widget_edit_details,
                openTodayDetailsPendingIntent(context, REQUEST_OPEN_EDIT),
            )
            return views
        }

        private fun buildTall(
            context: Context,
            today: LocalDate,
            entry: DayEntry?,
            minWidth: Int,
            minHeight: Int,
            categoryOrder: List<LogCategory>,
            widgetId: Int,
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_today_tall)
            bindHeader(views, context, today, entry)
            if (LogCategory.FLOW in categoryOrder) {
                bindFlow(views, context, entry)
            }
            bindLabelSlots(views, context, entry, minWidth, minHeight, categoryOrder, widgetId)
            views.setOnClickPendingIntent(
                R.id.widget_date,
                openTodayDetailsPendingIntent(context, REQUEST_OPEN_DATE),
            )
            views.setOnClickPendingIntent(
                R.id.widget_edit_details,
                openTodayDetailsPendingIntent(context, REQUEST_OPEN_EDIT),
            )
            return views
        }

        private fun bindLabelSlots(
            views: RemoteViews,
            context: Context,
            entry: DayEntry?,
            minWidth: Int,
            minHeight: Int,
            categoryOrder: List<LogCategory>,
            widgetId: Int,
        ) {
            val columns = columnsFor(minWidth)
            val categories = categoryOrder.mapNotNull { category ->
                val labels = LogLabel.inCategory(category)
                if (labels.isEmpty()) null else category to labels.chunked(columns)
            }

            val available = (minHeight - FIXED_TALL_HEIGHT_DP).coerceAtLeast(0)
            val visibleCategories = mutableListOf<Pair<LogCategory, List<List<LogLabel>>>>()
            var remaining = available
            categories.forEach { category ->
                if (remaining >= HEADER_HEIGHT_DP + ROW_HEIGHT_DP) {
                    visibleCategories.add(category)
                    remaining -= HEADER_HEIGHT_DP + ROW_HEIGHT_DP
                }
            }

            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val slots = mutableListOf<WidgetSlot>()
            visibleCategories.forEach { (category, pages) ->
                val pageCount = pages.size
                val stored = prefs.getInt(pageKey(widgetId, category), 0)
                val pageIndex = if (pageCount > 1 && stored >= 0) stored % pageCount else 0
                slots.add(WidgetSlot.Header(category, pageIndex, pageCount))
                slots.add(WidgetSlot.Labels(pages[pageIndex]))
            }
            val currentLabels = entry?.labels.orEmpty()
            for (slotIndex in 0 until SLOT_COUNT) {
                val slotView = id(context, "widget_slot_$slotIndex")
                val headerView = id(context, "widget_slot_${slotIndex}_header")
                val chipsView = id(context, "widget_slot_${slotIndex}_chips")
                val slot = slots.getOrNull(slotIndex)
                if (slot == null) {
                    views.setViewVisibility(slotView, View.GONE)
                    continue
                }
                views.setViewVisibility(slotView, View.VISIBLE)
                when (slot) {
                    is WidgetSlot.Header -> {
                        views.setViewVisibility(headerView, View.VISIBLE)
                        views.setViewVisibility(chipsView, View.GONE)
                        val title = context.getString(slot.category.labelRes())
                        if (slot.pageCount > 1) {
                            views.setTextViewText(
                                headerView,
                                context.getString(
                                    R.string.widget_category_page,
                                    title,
                                    slot.pageIndex + 1,
                                    slot.pageCount,
                                ),
                            )
                            views.setContentDescription(
                                headerView,
                                context.getString(R.string.widget_category_next_page, title),
                            )
                            views.setOnClickPendingIntent(
                                headerView,
                                categoryPagePendingIntent(context, widgetId, slot.category),
                            )
                        } else {
                            views.setTextViewText(headerView, title)
                        }
                    }
                    is WidgetSlot.Labels -> {
                        views.setViewVisibility(headerView, View.GONE)
                        views.setViewVisibility(chipsView, View.VISIBLE)
                        for (column in 0 until MAX_SLOT_COLUMNS) {
                            val chipView = id(context, "widget_chip_${slotIndex}_$column")
                            val label = slot.labels.getOrNull(column)
                            if (label == null) {
                                views.setViewVisibility(chipView, View.GONE)
                                continue
                            }
                            views.setViewVisibility(chipView, View.VISIBLE)
                            val selected = label in currentLabels
                            val text = context.getString(label.labelRes())
                            val textView = id(context, "widget_text_${slotIndex}_$column")
                            views.setTextViewText(textView, if (selected) "✓ $text" else text)
                            views.setTextColor(
                                textView,
                                context.getColor(
                                    if (selected) R.color.widget_accent else R.color.widget_text,
                                ),
                            )
                            views.setImageViewResource(
                                id(context, "widget_icon_${slotIndex}_$column"),
                                label.iconRes(),
                            )
                            views.setOnClickPendingIntent(
                                chipView,
                                broadcastPendingIntent(
                                    context = context,
                                    requestCode = REQUEST_LABEL_BASE + label.ordinal,
                                    action = ACTION_TOGGLE_SYMPTOM,
                                    extraKey = EXTRA_SYMPTOM,
                                    extraValue = label.key,
                                ),
                            )
                        }
                    }
                }
            }
        }

        private fun columnsFor(width: Int): Int = when {
            width >= 235 -> 4
            width >= 175 -> 3
            else -> 2
        }

        private fun pageKey(widgetId: Int, category: LogCategory): String =
            "page_${widgetId}_${category.key}"

        private fun categoryPagePendingIntent(
            context: Context,
            widgetId: Int,
            category: LogCategory,
        ): PendingIntent {
            val intent = Intent(context, TodayWidgetProvider::class.java)
                .setAction(ACTION_CATEGORY_PAGE)
                .putExtra(EXTRA_WIDGET_ID, widgetId)
                .putExtra(EXTRA_CATEGORY, category.key)
                .setData(Uri.parse("thaleia://widget/$widgetId/category/${category.key}"))
            return PendingIntent.getBroadcast(
                context,
                REQUEST_CATEGORY_PAGE_BASE + category.ordinal,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun id(context: Context, name: String): Int =
            context.resources.getIdentifier(name, "id", context.packageName)

        private fun bindHeader(
            views: RemoteViews,
            context: Context,
            today: LocalDate,
            entry: DayEntry?,
        ) {
            val locale = context.resources.configuration.locales[0]
            views.setTextViewText(R.id.widget_date, today.formatForDisplay(locale))
            val isPeriod = entry?.isPeriodDay == true
            views.setTextViewText(
                R.id.widget_period_toggle,
                context.getString(
                    if (isPeriod) R.string.widget_period_on else R.string.widget_period_off,
                ),
            )
            views.setTextColor(
                R.id.widget_period_toggle,
                context.getColor(if (isPeriod) R.color.widget_accent else R.color.widget_text),
            )
            views.setContentDescription(
                R.id.widget_period_toggle,
                context.getString(
                    if (isPeriod) R.string.widget_period_status_on else R.string.widget_period_status_off,
                ),
            )
            views.setOnClickPendingIntent(
                R.id.widget_period_toggle,
                broadcastPendingIntent(context, REQUEST_TOGGLE_PERIOD, ACTION_TOGGLE_PERIOD),
            )
        }

        private fun bindFlow(views: RemoteViews, context: Context, entry: DayEntry?) {
            val isPeriod = entry?.isPeriodDay == true
            val flowOptions = listOf(
                Triple(FlowLevel.LIGHT, R.id.widget_flow_light, REQUEST_FLOW_LIGHT),
                Triple(FlowLevel.MEDIUM, R.id.widget_flow_medium, REQUEST_FLOW_MEDIUM),
                Triple(FlowLevel.HEAVY, R.id.widget_flow_heavy, REQUEST_FLOW_HEAVY),
            )
            flowOptions.forEach { (flow, viewId, requestCode) ->
                val selected = isPeriod && entry?.flowLevel == flow
                val label = context.getString(flow.labelRes())
                views.setTextViewText(viewId, if (selected) "✓ $label" else label)
                views.setTextColor(
                    viewId,
                    context.getColor(
                        when {
                            !isPeriod -> R.color.widget_muted
                            selected -> R.color.widget_accent
                            else -> R.color.widget_text
                        },
                    ),
                )
                views.setOnClickPendingIntent(
                    viewId,
                    broadcastPendingIntent(
                        context = context,
                        requestCode = requestCode,
                        action = ACTION_SET_FLOW,
                        extraKey = EXTRA_FLOW,
                        extraValue = flow.key,
                    ),
                )
            }
        }

        private fun broadcastPendingIntent(
            context: Context,
            requestCode: Int,
            action: String,
            extraKey: String? = null,
            extraValue: String? = null,
        ): PendingIntent {
            val intent = Intent(context, TodayWidgetProvider::class.java).setAction(action)
            if (extraKey != null && extraValue != null) {
                intent.putExtra(extraKey, extraValue)
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun openTodayDetailsPendingIntent(context: Context, requestCode: Int): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP,
                )
                putExtra(MainActivity.EXTRA_OPEN_TODAY_DETAILS, true)
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private const val REQUEST_TOGGLE_PERIOD = 1
        private const val REQUEST_FLOW_LIGHT = 10
        private const val REQUEST_FLOW_MEDIUM = 11
        private const val REQUEST_FLOW_HEAVY = 12
        private const val REQUEST_OPEN_DATE = 100
        private const val REQUEST_OPEN_EDIT = 101
        private const val REQUEST_LABEL_BASE = 1000
        private const val REQUEST_CATEGORY_PAGE_BASE = 2000
        private const val PREFS_NAME = "widget_category_pages"
        private const val TALL_MIN_HEIGHT_DP = 160
        private const val MEDIUM_MIN_HEIGHT_DP = 130
        private const val SLOT_COUNT = 20
        private const val MAX_SLOT_COLUMNS = 4
        private const val FIXED_TALL_HEIGHT_DP = 112
        private const val HEADER_HEIGHT_DP = 18
        private const val ROW_HEIGHT_DP = 24
    }
}

private sealed interface WidgetSlot {
    data class Header(
        val category: LogCategory,
        val pageIndex: Int,
        val pageCount: Int,
    ) : WidgetSlot
    data class Labels(val labels: List<LogLabel>) : WidgetSlot
}
