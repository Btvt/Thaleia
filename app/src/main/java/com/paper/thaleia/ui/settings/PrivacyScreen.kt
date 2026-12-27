package com.paper.thaleia.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.paper.thaleia.R
import com.paper.thaleia.domain.AutoLockTimeout
import com.paper.thaleia.domain.MAX_PIN_LENGTH
import com.paper.thaleia.domain.MIN_PIN_LENGTH
import com.paper.thaleia.domain.isValidPin
import com.paper.thaleia.ui.core.SkinCard
import com.paper.thaleia.ui.core.SkinOutlinedButton
import com.paper.thaleia.ui.core.SkinPageScaffold
import com.paper.thaleia.ui.core.SkinPrimaryButton
import com.paper.thaleia.ui.core.SkinSectionTitle
import com.paper.thaleia.ui.privacy.isBiometricAvailable

@Composable
fun PrivacyRoute(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenNotifications: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) { viewModel.refresh() }
    val context = LocalContext.current
    val biometricAvailable = remember(context) { isBiometricAvailable(context) }
    PrivacyScreen(
        uiState = uiState,
        biometricAvailable = biometricAvailable,
        onBack = onBack,
        onAppLockEnabledChanged = viewModel::setAppLockEnabled,
        onBiometricEnabledChanged = viewModel::setBiometricEnabled,
        onAutoLockChanged = viewModel::setAutoLockTimeout,
        onSetPin = viewModel::setPin,
        onClearPin = viewModel::clearPin,
        onHideNotificationContentChanged = viewModel::setHideNotificationContent,
        onDisableScreenshotsChanged = viewModel::setDisableScreenshots,
        onOpenNotifications = onOpenNotifications,
    )
}

@Composable
private fun PrivacyScreen(
    uiState: SettingsUiState,
    biometricAvailable: Boolean,
    onBack: () -> Unit,
    onAppLockEnabledChanged: (Boolean) -> Unit,
    onBiometricEnabledChanged: (Boolean) -> Unit,
    onAutoLockChanged: (AutoLockTimeout) -> Unit,
    onSetPin: (String) -> Boolean,
    onClearPin: () -> Unit,
    onHideNotificationContentChanged: (Boolean) -> Unit,
    onDisableScreenshotsChanged: (Boolean) -> Unit,
    onOpenNotifications: () -> Unit,
) {
    val privacy = uiState.privacy
    var showPinDialog by remember { mutableStateOf(false) }
    var enableLockAfterPin by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var pinConfirm by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    val invalidPinText = stringResource(R.string.privacy_pin_invalid)
    val mismatchText = stringResource(R.string.privacy_pin_mismatch)

    SkinPageScaffold(
        title = stringResource(R.string.settings_privacy_title),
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
                text = stringResource(R.string.privacy_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.privacy_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SkinCard(modifier = Modifier.fillMaxWidth()) {
                SkinSectionTitle(title = stringResource(R.string.privacy_lock_section_title))
                SwitchRow(
                    title = stringResource(R.string.privacy_app_lock_title),
                    help = stringResource(R.string.privacy_app_lock_help),
                    checked = privacy.appLockEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && !privacy.canLock) {
                            pin = ""
                            pinConfirm = ""
                            pinError = null
                            enableLockAfterPin = true
                            showPinDialog = true
                        } else {
                            onAppLockEnabledChanged(enabled)
                        }
                    },
                )
                SwitchRow(
                    title = stringResource(R.string.privacy_biometric_title),
                    help = if (biometricAvailable) {
                        stringResource(R.string.privacy_biometric_help)
                    } else {
                        stringResource(R.string.privacy_biometric_unavailable)
                    },
                    checked = privacy.biometricEnabled && biometricAvailable,
                    enabled = biometricAvailable,
                    onCheckedChange = { enabled -> onBiometricEnabledChanged(enabled) },
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.privacy_pin_title),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = stringResource(
                                if (privacy.hasPin) R.string.privacy_pin_active else R.string.privacy_pin_none,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (privacy.hasPin) {
                        TextButton(onClick = onClearPin) {
                            Text(stringResource(R.string.privacy_pin_clear))
                        }
                    }
                    SkinOutlinedButton(
                        onClick = {
                            pin = ""
                            pinConfirm = ""
                            pinError = null
                            enableLockAfterPin = false
                            showPinDialog = true
                        },
                    ) {
                        Text(
                            stringResource(
                                if (privacy.hasPin) R.string.privacy_pin_change else R.string.privacy_pin_set,
                            ),
                        )
                    }
                }
                AutoLockDropdown(
                    selected = privacy.autoLockTimeout,
                    onSelected = onAutoLockChanged,
                )
            }

            SkinCard(modifier = Modifier.fillMaxWidth()) {
                SkinSectionTitle(title = stringResource(R.string.privacy_screen_section_title))
                SwitchRow(
                    title = stringResource(R.string.privacy_hide_notifications_title),
                    help = stringResource(R.string.privacy_hide_notifications_help),
                    checked = !uiState.showReminderDetailsOnLockScreen,
                    onCheckedChange = onHideNotificationContentChanged,
                )
                SwitchRow(
                    title = stringResource(R.string.privacy_disable_screenshots_title),
                    help = stringResource(R.string.privacy_disable_screenshots_help),
                    checked = privacy.disableScreenshots,
                    onCheckedChange = onDisableScreenshotsChanged,
                )
            }

            SkinCard(modifier = Modifier.fillMaxWidth()) {
                SkinSectionTitle(title = stringResource(R.string.privacy_other_settings_title))
                SkinOutlinedButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.privacy_notifications_open))
                }
            }
        }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = {
                showPinDialog = false
                enableLockAfterPin = false
            },
            title = { Text(stringResource(R.string.privacy_pin_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = {
                            pin = it.filter(Char::isDigit).take(MAX_PIN_LENGTH)
                            pinError = null
                        },
                        label = { Text(stringResource(R.string.privacy_pin_label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        isError = pinError != null,
                    )
                    OutlinedTextField(
                        value = pinConfirm,
                        onValueChange = {
                            pinConfirm = it.filter(Char::isDigit).take(MAX_PIN_LENGTH)
                            pinError = null
                        },
                        label = { Text(stringResource(R.string.privacy_pin_confirm_label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        isError = pinError != null,
                    )
                    if (pinError != null) {
                        Text(
                            text = pinError.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when {
                            !isValidPin(pin) -> pinError = invalidPinText
                            pin != pinConfirm -> pinError = mismatchText
                            else -> {
                                val saved = onSetPin(pin)
                                if (saved) {
                                    showPinDialog = false
                                    if (enableLockAfterPin) {
                                        onAppLockEnabledChanged(true)
                                        enableLockAfterPin = false
                                    }
                                } else {
                                    pinError = invalidPinText
                                }
                            }
                        }
                    },
                    enabled = pin.length >= MIN_PIN_LENGTH && pinConfirm.isNotEmpty(),
                ) {
                    Text(stringResource(R.string.day_edit_save))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPinDialog = false
                        enableLockAfterPin = false
                    },
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun SwitchRow(
    title: String,
    help: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Text(
                text = help,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

@Composable
private fun AutoLockDropdown(
    selected: AutoLockTimeout,
    onSelected: (AutoLockTimeout) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.privacy_auto_lock_title),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Box {
            SkinOutlinedButton(onClick = { expanded = true }) {
                Text(stringResource(selected.labelRes()))
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                AutoLockTimeout.entries.forEach { timeout ->
                    DropdownMenuItem(
                        text = { Text(stringResource(timeout.labelRes())) },
                        onClick = {
                            expanded = false
                            onSelected(timeout)
                        },
                    )
                }
            }
        }
    }
}

private fun AutoLockTimeout.labelRes(): Int = when (this) {
    AutoLockTimeout.IMMEDIATELY -> R.string.privacy_auto_lock_immediately
    AutoLockTimeout.ONE_MINUTE -> R.string.privacy_auto_lock_1m
    AutoLockTimeout.FIVE_MINUTES -> R.string.privacy_auto_lock_5m
    AutoLockTimeout.FIFTEEN_MINUTES -> R.string.privacy_auto_lock_15m
}
