package com.paper.thaleia.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.ui.calendar.CalendarRoute
import com.paper.thaleia.ui.calendar.CalendarViewModel
import com.paper.thaleia.ui.home.HomeRoute
import com.paper.thaleia.ui.home.HomeViewModel
import com.paper.thaleia.ui.logperiod.LogPeriodRoute
import com.paper.thaleia.ui.logperiod.LogPeriodViewModel
import java.time.LocalDate

private object Routes {
    const val HOME = "home"
    const val CALENDAR = "calendar"
    const val LOG_PERIOD = "log_period"
    const val LOG_PERIOD_DATE_ARG = "date"
    const val LOG_PERIOD_ROUTE = "$LOG_PERIOD?$LOG_PERIOD_DATE_ARG={$LOG_PERIOD_DATE_ARG}"

    fun logPeriod(date: LocalDate? = null): String =
        if (date == null) LOG_PERIOD else "$LOG_PERIOD?$LOG_PERIOD_DATE_ARG=$date"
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
            )
        }

        composable(Routes.CALENDAR) {
            val viewModel: CalendarViewModel = viewModel(factory = CalendarViewModel.factory(repository))
            CalendarRoute(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onDaySelected = { date -> navController.navigate(Routes.logPeriod(date)) },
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
            ),
        ) { backStackEntry ->
            val initialDate = backStackEntry.arguments
                ?.getString(Routes.LOG_PERIOD_DATE_ARG)
                ?.let(LocalDate::parse)
            val viewModel: LogPeriodViewModel = viewModel(
                factory = LogPeriodViewModel.factory(repository, initialDate),
            )
            LogPeriodRoute(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
            )
        }
    }
}
