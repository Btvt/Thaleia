package com.paper.thaleia.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.PREGNANCY_PHASE_COUNT
import com.paper.thaleia.domain.pregnancyPhaseEndWeek
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinOutlinedButton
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
        onAutoAdvanceChanged = viewModel::setAutoAdvancePhase,
        onPreviousPhase = viewModel::selectPreviousPhase,
        onNextPhase = viewModel::selectNextPhase,
        onAdjustPhaseEndWeek = viewModel::adjustPhaseEndWeek,
        onResetPhaseEndWeeks = viewModel::resetPhaseEndWeeks,
    )
}

@Composable
fun PregnancyPhasesScreen(
    uiState: PregnancyUiState,
    onBack: () -> Unit,
    onAutoAdvanceChanged: (Boolean) -> Unit = {},
    onPreviousPhase: () -> Unit = {},
    onNextPhase: () -> Unit = {},
    onAdjustPhaseEndWeek: (Int, Int) -> Unit = { _, _ -> },
    onResetPhaseEndWeeks: () -> Unit = {},
) {
    val endWeeks = uiState.state.phaseEndWeeks
    val autoAdvance = uiState.state.autoAdvancePhase
    val currentIndex = uiState.progress?.phaseIndex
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
                    SkinSectionTitle(title = stringResource(pregnancyPhaseTrimesterRes(index)))
                    PregnancyPhaseDescriptionText(phaseIndex = index, endWeeks = endWeeks)
                    val endWeek = pregnancyPhaseEndWeek(index, endWeeks)
                    if (endWeek != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TextButton(
                                onClick = { onAdjustPhaseEndWeek(index, -1) },
                                modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 44.dp),
                            ) {
                                Text("−")
                            }
                            Text(
                                text = stringResource(R.string.pregnancy_phase_ends_at, endWeek),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = { onAdjustPhaseEndWeek(index, 1) },
                                modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 44.dp),
                            ) {
                                Text("+")
                            }
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.pregnancy_phase_ends_open),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            SkinOutlinedButton(
                onClick = onResetPhaseEndWeeks,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.pregnancy_phase_reset))
            }
        }
    }
}
