package com.paper.thaleia.ui.core

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.ui.formatForDisplay
import com.paper.thaleia.ui.formatPregnancyMessage
import com.paper.thaleia.ui.home.HomeUiState
import com.paper.thaleia.ui.nextPregnancyMessageIndex
import com.paper.thaleia.ui.pregnancyPhaseMessagesArrayRes
import com.paper.thaleia.ui.pregnancyPhaseTitleRes
import com.paper.thaleia.ui.pregnancyTrimesterRes
import com.paper.thaleia.ui.theme.LocalSkin
import kotlinx.coroutines.delay
import kotlin.random.Random

private const val PREGNANCY_MESSAGE_ROTATION_MILLIS = 4 * 60 * 60 * 1000L

/** Home summary shown instead of the fertile window while pregnancy mode is active. */
@Composable
fun PregnancyHomeCard(
    uiState: HomeUiState,
    onOpenPregnancy: () -> Unit,
    onOpenJournal: () -> Unit = {},
    onOpenBaby: () -> Unit = {},
    onShowInfo: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val progress = uiState.pregnancyProgress
    val phaseIndex = progress?.phaseIndex
    SkinCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        onClick = onOpenPregnancy,
    ) {
        SkinSectionTitle(title = stringResource(R.string.home_pregnancy_title))
        if (progress != null && phaseIndex != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SkinPregnancyRing(progress = progress)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(pregnancyTrimesterRes(progress.trimester)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(pregnancyPhaseTitleRes(phaseIndex)),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        SkinActionButton(
                            onClick = onShowInfo,
                            contentDescription = stringResource(R.string.pregnancy_phase_about),
                            iconRes = LocalSkin.current.icons.info,
                        )
                    }
                    Text(
                        text = if (progress.dayInWeek > 0) {
                            stringResource(
                                R.string.home_pregnancy_week_day,
                                progress.week,
                                progress.dayInWeek,
                            )
                        } else {
                            stringResource(R.string.home_pregnancy_week, progress.week)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    uiState.pregnancyDueDate?.let { due ->
                        Text(
                            text = stringResource(
                                R.string.home_pregnancy_due,
                                due.formatForDisplay(locale),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            PregnancyWarmMessage(
                phaseIndex = phaseIndex,
                babyName = uiState.pregnancyBabyName,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_baby),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(R.string.home_pregnancy_tracking_paused),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
        PregnancyHomeActions(
            onOpenPregnancy = onOpenPregnancy,
            onOpenJournal = onOpenJournal,
            onOpenBaby = onOpenBaby,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Rotating gentle message for the current pregnancy phase, with optional baby name. */
@Composable
fun PregnancyWarmMessage(
    phaseIndex: Int,
    babyName: String = "",
    modifier: Modifier = Modifier,
) {
    val phaseMessages = stringArrayResource(pregnancyPhaseMessagesArrayRes(phaseIndex))
    val transversalMessages = stringArrayResource(R.array.pregnancy_messages_transversal)
    val messages = remember(phaseMessages.size, transversalMessages.size) {
        phaseMessages + transversalMessages
    }
    val fallbackName = stringResource(R.string.pregnancy_name_fallback)
    var messageIndex by rememberSaveable(phaseIndex) {
        mutableIntStateOf(if (messages.isEmpty()) 0 else Random.nextInt(messages.size))
    }
    LaunchedEffect(phaseIndex, messages.size) {
        while (true) {
            delay(PREGNANCY_MESSAGE_ROTATION_MILLIS)
            messageIndex = nextPregnancyMessageIndex(messages.size, messageIndex)
        }
    }
    val message = messages.getOrNull(messageIndex.coerceIn(0, (messages.size - 1).coerceAtLeast(0))).orEmpty()
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = formatPregnancyMessage(message, babyName, fallbackName),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(1f)
                .padding(top = 4.dp),
        )
        IconButton(
            onClick = { messageIndex = nextPregnancyMessageIndex(messages.size, messageIndex) },
            modifier = Modifier.size(44.dp),
        ) {
            Icon(
                painter = painterResource(LocalSkin.current.icons.refresh),
                contentDescription = stringResource(R.string.home_phase_new_message),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
