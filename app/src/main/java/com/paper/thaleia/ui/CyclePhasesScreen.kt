package com.paper.thaleia.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.CyclePhase
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinPageScaffold
import com.paper.thaleia.ui.core.SkinSectionTitle

@Composable
fun CyclePhasesRoute(
    viewModel: CyclePhasesViewModel,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) { viewModel.refresh() }
    CyclePhasesScreen(
        uiState = uiState,
        onBack = onBack,
        onManualPhaseSelected = viewModel::setManualPhase,
    )
}

@Composable
fun CyclePhasesScreen(
    onBack: () -> Unit,
    uiState: CyclePhasesUiState = CyclePhasesUiState(),
    onManualPhaseSelected: (CyclePhase?) -> Unit = {},
) {
    SkinPageScaffold(
        title = stringResource(R.string.cycle_phases_title),
        kicker = stringResource(R.string.home_phase_title),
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
            SkinCard(modifier = Modifier.fillMaxWidth()) {
                SkinSectionTitle(title = stringResource(R.string.cycle_phase_current_title))
                Text(
                    text = stringResource(R.string.cycle_phase_current_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    PhaseChoiceRow(
                        label = stringResource(R.string.cycle_phase_current_auto),
                        selected = uiState.manualPhase == null,
                        onClick = { onManualPhaseSelected(null) },
                    )
                    CyclePhase.entries.forEach { phase ->
                        PhaseChoiceRow(
                            label = stringResource(phase.labelRes()),
                            selected = uiState.manualPhase == phase,
                            onClick = { onManualPhaseSelected(phase) },
                        )
                    }
                }
            }
            // Factual descriptions for each phase, not personalised messages.
            CyclePhase.entries.forEach { phase ->
                SkinCard(modifier = Modifier.fillMaxWidth()) {
                    SkinSectionTitle(title = stringResource(phase.labelRes()))
                    PhaseDescriptionText(phase.descriptionRes())
                    Text(
                        text = stringResource(phase.feelingsRes()),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(phase.pregnancyRes()),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(phase.tipsRes()),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun PhaseChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        color = if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    )
}
