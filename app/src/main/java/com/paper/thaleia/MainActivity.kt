package com.paper.thaleia

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.ReminderRescheduler
import com.paper.thaleia.data.SettingsStore
import com.paper.thaleia.data.WorkManagerReminderScheduler
import com.paper.thaleia.data.local.ThaleiaDatabase
import com.paper.thaleia.domain.visibleCategoryOrder
import com.paper.thaleia.ui.LocalCategoryOrder
import com.paper.thaleia.ui.LocalCustomLogCatalog
import com.paper.thaleia.ui.ThaleiaApp
import com.paper.thaleia.ui.theme.ThaleiaTheme
import com.paper.thaleia.widget.TodayWidgetProvider
import kotlinx.coroutines.CancellationException

class MainActivity : AppCompatActivity() {
    private val openTodayDetails = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openTodayDetails.value = consumeOpenTodayDetails(intent)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current.applicationContext
            val settingsStore = remember { SettingsStore(context) }
            val skin by settingsStore.skin.collectAsState()
            val categoryOrder by settingsStore.categoryOrder.collectAsState()
            val hiddenCategories by settingsStore.hiddenCategories.collectAsState()
            val visibleCategories = remember(categoryOrder, hiddenCategories) {
                visibleCategoryOrder(categoryOrder, hiddenCategories)
            }
            val customLogCatalog by settingsStore.customLogCatalog.collectAsState()
            val darkTheme = isSystemInDarkTheme()
            CompositionLocalProvider(
                LocalCategoryOrder provides visibleCategories,
                LocalCustomLogCatalog provides customLogCatalog,
            ) {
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
                            TodayWidgetProvider.updateAll(context)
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
                LaunchedEffect(skin, darkTheme, visibleCategories, customLogCatalog) {
                    TodayWidgetProvider.updateAll(context)
                }
                ThaleiaApp(
                    repository = repository,
                    settingsStore = settingsStore,
                    openTodayDetails = openTodayDetails.value,
                    onTodayDetailsOpened = { openTodayDetails.value = false },
                )
            }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (consumeOpenTodayDetails(intent)) {
            openTodayDetails.value = true
        }
    }

    private fun consumeOpenTodayDetails(intent: Intent?): Boolean {
        val shouldOpen = intent?.getBooleanExtra(EXTRA_OPEN_TODAY_DETAILS, false) == true
        if (shouldOpen) {
            intent?.removeExtra(EXTRA_OPEN_TODAY_DETAILS)
        }
        return shouldOpen
    }

    companion object {
        const val EXTRA_OPEN_TODAY_DETAILS = "open_today_details"
    }
}
