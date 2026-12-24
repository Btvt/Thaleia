package com.paper.thaleia.ui.didyouknow

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.DidYouKnowCard
import com.paper.thaleia.domain.DidYouKnowTopic
import com.paper.thaleia.domain.didYouKnowCards
import com.paper.thaleia.domain.matchesDidYouKnowQuery
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinPageScaffold
import com.paper.thaleia.ui.core.SkinSectionTitle
import com.paper.thaleia.ui.formatForDisplay
import com.paper.thaleia.ui.openUrl

@Composable
fun DidYouKnowRoute(onBack: () -> Unit) {
    DidYouKnowScreen(onBack = onBack)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DidYouKnowScreen(onBack: () -> Unit) {
    var selectedTopicKey by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCardId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedCard = didYouKnowCards.firstOrNull { it.id == selectedCardId }

    BackHandler(enabled = selectedCard != null) {
        selectedCardId = null
    }

    if (selectedCard != null) {
        DidYouKnowDetailScreen(
            card = selectedCard,
            onBack = { selectedCardId = null },
        )
        return
    }

    val context = LocalContext.current
    val selectedTopic = DidYouKnowTopic.entries.firstOrNull { it.name == selectedTopicKey }
    val searchableTexts = buildMap {
        didYouKnowCards.forEach { card ->
            put(
                card.id,
                listOf(
                    stringResource(card.titleRes),
                    stringResource(card.summaryRes),
                    stringResource(card.topic.labelRes),
                ) + card.keywords.map { stringResource(it.labelRes) },
            )
        }
    }
    val visibleCards = didYouKnowCards.filter { card ->
        val texts = searchableTexts[card.id].orEmpty()
        (selectedTopic == null || card.topic == selectedTopic) &&
            matchesDidYouKnowQuery(
                query = searchQuery,
                title = texts.getOrElse(0) { "" },
                summary = texts.getOrElse(1) { "" },
                topic = texts.getOrElse(2) { "" },
                keywordLabels = texts.drop(3),
            )
    }

    SkinPageScaffold(
        title = stringResource(R.string.did_you_know_title),
        kicker = stringResource(R.string.app_name),
        onBack = onBack,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.did_you_know_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text(stringResource(R.string.did_you_know_search_label)) },
                placeholder = { Text(stringResource(R.string.did_you_know_search_placeholder)) },
                singleLine = true,
                trailingIcon = if (searchQuery.isNotBlank()) {
                    {
                        TextButton(onClick = { searchQuery = "" }) {
                            Text(stringResource(R.string.did_you_know_search_clear))
                        }
                    }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth(),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TopicPill(
                    label = stringResource(R.string.did_you_know_topic_all),
                    selected = selectedTopic == null,
                    onClick = { selectedTopicKey = null },
                )
                DidYouKnowTopic.entries.forEach { topic ->
                    TopicPill(
                        label = stringResource(topic.labelRes),
                        selected = selectedTopic == topic,
                        onClick = { selectedTopicKey = topic.name },
                    )
                }
            }

            Text(
                text = stringResource(R.string.did_you_know_showing_count, visibleCards.size, didYouKnowCards.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.did_you_know_tap_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (visibleCards.isEmpty()) {
                Text(
                    text = stringResource(R.string.did_you_know_no_results),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            visibleCards.forEach { card ->
                DidYouKnowCardView(
                    card = card,
                    onClick = { selectedCardId = card.id },
                )
            }

            SkinCard(modifier = Modifier.fillMaxWidth()) {
                SkinSectionTitle(title = stringResource(R.string.did_you_know_disclaimer_title))
                Text(
                    text = stringResource(R.string.did_you_know_disclaimer_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DidYouKnowDetailScreen(
    card: DidYouKnowCard,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    SkinPageScaffold(
        title = stringResource(R.string.did_you_know_article_title),
        kicker = stringResource(card.topic.labelRes),
        onBack = onBack,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(card.titleRes),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(card.summaryRes),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(card.detailRes),
                style = MaterialTheme.typography.bodyMedium,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                card.keywords.forEach { keyword ->
                    KeywordTag(label = stringResource(keyword.labelRes))
                }
            }

            SkinCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.did_you_know_source, card.sourceName),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                card.sourceDate?.let { date ->
                    Text(
                        text = stringResource(R.string.did_you_know_source_date, date.formatForDisplay()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = { openUrl(context, card.sourceUrl) },
                    contentPadding = PaddingValues(horizontal = 0.dp),
                ) {
                    Text(
                        stringResource(
                            R.string.did_you_know_open_source,
                            card.sourceName,
                        ),
                    )
                }
                Text(
                    text = stringResource(R.string.did_you_know_link_leaves_app),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SkinCard(modifier = Modifier.fillMaxWidth()) {
                SkinSectionTitle(title = stringResource(R.string.did_you_know_disclaimer_title))
                Text(
                    text = stringResource(R.string.did_you_know_disclaimer_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun KeywordTag(label: String) {
    val shape = RoundedCornerShape(12.dp)
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), shape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
private fun TopicPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
            )
            .border(
                BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                shape,
            )
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Tab,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DidYouKnowCardView(
    card: DidYouKnowCard,
    onClick: () -> Unit,
) {
    SkinCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Text(
            text = stringResource(card.topic.labelRes).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.tertiary,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = stringResource(card.titleRes),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(card.summaryRes),
            style = MaterialTheme.typography.bodyMedium,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            card.keywords.take(4).forEach { keyword ->
                KeywordTag(label = stringResource(keyword.labelRes))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.did_you_know_read_more),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
