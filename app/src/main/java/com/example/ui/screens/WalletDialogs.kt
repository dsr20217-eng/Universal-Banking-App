package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.wallet.Erc20Codec
import com.example.core.wallet.Erc20TokenSpec
import com.example.core.wallet.QrMatrixGenerator
import com.example.core.wallet.WalletNetwork
import com.example.data.local.WalletAccountEntity
import com.example.ui.components.CopyableMonoBlock
import com.example.ui.theme.CoreLensTheme
import com.example.ui.viewmodel.WalletUiState
import com.example.ui.viewmodel.WalletViewModel

@Composable
fun CreateOrLinkWalletDialog(
    onCreateHd: (String, WalletNetwork, Int, String) -> Unit,
    onOpenPlaidBanking: () -> Unit,
    onOpenImport: () -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedNetwork by remember { mutableStateOf(WalletNetwork.BTC_MAINNET) }
    var wordCount by remember { mutableIntStateOf(12) }
    var passphrase by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Live Multi-Chain Wallet") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Generate an encrypted BIP-39 HD wallet across live crypto networks, import an existing mnemonic/WIF/hex key, or connect a live Plaid Production bank wallet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenPlaidBanking()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("dialog_link_plaid_button")
                    ) {
                        Text("Plaid Bank Link")
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenImport()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("dialog_open_import_button")
                    ) {
                        Text("Import Seed / Key")
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Wallet Label") },
                    placeholder = { Text("e.g. BTC Mainnet, Polygon Vault") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_wallet_name_input")
                )

                Text("Live Network", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WalletNetwork.liveMainnets().forEach { net ->
                        FilterChip(
                            selected = selectedNetwork == net,
                            onClick = { selectedNetwork = net },
                            label = { Text(net.displayName) }
                        )
                    }
                }

                Text("Mnemonic Strength", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(12, 24).forEach { count ->
                        FilterChip(
                            selected = wordCount == count,
                            onClick = { wordCount = count },
                            label = { Text("$count Words") }
                        )
                    }
                }

                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("BIP-39 Passphrase (Optional)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreateHd(name, selectedNetwork, wordCount, passphrase) },
                modifier = Modifier.testTag("confirm_create_hd_button")
            ) {
                Text("Generate Live HD Vault")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ImportWalletDialog(
    onImport: (String, String, String, WalletNetwork) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var secretInput by remember { mutableStateOf("") }
    var passphrase by remember { mutableStateOf("") }
    var selectedNetwork by remember { mutableStateOf(WalletNetwork.BTC_MAINNET) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import Seed or Private Key") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Wallet Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Target Network", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WalletNetwork.liveMainnets().forEach { net ->
                        FilterChip(
                            selected = selectedNetwork == net,
                            onClick = { selectedNetwork = net },
                            label = { Text(net.displayName) }
                        )
                    }
                }
                OutlinedTextField(
                    value = secretInput,
                    onValueChange = { secretInput = it },
                    label = { Text("12/24-word Mnemonic, WIF, or 64-char Hex") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_wallet_secret_input")
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("BIP-39 Passphrase (if mnemonic)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onImport(name, secretInput, passphrase, selectedNetwork) },
                modifier = Modifier.testTag("confirm_import_wallet_button")
            ) {
                Text("Encrypt & Import")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SendTransactionDialog(
    wallet: WalletAccountEntity,
    uiState: WalletUiState,
    onBuildAndSign: (String, String, String, Erc20TokenSpec?) -> Unit,
    onBroadcast: () -> Unit,
    onInspectRawHex: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val network = WalletNetwork.fromId(wallet.networkId)
    val chainTokens = remember(network.evmChainId) {
        if (network.isEvm) Erc20Codec.tokensForChain(network.evmChainId) else emptyList()
    }
    var selectedToken by remember(network.id) { mutableStateOf<Erc20TokenSpec?>(null) }
    var recipient by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var feeInput by remember {
        mutableStateOf(
            if (network.isBitcoin) uiState.recommendedFeeSatPerVb.toString()
            else uiState.evmGasPriceGwei.toString()
        )
    }

    val activeSymbol = selectedToken?.symbol ?: network.ticker

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Send & Sign ($activeSymbol · ${network.displayName})") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (chainTokens.isNotEmpty()) {
                    Text("Asset to Transfer", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedToken == null,
                            onClick = { selectedToken = null },
                            label = { Text("${network.ticker} (Native)") }
                        )
                        chainTokens.forEach { token ->
                            FilterChip(
                                selected = selectedToken?.contractAddress == token.contractAddress,
                                onClick = { selectedToken = token },
                                label = { Text("${token.symbol} (ERC-20)") }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it },
                    label = {
                        Text(
                            when (network) {
                                WalletNetwork.LTC_MAINNET -> "Recipient Litecoin Address (ltc1 / L / M)"
                                WalletNetwork.DOGE_MAINNET -> "Recipient Dogecoin Address (D...)"
                                WalletNetwork.BTC_MAINNET, WalletNetwork.BTC_TESTNET4 -> "Recipient Address (bc1 / tb1 / 1 / 3)"
                                else -> "Recipient 0x Address"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("send_recipient_input")
                )

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount ($activeSymbol)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("send_amount_input")
                )

                OutlinedTextField(
                    value = feeInput,
                    onValueChange = { feeInput = it },
                    label = { Text(if (network.isBitcoin) "Fee Rate (sat/vB)" else "Gas Price (gwei)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("send_fee_input")
                )

                val preview = uiState.signedTxPreview
                if (preview != null) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, CoreLensTheme.extendedColors.valid.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Signed ECDSA Transaction Ready",
                                style = MaterialTheme.typography.titleSmall,
                                color = CoreLensTheme.extendedColors.valid,
                                fontWeight = FontWeight.Bold
                            )
                            Text("Amount: ${preview.amountDisplay}", style = MaterialTheme.typography.bodySmall)
                            Text("Fee: ${preview.feeDisplay}", style = MaterialTheme.typography.bodySmall)
                            CopyableMonoBlock(
                                label = "Signed TxID / Hash",
                                value = preview.txHash,
                                testTag = "signed_preview_txid",
                                maxLines = 2
                            )
                            CopyableMonoBlock(
                                label = "Signed Raw Hex (${preview.rawHex.length / 2} bytes)",
                                value = preview.rawHex,
                                testTag = "signed_preview_hex",
                                maxLines = 4
                            )
                            if (preview.network.isBitcoin) {
                                TextButton(onClick = { onInspectRawHex(preview.rawHex) }) {
                                    Text("Inspect Raw Hex in Codec ->")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (uiState.signedTxPreview == null) {
                Button(
                    onClick = { onBuildAndSign(recipient, amount, feeInput, selectedToken) },
                    modifier = Modifier.testTag("build_sign_tx_button")
                ) {
                    Text("Build & Sign")
                }
            } else {
                Button(
                    onClick = onBroadcast,
                    enabled = !uiState.isSending,
                    colors = ButtonDefaults.buttonColors(containerColor = CoreLensTheme.extendedColors.valid),
                    modifier = Modifier.testTag("broadcast_signed_tx_button")
                ) {
                    if (uiState.isSending) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Broadcast Live Tx")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun ReceiveQrDialog(
    wallet: WalletAccountEntity,
    onDeriveNext: () -> Unit,
    onDismiss: () -> Unit
) {
    val network = WalletNetwork.fromId(wallet.networkId)
    var requestAmount by remember { mutableStateOf("") }
    val qrPayload = remember(wallet.receiveAddress, requestAmount, network) {
        val amt = requestAmount.trim()
        when {
            network.isBitcoin && amt.isNotEmpty() -> "${network.id.substringBefore('_')}:${wallet.receiveAddress}?amount=$amt"
            network == WalletNetwork.BTC_MAINNET || network == WalletNetwork.BTC_TESTNET4 -> "bitcoin:${wallet.receiveAddress}"
            else -> wallet.receiveAddress
        }
    }
    val qrMatrix = remember(qrPayload) {
        runCatching { QrMatrixGenerator.encode(qrPayload) }.getOrNull()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Receive ${network.ticker}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (qrMatrix != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.74f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .padding(14.dp)
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val cellSize = size.width / qrMatrix.size.toFloat()
                            for (r in 0 until qrMatrix.size) {
                                for (c in 0 until qrMatrix.size) {
                                    if (qrMatrix.isDark(r, c)) {
                                        drawRect(
                                            color = Color.Black,
                                            topLeft = Offset(c * cellSize, r * cellSize),
                                            size = Size(cellSize + 0.5f, cellSize + 0.5f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                CopyableMonoBlock(
                    label = "Receive Address (${wallet.derivationPath})",
                    value = wallet.receiveAddress,
                    testTag = "receive_address_block"
                )

                OutlinedTextField(
                    value = requestAmount,
                    onValueChange = { requestAmount = it },
                    label = { Text("Optional Request Amount (${network.ticker})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (wallet.walletType == WalletViewModel.WALLET_TYPE_HD) {
                    OutlinedButton(
                        onClick = onDeriveNext,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("derive_next_address_button")
                    ) {
                        Text("Derive Next Fresh Index (#${wallet.nextAddressIndex + 1})")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun VaultBackupAndSignDialog(
    wallet: WalletAccountEntity,
    uiState: WalletUiState,
    onRevealSecrets: () -> Unit,
    onMarkBackedUp: () -> Unit,
    onSignMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var messageToSign by remember { mutableStateOf("CoreLens Proof-of-Control") }

    LaunchedEffect(wallet.id) {
        onRevealSecrets()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Vault Backup & Message Signer") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Encrypted with Android Keystore AES-256-GCM. Never share your mnemonic or WIF key publicly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoreLensTheme.extendedColors.warning
                )

                val secretText = uiState.revealedMnemonicOrKey
                if (!secretText.isNullOrBlank()) {
                    CopyableMonoBlock(
                        label = if (wallet.walletType == WalletViewModel.WALLET_TYPE_PLAID) "Plaid Production Access Token" else "Decrypted Recovery Seed / Key",
                        value = secretText,
                        testTag = "vault_revealed_secret"
                    )
                }

                val wif = uiState.revealedWif
                if (!wif.isNullOrBlank()) {
                    CopyableMonoBlock(
                        label = "Leaf Private Key (WIF / Hex)",
                        value = wif,
                        testTag = "vault_revealed_wif"
                    )
                }

                if (wallet.xpubOrPublicKey.isNotBlank()) {
                    CopyableMonoBlock(
                        label = "Account xpub / Public Key",
                        value = wallet.xpubOrPublicKey,
                        testTag = "vault_xpub_block",
                        maxLines = 3
                    )
                }

                if (!wallet.isBackedUp) {
                    Button(
                        onClick = onMarkBackedUp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Confirm Offline Backup Saved")
                    }
                }

                if (wallet.walletType != WalletViewModel.WALLET_TYPE_PLAID) {
                    Text("Sign Arbitrary Message (BIP-137 / EIP-191)", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = messageToSign,
                        onValueChange = { messageToSign = it },
                        label = { Text("Message") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onSignMessage(messageToSign) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_arbitrary_message_button")
                    ) {
                        Text("Sign Message with Leaf Key")
                    }
                    val sig = uiState.signedMessageSignature
                    if (!sig.isNullOrBlank()) {
                        CopyableMonoBlock(
                            label = "Cryptographic Signature",
                            value = sig,
                            testTag = "signed_message_output"
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun PinSetupDialog(
    isPinEnabled: Boolean,
    onSavePin: (String) -> Unit,
    onRemovePin: () -> Unit,
    onDismiss: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isPinEnabled) "Update or Clear Vault PIN" else "Set Vault PIN Lock") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Protects mnemonic reveal, key export, and transaction signing with PBKDF2-HMAC-SHA256 verification.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it },
                    label = { Text("4+ Digit PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (isPinEnabled) {
                    TextButton(onClick = onRemovePin) {
                        Text("Disable PIN Lock", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSavePin(pinInput) }) {
                Text("Save PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
