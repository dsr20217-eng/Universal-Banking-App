package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.BankAndCardCatalog
import com.example.core.FinancialUnit
import com.example.core.InstitutionCategory
import com.example.core.wallet.WalletNetwork
import com.example.data.rpc.PlaidApiEnvironment
import com.example.data.rpc.PlaidLiveClient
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
fun WalletValidatorsAndBanksSection(
    uiState: WalletUiState,
    viewModel: WalletViewModel
) {
    val ext = CoreLensTheme.extendedColors
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    val validatorChains = remember {
        listOf(
            "Bitcoin", "Ethereum", "Polygon PoS", "Arbitrum One",
            "Base", "BNB Smart Chain", "Avalanche", "Litecoin",
            "Dogecoin", "Solana", "XRP Ledger"
        )
    }
    val fiatUnits = remember { FinancialUnit.fiatUnits() }

    // Crypto validator + direct external wallet connection state
    var cryptoAddrInput by remember { mutableStateOf("") }
    var cryptoChainHint by remember { mutableStateOf("Bitcoin") }
    var externalWalletLabel by remember { mutableStateOf("") }

    // Mainstream banks & card catalog state
    var bankSearchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<InstitutionCategory?>(null) }
    val filteredInstitutions = remember(bankSearchQuery, selectedCategory) {
        BankAndCardCatalog.search(bankSearchQuery, selectedCategory)
    }

    // Direct Bank & Validator state
    var fiatIdInput by remember { mutableStateOf(uiState.selectedInstitution.defaultRoutingAba) }
    var fiatCode by remember { mutableStateOf("USD") }
    var bankInstitutionInput by remember { mutableStateOf(uiState.selectedInstitution.name) }
    var bankRailType by remember { mutableStateOf("ABA") }
    var bankRoutingInput by remember { mutableStateOf(uiState.selectedInstitution.defaultRoutingAba) }
    var bankAccountLast4Input by remember { mutableStateOf("") }
    var bankBalanceInput by remember { mutableStateOf("0.00") }

    // Direct Card & Luhn state
    var cardIssuerInput by remember { mutableStateOf(uiState.selectedInstitution.name) }
    var cardNetworkChoice by remember {
        mutableStateOf(uiState.selectedInstitution.cardNetworkHint.ifBlank { "Visa" })
    }
    var cardNumberInput by remember { mutableStateOf("") }
    var cardExpiryInput by remember { mutableStateOf("12/28") }

    // Plaid state
    var publicTokenInput by remember { mutableStateOf("") }
    var accessTokenInput by remember { mutableStateOf("") }
    var plaidTransferAmountInput by remember { mutableStateOf("50.00") }
    var plaidLegalNameInput by remember { mutableStateOf("CoreLens Account Holder") }

    // Node Wallet RPC state
    var nodeWalletInput by remember { mutableStateOf(uiState.selectedNodeWallet) }
    var rpcAddressInput by remember { mutableStateOf("") }
    var rpcAmountInput by remember { mutableStateOf("0.01") }

    // Runtime permissions state
    var permissionStatusNote by remember { mutableStateOf<String?>(null) }
    val runtimePermissions = remember {
        buildList {
            add(Manifest.permission.CAMERA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }
    var cameraGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var notifGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        cameraGranted = results[Manifest.permission.CAMERA] ?: cameraGranted
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifGranted = results[Manifest.permission.POST_NOTIFICATIONS] ?: notifGranted
        }
        permissionStatusNote = "Permissions updated: Camera=${if (cameraGranted) "Granted" else "Denied"} · Notifications=${if (notifGranted) "Granted" else "Denied"}"
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 0. Read / Write & Runtime Permissions Control
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionHeader(
                    title = "Read / Write & Device Permissions",
                    subtitle = "Network, WiFi, Biometric, NFC, Vibration, Camera QR & Notifications",
                    icon = Icons.Outlined.Security
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "INTERNET" to true,
                        "NETWORK_STATE" to true,
                        "WIFI_STATE" to true,
                        "BIOMETRIC" to true,
                        "NFC" to true,
                        "VIBRATE" to true,
                        "CAMERA" to cameraGranted,
                        "NOTIFICATIONS" to notifGranted
                    ).forEach { (perm, granted) ->
                        StatusPill(
                            label = if (granted) "$perm: ON" else "$perm: REQ",
                            color = if (granted) ext.valid else MaterialTheme.colorScheme.secondary,
                            containerColor = (if (granted) ext.valid else MaterialTheme.colorScheme.secondary).copy(alpha = 0.14f)
                        )
                    }
                }
                OutlinedButton(
                    onClick = { permissionLauncher.launch(runtimePermissions) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("grant_runtime_permissions_button")
                ) {
                    Text("Grant Camera & Notification Permissions")
                }
                permissionStatusNote?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = ext.valid)
                }
            }
        }

        // 1. Live Crypto Address Validator + Direct External Wallet Connection
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionHeader(
                    title = "Live Crypto Address Validator & Direct Connect",
                    subtitle = "Validate checksum + RPC balance or link external wallet into Vault",
                    icon = Icons.Outlined.VerifiedUser
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    validatorChains.forEach { chain ->
                        FilterChip(
                            selected = cryptoChainHint == chain,
                            onClick = { cryptoChainHint = chain },
                            label = { Text(chain) }
                        )
                    }
                }
                OutlinedTextField(
                    value = cryptoAddrInput,
                    onValueChange = { cryptoAddrInput = it },
                    label = { Text("Public Address ($cryptoChainHint)") },
                    textStyle = MonoTextStyle,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_crypto_validator_input")
                )
                OutlinedTextField(
                    value = externalWalletLabel,
                    onValueChange = { externalWalletLabel = it },
                    label = { Text("Wallet Label (optional when linking directly)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.activeWallet?.let { w ->
                        OutlinedButton(
                            onClick = { cryptoAddrInput = w.receiveAddress },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Use Active")
                        }
                    }
                    Button(
                        onClick = { viewModel.validateCryptoLive(cryptoAddrInput, cryptoChainHint) },
                        enabled = !uiState.isValidating && cryptoAddrInput.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("run_crypto_validator_button")
                    ) {
                        if (uiState.isValidating) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Validate On-Chain")
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        val targetNet = mapValidatorChainToWalletNetwork(cryptoChainHint)
                        viewModel.connectExternalCryptoWallet(externalWalletLabel, cryptoAddrInput, targetNet)
                    },
                    enabled = cryptoAddrInput.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("connect_external_wallet_button")
                ) {
                    Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = "Connect external wallet")
                    Spacer(Modifier.width(6.dp))
                    Text("Validate & Connect External Wallet Directly")
                }
                uiState.cryptoValidationReport?.let { rep ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (rep.valid) ext.valid.copy(alpha = 0.12f) else MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, if (rep.valid) ext.valid else MaterialTheme.colorScheme.error)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (rep.valid) rep.onChainStatus else (rep.errorMessage ?: "Invalid address"),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (rep.valid) ext.valid else MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Bold
                            )
                            KeyValueRow("Network", rep.networkLabel)
                            KeyValueRow("Type", rep.classification)
                            KeyValueRow("Live Balance", rep.balanceDisplay, monoValue = true)
                            KeyValueRow("Activity", "${rep.txCountOrNonce} (${rep.latencyMs}ms)", monoValue = true)
                        }
                    }
                }
            }
        }

        // 2. IBM, Visa, Visa Plus, Discover, Mastercard, Capital One, Credit One & Mainstream Banks Directory
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionHeader(
                    title = "Banks & Cards Directory (${BankAndCardCatalog.institutions.size})",
                    subtitle = "IBM, Visa, Visa Plus, Discover, Mastercard, Capital One, Credit One & mainstream banks",
                    icon = Icons.Outlined.AccountBalance
                )
                OutlinedTextField(
                    value = bankSearchQuery,
                    onValueChange = { bankSearchQuery = it },
                    label = { Text("Search bank or card (IBM, Visa Plus, Capital One, Chase…)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank_directory_search_input")
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${BankAndCardCatalog.institutions.size})") }
                    )
                    InstitutionCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filteredInstitutions.forEach { inst ->
                        val selected = uiState.selectedInstitution.id == inst.id
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .clickable {
                                    viewModel.selectInstitution(inst)
                                    bankInstitutionInput = inst.name
                                    cardIssuerInput = inst.name
                                    if (inst.defaultRoutingAba.isNotBlank()) {
                                        bankRailType = "ABA"
                                        bankRoutingInput = inst.defaultRoutingAba
                                        fiatIdInput = inst.defaultRoutingAba
                                    } else if (inst.swiftBic.isNotBlank()) {
                                        bankRailType = "SWIFT"
                                        bankRoutingInput = inst.swiftBic
                                        fiatIdInput = inst.swiftBic
                                    }
                                    if (inst.cardNetworkHint.isNotBlank()) {
                                        cardNetworkChoice = inst.cardNetworkHint
                                    }
                                }
                                .testTag("institution_chip_${inst.id}")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(inst.shortLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = inst.defaultRoutingAba.ifBlank { inst.swiftBic.ifBlank { inst.cardNetworkHint } },
                                    style = MonoTextStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Selected: ${uiState.selectedInstitution.name} · Rails: ${uiState.selectedInstitution.supportedRails.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // 3. Manual & Direct Bank + Card Linking with Live Validators (ABA / IBAN / SWIFT / Sort Code / Luhn)
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionHeader(
                    title = "Fiat, Bank Rail & Card Luhn Validator",
                    subtitle = "ISO-13616 IBAN MOD-97, US ABA, SWIFT/BIC, Sort Code & Card Luhn Check",
                    icon = Icons.Outlined.AccountBalance
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    fiatUnits.forEach { unit ->
                        FilterChip(
                            selected = fiatCode == unit.code,
                            onClick = { fiatCode = unit.code },
                            label = { Text(unit.code) }
                        )
                    }
                }
                OutlinedTextField(
                    value = fiatIdInput,
                    onValueChange = { fiatIdInput = it },
                    label = { Text("Card Number (Luhn) / IBAN / ABA / SWIFT / Sort Code") },
                    placeholder = { Text("e.g. 021000021, DE89370400440532013000, or BIN/Card") },
                    textStyle = MonoTextStyle,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_fiat_validator_input")
                )
                Button(
                    onClick = { viewModel.validateFiatLive(fiatIdInput, fiatCode) },
                    enabled = !uiState.isValidating && fiatIdInput.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("run_fiat_validator_button")
                ) {
                    Text("Validate Rail / Luhn & Live FX")
                }
                uiState.fiatValidationReport?.let { rep ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (rep.valid) ext.valid.copy(alpha = 0.12f) else MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, if (rep.valid) ext.valid else MaterialTheme.colorScheme.error)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (rep.valid) rep.standard else (rep.errorMessage ?: "Invalid identifier"),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (rep.valid) ext.valid else MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Bold
                            )
                            KeyValueRow("Normalized", rep.normalizedValue, monoValue = true)
                            KeyValueRow("Country / Rail", rep.countryOrRegion)
                            KeyValueRow("Detail", rep.detail)
                            KeyValueRow("Live FX", rep.liveFxSummary, monoValue = true)
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Link Bank Account Manually & Directly (with Validator)", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("ABA", "IBAN", "SWIFT", "SORT_CODE").forEach { rail ->
                        FilterChip(
                            selected = bankRailType == rail,
                            onClick = { bankRailType = rail },
                            label = { Text(rail) }
                        )
                    }
                }
                OutlinedTextField(
                    value = bankInstitutionInput,
                    onValueChange = { bankInstitutionInput = it },
                    label = { Text("Bank / Institution Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bankRoutingInput,
                    onValueChange = { bankRoutingInput = it },
                    label = { Text("Validated $bankRailType Routing / IBAN / BIC") },
                    singleLine = true,
                    textStyle = MonoTextStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("direct_bank_routing_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bankAccountLast4Input,
                        onValueChange = { bankAccountLast4Input = it },
                        label = { Text("Account # / Last 4") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = MonoTextStyle,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("direct_bank_account_input")
                    )
                    OutlinedTextField(
                        value = bankBalanceInput,
                        onValueChange = { bankBalanceInput = it },
                        label = { Text("Balance ($fiatCode)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = MonoTextStyle,
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        viewModel.connectDirectBankAccount(
                            institutionName = bankInstitutionInput,
                            railType = bankRailType,
                            routingOrIban = bankRoutingInput,
                            accountNumberOrLast4 = bankAccountLast4Input,
                            currencyCode = fiatCode,
                            balanceAmountInput = bankBalanceInput
                        )
                    },
                    enabled = bankRoutingInput.isNotBlank() && bankAccountLast4Input.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("link_bank_directly_button")
                ) {
                    Text("Validate & Link Bank Directly")
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SectionHeader(
                    title = "Link Card (IBM, Visa, Visa Plus, Discover, Mastercard, Capital One, Credit One)",
                    subtitle = "ISO/IEC 7812 Luhn verified & masked in encrypted Vault",
                    icon = Icons.Outlined.CreditCard
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BankAndCardCatalog.cardNetworks.forEach { net ->
                        FilterChip(
                            selected = cardNetworkChoice == net,
                            onClick = { cardNetworkChoice = net },
                            label = { Text(net) }
                        )
                    }
                }
                OutlinedTextField(
                    value = cardIssuerInput,
                    onValueChange = { cardIssuerInput = it },
                    label = { Text("Card Issuer (IBM, Capital One, Credit One, Chase…)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cardNumberInput,
                        onValueChange = { cardNumberInput = it },
                        label = { Text("Card Number (Luhn Check)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = MonoTextStyle,
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("direct_card_number_input")
                    )
                    OutlinedTextField(
                        value = cardExpiryInput,
                        onValueChange = { cardExpiryInput = it },
                        label = { Text("MM/YY") },
                        singleLine = true,
                        textStyle = MonoTextStyle,
                        modifier = Modifier
                            .weight(0.6f)
                            .testTag("direct_card_expiry_input")
                    )
                }
                OutlinedButton(
                    onClick = {
                        viewModel.connectCardAccount(
                            issuerName = cardIssuerInput,
                            cardNetworkHint = cardNetworkChoice,
                            cardNumberInput = cardNumberInput,
                            expiryMmYy = cardExpiryInput
                        )
                    },
                    enabled = cardNumberInput.isNotBlank() && cardExpiryInput.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("link_card_directly_button")
                ) {
                    Text("Validate Luhn & Link Card")
                }
            }
        }

        // 4. Live Plaid Production Banking Connector
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionHeader(
                    title = "${uiState.plaidEnvironment.label} Bank Link (${uiState.selectedInstitution.shortLabel})",
                    subtitle = "Connect checking/savings via ${uiState.plaidEnvironment.baseUrl}",
                    icon = Icons.Outlined.AccountBalance
                )
                StatusPill(
                    label = "LIVE PRODUCTION · ${uiState.plaidEnvironment.baseUrl}",
                    color = ext.valid,
                    containerColor = ext.valid.copy(alpha = 0.14f)
                )
                Button(
                    onClick = { viewModel.createPlaidLinkToken() },
                    enabled = !uiState.plaidLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("create_plaid_link_token_button")
                ) {
                    Text(
                        if (uiState.plaidLoading) {
                            "Contacting ${uiState.plaidEnvironment.label}…"
                        } else {
                            "1. Create Plaid Link Token (${uiState.selectedInstitution.plaidInstitutionHint})"
                        }
                    )
                }

                uiState.plaidLinkToken?.let { lt ->
                    CopyableMonoBlock(
                        label = "Plaid link_token (Expires: ${lt.expiration.ifBlank { "30m" }})",
                        value = lt.linkToken,
                        testTag = "plaid_link_token_value"
                    )
                    lt.hostedLinkUrl?.let { hostedUrl ->
                        OutlinedButton(
                            onClick = { runCatching { uriHandler.openUri(hostedUrl) } },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "Open Plaid Hosted Link")
                            Spacer(Modifier.width(6.dp))
                            Text("Launch Plaid Hosted Link")
                        }
                    }
                }

                OutlinedTextField(
                    value = publicTokenInput,
                    onValueChange = { publicTokenInput = it },
                    label = { Text("2. Plaid public_token (from Plaid Link)") },
                    singleLine = true,
                    textStyle = MonoTextStyle,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { viewModel.exchangePlaidPublicToken(publicTokenInput) },
                    enabled = !uiState.plaidLoading && publicTokenInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Exchange public_token & Sync Bank Accounts")
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                OutlinedTextField(
                    value = accessTokenInput,
                    onValueChange = { accessTokenInput = it },
                    label = { Text("Direct access_token (blank = use PLAID_ACCESS_TOKEN Secret)") },
                    singleLine = true,
                    textStyle = MonoTextStyle,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { viewModel.connectPlaidAccessToken(accessTokenInput.ifBlank { null }) },
                    enabled = !uiState.plaidLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Connect Directly with Plaid access_token")
                }

                if (uiState.plaidAccounts.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Linked Live Bank Accounts (Tap to select for Buy/Sell ACH):", style = MaterialTheme.typography.labelLarge)
                    uiState.plaidAccounts.forEach { acc ->
                        val selected = uiState.selectedPlaidAccountId == acc.accountId
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.selectPlaidAccount(acc.accountId) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${acc.name} (**${acc.mask})", style = MaterialTheme.typography.titleSmall)
                                    val achNote = if (acc.routingNumber.isNotBlank()) {
                                        "ABA ${acc.routingNumber} · ${acc.accountNumberMask}"
                                    } else {
                                        "${acc.type} / ${acc.subtype}"
                                    }
                                    Text(achNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "$${String.format(Locale.US, "%,.2f", acc.currentUsd)} ${acc.isoCurrencyCode}",
                                        style = MonoTextStyle,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (selected) {
                                        StatusPill(
                                            label = "Active ACH",
                                            color = ext.valid,
                                            containerColor = ext.valid.copy(alpha = 0.14f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Direct Plaid ACH Deposit & Withdraw", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = plaidTransferAmountInput,
                        onValueChange = { plaidTransferAmountInput = it },
                        label = { Text("USD Amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        textStyle = MonoTextStyle,
                        modifier = Modifier.weight(0.9f).testTag("plaid_transfer_amount_input")
                    )
                    OutlinedTextField(
                        value = plaidLegalNameInput,
                        onValueChange = { plaidLegalNameInput = it },
                        label = { Text("Account Holder Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1.1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.executePlaidBankTransfer(plaidTransferAmountInput, "deposit", plaidLegalNameInput)
                        },
                        enabled = !uiState.plaidLoading,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("plaid_deposit_button")
                    ) {
                        Text("ACH Deposit")
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.executePlaidBankTransfer(plaidTransferAmountInput, "withdraw", plaidLegalNameInput)
                        },
                        enabled = !uiState.plaidLoading,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("plaid_withdraw_button")
                    ) {
                        Text("ACH Withdraw")
                    }
                }
            }
        }

        // 5. Bitcoin Core Mainnet Node Wallet RPC Bridge
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionHeader(
                    title = "Bitcoin Core Node Wallet RPCs (Read & Write)",
                    subtitle = "Autopiloted Mainnet JSON-RPC wallet control (listwallets, getbalance, sendtoaddress)",
                    icon = Icons.Outlined.Terminal
                )
                OutlinedTextField(
                    value = nodeWalletInput,
                    onValueChange = {
                        nodeWalletInput = it
                        viewModel.updateSelectedNodeWallet(it)
                    },
                    label = { Text("Node Wallet Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = { viewModel.refreshNodeWallets() }) { Text("listwallets") }
                    OutlinedButton(onClick = { viewModel.executeNodeWalletCommand("createwallet", "\"$nodeWalletInput\"") }) { Text("createwallet") }
                    OutlinedButton(onClick = { viewModel.executeNodeWalletCommand("getbalance") }) { Text("getbalance") }
                    OutlinedButton(onClick = { viewModel.executeNodeWalletCommand("getnewaddress") }) { Text("getnewaddress") }
                    OutlinedButton(onClick = { viewModel.executeNodeWalletCommand("listunspent") }) { Text("listunspent") }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = rpcAddressInput,
                        onValueChange = { rpcAddressInput = it },
                        label = { Text("sendtoaddress target") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = rpcAmountInput,
                        onValueChange = { rpcAmountInput = it },
                        label = { Text("BTC") },
                        singleLine = true,
                        modifier = Modifier.weight(0.6f)
                    )
                }
                Button(
                    onClick = {
                        viewModel.executeNodeWalletCommand(
                            method = "sendtoaddress",
                            paramsText = "\"${rpcAddressInput.trim()}\", $rpcAmountInput"
                        )
                    },
                    enabled = rpcAddressInput.isNotBlank() && !uiState.nodeWalletLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (uiState.nodeWalletLoading) "Executing RPC..." else "Execute Node sendtoaddress")
                }
                val out = uiState.nodeWalletRpcOutput
                if (!out.isNullOrBlank()) {
                    CopyableMonoBlock(
                        label = "Node Wallet RPC Output",
                        value = out,
                        testTag = "node_wallet_rpc_output",
                        maxLines = 8
                    )
                }
            }
        }

        // 6. Custom 3rd-Party Wallets, dApps, Webhooks & Servers
        WalletCustomConnectorsCard(uiState = uiState, viewModel = viewModel)
    }
}

private fun mapValidatorChainToWalletNetwork(chainHint: String): WalletNetwork = when {
    chainHint.contains("Polygon", true) -> WalletNetwork.POLYGON_MAINNET
    chainHint.contains("Arbitrum", true) -> WalletNetwork.ARBITRUM_MAINNET
    chainHint.contains("Base", true) -> WalletNetwork.BASE_MAINNET
    chainHint.contains("BNB", true) || chainHint.contains("BSC", true) -> WalletNetwork.BSC_MAINNET
    chainHint.contains("Avalanche", true) -> WalletNetwork.AVAX_MAINNET
    chainHint.contains("Litecoin", true) -> WalletNetwork.LTC_MAINNET
    chainHint.contains("Dogecoin", true) -> WalletNetwork.DOGE_MAINNET
    chainHint.contains("Ethereum", true) -> WalletNetwork.ETH_MAINNET
    else -> WalletNetwork.BTC_MAINNET
}
