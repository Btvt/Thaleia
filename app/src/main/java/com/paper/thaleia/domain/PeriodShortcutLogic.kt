package com.paper.thaleia.domain

enum class PeriodShortcutAction {
    MARK_PERIOD_TODAY,
    UNMARK_PERIOD_TODAY,
}

data class PeriodShortcutDecision(
    val action: PeriodShortcutAction,
    val isPeriodDay: Boolean,
) {
    val messageKey: String
        get() = when {
            action == PeriodShortcutAction.MARK_PERIOD_TODAY && isPeriodDay -> "shortcut_period_already_marked"
            action == PeriodShortcutAction.MARK_PERIOD_TODAY && !isPeriodDay -> "shortcut_period_marked"
            action == PeriodShortcutAction.UNMARK_PERIOD_TODAY && isPeriodDay -> "shortcut_period_unmarked"
            action == PeriodShortcutAction.UNMARK_PERIOD_TODAY && !isPeriodDay -> "shortcut_period_not_marked"
            else -> "shortcut_period_not_marked"
        }

    val shouldModify: Boolean
        get() = (action == PeriodShortcutAction.MARK_PERIOD_TODAY && !isPeriodDay) ||
            (action == PeriodShortcutAction.UNMARK_PERIOD_TODAY && isPeriodDay)
}

fun parsePeriodShortcutAction(action: String): PeriodShortcutAction? = when (action) {
    "com.paper.thaleia.action.MARK_PERIOD_TODAY" -> PeriodShortcutAction.MARK_PERIOD_TODAY
    "com.paper.thaleia.action.UNMARK_PERIOD_TODAY" -> PeriodShortcutAction.UNMARK_PERIOD_TODAY
    else -> null
}
