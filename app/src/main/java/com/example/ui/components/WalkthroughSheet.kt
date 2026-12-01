package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.CoreLensEnvironmentPreset
import com.example.core.EndpointConfiguration
import com.example.core.EnvironmentProfiles
import com.example.core.PreconfiguredRpcScript
import com.example.ui.theme.CoreLensTheme
import com.example.ui.theme.MonoTextStyle
import com.example.ui.viewmodel.NodeUiState
import com.example.ui.viewmodel.PortfolioMarketUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WalkthroughDialog(
    nodeState: NodeUiState,
    marketState: PortfolioMarketUiState,
    onApplyPreset: (CoreLensEnvironmentPreset) -> Unit,
    onSaveRpcEndpoint: (host: String, port: String, username: String, password: String, autoAuth: Boolean) -> Unit,
    onAutopilotAll: () -> Unit,
    onOpenJsonEditor: () -> Unit,
    onRunScript: (PreconfiguredRpcScript) -> Unit,
    onCreateLiveWallet: () -> Unit,
    onProbePlaidLive: () -> Unit,
    onSyncMarketOracle: () -> Unit,
    onJumpToMarketCalculator: () -> Unit,
    onJumpToFlows: () -> Unit,
    onJumpToCodec: () -> Unit,
    onCompleteWalkthrough: () -> Unit,
    onDismiss: () -> Unit
) {
    val totalSteps = 6
    var currentStep by remember { mutableIntStateOf(0) }

    var hostInput by remember(nodeState.config.hostUrl) { mutableStateOf(nodeState.config.hostUrl) }
    var portInput by remember(nodeState.config.port) { mutableStateOf(nodeState.config.port.toString()) }
    var userInput by remember(nodeState.config.username) { mutableStateOf(nodeState.config.username) }
    var passInput by remember(nodeState.config.password) { mutableStateOf(nodeState.config.password) }
    var autoAuthEnabled by remember(nodeState.config.autopilotAutoAuth) { mutableStateOf(nodeState.config.autopilotAutoAuth) }
    var endpointSavedFeedback by remember { mutableStateOf<String?>(null) }

    val secrets = remember(currentStep) { EndpointConfiguration.currentSecrets() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 660.dp)
                .testTag("walkthrough_dialog"),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CoreLens Live Workstation Guide",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Step ${currentStep + 1} of $totalSteps · Live Networks & Banking",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("walkthrough_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close walkthrough")
                    }
                }

                LinearProgressIndicator(
                    progress = { (currentStep + 1).toFloat() / totalSteps.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (currentStep) {
                        0 -> {
                            WalkthroughBannerCard(
                                icon = Icons.Outlined.RocketLaunch,
                                title = "What CoreLens Does (Live Production)",
                                subtitle = "Unified multi-chain HD wallet vault, live DEX swaps, Coinbase + Plaid Production ACH Buy/Sell, live crypto/fiat validators, and node RPC workstation."
                            )
                            WalkthroughFeatureRow("1. Node & Live Relays", "Connect to Bitcoin Core mainnet RPC, Ethereum, Polygon, Arbitrum, Base, BSC, Avalanche, Litecoin, Dogecoin, Solana, XRPL, and Plaid Production.")
                            WalkthroughFeatureRow("2. Live Multi-Chain Wallet & Buy/Sell/Swap", "Generate/import BIP-39/84 HD vaults & keys encrypted in Android Keystore AES-256-GCM, send native & ERC-20 tokens, swap via ParaSwap/0x, and buy/sell via Coinbase + Plaid ACH.")
                            WalkthroughFeatureRow("3. Live Validators & All-Currency Converter", "Verify addresses on-chain, validate IBAN MOD-97 / ABA / SWIFT / UK Sort Codes, and convert across 14 crypto/stablecoins & 24 global fiat currencies.")
                            WalkthroughFeatureRow("4. AlgoFlows & Codecs", "Run local automated pipelines over live spot prices, inspect raw SegWit hex transactions, and route webhook alerts.")
                        }

                        1 -> {
                            WalkthroughBannerCard(
                                icon = Icons.Outlined.Hub,
                                title = "Step 2: Configure Node RPC & Autopilot Auth",
                                subtitle = "Pick a live network preset and set credentials. Autopilot Auto-Auth uses RPC_USERNAME / RPC_PASSWORD from AI Studio Secrets."
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                EnvironmentProfiles.presets.forEach { preset ->
                                    FilterChip(
                                        selected = nodeState.activeEnvironmentId == preset.id,
                                        onClick = {
                                            onApplyPreset(preset)
                                            hostInput = preset.rpcHost
                                            portInput = preset.rpcPort.toString()
                                        },
                                        label = { Text(preset.title) },
                                        modifier = Modifier.testTag("walkthrough_preset_${preset.id}")
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = hostInput,
                                onValueChange = { hostInput = it },
                                label = { Text("RPC Host URL") },
                                singleLine = true,
                                textStyle = MonoTextStyle,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("walkthrough_rpc_host")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = portInput,
                                    onValueChange = { portInput = it },
                                    label = { Text("Port") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = MonoTextStyle,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = userInput,
                                    onValueChange = { userInput = it },
                                    label = { Text("RPC Username") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .testTag("walkthrough_rpc_user")
                                )
                            }
                            OutlinedTextField(
                                value = passInput,
                                onValueChange = { passInput = it },
                                label = { Text("RPC Password (optional if set in Secrets)") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("walkthrough_rpc_password")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Autopilot Auto-Auth", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = if (secrets.rpcUsername != null || secrets.rpcPassword != null) {
                                            "Secrets RPC_USERNAME/RPC_PASSWORD detected."
                                        } else {
                                            "Uses saved credentials or Secrets fallback automatically."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = autoAuthEnabled,
                                    onCheckedChange = { autoAuthEnabled = it },
                                    modifier = Modifier.testTag("walkthrough_auto_auth_switch")
                                )
                            }
                            Button(
                                onClick = {
                                    onSaveRpcEndpoint(hostInput, portInput, userInput, passInput, autoAuthEnabled)
                                    endpointSavedFeedback = "Saved $hostInput:$portInput."
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("walkthrough_save_rpc_button")
                            ) {
                                Text("Save Endpoint & Connect")
                            }
                            endpointSavedFeedback?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = CoreLensTheme.extendedColors.valid)
                            }
                        }

                        2 -> {
                            WalkthroughBannerCard(
                                icon = Icons.Outlined.AutoMode,
                                title = "Step 3: Live Multi-Chain Connectors & JSON RPC",
                                subtitle = "Profile '${nodeState.autopilotConfig.autopilotProfile}' bundles ${nodeState.autopilotConfig.scripts.size} live scripts and ${nodeState.autopilotConfig.connectors.size} live crypto & Plaid Production connectors."
                            )
                            Button(
                                onClick = onAutopilotAll,
                                enabled = !nodeState.isAutopilotRunning,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("walkthrough_autopilot_all_button")
                            ) {
                                if (nodeState.isAutopilotRunning) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Probing All Live Networks…")
                                } else {
                                    Text("Autopilot All Live Connections Now")
                                }
                            }
                            nodeState.autopilotStatusMessage?.let { msg ->
                                Text(msg, style = MaterialTheme.typography.bodySmall, color = CoreLensTheme.extendedColors.valid)
                            }
                            OutlinedButton(
                                onClick = {
                                    onOpenJsonEditor()
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("walkthrough_edit_json_button")
                            ) {
                                Text("Inspect / Edit autopilot_rpc_config.json")
                            }
                            Text(
                                text = "Quick-Launch Preconfigured Live Scripts:",
                                style = MaterialTheme.typography.labelLarge
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                nodeState.autopilotConfig.scripts.take(6).forEach { script ->
                                    FilterChip(
                                        selected = nodeState.activeScriptId == script.id,
                                        onClick = { onRunScript(script) },
                                        label = { Text(script.title) }
                                    )
                                }
                            }
                        }

                        3 -> {
                            WalkthroughBannerCard(
                                icon = Icons.Outlined.AccountBalance,
                                title = "Step 4: Live Wallets, Plaid Production & Oracles",
                                subtitle = "Create a live BIP-39 HD wallet, connect Plaid Production banking, or sync CoinGecko (15 assets), Open FX (24 currencies) & Mempool fees."
                            )
                            Button(
                                onClick = {
                                    onCreateLiveWallet()
                                    onCompleteWalkthrough()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("walkthrough_create_live_wallet_button")
                            ) {
                                Text("Open Live Multi-Chain Wallet Setup")
                            }
                            OutlinedButton(
                                onClick = onProbePlaidLive,
                                enabled = !marketState.isProbingPlaid,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("walkthrough_plaid_live_button")
                            ) {
                                Text(if (marketState.isProbingPlaid) "Probing Plaid Production…" else "Probe Plaid Production Directory")
                            }
                            marketState.plaidLiveStatus?.let {
                                Text(it.message, style = MaterialTheme.typography.bodySmall, color = CoreLensTheme.extendedColors.valid)
                            }
                            marketState.plaidError?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                            OutlinedButton(
                                onClick = onSyncMarketOracle,
                                enabled = !marketState.isRefreshingMarket,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("walkthrough_sync_oracle_button")
                            ) {
                                Text(if (marketState.isRefreshingMarket) "Syncing Oracle…" else "Sync CoinGecko, 24 FX Currencies & Fees")
                            }
                        }

                        4 -> {
                            WalkthroughBannerCard(
                                icon = Icons.Outlined.Calculate,
                                title = "Step 5: All-Currency Converter, Validators & Codecs",
                                subtitle = "Jump directly to the multi-currency converter, crypto/fiat validators, AlgoFlows, or raw transaction codec."
                            )
                            OutlinedButton(
                                onClick = {
                                    onCompleteWalkthrough()
                                    onJumpToMarketCalculator()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("walkthrough_jump_calculator")
                            ) {
                                Icon(Icons.Outlined.Calculate, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Open All-Currency Converter & Live Validators")
                            }
                            OutlinedButton(
                                onClick = {
                                    onCompleteWalkthrough()
                                    onJumpToFlows()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("walkthrough_jump_flows")
                            ) {
                                Icon(Icons.Outlined.AutoMode, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Open AlgoFlows Automation Pipelines")
                            }
                            OutlinedButton(
                                onClick = {
                                    onCompleteWalkthrough()
                                    onJumpToCodec()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("walkthrough_jump_codec")
                            ) {
                                Icon(Icons.Outlined.Code, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Open Offline Codec & Tx Hex Inspector")
                            }
                        }

                        else -> {
                            WalkthroughBannerCard(
                                icon = Icons.Outlined.Key,
                                title = "Step 6: AI Studio Secrets Readiness",
                                subtitle = "Configure production API credentials in the Secrets panel in AI Studio. Never place keys in local.properties."
                            )
                            SecretReadinessRow("PLAID_CLIENT_ID", secrets.plaidClientId != null, "Plaid Production client_id")
                            SecretReadinessRow("PLAID_SECRET", secrets.plaidSecret != null, "Plaid Production secret")
                            SecretReadinessRow("PLAID_ACCESS_TOKEN", secrets.plaidAccessToken != null, "Optional pre-linked Plaid Production access_token")
                            SecretReadinessRow("ZEROX_API_KEY", secrets.zeroxApiKey != null, "0x Swap v2 API key (ParaSwap v5 runs fallback)")
                            SecretReadinessRow("MAGIC_API_KEY", secrets.magicApiKey != null, "Magic RPC X-Magic-API-Key & Bearer")
                            SecretReadinessRow("COINGECKO_API_KEY", secrets.coingeckoApiKey != null, "CoinGecko Demo/Pro header")
                            SecretReadinessRow("RPC_USERNAME", secrets.rpcUsername != null, "Autopilot BasicAuth username")
                            SecretReadinessRow("RPC_PASSWORD", secrets.rpcPassword != null, "Autopilot BasicAuth password")
                            SecretReadinessRow("RPC_ENDPOINT_API_KEY", secrets.rpcEndpointApiKey != null, "Custom RPC X-API-Key header")

                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Text(
                                        text = "You can reopen this Guide anytime from the Node screen.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Footer Navigation
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentStep > 0) {
                        TextButton(
                            onClick = { currentStep-- },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("walkthrough_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous step")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Back")
                        }
                    } else {
                        TextButton(
                            onClick = onCompleteWalkthrough,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("walkthrough_skip_button")
                        ) {
                            Text("Skip Tour")
                        }
                    }

                    if (currentStep < totalSteps - 1) {
                        Button(
                            onClick = { currentStep++ },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("walkthrough_next_button")
                        ) {
                            Text("Next")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next step")
                        }
                    } else {
                        Button(
                            onClick = onCompleteWalkthrough,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("walkthrough_finish_button")
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = "Finish walkthrough")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Finish Tour")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalkthroughBannerCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WalkthroughFeatureRow(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SecretReadinessRow(keyName: String, isConfigured: Boolean, purpose: String) {
    val ext = CoreLensTheme.extendedColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(keyName, style = MonoTextStyle, color = MaterialTheme.colorScheme.onSurface)
            Text(purpose, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        StatusPill(
            label = if (isConfigured) "Configured" else "Unset",
            color = if (isConfigured) ext.valid else MaterialTheme.colorScheme.onSurfaceVariant,
            containerColor = if (isConfigured) ext.valid.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh
        )
    }
}
