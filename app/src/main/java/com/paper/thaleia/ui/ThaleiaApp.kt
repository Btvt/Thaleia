package com.paper.thaleia.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.ui.calendar.CalendarRoute
import com.paper.thaleia.ui.calendar.CalendarViewModel
import com.paper.thaleia.ui.dayedit.DayEditOutcome
import com.paper.thaleia.ui.dayedit.DayEditRoute
import com.paper.thaleia.ui.dayedit.DayEditViewModel
import com.paper.thaleia.ui.help.HelpRoute
import com.paper.thaleia.ui.home.HomeRoute
import com.paper.thaleia.ui.home.HomeViewModel
import com.paper.thaleia.ui.settings.SettingsRoute
import com.paper.thaleia.ui.settings.SettingsViewModel
import java.time.LocalDate

private object Routes {
    const val HOME = "home"
    const val CALENDAR = "calendar"
    const val SETTINGS = "settings"
    const val HELP = "help"
    const val CYCLE_PHASES = "cycle_phases"
    const val DAY_EDIT = "dayEdit"
    const val DAY_EDIT_DATE_ARG = "date"
    const val DAY_EDIT_ROUTE = "$DAY_EDIT/{$DAY_EDIT_DATE_ARG}"

    fun dayEdit(date: LocalDate): String = "$DAY_EDIT/$date"
}

private const val DAY_EDIT_OUTCOME_KEY = "day_edit_outcome"

@Composable
fun ThaleiaApp(repository: CycleRepository) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
    ) {
        composable(Routes.HOME) {
            val viewModel: HomeViewModel = viewModel(factory = HomeViewModel.factory(repository))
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
                onLogPeriod = { navController.navigate(Routes.dayEdit(LocalDate.now())) },
                onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenHelp = { navController.navigate(Routes.HELP) },
                onOpenCyclePhases = { navController.navigate(Routes.CYCLE_PHASES) },
            )
        }

        composable(Routes.SETTINGS) {
            val context = LocalContext.current.applicationContext
            val viewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.factory(repository, context),
            )
            SettingsRoute(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenHelp = { navController.navigate(Routes.HELP) },
            )
        }

        composable(Routes.HELP) {
            HelpRoute(onBack = { navController.popBackStack() })
        }

        composable(Routes.CYCLE_PHASES) {
            CyclePhasesRoute(onBack = { navController.popBackStack() })
        }

        composable(Routes.CALENDAR) { backStackEntry ->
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
            CalendarRoute(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onEditDay = { date -> navController.navigate(Routes.dayEdit(date)) },
                onOpenHelp = { navController.navigate(Routes.HELP) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                dayEditOutcome = dayEditOutcome,
                onDayEditOutcomeHandled = {
                    backStackEntry.savedStateHandle[DAY_EDIT_OUTCOME_KEY] = null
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
