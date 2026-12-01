package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.FinancialUnit
import com.example.core.FinancialUnitConverter
import com.example.data.local.MarketQuoteEntity
import com.example.data.local.WatchAddressEntity
import com.example.ui.components.CopyableMonoBlock
import com.example.ui.components.KeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TelemetryMetricCard
import com.example.ui.theme.CoreLensTheme
import com.example.ui.theme.MonoTextStyle
import com.example.ui.viewmodel.MarketPortfolioTab
import com.example.ui.viewmodel.PortfolioMarketUiState
import com.example.ui.viewmodel.PortfolioMarketViewModel
import com.example.ui.viewmodel.WatchAddressDraft
import java.math.BigDecimal
import java.util.Locale

@Composable
fun MarketPortfolioScreen(
    uiState: PortfolioMarketUiState,
    viewModel: PortfolioMarketViewModel,
    onInspectAddressInCodec: (String) -> Unit,
    modifier: Modifier = Modifier
) {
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
                    title = "Watchlists & Market Oracle",
                    subtitle = "Read-only public address portfolio, CoinGecko spot quotes, Open FX & mempool fees",
                    icon = Icons.Outlined.CandlestickChart
                )
            }

            item {
                ComplianceDisclosureBanner()
            }

            item {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("market_portfolio_tab_row")
                ) {
                    MarketPortfolioTab.entries.forEachIndexed { idx, tab ->
                        SegmentedButton(
                            selected = uiState.activeTab == tab,
                            onClick = { viewModel.selectTab(tab) },
                            shape = SegmentedButtonDefaults.itemShape(idx, MarketPortfolioTab.entries.size),
                            modifier = Modifier.testTag("market_tab_${tab.name.lowercase()}")
                        ) {
                            Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            when (uiState.activeTab) {
                MarketPortfolioTab.WATCHLIST -> {
                    item {
                        WatchlistSummaryCard(uiState = uiState, onAddClick = { viewModel.openAddWatchAddress() })
                    }
                    item {
                        LiveWatchlistAndPlaidCard(
                            uiState = uiState,
                            onOpenConverter = { viewModel.openConverterView() },
                            onConnectPlaidLive = { viewModel.probePlaidLiveDirectory() }
                        )
                    }
                    if (uiState.watchAddresses.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("No Watch-Only Addresses Saved", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Add any public Bitcoin (bc1/1/3/tb1), EVM (0x...), Litecoin, Dogecoin, Solana, or XRP address to verify its checksum and query live mainnet balances.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(uiState.watchAddresses, key = { it.id }) { item ->
                            WatchAddressCard(
                                entity = item,
                                isQuerying = item.id in uiState.queryingWatchIds,
                                btcUsd = uiState.marketQuotes.find { it.symbol == "BTC" }?.priceUsd,
                                fxRate = uiState.fxRatesPerUsd[uiState.preferredFiat] ?: 1.0,
                                fiatCode = uiState.preferredFiat,
                                onRefreshBalance = { viewModel.queryWatchAddressBalance(item) },
                                onInspectCodec = { onInspectAddressInCodec(item.address) },
                                onEdit = { viewModel.openEditWatchAddress(item) },
                                onDelete = { viewModel.deleteWatchAddress(item.id) }
                            )
                        }
                    }
                }

                MarketPortfolioTab.MARKET -> {
                    item {
                        MarketRefreshCard(uiState = uiState, viewModel = viewModel)
                    }
                    val selectedQuote = uiState.marketQuotes.find { it.coinId == uiState.selectedCoinId }
                    if (selectedQuote != null) {
                        item {
                            SparklineSpotlightCard(
                                quote = selectedQuote,
                                fiatCode = uiState.preferredFiat,
                                fxRate = uiState.fxRatesPerUsd[uiState.preferredFiat] ?: 1.0
                            )
                        }
                    }
                    if (uiState.marketQuotes.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("No Cached Market Quotes Yet", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Tap Sync Live Oracle above to fetch real-time crypto spot quotes (CoinGecko), fiat FX rates, and mempool.space recommended fees into Room.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(uiState.marketQuotes, key = { it.coinId }) { quote ->
                            MarketQuoteRowCard(
                                quote = quote,
                                selected = quote.coinId == uiState.selectedCoinId,
                                fiatCode = uiState.preferredFiat,
                                fxRate = uiState.fxRatesPerUsd[uiState.preferredFiat] ?: 1.0,
                                onSelect = { viewModel.selectCoin(quote.coinId) }
                            )
                        }
                    }
                }

                MarketPortfolioTab.CALCULATOR -> {
                    item {
                        FeesAndFxCalculatorSection(uiState = uiState, viewModel = viewModel)
                    }
                }
            }
        }
    }

    val draft = uiState.watchEditorDraft
    if (draft != null) {
        WatchAddressEditorDialog(
            draft = draft,
            errorMessage = uiState.watchEditorError,
            onUpdate = viewModel::updateWatchDraft,
            onDismiss = viewModel::dismissWatchEditor,
            onSave = viewModel::saveWatchDraft
        )
    }
}

@Composable
private fun ComplianceDisclosureBanner() {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = "Watch-only compliance notice",
                tint = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = stringResource(id = R.string.creator_compliance_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun WatchlistSummaryCard(
    uiState: PortfolioMarketUiState,
    onAddClick: () -> Unit
) {
    val totalSats = uiState.watchAddresses
        .filter { it.ticker.equals("BTC", ignoreCase = true) }
        .sumOf { it.confirmedSatoshis }
    val totalBtcBd = FinancialUnitConverter.satoshisToBtc(totalSats)
    val btcUsd = uiState.marketQuotes.find { it.symbol == "BTC" }?.priceUsd ?: 0.0
    val fxRate = uiState.fxRatesPerUsd[uiState.preferredFiat] ?: 1.0
    val estFiatBd = FinancialUnitConverter.satoshisToFiat(totalSats, btcUsd, fxRate)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TelemetryMetricCard(
                title = "Tracked BTC",
                value = FinancialUnitConverter.formatAmount(totalBtcBd, FinancialUnit.BTC, includeUnitSuffix = false),
                caption = "${uiState.watchAddresses.size} watch address(es)",
                accentColor = MaterialTheme.colorScheme.primary,
                icon = Icons.Outlined.AccountBalanceWallet,
                modifier = Modifier.weight(1f)
            )
            TelemetryMetricCard(
                title = "Est. Value (${uiState.preferredFiat})",
                value = if (btcUsd > 0.0) estFiatBd.toPlainString() else "Sync Oracle",
                caption = if (btcUsd > 0.0) "BTC @ ${String.format(Locale.US, "%.0f", btcUsd * fxRate)} ${uiState.preferredFiat}" else "No cached quote",
                accentColor = CoreLensTheme.extendedColors.valid,
                icon = Icons.Outlined.CandlestickChart,
                modifier = Modifier.weight(1f)
            )
        }
        Button(
            onClick = onAddClick,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("add_watch_address_button")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add watch-only address")
            Spacer(modifier = Modifier.width(8.dp))
            Text("Add Public Watch-Only Address")
        }
    }
}

@Composable
private fun LiveWatchlistAndPlaidCard(
    uiState: PortfolioMarketUiState,
    onOpenConverter: () -> Unit,
    onConnectPlaidLive: () -> Unit
) {
    val ext = CoreLensTheme.extendedColors
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionHeader(
                title = "Live Conversion & Plaid Production",
                subtitle = "24 ISO-4217 fiat currencies, multi-chain crypto oracles & live Plaid Production directory",
                icon = Icons.Outlined.AccountBalance
            )
            OutlinedButton(
                onClick = onOpenConverter,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("open_live_converter_button")
            ) {
                Icon(Icons.Outlined.Calculate, contentDescription = "Open multi-currency converter")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open Multi-Currency Unit Converter & Validators")
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        uiState.isProbingPlaid -> "Auto-probing Plaid Production directory…"
                        uiState.plaidLiveStatus != null -> {
                            val status = uiState.plaidLiveStatus
                            status.message + if (status.institutionsSample.isNotEmpty()) {
                                " · ${status.institutionsSample.take(4).joinToString(", ")}"
                            } else ""
                        }
                        uiState.plaidError != null -> uiState.plaidError
                        else -> "Plaid Production directory autopiloted in background."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (uiState.plaidLiveStatus != null) ext.valid else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (uiState.isProbingPlaid) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                }
            }
        }
    }
}

@Composable
private fun WatchAddressCard(
    entity: WatchAddressEntity,
    isQuerying: Boolean,
    btcUsd: Double?,
    fxRate: Double,
    fiatCode: String,
    onRefreshBalance: () -> Unit,
    onInspectCodec: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val ext = CoreLensTheme.extendedColors
    val isBtcLike = entity.ticker.equals("BTC", ignoreCase = true)
    val fiatValuation = if (isBtcLike && btcUsd != null && btcUsd > 0.0) {
        val fiatBd = FinancialUnitConverter.satoshisToFiat(entity.confirmedSatoshis, btcUsd, fxRate)
        "${fiatBd.toPlainString()} $fiatCode"
    } else null

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.testTag("watch_card_${entity.id}")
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
                    Text(entity.label, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${entity.chainName} (${entity.ticker}) · ${entity.formatClassification}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                StatusPill(
                    label = entity.lastObservedBalanceDisplay,
                    color = ext.valid,
                    containerColor = ext.valid.copy(alpha = 0.14f)
                )
            }

            CopyableMonoBlock(
                label = "Public Address",
                value = entity.address,
                testTag = "watch_address_value_${entity.id}"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Tx Count: ${entity.txCount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (fiatValuation != null) {
                    Text(
                        text = "Est: $fiatValuation",
                        style = MonoTextStyle,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (entity.notes.isNotBlank()) {
                Text(
                    text = entity.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onRefreshBalance,
                    enabled = !isQuerying,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("query_watch_${entity.id}")
                ) {
                    if (isQuerying) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Query balance")
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isQuerying) "Syncing…" else "Live Balance")
                }
                OutlinedButton(
                    onClick = onInspectCodec,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("codec_watch_${entity.id}")
                ) {
                    Text("Codec")
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit watch address")
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete watch address", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarketRefreshCard(
    uiState: PortfolioMarketUiState,
    viewModel: PortfolioMarketViewModel
) {
    val fiatChoices = FinancialUnit.fiatUnits().map { it.code }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Display Fiat Currency (24 Global)", style = MaterialTheme.typography.labelLarge)
                uiState.mempoolFees?.tipHeight?.let { tip ->
                    StatusPill(
                        label = "Tip #$tip",
                        color = MaterialTheme.colorScheme.secondary,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                fiatChoices.forEach { code ->
                    FilterChip(
                        selected = uiState.preferredFiat == code,
                        onClick = { viewModel.setPreferredFiat(code) },
                        label = { Text(code) },
                        modifier = Modifier.testTag("fiat_chip_$code")
                    )
                }
            }
            Button(
                onClick = viewModel::refreshLiveMarketOracle,
                enabled = !uiState.isRefreshingMarket,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("refresh_market_oracle_button")
            ) {
                if (uiState.isRefreshingMarket) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Sync Live Market Oracle")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (uiState.isRefreshingMarket) "Syncing Oracles…" else "Sync Live Market & Mempool Oracle")
            }
            uiState.marketStatusMessage?.let { msg ->
                Text(msg, style = MaterialTheme.typography.bodySmall, color = CoreLensTheme.extendedColors.valid)
            }
            uiState.marketError?.let { err ->
                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun SparklineSpotlightCard(
    quote: MarketQuoteEntity,
    fiatCode: String,
    fxRate: Double
) {
    val ext = CoreLensTheme.extendedColors
    val isUp = quote.change24hPct >= 0.0
    val accent = if (isUp) ext.valid else MaterialTheme.colorScheme.error
    val points = quote.sparklineCsv.split(",").mapNotNull { it.toFloatOrNull() }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("${quote.name} (${quote.symbol})", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = String.format(Locale.US, "%.2f %s", quote.priceUsd * fxRate, fiatCode),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                StatusPill(
                    label = String.format(Locale.US, "%+.2f%% (24h)", quote.change24hPct),
                    color = accent,
                    containerColor = accent.copy(alpha = 0.14f)
                )
            }

            if (points.size >= 2) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                ) {
                    val minVal = points.minOrNull() ?: 0f
                    val maxVal = points.maxOrNull() ?: 1f
                    val range = (maxVal - minVal).takeIf { it > 0f } ?: 1f
                    val stepX = size.width / (points.size - 1).coerceAtLeast(1)

                    val strokePath = Path()
                    val fillPath = Path()
                    points.forEachIndexed { idx, value ->
                        val x = idx * stepX
                        val normY = (value - minVal) / range
                        val y = size.height - (normY * (size.height * 0.85f)) - (size.height * 0.075f)
                        if (idx == 0) {
                            strokePath.moveTo(x, y)
                            fillPath.moveTo(x, size.height)
                            fillPath.lineTo(x, y)
                        } else {
                            strokePath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                        if (idx == points.lastIndex) {
                            fillPath.lineTo(x, size.height)
                            fillPath.close()
                        }
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(accent.copy(alpha = 0.28f), Color.Transparent)
                        )
                    )
                    drawPath(
                        path = strokePath,
                        color = accent,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                    val lastY = size.height - (((points.last() - minVal) / range) * (size.height * 0.85f)) - (size.height * 0.075f)
                    drawCircle(color = accent, radius = 5.dp.toPx(), center = Offset(size.width, lastY))
                }
            }

            KeyValueRow("24h Volume", "$${String.format(Locale.US, "%,.0f", quote.volume24hUsd)}", monoValue = true)
            KeyValueRow("Market Cap", "$${String.format(Locale.US, "%,.0f", quote.marketCapUsd)}", monoValue = true)
        }
    }
}

@Composable
private fun MarketQuoteRowCard(
    quote: MarketQuoteEntity,
    selected: Boolean,
    fiatCode: String,
    fxRate: Double,
    onSelect: () -> Unit
) {
    val ext = CoreLensTheme.extendedColors
    val isUp = quote.change24hPct >= 0.0
    val deltaColor = if (isUp) ext.valid else MaterialTheme.colorScheme.error

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("market_quote_${quote.coinId}"),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("${quote.symbol} · ${quote.name}", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "USD $${String.format(Locale.US, "%.4f", quote.priceUsd)}",
                    style = MonoTextStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = String.format(Locale.US, "%.2f %s", quote.priceUsd * fxRate, fiatCode),
                    style = MonoTextStyle.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = String.format(Locale.US, "%+.2f%%", quote.change24hPct),
                    style = MonoTextStyle,
                    color = deltaColor
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeesAndFxCalculatorSection(
    uiState: PortfolioMarketUiState,
    viewModel: PortfolioMarketViewModel
) {
    val liveBtcUsd = uiState.marketQuotes.find { it.symbol == "BTC" }?.priceUsd ?: 0.0
    val manualBtcUsd = FinancialUnitConverter.parseAmount(uiState.converterCustomBtcUsd)?.toDouble() ?: 0.0
    val effectiveBtcUsd = if (manualBtcUsd > 0.0) manualBtcUsd else liveBtcUsd

    val fxRate = uiState.fxRatesPerUsd[uiState.preferredFiat] ?: 1.0
    val preferredFiatUnit = FinancialUnit.fromCode(uiState.preferredFiat)?.takeIf { !it.isCrypto } ?: FinancialUnit.USD

    val conversionResult = FinancialUnitConverter.convertAll(
        amountInput = uiState.converterAmountInput,
        from = uiState.converterFromUnit,
        to = uiState.converterToUnit,
        preferredFiatCode = uiState.preferredFiat,
        btcPriceUsd = effectiveBtcUsd,
        fxRatesPerUsd = uiState.fxRatesPerUsd,
        cryptoPricesUsd = uiState.cryptoPricesUsd
    )

    val amountBtcBd = FinancialUnitConverter.parseAmount(uiState.calcBtcAmount) ?: BigDecimal.ZERO
    val amountSats = FinancialUnitConverter.btcToSatoshis(amountBtcBd).toLong()
    val vbytes = uiState.calcTxVbytes.toIntOrNull()?.coerceAtLeast(1) ?: 140
    val fastSatVb = uiState.mempoolFees?.fastestFeeSatVb ?: 12
    val totalFiat = FinancialUnitConverter.satoshisToFiat(amountSats, effectiveBtcUsd, fxRate)
    val txFeeSats = FinancialUnitConverter.feeSatVbToSatoshis(fastSatVb, vbytes)
    val txFeeBtc = FinancialUnitConverter.satoshisToBtc(txFeeSats)
    val txFeeFiat = FinancialUnitConverter.feeSatVbToFiat(fastSatVb, vbytes, effectiveBtcUsd, fxRate)

    val cryptoChoices = FinancialUnit.cryptoUnits()
    val fiatChoices = FinancialUnit.fiatUnits()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(
                        title = "All-Currency Financial Converter",
                        subtitle = "14 crypto/stablecoins + 24 global ISO-4217 fiat currencies via live CoinGecko & Open FX",
                        icon = Icons.Outlined.Calculate,
                        modifier = Modifier.weight(1f)
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        Triple("1 sat", "1", FinancialUnit.SATOSHI to FinancialUnit.BTC),
                        Triple("10k sats", "10000", FinancialUnit.SATOSHI to FinancialUnit.USD),
                        Triple("1 ETH->EUR", "1", FinancialUnit.ETH to FinancialUnit.EUR),
                        Triple("1 SOL->JPY", "1", FinancialUnit.SOL to FinancialUnit.JPY),
                        Triple("$100->USDC", "100", FinancialUnit.USD to FinancialUnit.USDC)
                    ).forEach { (label, presetVal, pair) ->
                        FilterChip(
                            selected = uiState.converterAmountInput == presetVal &&
                                uiState.converterFromUnit == pair.first,
                            onClick = { viewModel.applyConverterPreset(presetVal, pair.first, pair.second) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("converter_preset_${presetVal}_${pair.first.code.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = uiState.converterAmountInput,
                    onValueChange = viewModel::updateConverterAmount,
                    label = { Text("Amount (${uiState.converterFromUnit.displayName})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    textStyle = MonoTextStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("converter_amount_input")
                )

                Text(
                    text = "From Unit (Crypto & Global Fiat)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    cryptoChoices.forEach { unit ->
                        FilterChip(
                            selected = uiState.converterFromUnit == unit,
                            onClick = { viewModel.selectConverterFromUnit(unit) },
                            label = { Text(unit.symbol) },
                            modifier = Modifier.testTag("converter_from_${unit.code.lowercase()}")
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    fiatChoices.forEach { unit ->
                        FilterChip(
                            selected = uiState.converterFromUnit == unit,
                            onClick = { viewModel.selectConverterFromUnit(unit) },
                            label = { Text(unit.symbol) },
                            modifier = Modifier.testTag("converter_from_${unit.code.lowercase()}")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "To Unit (Crypto & Global Fiat)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = viewModel::swapConverterUnits,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("converter_swap_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SwapVert,
                            contentDescription = "Swap source and target units"
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Swap")
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    cryptoChoices.forEach { unit ->
                        FilterChip(
                            selected = uiState.converterToUnit == unit,
                            onClick = { viewModel.selectConverterToUnit(unit) },
                            label = { Text(unit.symbol) },
                            modifier = Modifier.testTag("converter_to_${unit.code.lowercase()}")
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    fiatChoices.forEach { unit ->
                        FilterChip(
                            selected = uiState.converterToUnit == unit,
                            onClick = { viewModel.selectConverterToUnit(unit) },
                            label = { Text(unit.symbol) },
                            modifier = Modifier.testTag("converter_to_${unit.code.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = uiState.converterCustomBtcUsd,
                    onValueChange = viewModel::updateConverterCustomBtcUsd,
                    label = {
                        Text(
                            if (liveBtcUsd > 0.0) {
                                "Override BTC/USD Spot (Live: $${String.format(Locale.US, "%,.2f", liveBtcUsd)})"
                            } else {
                                "Reference BTC/USD Rate (required for Fiat <-> BTC)"
                            }
                        )
                    },
                    placeholder = { Text(if (liveBtcUsd > 0.0) "Using live CoinGecko rate" else "e.g. 95000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    textStyle = MonoTextStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("converter_btc_usd_input")
                )

                if (liveBtcUsd <= 0.0 && manualBtcUsd <= 0.0) {
                    OutlinedButton(
                        onClick = viewModel::refreshLiveMarketOracle,
                        enabled = !uiState.isRefreshingMarket,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("converter_sync_rates_button")
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Sync live BTC and FX rates")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (uiState.isRefreshingMarket) "Syncing Live Rates…" else "Sync Live BTC/USD & FX Rates")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                conversionResult.onSuccess { snapshot ->
                    CopyableMonoBlock(
                        label = "Converted Result (${snapshot.sourceUnit.symbol} -> ${snapshot.targetUnit.symbol})",
                        value = snapshot.formattedTarget,
                        testTag = "converter_result_value"
                    )
                    snapshot.satoshis?.let {
                        KeyValueRow(
                            "Satoshis",
                            FinancialUnitConverter.formatAmount(it, FinancialUnit.SATOSHI),
                            monoValue = true
                        )
                    }
                    snapshot.ubtc?.let {
                        KeyValueRow(
                            "Bits (μBTC)",
                            FinancialUnitConverter.formatAmount(it, FinancialUnit.UBTC),
                            monoValue = true
                        )
                    }
                    snapshot.mbtc?.let {
                        KeyValueRow(
                            "Millibitcoin",
                            FinancialUnitConverter.formatAmount(it, FinancialUnit.MBTC),
                            monoValue = true
                        )
                    }
                    snapshot.btc?.let {
                        KeyValueRow(
                            "Bitcoin",
                            FinancialUnitConverter.formatAmount(it, FinancialUnit.BTC),
                            monoValue = true
                        )
                    }
                    snapshot.usd?.let {
                        KeyValueRow(
                            "US Dollar",
                            FinancialUnitConverter.formatAmount(it, FinancialUnit.USD),
                            monoValue = true
                        )
                    }
                    if (snapshot.preferredFiatUnit != FinancialUnit.USD && snapshot.preferredFiat != null) {
                        KeyValueRow(
                            "Preferred Fiat (${snapshot.preferredFiatUnit.code})",
                            FinancialUnitConverter.formatAmount(snapshot.preferredFiat, snapshot.preferredFiatUnit),
                            monoValue = true
                        )
                    }
                }.onFailure { err ->
                    Text(
                        text = err.message ?: "Unable to convert value",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(
                    title = "Mempool Fee & Transaction Estimator",
                    subtitle = "Converts vBytes & mempool.space sat/vB tiers into sats, BTC & ${preferredFiatUnit.code}",
                    icon = Icons.Outlined.Calculate
                )
                OutlinedTextField(
                    value = uiState.calcBtcAmount,
                    onValueChange = { viewModel.updateCalcInputs(it, uiState.calcTxVbytes) },
                    label = { Text("BTC Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    textStyle = MonoTextStyle,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = uiState.calcTxVbytes,
                    onValueChange = { viewModel.updateCalcInputs(uiState.calcBtcAmount, it) },
                    label = { Text("Virtual Size (vBytes)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    textStyle = MonoTextStyle,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                KeyValueRow(
                    "Converted Value (${uiState.preferredFiat})",
                    if (effectiveBtcUsd > 0.0) {
                        FinancialUnitConverter.formatAmount(totalFiat, preferredFiatUnit)
                    } else {
                        "Set or sync BTC/USD rate"
                    },
                    monoValue = true
                )
                KeyValueRow(
                    "Satoshis",
                    FinancialUnitConverter.formatAmount(BigDecimal(amountSats), FinancialUnit.SATOSHI),
                    monoValue = true
                )
                KeyValueRow(
                    "Est. Fastest Fee ($fastSatVb sat/vB)",
                    "$txFeeSats sats (${txFeeBtc.toPlainString()} BTC" +
                        if (effectiveBtcUsd > 0.0) " · ~${FinancialUnitConverter.formatAmount(txFeeFiat, preferredFiatUnit)})" else ")",
                    monoValue = true
                )
                uiState.mempoolFees?.let { fees ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    KeyValueRow("Mempool Fast / 30m / 1h", "${fees.fastestFeeSatVb} / ${fees.halfHourFeeSatVb} / ${fees.hourFeeSatVb} sat/vB", monoValue = true)
                    KeyValueRow("Mempool Economy / Min", "${fees.economyFeeSatVb} / ${fees.minimumFeeSatVb} sat/vB", monoValue = true)
                }
            }
        }

        // Quick Live Crypto & Fiat Rail Validator Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(
                    title = "Live Crypto & Fiat Validator",
                    subtitle = "On-chain explorer/RPC balance + IBAN MOD-97 / ABA / SWIFT / Sort Code check",
                    icon = Icons.Outlined.VerifiedUser
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Bitcoin", "Ethereum", "Polygon PoS", "Arbitrum One", "Base", "BNB Smart Chain", "Avalanche", "Litecoin", "Dogecoin", "Solana", "XRP Ledger").forEach { chain ->
                        FilterChip(
                            selected = uiState.validatorCryptoChain == chain,
                            onClick = { viewModel.updateCryptoValidatorInputs(chain = chain) },
                            label = { Text(chain) }
                        )
                    }
                }
                OutlinedTextField(
                    value = uiState.validatorCryptoAddress,
                    onValueChange = { viewModel.updateCryptoValidatorInputs(address = it) },
                    label = { Text("Crypto Public Address (${uiState.validatorCryptoChain})") },
                    singleLine = true,
                    textStyle = MonoTextStyle,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { viewModel.runLiveCryptoValidator() },
                    enabled = !uiState.isValidating && uiState.validatorCryptoAddress.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Validate Crypto Address On-Chain")
                }
                uiState.cryptoValidationReport?.let { rep ->
                    Text(
                        text = if (rep.valid) "${rep.networkLabel} · ${rep.balanceDisplay} · ${rep.txCountOrNonce}" else (rep.errorMessage ?: "Invalid address"),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (rep.valid) CoreLensTheme.extendedColors.valid else MaterialTheme.colorScheme.error
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                OutlinedTextField(
                    value = uiState.validatorFiatInput,
                    onValueChange = { viewModel.updateFiatValidatorInputs(identifier = it) },
                    label = { Text("IBAN / ABA Routing / SWIFT-BIC / UK Sort Code") },
                    singleLine = true,
                    textStyle = MonoTextStyle,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { viewModel.runLiveFiatValidator() },
                    enabled = !uiState.isValidating && uiState.validatorFiatInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Validate Fiat Rail & Live FX")
                }
                uiState.fiatValidationReport?.let { rep ->
                    Text(
                        text = if (rep.valid) "${rep.standard}: ${rep.normalizedValue} · ${rep.liveFxSummary}" else (rep.errorMessage ?: "Invalid fiat rail"),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (rep.valid) CoreLensTheme.extendedColors.valid else MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WatchAddressEditorDialog(
    draft: WatchAddressDraft,
    errorMessage: String?,
    onUpdate: ((WatchAddressDraft) -> WatchAddressDraft) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    val chainPresets = listOf(
        "Bitcoin" to "BTC",
        "Ethereum" to "ETH",
        "Polygon PoS" to "MATIC",
        "Arbitrum One" to "ETH",
        "Base" to "ETH",
        "BNB Smart Chain" to "BNB",
        "Avalanche" to "AVAX",
        "Litecoin" to "LTC",
        "Dogecoin" to "DOGE",
        "Solana" to "SOL",
        "XRP Ledger" to "XRP",
        "Bitcoin Testnet4" to "tBTC"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (draft.id == 0L) "Add Watch-Only Address" else "Edit Watch-Only Address")
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close dialog")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    chainPresets.forEach { (chain, ticker) ->
                        FilterChip(
                            selected = draft.chainName == chain,
                            onClick = { onUpdate { it.copy(chainName = chain, ticker = ticker) } },
                            label = { Text("$chain ($ticker)") }
                        )
                    }
                }
                OutlinedTextField(
                    value = draft.label,
                    onValueChange = { v -> onUpdate { it.copy(label = v) } },
                    label = { Text("Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("watch_label_input")
                )
                OutlinedTextField(
                    value = draft.address,
                    onValueChange = { v -> onUpdate { it.copy(address = v) } },
                    label = { Text("Public Address (Bech32 / Base58 / 0x)") },
                    textStyle = MonoTextStyle,
                    modifier = Modifier.fillMaxWidth().testTag("watch_address_input")
                )
                OutlinedTextField(
                    value = draft.notes,
                    onValueChange = { v -> onUpdate { it.copy(notes = v) } },
                    label = { Text("Audit Notes (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSave,
                modifier = Modifier.testTag("watch_save_button")
            ) {
                Text("Validate & Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
