package com.paper.thaleia.ui.core

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.LateCycleStatus
import com.paper.thaleia.domain.MAX_DAYS_SINCE_LAST_START_FOR_LATE_COUNT
import com.paper.thaleia.ui.formatShortForDisplay
import com.paper.thaleia.ui.home.HomeUiState

@Composable
fun HomeEstimateSupporting(
    uiState: HomeUiState,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val average = uiState.averageCycleLengthDays
        if (average != null) {
            Text(
                text = if (uiState.usesCustomCycleLength) {
                    stringResource(R.string.home_estimate_basis_custom, average)
                } else {
                    pluralStringResource(
                        R.plurals.home_estimate_basis,
                        uiState.cyclesInAverage,
                        uiState.cyclesInAverage,
                        average,
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        uiState.lastCycleStart?.let { start ->
            val end = uiState.lastCycleEnd
            Text(
                text = if (end != null) {
                    stringResource(
                        R.string.home_last_cycle,
                        start.formatShortForDisplay(locale),
                        end.formatShortForDisplay(locale),
                    )
                } else {
                    stringResource(
                        R.string.home_last_cycle_start_only,
                        start.formatShortForDisplay(locale),
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        when (val late = uiState.lateCycleStatus) {
            null -> Unit
            is LateCycleStatus.Late -> Text(
                text = pluralStringResource(R.plurals.home_late_days, late.daysLate, late.daysLate),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LateCycleStatus.TooLongSinceLastStart -> Text(
                text = stringResource(
                    R.string.home_late_too_long,
                    MAX_DAYS_SINCE_LAST_START_FOR_LATE_COUNT,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun FertileWindowDates(
    start: java.time.LocalDate,
    endInclusive: java.time.LocalDate,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    Text(
        text = "${start.formatShortForDisplay(locale)} - ${endInclusive.formatShortForDisplay(locale)}",
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier,
    )
}
