package com.paper.thaleia.ui.core

import com.paper.thaleia.domain.CalendarDateRange
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.LogLabel

/** Shared home actions. Every skin calls the same ViewModel operations through these callbacks. */
data class HomeActions(
    val onOpenCalendar: () -> Unit,
    val onShowOnCalendar: (CalendarDateRange) -> Unit,
    val onOpenSettings: () -> Unit,
    val onOpenHelp: () -> Unit,
    val onOpenNotifications: () -> Unit,
    val onOpenStatistics: () -> Unit,
    val onOpenCyclePhases: () -> Unit,
    val onOpenPregnancy: () -> Unit = {},
    val onOpenJournal: () -> Unit = {},
    val onOpenBaby: () -> Unit = {},
    val onExpandToday: () -> Unit,
    val onTodayPeriodDayChanged: (Boolean) -> Unit,
    val onTodayPregnancyDayChanged: (Boolean) -> Unit = {},
    val onTodayFlowSelected: (FlowLevel) -> Unit,
    val onTodayLabelToggled: (LogLabel) -> Unit,
    val onTodayCustomLabelToggled: (String) -> Unit = {},
    val onTodayWeightChanged: (String) -> Unit,
    val onTodayNoteChanged: (String) -> Unit,
    val onSaveToday: () -> Unit,
    val onRetry: () -> Unit,
    val onShowPhaseInfo: () -> Unit,
    val onShowPregnancyInfo: () -> Unit = {},
)
