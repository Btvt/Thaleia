package com.paper.thaleia

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.LauncherIconManager
import com.paper.thaleia.data.ReminderRescheduler
import com.paper.thaleia.data.SettingsStore
import com.paper.thaleia.data.WorkManagerReminderScheduler
import com.paper.thaleia.data.local.ThaleiaDatabase
import com.paper.thaleia.domain.AutoLockTimeout
import com.paper.thaleia.domain.visibleCategoryOrder
import com.paper.thaleia.ui.LocalCategoryOrder
import com.paper.thaleia.ui.LocalCustomLogCatalog
import com.paper.thaleia.ui.ThaleiaApp
import com.paper.thaleia.ui.privacy.AppLockScreen
import com.paper.thaleia.ui.theme.ThaleiaTheme
import com.paper.thaleia.widget.TodayWidgetProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private val openTodayDetails = mutableStateOf(false)
    private val openPregnancy = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openTodayDetails.value = consumeOpenTodayDetails(intent)
        openPregnancy.value = consumeOpenPregnancy(intent)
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
            val privacy by settingsStore.privacy.collectAsState()
            val lifecycleOwner = LocalLifecycleOwner.current
            var locked by remember { mutableStateOf(settingsStore.privacy.value.isLockActive) }
            var backgroundAt by remember { mutableStateOf(0L) }
            val darkTheme = isSystemInDarkTheme()
            LaunchedEffect(skin) { LauncherIconManager.apply(context, skin) }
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
                    try {
                        TodayWidgetProvider.updateAll(context)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                    }
                }
                LaunchedEffect(privacy.disableScreenshots) {
                    if (privacy.disableScreenshots) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
                DisposableEffect(lifecycleOwner, privacy) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_STOP -> backgroundAt = SystemClock.elapsedRealtime()
                            Lifecycle.Event.ON_START -> {
                                if (privacy.isLockActive) {
                                    val elapsed = if (backgroundAt == 0L) {
                                        Long.MAX_VALUE
                                    } else {
                                        SystemClock.elapsedRealtime() - backgroundAt
                                    }
                                    if (privacy.autoLockTimeout == AutoLockTimeout.IMMEDIATELY ||
                                        elapsed >= privacy.autoLockTimeout.delayMillis
                                    ) {
                                        locked = true
                                    }
                                }
                            }
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }
                LaunchedEffect(privacy.isLockActive) {
                    if (!privacy.isLockActive) locked = false
                }
                if (locked) {
                    AppLockScreen(privacy = privacy, onUnlocked = { locked = false })
                } else {
                    ThaleiaApp(
                        repository = repository,
                        settingsStore = settingsStore,
                        openTodayDetails = openTodayDetails.value,
                        onTodayDetailsOpened = { openTodayDetails.value = false },
                        openPregnancy = openPregnancy.value,
                        onPregnancyOpened = { openPregnancy.value = false },
                    )
                }
            }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                TodayWidgetProvider.updateAll(applicationContext)
            } catch (_: Exception) {
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (consumeOpenTodayDetails(intent)) {
            openTodayDetails.value = true
        }
        if (consumeOpenPregnancy(intent)) {
            openPregnancy.value = true
        }
    }

    private fun consumeOpenPregnancy(intent: Intent?): Boolean {
        val shouldOpen = intent?.getBooleanExtra(EXTRA_OPEN_PREGNANCY, false) == true
        if (shouldOpen) {
            intent?.removeExtra(EXTRA_OPEN_PREGNANCY)
        }
        return shouldOpen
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
        const val EXTRA_OPEN_PREGNANCY = "open_pregnancy"
    }
}
