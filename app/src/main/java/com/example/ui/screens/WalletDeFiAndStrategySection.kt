package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddLink
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.components.CopyableMonoBlock
import com.example.ui.components.KeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoreLensTheme
import com.example.ui.theme.MonoTextStyle
import com.example.ui.viewmodel.WalletUiState
import com.example.ui.viewmodel.WalletViewModel
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WalletDeFiAndStrategySection(
    uiState: WalletUiState,
    viewModel: WalletViewModel
) {
    val ext = CoreLensTheme.extendedColors

    var stripeAmountInput by remember { mutableStateOf("25.00") }
    var stripeCurrencyInput by remember { mutableStateOf("usd") }
    var stripeDescInput by remember { mutableStateOf("CoreLens Live Settlement") }

    val evmDestChains = remember {
        listOf(
            1L to "Ethereum",
            137L to "Polygon",
            42161L to "Arbitrum",
            8453L to "Base",
            56L to "BSC",
            43114L to "Avalanche"
        )
    }
    var bridgeToChainId by remember { mutableLongStateOf(137L) }
    var bridgeFromSymbol by remember { mutableStateOf("ETH") }
    var bridgeToSymbol by remember { mutableStateOf("USDC") }
    var bridgeAmountInput by remember { mutableStateOf("0.02") }

    val futuresPairs = remember { listOf("BTC-USD-SWAP", "ETH-USD-SWAP", "SOL-USD-SWAP") }
    val riskTiers = remember { listOf("CONSERVATIVE", "BALANCED", "AGGRESSIVE") }
    var selectedInstId by remember { mutableStateOf("BTC-USD-SWAP") }
    var strategyCapitalInput by remember { mutableStateOf("1000") }
    var selectedRiskTier by remember { mutableStateOf("BALANCED") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Live Stripe Payment Rails Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionHeader(
                    title = "Stripe Live Payments & Payouts",
                    subtitle = "api.stripe.com/v1 · Live balance, PaymentIntent deposits & bank payouts",
                    icon = Icons.Outlined.CreditCard
                )
                uiState.stripeMessage?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = ext.valid)
                }
                uiState.stripeError?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                uiState.stripeBalance?.let { bal ->
                    KeyValueRow("Stripe Mode", if (bal.livemode) "Live" else "Restricted", monoValue = true)
                    KeyValueRow("Available", bal.summary, monoValue = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stripeAmountInput,
                        onValueChange = { stripeAmountInput = it },
                        label = { Text("Amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        textStyle = MonoTextStyle,
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("stripe_amount_input")
                    )
                    OutlinedTextField(
                        value = stripeCurrencyInput,
                        onValueChange = { stripeCurrencyInput = it },
                        label = { Text("Currency") },
                        singleLine = true,
                        textStyle = MonoTextStyle,
                        modifier = Modifier.weight(0.7f)
                    )
                }
                OutlinedTextField(
                    value = stripeDescInput,
                    onValueChange = { stripeDescInput = it },
                    label = { Text("Settlement Description") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.refreshStripeLiveBalance() },
                        enabled = !uiState.stripeLoading,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("stripe_balance_button")
                    ) {
                        Text(if (uiState.stripeLoading) "Syncing…" else "Fetch Live Balance")
                    }
                    Button(
                        onClick = { viewModel.createStripeDepositIntent(stripeAmountInput, stripeCurrencyInput, stripeDescInput) },
                        enabled = !uiState.stripeLoading,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("stripe_deposit_button")
                    ) {
                        Text("Create Deposit Intent")
                    }
                    OutlinedButton(
                        onClick = { viewModel.createStripePayout(stripeAmountInput, stripeCurrencyInput, stripeDescInput) },
                        enabled = !uiState.stripeLoading,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("stripe_payout_button")
                    ) {
                        Text("Bank Payout")
                    }
                }
            }
        }

        // 2. LI.FI Cross-Chain Bridge, Lido & Solana Staking Telemetry
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionHeader(
                    title = "Cross-Chain Bridge (LI.FI) & Staking APR",
                    subtitle = "Live li.quest routing, Lido stETH 7D SMA APR & Solana Mainnet-Beta validators",
                    icon = Icons.Outlined.Hub
                )
                uiState.defiStatus?.let { st ->
                    Text(st, style = MaterialTheme.typography.bodySmall, color = ext.valid)
                }
                uiState.defiError?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                Text("Destination EVM Chain", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    evmDestChains.forEach { (id, label) ->
                        FilterChip(
                            selected = bridgeToChainId == id,
                            onClick = { bridgeToChainId = id },
                            label = { Text(label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bridgeFromSymbol,
                        onValueChange = { bridgeFromSymbol = it },
                        label = { Text("From") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                    OutlinedTextField(
                        value = bridgeToSymbol,
                        onValueChange = { bridgeToSymbol = it },
                        label = { Text("To") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                    OutlinedTextField(
                        value = bridgeAmountInput,
                        onValueChange = { bridgeAmountInput = it },
                        label = { Text("Amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.fetchBridgeQuote(bridgeToChainId, bridgeFromSymbol, bridgeToSymbol, bridgeAmountInput)
                        },
                        enabled = !uiState.defiLoading,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("lifi_bridge_quote_button")
                    ) {
                        Text("Quote Bridge Route")
                    }
                    OutlinedButton(
                        onClick = { viewModel.refreshStakingAndFuturesTelemetry(selectedInstId) },
                        enabled = !uiState.defiLoading,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("refresh_staking_futures_button")
                    ) {
                        Text("Refresh Staking & Futures")
                    }
                }

                uiState.bridgeQuote?.let { bq ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    KeyValueRow("Bridge Tool", bq.toolName, monoValue = true)
                    KeyValueRow("Est. Output", "${bq.estimatedToAmountDisplay} ${bq.toSymbol}", monoValue = true)
                    KeyValueRow("Gas / ETA", "$${bq.gasCostUsd} USD · ${bq.executionDurationSec}s", monoValue = true)
                    CopyableMonoBlock(label = "Bridge Router", value = bq.routerTo, testTag = "bridge_router_addr")
                }

                uiState.lidoStaking?.let { lido ->
                    KeyValueRow("Lido Ethereum", lido.summary, monoValue = true)
                }
                uiState.solanaStaking?.let { sol ->
                    KeyValueRow("Solana Validators", sol.summary, monoValue = true)
                }
            }
        }

        // 3. AI Strategy Permutation & Yield Autopilot (Futures Telemetry + Gemini AI)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionHeader(
                    title = "AI Strategy Permutation & Yield Autopilot",
                    subtitle = "OKX live perpetual mark telemetry, directional permutations & Gemini AI insights",
                    icon = Icons.AutoMirrored.Outlined.TrendingUp
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    futuresPairs.forEach { pair ->
                        FilterChip(
                            selected = selectedInstId == pair,
                            onClick = { selectedInstId = pair },
                            label = { Text(pair) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    riskTiers.forEach { tier ->
                        FilterChip(
                            selected = selectedRiskTier == tier,
                            onClick = { selectedRiskTier = tier },
                            label = { Text(tier) }
                        )
                    }
                }
                OutlinedTextField(
                    value = strategyCapitalInput,
                    onValueChange = { strategyCapitalInput = it },
                    label = { Text("Strategy Allocation Capital (USD)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    textStyle = MonoTextStyle,
                    modifier = Modifier.fillMaxWidth()
                )
                uiState.futuresTicker?.let { ft ->
                    KeyValueRow(
                        ft.instId,
                        "$${String.format(Locale.US, "%.2f", ft.lastPrice)} (${String.format(Locale.US, "%+.2f%%", ft.change24hPct)} 24h)",
                        monoValue = true
                    )
                }
                Button(
                    onClick = {
                        viewModel.runStrategyPermutationsAndAi(selectedInstId, strategyCapitalInput, selectedRiskTier)
                    },
                    enabled = !uiState.defiLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("run_strategy_permutations_button")
                ) {
                    if (uiState.defiLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("Run Permutations & Gemini AI Analysis")
                }

                uiState.aiStrategyAdvice?.let { advice ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Gemini AI Portfolio Note", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(advice, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                uiState.strategyPermutations.forEach { perm ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(perm.strategyName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                StatusPill(
                                    label = perm.direction.label,
                                    color = ext.valid,
                                    containerColor = ext.valid.copy(alpha = 0.14f)
                                )
                            }
                            KeyValueRow(
                                "Proj. Yield / Max DD",
                                "${String.format(Locale.US, "%.2f%%", perm.projectedAnnualYieldPct)} / ${String.format(Locale.US, "%.2f%%", perm.maxEstimatedDrawdownPct)}",
                                monoValue = true
                            )
                            KeyValueRow(
                                "Entry / TP / SL",
                                "$${String.format(Locale.US, "%.2f", perm.entryPrice)} / $${String.format(Locale.US, "%.2f", perm.takeProfitPrice)} / $${String.format(Locale.US, "%.2f", perm.stopLossPrice)}",
                                monoValue = true
                            )
                            Text(perm.rationale, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(
                                onClick = { viewModel.saveStrategyAsAlgoFlow(perm) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Text("Save Strategy to AlgoFlows")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WalletCustomConnectorsCard(
    uiState: WalletUiState,
    viewModel: WalletViewModel
) {
    val ext = CoreLensTheme.extendedColors
    val connectorTypes = remember { listOf("WALLET", "DAPP", "WEBHOOK", "RPC_SERVER", "API_SERVICE") }
    var nameInput by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("WALLET") }
    var endpointInput by remember { mutableStateOf("") }
    var chainInput by remember { mutableStateOf("Ethereum") }
    var headerNameInput by remember { mutableStateOf("") }
    var headerValueInput by remember { mutableStateOf("") }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionHeader(
                title = "3rd-Party Wallets, dApps & Custom Connectors",
                subtitle = "Bind external wallets, dApp routers, custom webhooks & servers (auth secrets stay on-device)",
                icon = Icons.Outlined.AddLink
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                connectorTypes.forEach { t ->
                    FilterChip(
                        selected = selectedType == t,
                        onClick = { selectedType = t },
                        label = { Text(t) }
                    )
                }
            }
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                label = { Text("Connector Label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("custom_connector_name_input")
            )
            OutlinedTextField(
                value = endpointInput,
                onValueChange = { endpointInput = it },
                label = { Text("Wallet Address, HTTPS URL, Webhook, or Server") },
                singleLine = true,
                textStyle = MonoTextStyle,
                modifier = Modifier.fillMaxWidth().testTag("custom_connector_endpoint_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = chainInput,
                    onValueChange = { chainInput = it },
                    label = { Text("Chain / Network") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = headerNameInput,
                    onValueChange = { headerNameInput = it },
                    label = { Text("Auth Header (Opt.)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = headerValueInput,
                onValueChange = { headerValueInput = it },
                label = { Text("Local Auth Header Secret (Never Uploaded to Cloud)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    viewModel.addCustomConnector(
                        name = nameInput,
                        connectorType = selectedType,
                        endpointOrAddress = endpointInput,
                        authHeaderName = headerNameInput,
                        authHeaderValue = headerValueInput,
                        chainOrNetwork = chainInput
                    )
                    nameInput = ""
                    endpointInput = ""
                    headerValueInput = ""
                },
                enabled = nameInput.isNotBlank() && endpointInput.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("add_custom_connector_button")
            ) {
                Text("Add 3rd-Party Connector")
            }

            if (uiState.customConnectors.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Saved Custom Connectors (${uiState.customConnectors.size})", style = MaterialTheme.typography.labelLarge)
                uiState.customConnectors.forEach { conn ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${conn.name} (${conn.connectorType})", style = MaterialTheme.typography.titleSmall)
                                Text(conn.endpointOrAddress, style = MonoTextStyle)
                                Text(
                                    text = "${conn.chainOrNetwork} · ${conn.statusLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.valid
                                )
                            }
                            IconButton(
                                onClick = { viewModel.deleteCustomConnector(conn.id) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Connector")
                            }
                        }
                    }
                }
            }
        }
    }
}
