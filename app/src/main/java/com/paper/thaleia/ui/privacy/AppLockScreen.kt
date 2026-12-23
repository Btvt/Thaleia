package com.paper.thaleia.ui.privacy

import android.content.Context
import android.content.ContextWrapper
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.paper.thaleia.R
import com.paper.thaleia.domain.MAX_PIN_LENGTH
import com.paper.thaleia.domain.PrivacySettings
import com.paper.thaleia.domain.verifyPin
import com.paper.thaleia.ui.core.SkinOutlinedButton
import com.paper.thaleia.ui.core.SkinPrimaryButton

fun isBiometricAvailable(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
    val pm = context.packageManager
    return pm.hasSystemFeature(android.content.pm.PackageManager.FEATURE_FINGERPRINT) ||
        pm.hasSystemFeature(android.content.pm.PackageManager.FEATURE_FACE) ||
        pm.hasSystemFeature(android.content.pm.PackageManager.FEATURE_IRIS)
}

private fun Context.findActivity(): android.app.Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is android.app.Activity) return current
        current = current.baseContext
    }
    return null
}

@Composable
fun AppLockScreen(
    privacy: PrivacySettings,
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val biometricTitle = stringResource(R.string.lock_biometric_title)
    val biometricNegative = stringResource(R.string.lock_biometric_negative)
    val biometricFailedText = stringResource(R.string.lock_biometric_failed)
    val canUseBiometric = privacy.biometricEnabled &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
        activity != null

    fun startBiometric() {
        if (!canUseBiometric) return
        val host = activity ?: return
        val prompt = BiometricPrompt.Builder(host)
            .setTitle(biometricTitle)
            .setNegativeButton(biometricNegative, ContextCompat.getMainExecutor(context)) { _, _ -> }
            .build()
        val signal = CancellationSignal()
        prompt.authenticate(
            signal,
            ContextCompat.getMainExecutor(context),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    onUnlocked()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    // Ignore user cancel, system cancel, and the negative button.
                    if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED &&
                        errorCode != 13
                    ) {
                        error = biometricFailedText
                    }
                }
            },
        )
    }

    LaunchedEffect(canUseBiometric) {
        if (canUseBiometric) startBiometric()
    }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.lock_title),
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.lock_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (privacy.hasPin) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { value ->
                        pin = value.filter { it.isDigit() }.take(MAX_PIN_LENGTH)
                        error = null
                    },
                    label = { Text(stringResource(R.string.privacy_pin_label)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                SkinPrimaryButton(
                    onClick = {
                        val hash = privacy.pinHash
                        if (hash != null && verifyPin(pin, hash)) {
                            pin = ""
                            onUnlocked()
                        } else {
                            error = context.getString(R.string.lock_pin_wrong)
                        }
                    },
                    enabled = pin.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.lock_pin_action))
                }
            }
            if (canUseBiometric) {
                if (!privacy.hasPin && error != null) {
                    Text(
                        text = error.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                SkinOutlinedButton(
                    onClick = { startBiometric() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.lock_biometric_action))
                }
            }
        }
    }
}
