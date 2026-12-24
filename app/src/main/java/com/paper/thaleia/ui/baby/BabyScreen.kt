package com.paper.thaleia.ui.baby

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.BABY_DEVELOPMENT_STAGES
import com.paper.thaleia.domain.BABY_STAGE_AFTER_DUE_DATE_ID
import com.paper.thaleia.domain.BabyDevelopmentDatabase
import com.paper.thaleia.domain.BabyDiscoveryAspect
import com.paper.thaleia.domain.BabyLengthBasis
import com.paper.thaleia.domain.BabyLengthRange
import com.paper.thaleia.domain.BabyStageContent
import com.paper.thaleia.domain.BabyWeightRange
import com.paper.thaleia.domain.babyDevelopmentStageId
import com.paper.thaleia.domain.pregnancyTrimesterForWeek
import com.paper.thaleia.ui.core.PregnancyPillButton
import com.paper.thaleia.ui.core.SkinActionButton
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinCollapseTriangle
import com.paper.thaleia.ui.core.SkinOutlinedButton
import com.paper.thaleia.ui.core.SkinPageScaffold
import com.paper.thaleia.ui.pregnancy.PregnancyUiState
import com.paper.thaleia.ui.pregnancy.PregnancyViewModel
import com.paper.thaleia.ui.pregnancyTrimesterRes
import com.paper.thaleia.ui.theme.LocalSkin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sqrt

@Composable
fun BabyRoute(
    viewModel: PregnancyViewModel,
    onBack: () -> Unit,
    onOpenJournalNote: () -> Unit = {},
    onOpenPregnancy: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) { viewModel.refresh() }
    BabyScreen(
        uiState = uiState,
        onBack = onBack,
        onOpenJournalNote = onOpenJournalNote,
        onOpenPregnancy = onOpenPregnancy,
    )
}

@Composable
fun BabyScreen(
    uiState: PregnancyUiState,
    onBack: () -> Unit,
    onOpenJournalNote: () -> Unit = {},
    onOpenPregnancy: () -> Unit = {},
) {
    SkinPageScaffold(
        title = stringResource(R.string.baby_title),
        kicker = stringResource(R.string.baby_kicker),
        titleActions = {
            SkinActionButton(
                onClick = onOpenJournalNote,
                contentDescription = stringResource(R.string.journal_title),
                iconRes = LocalSkin.current.icons.note,
            )
            SkinActionButton(
                onClick = onOpenPregnancy,
                contentDescription = stringResource(R.string.pregnancy_title),
                iconRes = R.drawable.ic_pregnant_woman,
            )
        },
        onBack = onBack,
    ) { padding ->
        val progress = uiState.progress
        if (progress == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                SkinCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.baby_no_progress),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            return@SkinPageScaffold
        }
        val isPastDueDate = progress.daysUntilDue < 0
        val stageId = babyDevelopmentStageId(progress.week, isPastDueDate)
        val database = rememberBabyDevelopmentDatabase()
        val language = rememberBabyLanguage()
        // Timeline preview: changes only what is shown, never the saved pregnancy data.
        var previewStageId by rememberSaveable { mutableStateOf<String?>(null) }
        // Every card can collapse. Details and the timeline start collapsed.
        var collapsedRaw by rememberSaveable { mutableStateOf("details,timeline") }
        val collapsedKeys = remember(collapsedRaw) {
            collapsedRaw.split(',').filter { it.isNotBlank() }.toSet()
        }
        fun toggleCard(key: String) {
            collapsedRaw = if (key in collapsedKeys) {
                collapsedKeys - key
            } else {
                collapsedKeys + key
            }.joinToString(",")
        }
        var timelineScrollToken by remember { mutableIntStateOf(0) }
        val validPreviewId = previewStageId?.takeIf { id ->
            id != stageId && database?.stage(id) != null
        }
        val displayedStageId = validPreviewId ?: stageId
        val isPreviewing = validPreviewId != null
        val currentStage = database?.stage(stageId)
        val stage = database?.stage(displayedStageId)
        val scrollState = rememberScrollState()
        val scope = rememberCoroutineScope()
        val timelineRequester = remember { BringIntoViewRequester() }
        LaunchedEffect(timelineScrollToken) {
            if (timelineScrollToken > 0) {
                delay(80)
                timelineRequester.bringIntoView()
            }
        }
        val maxLengthMid = remember(database) {
            database?.stages?.mapNotNull { content ->
                content.length?.let { (it.fromMm + it.toMm) / 2f }
            }?.maxOrNull() ?: 0f
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Current pregnancy week, stage and the weekly headline.
            BabyCollapsibleCard(
                title = stringResource(pregnancyTrimesterRes(progress.trimester)),
                collapsed = "week" in collapsedKeys,
                onToggle = { toggleCard("week") },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (progress.dayInWeek > 0) {
                        stringResource(
                            R.string.pregnancy_week_summary,
                            progress.week,
                            progress.dayInWeek,
                        )
                    } else {
                        stringResource(R.string.home_pregnancy_week, progress.week)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                // Current developmental stage.
                Text(
                    text = stringResource(R.string.baby_current_stage_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = currentStage?.title?.resolve(language) ?: stringResource(R.string.baby_content_unavailable_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                currentStage?.let { content ->
                    Text(
                        text = content.summary.resolve(language),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BabyPillButton(
                        label = stringResource(R.string.baby_show_timeline),
                        onClick = {
                            collapsedRaw = (collapsedKeys - "timeline").joinToString(",")
                            timelineScrollToken++
                        },
                    )
                    Box(modifier = Modifier.weight(1f))
                    PregnancyPillButton(onClick = onOpenPregnancy)
                }
            }

            // Interactive 3D model: one local model per developmental stage.
            if (stage != null) {
                BabyCollapsibleCard(
                    title = stringResource(R.string.baby_section_viewer),
                    collapsed = "viewer" in collapsedKeys,
                    onToggle = { toggleCard("viewer") },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (isPreviewing) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.baby_preview_title,
                                    stage.title.resolve(language),
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                onClick = { previewStageId = null },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Text(
                                    text = stringResource(R.string.baby_preview_back),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                    BabyModelViewer(
                        stage = stage,
                        language = language,
                        modifier = Modifier.fillMaxWidth(),
                        // The small personal note shows once the model has a human baby shape.
                        showPersonalNote = stage.modelId !in BABY_MODEL_IDS_WITHOUT_BABY_FORM,
                    )
                    Text(
                        text = stringResource(R.string.baby_model_hint_and_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (database == null || stage == null) {
                SkinCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.baby_content_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else {
                // This week's discoveries, grouped by topic.
                BabyCollapsibleCard(
                    title = stringResource(R.string.baby_section_discoveries),
                    collapsed = "discoveries" in collapsedKeys,
                    onToggle = { toggleCard("discoveries") },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val discoveryGroups = stage.discoveries.groupBy { it.aspect }
                    discoveryGroups.forEach { (aspect, items) ->
                        Text(
                            text = discoveryAspectLabel(aspect),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        items.forEach { item ->
                            BulletLine(item.text.resolve(language))
                        }
                    }
                }

                // Approximate size and weight.
                BabyCollapsibleCard(
                    title = stringResource(R.string.baby_section_size),
                    collapsed = "size" in collapsedKeys,
                    onToggle = { toggleCard("size") },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (stage.length == null && stage.weight == null) {
                        Text(
                            text = stringResource(R.string.baby_size_no_range),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        stage.length?.let { length ->
                            Text(
                                text = stringResource(
                                    R.string.baby_size_length_label,
                                    formatLength(length),
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            val basis = when (length.basis) {
                                BabyLengthBasis.CROWN_RUMP -> stringResource(R.string.baby_length_basis_crown_rump)
                                BabyLengthBasis.CROWN_HEEL -> stringResource(R.string.baby_length_basis_crown_heel)
                            }
                            Text(
                                text = stringResource(R.string.baby_size_length_basis, basis),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        stage.weight?.let { weight ->
                            Text(
                                text = stringResource(
                                    R.string.baby_size_weight_label,
                                    formatWeight(weight),
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.baby_size_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Detailed development information, collapsed by default.
                BabyCollapsibleCard(
                    title = stringResource(R.string.baby_section_details),
                    collapsed = "details" in collapsedKeys,
                    onToggle = { toggleCard("details") },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    run {
                        Text(
                            text = stringResource(R.string.baby_gestational_age_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stage.description.resolve(language),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (stage.milestones.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.baby_section_milestones),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            stage.milestones.forEach { item ->
                                BulletLine(item.text.resolve(language))
                            }
                        }
                        if (stage.organsAndSenses.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.baby_section_organs),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            stage.organsAndSenses.forEach { item ->
                                BulletLine(item.text.resolve(language))
                            }
                        }
                        val sources = database.sources(stage)
                        if (sources.isNotEmpty()) {
                            val sourceLabel = stringResource(R.string.baby_content_sources_label)
                            val linkColor = MaterialTheme.colorScheme.primary
                            val uriHandler = LocalUriHandler.current
                            val sourcesText = buildAnnotatedString {
                                append(sourceLabel)
                                sources.forEachIndexed { index, source ->
                                    if (index > 0) append(", ")
                                    val url = source.url
                                    if (url.startsWith("https://") || url.startsWith("http://")) {
                                        withLink(
                                            LinkAnnotation.Url(
                                                url = url,
                                                styles = TextLinkStyles(
                                                    SpanStyle(
                                                        color = linkColor,
                                                        textDecoration = TextDecoration.Underline,
                                                    ),
                                                ),
                                                linkInteractionListener = { uriHandler.openUri(url) },
                                            ),
                                        ) {
                                            append(source.name)
                                        }
                                    } else {
                                        append(source.name)
                                    }
                                }
                            }
                            Text(
                                text = sourcesText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = stringResource(R.string.baby_content_checked, stage.validatedOn),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // A moment together.
                BabyCollapsibleCard(
                    title = stringResource(R.string.baby_section_moment),
                    collapsed = "moment" in collapsedKeys,
                    onToggle = { toggleCard("moment") },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val babyName = uiState.state.babyName.trim()
                    val moment = if (babyName.isNotEmpty()) {
                        stringResource(R.string.baby_moment_body_named, babyName)
                    } else {
                        stringResource(R.string.baby_moment_body)
                    }
                    Text(
                        text = moment,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    BulletLine(stringResource(R.string.baby_moment_idea_talk))
                    BulletLine(stringResource(R.string.baby_moment_idea_quiet))
                    BulletLine(stringResource(R.string.baby_moment_idea_write))
                    SkinOutlinedButton(
                        onClick = onOpenJournalNote,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.baby_moment_journal_button))
                    }
                    Text(
                        text = stringResource(R.string.baby_moment_journal_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Pregnancy developmental timeline. Tapping a stage previews its model and
                // content. It never changes the pregnancy data.
                BabyCollapsibleCard(
                    title = stringResource(R.string.baby_section_timeline),
                    collapsed = "timeline" in collapsedKeys,
                    onToggle = { toggleCard("timeline") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(timelineRequester),
                ) {
                    Text(
                        text = stringResource(R.string.baby_timeline_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val timeline = timelineEntries()
                    var lastTrimester: Int? = null
                    timeline.forEach { entry ->
                        val trimester = if (entry.id == BABY_STAGE_AFTER_DUE_DATE_ID) {
                            null
                        } else {
                            pregnancyTrimesterForWeek(entry.startWeek.coerceAtLeast(1))
                        }
                        if (trimester != null && trimester != lastTrimester) {
                            Text(
                                text = stringResource(pregnancyTrimesterRes(trimester)),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                            lastTrimester = trimester
                        }
                        val current = entry.id == stageId
                        val selected = entry.id == displayedStageId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                )
                                .clickable {
                                    previewStageId = if (entry.id == stageId) null else entry.id
                                    scope.launch { scrollState.animateScrollTo(0) }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            current -> MaterialTheme.colorScheme.primary
                                            selected -> MaterialTheme.colorScheme.secondary
                                            else -> MaterialTheme.colorScheme.outlineVariant
                                        },
                                    ),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = database.stage(entry.id)?.title?.resolve(language) ?: entry.id,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                )
                                val weeksLabel = entry.weeksLabel()
                                if (weeksLabel.isNotBlank()) {
                                    Text(
                                        text = weeksLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                timelineGrowthBar(
                                    database = database,
                                    entryId = entry.id,
                                    maxLengthMid = maxLengthMid,
                                )
                            }
                            when {
                                current -> Text(
                                    text = stringResource(R.string.baby_timeline_current),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                selected -> Text(
                                    text = stringResource(R.string.baby_timeline_preview),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.pregnancy_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BabyCollapsibleCard(
    title: String,
    collapsed: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    SkinCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .clickable(role = Role.Button, onClick = onToggle),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            SkinCollapseTriangle(expanded = !collapsed)
        }
        if (!collapsed) {
            content()
        }
    }
}

@Composable
private fun BabyPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 40.dp),
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun timelineGrowthBar(
    database: BabyDevelopmentDatabase,
    entryId: String,
    maxLengthMid: Float,
) {
    val length = database.stage(entryId)?.length ?: return
    if (maxLengthMid <= 0f) return
    val mid = (length.fromMm + length.toMm) / 2f
    val fraction = sqrt(mid / maxLengthMid).coerceIn(0.08f, 1f)
    Box(
        modifier = Modifier
            .padding(top = 4.dp)
            .fillMaxWidth(0.55f)
            .height(4.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
        )
    }
}

@Composable
private fun discoveryAspectLabel(aspect: BabyDiscoveryAspect): String = stringResource(
    when (aspect) {
        BabyDiscoveryAspect.DEVELOPING -> R.string.baby_aspect_developing
        BabyDiscoveryAspect.PERCEIVES -> R.string.baby_aspect_perceives
        BabyDiscoveryAspect.SENSES -> R.string.baby_aspect_senses
        BabyDiscoveryAspect.ABILITIES -> R.string.baby_aspect_abilities
        BabyDiscoveryAspect.FACT -> R.string.baby_aspect_fact
    },
)

@Composable
private fun formatLength(length: BabyLengthRange): String =
    if (length.fromMm == length.toMm) {
        stringResource(R.string.baby_size_mm_single, length.fromMm)
    } else {
        stringResource(R.string.baby_size_mm_range, length.fromMm, length.toMm)
    }

@Composable
private fun formatWeight(weight: BabyWeightRange): String =
    if (weight.fromG == weight.toG) {
        stringResource(R.string.baby_size_g_single, weight.fromG)
    } else {
        stringResource(R.string.baby_size_g_range, weight.fromG, weight.toG)
    }

@Composable
private fun BulletLine(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "•",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** Models that do not yet show a human baby shape: the ball of cells and the embryo C-shape. */
private val BABY_MODEL_IDS_WITHOUT_BABY_FORM = setOf("stage_early", "stage_embryo")

private data class BabyTimelineEntry(
    val id: String,
    val startWeek: Int,
    val endWeek: Int?,
)

private fun timelineEntries(): List<BabyTimelineEntry> {
    val entries = BABY_DEVELOPMENT_STAGES.map { stage ->
        BabyTimelineEntry(id = stage.id, startWeek = stage.startWeek, endWeek = stage.endWeek)
    }
    return entries + BabyTimelineEntry(
        id = BABY_STAGE_AFTER_DUE_DATE_ID,
        startWeek = -1,
        endWeek = null,
    )
}

@Composable
private fun BabyTimelineEntry.weeksLabel(): String {
    if (startWeek < 0) return ""
    val startWeek = maxOf(1, startWeek)
    return when {
        endWeek == null -> stringResource(R.string.pregnancy_phase_weeks_from, startWeek)
        startWeek == endWeek -> stringResource(R.string.pregnancy_phase_week_one, startWeek)
        else -> stringResource(R.string.pregnancy_phase_weeks_range, startWeek, endWeek)
    }
}
