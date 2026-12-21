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
        if (action != ACTION_MARK_PERIOD_TODAY && action != ACTION_UNMARK_PERIOD_TODAY) {
            finish()
            return
        }

        lifecycleScope.launch {
            val messageRes = try {
                val repository = createRepository()
                val today = LocalDate.now()
                val current = repository.getDayEntry(today)
                when (action) {
                    ACTION_MARK_PERIOD_TODAY -> if (current?.isPeriodDay == true) {
                        R.string.shortcut_period_already_marked
                    } else {
                        repository.markPeriodDay(today)
                        R.string.shortcut_period_marked
                    }
                    else -> if (current?.isPeriodDay == true) {
                        repository.unmarkPeriodDay(today)
                        R.string.shortcut_period_unmarked
                    } else {
                        R.string.shortcut_period_not_marked
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                R.string.calendar_action_failed
            }
            Toast.makeText(this@PeriodShortcutActivity, messageRes, Toast.LENGTH_SHORT).show()
            finish()
        }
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
            },
        )
        return repository
    }

    companion object {
        const val ACTION_MARK_PERIOD_TODAY = "com.paper.thaleia.action.MARK_PERIOD_TODAY"
        const val ACTION_UNMARK_PERIOD_TODAY = "com.paper.thaleia.action.UNMARK_PERIOD_TODAY"
    }
}
