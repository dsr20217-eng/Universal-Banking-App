package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.AddressValidator
import com.example.core.FinancialUnit
import com.example.core.FinancialUnitConverter
import com.example.data.local.CoreLensRepository
import com.example.data.local.MarketQuoteEntity
import com.example.data.local.RelayEndpointEntity
import com.example.data.local.WatchAddressEntity
import com.example.data.rpc.LiveCryptoValidationReport
import com.example.data.rpc.LiveFiatValidationReport
import com.example.data.rpc.LiveNetworkValidatorClient
import com.example.data.rpc.MarketAndExplorerClient
import com.example.data.rpc.MempoolFeesSnapshot
import com.example.data.rpc.PlaidLiveClient
import com.example.data.rpc.PlaidLiveStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MarketPortfolioTab(val label: String) {
    WATCHLIST("Watchlists"),
    MARKET("Market Oracle"),
    CALCULATOR("Units & Validators")
}

data class WatchAddressDraft(
    val id: Long = 0L,
    val label: String = "",
    val chainName: String = "Bitcoin",
    val ticker: String = "BTC",
    val address: String = "",
    val notes: String = ""
)

data class PortfolioMarketUiState(
    val activeTab: MarketPortfolioTab = MarketPortfolioTab.WATCHLIST,
    val activeEnvironmentId: String = "mainnet_local",
    val watchAddresses: List<WatchAddressEntity> = emptyList(),
    val queryingWatchIds: Set<Long> = emptySet(),
    val watchEditorDraft: WatchAddressDraft? = null,
    val watchEditorError: String? = null,
    val marketQuotes: List<MarketQuoteEntity> = emptyList(),
    val cryptoPricesUsd: Map<String, Double> = emptyMap(),
    val selectedCoinId: String = "bitcoin",
    val preferredFiat: String = "USD",
    val fxRatesPerUsd: Map<String, Double> = FinancialUnitConverter.defaultFxRates,
    val mempoolFees: MempoolFeesSnapshot? = null,
    val isRefreshingMarket: Boolean = false,
    val marketStatusMessage: String? = null,
    val marketError: String? = null,
    val calcBtcAmount: String = "1.0",
    val calcTxVbytes: String = "140",
    val converterAmountInput: String = "100000",
    val converterFromUnit: FinancialUnit = FinancialUnit.SATOSHI,
    val converterToUnit: FinancialUnit = FinancialUnit.USD,
    val converterCustomBtcUsd: String = "",
    val relaysSnapshot: List<RelayEndpointEntity> = emptyList(),
    val plaidLiveStatus: PlaidLiveStatus? = null,
    val isProbingPlaid: Boolean = false,
    val plaidError: String? = null,
    val validatorCryptoAddress: String = "",
    val validatorCryptoChain: String = "Bitcoin",
    val validatorFiatInput: String = "",
    val validatorFiatCurrency: String = "USD",
    val cryptoValidationReport: LiveCryptoValidationReport? = null,
    val fiatValidationReport: LiveFiatValidationReport? = null,
    val isValidating: Boolean = false,
    val validatorError: String? = null
)

class PortfolioMarketViewModel(
    private val repository: CoreLensRepository,
    private val marketClient: MarketAndExplorerClient = MarketAndExplorerClient(),
    private val plaidClient: PlaidLiveClient = PlaidLiveClient(),
    private val validatorClient: LiveNetworkValidatorClient = LiveNetworkValidatorClient()
) : ViewModel() {

    private val _uiState = MutableStateFlow(PortfolioMarketUiState())
    val uiState: StateFlow<PortfolioMarketUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.watchAddresses.collect { items ->
                _uiState.update { it.copy(watchAddresses = items) }
            }
        }
        viewModelScope.launch {
            repository.marketQuotes.collect { quotes ->
                val priceMap = buildMap {
                    quotes.forEach { q ->
                        if (q.priceUsd > 0.0) {
                            put(q.symbol.uppercase(), q.priceUsd)
                        }
                    }
                    putIfAbsent("USDC", 1.0)
                    putIfAbsent("USDT", 1.0)
                    putIfAbsent("DAI", 1.0)
                }
                _uiState.update { state ->
                    val selected = quotes.find { it.coinId == state.selectedCoinId }?.coinId
                        ?: quotes.firstOrNull()?.coinId
                        ?: state.selectedCoinId
                    state.copy(
                        marketQuotes = quotes,
                        cryptoPricesUsd = priceMap,
                        selectedCoinId = selected
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.relays.collect { relays ->
                _uiState.update { it.copy(relaysSnapshot = relays) }
            }
        }
        viewModelScope.launch {
            repository.preferences.settingsFlow.collect { prefs ->
                _uiState.update {
                    it.copy(
                        preferredFiat = prefs.preferredFiatCurrency,
                        activeEnvironmentId = prefs.activeEnvironmentId
                    )
                }
            }
        }
        refreshLiveMarketOracle()
        probePlaidLiveDirectory()
    }

    fun selectTab(tab: MarketPortfolioTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectCoin(coinId: String) {
        _uiState.update { it.copy(selectedCoinId = coinId) }
    }

    fun setPreferredFiat(fiatCode: String) {
        _uiState.update { it.copy(preferredFiat = fiatCode) }
        viewModelScope.launch {
            repository.preferences.setPreferredFiat(fiatCode)
        }
    }

    fun updateCalcInputs(btcAmount: String, txVbytes: String) {
        _uiState.update { it.copy(calcBtcAmount = btcAmount, calcTxVbytes = txVbytes) }
    }

    fun updateConverterAmount(amount: String) {
        _uiState.update { it.copy(converterAmountInput = amount) }
    }

    fun selectConverterFromUnit(unit: FinancialUnit) {
        _uiState.update { it.copy(converterFromUnit = unit) }
    }

    fun selectConverterToUnit(unit: FinancialUnit) {
        _uiState.update { it.copy(converterToUnit = unit) }
    }

    fun swapConverterUnits() {
        _uiState.update { state ->
            state.copy(
                converterFromUnit = state.converterToUnit,
                converterToUnit = state.converterFromUnit
            )
        }
    }

    fun applyConverterPreset(amount: String, fromUnit: FinancialUnit, toUnit: FinancialUnit) {
        _uiState.update {
            it.copy(
                converterAmountInput = amount,
                converterFromUnit = fromUnit,
                converterToUnit = toUnit
            )
        }
    }

    fun updateConverterCustomBtcUsd(rateText: String) {
        _uiState.update { it.copy(converterCustomBtcUsd = rateText) }
    }

    fun openConverterView() {
        _uiState.update {
            it.copy(
                activeTab = MarketPortfolioTab.CALCULATOR,
                converterAmountInput = "1",
                converterFromUnit = FinancialUnit.BTC,
                converterToUnit = FinancialUnit.USD
            )
        }
    }

    fun openAddWatchAddress(prefillAddress: String = "", prefillChain: String = "Bitcoin", prefillTicker: String = "BTC") {
        _uiState.update {
            it.copy(
                activeTab = MarketPortfolioTab.WATCHLIST,
                watchEditorError = null,
                watchEditorDraft = WatchAddressDraft(
                    label = if (prefillAddress.isNotBlank()) "Inspected Address" else "",
                    chainName = prefillChain,
                    ticker = prefillTicker,
                    address = prefillAddress
                )
            )
        }
    }

    fun openEditWatchAddress(entity: WatchAddressEntity) {
        _uiState.update {
            it.copy(
                watchEditorError = null,
                watchEditorDraft = WatchAddressDraft(
                    id = entity.id,
                    label = entity.label,
                    chainName = entity.chainName,
                    ticker = entity.ticker,
                    address = entity.address,
                    notes = entity.notes
                )
            )
        }
    }

    fun updateWatchDraft(transform: (WatchAddressDraft) -> WatchAddressDraft) {
        _uiState.update { state ->
            state.watchEditorDraft?.let {
                state.copy(watchEditorDraft = transform(it), watchEditorError = null)
            } ?: state
        }
    }

    fun dismissWatchEditor() {
        _uiState.update { it.copy(watchEditorDraft = null, watchEditorError = null) }
    }

    fun saveWatchDraft() {
        val draft = _uiState.value.watchEditorDraft ?: return
        val validation = AddressValidator.validatePublicAddress(draft.address, draft.chainName)
        if (!validation.valid) {
            _uiState.update {
                it.copy(watchEditorError = validation.errorMessage ?: "Invalid public address")
            }
            return
        }
        val entity = WatchAddressEntity(
            id = draft.id,
            label = draft.label.trim().ifBlank { "${draft.ticker.uppercase()} Watch" },
            chainName = draft.chainName.trim().ifBlank { validation.networkHint },
            ticker = draft.ticker.trim().uppercase().ifBlank { "BTC" },
            address = validation.normalizedAddress,
            formatClassification = validation.classification,
            isValidFormat = true,
            notes = draft.notes.trim(),
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            val savedId = repository.saveWatchAddress(entity)
            _uiState.update { it.copy(watchEditorDraft = null, watchEditorError = null) }
            queryWatchAddressBalance(entity.copy(id = savedId))
        }
    }

    fun probePlaidLiveDirectory() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isProbingPlaid = true,
                    plaidError = null
                )
            }
            val result = plaidClient.probeLiveDirectory()
            val existing = repository.getRelaysSnapshot().find {
                it.endpointUrl.contains("production.plaid.com", ignoreCase = true)
            }
            val baseEntity = existing ?: RelayEndpointEntity(
                name = "Plaid Production Directory",
                chainName = "Plaid Production",
                ticker = "PLAID",
                protocolType = "REST_POST",
                endpointUrl = "https://production.plaid.com/institutions/get",
                probeMethod = "POST /institutions/get",
                probeParamsJson = "{\"client_id\":\"{{PLAID_CLIENT_ID}}\",\"secret\":\"{{PLAID_SECRET}}\",\"count\":5,\"offset\":0,\"country_codes\":[\"US\",\"GB\",\"CA\"]}",
                routingTimeoutMs = 12000,
                retryCount = 1
            )

            result
                .onSuccess { status ->
                    repository.saveRelay(
                        baseEntity.copy(
                            lastStatus = "HTTP 200",
                            lastLatencyMs = status.latencyMs,
                            lastResponseSnippet = status.institutionsSample.joinToString(", ").ifBlank { status.message },
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    _uiState.update {
                        it.copy(
                            isProbingPlaid = false,
                            plaidLiveStatus = status,
                            plaidError = null
                        )
                    }
                }
                .onFailure { err ->
                    val errMsg = err.message ?: "Plaid Production probe failed"
                    repository.saveRelay(
                        baseEntity.copy(
                            lastStatus = "Needs Secrets",
                            lastLatencyMs = null,
                            lastResponseSnippet = errMsg.take(240),
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    _uiState.update {
                        it.copy(
                            isProbingPlaid = false,
                            plaidError = errMsg
                        )
                    }
                }
        }
    }

    fun updateCryptoValidatorInputs(address: String? = null, chain: String? = null) {
        _uiState.update {
            it.copy(
                validatorCryptoAddress = address ?: it.validatorCryptoAddress,
                validatorCryptoChain = chain ?: it.validatorCryptoChain,
                validatorError = null
            )
        }
    }

    fun updateFiatValidatorInputs(identifier: String? = null, currencyCode: String? = null) {
        _uiState.update {
            it.copy(
                validatorFiatInput = identifier ?: it.validatorFiatInput,
                validatorFiatCurrency = currencyCode ?: it.validatorFiatCurrency,
                validatorError = null
            )
        }
    }

    fun runLiveCryptoValidator() {
        val addr = _uiState.value.validatorCryptoAddress
        val chain = _uiState.value.validatorCryptoChain
        viewModelScope.launch {
            _uiState.update { it.copy(isValidating = true, validatorError = null) }
            validatorClient.validateCryptoAddressLive(addr, chain)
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
                        it.copy(isValidating = false, validatorError = err.message ?: "Crypto validation failed")
                    }
                }
        }
    }

    fun runLiveFiatValidator() {
        val id = _uiState.value.validatorFiatInput
        val fiat = _uiState.value.validatorFiatCurrency
        viewModelScope.launch {
            _uiState.update { it.copy(isValidating = true, validatorError = null) }
            validatorClient.validateFiatRailLive(id, fiat)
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
                        it.copy(isValidating = false, validatorError = err.message ?: "Fiat validation failed")
                    }
                }
        }
    }

    fun queryWatchAddressBalance(entity: WatchAddressEntity) {
        viewModelScope.launch {
            _uiState.update { it.copy(queryingWatchIds = it.queryingWatchIds + entity.id) }
            val stateSnapshot = _uiState.value
            val result = marketClient.queryWatchAddressReadOnly(
                entity = entity,
                configuredRelays = stateSnapshot.relaysSnapshot,
                activeEnvironmentId = stateSnapshot.activeEnvironmentId
            )
            result.onSuccess { res ->
                repository.saveWatchAddress(
                    entity.copy(
                        lastObservedBalanceDisplay = res.balanceDisplay,
                        confirmedSatoshis = res.confirmedSatoshis,
                        unconfirmedSatoshis = res.unconfirmedSatoshis,
                        txCount = res.txCount,
                        lastSyncedAt = System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }.onFailure { err ->
                repository.saveWatchAddress(
                    entity.copy(
                        lastObservedBalanceDisplay = err.message?.take(96) ?: "Query unavailable",
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            _uiState.update { it.copy(queryingWatchIds = it.queryingWatchIds - entity.id) }
        }
    }

    fun deleteWatchAddress(id: Long) {
        viewModelScope.launch {
            repository.deleteWatchAddress(id)
        }
    }

    fun refreshLiveMarketOracle() {
        viewModelScope.launch {
            val activeEnv = _uiState.value.activeEnvironmentId
            _uiState.update {
                it.copy(
                    isRefreshingMarket = true,
                    marketError = null,
                    marketStatusMessage = "Fetching CoinGecko, Open FX & Mempool fees…"
                )
            }
            marketClient.fetchLiveMarketOracle(activeEnv)
                .onSuccess { oracle ->
                    repository.replaceMarketQuotes(oracle.quotes)
                    _uiState.update {
                        it.copy(
                            isRefreshingMarket = false,
                            fxRatesPerUsd = oracle.fxRatesPerUsd,
                            mempoolFees = oracle.mempoolFees,
                            marketStatusMessage = "Synced ${oracle.quotes.size} assets · ${oracle.fxRatesPerUsd.size} FX currencies live",
                            marketError = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isRefreshingMarket = false,
                            marketStatusMessage = null,
                            marketError = err.message ?: "Unable to reach live market oracle"
                        )
                    }
                }
        }
    }

    class Factory(private val repository: CoreLensRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PortfolioMarketViewModel(repository = repository) as T
        }
    }
}
