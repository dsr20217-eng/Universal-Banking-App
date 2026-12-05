package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.AddressValidator
import com.example.core.BankAndCardCatalog
import com.example.core.BankCardInstitutionSpec
import com.example.core.BitcoinChain
import com.example.core.BitcoinCrypto
import com.example.core.EndpointConfiguration
import com.example.core.RpcCredentialMode
import com.example.core.FiatBankValidator
import com.example.core.FinancialUnitConverter
import com.example.core.wallet.Bip39Mnemonic
import com.example.core.wallet.BitcoinTxBuilder
import com.example.core.wallet.BitcoinUtxo
import com.example.core.wallet.DerivedAddressEntry
import com.example.core.wallet.Erc20BalanceSnapshot
import com.example.core.wallet.Erc20Codec
import com.example.core.wallet.Erc20TokenSpec
import com.example.core.wallet.EvmTxBuilder
import com.example.core.wallet.HdWalletEngine
import com.example.core.wallet.WalletNetwork
import com.example.core.DeviceSystemTelemetry
import com.example.data.local.AlgoFlowEntity
import com.example.data.local.AutoSavedSettings
import com.example.data.local.CoreLensRepository
import com.example.data.local.CustomConnectorEntity
import com.example.data.local.WalletAccountEntity
import com.example.data.local.WalletTxRecordEntity
import com.example.data.local.WalletVault
import com.example.data.remote.CoreLensAiService
import com.example.data.rpc.BitcoinRpcClient
import com.example.data.rpc.BridgeRouteQuote
import com.example.data.rpc.BridgeStakeFuturesClient
import com.example.data.rpc.EvmDexSwapQuote
import com.example.data.rpc.FuturesTickerSnapshot
import com.example.data.rpc.LiveCryptoValidationReport
import com.example.data.rpc.LiveFiatValidationReport
import com.example.data.rpc.LiveNetworkValidatorClient
import com.example.data.rpc.PlaidAccountSnapshot
import com.example.data.rpc.PlaidApiEnvironment
import com.example.data.rpc.PlaidLinkTokenResult
import com.example.data.rpc.PlaidLinkedWalletItem
import com.example.data.rpc.PlaidLiveClient
import com.example.data.rpc.RpcConnectionConfig
import com.example.data.rpc.SpotTradeQuote
import com.example.data.rpc.StakingYieldSnapshot
import com.example.data.rpc.StrategyPermutationEngine
import com.example.data.rpc.StrategyPermutationResult
import com.example.data.rpc.StripeLiveBalanceSnapshot
import com.example.data.rpc.StripeLiveClient
import com.example.data.rpc.SwapAndTradeClient
import com.example.data.rpc.WalletNetworkClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.util.Locale

data class SignedTxPreview(
    val walletId: Long,
    val network: WalletNetwork,
    val rawHex: String,
    val txHash: String,
    val toAddress: String,
    val amountDisplay: String,
    val feeDisplay: String,
    val virtualBytes: Int,
    val spendSatsOrWei: BigInteger,
    val remainingUtxos: List<BitcoinUtxo>,
    val erc20TokenSymbol: String? = null
)

data class WalletUiState(
    val wallets: List<WalletAccountEntity> = emptyList(),
    val activeWallet: WalletAccountEntity? = null,
    val txHistory: List<WalletTxRecordEntity> = emptyList(),
    val settings: AutoSavedSettings = AutoSavedSettings(),
    val isPinLocked: Boolean = false,
    val pinError: String? = null,
    val selectedSubTab: Int = 0, // 0=Activity, 1=Buy/Sell & Swap, 2=Validators & Bank, 3=HD & Keys
    val isSyncing: Boolean = false,
    val isSending: Boolean = false,
    val btcPriceUsd: Double = 95_000.0,
    val ethPriceUsd: Double = 3_200.0,
    val cryptoPricesUsd: Map<String, Double> = emptyMap(),
    val recommendedFeeSatPerVb: Long = 5L,
    val evmNonce: Long = 0L,
    val evmGasPriceGwei: Long = 15L,
    val parsedUtxos: List<BitcoinUtxo> = emptyList(),
    val erc20Balances: List<Erc20BalanceSnapshot> = emptyList(),
    val derivedAddresses: List<DerivedAddressEntry> = emptyList(),
    val syncSourceLabel: String = "",
    val lastStatusMessage: String? = null,
    val lastErrorMessage: String? = null,
    val revealedMnemonicOrKey: String? = null,
    val revealedWif: String? = null,
    val signedMessageSignature: String? = null,
    val signedTxPreview: SignedTxPreview? = null,
    val nodeWallets: List<String> = emptyList(),
    val selectedNodeWallet: String = "corelens_hot",
    val nodeWalletRpcOutput: String? = null,
    val nodeWalletLoading: Boolean = false,
    val plaidAccounts: List<PlaidAccountSnapshot> = emptyList(),
    val plaidInstitutionName: String = "",
    val selectedInstitution: BankCardInstitutionSpec = BankAndCardCatalog.institutions.first(),
    val plaidLinkToken: PlaidLinkTokenResult? = null,
    val selectedPlaidAccountId: String = "",
    val plaidLoading: Boolean = false,
    val plaidEnvironment: PlaidApiEnvironment = PlaidApiEnvironment.PRODUCTION,
    val spotQuote: SpotTradeQuote? = null,
    val dexSwapQuote: EvmDexSwapQuote? = null,
    val isTrading: Boolean = false,
    val tradeStatusMessage: String? = null,
    val tradeError: String? = null,
    val cryptoValidationReport: LiveCryptoValidationReport? = null,
    val fiatValidationReport: LiveFiatValidationReport? = null,
    val isValidating: Boolean = false,
    val validatorError: String? = null,
    val mainBalanceWallet: WalletAccountEntity? = null,
    val customConnectors: List<CustomConnectorEntity> = emptyList(),
    val stripeBalance: StripeLiveBalanceSnapshot? = null,
    val stripeLoading: Boolean = false,
    val stripeMessage: String? = null,
    val stripeError: String? = null,
    val bridgeQuote: BridgeRouteQuote? = null,
    val lidoStaking: StakingYieldSnapshot? = null,
    val solanaStaking: StakingYieldSnapshot? = null,
    val futuresTicker: FuturesTickerSnapshot? = null,
    val strategyPermutations: List<StrategyPermutationResult> = emptyList(),
    val aiStrategyAdvice: String? = null,
    val defiLoading: Boolean = false,
    val defiError: String? = null,
    val defiStatus: String? = null,
    val showCreateDialog: Boolean = false,
    val showImportDialog: Boolean = false,
    val showSendDialog: Boolean = false,
    val showReceiveDialog: Boolean = false,
    val showVaultSignDialog: Boolean = false,
    val showPinSetupDialog: Boolean = false
)

class WalletViewModel(
    private val repository: CoreLensRepository,
    private val vault: WalletVault = WalletVault(),
    private val networkClient: WalletNetworkClient = WalletNetworkClient(),
    private val bitcoinRpcClient: BitcoinRpcClient = BitcoinRpcClient(),
    private val plaidClient: PlaidLiveClient = PlaidLiveClient(),
    private val swapClient: SwapAndTradeClient = SwapAndTradeClient(),
    private val validatorClient: LiveNetworkValidatorClient = LiveNetworkValidatorClient(),
    private val stripeClient: StripeLiveClient = StripeLiveClient(),
    private val bridgeClient: BridgeStakeFuturesClient = BridgeStakeFuturesClient(),
    private val aiService: CoreLensAiService = CoreLensAiService()
) : ViewModel() {

    private val _uiState = MutableStateFlow(WalletUiState())
    val uiState: StateFlow<WalletUiState> = _uiState.asStateFlow()

    private var pinUnlockedThisSession = false

    companion object {
        const val WALLET_TYPE_HD = "HD_MNEMONIC"
        const val WALLET_TYPE_IMPORTED = "IMPORTED_KEY"
        const val WALLET_TYPE_PLAID = "PLAID_LINKED"
        const val WALLET_TYPE_BANK_DIRECT = "BANK_DIRECT"
        const val WALLET_TYPE_CARD = "CARD_LINKED"
        const val WALLET_TYPE_WATCH = "WATCH_CONNECTED"
    }

    init {
        viewModelScope.launch {
            combine(
                repository.walletAccounts,
                repository.walletTransactions,
                repository.preferences.settingsFlow,
                repository.marketQuotes
            ) { wallets, allTxs, settings, quotes ->
                val priceMap = buildMap {
                    quotes.forEach { q ->
                        if (q.priceUsd > 0.0) put(q.symbol.uppercase(Locale.US), q.priceUsd)
                    }
                    putIfAbsent("USDC", 1.0)
                    putIfAbsent("USDT", 1.0)
                    putIfAbsent("DAI", 1.0)
                }
                val btcPrice = priceMap["BTC"] ?: 95_000.0
                val ethPrice = priceMap["ETH"] ?: 3_200.0
                val active = wallets.firstOrNull { it.id == settings.activeWalletId } ?: wallets.firstOrNull()
                val mainBalWallet = wallets.firstOrNull { it.id == settings.mainBalanceWalletId } ?: active
                val shouldLock = settings.isWalletPinEnabled && !pinUnlockedThisSession
                Triple(
                    wallets to active,
                    Triple(allTxs, settings, mainBalWallet),
                    Triple(btcPrice, ethPrice, priceMap to shouldLock)
                )
            }.collect { (walletsPair, txSettingsTriple, marketLock) ->
                val (wallets, active) = walletsPair
                val (allTxs, settings, mainWallet) = txSettingsTriple
                val (btcPrice, ethPrice, priceLock) = marketLock
                val (priceMap, shouldLock) = priceLock
                val activeTxs = if (active != null) {
                    allTxs.filter { it.walletId == active.id }
                } else {
                    emptyList()
                }
                val utxos = active?.let { decodeUtxosJson(it.utxoJsonCache) }.orEmpty()
                _uiState.update { state ->
                    val changedWallet = state.activeWallet?.id != active?.id
                    state.copy(
                        wallets = wallets,
                        activeWallet = active,
                        mainBalanceWallet = mainWallet,
                        txHistory = activeTxs,
                        settings = settings,
                        isPinLocked = shouldLock,
                        btcPriceUsd = btcPrice,
                        ethPriceUsd = ethPrice,
                        cryptoPricesUsd = priceMap,
                        parsedUtxos = utxos,
                        erc20Balances = if (changedWallet) emptyList() else state.erc20Balances,
                        derivedAddresses = if (changedWallet) emptyList() else state.derivedAddresses,
                        revealedMnemonicOrKey = if (changedWallet) null else state.revealedMnemonicOrKey,
                        revealedWif = if (changedWallet) null else state.revealedWif,
                        dexSwapQuote = if (changedWallet) null else state.dexSwapQuote
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.customConnectors.collect { connectors ->
                _uiState.update { it.copy(customConnectors = connectors) }
            }
        }
    }

    fun selectSubTab(index: Int) {
        _uiState.update { it.copy(selectedSubTab = index) }
    }

    fun selectWallet(walletId: Long) {
        viewModelScope.launch {
            repository.preferences.setActiveWalletId(walletId)
        }
    }

    fun clearBannerMessages() {
        _uiState.update { it.copy(lastStatusMessage = null, lastErrorMessage = null) }
    }

    fun setDialogState(
        create: Boolean? = null,
        import: Boolean? = null,
        send: Boolean? = null,
        receive: Boolean? = null,
        vaultSign: Boolean? = null,
        pinSetup: Boolean? = null
    ) {
        _uiState.update { state ->
            state.copy(
                showCreateDialog = create ?: state.showCreateDialog,
                showImportDialog = import ?: state.showImportDialog,
                showSendDialog = send ?: state.showSendDialog,
                showReceiveDialog = receive ?: state.showReceiveDialog,
                showVaultSignDialog = vaultSign ?: state.showVaultSignDialog,
                showPinSetupDialog = pinSetup ?: state.showPinSetupDialog,
                signedTxPreview = if (send == false) null else state.signedTxPreview,
                revealedMnemonicOrKey = if (vaultSign == false) null else state.revealedMnemonicOrKey,
                revealedWif = if (vaultSign == false) null else state.revealedWif
            )
        }
    }

    fun unlockWithPin(pin: String) {
        val settings = _uiState.value.settings
        if (WalletVault.verifyPin(pin, settings.walletPinSalt, settings.walletPinHash)) {
            pinUnlockedThisSession = true
            _uiState.update { it.copy(isPinLocked = false, pinError = null) }
        } else {
            _uiState.update { it.copy(pinError = "Incorrect vault PIN") }
        }
    }

    fun configureWalletPin(newPin: String) {
        viewModelScope.launch {
            val cleaned = newPin.trim()
            if (cleaned.length < 4) {
                _uiState.update { it.copy(lastErrorMessage = "PIN must be at least 4 digits.") }
                return@launch
            }
            val salt = WalletVault.generateSaltHex()
            val hash = WalletVault.hashPin(cleaned, salt)
            pinUnlockedThisSession = true
            repository.preferences.setWalletPin(hash, salt)
            _uiState.update {
                it.copy(
                    showPinSetupDialog = false,
                    isPinLocked = false,
                    lastStatusMessage = "AES-256-GCM vault PIN lock enabled."
                )
            }
        }
    }

    fun removeWalletPin() {
        viewModelScope.launch {
            pinUnlockedThisSession = true
            repository.preferences.clearWalletPin()
            _uiState.update {
                it.copy(
                    showPinSetupDialog = false,
                    isPinLocked = false,
                    lastStatusMessage = "Vault PIN lock removed."
                )
            }
        }
    }

    fun createHdWallet(
        name: String,
        network: WalletNetwork,
        wordCount: Int = 12,
        passphrase: String = ""
    ) {
        viewModelScope.launch {
            runCatching {
                val walletName = name.trim().ifBlank { "${network.ticker} Live Vault" }
                val mnemonic = Bip39Mnemonic.generateMnemonic(wordCount)
                val bundle = HdWalletEngine.deriveWalletBundle(
                    mnemonic = mnemonic,
                    passphrase = passphrase,
                    network = network,
                    accountIndex = 0,
                    addressIndex = 0
                )
                val encrypted = vault.encryptSecret(encodeSecretPayload(mnemonic, passphrase))
                val entity = WalletAccountEntity(
                    name = walletName,
                    walletType = WALLET_TYPE_HD,
                    networkId = network.id,
                    derivationPath = bundle.receivePath,
                    receiveAddress = bundle.receiveAddress,
                    changeAddress = bundle.changeAddress,
                    nextAddressIndex = 0,
                    encryptedSecretCiphertext = encrypted.ciphertextBase64,
                    encryptedSecretIv = encrypted.ivBase64,
                    xpubOrPublicKey = bundle.accountXpub,
                    confirmedBalanceRaw = "0",
                    isBackedUp = false,
                    notes = "BIP-39 $wordCount-word HD (${bundle.accountPath})"
                )
                val id = repository.saveWalletAccount(entity)
                repository.preferences.setActiveWalletId(id)
                id
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        showCreateDialog = false,
                        lastStatusMessage = "Created hardware-encrypted ${network.displayName} HD wallet.",
                        lastErrorMessage = null
                    )
                }
                syncActiveWallet()
            }.onFailure { err ->
                _uiState.update { it.copy(lastErrorMessage = err.message ?: "Failed to create HD wallet") }
            }
        }
    }

    fun importWallet(
        name: String,
        secretInput: String,
        passphrase: String = "",
        network: WalletNetwork
    ) {
        viewModelScope.launch {
            runCatching {
                val cleaned = secretInput.trim()
                require(cleaned.isNotEmpty()) { "Enter a 12/24-word mnemonic or WIF/hex private key." }
                val looksLikeMnemonic = cleaned.contains(" ")

                if (looksLikeMnemonic) {
                    val words = Bip39Mnemonic.validateMnemonic(cleaned).getOrThrow()
                    val normalized = words.joinToString(" ")
                    val bundle = HdWalletEngine.deriveWalletBundle(
                        mnemonic = normalized,
                        passphrase = passphrase,
                        network = network,
                        accountIndex = 0,
                        addressIndex = 0
                    )
                    val encrypted = vault.encryptSecret(encodeSecretPayload(normalized, passphrase))
                    val entity = WalletAccountEntity(
                        name = name.trim().ifBlank { "Imported ${network.ticker} HD" },
                        walletType = WALLET_TYPE_HD,
                        networkId = network.id,
                        derivationPath = bundle.receivePath,
                        receiveAddress = bundle.receiveAddress,
                        changeAddress = bundle.changeAddress,
                        nextAddressIndex = 0,
                        encryptedSecretCiphertext = encrypted.ciphertextBase64,
                        encryptedSecretIv = encrypted.ivBase64,
                        xpubOrPublicKey = bundle.accountXpub,
                        isBackedUp = true,
                        notes = "Imported BIP-39 ${words.size}-word HD wallet"
                    )
                    val id = repository.saveWalletAccount(entity)
                    repository.preferences.setActiveWalletId(id)
                } else {
                    val decoded = HdWalletEngine.parsePrivateKeyInput(cleaned)
                    val addr = HdWalletEngine.addressFromPrivateKey(
                        privateKey32 = decoded.privateKey,
                        network = network,
                        compressed = decoded.compressed
                    )
                    val pubHex = BitcoinCrypto.bytesToHex(
                        com.example.core.wallet.Secp256k1.derivePublicKey(decoded.privateKey, decoded.compressed)
                    )
                    val keyHex = BitcoinCrypto.bytesToHex(decoded.privateKey)
                    val encrypted = vault.encryptSecret("KEY:$keyHex")
                    val entity = WalletAccountEntity(
                        name = name.trim().ifBlank { "Imported ${network.ticker} Key" },
                        walletType = WALLET_TYPE_IMPORTED,
                        networkId = network.id,
                        derivationPath = "WIF/Hex Direct",
                        receiveAddress = addr,
                        changeAddress = addr,
                        nextAddressIndex = 0,
                        encryptedSecretCiphertext = encrypted.ciphertextBase64,
                        encryptedSecretIv = encrypted.ivBase64,
                        xpubOrPublicKey = pubHex,
                        isBackedUp = true,
                        notes = "Imported secp256k1 key"
                    )
                    val id = repository.saveWalletAccount(entity)
                    repository.preferences.setActiveWalletId(id)
                }
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        showImportDialog = false,
                        lastStatusMessage = "Imported & encrypted wallet in Android Keystore vault.",
                        lastErrorMessage = null
                    )
                }
                syncActiveWallet()
            }.onFailure { err ->
                _uiState.update { it.copy(lastErrorMessage = err.message ?: "Wallet import failed") }
            }
        }
    }

    // --- Live Plaid Banking Integration ---

    fun setPlaidEnvironment(env: PlaidApiEnvironment) {
        _uiState.update { it.copy(plaidEnvironment = env) }
    }

    fun createPlaidLinkToken() {
        val env = _uiState.value.plaidEnvironment
        viewModelScope.launch {
            _uiState.update { it.copy(plaidLoading = true, lastErrorMessage = null) }
            plaidClient.createLinkToken(environment = env)
                .onSuccess { linkResult ->
                    _uiState.update {
                        it.copy(
                            plaidLoading = false,
                            plaidLinkToken = linkResult,
                            lastStatusMessage = "${env.label} Link Token ready (${linkResult.linkToken.take(18)}…)."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(plaidLoading = false, lastErrorMessage = err.message ?: "Unable to create Plaid Link Token")
                    }
                }
        }
    }

    fun exchangePlaidPublicToken(publicToken: String) {
        val env = _uiState.value.plaidEnvironment
        viewModelScope.launch {
            if (publicToken.isBlank()) {
                _uiState.update { it.copy(lastErrorMessage = "Enter a Plaid public_token returned by Plaid Link.") }
                return@launch
            }
            _uiState.update { it.copy(plaidLoading = true, lastErrorMessage = null) }
            plaidClient.exchangePublicTokenAndFetchAccounts(publicToken, environment = env)
                .onSuccess { linked -> saveLinkedPlaidItem(linked) }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(plaidLoading = false, lastErrorMessage = err.message ?: "Public token exchange failed")
                    }
                }
        }
    }

    fun connectPlaidAccessToken(accessTokenOverride: String? = null) {
        val env = _uiState.value.plaidEnvironment
        viewModelScope.launch {
            _uiState.update { it.copy(plaidLoading = true, lastErrorMessage = null) }
            plaidClient.connectWithAccessToken(accessTokenOverride, environment = env)
                .onSuccess { linked -> saveLinkedPlaidItem(linked) }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(plaidLoading = false, lastErrorMessage = err.message ?: "Plaid access_token connect failed")
                    }
                }
        }
    }

    fun selectPlaidAccount(accountId: String) {
        _uiState.update { it.copy(selectedPlaidAccountId = accountId) }
    }

    private suspend fun saveLinkedPlaidItem(linked: PlaidLinkedWalletItem) {
        val cents = BigDecimal.valueOf(linked.totalCurrentUsd)
            .multiply(BigDecimal(100))
            .setScale(0, RoundingMode.HALF_UP)
            .toBigInteger()
            .toString()
        val secretPrefix = "PLAID:"
        val encrypted = vault.encryptSecret("$secretPrefix${linked.accessToken}")
        val accountsSummary = linked.accounts.joinToString(" · ") {
            "${it.name} (**${it.mask}): $${String.format(Locale.US, "%.2f", it.currentUsd)}"
        }
        val entity = WalletAccountEntity(
            name = "Plaid · ${linked.institutionName}",
            walletType = WALLET_TYPE_PLAID,
            networkId = WalletNetwork.BTC_MAINNET.id,
            derivationPath = "${linked.environment.label} Item ${linked.itemId.take(12)}",
            receiveAddress = linked.itemId,
            changeAddress = linked.institutionId,
            encryptedSecretCiphertext = encrypted.ciphertextBase64,
            encryptedSecretIv = encrypted.ivBase64,
            xpubOrPublicKey = accountsSummary,
            confirmedBalanceRaw = cents,
            isBackedUp = true,
            notes = "${linked.accounts.size} ${linked.environment.label} accounts · ${linked.latencyMs}ms",
            lastSyncedAt = System.currentTimeMillis()
        )
        val id = repository.saveWalletAccount(entity)
        repository.recordWalletTx(
            WalletTxRecordEntity(
                walletId = id,
                direction = "PLAID_LINK",
                txHash = linked.itemId,
                counterpartyAddress = linked.institutionName,
                amountDisplay = "$${String.format(Locale.US, "%,.2f", linked.totalCurrentUsd)} USD",
                feeDisplay = linked.environment.label,
                status = "CONNECTED",
                networkId = "plaid_production"
            )
        )
        repository.preferences.setActiveWalletId(id)
        _uiState.update {
            it.copy(
                plaidLoading = false,
                plaidAccounts = linked.accounts,
                plaidInstitutionName = linked.institutionName,
                selectedPlaidAccountId = linked.accounts.firstOrNull()?.accountId.orEmpty(),
                showCreateDialog = false,
                lastStatusMessage = "Connected ${linked.environment.label} (${linked.accounts.size} accounts, $${String.format(Locale.US, "%,.2f", linked.totalCurrentUsd)})."
            )
        }
    }

    fun selectInstitution(spec: BankCardInstitutionSpec) {
        _uiState.update { it.copy(selectedInstitution = spec) }
    }

    fun connectDirectBankAccount(
        institutionName: String,
        railType: String,
        routingOrIban: String,
        accountNumberOrLast4: String,
        currencyCode: String = "USD",
        balanceAmountInput: String = "0.00"
    ) {
        viewModelScope.launch {
            runCatching {
                val cleanInst = institutionName.trim().ifBlank { "Linked Bank" }
                val cleanAccount = accountNumberOrLast4.replace("[\\s-]".toRegex(), "")
                require(cleanAccount.length >= 4) { "Enter at least the last 4 digits of the account number." }
                val cleanCurrency = currencyCode.trim().uppercase(Locale.US).ifBlank { "USD" }
                val railResult = when (railType.uppercase(Locale.US)) {
                    "ABA" -> FiatBankValidator.validateUsAbaRouting(routingOrIban)
                    "IBAN" -> FiatBankValidator.validateIban(routingOrIban)
                    "SWIFT" -> FiatBankValidator.validateSwiftBic(routingOrIban)
                    "SORT_CODE" -> FiatBankValidator.validateUkSortCode(routingOrIban)
                    else -> FiatBankValidator.validateAutoFiatIdentifier(routingOrIban)
                }
                require(railResult.valid) { railResult.errorMessage ?: "Bank rail validation failed." }

                val parsedBalance = balanceAmountInput.trim().replace(",", "").toBigDecimalOrNull() ?: BigDecimal.ZERO
                require(parsedBalance >= BigDecimal.ZERO) { "Balance cannot be negative." }
                val cents = parsedBalance.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).toBigInteger().toString()
                val maskedAcct = "••${cleanAccount.takeLast(4)}"
                val encrypted = vault.encryptSecret("BANK_DIRECT:$cleanInst:${railResult.normalizedValue}:$maskedAcct")

                val entity = WalletAccountEntity(
                    name = "$cleanInst ($maskedAcct)",
                    walletType = WALLET_TYPE_BANK_DIRECT,
                    networkId = WalletNetwork.BTC_MAINNET.id,
                    derivationPath = "$cleanCurrency · ${railResult.standard}",
                    receiveAddress = railResult.normalizedValue,
                    changeAddress = cleanCurrency,
                    encryptedSecretCiphertext = encrypted.ciphertextBase64,
                    encryptedSecretIv = encrypted.ivBase64,
                    xpubOrPublicKey = "Acct $maskedAcct · ${railResult.countryOrRegion}",
                    confirmedBalanceRaw = cents,
                    isBackedUp = true,
                    notes = "${railResult.detail} · Direct Manual/Validated Rail",
                    lastSyncedAt = System.currentTimeMillis()
                )
                val id = repository.saveWalletAccount(entity)
                repository.recordWalletTx(
                    WalletTxRecordEntity(
                        walletId = id,
                        direction = "BANK_DIRECT_LINK",
                        txHash = railResult.normalizedValue,
                        counterpartyAddress = "$cleanInst ($maskedAcct)",
                        amountDisplay = "${parsedBalance.setScale(2, RoundingMode.HALF_UP).toPlainString()} $cleanCurrency",
                        feeDisplay = railResult.standard,
                        status = "VERIFIED",
                        networkId = "fiat_bank_direct"
                    )
                )
                repository.preferences.setActiveWalletId(id)
                cleanInst to maskedAcct
            }.onSuccess { (inst, masked) ->
                _uiState.update {
                    it.copy(
                        lastStatusMessage = "Validated & linked direct bank '$inst ($masked)' to Vault.",
                        lastErrorMessage = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(lastErrorMessage = err.message ?: "Direct bank link failed")
                }
            }
        }
    }

    fun connectCardAccount(
        issuerName: String,
        cardNetworkHint: String,
        cardNumberInput: String,
        expiryMmYy: String
    ) {
        viewModelScope.launch {
            runCatching {
                val cleanIssuer = issuerName.trim().ifBlank { "Card Issuer" }
                val expiryClean = expiryMmYy.trim()
                val expiryRegex = Regex("^(0[1-9]|1[0-2])/?(\\d{2}|\\d{4})$")
                require(expiryRegex.matches(expiryClean)) { "Enter valid expiry in MM/YY format." }
                val cardValidation = FiatBankValidator.validateCardNumber(cardNumberInput, cardNetworkHint)
                require(cardValidation.valid) { cardValidation.errorMessage ?: "Card number failed Luhn check." }

                val encrypted = vault.encryptSecret("CARD:${cardValidation.normalizedValue}:$expiryClean")
                val entity = WalletAccountEntity(
                    name = "$cleanIssuer · ${cardNetworkHint.ifBlank { "Card" }} (${cardValidation.normalizedValue.takeLast(4)})",
                    walletType = WALLET_TYPE_CARD,
                    networkId = WalletNetwork.BTC_MAINNET.id,
                    derivationPath = "${cardValidation.standard} · Exp $expiryClean",
                    receiveAddress = cardValidation.normalizedValue,
                    changeAddress = cleanIssuer,
                    encryptedSecretCiphertext = encrypted.ciphertextBase64,
                    encryptedSecretIv = encrypted.ivBase64,
                    xpubOrPublicKey = cardValidation.detail,
                    confirmedBalanceRaw = "0",
                    isBackedUp = true,
                    notes = "$cleanIssuer · ${cardValidation.detail}",
                    lastSyncedAt = System.currentTimeMillis()
                )
                val id = repository.saveWalletAccount(entity)
                repository.recordWalletTx(
                    WalletTxRecordEntity(
                        walletId = id,
                        direction = "CARD_LINK",
                        txHash = cardValidation.normalizedValue,
                        counterpartyAddress = cleanIssuer,
                        amountDisplay = cardNetworkHint.ifBlank { cardValidation.standard },
                        feeDisplay = "Luhn MOD-10 Verified",
                        status = "CONNECTED",
                        networkId = "card_network"
                    )
                )
                repository.preferences.setActiveWalletId(id)
                cleanIssuer to cardValidation.normalizedValue
            }.onSuccess { (issuer, masked) ->
                _uiState.update {
                    it.copy(
                        lastStatusMessage = "Luhn-verified & linked card '$issuer ($masked)'.",
                        lastErrorMessage = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(lastErrorMessage = err.message ?: "Card link failed")
                }
            }
        }
    }

    fun connectExternalCryptoWallet(
        label: String,
        publicAddress: String,
        network: WalletNetwork
    ) {
        viewModelScope.launch {
            runCatching {
                val check = AddressValidator.validatePublicAddress(publicAddress, network.displayName)
                require(check.valid) { check.errorMessage ?: "Enter a valid ${network.displayName} public address." }
                val walletName = label.trim().ifBlank { "${network.ticker} Watch (${check.normalizedAddress.take(8)}…)" }
                val encrypted = vault.encryptSecret("WATCH:${network.id}:${check.normalizedAddress}")
                val entity = WalletAccountEntity(
                    name = walletName,
                    walletType = WALLET_TYPE_WATCH,
                    networkId = network.id,
                    derivationPath = "External / Watch (${check.classification})",
                    receiveAddress = check.normalizedAddress,
                    changeAddress = check.normalizedAddress,
                    encryptedSecretCiphertext = encrypted.ciphertextBase64,
                    encryptedSecretIv = encrypted.ivBase64,
                    xpubOrPublicKey = check.classification,
                    confirmedBalanceRaw = "0",
                    isBackedUp = true,
                    notes = "Connected via Address Validator (${network.displayName})",
                    lastSyncedAt = System.currentTimeMillis()
                )
                val id = repository.saveWalletAccount(entity)
                repository.preferences.setActiveWalletId(id)
                walletName
            }.onSuccess { walletName ->
                _uiState.update {
                    it.copy(
                        lastStatusMessage = "Connected external wallet '$walletName'. Syncing on-chain balance…",
                        lastErrorMessage = null
                    )
                }
                syncActiveWallet()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(lastErrorMessage = err.message ?: "External wallet connection failed")
                }
            }
        }
    }

    // --- Live Multi-Chain Sync ---

    fun syncActiveWallet() {
        val wallet = _uiState.value.activeWallet ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, lastErrorMessage = null) }
            if (wallet.walletType == WALLET_TYPE_BANK_DIRECT || wallet.walletType == WALLET_TYPE_CARD) {
                repository.saveWalletAccount(wallet.copy(lastSyncedAt = System.currentTimeMillis()))
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        syncSourceLabel = "Verified Direct Rail",
                        lastStatusMessage = "Verified ${wallet.name} (${wallet.receiveAddress})."
                    )
                }
                return@launch
            }
            if (wallet.walletType == WALLET_TYPE_PLAID) {
                runCatching {
                    val (env, token) = decodePlaidTokenAndEnv(decryptWalletSecret(wallet))
                    env to plaidClient.refreshLinkedAccountBalances(token, environment = env).getOrThrow()
                }.onSuccess { (env, accounts) ->
                    val totalUsd = accounts.sumOf { it.currentUsd }
                    val cents = BigDecimal.valueOf(totalUsd).multiply(BigDecimal(100))
                        .setScale(0, RoundingMode.HALF_UP).toBigInteger().toString()
                    val summary = accounts.joinToString(" · ") {
                        "${it.name} (**${it.mask}): $${String.format(Locale.US, "%.2f", it.currentUsd)}"
                    }
                    repository.saveWalletAccount(
                        wallet.copy(
                            confirmedBalanceRaw = cents,
                            xpubOrPublicKey = summary,
                            lastSyncedAt = System.currentTimeMillis()
                        )
                    )
                    _uiState.update { state ->
                        state.copy(
                            isSyncing = false,
                            plaidAccounts = accounts,
                            selectedPlaidAccountId = state.selectedPlaidAccountId.ifBlank {
                                accounts.firstOrNull()?.accountId.orEmpty()
                            },
                            syncSourceLabel = "${env.label} Live",
                            lastStatusMessage = "Synced ${accounts.size} ${env.label} accounts ($${String.format(Locale.US, "%,.2f", totalUsd)})."
                        )
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(isSyncing = false, lastErrorMessage = err.message ?: "Plaid sync failed")
                    }
                }
                return@launch
            }

            val network = WalletNetwork.fromId(wallet.networkId)
            if (network.isBitcoin) {
                val rpcCfg = currentRpcConfig(network)
                networkClient.syncBitcoinAddress(wallet.receiveAddress, network, rpcCfg)
                    .onSuccess { sync ->
                        repository.saveWalletAccount(
                            wallet.copy(
                                confirmedBalanceRaw = sync.confirmedSats.toString(),
                                unconfirmedBalanceRaw = sync.unconfirmedSats.toString(),
                                utxoJsonCache = encodeUtxosJson(sync.utxos),
                                lastSyncedAt = System.currentTimeMillis()
                            )
                        )
                        _uiState.update {
                            it.copy(
                                isSyncing = false,
                                recommendedFeeSatPerVb = sync.mediumFeeSatPerVb,
                                syncSourceLabel = sync.sourceLabel,
                                lastStatusMessage = "Synced ${sync.utxos.size} ${network.ticker} UTXOs (${sync.sourceLabel})."
                            )
                        }
                    }
                    .onFailure { err ->
                        _uiState.update {
                            it.copy(isSyncing = false, lastErrorMessage = err.message ?: "${network.displayName} sync failed")
                        }
                    }
            } else {
                val evmRpc = findSavedEvmRpcUrl(network)
                networkClient.syncEvmAccount(wallet.receiveAddress, network, evmRpc)
                    .onSuccess { sync ->
                        val gasGwei = (sync.gasPriceWei / BigInteger.valueOf(1_000_000_000L))
                            .toLong().coerceAtLeast(1L)
                        repository.saveWalletAccount(
                            wallet.copy(
                                confirmedBalanceRaw = sync.balanceWei.toString(),
                                lastSyncedAt = System.currentTimeMillis()
                            )
                        )
                        _uiState.update {
                            it.copy(
                                isSyncing = false,
                                evmNonce = sync.nonce,
                                evmGasPriceGwei = gasGwei,
                                erc20Balances = sync.tokenBalances,
                                syncSourceLabel = sync.rpcUrl,
                                lastStatusMessage = "Synced ${network.displayName}: ${sync.tokenBalances.size} ERC-20 tokens, nonce ${sync.nonce}."
                            )
                        }
                    }
                    .onFailure { err ->
                        _uiState.update {
                            it.copy(isSyncing = false, lastErrorMessage = err.message ?: "${network.displayName} sync failed")
                        }
                    }
            }
        }
    }

    // --- Live Signing & Broadcast (UTXO, EVM Native, & ERC-20 Tokens) ---

    fun buildAndSignTxPreview(
        recipientAddress: String,
        amountText: String,
        feeInputText: String,
        erc20Token: Erc20TokenSpec? = null
    ) {
        val wallet = _uiState.value.activeWallet ?: return
        viewModelScope.launch {
            runCatching {
                require(!_uiState.value.isPinLocked) { "Unlock vault PIN before signing transactions" }
                require(wallet.walletType == WALLET_TYPE_HD || wallet.walletType == WALLET_TYPE_IMPORTED) {
                    "Direct signing requires an HD or imported key wallet (Plaid/Direct Bank/Card/Watch accounts cannot sign crypto raw transactions)."
                }
                val network = WalletNetwork.fromId(wallet.networkId)
                val privKey = resolveLeafPrivateKey(wallet, network)
                val amountBd = FinancialUnitConverter.parseAmount(amountText)
                    ?: throw IllegalArgumentException("Enter a valid send amount")
                require(amountBd > BigDecimal.ZERO) { "Send amount must be positive" }

                if (network.isBitcoin) {
                    val amountSats = FinancialUnitConverter.btcToSatoshis(amountBd).toLong()
                    val feeRate = feeInputText.trim().toLongOrNull()?.coerceAtLeast(1L)
                        ?: _uiState.value.recommendedFeeSatPerVb
                    val utxos = decodeUtxosJson(wallet.utxoJsonCache)
                    val signed = BitcoinTxBuilder.buildAndSign(
                        utxos = utxos,
                        senderAddress = wallet.receiveAddress,
                        recipientAddress = recipientAddress.trim(),
                        amountSats = amountSats,
                        feeRateSatPerVb = feeRate,
                        changeAddress = wallet.changeAddress.ifBlank { wallet.receiveAddress },
                        privateKey32 = privKey
                    )
                    val remaining = utxos.filterNot { used ->
                        signed.inputsUsed.any { it.txid == used.txid && it.vout == used.vout }
                    }.toMutableList()
                    if (signed.changeSats > 0L) {
                        remaining.add(
                            BitcoinUtxo(
                                txid = signed.txid,
                                vout = 1,
                                valueSats = signed.changeSats,
                                confirmations = 1
                            )
                        )
                    }
                    SignedTxPreview(
                        walletId = wallet.id,
                        network = network,
                        rawHex = signed.rawHex,
                        txHash = signed.txid,
                        toAddress = recipientAddress.trim(),
                        amountDisplay = "${amountBd.stripTrailingZeros().toPlainString()} ${network.ticker}",
                        feeDisplay = "${signed.feeSats} sats (${signed.virtualBytes} vB @ $feeRate sat/vB)",
                        virtualBytes = signed.virtualBytes,
                        spendSatsOrWei = BigInteger.valueOf(amountSats + signed.feeSats),
                        remainingUtxos = remaining
                    )
                } else if (erc20Token != null) {
                    val addrCheck = AddressValidator.validatePublicAddress(recipientAddress, network.displayName)
                    require(addrCheck.valid && addrCheck.canQueryEvmRpc) {
                        addrCheck.errorMessage ?: "Enter a valid 0x recipient address"
                    }
                    val rawUnits = Erc20Codec.decimalToRawUnits(amountBd, erc20Token.decimals)
                    require(rawUnits > BigInteger.ZERO) { "ERC-20 token amount too small" }
                    val dataHex = Erc20Codec.encodeTransfer(addrCheck.normalizedAddress, rawUnits)
                    val gasGwei = feeInputText.trim().toLongOrNull()?.coerceAtLeast(1L)
                        ?: _uiState.value.evmGasPriceGwei
                    val gasPriceWei = BigInteger.valueOf(gasGwei) * BigInteger.valueOf(1_000_000_000L)
                    val gasLimit = 65_000L
                    val signed = EvmTxBuilder.buildAndSignLegacyEip155(
                        nonce = _uiState.value.evmNonce,
                        gasPriceWei = gasPriceWei,
                        gasLimit = gasLimit,
                        toAddress = erc20Token.contractAddress,
                        valueWei = BigInteger.ZERO,
                        dataHex = dataHex,
                        chainId = network.evmChainId,
                        privateKey32 = privKey
                    )
                    val maxFeeWei = gasPriceWei * BigInteger.valueOf(gasLimit)
                    SignedTxPreview(
                        walletId = wallet.id,
                        network = network,
                        rawHex = signed.rawHex,
                        txHash = signed.txHash,
                        toAddress = addrCheck.normalizedAddress,
                        amountDisplay = "${amountBd.stripTrailingZeros().toPlainString()} ${erc20Token.symbol}",
                        feeDisplay = "${FinancialUnitConverter.weiToEther(maxFeeWei, 6).toPlainString()} ${network.ticker} ($gasGwei gwei)",
                        virtualBytes = signed.rawHex.removePrefix("0x").length / 2,
                        spendSatsOrWei = maxFeeWei,
                        remainingUtxos = emptyList(),
                        erc20TokenSymbol = erc20Token.symbol
                    )
                } else {
                    val valueWei = FinancialUnitConverter.etherToWei(amountBd)
                    val gasGwei = feeInputText.trim().toLongOrNull()?.coerceAtLeast(1L)
                        ?: _uiState.value.evmGasPriceGwei
                    val gasPriceWei = BigInteger.valueOf(gasGwei) * BigInteger.valueOf(1_000_000_000L)
                    val signed = EvmTxBuilder.buildAndSignLegacyEip155(
                        nonce = _uiState.value.evmNonce,
                        gasPriceWei = gasPriceWei,
                        gasLimit = 21_000L,
                        toAddress = recipientAddress.trim(),
                        valueWei = valueWei,
                        chainId = network.evmChainId,
                        privateKey32 = privKey
                    )
                    val maxFeeWei = gasPriceWei * BigInteger.valueOf(21_000L)
                    SignedTxPreview(
                        walletId = wallet.id,
                        network = network,
                        rawHex = signed.rawHex,
                        txHash = signed.txHash,
                        toAddress = signed.toAddress,
                        amountDisplay = "${amountBd.stripTrailingZeros().toPlainString()} ${network.ticker}",
                        feeDisplay = "${FinancialUnitConverter.weiToEther(maxFeeWei, 6).toPlainString()} ${network.ticker} ($gasGwei gwei)",
                        virtualBytes = signed.rawHex.removePrefix("0x").length / 2,
                        spendSatsOrWei = valueWei + maxFeeWei,
                        remainingUtxos = emptyList()
                    )
                }
            }.onSuccess { preview ->
                _uiState.update { it.copy(signedTxPreview = preview, lastErrorMessage = null) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(signedTxPreview = null, lastErrorMessage = err.message ?: "Transaction build failed")
                }
            }
        }
    }

    fun broadcastSignedPreview() {
        val preview = _uiState.value.signedTxPreview ?: return
        val wallet = _uiState.value.activeWallet ?: return
        if (wallet.id != preview.walletId) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true, lastErrorMessage = null) }
            if (preview.network.isBitcoin) {
                val rpcCfg = currentRpcConfig(preview.network)
                networkClient.broadcastBitcoinRawTx(preview.rawHex, preview.network, rpcCfg)
                    .onSuccess { txid ->
                        repository.saveWalletAccount(
                            wallet.copy(
                                utxoJsonCache = encodeUtxosJson(preview.remainingUtxos),
                                lastSyncedAt = System.currentTimeMillis()
                            )
                        )
                        repository.recordWalletTx(
                            WalletTxRecordEntity(
                                walletId = wallet.id,
                                direction = "SEND",
                                txHash = txid,
                                counterpartyAddress = preview.toAddress,
                                amountDisplay = "-${preview.amountDisplay}",
                                feeDisplay = preview.feeDisplay,
                                status = "BROADCAST",
                                rawHex = preview.rawHex,
                                networkId = preview.network.id
                            )
                        )
                        autoSaveTransactionMemory("BTC broadcast ${txid.take(16)}")
                        _uiState.update {
                            it.copy(
                                isSending = false,
                                showSendDialog = false,
                                signedTxPreview = null,
                                lastStatusMessage = "Broadcasted ${preview.network.ticker} tx: ${txid.take(18)}…"
                            )
                        }
                    }
                    .onFailure { err ->
                        _uiState.update {
                            it.copy(isSending = false, lastErrorMessage = err.message ?: "Broadcast failed")
                        }
                    }
            } else {
                val evmRpc = findSavedEvmRpcUrl(preview.network)
                networkClient.broadcastEvmRawTx(preview.rawHex, preview.network, evmRpc)
                    .onSuccess { txHash ->
                        repository.recordWalletTx(
                            WalletTxRecordEntity(
                                walletId = wallet.id,
                                direction = if (preview.erc20TokenSymbol != null) "ERC20_SEND" else "SEND",
                                txHash = txHash,
                                counterpartyAddress = preview.toAddress,
                                amountDisplay = "-${preview.amountDisplay}",
                                feeDisplay = preview.feeDisplay,
                                status = "BROADCAST",
                                rawHex = preview.rawHex,
                                networkId = preview.network.id
                            )
                        )
                        autoSaveTransactionMemory("EVM broadcast ${txHash.take(16)}")
                        _uiState.update {
                            it.copy(
                                isSending = false,
                                showSendDialog = false,
                                signedTxPreview = null,
                                evmNonce = it.evmNonce + 1,
                                lastStatusMessage = "Broadcasted ${preview.network.displayName} tx: ${txHash.take(18)}…"
                            )
                        }
                    }
                    .onFailure { err ->
                        _uiState.update {
                            it.copy(isSending = false, lastErrorMessage = err.message ?: "EVM broadcast failed")
                        }
                    }
            }
        }
    }

    // --- Live Buy / Sell (Coinbase Spot + Plaid Production ACH) & EVM DEX Swap ---

    fun fetchCoinbaseSpotQuote(cryptoSymbol: String, fiatCode: String, side: String, amountText: String) {
        viewModelScope.launch {
            val amount = FinancialUnitConverter.parseAmount(amountText)
            if (amount == null || amount <= BigDecimal.ZERO) {
                _uiState.update { it.copy(tradeError = "Enter a valid positive crypto amount") }
                return@launch
            }
            _uiState.update { it.copy(isTrading = true, tradeError = null, tradeStatusMessage = null) }
            swapClient.fetchCoinbaseBuySellQuote(cryptoSymbol, fiatCode, side, amount)
                .onSuccess { quote ->
                    _uiState.update {
                        it.copy(
                            isTrading = false,
                            spotQuote = quote,
                            tradeStatusMessage = "${quote.side} ${quote.inputAmount.stripTrailingZeros().toPlainString()} ${quote.cryptoSymbol} ≈ ${quote.outputAmount.toPlainString()} ${quote.fiatCode} (${quote.source})"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isTrading = false, tradeError = err.message ?: "Spot quote failed")
                    }
                }
        }
    }

    fun executeLiveBuyOrder(
        cryptoSymbol: String,
        fiatCode: String,
        cryptoAmountText: String,
        legalName: String = "CoreLens Account Holder"
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTrading = true, tradeError = null, tradeStatusMessage = null) }
            runCatching {
                val amount = FinancialUnitConverter.parseAmount(cryptoAmountText)
                    ?: throw IllegalArgumentException("Enter a valid crypto amount")
                require(amount > BigDecimal.ZERO) { "Amount must be positive" }

                val plaidWallet = _uiState.value.wallets.firstOrNull { it.walletType == WALLET_TYPE_PLAID }
                    ?: throw IllegalStateException("Link a live Plaid Production bank wallet first in Validators & Bank.")
                val (plaidEnv, accessToken) = decodePlaidTokenAndEnv(decryptWalletSecret(plaidWallet))
                val accountId = _uiState.value.selectedPlaidAccountId.ifBlank {
                    _uiState.value.plaidAccounts.firstOrNull()?.accountId.orEmpty()
                }
                require(accountId.isNotBlank()) { "Select or sync a Plaid checking/savings account first." }

                val usdQuote = swapClient.fetchCoinbaseBuySellQuote(cryptoSymbol, "USD", "BUY", amount).getOrThrow()
                val transfer = plaidClient.initiateBankTransfer(
                    accessToken = accessToken,
                    accountId = accountId,
                    type = "debit",
                    amountUsd = usdQuote.outputAmount,
                    description = "Buy $cryptoSymbol",
                    legalName = legalName.trim().ifBlank { "CoreLens Account Holder" },
                    environment = plaidEnv
                ).getOrThrow()

                repository.recordWalletTx(
                    WalletTxRecordEntity(
                        walletId = plaidWallet.id,
                        direction = "BUY_ORDER",
                        txHash = transfer.transferId,
                        counterpartyAddress = "Coinbase/Plaid ACH (${usdQuote.unitPriceFiat} USD/$cryptoSymbol)",
                        amountDisplay = "+${amount.stripTrailingZeros().toPlainString()} $cryptoSymbol ($${transfer.amountUsd} USD)",
                        feeDisplay = "ACH ${transfer.status}",
                        status = transfer.status.uppercase(Locale.US),
                        networkId = "plaid_production"
                    )
                )
                autoSaveTransactionMemory("BUY $cryptoSymbol via Plaid ${transfer.transferId}")
                usdQuote to transfer
            }.onSuccess { (quote, transfer) ->
                _uiState.update {
                    it.copy(
                        isTrading = false,
                        spotQuote = quote,
                        tradeStatusMessage = "Live BUY ACH debit authorized & created: ${transfer.transferId} ($${transfer.amountUsd} USD -> ${quote.inputAmount} ${quote.cryptoSymbol}, status=${transfer.status})."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isTrading = false, tradeError = err.message ?: "Live Buy order failed")
                }
            }
        }
    }

    fun executeLiveSellOrder(
        cryptoAmountText: String,
        destinationAddress: String,
        fiatCode: String,
        settleViaPlaidAch: Boolean,
        legalName: String = "CoreLens Account Holder"
    ) {
        val wallet = _uiState.value.activeWallet ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isTrading = true, tradeError = null, tradeStatusMessage = null) }
            runCatching {
                require(!_uiState.value.isPinLocked) { "Unlock vault PIN before signing sell settlement" }
                require(wallet.walletType == WALLET_TYPE_HD || wallet.walletType == WALLET_TYPE_IMPORTED) {
                    "Select an HD or imported private-key crypto wallet to sign and broadcast sell settlements."
                }
                val network = WalletNetwork.fromId(wallet.networkId)
                val amountBd = FinancialUnitConverter.parseAmount(cryptoAmountText)
                    ?: throw IllegalArgumentException("Enter a valid crypto sell amount")
                require(amountBd > BigDecimal.ZERO) { "Sell amount must be positive" }

                val spotQuote = swapClient.fetchCoinbaseBuySellQuote(network.ticker, fiatCode, "SELL", amountBd).getOrThrow()
                val destClean = destinationAddress.trim()
                val addrCheck = AddressValidator.validatePublicAddress(destClean, network.displayName)
                require(addrCheck.valid) { addrCheck.errorMessage ?: "Enter a valid settlement destination address" }

                val privKey = resolveLeafPrivateKey(wallet, network)
                val broadcastedHash = if (network.isBitcoin) {
                    val amountSats = FinancialUnitConverter.btcToSatoshis(amountBd).toLong()
                    val utxos = decodeUtxosJson(wallet.utxoJsonCache)
                    val signed = BitcoinTxBuilder.buildAndSign(
                        utxos = utxos,
                        senderAddress = wallet.receiveAddress,
                        recipientAddress = addrCheck.normalizedAddress,
                        amountSats = amountSats,
                        feeRateSatPerVb = _uiState.value.recommendedFeeSatPerVb.coerceAtLeast(2L),
                        changeAddress = wallet.changeAddress.ifBlank { wallet.receiveAddress },
                        privateKey32 = privKey
                    )
                    networkClient.broadcastBitcoinRawTx(signed.rawHex, network, currentRpcConfig(network)).getOrThrow()
                } else {
                    val evmRpc = findSavedEvmRpcUrl(network)
                    val sync = networkClient.syncEvmAccount(wallet.receiveAddress, network, evmRpc).getOrThrow()
                    val valueWei = FinancialUnitConverter.etherToWei(amountBd)
                    val signed = EvmTxBuilder.buildAndSignLegacyEip155(
                        nonce = sync.nonce,
                        gasPriceWei = sync.gasPriceWei,
                        gasLimit = 21_000L,
                        toAddress = addrCheck.normalizedAddress,
                        valueWei = valueWei,
                        chainId = network.evmChainId,
                        privateKey32 = privKey
                    )
                    networkClient.broadcastEvmRawTx(signed.rawHex, network, evmRpc).getOrThrow()
                }

                repository.recordWalletTx(
                    WalletTxRecordEntity(
                        walletId = wallet.id,
                        direction = "SELL_ORDER",
                        txHash = broadcastedHash,
                        counterpartyAddress = addrCheck.normalizedAddress,
                        amountDisplay = "-${amountBd.stripTrailingZeros().toPlainString()} ${network.ticker} (≈ ${spotQuote.outputAmount} $fiatCode)",
                        feeDisplay = "On-Chain Broadcast",
                        status = "BROADCAST",
                        networkId = network.id
                    )
                )

                var achSuffix = ""
                if (settleViaPlaidAch) {
                    val plaidWallet = _uiState.value.wallets.firstOrNull { it.walletType == WALLET_TYPE_PLAID }
                        ?: throw IllegalStateException("On-chain tx $broadcastedHash broadcast, but no Plaid Production wallet is linked for ACH payout.")
                    val usdQuote = if (fiatCode.equals("USD", true)) spotQuote else {
                        swapClient.fetchCoinbaseBuySellQuote(network.ticker, "USD", "SELL", amountBd).getOrThrow()
                    }
                    val (plaidEnv, token) = decodePlaidTokenAndEnv(decryptWalletSecret(plaidWallet))
                    val acctId = _uiState.value.selectedPlaidAccountId.ifBlank {
                        _uiState.value.plaidAccounts.firstOrNull()?.accountId.orEmpty()
                    }
                    require(acctId.isNotBlank()) { "Select a Plaid bank account for ACH payout." }
                    val transfer = plaidClient.initiateBankTransfer(
                        accessToken = token,
                        accountId = acctId,
                        type = "credit",
                        amountUsd = usdQuote.outputAmount,
                        description = "Sell ${network.ticker}",
                        legalName = legalName.trim().ifBlank { "CoreLens Account Holder" },
                        environment = plaidEnv
                    ).getOrThrow()
                    achSuffix = " · Plaid ACH Credit: ${transfer.transferId} ($${transfer.amountUsd})"
                }

                autoSaveTransactionMemory("SELL ${network.ticker} ${broadcastedHash.take(14)}")
                spotQuote to "Live SELL broadcast: ${broadcastedHash.take(16)}…$achSuffix"
            }.onSuccess { (quote, msg) ->
                _uiState.update {
                    it.copy(
                        isTrading = false,
                        spotQuote = quote,
                        tradeStatusMessage = msg
                    )
                }
                syncActiveWallet()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isTrading = false, tradeError = err.message ?: "Live Sell order failed")
                }
            }
        }
    }

    fun fetchDexSwapQuote(srcSymbol: String, destSymbol: String, amountText: String) {
        val wallet = _uiState.value.activeWallet ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isTrading = true, tradeError = null, tradeStatusMessage = null) }
            runCatching {
                val network = WalletNetwork.fromId(wallet.networkId)
                require(network.isEvm && network.evmChainId != 11155111L) {
                    "Select an EVM Mainnet wallet (Ethereum, Polygon, Arbitrum, Base, BSC, or Avalanche) for live DEX swap routing."
                }
                val amountBd = FinancialUnitConverter.parseAmount(amountText)
                    ?: throw IllegalArgumentException("Enter a valid swap amount")
                swapClient.fetchEvmDexSwapQuote(
                    chainId = network.evmChainId,
                    srcSymbol = srcSymbol,
                    destSymbol = destSymbol,
                    srcAmountDecimal = amountBd,
                    userAddress = wallet.receiveAddress
                ).getOrThrow()
            }.onSuccess { quote ->
                _uiState.update {
                    it.copy(
                        isTrading = false,
                        dexSwapQuote = quote,
                        tradeStatusMessage = "${quote.provider}: Receive ~${quote.destAmountDisplay} ${quote.destSymbol}" +
                            if (quote.needsApproval) " (Requires ERC-20 approval tx)" else ""
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isTrading = false, dexSwapQuote = null, tradeError = err.message ?: "DEX quote failed")
                }
            }
        }
    }

    fun executeDexSwap() {
        val wallet = _uiState.value.activeWallet ?: return
        val quote = _uiState.value.dexSwapQuote ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isTrading = true, tradeError = null) }
            runCatching {
                require(!_uiState.value.isPinLocked) { "Unlock vault PIN before signing DEX swap" }
                val network = WalletNetwork.fromId(wallet.networkId)
                require(network.isEvm && network.evmChainId == quote.chainId) {
                    "Active wallet network does not match quote chainId ${quote.chainId}"
                }
                val privKey = resolveLeafPrivateKey(wallet, network)
                val evmRpc = findSavedEvmRpcUrl(network)
                val sync = networkClient.syncEvmAccount(wallet.receiveAddress, network, evmRpc).getOrThrow()
                var nextNonce = sync.nonce

                if (quote.needsApproval && quote.tokenTransferProxy.isNotBlank()) {
                    val approveCalldata = Erc20Codec.encodeApprove(
                        spenderAddress = quote.tokenTransferProxy,
                        rawAmount = quote.srcAmountRaw.toBigInteger()
                    )
                    val approveTx = EvmTxBuilder.buildAndSignLegacyEip155(
                        nonce = nextNonce,
                        gasPriceWei = sync.gasPriceWei,
                        gasLimit = 65_000L,
                        toAddress = quote.srcTokenAddress,
                        valueWei = BigInteger.ZERO,
                        dataHex = approveCalldata,
                        chainId = network.evmChainId,
                        privateKey32 = privKey
                    )
                    val approveHash = networkClient.broadcastEvmRawTx(approveTx.rawHex, network, evmRpc).getOrThrow()
                    nextNonce++
                    repository.recordWalletTx(
                        WalletTxRecordEntity(
                            walletId = wallet.id,
                            direction = "DEX_APPROVE",
                            txHash = approveHash,
                            counterpartyAddress = quote.tokenTransferProxy,
                            amountDisplay = "Approve ${quote.srcSymbol}",
                            feeDisplay = "${FinancialUnitConverter.weiToEther(sync.gasPriceWei * BigInteger.valueOf(65_000L), 6)} ${network.ticker}",
                            status = "BROADCAST",
                            rawHex = approveTx.rawHex,
                            networkId = network.id
                        )
                    )
                }

                val swapGas = quote.gasEstimate.coerceAtLeast(180_000L)
                val signedSwap = EvmTxBuilder.buildAndSignLegacyEip155(
                    nonce = nextNonce,
                    gasPriceWei = sync.gasPriceWei,
                    gasLimit = swapGas,
                    toAddress = quote.routerTo,
                    valueWei = quote.valueWei,
                    dataHex = quote.calldataHex,
                    chainId = network.evmChainId,
                    privateKey32 = privKey
                )
                val swapHash = networkClient.broadcastEvmRawTx(signedSwap.rawHex, network, evmRpc).getOrThrow()
                repository.recordWalletTx(
                    WalletTxRecordEntity(
                        walletId = wallet.id,
                        direction = "DEX_SWAP",
                        txHash = swapHash,
                        counterpartyAddress = quote.routerTo,
                        amountDisplay = "${quote.srcSymbol} -> ${quote.destAmountDisplay} ${quote.destSymbol}",
                        feeDisplay = quote.provider,
                        status = "BROADCAST",
                        rawHex = signedSwap.rawHex,
                        networkId = network.id
                    )
                )
                autoSaveTransactionMemory("DEX_SWAP ${swapHash.take(16)}")
                swapHash
            }.onSuccess { swapHash ->
                _uiState.update {
                    it.copy(
                        isTrading = false,
                        dexSwapQuote = null,
                        tradeStatusMessage = "Live DEX Swap broadcast: ${swapHash.take(20)}…"
                    )
                }
                syncActiveWallet()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isTrading = false, tradeError = err.message ?: "DEX swap broadcast failed")
                }
            }
        }
    }

    // --- Live Validators (Crypto & Fiat Rails) ---

    fun validateCryptoLive(address: String, chainHint: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isValidating = true, validatorError = null) }
            validatorClient.validateCryptoAddressLive(address, chainHint)
                .onSuccess { report ->
                    _uiState.update {
                        it.copy(
                            isValidating = false,
                            cryptoValidationReport = report,
                            validatorError = if (!report.valid) report.errorMessage else null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isValidating = false, validatorError = err.message ?: "Crypto validator error")
                    }
                }
        }
    }

    fun validateFiatLive(identifier: String, fiatCode: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isValidating = true, validatorError = null) }
            validatorClient.validateFiatRailLive(identifier, fiatCode)
                .onSuccess { report ->
                    _uiState.update {
                        it.copy(
                            isValidating = false,
                            fiatValidationReport = report,
                            validatorError = if (!report.valid) report.errorMessage else null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(isValidating = false, validatorError = err.message ?: "Fiat validator error")
                    }
                }
        }
    }

    // --- HD Derivation, Vault Secrets, Message Signing & Delete ---

    fun deriveNextReceivingAddress() {
        val wallet = _uiState.value.activeWallet ?: return
        viewModelScope.launch {
            runCatching {
                require(wallet.walletType == WALLET_TYPE_HD) {
                    "Additional address derivation is only available for HD mnemonic wallets"
                }
                val (mnemonic, passphrase) = decodeMnemonicPayload(decryptWalletSecret(wallet))
                val network = WalletNetwork.fromId(wallet.networkId)
                val nextIdx = wallet.nextAddressIndex + 1
                val bundle = HdWalletEngine.deriveWalletBundle(
                    mnemonic = mnemonic,
                    passphrase = passphrase,
                    network = network,
                    addressIndex = nextIdx
                )
                repository.saveWalletAccount(
                    wallet.copy(
                        receiveAddress = bundle.receiveAddress,
                        changeAddress = bundle.changeAddress,
                        derivationPath = bundle.receivePath,
                        nextAddressIndex = nextIdx
                    )
                )
                bundle
            }.onSuccess { bundle ->
                loadDerivedAddressList()
                _uiState.update {
                    it.copy(lastStatusMessage = "Derived fresh index ${bundle.receivePath}: ${bundle.receiveAddress.take(14)}…")
                }
            }.onFailure { err ->
                _uiState.update { it.copy(lastErrorMessage = err.message ?: "Derivation failed") }
            }
        }
    }

    fun loadDerivedAddressList() {
        val wallet = _uiState.value.activeWallet ?: return
        viewModelScope.launch {
            runCatching {
                if (wallet.walletType == WALLET_TYPE_HD) {
                    val (mnemonic, passphrase) = decodeMnemonicPayload(decryptWalletSecret(wallet))
                    val network = WalletNetwork.fromId(wallet.networkId)
                    HdWalletEngine.deriveReceivingAddresses(
                        mnemonic = mnemonic,
                        passphrase = passphrase,
                        network = network,
                        count = maxOf(5, wallet.nextAddressIndex + 2)
                    )
                } else {
                    emptyList()
                }
            }.onSuccess { list ->
                _uiState.update { it.copy(derivedAddresses = list) }
            }
        }
    }

    fun revealVaultSecrets() {
        val wallet = _uiState.value.activeWallet ?: return
        if (_uiState.value.isPinLocked) {
            _uiState.update { it.copy(lastErrorMessage = "Unlock PIN first to view encrypted secret material") }
            return
        }
        runCatching {
            val raw = decryptWalletSecret(wallet)
            val network = WalletNetwork.fromId(wallet.networkId)
            if (wallet.walletType == WALLET_TYPE_HD) {
                val (mnemonic, pass) = decodeMnemonicPayload(raw)
                val priv = resolveLeafPrivateKey(wallet, network)
                val wifOrHex = if (network.isBitcoin) {
                    HdWalletEngine.privateKeyToWif(priv, network.wifVersion, compressed = true)
                } else {
                    "0x" + BitcoinCrypto.bytesToHex(priv)
                }
                val displaySecret = if (pass.isNotBlank()) "$mnemonic\n(Passphrase: $pass)" else mnemonic
                displaySecret to wifOrHex
            } else {
                val clean = raw
                    .removePrefix("KEY:")
                    .removePrefix("PLAID:")
                    .removePrefix("BANK_DIRECT:")
                    .removePrefix("CARD:")
                    .removePrefix("WATCH:")
                val wif = if (wallet.walletType == WALLET_TYPE_IMPORTED && network.isBitcoin) {
                    val priv = BitcoinCrypto.hexToBytesOrNull(clean)
                    if (priv != null) HdWalletEngine.privateKeyToWif(priv, network.wifVersion) else null
                } else null
                clean to wif
            }
        }.onSuccess { (secret, wif) ->
            _uiState.update {
                it.copy(
                    revealedMnemonicOrKey = secret,
                    revealedWif = wif,
                    lastErrorMessage = null
                )
            }
        }.onFailure { err ->
            _uiState.update { it.copy(lastErrorMessage = err.message ?: "Unable to decrypt vault secret") }
        }
    }

    fun markActiveWalletBackedUp() {
        val wallet = _uiState.value.activeWallet ?: return
        viewModelScope.launch {
            repository.saveWalletAccount(wallet.copy(isBackedUp = true))
            _uiState.update { it.copy(lastStatusMessage = "Wallet backup confirmed.") }
        }
    }

    fun signArbitraryMessage(message: String) {
        val wallet = _uiState.value.activeWallet ?: return
        viewModelScope.launch {
            runCatching {
                require(!_uiState.value.isPinLocked) { "Unlock vault PIN before signing" }
                require(wallet.walletType == WALLET_TYPE_HD || wallet.walletType == WALLET_TYPE_IMPORTED) {
                    "Message signing is only supported for HD or imported key wallets"
                }
                require(message.isNotBlank()) { "Enter a message to sign" }
                val network = WalletNetwork.fromId(wallet.networkId)
                val priv = resolveLeafPrivateKey(wallet, network)
                val signature = if (network.isBitcoin) {
                    HdWalletEngine.signBitcoinMessage(message, priv)
                } else {
                    HdWalletEngine.signEthereumMessage(message, priv)
                }
                repository.recordWalletTx(
                    WalletTxRecordEntity(
                        walletId = wallet.id,
                        direction = "SIGN_MSG",
                        txHash = signature.take(36) + "…",
                        counterpartyAddress = message.take(40),
                        amountDisplay = if (network.isBitcoin) "BIP-137" else "EIP-191",
                        feeDisplay = "0",
                        status = "SIGNED",
                        rawHex = signature,
                        networkId = network.id
                    )
                )
                signature
            }.onSuccess { sig ->
                _uiState.update {
                    it.copy(
                        signedMessageSignature = sig,
                        lastStatusMessage = "Signed message with ${wallet.receiveAddress.take(14)}…",
                        lastErrorMessage = null
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(lastErrorMessage = err.message ?: "Signing failed") }
            }
        }
    }

    fun deleteActiveWallet() {
        val wallet = _uiState.value.activeWallet ?: return
        viewModelScope.launch {
            repository.deleteWalletAccount(wallet.id)
            _uiState.update { it.copy(lastStatusMessage = "Deleted '${wallet.name}' from device vault.") }
        }
    }

    // --- Main Balance, Auto-Save Memory, Stripe Live, DeFi & Custom Connectors ---

    fun setMainBalanceWallet(walletId: Long) {
        viewModelScope.launch {
            repository.preferences.setMainBalanceWallet(walletId)
            val walletName = _uiState.value.wallets.firstOrNull { it.id == walletId }?.name ?: "#$walletId"
            autoSaveTransactionMemory("Main Balance assigned to $walletName")
            _uiState.update { it.copy(lastStatusMessage = "Main Balance set to '$walletName' and saved to memory.") }
        }
    }

    fun toggleUseMainBalanceForAllTx(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setUseMainBalanceForAllTx(enabled)
            autoSaveTransactionMemory("UseMainBalanceForAllTx=$enabled")
        }
    }

    fun toggleAutoSaveMemory(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setAutoSaveMemoryEnabled(enabled)
            if (enabled) {
                autoSaveTransactionMemory("Auto-save memory enabled")
            }
        }
    }

    private suspend fun autoSaveTransactionMemory(txSummary: String) {
        val state = _uiState.value
        if (!state.settings.autoSaveMemoryEnabled) return
        val targetWallet = if (state.settings.useMainBalanceForAllTx) {
            state.mainBalanceWallet ?: state.activeWallet
        } else {
            state.activeWallet
        }
        val label = targetWallet?.name ?: "Unassigned Vault"
        val balRaw = targetWallet?.confirmedBalanceRaw ?: "0"
        val snapshotJson = DeviceSystemTelemetry.buildAutoSavedMemorySnapshot(
            activeWalletName = "$label [$txSummary]",
            balanceDisplay = balRaw,
            activeEnvId = state.settings.activeEnvironmentId,
            txCount = state.txHistory.size + 1
        )
        repository.preferences.saveAutoMemorySnapshotJson(snapshotJson)
    }

    fun executePlaidBankTransfer(
        amountUsdText: String,
        direction: String, // "deposit" (debit bank) or "withdraw" (credit bank)
        legalName: String = "CoreLens Account Holder"
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(plaidLoading = true, lastErrorMessage = null, lastStatusMessage = null) }
            runCatching {
                val amount = FinancialUnitConverter.parseAmount(amountUsdText)
                    ?: throw IllegalArgumentException("Enter a valid USD amount.")
                require(amount >= BigDecimal("1.00")) { "Minimum Plaid ACH transfer is $1.00 USD." }

                val state = _uiState.value
                val preferredMain = if (state.settings.useMainBalanceForAllTx) state.mainBalanceWallet else null
                val plaidWallet = listOfNotNull(preferredMain, state.activeWallet)
                    .firstOrNull { it.walletType == WALLET_TYPE_PLAID }
                    ?: state.wallets.firstOrNull { it.walletType == WALLET_TYPE_PLAID }
                    ?: throw IllegalStateException("Link a Plaid Production bank item first.")

                val (plaidEnv, token) = decodePlaidTokenAndEnv(decryptWalletSecret(plaidWallet))
                val accountId = state.selectedPlaidAccountId.ifBlank {
                    state.plaidAccounts.firstOrNull()?.accountId.orEmpty()
                }
                require(accountId.isNotBlank()) { "Select or sync a Plaid bank account first." }

                val achType = if (direction.equals("withdraw", true)) "credit" else "debit"
                val desc = if (achType == "credit") "CoreLens Wdr" else "CoreLens Dep"
                val result = plaidClient.initiateBankTransfer(
                    accessToken = token,
                    accountId = accountId,
                    type = achType,
                    amountUsd = amount,
                    description = desc,
                    legalName = legalName.trim().ifBlank { "CoreLens Account Holder" },
                    environment = plaidEnv
                ).getOrThrow()

                val ledgerWallet = if (state.settings.useMainBalanceForAllTx && state.mainBalanceWallet != null) {
                    state.mainBalanceWallet
                } else {
                    plaidWallet
                }
                repository.recordWalletTx(
                    WalletTxRecordEntity(
                        walletId = ledgerWallet.id,
                        direction = if (achType == "credit") "PLAID_WITHDRAW" else "PLAID_DEPOSIT",
                        txHash = result.transferId,
                        counterpartyAddress = plaidWallet.name,
                        amountDisplay = "$${result.amountUsd} USD",
                        feeDisplay = "ACH ${result.status}",
                        status = result.status.uppercase(Locale.US),
                        networkId = "plaid_production"
                    )
                )
                autoSaveTransactionMemory("Plaid $direction $${result.amountUsd} (${result.transferId})")
                result
            }.onSuccess { transfer ->
                _uiState.update {
                    it.copy(
                        plaidLoading = false,
                        lastStatusMessage = "Plaid ${transfer.direction.uppercase(Locale.US)} ${transfer.transferId}: $${transfer.amountUsd} USD (${transfer.status})."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(plaidLoading = false, lastErrorMessage = err.message ?: "Plaid bank transfer failed")
                }
            }
        }
    }

    fun refreshStripeLiveBalance() {
        viewModelScope.launch {
            _uiState.update { it.copy(stripeLoading = true, stripeError = null) }
            stripeClient.fetchLiveBalance()
                .onSuccess { bal ->
                    _uiState.update {
                        it.copy(
                            stripeLoading = false,
                            stripeBalance = bal,
                            stripeMessage = "Stripe Live Balance: ${bal.summary}"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(stripeLoading = false, stripeError = err.message ?: "Stripe balance lookup failed")
                    }
                }
        }
    }

    fun createStripeDepositIntent(
        amountUsdText: String,
        currency: String = "usd",
        description: String = "CoreLens Live Deposit"
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(stripeLoading = true, stripeError = null, stripeMessage = null) }
            runCatching {
                val amount = FinancialUnitConverter.parseAmount(amountUsdText)
                    ?: throw IllegalArgumentException("Enter a valid deposit amount.")
                val cents = amount.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).toLong()
                val res = stripeClient.createPaymentIntent(cents, currency, description).getOrThrow()

                val state = _uiState.value
                val targetWallet = if (state.settings.useMainBalanceForAllTx) {
                    state.mainBalanceWallet ?: state.activeWallet
                } else {
                    state.activeWallet
                }
                if (targetWallet != null) {
                    repository.recordWalletTx(
                        WalletTxRecordEntity(
                            walletId = targetWallet.id,
                            direction = "STRIPE_DEPOSIT",
                            txHash = res.id,
                            counterpartyAddress = "Stripe Live PaymentIntent",
                            amountDisplay = "${String.format(Locale.US, "%.2f", res.amountCents / 100.0)} ${res.currency}",
                            feeDisplay = if (res.livemode) "Live" else "Restricted",
                            status = res.status.uppercase(Locale.US),
                            networkId = "stripe_live"
                        )
                    )
                }
                autoSaveTransactionMemory("Stripe PaymentIntent ${res.id}")
                res
            }.onSuccess { res ->
                _uiState.update {
                    it.copy(
                        stripeLoading = false,
                        stripeMessage = "Stripe PaymentIntent ${res.id} created (${res.status} · ${res.amountCents / 100.0} ${res.currency})."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(stripeLoading = false, stripeError = err.message ?: "Stripe deposit intent failed")
                }
            }
        }
    }

    fun createStripePayout(
        amountUsdText: String,
        currency: String = "usd",
        description: String = "CoreLens Bank Payout"
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(stripeLoading = true, stripeError = null, stripeMessage = null) }
            runCatching {
                val amount = FinancialUnitConverter.parseAmount(amountUsdText)
                    ?: throw IllegalArgumentException("Enter a valid payout amount.")
                val cents = amount.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).toLong()
                val res = stripeClient.createPayout(cents, currency, description).getOrThrow()

                val state = _uiState.value
                val targetWallet = if (state.settings.useMainBalanceForAllTx) {
                    state.mainBalanceWallet ?: state.activeWallet
                } else {
                    state.activeWallet
                }
                if (targetWallet != null) {
                    repository.recordWalletTx(
                        WalletTxRecordEntity(
                            walletId = targetWallet.id,
                            direction = "STRIPE_PAYOUT",
                            txHash = res.id,
                            counterpartyAddress = "Stripe Bank Payout",
                            amountDisplay = "${String.format(Locale.US, "%.2f", res.amountCents / 100.0)} ${res.currency}",
                            feeDisplay = if (res.livemode) "Live" else "Restricted",
                            status = res.status.uppercase(Locale.US),
                            networkId = "stripe_live"
                        )
                    )
                }
                autoSaveTransactionMemory("Stripe Payout ${res.id}")
                res
            }.onSuccess { res ->
                _uiState.update {
                    it.copy(
                        stripeLoading = false,
                        stripeMessage = "Stripe Payout ${res.id} submitted (${res.status} · ${res.amountCents / 100.0} ${res.currency})."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(stripeLoading = false, stripeError = err.message ?: "Stripe payout failed")
                }
            }
        }
    }

    fun fetchBridgeQuote(toChainId: Long, fromSymbol: String, toSymbol: String, amountText: String) {
        val state = _uiState.value
        val wallet = (if (state.settings.useMainBalanceForAllTx) state.mainBalanceWallet else null)
            ?: state.activeWallet ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(defiLoading = true, defiError = null, defiStatus = null) }
            runCatching {
                val network = WalletNetwork.fromId(wallet.networkId)
                val fromChainId = if (network.isEvm && network.evmChainId > 0L) network.evmChainId else 1L
                val fromAddr = if (wallet.receiveAddress.startsWith("0x", true)) {
                    wallet.receiveAddress
                } else {
                    "0xd8dA6BF26964aF9D7eEd9e03E53415D37aA96045"
                }
                val amount = FinancialUnitConverter.parseAmount(amountText)
                    ?: throw IllegalArgumentException("Enter a valid bridge amount.")
                bridgeClient.fetchLifiBridgeQuote(
                    fromChainId = fromChainId,
                    toChainId = toChainId,
                    fromSymbol = fromSymbol,
                    toSymbol = toSymbol,
                    amountDecimal = amount,
                    fromAddress = fromAddr
                ).getOrThrow()
            }.onSuccess { quote ->
                _uiState.update {
                    it.copy(
                        defiLoading = false,
                        bridgeQuote = quote,
                        defiStatus = "LI.FI route via ${quote.toolName}: ~${quote.estimatedToAmountDisplay} ${quote.toSymbol} (${quote.executionDurationSec}s)."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(defiLoading = false, defiError = err.message ?: "Bridge route quote failed")
                }
            }
        }
    }

    fun refreshStakingAndFuturesTelemetry(instId: String = "BTC-USD-SWAP") {
        viewModelScope.launch {
            _uiState.update { it.copy(defiLoading = true, defiError = null, defiStatus = null) }
            val lido = bridgeClient.fetchLidoStakingApr().getOrNull()
            val sol = bridgeClient.fetchSolanaValidatorTelemetry().getOrNull()
            val tickerRes = bridgeClient.fetchOkxFuturesTicker(instId)
            val ticker = tickerRes.getOrNull()
            _uiState.update {
                it.copy(
                    defiLoading = false,
                    lidoStaking = lido ?: it.lidoStaking,
                    solanaStaking = sol ?: it.solanaStaking,
                    futuresTicker = ticker ?: it.futuresTicker,
                    defiError = tickerRes.exceptionOrNull()?.message,
                    defiStatus = if (ticker != null || lido != null || sol != null) {
                        "Updated live staking APR & ${ticker?.instId ?: instId} perpetual futures telemetry."
                    } else null
                )
            }
        }
    }

    fun runStrategyPermutationsAndAi(
        instId: String,
        capitalUsdText: String,
        riskTier: String
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(defiLoading = true, defiError = null, aiStrategyAdvice = null) }
            runCatching {
                val cleanInst = instId.trim().uppercase(Locale.US).ifBlank { "BTC-USD-SWAP" }
                val capital = capitalUsdText.trim().toDoubleOrNull()?.coerceAtLeast(10.0) ?: 1000.0
                val ticker = _uiState.value.futuresTicker?.takeIf { it.instId.equals(cleanInst, true) }
                    ?: bridgeClient.fetchOkxFuturesTicker(cleanInst).getOrNull()
                val markPrice = ticker?.lastPrice?.takeIf { it > 0.0 }
                    ?: _uiState.value.btcPriceUsd.coerceAtLeast(1.0)
                val changePct = ticker?.change24hPct ?: 0.0

                val perms = StrategyPermutationEngine.evaluatePermutations(
                    instId = cleanInst,
                    markPriceUsd = markPrice,
                    change24hPct = changePct,
                    capitalUsd = capital,
                    riskTier = riskTier
                )

                val prompt = buildString {
                    append("Evaluate these deterministic quantitative strategy permutations for $cleanInst ")
                    append("(mark=$${String.format(Locale.US, "%.2f", markPrice)}, 24h=${String.format(Locale.US, "%.2f%%", changePct)}, ")
                    append("capital=$${String.format(Locale.US, "%.2f", capital)}, risk=$riskTier):\n")
                    perms.forEach { p ->
                        append("- ${p.strategyName} (${p.direction.label}): projAPY=${String.format(Locale.US, "%.2f%%", p.projectedAnnualYieldPct)}, ")
                        append("maxDD=${String.format(Locale.US, "%.2f%%", p.maxEstimatedDrawdownPct)}, score=${String.format(Locale.US, "%.2f", p.score)}\n")
                    }
                    append("Provide a concise 3-bullet institutional allocation & risk-management note.")
                }

                val aiAdvice = aiService.analyzeOnce(prompt).getOrElse { err ->
                    "Deterministic strategy matrix computed (${perms.size} permutations). Live Gemini AI insight unavailable: ${err.message}"
                }

                Triple(ticker, perms, aiAdvice)
            }.onSuccess { (ticker, perms, aiAdvice) ->
                _uiState.update {
                    it.copy(
                        defiLoading = false,
                        futuresTicker = ticker ?: it.futuresTicker,
                        strategyPermutations = perms,
                        aiStrategyAdvice = aiAdvice,
                        defiStatus = "Evaluated ${perms.size} strategy permutations for ${ticker?.instId ?: instId}."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(defiLoading = false, defiError = err.message ?: "Strategy permutation failed")
                }
            }
        }
    }

    fun saveStrategyAsAlgoFlow(strategy: StrategyPermutationResult) {
        viewModelScope.launch {
            val flow = AlgoFlowEntity(
                name = "${strategy.instId} · ${strategy.strategyName}",
                description = "${strategy.direction.label}: Entry $${String.format(Locale.US, "%.2f", strategy.entryPrice)} · TP $${String.format(Locale.US, "%.2f", strategy.takeProfitPrice)} · SL $${String.format(Locale.US, "%.2f", strategy.stopLossPrice)}",
                category = "ORACLE",
                stepsCsv = strategy.stepsCsv,
                mathFormula = strategy.mathFormula,
                triggerMode = "MANUAL",
                isEnabled = true
            )
            repository.saveAlgoFlow(flow)
            autoSaveTransactionMemory("Saved AlgoFlow ${strategy.strategyName}")
            _uiState.update {
                it.copy(defiStatus = "Saved '${flow.name}' to AlgoFlows execution engine.")
            }
        }
    }

    fun addCustomConnector(
        name: String,
        connectorType: String,
        endpointOrAddress: String,
        authHeaderName: String,
        authHeaderValue: String,
        chainOrNetwork: String
    ) {
        viewModelScope.launch {
            runCatching {
                val cleanName = name.trim()
                val cleanEndpoint = endpointOrAddress.trim()
                require(cleanName.isNotBlank()) { "Enter a connector label." }
                require(cleanEndpoint.isNotBlank()) { "Enter a URL, webhook, server host, or wallet address." }
                val entity = CustomConnectorEntity(
                    name = cleanName,
                    connectorType = connectorType.trim().ifBlank { "WALLET" },
                    endpointOrAddress = cleanEndpoint,
                    authHeaderName = authHeaderName.trim(),
                    authHeaderValue = authHeaderValue.trim(),
                    chainOrNetwork = chainOrNetwork.trim().ifBlank { "Multi-Chain" },
                    statusLabel = "Linked"
                )
                repository.saveCustomConnector(entity)
                autoSaveTransactionMemory("Added custom connector $cleanName")
                cleanName
            }.onSuccess { cleanName ->
                _uiState.update {
                    it.copy(lastStatusMessage = "Saved 3rd-party connector '$cleanName' to vault & sync queue.")
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(lastErrorMessage = err.message ?: "Unable to save connector")
                }
            }
        }
    }

    fun deleteCustomConnector(id: Long) {
        viewModelScope.launch {
            repository.deleteCustomConnector(id)
            _uiState.update { it.copy(lastStatusMessage = "Removed custom connector.") }
        }
    }

    // --- Bitcoin Core Node Wallet RPC Bridge ---

    fun updateSelectedNodeWallet(name: String) {
        _uiState.update { it.copy(selectedNodeWallet = name) }
    }

    fun refreshNodeWallets() {
        viewModelScope.launch {
            _uiState.update { it.copy(nodeWalletLoading = true, lastErrorMessage = null) }
            val cfg = currentRpcConfig(WalletNetwork.BTC_MAINNET)
            bitcoinRpcClient.executeFullRpcResult(cfg, "listwallets")
                .onSuccess { res ->
                    val arr = res as? JSONArray ?: JSONArray()
                    val names = (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotEmpty() }
                    _uiState.update {
                        it.copy(
                            nodeWalletLoading = false,
                            nodeWallets = names,
                            nodeWalletRpcOutput = "listwallets -> $names"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            nodeWalletLoading = false,
                            nodeWalletRpcOutput = "Node RPC unavailable: ${err.message}"
                        )
                    }
                }
        }
    }

    fun executeNodeWalletCommand(method: String, paramsText: String = "", walletName: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(nodeWalletLoading = true, lastErrorMessage = null) }
            val cfg = currentRpcConfig(WalletNetwork.BTC_MAINNET)
            bitcoinRpcClient.executeFullRpc(
                config = cfg,
                method = method,
                paramsText = paramsText,
                walletName = walletName ?: _uiState.value.selectedNodeWallet
            ).onSuccess { output ->
                _uiState.update {
                    it.copy(
                        nodeWalletLoading = false,
                        nodeWalletRpcOutput = output,
                        lastStatusMessage = "Executed node wallet RPC '$method'."
                    )
                }
                if (method.equals("createwallet", true) || method.equals("loadwallet", true)) {
                    refreshNodeWallets()
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        nodeWalletLoading = false,
                        nodeWalletRpcOutput = "RPC Error: ${err.message}",
                        lastErrorMessage = err.message
                    )
                }
            }
        }
    }

    // --- Private Helpers ---

    private fun decryptWalletSecret(wallet: WalletAccountEntity): String =
        vault.decryptSecret(wallet.encryptedSecretCiphertext, wallet.encryptedSecretIv)

    private fun decodePlaidTokenAndEnv(raw: String): Pair<PlaidApiEnvironment, String> =
        PlaidApiEnvironment.PRODUCTION to raw.substringAfter(":", raw)

    private fun resolveLeafPrivateKey(wallet: WalletAccountEntity, network: WalletNetwork): ByteArray {
        val raw = decryptWalletSecret(wallet)
        return when (wallet.walletType) {
            WALLET_TYPE_IMPORTED -> {
                val hex = raw.removePrefix("KEY:")
                BitcoinCrypto.hexToBytesOrNull(hex)
                    ?: throw IllegalStateException("Corrupted private key in vault")
            }
            WALLET_TYPE_HD -> {
                val (mnemonic, pass) = decodeMnemonicPayload(raw)
                HdWalletEngine.deriveWalletBundle(
                    mnemonic = mnemonic,
                    passphrase = pass,
                    network = network,
                    addressIndex = wallet.nextAddressIndex
                ).leafPrivateKey
            }
            else -> throw IllegalStateException("Wallet type '${wallet.walletType}' does not contain a signing key")
        }
    }

    private suspend fun currentRpcConfig(network: WalletNetwork): RpcConnectionConfig {
        val settings = repository.preferences.settingsFlow.first()
        val (secUser, secPass) = EndpointConfiguration.defaultRpcCredentials()
        val chain = when (network) {
            WalletNetwork.BTC_TESTNET4 -> BitcoinChain.TESTNET4
            else -> BitcoinChain.entries.firstOrNull { it.id == settings.lastChainId } ?: BitcoinChain.MAINNET
        }
        return RpcConnectionConfig(
            hostUrl = settings.lastRpcHost,
            port = settings.lastRpcPort,
            username = settings.lastRpcUsername.ifBlank { secUser },
            password = settings.lastRpcPassword.ifBlank { secPass },
            chain = chain,
            autopilotAutoAuth = settings.autopilotAutoAuth,
            authHeaderName = settings.lastRpcAuthHeaderName,
            authHeaderValue = settings.lastRpcAuthHeaderValue,
            customHeadersText = settings.lastRpcCustomHeaders,
            authMode = RpcCredentialMode.fromId(settings.rpcAuthMode),
            selectedUserId = settings.selectedRpcUserId,
            autopilotOverride = settings.autopilotOverrideEnabled,
            superuserBypass = settings.superuserBypassEnabled,
            localhost8332OverrideEnabled = settings.localhost8332OverrideEnabled,
            localhost8332OverrideTargetUrl = settings.localhost8332OverrideTargetUrl,
            localhost8332AutoFallbackHostBridge = settings.localhost8332AutoFallbackHostBridge,
            localhost8332ForceSuperuserHeaders = settings.localhost8332ForceSuperuserHeaders,
            modifiedServerAddress = settings.modifiedServerAddress,
            jumperServerUrl = settings.jumperServerUrl,
            jumperOverrideEnabled = settings.jumperOverrideEnabled
        )
    }

    private suspend fun findSavedEvmRpcUrl(network: WalletNetwork): String? {
        val relays = repository.getRelaysSnapshot().filter { it.protocolType == "JSON_RPC" }
        return relays.firstOrNull {
            it.chainName.contains(network.displayName, ignoreCase = true) ||
                it.ticker.equals(network.ticker, ignoreCase = true)
        }?.endpointUrl?.takeIf { it.isNotBlank() }
    }

    private fun encodeSecretPayload(mnemonic: String, passphrase: String): String =
        "MNEMONIC:$mnemonic\nPASS:$passphrase"

    private fun decodeMnemonicPayload(raw: String): Pair<String, String> {
        val lines = raw.lines()
        val mnemonic = lines.firstOrNull { it.startsWith("MNEMONIC:") }?.removePrefix("MNEMONIC:") ?: raw
        val pass = lines.firstOrNull { it.startsWith("PASS:") }?.removePrefix("PASS:") ?: ""
        return mnemonic.trim() to pass
    }

    private fun encodeUtxosJson(utxos: List<BitcoinUtxo>): String {
        val arr = JSONArray()
        for (u in utxos) {
            arr.put(
                JSONObject().apply {
                    put("txid", u.txid)
                    put("vout", u.vout)
                    put("valueSats", u.valueSats)
                    put("scriptPubKeyHex", u.scriptPubKeyHex)
                    put("confirmations", u.confirmations)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeUtxosJson(json: String): List<BitcoinUtxo> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        BitcoinUtxo(
                            txid = o.optString("txid"),
                            vout = o.optInt("vout", 0),
                            valueSats = o.optLong("valueSats", 0L),
                            scriptPubKeyHex = o.optString("scriptPubKeyHex", ""),
                            confirmations = o.optInt("confirmations", 0)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    class Factory(private val repository: CoreLensRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WalletViewModel(repository = repository) as T
        }
    }
}
