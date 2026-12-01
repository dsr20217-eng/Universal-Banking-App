package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.FinancialUnit
import com.example.core.wallet.WalletNetwork
import com.example.ui.components.CopyableMonoBlock
import com.example.ui.components.KeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CoreLensTheme
import com.example.ui.theme.MonoTextStyle
import com.example.ui.viewmodel.WalletUiState
import com.example.ui.viewmodel.WalletViewModel

@Composable
fun WalletTradeSection(
    uiState: WalletUiState,
    viewModel: WalletViewModel
) {
    val activeWallet = uiState.activeWallet
    val network = activeWallet?.let { WalletNetwork.fromId(it.networkId) } ?: WalletNetwork.BTC_MAINNET
    val fiatUnits = remember { FinancialUnit.fiatUnits() }
    val tradeCryptoSymbols = remember {
        listOf("BTC", "ETH", "SOL", "BNB", "MATIC", "AVAX", "LTC", "DOGE", "XRP", "USDC", "USDT")
    }

    var side by remember { mutableStateOf("BUY") }
    var selectedCrypto by remember(network.ticker) { mutableStateOf(network.ticker.replace("tBTC", "BTC").replace("SepETH", "ETH")) }
    var selectedFiat by remember { mutableStateOf("USD") }
    var spotAmountInput by remember { mutableStateOf("0.01") }
    var legalNameInput by remember { mutableStateOf("CoreLens Account Holder") }
    var sellDestAddress by remember { mutableStateOf("") }
    var settleViaPlaidCredit by remember { mutableStateOf(true) }

    val dexTokens = remember(network.id) {
        val native = when (network.evmChainId) {
            137L -> "MATIC"
            56L -> "BNB"
            43114L -> "AVAX"
            else -> "ETH"
        }
        listOf(native, "USDC", "USDT", "WBTC", "DAI")
    }
    var srcToken by remember(network.id) { mutableStateOf(dexTokens.first()) }
    var destToken by remember(network.id) { mutableStateOf("USDC") }
    var swapAmountInput by remember { mutableStateOf("0.05") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Status & Errors banner for live trade
        uiState.tradeStatusMessage?.let { msg ->
            Surface(
                shape = MaterialTheme.shapes.small,
                color = CoreLensTheme.extendedColors.valid.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, CoreLensTheme.extendedColors.valid)
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = CoreLensTheme.extendedColors.valid,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        uiState.tradeError?.let { err ->
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
            ) {
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Card 1: Live Buy / Sell (Coinbase Spot + Plaid Production ACH + On-Chain Broadcast)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(
                    title = "Live Buy & Sell (Coinbase + Plaid ACH)",
                    subtitle = "Live Coinbase Exchange quotes settled with Plaid Production ACH & on-chain signing",
                    icon = Icons.Outlined.CandlestickChart
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("BUY", "SELL").forEach { s ->
                        FilterChip(
                            selected = side == s,
                            onClick = { side = s },
                            label = { Text(if (s == "BUY") "Buy Crypto" else "Sell Crypto") },
                            modifier = Modifier.testTag("trade_side_${s.lowercase()}")
                        )
                    }
                }

                if (side == "BUY") {
                    Text("Crypto Asset", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tradeCryptoSymbols.forEach { sym ->
                            FilterChip(
                                selected = selectedCrypto == sym,
                                onClick = { selectedCrypto = sym },
                                label = { Text(sym) }
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Selling from active wallet: ${activeWallet?.name ?: "None"} (${network.ticker})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Text("Settlement / Quote Fiat (24 Global Currencies)", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    fiatUnits.forEach { fiat ->
                        FilterChip(
                            selected = selectedFiat == fiat.code,
                            onClick = { selectedFiat = fiat.code },
                            label = { Text(fiat.code) }
                        )
                    }
                }

                OutlinedTextField(
                    value = spotAmountInput,
                    onValueChange = { spotAmountInput = it },
                    label = {
                        Text(
                            if (side == "BUY") "Amount ($selectedCrypto)" else "Sell Amount (${network.ticker})"
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    textStyle = MonoTextStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trade_amount_input")
                )

                if (side == "SELL") {
                    OutlinedTextField(
                        value = sellDestAddress,
                        onValueChange = { sellDestAddress = it },
                        label = { Text("Settlement Deposit / Counterparty Address (${network.ticker})") },
                        singleLine = true,
                        textStyle = MonoTextStyle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("trade_sell_destination_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Plaid ACH Credit Payout", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Also trigger Plaid Production /transfer/create credit to linked bank",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settleViaPlaidCredit,
                            onCheckedChange = { settleViaPlaidCredit = it }
                        )
                    }
                }

                OutlinedTextField(
                    value = legalNameInput,
                    onValueChange = { legalNameInput = it },
                    label = { Text("ACH Account Holder Legal Name (Plaid Transfer)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val sym = if (side == "BUY") selectedCrypto else network.ticker
                            viewModel.fetchCoinbaseSpotQuote(sym, selectedFiat, side, spotAmountInput)
                        },
                        enabled = !uiState.isTrading,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("fetch_spot_quote_button")
                    ) {
                        Text("Live Quote")
                    }
                    Button(
                        onClick = {
                            if (side == "BUY") {
                                viewModel.executeLiveBuyOrder(
                                    cryptoSymbol = selectedCrypto,
                                    fiatCode = selectedFiat,
                                    cryptoAmountText = spotAmountInput,
                                    legalName = legalNameInput
                                )
                            } else {
                                viewModel.executeLiveSellOrder(
                                    cryptoAmountText = spotAmountInput,
                                    destinationAddress = sellDestAddress,
                                    fiatCode = selectedFiat,
                                    settleViaPlaidAch = settleViaPlaidCredit,
                                    legalName = legalNameInput
                                )
                            }
                        },
                        enabled = !uiState.isTrading,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("execute_live_trade_button")
                    ) {
                        if (uiState.isTrading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text(if (side == "BUY") "Buy via Plaid" else "Broadcast Sell")
                        }
                    }
                }

                uiState.spotQuote?.let { q ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    KeyValueRow("Source", q.source, monoValue = true)
                    KeyValueRow("Unit Price", "${q.unitPriceFiat} ${q.fiatCode}", monoValue = true)
                    KeyValueRow("Total (${q.side})", "${q.outputAmount} ${q.fiatCode}", monoValue = true)
                }
            }
        }

        // Card 2: Live On-Chain EVM DEX Swap (ParaSwap v5 / 0x Swap API v2)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(
                    title = "Live On-Chain DEX Swap",
                    subtitle = "ParaSwap v5 & 0x v2 routing with real EIP-155 ECDSA signing & broadcast",
                    icon = Icons.Outlined.SwapHoriz
                )

                if (!network.isEvm || network == WalletNetwork.ETH_SEPOLIA) {
                    Text(
                        text = "Select an EVM Mainnet wallet (Ethereum, Polygon, Arbitrum, Base, BSC, or Avalanche) above to route live DEX swaps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Chain: ${network.displayName} (chainId=${network.evmChainId})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Text("From Token", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        dexTokens.forEach { sym ->
                            FilterChip(
                                selected = srcToken == sym,
                                onClick = { srcToken = sym },
                                label = { Text(sym) }
                            )
                        }
                    }

                    Text("To Token", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        dexTokens.forEach { sym ->
                            FilterChip(
                                selected = destToken == sym,
                                onClick = { destToken = sym },
                                label = { Text(sym) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = swapAmountInput,
                        onValueChange = { swapAmountInput = it },
                        label = { Text("Swap Amount ($srcToken)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        textStyle = MonoTextStyle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dex_swap_amount_input")
                    )

                    Button(
                        onClick = { viewModel.fetchDexSwapQuote(srcToken, destToken, swapAmountInput) },
                        enabled = !uiState.isTrading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("fetch_dex_quote_button")
                    ) {
                        Text(if (uiState.isTrading) "Routing DEX Liquidity…" else "Get Live DEX Swap Quote")
                    }

                    uiState.dexSwapQuote?.let { swap ->
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        KeyValueRow("Aggregator", swap.provider, monoValue = true)
                        KeyValueRow("Est. Output", "${swap.destAmountDisplay} ${swap.destSymbol}", monoValue = true)
                        KeyValueRow("Est. Gas", "${swap.gasEstimate} units", monoValue = true)
                        CopyableMonoBlock(
                            label = "Router Contract",
                            value = swap.routerTo,
                            testTag = "dex_router_address"
                        )
                        Button(
                            onClick = { viewModel.executeDexSwap() },
                            enabled = !uiState.isTrading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("execute_dex_swap_button")
                        ) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (swap.needsApproval) {
                                    "Approve & Broadcast Swap"
                                } else {
                                    "Sign & Broadcast Swap"
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
