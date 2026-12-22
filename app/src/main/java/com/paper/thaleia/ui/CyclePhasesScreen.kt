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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.CyclePhase
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinPageScaffold
import com.paper.thaleia.ui.core.SkinSectionTitle

@Composable
fun CyclePhasesRoute(onBack: () -> Unit) {
    CyclePhasesScreen(onBack = onBack)
}

@Composable
fun CyclePhasesScreen(onBack: () -> Unit) {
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
            // Factual descriptions for each phase, not personalised messages.
            CyclePhase.values().forEach { phase ->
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
