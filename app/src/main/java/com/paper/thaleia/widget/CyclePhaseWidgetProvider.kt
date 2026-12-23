package com.paper.thaleia.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.paper.thaleia.MainActivity
import com.paper.thaleia.R
import com.paper.thaleia.data.SettingsStore
import com.paper.thaleia.domain.currentCycleDay
import com.paper.thaleia.domain.cyclePhaseForDate
import com.paper.thaleia.domain.effectiveCycleLength
import com.paper.thaleia.domain.effectivePeriodDuration
import com.paper.thaleia.domain.effectiveStartDate
import com.paper.thaleia.domain.pregnancyProgress
import com.paper.thaleia.ui.formatForDisplay
import com.paper.thaleia.ui.labelRes
import com.paper.thaleia.ui.pregnancyPhaseTrimesterRes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Compact widget that shows the current cycle or pregnancy phase and day. */
class CyclePhaseWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                updateAll(appContext)
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        suspend fun updateAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, CyclePhaseWidgetProvider::class.java),
            )
            if (ids.isEmpty()) return
            val today = LocalDate.now()
            val repository = TodayWidgetProvider.createRepository(appContext)
            val settingsStore = SettingsStore(appContext)
            val cycles = repository.getCycles()
            val pregnancy = settingsStore.loadPregnancyState()
            val settings = settingsStore.loadCycleDurationSettings()
            val manualPhase = settingsStore.loadManualCyclePhase()
            val style = widgetStyleFor(settingsStore.loadSkin(), isNightTheme(appContext))
            val locale = appContext.resources.configuration.locales[0]
            val dateLabel = today.formatForDisplay(locale)

            val title: String
            val dayText: String
            val phaseText: String
            val pregnancyStart = pregnancy.effectiveStartDate()
            val dayEntries = repository.getDayEntries()
            val hasMarkedPregnancyDays = dayEntries.any { it.isPregnancyDay }
            val todayMarkedPregnancy = dayEntries.firstOrNull { it.date == today }?.isPregnancyDay == true
            val pregnancyToday = pregnancy.active &&
                (pregnancyStart == null || !today.isBefore(pregnancyStart)) &&
                (!hasMarkedPregnancyDays || todayMarkedPregnancy)
            if (pregnancyToday) {
                val progress = pregnancyProgress(pregnancy, today)
                title = appContext.getString(R.string.widget_phase_title_pregnancy)
                dayText = if (progress != null) {
                    appContext.getString(
                        R.string.widget_phase_pregnancy_day,
                        progress.week,
                        progress.dayInWeek,
                    )
                } else {
                    appContext.getString(R.string.widget_phase_no_data)
                }
                phaseText = if (progress != null) {
                    appContext.getString(pregnancyPhaseTrimesterRes(progress.phaseIndex))
                } else {
                    ""
                }
            } else {
                val cycleDay = currentCycleDay(cycles, today)
                title = appContext.getString(R.string.widget_phase_title_cycle)
                dayText = if (cycleDay != null) {
                    appContext.getString(R.string.widget_phase_cycle_day, cycleDay)
                } else {
                    appContext.getString(R.string.widget_phase_no_data)
                }
                val phase = if (cycleDay != null) {
                    manualPhase ?: cyclePhaseForDate(
                        cycles = cycles,
                        averageCycleLengthDays = effectiveCycleLength(cycles, settings),
                        averagePeriodDurationDays = effectivePeriodDuration(cycles, settings),
                        date = today,
                        settings = settings,
                    )
                } else {
                    null
                }
                phaseText = phase?.let { appContext.getString(it.labelRes()) }.orEmpty()
            }

            ids.forEach { widgetId ->
                val views = RemoteViews(appContext.packageName, R.layout.widget_cycle_phase)
                views.setInt(R.id.widget_root, "setBackgroundResource", style.backgroundRes)
                views.setTextViewText(R.id.widget_phase_title, title)
                views.setTextColor(R.id.widget_phase_title, style.muted)
                views.setTextViewText(R.id.widget_phase_day, dayText)
                views.setTextColor(R.id.widget_phase_day, style.text)
                views.setTextViewText(R.id.widget_phase_phase, phaseText)
                views.setTextColor(R.id.widget_phase_phase, style.accent)
                views.setViewVisibility(
                    R.id.widget_phase_phase,
                    if (phaseText.isEmpty()) View.GONE else View.VISIBLE,
                )
                views.setTextViewText(R.id.widget_phase_date, dateLabel)
                views.setTextColor(R.id.widget_phase_date, style.muted)
                views.setContentDescription(
                    R.id.widget_root,
                    listOf(title, dayText, phaseText, dateLabel)
                        .filter { it.isNotBlank() }
                        .joinToString(". "),
                )
                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    openAppPendingIntent(appContext, widgetId, pregnancyToday),
                )
                manager.updateAppWidget(widgetId, views)
            }
        }

        private fun openAppPendingIntent(
            context: Context,
            widgetId: Int,
            openPregnancy: Boolean,
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP,
                )
                if (openPregnancy) {
                    putExtra(MainActivity.EXTRA_OPEN_PREGNANCY, true)
                }
            }
            return PendingIntent.getActivity(
                context,
                5000 + widgetId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
