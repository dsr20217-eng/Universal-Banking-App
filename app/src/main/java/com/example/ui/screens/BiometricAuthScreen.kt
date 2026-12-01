package com.example.ui.screens

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.data.local.AutoSavedSettings
import com.example.data.local.WalletVault
import com.example.ui.components.KeyValueRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoreLensTheme
import com.example.utils.BiometricCapability
import com.example.utils.BiometricHelper

private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

@Composable
fun BiometricAuthScreen(
    settings: AutoSavedSettings,
    onAuthenticated: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val ext = CoreLensTheme.extendedColors

    var capability by remember { mutableStateOf(BiometricHelper.checkCapability(context)) }
    var statusMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var autoPromptedOnce by rememberSaveable { mutableStateOf(false) }
    var pinInput by rememberSaveable { mutableStateOf("") }
    var showPinEntry by rememberSaveable { mutableStateOf(false) }

    val gateTitle = stringResource(id = R.string.biometric_gate_title)
    val gateSubtitle = stringResource(id = R.string.biometric_gate_subtitle)

    fun launchBiometricPrompt() {
        capability = BiometricHelper.checkCapability(context)
        errorMessage = null
        val hostActivity = activity
        if (hostActivity == null) {
            errorMessage = "Host FragmentActivity unavailable in this context."
            return
        }
        if (capability != BiometricCapability.READY) {
            statusMessage = capability.label
            if (settings.isWalletPinEnabled) {
                showPinEntry = true
            }
            return
        }
        statusMessage = "Waiting for biometric or device credential..."
        BiometricHelper.authenticate(
            activity = hostActivity,
            title = gateTitle,
            subtitle = gateSubtitle,
            onSuccess = {
                errorMessage = null
                statusMessage = "Identity verified."
                onAuthenticated()
            },
            onFallbackNeeded = {
                capability = BiometricHelper.checkCapability(context)
                statusMessage = capability.label
                if (settings.isWalletPinEnabled) {
                    showPinEntry = true
                } else {
                    errorMessage = "No biometrics or device screen lock is enrolled on this device."
                }
            },
            onError = { err ->
                errorMessage = err
            }
        )
    }

    LaunchedEffect(capability) {
        if (!autoPromptedOnce && capability == BiometricCapability.READY && activity != null) {
            autoPromptedOnce = true
            launchBiometricPrompt()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        )
                    )
                )
                .padding(innerPadding)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                    modifier = Modifier.size(84.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (capability == BiometricCapability.READY) {
                                Icons.Filled.Fingerprint
                            } else {
                                Icons.Filled.Lock
                            },
                            contentDescription = "Biometric Gate Shield",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = gateTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = gateSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                StatusPill(
                    label = capability.label,
                    color = if (capability == BiometricCapability.READY) ext.valid else MaterialTheme.colorScheme.secondary,
                    containerColor = (if (capability == BiometricCapability.READY) ext.valid else MaterialTheme.colorScheme.secondary)
                        .copy(alpha = 0.14f)
                )

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KeyValueRow("Auth Framework", "androidx.biometric:biometric")
                        KeyValueRow("Allowed Authenticators", "BIOMETRIC_STRONG | WEAK | CREDENTIAL")
                        KeyValueRow(
                            "Vault PIN Fallback",
                            if (settings.isWalletPinEnabled) "Configured" else "Not configured"
                        )

                        statusMessage?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        errorMessage?.let { err ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.errorContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                            ) {
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp)
                                )
                            }
                        }

                        Button(
                            onClick = { launchBiometricPrompt() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("biometric_unlock_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Fingerprint,
                                contentDescription = stringResource(id = R.string.biometric_unlock_cta)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(id = R.string.biometric_unlock_cta))
                        }

                        if (settings.isWalletPinEnabled) {
                            OutlinedButton(
                                onClick = { showPinEntry = !showPinEntry },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("biometric_toggle_pin_button")
                            ) {
                                Icon(Icons.Outlined.Key, contentDescription = "Use Vault PIN")
                                Spacer(Modifier.width(8.dp))
                                Text(if (showPinEntry) "Hide Vault PIN Entry" else "Unlock with Vault PIN")
                            }
                        }

                        if (showPinEntry && settings.isWalletPinEnabled) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            OutlinedTextField(
                                value = pinInput,
                                onValueChange = { pinInput = it },
                                label = { Text("Enter Vault PIN") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("biometric_pin_fallback_input")
                            )
                            Button(
                                onClick = {
                                    if (WalletVault.verifyPin(pinInput, settings.walletPinSalt, settings.walletPinHash)) {
                                        errorMessage = null
                                        pinInput = ""
                                        onAuthenticated()
                                    } else {
                                        errorMessage = "Incorrect Vault PIN."
                                    }
                                },
                                enabled = pinInput.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("biometric_pin_verify_button")
                            ) {
                                Text("Verify Vault PIN & Unlock")
                            }
                        }

                        if (capability != BiometricCapability.READY) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("biometric_enroll_settings_button")
                                ) {
                                    Icon(Icons.Outlined.Settings, contentDescription = "Open Security Settings")
                                    Spacer(Modifier.width(6.dp))
                                    Text("Enroll Lock")
                                }
                                OutlinedButton(
                                    onClick = {
                                        capability = BiometricHelper.checkCapability(context)
                                        errorMessage = null
                                        statusMessage = capability.label
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("biometric_recheck_button")
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = "Re-check biometric sensor")
                                    Spacer(Modifier.width(6.dp))
                                    Text("Re-check")
                                }
                            }

                            if (!settings.isWalletPinEnabled) {
                                OutlinedButton(
                                    onClick = onAuthenticated,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("biometric_no_hw_continue_button")
                                ) {
                                    Icon(Icons.Outlined.Shield, contentDescription = "Continue without device lock")
                                    Spacer(Modifier.width(6.dp))
                                    Text("Continue (No Device Lock Configured)")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
