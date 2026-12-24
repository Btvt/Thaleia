package com.paper.thaleia.ui.didyouknow

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.dictionaryTerms
import com.paper.thaleia.domain.normalizeDidYouKnowSearch
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinPageScaffold

@Composable
fun DictionaryScreen(onBack: () -> Unit) {
    var expandedId by rememberSaveable { mutableStateOf<String?>(null) }
    val terms = dictionaryTerms
        .map { it to stringResource(it.termRes) }
        .sortedBy { normalizeDidYouKnowSearch(it.second) }

    SkinPageScaffold(
        title = stringResource(R.string.dictionary_title),
        kicker = stringResource(R.string.did_you_know_title),
        onBack = onBack,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.dictionary_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            terms.forEach { (term, label) ->
                val expanded = expandedId == term.id
                SkinCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { expandedId = if (expanded) null else term.id },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        val toggleLabel = stringResource(
                            if (expanded) R.string.dictionary_hide else R.string.dictionary_show,
                        )
                        Text(
                            text = if (expanded) "−" else "+",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.semantics { contentDescription = toggleLabel },
                        )
                    }
                    if (expanded) {
                        Text(
                            text = stringResource(term.descriptionRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
