package com.paper.thaleia.ui.partnershare

import android.graphics.Bitmap
import android.graphics.Color
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.paper.thaleia.R
import com.paper.thaleia.domain.PartnerShareCategory
import com.paper.thaleia.domain.PartnerSharePayload
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinOutlinedButton
import com.paper.thaleia.ui.core.SkinPageScaffold
import com.paper.thaleia.ui.core.SkinPrimaryButton
import com.paper.thaleia.ui.core.SkinSectionTitle
import com.paper.thaleia.ui.formatForDisplay
import com.paper.thaleia.ui.profile.ProfileDraft
import com.paper.thaleia.ui.profile.ProfileSetupDialog
import com.paper.thaleia.domain.randomAvatarSeed

@Composable
fun PartnerSharingRoute(
    viewModel: PartnerSharingViewModel,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    val scanPrompt = stringResource(R.string.partner_scan_prompt)
    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        result.contents?.let(viewModel::onQrScanned)
    }
    PartnerSharingScreen(
        uiState = uiState,
        onBack = onBack,
        onCategoryChanged = viewModel::setSelected,
        onGenerateQr = viewModel::generateQr,
        onDismissQr = viewModel::dismissQr,
        onScan = {
            scanLauncher.launch(
                ScanOptions()
                    .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                    .setPrompt(scanPrompt)
                    .setBeepEnabled(false)
                    .setOrientationLocked(true),
            )
        },
        onImport = viewModel::importIncoming,
        onDismissImport = viewModel::dismissIncoming,
        onImportIntoNewProfile = viewModel::startImportIntoNewProfile,
        onDismissNewProfilePrompt = viewModel::dismissNewProfilePrompt,
        onConfirmImportIntoNewProfile = viewModel::confirmImportIntoNewProfile,
    )
}

@Composable
private fun PartnerSharingScreen(
    uiState: PartnerSharingUiState,
    onBack: () -> Unit,
    onCategoryChanged: (PartnerShareCategory, Boolean) -> Unit,
    onGenerateQr: () -> Unit,
    onDismissQr: () -> Unit,
    onScan: () -> Unit,
    onImport: () -> Unit,
    onDismissImport: () -> Unit,
    onImportIntoNewProfile: () -> Unit = {},
    onDismissNewProfilePrompt: () -> Unit = {},
    onConfirmImportIntoNewProfile: (ProfileDraft) -> Unit = {},
) {
    SkinPageScaffold(
        title = stringResource(R.string.partner_title),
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
                text = stringResource(R.string.partner_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SkinCard(modifier = Modifier.fillMaxWidth()) {
                SkinSectionTitle(title = stringResource(R.string.partner_share_section))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    PartnerShareCategory.entries.forEach { category ->
                        val selected = category in uiState.selectedCategories
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .toggleable(
                                    value = selected,
                                    role = Role.Checkbox,
                                    onValueChange = { onCategoryChanged(category, it) },
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = selected, onCheckedChange = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(category.labelRes()),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = stringResource(category.limitRes()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.partner_limits_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
                SkinPrimaryButton(
                    onClick = onGenerateQr,
                    enabled = !uiState.isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                ) {
                    Text(stringResource(R.string.partner_generate_action))
                }
                SkinOutlinedButton(
                    onClick = onScan,
                    enabled = !uiState.isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                ) {
                    Text(stringResource(R.string.partner_scan_action))
                }
            }

            uiState.qrContent?.let { content ->
                SkinCard(modifier = Modifier.fillMaxWidth()) {
                    SkinSectionTitle(title = stringResource(R.string.partner_qr_title))
                    QrImage(
                        content = content,
                        contentDescription = stringResource(R.string.partner_qr_description),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f),
                    )
                    Text(
                        text = stringResource(R.string.partner_qr_help),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    TextButton(onClick = onDismissQr, modifier = Modifier.padding(top = 4.dp)) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            }

            uiState.partnerExpectedPeriod?.let { date ->
                SkinCard(modifier = Modifier.fillMaxWidth()) {
                    SkinSectionTitle(title = stringResource(R.string.partner_received_title))
                    Text(
                        text = stringResource(
                            R.string.partner_received_expected,
                            date.formatForDisplay(),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            if (uiState.imported) {
                Text(
                    text = stringResource(R.string.partner_imported),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            uiState.error?.let { error ->
                Text(
                    text = stringResource(error.messageRes()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }

    uiState.incoming?.let { incoming ->
        AlertDialog(
            onDismissRequest = onDismissImport,
            title = { Text(stringResource(R.string.partner_import_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.partner_import_shared))
                    incoming.categories.sortedBy { it.ordinal }.forEach { category ->
                        Text("• " + stringResource(category.labelRes()))
                    }
                    if (incoming.categories.contains(PartnerShareCategory.EXPECTED_PERIOD) &&
                        incoming.expectedPeriod != null
                    ) {
                        Text(
                            stringResource(
                                R.string.partner_received_expected,
                                incoming.expectedPeriod.formatForDisplay(),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (incoming.categories.contains(PartnerShareCategory.DUE_DATE) &&
                        incoming.dueDate != null
                    ) {
                        Text(
                            stringResource(
                                R.string.partner_preview_due_date,
                                incoming.dueDate.formatForDisplay(),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(onClick = onImport, enabled = !uiState.isBusy) {
                        Text(stringResource(R.string.partner_import_current_profile))
                    }
                    TextButton(onClick = onImportIntoNewProfile, enabled = !uiState.isBusy) {
                        Text(stringResource(R.string.settings_import_into_new_profile))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissImport, enabled = !uiState.isBusy) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (uiState.showNewProfilePrompt) {
        val newProfileSeed = remember(uiState.showNewProfilePrompt) { randomAvatarSeed() }
        ProfileSetupDialog(
            title = stringResource(R.string.profile_create_title),
            confirmLabel = stringResource(R.string.settings_import_into_new_profile_confirm),
            initialName = stringResource(R.string.profile_default_name),
            initialSeed = newProfileSeed,
            initialPhoto = null,
            onDismiss = onDismissNewProfilePrompt,
            onConfirm = onConfirmImportIntoNewProfile,
        )
    }
}

@Composable
private fun QrImage(
    content: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(content) { createQrBitmap(content) }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = modifier,
        )
    }
}

private fun createQrBitmap(content: String, size: Int = 800): Bitmap? =
    try {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.L,
            EncodeHintType.CHARACTER_SET to "UTF-8",
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                pixels[y * size + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
            }
        }
        Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    } catch (_: Exception) {
        null
    }

private fun PartnerShareCategory.labelRes(): Int = when (this) {
    PartnerShareCategory.EXPECTED_PERIOD -> R.string.partner_category_expected_period
    PartnerShareCategory.PERIOD_DATES -> R.string.partner_category_period_dates
    PartnerShareCategory.CYCLE_PHASE -> R.string.partner_category_cycle_phase
    PartnerShareCategory.SYMPTOMS -> R.string.partner_category_symptoms
    PartnerShareCategory.PREGNANCY_STATUS -> R.string.partner_category_pregnancy_status
    PartnerShareCategory.DUE_DATE -> R.string.partner_category_due_date
    PartnerShareCategory.APPOINTMENTS -> R.string.partner_category_appointments
    PartnerShareCategory.CUSTOM_NOTES -> R.string.partner_category_custom_notes
}

private fun PartnerShareCategory.limitRes(): Int = when (this) {
    PartnerShareCategory.EXPECTED_PERIOD -> R.string.partner_limit_expected_period
    PartnerShareCategory.PERIOD_DATES -> R.string.partner_limit_period_dates
    PartnerShareCategory.CYCLE_PHASE -> R.string.partner_limit_cycle_phase
    PartnerShareCategory.SYMPTOMS -> R.string.partner_limit_symptoms
    PartnerShareCategory.PREGNANCY_STATUS -> R.string.partner_limit_pregnancy_status
    PartnerShareCategory.DUE_DATE -> R.string.partner_limit_due_date
    PartnerShareCategory.APPOINTMENTS -> R.string.partner_limit_appointments
    PartnerShareCategory.CUSTOM_NOTES -> R.string.partner_limit_custom_notes
}

private fun PartnerSharingError.messageRes(): Int = when (this) {
    PartnerSharingError.SELECT_ONE -> R.string.partner_select_one
    PartnerSharingError.TOO_LARGE -> R.string.partner_too_large
    PartnerSharingError.INVALID_QR -> R.string.partner_invalid_qr
    PartnerSharingError.GENERATE_FAILED -> R.string.partner_generate_failed
    PartnerSharingError.IMPORT_FAILED -> R.string.partner_import_failed
}
