package com.paper.thaleia.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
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
import com.paper.thaleia.domain.Symptom
import com.paper.thaleia.domain.markPeriodDayValues
import com.paper.thaleia.domain.unmarkPeriodDayValues
import com.paper.thaleia.ui.formatForDisplay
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
 * Tall: adds symptom toggles.
 */
class TodayWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val shouldRefresh = action == AppWidgetManager.ACTION_APPWIDGET_UPDATE ||
            action == AppWidgetManager.ACTION_APPWIDGET_OPTIONS_CHANGED ||
            action == ACTION_TOGGLE_PERIOD ||
            action == ACTION_SET_FLOW ||
            action == ACTION_TOGGLE_SYMPTOM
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
        }
        updateAll(context)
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
                    symptoms = updated.symptoms,
                    note = updated.note,
                )
            }
        } else {
            val updated = markPeriodDayValues(current, today)
            repository.saveDayDetails(
                date = today,
                isPeriodDay = updated.isPeriodDay,
                flow = updated.flowLevel,
                symptoms = updated.symptoms,
                note = updated.note,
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
            symptoms = existing.symptoms,
            note = existing.note,
        )
    }

    private suspend fun toggleSymptom(context: Context, today: LocalDate, key: String?) {
        val symptom = Symptom.fromKey(key) ?: return
        val repository = createRepository(context)
        val existing = repository.getDayEntry(today)
        val currentSymptoms = existing?.symptoms.orEmpty()
        val symptoms = if (symptom in currentSymptoms) {
            currentSymptoms - symptom
        } else {
            currentSymptoms + symptom
        }
        val isPeriodDay = existing?.isPeriodDay == true
        val note = existing?.note
        if (!isPeriodDay && symptoms.isEmpty() && note.isNullOrBlank()) {
            repository.deleteDayDetails(today)
        } else {
            repository.saveDayDetails(
                date = today,
                isPeriodDay = isPeriodDay,
                flow = existing?.flowLevel,
                symptoms = symptoms,
                note = note,
            )
        }
    }

    private fun DayEntry.toValues(): DayEntryValues = DayEntryValues(
        date = date,
        isPeriodDay = isPeriodDay,
        flowLevel = flowLevel,
        symptoms = symptoms,
        note = note,
    )

    companion object {
        const val ACTION_TOGGLE_PERIOD = "com.paper.thaleia.action.WIDGET_TOGGLE_PERIOD"
        const val ACTION_SET_FLOW = "com.paper.thaleia.action.WIDGET_SET_FLOW"
        const val ACTION_TOGGLE_SYMPTOM = "com.paper.thaleia.action.WIDGET_TOGGLE_SYMPTOM"
        const val EXTRA_FLOW = "flow"
        const val EXTRA_SYMPTOM = "symptom"

        suspend fun updateAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, TodayWidgetProvider::class.java),
            )
            if (ids.isEmpty()) return
            val today = LocalDate.now()
            val entry = createRepository(appContext).getDayEntry(today)
            ids.forEach { widgetId ->
                val options = manager.getAppWidgetOptions(widgetId)
                manager.updateAppWidget(
                    widgetId,
                    buildRemoteViews(appContext, options, today, entry),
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
        ): RemoteViews {
            val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
            return when {
                minWidth >= 109 && minHeight >= TALL_MIN_HEIGHT_DP -> buildTall(context, today, entry)
                minWidth >= 109 && minHeight >= 115 -> buildMedium(context, today, entry)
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

        private fun buildMedium(context: Context, today: LocalDate, entry: DayEntry?): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_today_medium)
            bindHeader(views, context, today, entry)
            bindFlow(views, context, entry)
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

        private fun buildTall(context: Context, today: LocalDate, entry: DayEntry?): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_today_tall)
            bindHeader(views, context, today, entry)
            bindFlow(views, context, entry)
            bindSymptoms(views, context, entry)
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

        private fun bindSymptoms(views: RemoteViews, context: Context, entry: DayEntry?) {
            val currentSymptoms = entry?.symptoms.orEmpty()
            SYMPTOM_VIEWS.forEach { (symptom, viewId) ->
                val selected = symptom in currentSymptoms
                val label = context.getString(symptom.labelRes())
                views.setTextViewText(viewId, if (selected) "✓ $label" else label)
                views.setTextColor(
                    viewId,
                    context.getColor(
                        if (selected) R.color.widget_accent else R.color.widget_text,
                    ),
                )
                views.setOnClickPendingIntent(
                    viewId,
                    broadcastPendingIntent(
                        context = context,
                        requestCode = REQUEST_SYMPTOM_BASE + symptom.ordinal,
                        action = ACTION_TOGGLE_SYMPTOM,
                        extraKey = EXTRA_SYMPTOM,
                        extraValue = symptom.key,
                    ),
                )
            }
        }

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
        private const val REQUEST_SYMPTOM_BASE = 20
        private const val TALL_MIN_HEIGHT_DP = 220
        private val SYMPTOM_VIEWS = listOf(
            Symptom.CRAMPS to R.id.widget_symptom_cramps,
            Symptom.HEADACHE to R.id.widget_symptom_headache,
            Symptom.FATIGUE to R.id.widget_symptom_fatigue,
            Symptom.MOOD_CHANGES to R.id.widget_symptom_mood_changes,
            Symptom.BLOATING to R.id.widget_symptom_bloating,
            Symptom.BACK_PAIN to R.id.widget_symptom_back_pain,
            Symptom.NAUSEA to R.id.widget_symptom_nausea,
        )
    }
}
