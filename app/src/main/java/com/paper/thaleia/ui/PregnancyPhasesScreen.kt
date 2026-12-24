package com.paper.thaleia.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.DEFAULT_PREGNANCY_PHASE_END_WEEKS
import com.paper.thaleia.domain.PREGNANCY_PHASE_COUNT
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinPageScaffold
import com.paper.thaleia.ui.core.SkinSectionTitle
import com.paper.thaleia.ui.pregnancy.PregnancyUiState
import com.paper.thaleia.ui.pregnancy.PregnancyViewModel

@Composable
fun PregnancyPhasesRoute(
    viewModel: PregnancyViewModel,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) { viewModel.refresh() }
    PregnancyPhasesScreen(
        uiState = uiState,
        onBack = onBack,
    )
}

@Composable
fun PregnancyPhasesScreen(
    uiState: PregnancyUiState,
    onBack: () -> Unit,
) {
    SkinPageScaffold(
        title = stringResource(R.string.pregnancy_phases_title),
        kicker = stringResource(R.string.pregnancy_phases_kicker),
        onBack = onBack,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.pregnancy_phases_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            (0 until PREGNANCY_PHASE_COUNT).forEach { index ->
                SkinCard(modifier = Modifier.fillMaxWidth()) {
                    SkinSectionTitle(title = stringResource(R.string.pregnancy_phase_number, index + 1))
                    PregnancyPhaseDescriptionText(
                        phaseIndex = index,
                        endWeeks = DEFAULT_PREGNANCY_PHASE_END_WEEKS,
                    )
                }
            }
        }
    }
}
