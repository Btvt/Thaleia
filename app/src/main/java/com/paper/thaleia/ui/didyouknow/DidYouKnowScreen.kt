package com.paper.thaleia.ui.didyouknow

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import com.paper.thaleia.domain.DidYouKnowCard
import com.paper.thaleia.domain.DidYouKnowKeyword
import com.paper.thaleia.domain.DidYouKnowTopic
import com.paper.thaleia.domain.didYouKnowCards
import com.paper.thaleia.domain.didYouKnowDiagramsFor
import com.paper.thaleia.domain.didYouKnowMainImagePath
import com.paper.thaleia.domain.matchesDidYouKnowQuery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.paper.thaleia.ui.core.SkinActionButton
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
    var selectedKeywordCsv by rememberSaveable { mutableStateOf("") }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCardId by rememberSaveable { mutableStateOf<String?>(null) }
    var showDictionary by rememberSaveable { mutableStateOf(false) }
    val selectedCard = didYouKnowCards.firstOrNull { it.id == selectedCardId }
    val selectedKeywords = DidYouKnowKeyword.entries
        .filter { keyword -> selectedKeywordCsv.split(',').contains(keyword.name) }
        .toSet()

    fun updateSelectedKeywords(keywords: Set<DidYouKnowKeyword>) {
        selectedKeywordCsv = keywords.joinToString(",") { it.name }
    }

    BackHandler(enabled = showDictionary || selectedCard != null) {
        when {
            showDictionary -> showDictionary = false
            selectedCard != null -> selectedCardId = null
        }
    }

    if (showDictionary) {
        DictionaryScreen(onBack = { showDictionary = false })
        return
    }

    if (selectedCard != null) {
        DidYouKnowDetailScreen(
            card = selectedCard,
            selectedKeywords = selectedKeywords,
            onBack = { selectedCardId = null },
            onOpenDictionary = { showDictionary = true },
            onTagClick = { keyword ->
                updateSelectedKeywords(selectedKeywords + keyword)
                selectedCardId = null
            },
        )
        return
    }

    val context = LocalContext.current
    val selectedTopic = DidYouKnowTopic.entries.firstOrNull { it.name == selectedTopicKey }
    val keywordLabels = DidYouKnowKeyword.entries.associateWith { stringResource(it.labelRes) }
    val searchableTexts = buildMap {
        didYouKnowCards.forEach { card ->
            put(
                card.id,
                listOf(
                    stringResource(card.titleRes),
                    stringResource(card.summaryRes),
                    stringResource(card.topic.labelRes),
                ) + card.keywords.map { keywordLabels.getValue(it) },
            )
        }
    }
    val visibleCards = didYouKnowCards.filter { card ->
        val texts = searchableTexts[card.id].orEmpty()
        (selectedTopic == null || card.topic == selectedTopic) &&
            selectedKeywords.all { keyword -> keyword in card.keywords } &&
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
        titleActions = {
            SkinActionButton(
                onClick = { showDictionary = true },
                contentDescription = stringResource(R.string.did_you_know_dictionary),
                iconRes = R.drawable.ic_dictionary,
            )
        },
        onBack = onBack,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.did_you_know_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            CompactSearchField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                clearLabel = stringResource(R.string.did_you_know_search_clear),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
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

            if (selectedKeywords.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.did_you_know_tags_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                    selectedKeywords.sortedBy { it.name }.forEach { keyword ->
                        KeywordTag(
                            label = keywordLabels.getValue(keyword),
                            selected = true,
                            onClick = { updateSelectedKeywords(selectedKeywords - keyword) },
                        )
                    }
                    Text(
                        text = stringResource(R.string.did_you_know_clear_tags),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button) { updateSelectedKeywords(emptySet()) }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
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
                    selectedKeywords = selectedKeywords,
                    onClick = { selectedCardId = card.id },
                    onTagClick = { keyword -> updateSelectedKeywords(selectedKeywords + keyword) },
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
    selectedKeywords: Set<DidYouKnowKeyword>,
    onBack: () -> Unit,
    onOpenDictionary: () -> Unit,
    onTagClick: (DidYouKnowKeyword) -> Unit,
) {
    val context = LocalContext.current
    val paragraphs = stringResource(card.detailRes)
        .split(Regex("\\n\\s*\\n"))
        .filter { it.isNotBlank() }
    val sourceDate = card.sourceDate?.formatForDisplay()
    SkinPageScaffold(
        title = stringResource(R.string.did_you_know_article_title),
        kicker = stringResource(card.topic.labelRes),
        titleActions = {
            SkinActionButton(
                onClick = onOpenDictionary,
                contentDescription = stringResource(R.string.did_you_know_dictionary),
                iconRes = R.drawable.ic_dictionary,
            )
        },
        onBack = onBack,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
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
            val title = stringResource(card.titleRes)
            val imageDescription = stringResource(R.string.did_you_know_illustration, title)
            ArticleIllustration(
                assetPath = didYouKnowMainImagePath(card.id),
                contentDescription = imageDescription,
            )
            val diagrams = didYouKnowDiagramsFor(card.id)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                paragraphs.forEachIndexed { index, paragraph ->
                    Text(
                        text = paragraph,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    diagrams
                        .filter { it.afterParagraphIndex == index }
                        .forEach { diagram ->
                            ArticleIllustration(
                                assetPath = diagram.assetPath,
                                contentDescription = imageDescription,
                                modifier = Modifier.padding(vertical = 2.dp),
                            )
                        }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                card.keywords.forEach { keyword ->
                    KeywordTag(
                        label = stringResource(keyword.labelRes),
                        selected = keyword in selectedKeywords,
                        onClick = { onTagClick(keyword) },
                    )
                }
            }

            SkinCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    // The source name is a link inside the sentence, like the Baby page sources.
                    val linkColor = MaterialTheme.colorScheme.primary
                    val sourceWithToken = if (sourceDate != null) {
                        stringResource(R.string.did_you_know_source, SOURCE_LINK_TOKEN, sourceDate)
                    } else {
                        stringResource(R.string.did_you_know_source_no_date, SOURCE_LINK_TOKEN)
                    }
                    val tokenIndex = sourceWithToken.indexOf(SOURCE_LINK_TOKEN)
                    val sourceText = buildAnnotatedString {
                        if (tokenIndex < 0) {
                            append(sourceWithToken)
                        } else {
                            append(sourceWithToken.substring(0, tokenIndex))
                            val url = card.sourceUrl
                            if (url.startsWith("https://") || url.startsWith("http://")) {
                                withLink(
                                    LinkAnnotation.Url(
                                        url = url,
                                        styles = TextLinkStyles(
                                            SpanStyle(
                                                color = linkColor,
                                                fontWeight = FontWeight.SemiBold,
                                                textDecoration = TextDecoration.Underline,
                                            ),
                                        ),
                                        linkInteractionListener = { openUrl(context, url) },
                                    ),
                                ) {
                                    append(card.sourceName)
                                }
                            } else {
                                append(card.sourceName)
                            }
                            append(sourceWithToken.substring(tokenIndex + SOURCE_LINK_TOKEN.length))
                        }
                    }
                    Text(
                        text = sourceText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.did_you_know_link_leaves_app),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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

private const val SOURCE_LINK_TOKEN = "\u0001"

/** Small in-memory cache so reopening or scrolling back to an article does not decode again. */
private object ArticleImageCache {
    private val cache = LruCache<String, ImageBitmap>(6)

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun put(key: String, value: ImageBitmap) {
        cache.put(key, value)
    }
}

/** Local image loaded from assets/articles/, kept in a small memory cache. */
@Composable
private fun ArticleIllustration(
    assetPath: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = ArticleImageCache.get(assetPath), assetPath) {
        if (value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            ArticleImageCache.get(assetPath) ?: runCatching {
                context.assets.open(assetPath).use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()?.also { decoded -> ArticleImageCache.put(assetPath, decoded) }
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        bitmap?.let { image ->
            Image(
                bitmap = image,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun CompactSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    clearLabel: String,
) {
    val shape = RoundedCornerShape(12.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(16.dp),
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = stringResource(R.string.did_you_know_search_placeholder),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    innerTextField()
                }
                if (value.isNotBlank()) {
                    Text(
                        text = clearLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button) { onValueChange("") }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
            }
        },
    )
}

@Composable
private fun KeywordTag(
    label: String,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(10.dp)
    val base = Modifier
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
        .semantics { this.selected = selected }
    val clickModifier = if (onClick != null) {
        base.clickable(role = Role.Button, onClick = onClick)
    } else {
        base
    }
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = clickModifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun TopicPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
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
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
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
    selectedKeywords: Set<DidYouKnowKeyword>,
    onClick: () -> Unit,
    onTagClick: (DidYouKnowKeyword) -> Unit,
) {
    val displayedKeywords = card.keywords.toList()
        .sortedBy { keyword -> if (keyword in selectedKeywords) 0 else 1 }
        .take(4)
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
            displayedKeywords.forEach { keyword ->
                KeywordTag(
                    label = stringResource(keyword.labelRes),
                    selected = keyword in selectedKeywords,
                    onClick = { onTagClick(keyword) },
                )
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
