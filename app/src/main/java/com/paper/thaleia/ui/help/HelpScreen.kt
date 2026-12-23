package com.paper.thaleia.ui.help

import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.ui.SectionHeader
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinPageScaffold
import com.paper.thaleia.ui.core.SkinPrimaryButton
import com.paper.thaleia.ui.core.SkinSectionTitle

private const val OPEN_SOURCE_URL = "https://github.com/Btvt/Thaleia"

private data class HelpItem(
    @param:StringRes val titleRes: Int,
    @param:StringRes val bodyRes: Int,
)

@Composable
fun HelpRoute(
    onBack: () -> Unit,
    onOpenDidYouKnow: () -> Unit = {},
) {
    HelpScreen(onBack = onBack, onOpenDidYouKnow = onOpenDidYouKnow)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen(
    onBack: () -> Unit,
    onOpenDidYouKnow: () -> Unit = {},
) {
    val context = LocalContext.current
    SkinPageScaffold(
        title = stringResource(R.string.help_title),
        kicker = stringResource(R.string.app_name),
        onBack = onBack,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            SkinCard(modifier = Modifier.fillMaxWidth()) {
                SkinSectionTitle(title = stringResource(R.string.did_you_know_title))
                Text(
                    text = stringResource(R.string.did_you_know_intro),
                    style = MaterialTheme.typography.bodyMedium,
                )
                SkinPrimaryButton(
                    onClick = onOpenDidYouKnow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.did_you_know_open))
                }
            }
            HelpSection(
                titleRes = R.string.help_section_log_title,
                items = listOf(
                    HelpItem(R.string.help_quick_update_title, R.string.help_quick_update_body),
                    HelpItem(R.string.help_log_title, R.string.help_log_body),
                    HelpItem(R.string.help_widget_title, R.string.help_widget_body),
                    HelpItem(R.string.help_shortcuts_title, R.string.help_shortcuts_body),
                ),
            )
            HelpSection(
                titleRes = R.string.help_section_calendar_title,
                items = listOf(
                    HelpItem(R.string.help_calendar_title, R.string.help_calendar_body),
                    HelpItem(R.string.help_estimates_title, R.string.help_estimates_body),
                    HelpItem(R.string.help_phase_guide_title, R.string.help_phase_guide_body),
                    HelpItem(R.string.help_durations_title, R.string.help_durations_body),
                ),
            )
            HelpSection(
                titleRes = R.string.help_section_statistics_title,
                items = listOf(
                    HelpItem(R.string.help_statistics_title, R.string.help_statistics_body),
                ),
            )
            HelpSection(
                titleRes = R.string.help_section_reminders_title,
                items = listOf(
                    HelpItem(R.string.help_reminders_title, R.string.help_reminders_body),
                    HelpItem(
                        R.string.help_reminders_options_title,
                        R.string.help_reminders_options_body,
                    ),
                ),
            )
            HelpSection(
                titleRes = R.string.help_section_data_title,
                items = listOf(
                    HelpItem(R.string.help_export_title, R.string.help_export_body),
                    HelpItem(R.string.help_delete_title, R.string.help_delete_body),
                    HelpItem(R.string.help_updates_title, R.string.help_updates_body),
                ),
            )
            HelpSection(
                titleRes = R.string.help_section_appearance_title,
                items = listOf(
                    HelpItem(R.string.help_skin_title, R.string.help_skin_body),
                    HelpItem(R.string.help_language_title, R.string.help_language_body),
                    HelpItem(
                        R.string.help_cycle_day_numbers_title,
                        R.string.help_cycle_day_numbers_body,
                    ),
                ),
            )
            HelpSection(
                titleRes = R.string.help_section_about_title,
                items = listOf(
                    HelpItem(R.string.help_open_source_title, R.string.help_open_source_body),
                ),
                footer = {
                    TextButton(
                        onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(OPEN_SOURCE_URL)))
                        },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp),
                    ) {
                        Text(OPEN_SOURCE_URL)
                    }
                },
            )
            Text(
                text = stringResource(R.string.help_disclaimer_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.help_private_joke),
                style = MaterialTheme.typography.labelSmall,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HelpSection(
    @StringRes titleRes: Int,
    items: List<HelpItem>,
    footer: (@Composable () -> Unit)? = null,
) {
    SkinCard(modifier = Modifier.fillMaxWidth()) {
        SkinSectionTitle(title = stringResource(titleRes))
        items.forEach { item ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(item.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(item.bodyRes),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        footer?.invoke()
    }
}
