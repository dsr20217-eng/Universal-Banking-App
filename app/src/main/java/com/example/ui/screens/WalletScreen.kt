package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.FinancialUnitConverter
import com.example.core.wallet.WalletNetwork
import com.example.data.local.WalletAccountEntity
import com.example.ui.components.CopyableMonoBlock
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoreLensTheme
import com.example.ui.theme.MonoTextStyle
import com.example.ui.viewmodel.WalletUiState
import com.example.ui.viewmodel.WalletViewModel
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    uiState: WalletUiState,
    viewModel: WalletViewModel,
    onInspectTxHex: (String) -> Unit
) {
    val active = uiState.activeWallet

    LaunchedEffect(active?.id, uiState.selectedSubTab, uiState.isPinLocked) {
        if (uiState.selectedSubTab == 3 && !uiState.isPinLocked && active != null) {
            viewModel.loadDerivedAddressList()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (uiState.isPinLocked) {
            WalletPinLockGate(
                pinError = uiState.pinError,
                onUnlock = { viewModel.unlockWithPin(it) }
            )
            return@Column
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(
                        title = "Multi-Chain Live Vault",
                        subtitle = "HD BIP-39/84 · ERC-20 · DEX Swap · Buy/Sell · Plaid Live",
                        icon = Icons.Outlined.Shield,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { viewModel.setDialogState(pinSetup = true) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("wallet_pin_settings_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.settings.isWalletPinEnabled) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                            contentDescription = "Configure Vault PIN",
                            tint = if (uiState.settings.isWalletPinEnabled) CoreLensTheme.extendedColors.valid else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (uiState.lastStatusMessage != null || uiState.lastErrorMessage != null) {
                item {
                    val isErr = uiState.lastErrorMessage != null
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (isErr) MaterialTheme.colorScheme.errorContainer else CoreLensTheme.extendedColors.valid.copy(alpha = 0.14f),
                        border = BorderStroke(
                            1.dp,
                            if (isErr) MaterialTheme.colorScheme.error else CoreLensTheme.extendedColors.valid
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = uiState.lastErrorMessage ?: uiState.lastStatusMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isErr) MaterialTheme.colorScheme.onErrorContainer else CoreLensTheme.extendedColors.valid,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.clearBannerMessages() }) {
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }

            // Wallet switcher strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    uiState.wallets.forEach { w ->
                        FilterChip(
                            selected = w.id == active?.id,
                            onClick = { viewModel.selectWallet(w.id) },
                            label = {
                                Text(
                                    text = w.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = { viewModel.setDialogState(create = true) },
                        label = { Text("+ New / Plaid") },
                        leadingIcon = {
                            Icon(Icons.Outlined.Add, contentDescription = "Add Wallet", modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("add_wallet_chip")
                    )
                }
            }

            if (active == null) {
                item {
                    EmptyWalletOnboardingCard(
                        plaidLoading = uiState.plaidLoading,
                        onCreateHd = { viewModel.setDialogState(create = true) },
                        onImport = { viewModel.setDialogState(import = true) },
                        onConnectPlaid = { viewModel.createPlaidLinkToken() }
                    )
                }
                item {
                    WalletValidatorsAndBanksSection(uiState = uiState, viewModel = viewModel)
                }
            } else {
                // Active Wallet Hero Card
                item {
                    ActiveWalletHeroCard(
                        wallet = active,
                        uiState = uiState,
                        onSync = { viewModel.syncActiveWallet() },
                        onSend = { viewModel.setDialogState(send = true) },
                        onReceive = { viewModel.setDialogState(receive = true) },
                        onTrade = { viewModel.selectSubTab(1) },
                        onVaultSign = { viewModel.setDialogState(vaultSign = true) },
                        onDelete = { viewModel.deleteActiveWallet() }
                    )
                }

                // Main Balance & Auto-Save Memory Strip
                item {
                    val isActiveMain = uiState.mainBalanceWallet?.id == active.id
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Main Balance: ${uiState.mainBalanceWallet?.name ?: active.name}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Route all transactions & auto-save Vault memory after each TX",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilterChip(
                                    selected = isActiveMain,
                                    onClick = { viewModel.setMainBalanceWallet(active.id) },
                                    label = { Text(if (isActiveMain) "Main Balance ✓" else "Set as Main") },
                                    modifier = Modifier.testTag("set_main_balance_chip")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Use Main Balance for All Tx", style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = uiState.settings.useMainBalanceForAllTx,
                                    onCheckedChange = { viewModel.toggleUseMainBalanceForAllTx(it) },
                                    modifier = Modifier.testTag("use_main_balance_switch")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Auto-Save Memory on Tx", style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = uiState.settings.autoSaveMemoryEnabled,
                                    onCheckedChange = { viewModel.toggleAutoSaveMemory(it) },
                                    modifier = Modifier.testTag("auto_save_memory_switch")
                                )
                            }
                        }
                    }
                }

                // 4 Live Wallet Sub-Tabs
                item {
                    val tabs = listOf("Activity", "Buy/Sell & Swap", "Validators & Bank", "HD & Keys")
                    PrimaryScrollableTabRow(
                        selectedTabIndex = uiState.selectedSubTab.coerceIn(0, tabs.lastIndex),
                        edgePadding = 0.dp
                    ) {
                        tabs.forEachIndexed { idx, label ->
                            Tab(
                                selected = uiState.selectedSubTab == idx,
                                onClick = { viewModel.selectSubTab(idx) },
                                text = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("wallet_subtab_$idx")
                            )
                        }
                    }
                }

                when (uiState.selectedSubTab) {
                    0 -> {
                        if (uiState.erc20Balances.isNotEmpty()) {
                            item {
                                Text(
                                    text = "ERC-20 Token Balances",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            items(uiState.erc20Balances, key = { it.token.contractAddress }) { bal ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${bal.token.symbol} · ${bal.token.name}", style = MaterialTheme.typography.titleSmall)
                                            Text(bal.token.contractAddress, style = MonoTextStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Text(
                                            text = "${bal.formattedBalance} ${bal.token.symbol}",
                                            style = MonoTextStyle,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.parsedUtxos.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Spendable UTXOs (${uiState.parsedUtxos.size})",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            items(uiState.parsedUtxos.take(10), key = { "${it.txid}:${it.vout}" }) { utxo ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${utxo.txid.take(14)}…:${utxo.vout}",
                                                style = MonoTextStyle
                                            )
                                            Text(
                                                text = if (utxo.confirmations > 0) "Confirmed (${utxo.confirmations})" else "Mempool",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "${FinancialUnitConverter.satoshisToBtc(utxo.valueSats).toPlainString()} ${WalletNetwork.fromId(active.networkId).ticker}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = "Transaction & Trade Ledger (${uiState.txHistory.size})",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        if (uiState.txHistory.isEmpty()) {
                            item {
                                Text(
                                    text = "No live transactions or orders recorded for this wallet yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(uiState.txHistory, key = { it.id }) { tx ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${tx.direction} · ${tx.amountDisplay}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            StatusPill(
                                                label = tx.status,
                                                color = CoreLensTheme.extendedColors.valid,
                                                containerColor = CoreLensTheme.extendedColors.valid.copy(alpha = 0.14f)
                                            )
                                        }
                                        Text(
                                            text = "To/Ref: ${tx.counterpartyAddress}",
                                            style = MonoTextStyle,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Hash: ${tx.txHash} · Fee: ${tx.feeDisplay}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (tx.rawHex.isNotBlank() && tx.direction == "SEND" && WalletNetwork.fromId(tx.networkId).isBitcoin) {
                                            TextButton(onClick = { onInspectTxHex(tx.rawHex) }) {
                                                Text("Inspect Signed Tx in Codec ->")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        item {
                            WalletTradeSection(uiState = uiState, viewModel = viewModel)
                        }
                        item {
                            WalletDeFiAndStrategySection(uiState = uiState, viewModel = viewModel)
                        }
                    }

                    2 -> {
                        item {
                            WalletValidatorsAndBanksSection(uiState = uiState, viewModel = viewModel)
                        }
                    }

                    else -> {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Derivation & Public Extended Key", style = MaterialTheme.typography.titleSmall)
                                    CopyableMonoBlock(
                                        label = "Active Path (${active.derivationPath})",
                                        value = active.receiveAddress,
                                        testTag = "hd_active_address"
                                    )
                                    if (active.xpubOrPublicKey.isNotBlank()) {
                                        CopyableMonoBlock(
                                            label = "xpub / Public Key",
                                            value = active.xpubOrPublicKey,
                                            testTag = "hd_xpub_block",
                                            maxLines = 3
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (active.walletType == WalletViewModel.WALLET_TYPE_HD) {
                                            Button(
                                                onClick = { viewModel.deriveNextReceivingAddress() },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Next Index")
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.setDialogState(vaultSign = true) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Backup & Sign")
                                        }
                                    }
                                }
                            }
                        }

                        items(uiState.derivedAddresses, key = { it.path }) { entry ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(entry.path, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text(entry.address, style = MonoTextStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    if (uiState.showCreateDialog) {
        CreateOrLinkWalletDialog(
            onCreateHd = { name, net, words, pass -> viewModel.createHdWallet(name, net, words, pass) },
            onOpenPlaidBanking = { viewModel.selectSubTab(2) },
            onOpenImport = { viewModel.setDialogState(import = true) },
            onDismiss = { viewModel.setDialogState(create = false) }
        )
    }
    if (uiState.showImportDialog) {
        ImportWalletDialog(
            onImport = { name, secret, pass, net -> viewModel.importWallet(name, secret, pass, net) },
            onDismiss = { viewModel.setDialogState(import = false) }
        )
    }
    if (uiState.showSendDialog && active != null) {
        SendTransactionDialog(
            wallet = active,
            uiState = uiState,
            onBuildAndSign = { to, amt, fee, token -> viewModel.buildAndSignTxPreview(to, amt, fee, token) },
            onBroadcast = { viewModel.broadcastSignedPreview() },
            onInspectRawHex = { hex ->
                viewModel.setDialogState(send = false)
                onInspectTxHex(hex)
            },
            onDismiss = { viewModel.setDialogState(send = false) }
        )
    }
    if (uiState.showReceiveDialog && active != null) {
        ReceiveQrDialog(
            wallet = active,
            onDeriveNext = { viewModel.deriveNextReceivingAddress() },
            onDismiss = { viewModel.setDialogState(receive = false) }
        )
    }
    if (uiState.showVaultSignDialog && active != null) {
        VaultBackupAndSignDialog(
            wallet = active,
            uiState = uiState,
            onRevealSecrets = { viewModel.revealVaultSecrets() },
            onMarkBackedUp = { viewModel.markActiveWalletBackedUp() },
            onSignMessage = { msg -> viewModel.signArbitraryMessage(msg) },
            onDismiss = { viewModel.setDialogState(vaultSign = false) }
        )
    }
    if (uiState.showPinSetupDialog) {
        PinSetupDialog(
            isPinEnabled = uiState.settings.isWalletPinEnabled,
            onSavePin = { viewModel.configureWalletPin(it) },
            onRemovePin = { viewModel.removeWalletPin() },
            onDismiss = { viewModel.setDialogState(pinSetup = false) }
        )
    }
}

@Composable
private fun WalletPinLockGate(
    pinError: String?,
    onUnlock: (String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Outlined.Lock, contentDescription = "Vault Locked", modifier = Modifier.size(48.dp))
        Spacer(modifier = Modifier.height(12.dp))
        Text("Wallet Vault Locked", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Enter your PIN to decrypt private keys and sign transactions.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = pin,
            onValueChange = { pin = it },
            label = { Text("Vault PIN") },
            visualTransformation = PasswordVisualTransformation(),
            isError = pinError != null,
            supportingText = pinError?.let { { Text(it) } },
            singleLine = true,
            modifier = Modifier
                .widthIn(max = 320.dp)
                .fillMaxWidth()
                .testTag("wallet_unlock_pin_input")
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = { onUnlock(pin) },
            modifier = Modifier
                .widthIn(max = 320.dp)
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("wallet_unlock_button")
        ) {
            Text("Unlock Vault")
        }
    }
}

@Composable
private fun EmptyWalletOnboardingCard(
    plaidLoading: Boolean,
    onCreateHd: () -> Unit,
    onImport: () -> Unit,
    onConnectPlaid: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("No Live Wallet Configured Yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = "Create an encrypted BIP-39 HD wallet across live mainnet chains (Bitcoin, Ethereum, Polygon, Arbitrum, Base, BSC, Avalanche, Litecoin, Dogecoin), import a seed or WIF/hex key, or link a live Plaid Production bank account below.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onCreateHd,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("empty_create_wallet_button")
            ) {
                Text("Create Live Multi-Chain HD Wallet")
            }
            OutlinedButton(
                onClick = onImport,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("empty_import_wallet_button")
            ) {
                Text("Import Seed Phrase or WIF/Hex Key")
            }
            OutlinedButton(
                onClick = onConnectPlaid,
                enabled = !plaidLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("empty_plaid_wallet_button")
            ) {
                Text(if (plaidLoading) "Creating Plaid Production Link..." else "Create Live Plaid Link Token")
            }
        }
    }
}

@Composable
private fun ActiveWalletHeroCard(
    wallet: WalletAccountEntity,
    uiState: WalletUiState,
    onSync: () -> Unit,
    onSend: () -> Unit,
    onReceive: () -> Unit,
    onTrade: () -> Unit,
    onVaultSign: () -> Unit,
    onDelete: () -> Unit
) {
    val network = WalletNetwork.fromId(wallet.networkId)
    val balanceDisplay = formatWalletBalance(wallet, network)
    val usdDisplay = formatWalletUsd(wallet, network, uiState.cryptoPricesUsd, uiState.btcPriceUsd, uiState.ethPriceUsd)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(wallet.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = when (wallet.walletType) {
                            WalletViewModel.WALLET_TYPE_PLAID -> "Plaid Production Bank Item"
                            WalletViewModel.WALLET_TYPE_BANK_DIRECT -> "Direct Bank Rail · ${wallet.derivationPath}"
                            WalletViewModel.WALLET_TYPE_CARD -> "${wallet.changeAddress} · ${wallet.derivationPath}"
                            WalletViewModel.WALLET_TYPE_WATCH -> "${network.displayName} · External Watch Wallet"
                            else -> "${network.displayName} · ${wallet.derivationPath}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(
                        onClick = onSync,
                        enabled = !uiState.isSyncing,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("wallet_sync_button")
                    ) {
                        if (uiState.isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Sync Wallet Balance")
                        }
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete Wallet",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Text(
                text = balanceDisplay,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = usdDisplay,
                style = MaterialTheme.typography.bodyMedium,
                color = CoreLensTheme.extendedColors.valid
            )
            if (wallet.notes.isNotBlank()) {
                Text(
                    text = wallet.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val canSignCrypto = wallet.walletType == WalletViewModel.WALLET_TYPE_HD ||
                    wallet.walletType == WalletViewModel.WALLET_TYPE_IMPORTED
                Button(
                    onClick = onSend,
                    enabled = canSignCrypto,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("wallet_action_send")
                ) {
                    Icon(Icons.Outlined.ArrowUpward, contentDescription = "Send", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Send", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onReceive,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("wallet_action_receive")
                ) {
                    Icon(Icons.Outlined.QrCode2, contentDescription = "Receive QR", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Receive", maxLines = 1)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onTrade,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("wallet_action_trade")
                ) {
                    Icon(Icons.Outlined.SwapHoriz, contentDescription = "Buy Sell Swap", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Buy / Sell / Swap", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onVaultSign,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("wallet_action_vault")
                ) {
                    Icon(Icons.Outlined.Key, contentDescription = "Vault & Sign", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Vault", maxLines = 1)
                }
            }
        }
    }
}

private fun formatWalletBalance(wallet: WalletAccountEntity, network: WalletNetwork): String {
    val raw = wallet.confirmedBalanceRaw.toBigIntegerOrNull() ?: BigInteger.ZERO
    return when {
        wallet.walletType == WalletViewModel.WALLET_TYPE_PLAID -> {
            val usd = BigDecimal(raw).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
            "$${DecimalFormat("#,##0.00").format(usd)} USD"
        }
        wallet.walletType == WalletViewModel.WALLET_TYPE_BANK_DIRECT -> {
            val fiat = BigDecimal(raw).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
            val code = wallet.changeAddress.ifBlank { "USD" }
            "${DecimalFormat("#,##0.00").format(fiat)} $code"
        }
        wallet.walletType == WalletViewModel.WALLET_TYPE_CARD -> {
            wallet.receiveAddress
        }
        network.isBitcoin -> {
            val coins = BigDecimal(raw).divide(BigDecimal("100000000"), 8, RoundingMode.DOWN)
            val df = DecimalFormat("#,##0.########")
            "${df.format(coins)} ${network.ticker}"
        }
        else -> {
            val eth = FinancialUnitConverter.weiToEther(raw, maxScale = 6)
            "${eth.toPlainString()} ${network.ticker}"
        }
    }
}

private fun formatWalletUsd(
    wallet: WalletAccountEntity,
    network: WalletNetwork,
    cryptoPricesUsd: Map<String, Double>,
    btcPriceUsd: Double,
    ethPriceUsd: Double
): String {
    val raw = wallet.confirmedBalanceRaw.toBigIntegerOrNull() ?: BigInteger.ZERO
    return when {
        wallet.walletType == WalletViewModel.WALLET_TYPE_PLAID ->
            "Live Checking / Savings (Plaid Production)"
        wallet.walletType == WalletViewModel.WALLET_TYPE_BANK_DIRECT ->
            "${wallet.xpubOrPublicKey} (Validated Direct Bank Rail)"
        wallet.walletType == WalletViewModel.WALLET_TYPE_CARD ->
            "${wallet.changeAddress} · Luhn MOD-10 Verified Card"
        network == WalletNetwork.BTC_TESTNET4 || network == WalletNetwork.ETH_SEPOLIA ->
            "Public Testnet (No Real Fiat Value)"
        network.isBitcoin -> {
            val spot = cryptoPricesUsd[network.ticker] ?: btcPriceUsd
            val coins = BigDecimal(raw).divide(BigDecimal("100000000"), 8, RoundingMode.DOWN)
            val usd = coins.multiply(BigDecimal.valueOf(spot)).setScale(2, RoundingMode.HALF_UP)
            "≈ $${DecimalFormat("#,##0.00").format(usd)} USD"
        }
        else -> {
            val spot = cryptoPricesUsd[network.ticker] ?: ethPriceUsd
            val eth = FinancialUnitConverter.weiToEther(raw, maxScale = 8)
            val usd = eth.multiply(BigDecimal.valueOf(spot)).setScale(2, RoundingMode.HALF_UP)
            "≈ $${DecimalFormat("#,##0.00").format(usd)} USD"
        }
    }
}
