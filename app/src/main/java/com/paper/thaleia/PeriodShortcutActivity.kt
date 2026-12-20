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
import com.paper.thaleia.domain.EndPeriodTodayResult
import com.paper.thaleia.domain.StartPeriodTodayResult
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
        if (action != ACTION_PERIOD_STARTED_TODAY && action != ACTION_PERIOD_ENDED_TODAY) {
            finish()
            return
        }

        lifecycleScope.launch {
            val messageRes = try {
                val repository = createRepository()
                val today = LocalDate.now()
                when (action) {
                    ACTION_PERIOD_STARTED_TODAY -> when (repository.startPeriodToday(today)) {
                        is StartPeriodTodayResult.Applied -> R.string.shortcut_period_start_logged
                        StartPeriodTodayResult.AlreadyCovered ->
                            R.string.shortcut_period_already_covered
                    }
                    else -> when (repository.endPeriodToday(today)) {
                        is EndPeriodTodayResult.Applied -> R.string.shortcut_period_end_logged
                        EndPeriodTodayResult.NoOpenPeriod -> R.string.shortcut_period_no_open
                        EndPeriodTodayResult.EndBeforeStart ->
                            R.string.shortcut_period_end_before_start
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
        const val ACTION_PERIOD_STARTED_TODAY = "com.paper.thaleia.action.PERIOD_STARTED_TODAY"
        const val ACTION_PERIOD_ENDED_TODAY = "com.paper.thaleia.action.PERIOD_ENDED_TODAY"
    }
}
