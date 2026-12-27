package com.paper.thaleia.ui.help

import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinPageScaffold
import com.paper.thaleia.ui.core.SkinPrimaryButton
import com.paper.thaleia.ui.core.SkinSectionTitle
import com.paper.thaleia.ui.core.markedAnnotatedString
import com.paper.thaleia.ui.theme.LocalSkin
import java.text.Normalizer
import java.util.Locale

private const val OPEN_SOURCE_URL = "https://github.com/Btvt/Thaleia"

private val DIACRITICS = Regex("\\p{Mn}+")

private data class HelpItem(
    @param:StringRes val titleRes: Int,
    @param:StringRes val bodyRes: Int,
)

private data class HelpSectionData(
    @param:StringRes val titleRes: Int,
    @param:DrawableRes val iconRes: Int,
    val items: List<HelpItem>,
    val footer: (@Composable () -> Unit)? = null,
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
    val icons = LocalSkin.current.icons
    var query by rememberSaveable { mutableStateOf("") }
    val normalizedQuery = normalizeHelpText(query)
    val sections = listOf(
        HelpSectionData(
            titleRes = R.string.help_section_log_title,
            iconRes = icons.add,
            items = listOf(
                HelpItem(R.string.help_quick_update_title, R.string.help_quick_update_body),
                HelpItem(R.string.help_log_title, R.string.help_log_body),
                HelpItem(R.string.help_widget_title, R.string.help_widget_body),
                HelpItem(R.string.help_shortcuts_title, R.string.help_shortcuts_body),
            ),
        ),
        HelpSectionData(
            titleRes = R.string.help_section_calendar_title,
            iconRes = icons.calendar,
            items = listOf(
                HelpItem(R.string.help_calendar_title, R.string.help_calendar_body),
                HelpItem(R.string.help_estimates_title, R.string.help_estimates_body),
                HelpItem(R.string.help_phase_guide_title, R.string.help_phase_guide_body),
                HelpItem(R.string.help_durations_title, R.string.help_durations_body),
            ),
        ),
        HelpSectionData(
            titleRes = R.string.help_section_statistics_title,
            iconRes = icons.graph,
            items = listOf(
                HelpItem(R.string.help_statistics_title, R.string.help_statistics_body),
            ),
        ),
        HelpSectionData(
            titleRes = R.string.help_section_reminders_title,
            iconRes = icons.notifications,
            items = listOf(
                HelpItem(R.string.help_reminders_title, R.string.help_reminders_body),
                HelpItem(
                    R.string.help_reminders_options_title,
                    R.string.help_reminders_options_body,
                ),
            ),
        ),
        HelpSectionData(
            titleRes = R.string.help_section_pregnancy_title,
            iconRes = R.drawable.ic_baby,
            items = listOf(
                HelpItem(R.string.help_pregnancy_title, R.string.help_pregnancy_body),
                HelpItem(R.string.help_pregnancy_log_title, R.string.help_pregnancy_log_body),
                HelpItem(R.string.help_pregnancy_end_title, R.string.help_pregnancy_end_body),
                HelpItem(R.string.help_journal_title, R.string.help_journal_body),
                HelpItem(R.string.help_cycle_history_title, R.string.help_cycle_history_body),
                HelpItem(
                    R.string.help_reproductive_history_title,
                    R.string.help_reproductive_history_body,
                ),
            ),
        ),
        HelpSectionData(
            titleRes = R.string.help_section_profiles_title,
            iconRes = icons.settings,
            items = listOf(
                HelpItem(R.string.help_profile_setup_title, R.string.help_profile_setup_body),
                HelpItem(R.string.help_profile_switch_title, R.string.help_profile_switch_body),
                HelpItem(R.string.help_profile_manage_title, R.string.help_profile_manage_body),
                HelpItem(R.string.help_profile_import_title, R.string.help_profile_import_body),
            ),
        ),
        HelpSectionData(
            titleRes = R.string.help_section_partner_title,
            iconRes = R.drawable.ic_share,
            items = listOf(
                HelpItem(R.string.help_partner_title, R.string.help_partner_body),
            ),
        ),
        HelpSectionData(
            titleRes = R.string.help_section_privacy_title,
            iconRes = R.drawable.ic_lock,
            items = listOf(
                HelpItem(R.string.help_privacy_title, R.string.help_privacy_body),
                HelpItem(R.string.help_privacy_policy_title, R.string.help_privacy_policy_body),
            ),
        ),
        HelpSectionData(
            titleRes = R.string.help_section_data_title,
            iconRes = icons.save,
            items = listOf(
                HelpItem(R.string.help_auto_backup_title, R.string.help_auto_backup_body),
                HelpItem(R.string.help_export_title, R.string.help_export_body),
                HelpItem(R.string.help_delete_title, R.string.help_delete_body),
                HelpItem(R.string.help_updates_title, R.string.help_updates_body),
            ),
        ),
        HelpSectionData(
            titleRes = R.string.help_section_appearance_title,
            iconRes = icons.appearance,
            items = listOf(
                HelpItem(R.string.help_skin_title, R.string.help_skin_body),
                HelpItem(R.string.help_theme_title, R.string.help_theme_body),
                HelpItem(R.string.help_text_size_title, R.string.help_text_size_body),
                HelpItem(R.string.help_language_title, R.string.help_language_body),
                HelpItem(
                    R.string.help_cycle_day_numbers_title,
                    R.string.help_cycle_day_numbers_body,
                ),
                HelpItem(R.string.help_categories_title, R.string.help_categories_body),
            ),
        ),
        HelpSectionData(
            titleRes = R.string.help_section_faq_title,
            iconRes = icons.help,
            items = listOf(
                HelpItem(R.string.help_faq_data_title, R.string.help_faq_data_body),
                HelpItem(R.string.help_faq_offline_title, R.string.help_faq_offline_body),
                HelpItem(
                    R.string.help_faq_contraception_title,
                    R.string.help_faq_contraception_body,
                ),
                HelpItem(R.string.help_faq_estimate_title, R.string.help_faq_estimate_body),
                HelpItem(R.string.help_faq_backup_title, R.string.help_faq_backup_body),
                HelpItem(R.string.help_faq_lost_phone_title, R.string.help_faq_lost_phone_body),
            ),
        ),
        HelpSectionData(
            titleRes = R.string.help_section_about_title,
            iconRes = icons.info,
            items = listOf(
                HelpItem(R.string.help_open_source_title, R.string.help_open_source_body),
                HelpItem(R.string.help_terms_title, R.string.help_terms_body),
            ),
            footer = {
                TextButton(
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(OPEN_SOURCE_URL)))
                    },
                    contentPadding = PaddingValues(horizontal = 0.dp),
                ) {
                    Text(OPEN_SOURCE_URL)
                }
            },
        ),
    )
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
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.help_search_label)) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        val clearLabel = stringResource(R.string.help_search_clear)
                        IconButton(
                            onClick = { query = "" },
                            modifier = Modifier.semantics { contentDescription = clearLabel },
                        ) {
                            Text(
                                text = "×",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    null
                },
            )
            if (normalizedQuery.isEmpty()) {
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
            }
            var hasResults = false
            sections.forEach { section ->
                val titleMatches = normalizedQuery.isEmpty() ||
                    normalizeHelpText(stringResource(section.titleRes)).contains(normalizedQuery)
                val visibleItems = section.items.filter { item ->
                    titleMatches ||
                        normalizeHelpText(stringResource(item.titleRes)).contains(normalizedQuery) ||
                        normalizeHelpText(stringResource(item.bodyRes)).contains(normalizedQuery)
                }
                if (visibleItems.isNotEmpty()) {
                    hasResults = true
                    HelpSection(
                        titleRes = section.titleRes,
                        iconRes = section.iconRes,
                        items = visibleItems,
                        footer = section.footer,
                    )
                }
            }
            if (normalizedQuery.isNotEmpty() && !hasResults) {
                Text(
                    text = stringResource(R.string.help_search_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (normalizedQuery.isEmpty()) {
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
}

private fun normalizeHelpText(text: String): String {
    val stripped = Normalizer.normalize(text, Normalizer.Form.NFD).replace(DIACRITICS, "")
    return stripped.lowercase(Locale.ROOT).trim()
}

@Composable
private fun HelpSection(
    @StringRes titleRes: Int,
    @DrawableRes iconRes: Int,
    items: List<HelpItem>,
    footer: (@Composable () -> Unit)? = null,
) {
    SkinCard(modifier = Modifier.fillMaxWidth()) {
        SkinSectionTitle(
            title = stringResource(titleRes),
            titleBadge = {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(18.dp),
                )
            },
        )
        items.forEach { item ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(item.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = helpBodyText(item.bodyRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        footer?.invoke()
    }
}

/** Formats `**text**` markers as bold accent text, for button and screen names. */
@Composable
private fun helpBodyText(@StringRes bodyRes: Int): AnnotatedString {
    val text = stringResource(bodyRes)
    val accent = MaterialTheme.colorScheme.primary
    return remember(text, accent) { markedAnnotatedString(text, accent) }
}
