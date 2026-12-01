package com.example.data.rpc

import com.example.core.AddressValidator
import com.example.core.EndpointConfiguration
import com.example.core.FinancialUnit
import com.example.core.FinancialUnitConverter
import com.example.core.ResolvedOracleEndpoints
import com.example.data.local.MarketQuoteEntity
import com.example.data.local.RelayEndpointEntity
import com.example.data.local.WatchAddressEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.util.Locale
import java.util.concurrent.TimeUnit

data class MempoolFeesSnapshot(
    val fastestFeeSatVb: Int,
    val halfHourFeeSatVb: Int,
    val hourFeeSatVb: Int,
    val economyFeeSatVb: Int,
    val minimumFeeSatVb: Int,
    val tipHeight: Long?,
    val fetchedAtMillis: Long = System.currentTimeMillis()
)

data class MarketOracleSnapshot(
    val quotes: List<MarketQuoteEntity>,
    val fxRatesPerUsd: Map<String, Double>,
    val mempoolFees: MempoolFeesSnapshot?,
    val fetchedAtMillis: Long = System.currentTimeMillis()
)

data class WatchAddressBalanceResult(
    val balanceDisplay: String,
    val confirmedSatoshis: Long,
    val unconfirmedSatoshis: Long,
    val txCount: Int
)

/**
 * Live multi-chain explorer, CoinGecko spot oracle, 24-currency Open FX rate oracle,
 * and Mempool.space recommended fee fetcher via OkHttp.
 */
class MarketAndExplorerClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun fetchLiveMarketOracle(
        activeEnvironmentId: String = "mainnet_local"
    ): Result<MarketOracleSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val endpoints = EndpointConfiguration.resolveOracleEndpoints(activeEnvironmentId)
            val quotes = fetchCoinGeckoMarkets(endpoints)
            val fx = runCatching { fetchOpenErFxRates(endpoints.fxOracleUrl) }.getOrElse { defaultFxRates() }
            val fees = runCatching { fetchMempoolFeesSnapshot(endpoints) }.getOrNull()
            MarketOracleSnapshot(
                quotes = quotes,
                fxRatesPerUsd = fx,
                mempoolFees = fees
            )
        }
    }

    suspend fun fetchMempoolFees(
        activeEnvironmentId: String = "mainnet_local"
    ): Result<MempoolFeesSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val endpoints = EndpointConfiguration.resolveOracleEndpoints(activeEnvironmentId)
            fetchMempoolFeesSnapshot(endpoints)
        }
    }

    suspend fun queryWatchAddressReadOnly(
        entity: WatchAddressEntity,
        configuredRelays: List<RelayEndpointEntity>,
        activeEnvironmentId: String = "mainnet_local"
    ): Result<WatchAddressBalanceResult> = withContext(Dispatchers.IO) {
        runCatching {
            val validation = AddressValidator.validatePublicAddress(entity.address, entity.chainName)
            if (!validation.valid) {
                throw IllegalArgumentException(validation.errorMessage ?: "Invalid public address format")
            }

            when {
                validation.canQueryMempoolMainnet -> {
                    queryEsploraAddress("https://mempool.space/api", validation.normalizedAddress, "BTC")
                }
                validation.canQueryMempoolTestnet4 -> {
                    val base = EndpointConfiguration.resolveExplorerBaseForAddress(
                        isMainnet = false,
                        isTestnetOrSignet = true,
                        activeEnvironmentId = activeEnvironmentId
                    )
                    queryEsploraAddress(base, validation.normalizedAddress, "tBTC")
                }
                validation.canQueryLitecoin -> {
                    queryEsploraAddress("https://litecoinspace.org/api", validation.normalizedAddress, "LTC")
                }
                validation.canQueryDogecoin -> {
                    queryBlockCypherDoge(validation.normalizedAddress)
                }
                validation.canQuerySolana -> {
                    querySolanaBalance(validation.normalizedAddress)
                }
                validation.canQueryXrp -> {
                    queryXrpBalance(validation.normalizedAddress)
                }
                validation.canQueryEvmRpc -> {
                    val evmRelay = configuredRelays.firstOrNull {
                        it.protocolType == "JSON_RPC" &&
                            it.endpointUrl.startsWith("http") &&
                            (it.chainName.contains(entity.chainName, ignoreCase = true) ||
                                it.ticker.equals(entity.ticker, ignoreCase = true))
                    } ?: defaultEvmRelayFor(entity.chainName)
                    queryEvmBalanceRpc(evmRelay, validation.normalizedAddress, entity.ticker)
                }
                else -> {
                    throw IllegalStateException("No live explorer route matched for ${entity.chainName}")
                }
            }
        }
    }

    private fun defaultEvmRelayFor(chainName: String): RelayEndpointEntity {
        val url = when {
            chainName.contains("Polygon", true) -> "https://polygon-bor-rpc.publicnode.com"
            chainName.contains("Arbitrum", true) -> "https://arbitrum-one-rpc.publicnode.com"
            chainName.contains("Base", true) -> "https://base-rpc.publicnode.com"
            chainName.contains("BNB", true) || chainName.contains("BSC", true) -> "https://bsc-rpc.publicnode.com"
            chainName.contains("Avalanche", true) -> "https://avalanche-c-chain-rpc.publicnode.com"
            else -> "https://ethereum-rpc.publicnode.com"
        }
        return RelayEndpointEntity(
            name = chainName,
            chainName = chainName,
            ticker = "ETH",
            protocolType = "JSON_RPC",
            endpointUrl = url,
            probeMethod = "eth_blockNumber",
            probeParamsJson = "[]"
        )
    }

    private fun fetchCoinGeckoMarkets(endpoints: ResolvedOracleEndpoints): List<MarketQuoteEntity> {
        val reqBuilder = Request.Builder()
            .url(endpoints.coinGeckoMarketsUrl)
            .header("Accept", "application/json")
            .header("User-Agent", "CoreLens-Android/6.0")
            .get()

        if (!endpoints.coinGeckoHeaderName.isNullOrBlank() && !endpoints.coinGeckoHeaderValue.isNullOrBlank()) {
            reqBuilder.header(endpoints.coinGeckoHeaderName, endpoints.coinGeckoHeaderValue)
        }

        client.newCall(reqBuilder.build()).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("CoinGecko HTTP ${response.code}")
            }
            val arr = JSONArray(body)
            val now = System.currentTimeMillis()
            val out = mutableListOf<MarketQuoteEntity>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val sparklineArr = obj.optJSONObject("sparkline_in_7d")?.optJSONArray("price")
                val sparklineCsv = buildString {
                    if (sparklineArr != null) {
                        val step = maxOf(1, sparklineArr.length() / 24)
                        var idx = 0
                        while (idx < sparklineArr.length()) {
                            if (isNotEmpty()) append(',')
                            append(String.format(Locale.US, "%.4f", sparklineArr.optDouble(idx, 0.0)))
                            idx += step
                        }
                    }
                }
                out.add(
                    MarketQuoteEntity(
                        coinId = obj.optString("id"),
                        symbol = obj.optString("symbol").uppercase(),
                        name = obj.optString("name"),
                        priceUsd = obj.optDouble("current_price", 0.0),
                        change24hPct = obj.optDouble("price_change_percentage_24h", 0.0),
                        marketCapUsd = obj.optDouble("market_cap", 0.0),
                        volume24hUsd = obj.optDouble("total_volume", 0.0),
                        sparklineCsv = sparklineCsv,
                        updatedAt = now
                    )
                )
            }
            return out
        }
    }

    private fun fetchOpenErFxRates(fxOracleUrl: String): Map<String, Double> {
        val request = Request.Builder()
            .url(fxOracleUrl)
            .header("Accept", "application/json")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IllegalStateException("FX HTTP ${response.code}")
            val json = JSONObject(body)
            val rates = json.optJSONObject("rates") ?: return defaultFxRates()
            val keys = FinancialUnit.fiatUnits().map { it.code }
            return keys.associateWith { code ->
                rates.optDouble(code, defaultFxRates()[code] ?: 1.0)
            }
        }
    }

    private fun fetchMempoolFeesSnapshot(endpoints: ResolvedOracleEndpoints): MempoolFeesSnapshot {
        val feeReq = Request.Builder()
            .url(endpoints.mempoolFeesUrl)
            .header("Accept", "application/json")
            .get()
            .build()
        val feesJson = client.newCall(feeReq).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IllegalStateException("Mempool fee HTTP ${response.code}")
            JSONObject(body)
        }

        val tipHeight = runCatching {
            val tipReq = Request.Builder()
                .url(endpoints.mempoolTipHeightUrl)
                .get()
                .build()
            client.newCall(tipReq).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string()?.trim()?.toLongOrNull() else null
            }
        }.getOrNull()

        return MempoolFeesSnapshot(
            fastestFeeSatVb = feesJson.optInt("fastestFee", 0),
            halfHourFeeSatVb = feesJson.optInt("halfHourFee", 0),
            hourFeeSatVb = feesJson.optInt("hourFee", 0),
            economyFeeSatVb = feesJson.optInt("economyFee", 0),
            minimumFeeSatVb = feesJson.optInt("minimumFee", 0),
            tipHeight = tipHeight
        )
    }

    private fun queryEsploraAddress(apiBase: String, address: String, ticker: String): WatchAddressBalanceResult {
        val req = Request.Builder()
            .url("${apiBase.trimEnd('/')}/address/$address")
            .header("Accept", "application/json")
            .get()
            .build()

        client.newCall(req).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Explorer HTTP ${response.code}: $body")
            }
            val json = JSONObject(body)
            val chainStats = json.optJSONObject("chain_stats") ?: JSONObject()
            val mempoolStats = json.optJSONObject("mempool_stats") ?: JSONObject()

            val confirmedSats =
                chainStats.optLong("funded_txo_sum", 0L) - chainStats.optLong("spent_txo_sum", 0L)
            val mempoolSats =
                mempoolStats.optLong("funded_txo_sum", 0L) - mempoolStats.optLong("spent_txo_sum", 0L)
            val txCount = chainStats.optInt("tx_count", 0) + mempoolStats.optInt("tx_count", 0)

            val btc = FinancialUnitConverter.satoshisToBtc(confirmedSats).toPlainString()
            val display = if (mempoolSats != 0L) {
                "$btc $ticker (pending ${if (mempoolSats > 0) "+" else ""}$mempoolSats)"
            } else {
                "$btc $ticker"
            }

            return WatchAddressBalanceResult(
                balanceDisplay = display,
                confirmedSatoshis = confirmedSats,
                unconfirmedSatoshis = mempoolSats,
                txCount = txCount
            )
        }
    }

    private fun queryBlockCypherDoge(address: String): WatchAddressBalanceResult {
        val req = Request.Builder()
            .url("https://api.blockcypher.com/v1/doge/main/addrs/$address/balance")
            .header("Accept", "application/json")
            .get()
            .build()
        client.newCall(req).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IllegalStateException("Dogecoin API HTTP ${response.code}")
            val json = JSONObject(body)
            val confSats = json.optLong("balance", 0L)
            val unconfSats = json.optLong("unconfirmed_balance", 0L)
            val txCount = json.optInt("n_tx", 0)
            val doge = FinancialUnitConverter.satoshisToBtc(confSats).toPlainString()
            return WatchAddressBalanceResult("$doge DOGE", confSats, unconfSats, txCount)
        }
    }

    private fun querySolanaBalance(address: String): WatchAddressBalanceResult {
        val payload = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", "getBalance")
            put("params", JSONArray().put(address))
        }
        val req = Request.Builder()
            .url("https://api.mainnet-beta.solana.com")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("Solana RPC HTTP ${resp.code}")
            val lamports = JSONObject(body).optJSONObject("result")?.optLong("value", 0L) ?: 0L
            val sol = BigDecimal(lamports).divide(BigDecimal("1000000000"), 6, RoundingMode.DOWN)
                .stripTrailingZeros().toPlainString()
            return WatchAddressBalanceResult("$sol SOL", 0L, 0L, 0)
        }
    }

    private fun queryXrpBalance(address: String): WatchAddressBalanceResult {
        val payload = JSONObject().apply {
            put("method", "account_info")
            put("params", JSONArray().put(JSONObject().put("account", address).put("ledger_index", "validated")))
        }
        val req = Request.Builder()
            .url("https://xrplcluster.com")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("XRPL HTTP ${resp.code}")
            val res = JSONObject(body).optJSONObject("result")
            val dropsStr = res?.optJSONObject("account_data")?.optString("Balance", "0") ?: "0"
            val drops = dropsStr.toBigDecimalOrNull() ?: BigDecimal.ZERO
            val xrp = drops.divide(BigDecimal("1000000"), 6, RoundingMode.DOWN).stripTrailingZeros().toPlainString()
            return WatchAddressBalanceResult("$xrp XRP", 0L, 0L, 0)
        }
    }

    private fun queryEvmBalanceRpc(
        evmRelay: RelayEndpointEntity,
        address: String,
        ticker: String
    ): WatchAddressBalanceResult {
        val resolvedUrl = EndpointConfiguration.interpolateTemplate(
            rawValue = evmRelay.endpointUrl.trim(),
            requireSecrets = true
        )
        val timeout = evmRelay.routingTimeoutMs.coerceIn(1000, 60000).toLong()
        val rpcClient = client.newBuilder()
            .connectTimeout(timeout, TimeUnit.MILLISECONDS)
            .readTimeout(timeout, TimeUnit.MILLISECONDS)
            .build()

        val payload = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", "eth_getBalance")
            put("params", JSONArray().put(address).put("latest"))
        }
        val reqBuilder = Request.Builder()
            .url(resolvedUrl)
            .post(payload.toString().toRequestBody(jsonMediaType))

        EndpointConfiguration.resolveEndpointHeaders(
            endpointUrl = resolvedUrl,
            explicitAuthHeaderName = evmRelay.authHeaderName,
            explicitAuthHeaderValue = evmRelay.authHeaderValue,
            customHeadersText = evmRelay.customHeadersText,
            isRpcEndpoint = true,
            includeMagicHeadersIfConfigured = true
        ).forEach { (key, value) ->
            reqBuilder.header(key, value)
        }

        rpcClient.newCall(reqBuilder.build()).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IllegalStateException("EVM RPC HTTP ${response.code}")
            val json = JSONObject(body)
            val errObj = json.optJSONObject("error")
            if (errObj != null) {
                throw IllegalStateException("EVM RPC Error (${errObj.optInt("code", -1)}): ${errObj.optString("message", "Unknown")}")
            }
            val hexResult = json.optString("result", "0x0").removePrefix("0x")
            val wei = if (hexResult.isBlank()) BigInteger.ZERO else BigInteger(hexResult, 16)
            val ethValue = FinancialUnitConverter.weiToEther(wei).toPlainString()
            return WatchAddressBalanceResult(
                balanceDisplay = "$ethValue ${ticker.ifBlank { "ETH" }}",
                confirmedSatoshis = 0L,
                unconfirmedSatoshis = 0L,
                txCount = 0
            )
        }
    }

    companion object {
        fun defaultFxRates(): Map<String, Double> = FinancialUnitConverter.defaultFxRates
    }
}
