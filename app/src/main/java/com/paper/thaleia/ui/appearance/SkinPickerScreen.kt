package com.paper.thaleia.ui.appearance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.data.AppSkin
import com.paper.thaleia.domain.Cycle
import com.paper.thaleia.domain.CyclePhase
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.ui.core.HomeActions
import com.paper.thaleia.ui.core.SkinBadge
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinNavigationShell
import com.paper.thaleia.ui.core.SkinOutlinedButton
import com.paper.thaleia.ui.core.SkinPageScaffold
import com.paper.thaleia.ui.core.SkinPrimaryButton
import com.paper.thaleia.ui.core.SkinSectionTitle
import com.paper.thaleia.ui.home.HomeScreen
import com.paper.thaleia.ui.home.homeUiState
import com.paper.thaleia.ui.theme.LocalSkin
import com.paper.thaleia.ui.theme.SkinManager
import com.paper.thaleia.ui.theme.ThaleiaTheme
import com.paper.thaleia.ui.theme.skinDefinition
import java.time.LocalDate

@Composable
fun SkinPickerRoute(
    activeSkin: AppSkin,
    onSkinSelected: (AppSkin) -> Unit,
    onBack: () -> Unit,
) {
    var previewSkin by remember { mutableStateOf<AppSkin?>(null) }
    val preview = previewSkin
    if (preview != null) {
        SkinPreviewOverlay(
            skin = preview,
            onUse = {
                onSkinSelected(preview)
                previewSkin = null
            },
            onClose = { previewSkin = null },
        )
        return
    }
    SkinPickerScreen(
        activeSkin = activeSkin,
        onSkinSelected = onSkinSelected,
        onPreview = { previewSkin = it },
        onBack = onBack,
    )
}

@Composable
fun SkinPickerScreen(
    activeSkin: AppSkin,
    onSkinSelected: (AppSkin) -> Unit,
    onPreview: (AppSkin) -> Unit,
    onBack: () -> Unit,
) {
    SkinPageScaffold(
        title = stringResource(R.string.appearance_title),
        kicker = stringResource(R.string.settings_appearance_title),
        subtitle = stringResource(R.string.appearance_subtitle),
        onBack = onBack,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SkinManager.skins.forEach { skin ->
                val info = SkinManager.info(skin)
                val active = skin == activeSkin
                SkinCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = if (active) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    } else {
                        null
                    },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SkinPreviewSwatch(skin)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stringResource(info.nameRes),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                )
                                if (active) {
                                    SkinBadge(text = stringResource(R.string.appearance_active_badge))
                                }
                            }
                            Text(
                                text = stringResource(info.taglineRes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        text = stringResource(info.descriptionRes),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(
                            R.string.appearance_nav_label,
                            stringResource(info.navigationRes),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SkinOutlinedButton(
                            onClick = { onPreview(skin) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                painter = painterResource(LocalSkin.current.icons.today),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.appearance_preview),
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                        SkinPrimaryButton(
                            onClick = { onSkinSelected(skin) },
                            enabled = !active,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = stringResource(
                                    if (active) R.string.appearance_active_badge else R.string.appearance_use_skin,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SkinPreviewSwatch(skin: AppSkin, modifier: Modifier = Modifier) {
    val definition = skinDefinition(skin)
    val colors = definition.lightColors
    val shape = when (skin) {
        AppSkin.BOTANICAL -> RoundedCornerShape(22.dp)
        AppSkin.EDITORIAL -> RoundedCornerShape(3.dp)
        AppSkin.MINIMALIST -> RoundedCornerShape(18.dp)
        AppSkin.ROSEWATER -> RoundedCornerShape(24.dp)
        AppSkin.AETHER -> RoundedCornerShape(26.dp)
        AppSkin.SOLSTICE -> RoundedCornerShape(24.dp)
    }
    val blockShape = when (skin) {
        AppSkin.EDITORIAL -> RoundedCornerShape(1.dp)
        else -> RoundedCornerShape(8.dp)
    }
    val pillShape = when (skin) {
        AppSkin.EDITORIAL -> RoundedCornerShape(1.dp)
        else -> RoundedCornerShape(50)
    }
    val dotShape = when (skin) {
        AppSkin.EDITORIAL -> RoundedCornerShape(0.dp)
        else -> RoundedCornerShape(50)
    }
    val topStartColors = when (skin) {
        AppSkin.ROSEWATER, AppSkin.AETHER, AppSkin.SOLSTICE -> definition.art.lightHero
        else -> listOf(colors.primary, colors.primary)
    }
    Column(
        modifier = modifier
            .size(width = 68.dp, height = 64.dp)
            .clip(shape)
            .background(colors.background)
            .border(1.dp, colors.outlineVariant, shape)
            .padding(5.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1.3f)
                    .height(22.dp)
                    .clip(blockShape)
                    .background(androidx.compose.ui.graphics.Brush.horizontalGradient(topStartColors)),
            )
            Box(
                modifier = Modifier
                    .weight(0.7f)
                    .height(22.dp)
                    .clip(blockShape)
                    .background(colors.tertiaryContainer),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(pillShape)
                .background(colors.secondary),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(3) { index ->
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(dotShape)
                        .background(if (index == 0) colors.primary else colors.surfaceVariant),
                )
            }
        }
    }
}

@Composable
private fun SkinPreviewOverlay(
    skin: AppSkin,
    onUse: () -> Unit,
    onClose: () -> Unit,
) {
    val info = SkinManager.info(skin)
    val darkTheme = com.paper.thaleia.ui.theme.LocalDarkTheme.current
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.appearance_preview_title, stringResource(info.nameRes)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.appearance_preview_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SkinOutlinedButton(onClick = onClose, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.appearance_close_preview))
                    }
                    SkinPrimaryButton(onClick = onUse, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.appearance_use_skin))
                    }
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .navigationBarsPadding(),
            ) {
                ThaleiaTheme(skin = skin, darkTheme = darkTheme) {
                    val sampleState = remember(skin) { sampleHomeState() }
                    val noOpActions = HomeActions(
                        onOpenCalendar = {},
                        onShowOnCalendar = {},
                        onOpenSettings = {},
                        onOpenHelp = {},
                        onOpenNotifications = {},
                        onOpenStatistics = {},
                        onOpenCyclePhases = {},
                        onExpandToday = {},
                        onTodayPeriodDayChanged = {},
                        onTodayFlowSelected = {},
                        onTodayLabelToggled = {},
                        onTodayWeightChanged = {},
                        onTodayNoteChanged = {},
                        onSaveToday = {},
                        onRetry = {},
                        onShowPhaseInfo = {},
                    )
                    SkinNavigationShell(
                        skin = skin,
                        current = com.paper.thaleia.ui.core.SkinDestination.HOME,
                        onNavigate = {},
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        PreviewHomeContent(sampleState, noOpActions)
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewHomeContent(sampleState: com.paper.thaleia.ui.home.HomeUiState, actions: HomeActions) {
    val note = stringResource(R.string.appearance_preview_sample_log)
    HomeScreen(
        uiState = sampleState.copy(todayNote = note),
        onOpenCalendar = actions.onOpenCalendar,
        onShowOnCalendar = actions.onShowOnCalendar,
        onOpenSettings = actions.onOpenSettings,
        onOpenHelp = actions.onOpenHelp,
        onOpenNotifications = actions.onOpenNotifications,
        onOpenStatistics = actions.onOpenStatistics,
        onOpenCyclePhases = actions.onOpenCyclePhases,
        onExpandToday = actions.onExpandToday,
        onTodayPeriodDayChanged = actions.onTodayPeriodDayChanged,
        onTodayFlowSelected = actions.onTodayFlowSelected,
        onTodayLabelToggled = actions.onTodayLabelToggled,
        onTodayWeightChanged = actions.onTodayWeightChanged,
        onTodayNoteChanged = actions.onTodayNoteChanged,
        onSaveToday = actions.onSaveToday,
        onRetry = actions.onRetry,
    )
}

private fun sampleHomeState(): com.paper.thaleia.ui.home.HomeUiState {
    val today = LocalDate.now()
    val cycles = listOf(
        Cycle(today.minusDays(101), today.minusDays(97)),
        Cycle(today.minusDays(73), today.minusDays(69)),
        Cycle(today.minusDays(45), today.minusDays(41)),
        Cycle(today.minusDays(17), today.minusDays(13)),
    )
    return homeUiState(
        cycles = cycles,
        estimateDate = today.plusDays(11),
        averageCycleLengthDays = 28,
        today = today,
    ).copy(
        todayIsPeriodDay = true,
        todayFlow = FlowLevel.MEDIUM,
        todayLabels = setOf(LogLabel.CRAMPS),
        todayDraftIsPeriodDay = true,
        todayDraftFlow = FlowLevel.MEDIUM,
        todayDraftLabels = setOf(LogLabel.CRAMPS),
    )
}
