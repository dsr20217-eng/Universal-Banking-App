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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.CryptoKernelCheckResult
import com.example.core.DeviceSystemTelemetry
import com.example.data.local.AutoSavedSettings
import com.example.data.local.CoreLensPreferences
import com.example.data.rpc.FtpAndSshClient
import com.example.data.rpc.FtpBatchSyncResult
import com.example.data.rpc.FtpServerTarget
import com.example.data.rpc.FtpSyncResult
import com.example.data.rpc.SshKeyAlgorithm
import com.example.data.rpc.SshKeyGenerator
import com.example.data.rpc.SshKeypairResult
import com.example.ui.components.CopyableMonoBlock
import com.example.ui.components.KeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TelemetryMetricCard
import com.example.ui.theme.CoreLensTheme
import com.example.utils.BiometricCapability
import com.example.utils.BiometricHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { CoreLensPreferences(context.applicationContext) }
    val ftpClient = remember { FtpAndSshClient() }

    var snapshot by remember { mutableStateOf(DeviceSystemTelemetry.collect(context)) }
    var interfaces by remember { mutableStateOf(DeviceSystemTelemetry.collectNetworkInterfaces()) }
    val protocols = remember { DeviceSystemTelemetry.collectProtocolSupportMatrix() }
    var biometricCapability by remember { mutableStateOf(BiometricHelper.checkCapability(context)) }
    var kernelCheck by remember { mutableStateOf<CryptoKernelCheckResult?>(null) }
    var showJsonReport by remember { mutableStateOf(false) }
    var autoDebugText by remember { mutableStateOf<String?>(null) }

    var ftpHostInput by remember(settings.ftpHost) { mutableStateOf(settings.ftpHost) }
    var ftpPortInput by remember(settings.ftpPort) { mutableStateOf(settings.ftpPort.toString()) }
    var jumperFtpHostInput by remember(settings.jumperFtpHost) { mutableStateOf(settings.jumperFtpHost) }
    var jumperFtpPortInput by remember(settings.jumperFtpPort) { mutableStateOf(settings.jumperFtpPort.toString()) }
    var ftpUserInput by remember(settings.ftpUsername) { mutableStateOf(settings.ftpUsername) }
    var ftpPassInput by remember { mutableStateOf("") }
    var ftpRemotePathInput by remember(settings.ftpRemoteDir) { mutableStateOf(settings.ftpRemoteDir) }
    var ftpBusy by remember { mutableStateOf(false) }
    var ftpResult by remember { mutableStateOf<FtpSyncResult?>(null) }
    var ftpBatchResult by remember { mutableStateOf<FtpBatchSyncResult?>(null) }
    var ftpError by remember { mutableStateOf<String?>(null) }
    val localSyncFilesCount = remember(snapshot.capturedAtMillis, settings.lastAutoSavedSnapshotJson) {
        ftpClient.collectAppSyncFiles(
            context = context,
            snapshotJson = settings.lastAutoSavedSnapshotJson,
            diagnosticJson = DeviceSystemTelemetry.toDiagnosticJson(snapshot, activeEnvironmentId),
            autopilotConfigJson = settings.customAutopilotJson
        ).size
    }

    var sshCommentInput by remember { mutableStateOf("corelens@device") }
    var sshKeypair by remember { mutableStateOf<SshKeypairResult?>(null) }
    var sshBusy by remember { mutableStateOf(false) }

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
                            title = "Storage Drives & App Internal Paths",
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

            // Network Interfaces (IPv4 / IPv6 / MAC), Protocol Matrix & Auto-Debug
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
                            title = "IPv4 / IPv6 / MAC Interfaces & Auto-Debug",
                            subtitle = "Live NetworkInterface socket addresses, transport stack & system diagnostics",
                            icon = Icons.Outlined.NetworkCheck
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { interfaces = DeviceSystemTelemetry.collectNetworkInterfaces() },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("Refresh Interfaces")
                            }
                            Button(
                                onClick = {
                                    autoDebugText = DeviceSystemTelemetry.collectAutoDebugReport(context, activeEnvironmentId)
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("run_auto_debug_button")
                            ) {
                                Text("Run Auto-Debug")
                            }
                        }
                        interfaces.take(5).forEach { nif ->
                            KeyValueRow(
                                "${nif.interfaceName} (${if (nif.isUp) "UP" else "DOWN"})",
                                "v4=${nif.ipv4Addresses.joinToString(",").ifBlank { "-" }} | v6=${nif.ipv6Addresses.take(1).joinToString(",").ifBlank { "-" }} | MAC=${nif.macOrPrivacyNote}",
                                monoValue = true
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text("Protocol Matrix", style = MaterialTheme.typography.titleSmall)
                        protocols.forEach { p ->
                            KeyValueRow("${p.protocol} (${p.status})", p.note)
                        }
                        autoDebugText?.let { dbg ->
                            CopyableMonoBlock(
                                label = "Auto-Debug Output",
                                value = dbg,
                                testTag = "system_auto_debug_output",
                                maxLines = 10
                            )
                        }
                    }
                }
            }

            // Autopiloted FTP Push / Pull & Memory Auto-Save Card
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
                            title = "Autopiloted FTP Push / Pull & Auto-Save Memory",
                            subtitle = "RFC-959 TCP PASV state sync and DataStore transaction snapshot retention",
                            icon = Icons.Outlined.Storage
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Auto-Save Memory Snapshots", style = MaterialTheme.typography.titleSmall)
                            Switch(
                                checked = settings.autoSaveMemoryEnabled,
                                onCheckedChange = { enabled ->
                                    scope.launch { prefs.setAutoSaveMemoryEnabled(enabled) }
                                }
                            )
                        }
                        if (settings.lastAutoSavedSnapshotJson.isNotBlank()) {
                            CopyableMonoBlock(
                                label = "Last Auto-Saved Memory Snapshot",
                                value = settings.lastAutoSavedSnapshotJson,
                                testTag = "last_autosaved_memory_block",
                                maxLines = 4
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = ftpHostInput,
                                onValueChange = { ftpHostInput = it },
                                label = { Text("FTP Host / IP") },
                                singleLine = true,
                                modifier = Modifier.weight(1.4f)
                            )
                            OutlinedTextField(
                                value = ftpPortInput,
                                onValueChange = { ftpPortInput = it },
                                label = { Text("Port") },
                                singleLine = true,
                                modifier = Modifier.weight(0.6f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = ftpUserInput,
                                onValueChange = { ftpUserInput = it },
                                label = { Text("FTP User") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = ftpPassInput,
                                onValueChange = { ftpPassInput = it },
                                label = { Text("Password") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = ftpRemotePathInput,
                            onValueChange = { ftpRemotePathInput = it },
                            label = { Text("Remote Path") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = jumperFtpHostInput,
                                onValueChange = { jumperFtpHostInput = it },
                                label = { Text("Jumper FTP Host / IP (optional)") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("ftp_jumper_host_input")
                            )
                            OutlinedTextField(
                                value = jumperFtpPortInput,
                                onValueChange = { jumperFtpPortInput = it },
                                label = { Text("Port") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(0.6f)
                                    .testTag("ftp_jumper_port_input")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    ftpBusy = true
                                    ftpError = null
                                    val portNum = ftpPortInput.trim().toIntOrNull() ?: 21
                                    val jumperPortNum = jumperFtpPortInput.trim().toIntOrNull() ?: 21
                                    val payload = settings.lastAutoSavedSnapshotJson.ifBlank {
                                        DeviceSystemTelemetry.toDiagnosticJson(snapshot, activeEnvironmentId)
                                    }
                                    scope.launch {
                                        prefs.saveFtpSettings(
                                            host = ftpHostInput.trim(),
                                            port = portNum,
                                            username = ftpUserInput.trim(),
                                            remoteDir = ftpRemotePathInput.trim(),
                                            jumperFtpHost = jumperFtpHostInput.trim(),
                                            jumperFtpPort = jumperPortNum
                                        )
                                        ftpClient.ftpListAndPullOrPush(
                                            host = ftpHostInput,
                                            port = portNum,
                                            username = ftpUserInput,
                                            password = ftpPassInput,
                                            remotePath = ftpRemotePathInput,
                                            uploadPayload = payload
                                        ).onSuccess { res ->
                                            ftpBusy = false
                                            ftpResult = res
                                        }.onFailure { err ->
                                            ftpBusy = false
                                            ftpError = err.message ?: "FTP push failed"
                                        }
                                    }
                                },
                                enabled = !ftpBusy && ftpHostInput.isNotBlank(),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("Autopilot FTP Push")
                            }
                            OutlinedButton(
                                onClick = {
                                    ftpBusy = true
                                    ftpError = null
                                    val portNum = ftpPortInput.trim().toIntOrNull() ?: 21
                                    val jumperPortNum = jumperFtpPortInput.trim().toIntOrNull() ?: 21
                                    scope.launch {
                                        prefs.saveFtpSettings(
                                            host = ftpHostInput.trim(),
                                            port = portNum,
                                            username = ftpUserInput.trim(),
                                            remoteDir = ftpRemotePathInput.trim(),
                                            jumperFtpHost = jumperFtpHostInput.trim(),
                                            jumperFtpPort = jumperPortNum
                                        )
                                        ftpClient.ftpListAndPullOrPush(
                                            host = ftpHostInput,
                                            port = portNum,
                                            username = ftpUserInput,
                                            password = ftpPassInput,
                                            remotePath = ftpRemotePathInput,
                                            uploadPayload = null
                                        ).onSuccess { res ->
                                            ftpBusy = false
                                            ftpResult = res
                                        }.onFailure { err ->
                                            ftpBusy = false
                                            ftpError = err.message ?: "FTP pull failed"
                                        }
                                    }
                                },
                                enabled = !ftpBusy && ftpHostInput.isNotBlank(),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("Autopilot FTP Pull")
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "Full App Directory Batch Sync ($localSyncFilesCount staged local files ready)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    ftpBusy = true
                                    ftpError = null
                                    val portNum = ftpPortInput.trim().toIntOrNull() ?: 21
                                    val jumperPortNum = jumperFtpPortInput.trim().toIntOrNull() ?: 21
                                    val targets = buildList {
                                        if (ftpHostInput.isNotBlank()) {
                                            add(
                                                FtpServerTarget(
                                                    label = "Primary",
                                                    host = ftpHostInput.trim(),
                                                    port = portNum,
                                                    username = ftpUserInput.trim(),
                                                    password = ftpPassInput
                                                )
                                            )
                                        }
                                        if (jumperFtpHostInput.isNotBlank()) {
                                            add(
                                                FtpServerTarget(
                                                    label = "Jumper",
                                                    host = jumperFtpHostInput.trim(),
                                                    port = jumperPortNum,
                                                    username = ftpUserInput.trim(),
                                                    password = ftpPassInput
                                                )
                                            )
                                        }
                                    }
                                    scope.launch {
                                        prefs.saveFtpSettings(
                                            host = ftpHostInput.trim(),
                                            port = portNum,
                                            username = ftpUserInput.trim(),
                                            remoteDir = ftpRemotePathInput.trim(),
                                            jumperFtpHost = jumperFtpHostInput.trim(),
                                            jumperFtpPort = jumperPortNum
                                        )
                                        ftpClient.ftpPushAllFilesToServers(
                                            context = context,
                                            targets = targets,
                                            remoteBaseDir = ftpRemotePathInput,
                                            snapshotJson = settings.lastAutoSavedSnapshotJson,
                                            diagnosticJson = DeviceSystemTelemetry.toDiagnosticJson(snapshot, activeEnvironmentId),
                                            autopilotConfigJson = settings.customAutopilotJson
                                        ).onSuccess { res ->
                                            ftpBusy = false
                                            ftpBatchResult = res
                                        }.onFailure { err ->
                                            ftpBusy = false
                                            ftpError = err.message ?: "Batch FTP push failed"
                                        }
                                    }
                                },
                                enabled = !ftpBusy && (ftpHostInput.isNotBlank() || jumperFtpHostInput.isNotBlank()),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ftp_push_all_button")
                            ) {
                                Text("Push All Files -> Server + Jumper")
                            }
                            OutlinedButton(
                                onClick = {
                                    ftpBusy = true
                                    ftpError = null
                                    val portNum = ftpPortInput.trim().toIntOrNull() ?: 21
                                    val jumperPortNum = jumperFtpPortInput.trim().toIntOrNull() ?: 21
                                    val target = if (ftpHostInput.isNotBlank()) {
                                        FtpServerTarget(
                                            label = "Primary",
                                            host = ftpHostInput.trim(),
                                            port = portNum,
                                            username = ftpUserInput.trim(),
                                            password = ftpPassInput
                                        )
                                    } else {
                                        FtpServerTarget(
                                            label = "Jumper",
                                            host = jumperFtpHostInput.trim(),
                                            port = jumperPortNum,
                                            username = ftpUserInput.trim(),
                                            password = ftpPassInput
                                        )
                                    }
                                    scope.launch {
                                        prefs.saveFtpSettings(
                                            host = ftpHostInput.trim(),
                                            port = portNum,
                                            username = ftpUserInput.trim(),
                                            remoteDir = ftpRemotePathInput.trim(),
                                            jumperFtpHost = jumperFtpHostInput.trim(),
                                            jumperFtpPort = jumperPortNum
                                        )
                                        ftpClient.ftpPullAllFiles(
                                            context = context,
                                            target = target,
                                            remoteBaseDir = ftpRemotePathInput
                                        ).onSuccess { res ->
                                            ftpBusy = false
                                            ftpBatchResult = res
                                        }.onFailure { err ->
                                            ftpBusy = false
                                            ftpError = err.message ?: "Batch FTP pull failed"
                                        }
                                    }
                                },
                                enabled = !ftpBusy && (ftpHostInput.isNotBlank() || jumperFtpHostInput.isNotBlank()),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ftp_pull_all_button")
                            ) {
                                Text("Pull All Files <- Server / Jumper")
                            }
                        }
                        ftpError?.let { err ->
                            Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        ftpResult?.let { res ->
                            CopyableMonoBlock(
                                label = "${res.action} (${res.listingCount} files listed)",
                                value = "${res.serverGreeting}\n${res.payloadPreview}",
                                testTag = "ftp_sync_result",
                                maxLines = 6
                            )
                        }
                        ftpBatchResult?.let { res ->
                            CopyableMonoBlock(
                                label = "FTP Batch Sync (${res.succeededCount}/${res.totalFilesAttempted} ok · ${res.totalBytesTransferred} B)",
                                value = "Targets: ${res.targetsSummary}\nLocal Pull Dir: ${res.pulledLocalDir}\n${res.logSummary}",
                                testTag = "ftp_batch_sync_result",
                                maxLines = 10
                            )
                        }
                    }
                }
            }

            // SSH Deploy Keypair Generator Card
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
                            title = "SSH Repo & Codespace Deploy Keypair Generator",
                            subtitle = "Generate OpenSSH RSA-4096 or ECDSA P-256 keys on-device for GitHub & CI/CD",
                            icon = Icons.Outlined.Lock
                        )
                        OutlinedTextField(
                            value = sshCommentInput,
                            onValueChange = { sshCommentInput = it },
                            label = { Text("SSH Key Comment") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    sshBusy = true
                                    scope.launch {
                                        val generated = withContext(Dispatchers.Default) {
                                            SshKeyGenerator.generateKeyPair(SshKeyAlgorithm.EC_P256, sshCommentInput)
                                        }
                                        sshKeypair = generated
                                        sshBusy = false
                                    }
                                },
                                enabled = !sshBusy,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("gen_ssh_ec_button")
                            ) {
                                Text("Generate EC P-256")
                            }
                            OutlinedButton(
                                onClick = {
                                    sshBusy = true
                                    scope.launch {
                                        val generated = withContext(Dispatchers.Default) {
                                            SshKeyGenerator.generateKeyPair(SshKeyAlgorithm.RSA_4096, sshCommentInput)
                                        }
                                        sshKeypair = generated
                                        sshBusy = false
                                    }
                                },
                                enabled = !sshBusy,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("gen_ssh_rsa_button")
                            ) {
                                Text("Generate RSA-4096")
                            }
                        }
                        sshKeypair?.let { kp ->
                            KeyValueRow("SHA-256 Fingerprint", kp.sha256Fingerprint, monoValue = true)
                            CopyableMonoBlock(
                                label = "OpenSSH Public Key (${kp.algorithm})",
                                value = kp.publicKeyOpenSsh,
                                testTag = "ssh_public_key_block",
                                maxLines = 4
                            )
                            CopyableMonoBlock(
                                label = "PKCS#8 Private Key PEM (Keep Confidential)",
                                value = kp.privateKeyPemPkcs8,
                                testTag = "ssh_private_key_block",
                                maxLines = 6
                            )
                        }
                    }
                }
            }
        }
    }
}
