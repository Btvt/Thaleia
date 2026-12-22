package com.paper.thaleia

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.ReminderRescheduler
import com.paper.thaleia.data.SettingsStore
import com.paper.thaleia.data.WorkManagerReminderScheduler
import com.paper.thaleia.data.local.ThaleiaDatabase
import com.paper.thaleia.domain.PeriodShortcutDecision
import com.paper.thaleia.domain.parsePeriodShortcutAction
import com.paper.thaleia.widget.TodayWidgetProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate

class PeriodShortcutActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            finish()
            return
        }
        val action = intent?.action
        val shortcutAction = action?.let { parsePeriodShortcutAction(it) }
        if (shortcutAction == null) {
            finish()
            return
        }

        lifecycleScope.launch {
            val messageRes = try {
                val repository = createRepository()
                val today = LocalDate.now()
                val current = repository.getDayEntry(today)
                val decision = PeriodShortcutDecision(shortcutAction, current?.isPeriodDay == true)
                when {
                    decision.shouldModify -> {
                        when (shortcutAction) {
                            com.paper.thaleia.domain.PeriodShortcutAction.MARK_PERIOD_TODAY ->
                                repository.markPeriodDay(today)
                            com.paper.thaleia.domain.PeriodShortcutAction.UNMARK_PERIOD_TODAY ->
                                repository.deleteDayDetails(today)
                        }
                    }
                }
                messageKeyToRes(decision.messageKey)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                R.string.calendar_action_failed
            }
            Toast.makeText(this@PeriodShortcutActivity, messageRes, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun messageKeyToRes(key: String): Int = when (key) {
        "shortcut_period_marked" -> R.string.shortcut_period_marked
        "shortcut_period_already_marked" -> R.string.shortcut_period_already_marked
        "shortcut_period_unmarked" -> R.string.shortcut_period_unmarked
        "shortcut_period_not_marked" -> R.string.shortcut_period_not_marked
        else -> R.string.calendar_action_failed
    }

    private fun createRepository(): CycleRepository {
        val appContext = applicationContext
        val reminderRescheduler = ReminderRescheduler(
            settingsStore = SettingsStore(appContext),
            scheduler = WorkManagerReminderScheduler(appContext),
        )
        lateinit var repository: CycleRepository
        repository = CycleRepository(
            database = ThaleiaDatabase.getInstance(appContext),
            settingsStore = SettingsStore(appContext),
            onCyclesChanged = {
                reminderRescheduler.reschedule(repository.getEstimatedNextStart())
                TodayWidgetProvider.updateAll(appContext)
            },
        )
        return repository
    }

    companion object {
        const val ACTION_MARK_PERIOD_TODAY = "com.paper.thaleia.action.MARK_PERIOD_TODAY"
        const val ACTION_UNMARK_PERIOD_TODAY = "com.paper.thaleia.action.UNMARK_PERIOD_TODAY"
    }
}
