package com.paper.thaleia.ui

import androidx.annotation.StringRes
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.ui.core.MarkedBodyText
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinPageScaffold

private data class PatchNotesVersion(
    val version: String,
    @param:StringRes val bodyRes: Int,
)

private val patchNotesVersions = listOf(
    PatchNotesVersion("0.5.1", R.string.patch_notes_body_051),
    PatchNotesVersion("0.5.0", R.string.patch_notes_body_050),
    PatchNotesVersion("0.4.0", R.string.patch_notes_body_040),
    PatchNotesVersion("0.3.0", R.string.whats_new_body_030),
    PatchNotesVersion("0.2.1", R.string.patch_notes_body_021),
    PatchNotesVersion("0.2.0", R.string.patch_notes_body_020),
    PatchNotesVersion("0.1.0", R.string.patch_notes_body_010),
    PatchNotesVersion("0.0.1", R.string.patch_notes_body_001),
)

@Composable
fun PatchNotesRoute(onBack: () -> Unit) {
    PatchNotesScreen(onBack = onBack)
}

@Composable
fun PatchNotesScreen(onBack: () -> Unit) {
    SkinPageScaffold(
        title = stringResource(R.string.patch_notes_title),
        kicker = stringResource(R.string.app_name),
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
            patchNotesVersions.forEach { notes ->
                SkinCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "v${notes.version}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() },
                    )
                    MarkedBodyText(
                        text = stringResource(notes.bodyRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
