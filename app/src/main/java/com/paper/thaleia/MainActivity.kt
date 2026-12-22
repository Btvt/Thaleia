package com.paper.thaleia

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.ReminderRescheduler
import com.paper.thaleia.data.SettingsStore
import com.paper.thaleia.data.WorkManagerReminderScheduler
import com.paper.thaleia.data.local.ThaleiaDatabase
import com.paper.thaleia.ui.ThaleiaApp
import com.paper.thaleia.ui.theme.ThaleiaTheme
import kotlinx.coroutines.CancellationException

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current.applicationContext
            val settingsStore = remember { SettingsStore(context) }
            val skin by settingsStore.skin.collectAsState()
            ThaleiaTheme(skin = skin) {
                val reminderRescheduler = remember {
                    ReminderRescheduler(
                        settingsStore = settingsStore,
                        scheduler = WorkManagerReminderScheduler(context),
                    )
                }
                val repository = remember {
                    lateinit var created: CycleRepository
                    created = CycleRepository(
                        database = ThaleiaDatabase.getInstance(context),
                        settingsStore = settingsStore,
                        onCyclesChanged = {
                            reminderRescheduler.reschedule(created.getEstimatedNextStart())
                        },
                    )
                    created
                }
                LaunchedEffect(repository) {
                    try {
                        reminderRescheduler.reschedule(repository.getEstimatedNextStart())
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                    }
                }
                ThaleiaApp(repository, settingsStore)
            }
        }
    }
}
