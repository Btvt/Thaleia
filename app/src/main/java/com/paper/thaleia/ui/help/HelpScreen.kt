package com.paper.thaleia.ui.help

import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.ui.ThaleiaApp

private const val OPEN_SOURCE_URL = "https://github.com/Btvt/Thaleia"

@Composable
fun HelpRoute(onBack: () -> Unit) {
    HelpScreen(onBack = onBack)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.help_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text(stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            HelpSection(R.string.help_log_title, R.string.help_log_body)
            HelpSection(R.string.help_estimates_title, R.string.help_estimates_body)
            HelpSection(R.string.help_fix_title, R.string.help_fix_body)
            HelpSection(R.string.help_privacy_title, R.string.help_privacy_body)
            HelpSection(R.string.help_export_title, R.string.help_export_body)
            HelpSection(R.string.help_reminders_title, R.string.help_reminders_body)
            HelpSection(R.string.help_language_title, R.string.help_language_body)
            HelpSection(R.string.help_disclaimer_title, R.string.help_disclaimer_body)
            HelpSection(R.string.help_cycle_phases_title, R.string.help_cycle_phases_body)
            HelpSection(R.string.help_open_source_title, R.string.help_open_source_body)
            TextButton(
                onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(OPEN_SOURCE_URL)))
                },
            ) {
                Text(OPEN_SOURCE_URL)
            }
        }
    }
}

@Composable
private fun HelpSection(@StringRes titleRes: Int, @StringRes bodyRes: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(bodyRes),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
