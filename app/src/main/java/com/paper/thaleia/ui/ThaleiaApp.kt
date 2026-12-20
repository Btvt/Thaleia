package com.paper.thaleia.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.domain.CycleRecord
import com.paper.thaleia.ui.calendar.CalendarRoute
import com.paper.thaleia.ui.calendar.CalendarViewModel
import com.paper.thaleia.ui.daylog.DayLogRoute
import com.paper.thaleia.ui.daylog.DayLogViewModel
import com.paper.thaleia.ui.help.HelpRoute
import com.paper.thaleia.ui.home.HomeRoute
import com.paper.thaleia.ui.home.HomeViewModel
import com.paper.thaleia.ui.logperiod.LogPeriodRoute
import com.paper.thaleia.ui.logperiod.LogPeriodViewModel
import com.paper.thaleia.ui.settings.SettingsRoute
import com.paper.thaleia.ui.settings.SettingsViewModel
import java.time.LocalDate

private object Routes {
    const val HOME = "home"
    const val CALENDAR = "calendar"
    const val SETTINGS = "settings"
    const val HELP = "help"
    const val CYCLE_PHASES = "cycle_phases"
    const val DAY_LOG = "day_log"
    const val DAY_LOG_DATE_ARG = "date"
    const val DAY_LOG_ROUTE = "$DAY_LOG/{$DAY_LOG_DATE_ARG}"
    const val LOG_PERIOD = "log_period"
    const val LOG_PERIOD_DATE_ARG = "date"
    const val LOG_PERIOD_ID_ARG = "cycleId"
    const val LOG_PERIOD_START_ARG = "start"
    const val LOG_PERIOD_END_ARG = "end"
    const val LOG_PERIOD_ROUTE =
        "$LOG_PERIOD?$LOG_PERIOD_DATE_ARG={$LOG_PERIOD_DATE_ARG}" +
            "&$LOG_PERIOD_ID_ARG={$LOG_PERIOD_ID_ARG}" +
            "&$LOG_PERIOD_START_ARG={$LOG_PERIOD_START_ARG}" +
            "&$LOG_PERIOD_END_ARG={$LOG_PERIOD_END_ARG}"

    fun logPeriod(date: LocalDate? = null): String =
        if (date == null) LOG_PERIOD else "$LOG_PERIOD?$LOG_PERIOD_DATE_ARG=$date"

    fun dayLog(date: LocalDate): String = "$DAY_LOG/$date"

    fun editPeriod(record: CycleRecord): String {
        val end = record.cycle.endDate?.let { "&$LOG_PERIOD_END_ARG=$it" }.orEmpty()
        return "$LOG_PERIOD?$LOG_PERIOD_ID_ARG=${record.id}" +
            "&$LOG_PERIOD_START_ARG=${record.cycle.startDate}$end"
    }
}

@Composable
fun ThaleiaApp(repository: CycleRepository) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
    ) {
        composable(Routes.HOME) {
            val viewModel: HomeViewModel = viewModel(factory = HomeViewModel.factory(repository))
            HomeRoute(
                viewModel = viewModel,
                onLogPeriod = { navController.navigate(Routes.logPeriod()) },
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

        composable(Routes.CALENDAR) {
            val viewModel: CalendarViewModel = viewModel(factory = CalendarViewModel.factory(repository))
            CalendarRoute(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onLogPeriod = { date -> navController.navigate(Routes.logPeriod(date)) },
                onEditPeriod = { record -> navController.navigate(Routes.editPeriod(record)) },
                onAddDetails = { date -> navController.navigate(Routes.dayLog(date)) },
                onOpenHelp = { navController.navigate(Routes.HELP) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
            )
        }

        composable(
            route = Routes.DAY_LOG_ROUTE,
            arguments = listOf(
                navArgument(Routes.DAY_LOG_DATE_ARG) {
                    type = NavType.StringType
                },
            ),
        ) { backStackEntry ->
            val date = LocalDate.parse(
                requireNotNull(backStackEntry.arguments?.getString(Routes.DAY_LOG_DATE_ARG)),
            )
            val viewModel: DayLogViewModel = viewModel(
                factory = DayLogViewModel.factory(repository, date),
            )
            DayLogRoute(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
            )
        }

        composable(
            route = Routes.LOG_PERIOD_ROUTE,
            arguments = listOf(
                navArgument(Routes.LOG_PERIOD_DATE_ARG) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument(Routes.LOG_PERIOD_ID_ARG) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument(Routes.LOG_PERIOD_START_ARG) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument(Routes.LOG_PERIOD_END_ARG) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { backStackEntry ->
            val arguments = backStackEntry.arguments
            val initialDate = arguments
                ?.getString(Routes.LOG_PERIOD_DATE_ARG)
                ?.let(LocalDate::parse)
            val editingCycleId = arguments
                ?.getString(Routes.LOG_PERIOD_ID_ARG)
                ?.toLongOrNull()
            val initialStartDate = arguments
                ?.getString(Routes.LOG_PERIOD_START_ARG)
                ?.let(LocalDate::parse)
            val initialEndDate = arguments
                ?.getString(Routes.LOG_PERIOD_END_ARG)
                ?.let(LocalDate::parse)
            val viewModel: LogPeriodViewModel = viewModel(
                factory = LogPeriodViewModel.factory(
                    repository = repository,
                    initialDate = initialDate,
                    editingCycleId = editingCycleId,
                    initialStartDate = initialStartDate,
                    initialEndDate = initialEndDate,
                ),
            )
            LogPeriodRoute(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
            )
        }
    }
}
