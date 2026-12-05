package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.CoreLensEnvironmentPreset
import com.example.core.EnvironmentProfiles
import com.example.core.LiveIntegrationsBootstrap
import com.example.core.MagicProductionConfig
import com.example.data.local.AutoSavedSettings
import com.example.ui.components.KeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoreLensTheme

@Composable
fun EnvironmentsScreen(
    activeEnvironmentId: String,
    settings: AutoSavedSettings,
    relayCount: Int,
    watchAddressCount: Int,
    marketQuoteCount: Int,
    algoFlowCount: Int,
    dispatchCount: Int,
    attachedSourceCount: Int,
    historyCount: Int,
    onApplyPreset: (CoreLensEnvironmentPreset) -> Unit,
    onToggleAutoSaveHistory: (Boolean) -> Unit,
    onToggleBiometricOnLaunch: (Boolean) -> Unit = {},
    onLockDashboardNow: () -> Unit = {},
    onOpenCloudSyncAi: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val diagnostics = EnvironmentProfiles.collectDiagnostics(
        relayCount = relayCount,
        watchAddressCount = watchAddressCount,
        marketQuoteCount = marketQuoteCount,
        algoFlowCount = algoFlowCount,
        dispatchCount = dispatchCount,
        attachedSourceCount = attachedSourceCount,
        historyCount = historyCount
    )
    val ext = CoreLensTheme.extendedColors
    val context = LocalContext.current
    val firestoreDatabaseId = stringResource(id = R.string.firestore_database_id)

    val secretBindings = remember { LiveIntegrationsBootstrap.inspectSecretBindings() }
    val magicConfigStatus = remember { MagicProductionConfig.inspectProductionReadiness(context) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SectionHeader(
                    title = "Firebase Cloud & Gemini AI Logic",
                    subtitle = "Firestore Enterprise · Google Sign-In · App Check · 19 Secret Bindings",
                    icon = Icons.Outlined.CloudSync
                )
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Firebase Live Backend", style = MaterialTheme.typography.titleMedium)
                            StatusPill(
                                label = "App Check + AI",
                                color = ext.valid,
                                containerColor = ext.valid.copy(alpha = 0.14f)
                            )
                        }
                        KeyValueRow("Firebase Project", "gen-lang-client-0933433759", monoValue = true)
                        KeyValueRow("Package ID", context.packageName, monoValue = true)
                        KeyValueRow("Firestore DB", firestoreDatabaseId.take(28) + "…", monoValue = true)
                        KeyValueRow("AI Logic Model", "gemini-4-hydrogen", monoValue = true)
                        KeyValueRow(
                            "Secret Bindings",
                            "${secretBindings.count { it.isConfigured }}/${secretBindings.size} active (${secretBindings.size} total)"
                        )
                        Button(
                            onClick = onOpenCloudSyncAi,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("env_open_cloud_sync_ai_button")
                        ) {
                            Icon(Icons.Outlined.CloudSync, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Firebase Cloud Sync & Gemini AI")
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Live Production Environments",
                    subtitle = "One-tap mainnet node, Magic API, bank rail, webhook & oracle routing profiles",
                    icon = Icons.Outlined.Tune
                )
            }

            items(EnvironmentProfiles.presets, key = { it.id }) { preset ->
                val isActive = preset.id == activeEnvironmentId
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isActive) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer
                    ),
                    border = BorderStroke(
                        width = if (isActive) 1.5.dp else 1.dp,
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.testTag("env_preset_${preset.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(preset.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = preset.category,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            StatusPill(
                                label = if (isActive) "Active" else "${preset.bitcoinChain.cliFlag} :${preset.rpcPort}",
                                color = if (isActive) ext.valid else MaterialTheme.colorScheme.primary,
                                containerColor = if (isActive) ext.valid.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer
                            )
                        }
                        Text(
                            text = preset.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        KeyValueRow("JSON-RPC Target", "${preset.rpcHost}:${preset.rpcPort}", monoValue = true)
                        KeyValueRow("Explorer API", preset.publicExplorerApiBase, monoValue = true)
                        if (isActive) {
                            OutlinedButton(
                                onClick = { onApplyPreset(preset) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Text("Re-Sync Active Environment")
                            }
                        } else {
                            Button(
                                onClick = { onApplyPreset(preset) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("apply_env_${preset.id}")
                            ) {
                                Text("Activate ${preset.title}")
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto-Save Inspection History", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Automatically persists Bech32, Base58Check, and Raw Tx inspections to Room",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.autoSaveHistory,
                                onCheckedChange = onToggleAutoSaveHistory,
                                modifier = Modifier.testTag("env_autosave_history_switch")
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Biometric Gate on Launch", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Require androidx.biometric verification before opening CoreLens dashboard",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.requireBiometricOnLaunch,
                                onCheckedChange = onToggleBiometricOnLaunch,
                                modifier = Modifier.testTag("env_biometric_gate_switch")
                            )
                        }
                        OutlinedButton(
                            onClick = onLockDashboardNow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("env_lock_dashboard_button")
                        ) {
                            Text("Lock Dashboard Now")
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        KeyValueRow("Saved Dispatch Domain", settings.customDomain, monoValue = true)
                        KeyValueRow("Preferred Fiat", settings.preferredFiatCurrency, monoValue = true)
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Dependencies & Runtime Modules",
                    subtitle = "Verified README libraries, database tables, crypto providers & SAF capabilities",
                    icon = Icons.Outlined.Memory
                )
            }

            items(diagnostics, key = { it.component }) { diag ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(diag.component, style = MaterialTheme.typography.titleSmall)
                            StatusPill(
                                label = diag.statusLabel,
                                color = if (diag.isHealthy) ext.valid else MaterialTheme.colorScheme.error,
                                containerColor = if (diag.isHealthy) ext.valid.copy(alpha = 0.14f) else MaterialTheme.colorScheme.errorContainer
                            )
                        }
                        Text(
                            text = diag.libraryOrApi,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = diag.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item {
                SectionHeader(
                    title = "Live Integrations Bootstrap & BuildConfig Secrets",
                    subtitle = "Secrets Panel -> .env -> BuildConfig · Magic APIs · Bank Rails · Webhooks · Service Providers",
                    icon = Icons.Outlined.Key
                )
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KeyValueRow(
                            "Magic Production Config",
                            "assets/${MagicProductionConfig.ASSET_FILE_NAME}",
                            monoValue = true
                        )
                        KeyValueRow("Environment Mode", magicConfigStatus.environment, monoValue = true)
                        KeyValueRow("Payment & FX Rails", "${magicConfigStatus.supportedFiatCount} Fiats · ${magicConfigStatus.supportedRailCount} Clearing Rails")
                        KeyValueRow("RPC Auth Precedence", magicConfigStatus.rpcPrecedenceOrder.joinToString(" > "))
                        KeyValueRow(
                            "Bootstrap Manifest",
                            "assets/${LiveIntegrationsBootstrap.ASSET_FILE_NAME}",
                            monoValue = true
                        )
                        KeyValueRow(
                            "Connected Components",
                            "${LiveIntegrationsBootstrap.elementalCryptoLinks.size} Crypto · ${LiveIntegrationsBootstrap.magicApis.size} Magic · ${LiveIntegrationsBootstrap.bankRails.size} Bank Rails · ${LiveIntegrationsBootstrap.webhooks.size} Webhooks · ${LiveIntegrationsBootstrap.serviceProviders.size} Providers"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        secretBindings.forEach { binding ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(binding.envKey, style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        text = "${binding.category} · ${binding.injectionTarget}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    label = if (binding.isConfigured) "Configured" else "Secrets Panel",
                                    color = if (binding.isConfigured) ext.valid else MaterialTheme.colorScheme.secondary,
                                    containerColor = if (binding.isConfigured) ext.valid.copy(alpha = 0.14f) else MaterialTheme.colorScheme.secondaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
