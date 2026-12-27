package com.paper.thaleia.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.SettingsStore
import com.paper.thaleia.domain.CalendarDateRange
import com.paper.thaleia.domain.calendarMonthForRange
import com.paper.thaleia.ui.CyclePhasesViewModel
import com.paper.thaleia.ui.appearance.SkinPickerRoute
import com.paper.thaleia.ui.baby.BabyRoute
import com.paper.thaleia.ui.calendar.CalendarRoute
import com.paper.thaleia.ui.calendar.CalendarViewModel
import com.paper.thaleia.ui.core.SkinDestination
import com.paper.thaleia.ui.core.SkinDestinationMapper
import com.paper.thaleia.ui.core.SkinNavigationShell
import com.paper.thaleia.ui.dayedit.DayEditOutcome
import com.paper.thaleia.ui.dayedit.DayEditRoute
import com.paper.thaleia.ui.dayedit.DayEditViewModel
import com.paper.thaleia.ui.didyouknow.DidYouKnowRoute
import com.paper.thaleia.ui.help.HelpRoute
import com.paper.thaleia.ui.history.CycleHistoryRoute
import com.paper.thaleia.ui.history.CycleHistoryViewModel
import com.paper.thaleia.ui.history.ReproductiveHistoryRoute
import com.paper.thaleia.ui.history.ReproductiveHistoryViewModel
import com.paper.thaleia.ui.home.HomeRoute
import com.paper.thaleia.ui.home.HomeViewModel
import com.paper.thaleia.ui.journal.JournalRoute
import com.paper.thaleia.ui.journal.JournalViewModel
import com.paper.thaleia.ui.partnershare.PartnerSharingRoute
import com.paper.thaleia.ui.partnershare.PartnerSharingViewModel
import com.paper.thaleia.ui.notifications.NotificationsRoute
import com.paper.thaleia.ui.notifications.NotificationsViewModel
import com.paper.thaleia.ui.pregnancy.PregnancyRoute
import com.paper.thaleia.ui.pregnancy.PregnancyViewModel
import com.paper.thaleia.ui.profile.LocalProfileHeader
import com.paper.thaleia.ui.profile.ProfileHeaderState
import com.paper.thaleia.ui.profile.ProfileRoute
import com.paper.thaleia.ui.profile.ProfileViewModel
import com.paper.thaleia.ui.settings.PrivacyRoute
import com.paper.thaleia.ui.settings.SettingsRoute
import com.paper.thaleia.ui.settings.SettingsViewModel
import com.paper.thaleia.ui.stats.StatisticsRoute
import com.paper.thaleia.ui.stats.StatisticsViewModel
import java.time.LocalDate
import java.time.YearMonth

private object Routes {
    const val HOME = "home"
    const val CALENDAR = "calendar"
    const val CALENDAR_MONTH_ARG = "month"
    const val CALENDAR_HIGHLIGHT_START_ARG = "highlightStart"
    const val CALENDAR_HIGHLIGHT_END_ARG = "highlightEnd"
    const val CALENDAR_ROUTE =
        "$CALENDAR?$CALENDAR_MONTH_ARG={$CALENDAR_MONTH_ARG}" +
            "&$CALENDAR_HIGHLIGHT_START_ARG={$CALENDAR_HIGHLIGHT_START_ARG}" +
            "&$CALENDAR_HIGHLIGHT_END_ARG={$CALENDAR_HIGHLIGHT_END_ARG}"
    const val SETTINGS = "settings"
    const val PRIVACY = "privacy"
    const val PARTNER_SHARING = "partner_sharing"
    const val PROFILE = "profile"
    const val APPEARANCE = "appearance"
    const val HELP = "help"
    const val DID_YOU_KNOW = "did_you_know"
    const val PATCH_NOTES = "patch_notes"
    const val NOTIFICATIONS = "notifications"
    const val STATISTICS = "statistics"
    const val CYCLE_PHASES = "cycle_phases"
    const val PREGNANCY = "pregnancy"
    const val PREGNANCY_PHASES = "pregnancy_phases"
    const val BABY = "baby"
    const val JOURNAL = "journal"
    const val HISTORY = "reproductive_history"
    const val CYCLE_HISTORY = "cycle_history"
    const val DAY_EDIT = "dayEdit"
    const val DAY_EDIT_DATE_ARG = "date"
    const val DAY_EDIT_ROUTE = "$DAY_EDIT/{$DAY_EDIT_DATE_ARG}"

    fun dayEdit(date: LocalDate): String = "$DAY_EDIT/$date"

    fun calendarWithRange(range: CalendarDateRange): String {
        val month = calendarMonthForRange(range)
        return "$CALENDAR?$CALENDAR_MONTH_ARG=$month" +
            "&$CALENDAR_HIGHLIGHT_START_ARG=${range.startDate}" +
            "&$CALENDAR_HIGHLIGHT_END_ARG=${range.endDate}"
    }
}

private const val DAY_EDIT_OUTCOME_KEY = "day_edit_outcome"

@Composable
fun ThaleiaApp(
    repository: CycleRepository,
    settingsStore: SettingsStore,
    openTodayDetails: Boolean = false,
    onTodayDetailsOpened: () -> Unit = {},
    openPregnancy: Boolean = false,
    onPregnancyOpened: () -> Unit = {},
) {
    val navController = rememberNavController()
    val skin by settingsStore.skin.collectAsState()
    val profiles by settingsStore.profiles.collectAsState()
    val activeProfileId by settingsStore.activeProfileId.collectAsState()
    val activeProfile = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.firstOrNull()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = SkinDestinationMapper.fromRoute(backStackEntry?.destination?.route)

    fun switchProfile(step: Int) {
        if (profiles.size < 2) return
        val index = profiles.indexOfFirst { it.id == activeProfile?.id }
        if (index < 0) return
        val next = profiles[(index + step + profiles.size) % profiles.size]
        settingsStore.activateProfile(next.id)
    }

    fun navigatePrimary(destination: SkinDestination) {
        if (destination == SkinDestination.HOME) {
            // Pop everything above Home so the Today menu always returns to the home screen.
            if (!navController.popBackStack(Routes.HOME, inclusive = false)) {
                navController.navigate(Routes.HOME) { launchSingleTop = true }
            }
            return
        }
        val route = when (destination) {
            SkinDestination.CALENDAR -> Routes.CALENDAR
            SkinDestination.STATISTICS -> Routes.STATISTICS
            SkinDestination.SETTINGS -> Routes.SETTINGS
            else -> return
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    UpdatePrompts(settingsStore)
    WhatsNewDialog(settingsStore)

    val profileHeader = activeProfile?.let { profile ->
        ProfileHeaderState(
            profile = profile,
            profileCount = profiles.size,
            onOpen = { navController.navigate(Routes.PROFILE) { launchSingleTop = true } },
            onNext = { switchProfile(1) },
            onPrevious = { switchProfile(-1) },
        )
    }

    CompositionLocalProvider(LocalProfileHeader provides profileHeader) {
    SkinNavigationShell(
        skin = skin,
        current = currentDestination,
        onNavigate = ::navigatePrimary,
    ) {
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
        ) {
            composable(Routes.HOME) {
                val viewModel: HomeViewModel = viewModel(
                    factory = HomeViewModel.factory(repository, LocalContext.current.applicationContext),
                )
                val lifecycle = LocalLifecycleOwner.current.lifecycle
                DisposableEffect(lifecycle, viewModel) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            viewModel.refresh()
                        }
                    }
                    lifecycle.addObserver(observer)
                    onDispose { lifecycle.removeObserver(observer) }
                }
                HomeRoute(
                    viewModel = viewModel,
                    onOpenCalendar = { navigatePrimary(SkinDestination.CALENDAR) },
                    onShowOnCalendar = { range ->
                        navController.navigate(Routes.calendarWithRange(range))
                    },
                    onOpenSettings = { navigatePrimary(SkinDestination.SETTINGS) },
                    onOpenHelp = { navController.navigate(Routes.HELP) },
                    onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                    onOpenStatistics = { navigatePrimary(SkinDestination.STATISTICS) },
                    onOpenCyclePhases = { navController.navigate(Routes.CYCLE_PHASES) },
                    onOpenPregnancy = { navController.navigate(Routes.PREGNANCY) },
                    onOpenJournal = { navController.navigate(Routes.JOURNAL) },
                    onOpenPregnancyPhases = { navController.navigate(Routes.PREGNANCY_PHASES) },
                    onOpenBaby = { navController.navigate(Routes.BABY) },
                )
            }

            composable(Routes.SETTINGS) {
                val context = LocalContext.current.applicationContext
                val viewModel: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.factory(repository, context),
                )
                SettingsRoute(
                    viewModel = viewModel,
                    onOpenHelp = { navController.navigate(Routes.HELP) },
                    onOpenAppearance = { navController.navigate(Routes.APPEARANCE) },
                    onOpenPatchNotes = { navController.navigate(Routes.PATCH_NOTES) },
                    onOpenPregnancy = { navController.navigate(Routes.PREGNANCY) },
                    onOpenJournal = { navController.navigate(Routes.JOURNAL) },
                    onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                    onOpenPartnerSharing = { navController.navigate(Routes.PARTNER_SHARING) },
                    onOpenProfile = { navController.navigate(Routes.PROFILE) { launchSingleTop = true } },
                    onOpenHistory = { navController.navigate(Routes.HISTORY) },
                )
            }

            composable(Routes.PRIVACY) {
                val context = LocalContext.current.applicationContext
                val viewModel: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.factory(repository, context),
                )
                PrivacyRoute(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                )
            }

            composable(Routes.PARTNER_SHARING) {
                val context = LocalContext.current.applicationContext
                val viewModel: PartnerSharingViewModel = viewModel(
                    factory = PartnerSharingViewModel.factory(repository, context),
                )
                PartnerSharingRoute(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.PROFILE) {
                val context = LocalContext.current.applicationContext
                val viewModel: ProfileViewModel = viewModel(
                    factory = ProfileViewModel.factory(repository, context),
                )
                ProfileRoute(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.APPEARANCE) {
                val activeSkin by settingsStore.skin.collectAsState()
                SkinPickerRoute(
                    activeSkin = activeSkin,
                    onSkinSelected = { selected ->
                        settingsStore.saveSkin(selected)
                    },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.HELP) {
                HelpRoute(
                    onBack = { navController.popBackStack() },
                    onOpenDidYouKnow = { navController.navigate(Routes.DID_YOU_KNOW) },
                )
            }

            composable(Routes.DID_YOU_KNOW) {
                DidYouKnowRoute(onBack = { navController.popBackStack() })
            }

            composable(Routes.PATCH_NOTES) {
                PatchNotesRoute(onBack = { navController.popBackStack() })
            }

            composable(Routes.NOTIFICATIONS) {
                val context = LocalContext.current.applicationContext
                val viewModel: NotificationsViewModel = viewModel(
                    factory = NotificationsViewModel.factory(repository, context),
                )
                NotificationsRoute(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.STATISTICS) {
                val viewModel: StatisticsViewModel = viewModel(
                    factory = StatisticsViewModel.factory(repository),
                )
                StatisticsRoute(
                    viewModel = viewModel,
                )
            }

            composable(Routes.CYCLE_PHASES) {
                val viewModel: CyclePhasesViewModel = viewModel(
                    factory = CyclePhasesViewModel.factory(repository),
                )
                CyclePhasesRoute(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.PREGNANCY) {
                val context = LocalContext.current.applicationContext
                val viewModel: PregnancyViewModel = viewModel(
                    factory = PregnancyViewModel.factory(repository, context),
                )
                PregnancyRoute(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenJournal = { navController.navigate(Routes.JOURNAL) },
                    onOpenPregnancyPhases = { navController.navigate(Routes.PREGNANCY_PHASES) },
                    onOpenBaby = { navController.navigate(Routes.BABY) },
                )
            }

            composable(Routes.BABY) {
                val context = LocalContext.current.applicationContext
                val viewModel: PregnancyViewModel = viewModel(
                    factory = PregnancyViewModel.factory(repository, context),
                )
                BabyRoute(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenJournalNote = { navController.navigate(Routes.dayEdit(LocalDate.now())) },
                    onOpenPregnancy = {
                        navController.navigate(Routes.PREGNANCY) { launchSingleTop = true }
                    },
                )
            }

            composable(Routes.PREGNANCY_PHASES) {
                val context = LocalContext.current.applicationContext
                val viewModel: PregnancyViewModel = viewModel(
                    factory = PregnancyViewModel.factory(repository, context),
                )
                PregnancyPhasesRoute(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.JOURNAL) { journalEntry ->
                val viewModel: JournalViewModel = viewModel(
                    factory = JournalViewModel.factory(repository),
                )
                val dayEditOutcome by journalEntry.savedStateHandle
                    .getStateFlow<DayEditOutcome?>(DAY_EDIT_OUTCOME_KEY, null)
                    .collectAsState()
                JournalRoute(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onEditDay = { date -> navController.navigate(Routes.dayEdit(date)) },
                    onOpenHistory = { navController.navigate(Routes.HISTORY) },
                    dayEditOutcome = dayEditOutcome,
                    onDayEditOutcomeHandled = {
                        journalEntry.savedStateHandle[DAY_EDIT_OUTCOME_KEY] = null
                    },
                )
            }

            composable(
                route = Routes.CALENDAR_ROUTE,
                arguments = listOf(
                    navArgument(Routes.CALENDAR_MONTH_ARG) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument(Routes.CALENDAR_HIGHLIGHT_START_ARG) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument(Routes.CALENDAR_HIGHLIGHT_END_ARG) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) { backStackEntry ->
                val viewModel: CalendarViewModel = viewModel(factory = CalendarViewModel.factory(repository))
                val lifecycle = LocalLifecycleOwner.current.lifecycle
                DisposableEffect(lifecycle, viewModel) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            viewModel.refresh()
                        }
                    }
                    lifecycle.addObserver(observer)
                    onDispose { lifecycle.removeObserver(observer) }
                }
                val dayEditOutcome by backStackEntry.savedStateHandle
                    .getStateFlow<DayEditOutcome?>(DAY_EDIT_OUTCOME_KEY, null)
                    .collectAsState()
                val monthArg = backStackEntry.arguments?.getString(Routes.CALENDAR_MONTH_ARG)
                val startArg = backStackEntry.arguments?.getString(Routes.CALENDAR_HIGHLIGHT_START_ARG)
                val endArg = backStackEntry.arguments?.getString(Routes.CALENDAR_HIGHLIGHT_END_ARG)
                val initialMonth = monthArg?.takeIf { it.isNotBlank() }?.let(YearMonth::parse)
                val initialHighlight = if (
                    !startArg.isNullOrBlank() && !endArg.isNullOrBlank()
                ) {
                    CalendarDateRange(LocalDate.parse(startArg), LocalDate.parse(endArg))
                } else {
                    null
                }
                CalendarRoute(
                    viewModel = viewModel,
                    onEditDay = { date -> navController.navigate(Routes.dayEdit(date)) },
                    onOpenHelp = { navController.navigate(Routes.HELP) },
                    onOpenSettings = { navigatePrimary(SkinDestination.SETTINGS) },
                    onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                    onOpenStatistics = { navigatePrimary(SkinDestination.STATISTICS) },
                    onOpenHistory = { navController.navigate(Routes.CYCLE_HISTORY) },
                    initialMonth = initialMonth,
                    initialHighlight = initialHighlight,
                    dayEditOutcome = dayEditOutcome,
                    onDayEditOutcomeHandled = {
                        backStackEntry.savedStateHandle[DAY_EDIT_OUTCOME_KEY] = null
                    },
                )
            }

            composable(Routes.HISTORY) {
                val viewModel: ReproductiveHistoryViewModel = viewModel(
                    factory = ReproductiveHistoryViewModel.factory(repository),
                )
                ReproductiveHistoryRoute(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.CYCLE_HISTORY) {
                val viewModel: CycleHistoryViewModel = viewModel(
                    factory = CycleHistoryViewModel.factory(repository),
                )
                CycleHistoryRoute(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenRange = { range ->
                        navController.navigate(Routes.calendarWithRange(range)) {
                            popUpTo(Routes.CALENDAR_ROUTE) { inclusive = true }
                        }
                    },
                )
            }

            composable(
                route = Routes.DAY_EDIT_ROUTE,
                arguments = listOf(
                    navArgument(Routes.DAY_EDIT_DATE_ARG) {
                        type = NavType.StringType
                    },
                ),
            ) { backStackEntry ->
                val date = LocalDate.parse(
                    requireNotNull(backStackEntry.arguments?.getString(Routes.DAY_EDIT_DATE_ARG)),
                )
                val viewModel: DayEditViewModel = viewModel(
                    factory = DayEditViewModel.factory(repository, date),
                )
                DayEditRoute(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onFinished = { outcome ->
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.set(DAY_EDIT_OUTCOME_KEY, outcome)
                        navController.popBackStack()
                    },
                )
            }
        }
    }
    }

    LaunchedEffect(openTodayDetails, navController) {
        if (openTodayDetails) {
            navController.navigate(Routes.dayEdit(LocalDate.now()))
            onTodayDetailsOpened()
        }
    }

    LaunchedEffect(openPregnancy, navController) {
        if (openPregnancy) {
            navController.navigate(Routes.PREGNANCY)
            onPregnancyOpened()
        }
    }
}
