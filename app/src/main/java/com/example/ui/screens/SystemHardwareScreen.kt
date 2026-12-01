package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DeveloperBoard
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Storage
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.CryptoKernelCheckResult
import com.example.core.DeviceSystemTelemetry
import com.example.data.local.AutoSavedSettings
import com.example.ui.components.CopyableMonoBlock
import com.example.ui.components.KeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TelemetryMetricCard
import com.example.ui.theme.CoreLensTheme
import com.example.utils.BiometricCapability
import com.example.utils.BiometricHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SystemHardwareScreen(
    settings: AutoSavedSettings,
    activeEnvironmentId: String,
    onToggleBiometricOnLaunch: (Boolean) -> Unit,
    onLockDashboardNow: () -> Unit,
    onJumpToRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ext = CoreLensTheme.extendedColors

    var snapshot by remember { mutableStateOf(DeviceSystemTelemetry.collect(context)) }
    var biometricCapability by remember { mutableStateOf(BiometricHelper.checkCapability(context)) }
    var kernelCheck by remember { mutableStateOf<CryptoKernelCheckResult?>(null) }
    var showJsonReport by remember { mutableStateOf(false) }

    val navRoutes = remember {
        listOf(
            "node" to "Node RPC, Relays A–Z, Environments, System & Paths",
            "wallet" to "Encrypted HD Vault, Multi-Chain Broadcast, Plaid & Swap",
            "market" to "Live CoinGecko + Coinbase Oracle, Watch Addresses & Converter",
            "flows" to "Deterministic Algorithm Execution Flows",
            "codec" to "Bech32 / Base58 / Raw Tx Hex / Chain Specs Inspector",
            "dispatch" to "Dispatches, SAF Attachments & Live RDAP WHOIS"
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(
                    title = "Drives, RAM, Paths, CPU, GPU & Toolboxes",
                    subtitle = "Live Android hardware telemetry, OS routes, parameters & security controls",
                    icon = Icons.Outlined.DeveloperBoard
                )
            }

            // Summary KPI Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelemetryMetricCard(
                            title = "CPU Cores",
                            value = "${snapshot.cpu.cores} Cores",
                            caption = snapshot.cpu.currentFreqMhz,
                            accentColor = MaterialTheme.colorScheme.primary,
                            icon = Icons.Outlined.DeveloperBoard,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryMetricCard(
                            title = "Free RAM",
                            value = DeviceSystemTelemetry.formatBytes(snapshot.memory.ramAvailableBytes),
                            caption = "of ${DeviceSystemTelemetry.formatBytes(snapshot.memory.ramTotalBytes)}",
                            accentColor = ext.valid,
                            icon = Icons.Outlined.Memory,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelemetryMetricCard(
                            title = "Data Drive Free",
                            value = DeviceSystemTelemetry.formatBytes(snapshot.storage.dataDriveFreeBytes),
                            caption = "of ${DeviceSystemTelemetry.formatBytes(snapshot.storage.dataDriveTotalBytes)}",
                            accentColor = MaterialTheme.colorScheme.secondary,
                            icon = Icons.Outlined.Storage,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryMetricCard(
                            title = "Graphics / Net",
                            value = snapshot.gpuDisplay.glEsVersion,
                            caption = "${snapshot.network.transportSummary} (${snapshot.network.interfaceName})",
                            accentColor = if (snapshot.network.isValidated) ext.valid else MaterialTheme.colorScheme.tertiary,
                            icon = Icons.Outlined.NetworkCheck,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Biometric Auth Gate Control Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(
                            title = "Biometric Security Gate (androidx.biometric)",
                            subtitle = "Protect dashboard entry with Fingerprint / Face / Device Credential",
                            icon = Icons.Outlined.Fingerprint
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Require Biometric Auth on Launch", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = biometricCapability.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (biometricCapability == BiometricCapability.READY) {
                                        ext.valid
                                    } else {
                                        MaterialTheme.colorScheme.secondary
                                    }
                                )
                            }
                            Switch(
                                checked = settings.requireBiometricOnLaunch,
                                onCheckedChange = onToggleBiometricOnLaunch,
                                modifier = Modifier.testTag("system_biometric_gate_switch")
                            )
                        }
                        Button(
                            onClick = onLockDashboardNow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("system_lock_dashboard_button")
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = "Lock Dashboard")
                            Spacer(Modifier.width(8.dp))
                            Text("Lock Dashboard Now (Test Biometric Gate)")
                        }
                    }
                }
            }

            // Developer Toolboxes Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(
                            title = "Diagnostic & Crypto Toolboxes",
                            subtitle = "Live hardware polling, cryptographic kernel self-test & JSON export",
                            icon = Icons.Outlined.Build
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    snapshot = DeviceSystemTelemetry.collect(context)
                                    biometricCapability = BiometricHelper.checkCapability(context)
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("system_refresh_telemetry_button")
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh telemetry")
                                Spacer(Modifier.width(6.dp))
                                Text("Refresh Telemetry")
                            }
                            Button(
                                onClick = { kernelCheck = DeviceSystemTelemetry.runCryptoSelfCheck() },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("system_crypto_selfcheck_button")
                            ) {
                                Text("Run Crypto Self-Check")
                            }
                            OutlinedButton(
                                onClick = { showJsonReport = !showJsonReport },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("system_toggle_json_report_button")
                            ) {
                                Text(if (showJsonReport) "Hide JSON Report" else "Inspect JSON Report")
                            }
                            OutlinedButton(
                                onClick = { onJumpToRoute("codec") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Open Codec Lab")
                            }
                            OutlinedButton(
                                onClick = { onJumpToRoute("wallet") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Open Wallet & Banks")
                            }
                        }

                        kernelCheck?.let { check ->
                            val passed = check.sha256VectorOk && check.hash160VectorOk &&
                                check.keccakVectorOk && check.bech32VectorOk
                            StatusPill(
                                label = check.summary,
                                color = if (passed) ext.valid else MaterialTheme.colorScheme.error,
                                containerColor = (if (passed) ext.valid else MaterialTheme.colorScheme.error)
                                    .copy(alpha = 0.14f)
                            )
                        }

                        if (showJsonReport) {
                            CopyableMonoBlock(
                                label = "System Hardware & Route Diagnostic JSON",
                                value = DeviceSystemTelemetry.toDiagnosticJson(snapshot, activeEnvironmentId),
                                testTag = "system_diagnostic_json",
                                maxLines = 14
                            )
                        }
                    }
                }
            }

            // CPU, GPU & RAM Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SectionHeader(
                            title = "CPU, GPU & RAM Parameters",
                            subtitle = "${snapshot.gpuDisplay.manufacturerModel} · ${snapshot.gpuDisplay.androidVersion}",
                            icon = Icons.Outlined.Memory
                        )
                        KeyValueRow("SoC / Hardware", "${snapshot.cpu.socModel} (${snapshot.cpu.board})", monoValue = true)
                        KeyValueRow("Supported ABIs", snapshot.cpu.abis, monoValue = true)
                        KeyValueRow("CPU Details", snapshot.cpu.cpuInfoSummary, monoValue = true)
                        KeyValueRow("GPU / OpenGL", snapshot.gpuDisplay.glEsVersion, monoValue = true)
                        KeyValueRow(
                            "Display",
                            "${snapshot.gpuDisplay.screenResolution} @ ${snapshot.gpuDisplay.densityDpi}dpi · ${snapshot.gpuDisplay.refreshRateHz}",
                            monoValue = true
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        KeyValueRow(
                            "System RAM",
                            "${DeviceSystemTelemetry.formatBytes(snapshot.memory.ramAvailableBytes)} free / ${DeviceSystemTelemetry.formatBytes(snapshot.memory.ramTotalBytes)} total",
                            monoValue = true
                        )
                        KeyValueRow(
                            "Low-Memory Threshold",
                            "${DeviceSystemTelemetry.formatBytes(snapshot.memory.ramThresholdBytes)} (Low=${snapshot.memory.lowMemory})",
                            monoValue = true
                        )
                        KeyValueRow(
                            "JVM Heap",
                            "Used ${DeviceSystemTelemetry.formatBytes(snapshot.memory.jvmTotalHeapBytes - snapshot.memory.jvmFreeHeapBytes)} / Max ${DeviceSystemTelemetry.formatBytes(snapshot.memory.jvmMaxHeapBytes)}",
                            monoValue = true
                        )
                    }
                }
            }

            // Drives & File Paths Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SectionHeader(
                            title = "Storage Drives & Sandbox Paths",
                            subtitle = "Mounted StatFs volumes, Room SQLite & DataStore directory paths",
                            icon = Icons.Outlined.FolderOpen
                        )
                        KeyValueRow(
                            "/data Volume",
                            "${DeviceSystemTelemetry.formatBytes(snapshot.storage.dataDriveFreeBytes)} free / ${DeviceSystemTelemetry.formatBytes(snapshot.storage.dataDriveTotalBytes)}",
                            monoValue = true
                        )
                        CopyableMonoBlock("Internal Files Dir", snapshot.storage.filesDirPath, "path_files_dir")
                        CopyableMonoBlock("Room Database Dir", snapshot.storage.databaseDirPath, "path_db_dir")
                        CopyableMonoBlock("Cache Dir", snapshot.storage.cacheDirPath, "path_cache_dir")
                        CopyableMonoBlock("Code Cache Dir", snapshot.storage.codeCacheDirPath, "path_code_cache_dir")
                        CopyableMonoBlock("Installed APK Path", snapshot.storage.apkPath, "path_apk")
                        CopyableMonoBlock("Native Library Dir", snapshot.storage.nativeLibDir, "path_native_libs")
                    }
                }
            }

            // Network Routes & App Routes / Parameters Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SectionHeader(
                            title = "OS Network Routes, App Routes & Settings",
                            subtitle = "Active ConnectivityManager LinkProperties, NavHost routes & live parameters",
                            icon = Icons.Outlined.Route
                        )
                        KeyValueRow("Transport", "${snapshot.network.transportSummary} (Validated=${snapshot.network.isValidated})", monoValue = true)
                        KeyValueRow("Interface / MTU", "${snapshot.network.interfaceName} · MTU=${snapshot.network.mtu}", monoValue = true)
                        KeyValueRow(
                            "Bandwidth Est.",
                            "Down ${snapshot.network.downBandwidthKbps} kbps · Up ${snapshot.network.upBandwidthKbps} kbps",
                            monoValue = true
                        )
                        KeyValueRow(
                            "DNS Servers",
                            snapshot.network.dnsServers.joinToString(", ").ifBlank { "None" },
                            monoValue = true
                        )
                        KeyValueRow(
                            "Link Addresses",
                            snapshot.network.linkAddresses.joinToString(", ").ifBlank { "None" },
                            monoValue = true
                        )
                        if (snapshot.network.gatewayRoutes.isNotEmpty()) {
                            CopyableMonoBlock(
                                label = "Active Kernel IP Routes",
                                value = snapshot.network.gatewayRoutes.joinToString("\n"),
                                testTag = "system_ip_routes"
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text("Navigation Routes (NavHost)", style = MaterialTheme.typography.titleSmall)
                        navRoutes.forEach { (route, desc) ->
                            KeyValueRow("/$route", desc, monoValue = true)
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text("Active Settings Parameters", style = MaterialTheme.typography.titleSmall)
                        KeyValueRow("Environment Preset", activeEnvironmentId, monoValue = true)
                        KeyValueRow("RPC Target", "${settings.lastRpcHost}:${settings.lastRpcPort} (${settings.lastChainId})", monoValue = true)
                        KeyValueRow("Autopilot Auth", settings.autopilotAutoAuth.toString(), monoValue = true)
                        KeyValueRow("Biometric Launch Gate", settings.requireBiometricOnLaunch.toString(), monoValue = true)
                        KeyValueRow("Preferred Fiat", settings.preferredFiatCurrency, monoValue = true)
                        KeyValueRow("Dispatch Domain", settings.customDomain, monoValue = true)
                    }
                }
            }
        }
    }
}
