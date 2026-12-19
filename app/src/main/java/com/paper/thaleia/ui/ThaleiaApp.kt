package com.paper.thaleia.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.ui.home.HomeRoute
import com.paper.thaleia.ui.home.HomeViewModel
import com.paper.thaleia.ui.logperiod.LogPeriodRoute
import com.paper.thaleia.ui.logperiod.LogPeriodViewModel

private object Routes {
    const val HOME = "home"
    const val LOG_PERIOD = "log_period"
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
                onLogPeriod = { navController.navigate(Routes.LOG_PERIOD) },
            )
        }

        composable(Routes.LOG_PERIOD) {
            val viewModel: LogPeriodViewModel = viewModel(factory = LogPeriodViewModel.factory(repository))
            LogPeriodRoute(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() },
            )
        }
    }
}
