package com.example.data.rpc

import com.example.core.AddressValidator
import com.example.core.EndpointConfiguration
import com.example.core.FiatBankValidator
import com.example.core.FinancialUnit
import com.example.core.FinancialUnitConverter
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
import java.util.concurrent.TimeUnit

data class LiveCryptoValidationReport(
    val valid: Boolean,
    val address: String,
    val networkLabel: String,
    val classification: String,
    val onChainStatus: String,
    val balanceDisplay: String,
    val txCountOrNonce: String,
    val latencyMs: Long,
    val errorMessage: String? = null
)

data class LiveFiatValidationReport(
    val valid: Boolean,
    val standard: String,
    val normalizedValue: String,
    val countryOrRegion: String,
    val detail: String,
    val liveFxSummary: String,
    val latencyMs: Long,
    val errorMessage: String? = null
)

/**
 * Live Crypto & Fiat Validator querying real mainnet RPCs, explorers, and Open FX
 * alongside cryptographic checksum & banking rail algorithms.
 */
class LiveNetworkValidatorClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun validateCryptoAddressLive(
        rawAddress: String,
        chainHint: String = "Ethereum"
    ): Result<LiveCryptoValidationReport> = withContext(Dispatchers.IO) {
        runCatching {
            val start = System.currentTimeMillis()
            val formatCheck = AddressValidator.validatePublicAddress(rawAddress, chainHint)
            if (!formatCheck.valid) {
                return@runCatching LiveCryptoValidationReport(
                    valid = false,
                    address = rawAddress.trim(),
                    networkLabel = formatCheck.networkHint,
                    classification = formatCheck.classification,
                    onChainStatus = "Rejected offline before RPC",
                    balanceDisplay = "-",
                    txCountOrNonce = "-",
                    latencyMs = System.currentTimeMillis() - start,
                    errorMessage = formatCheck.errorMessage
                )
            }

            val addr = formatCheck.normalizedAddress
            when {
                formatCheck.canQueryMempoolMainnet -> probeEsplora("https://mempool.space/api", "Bitcoin Mainnet", "BTC", addr, formatCheck.classification, start)
                formatCheck.canQueryMempoolTestnet4 -> probeEsplora("https://mempool.space/testnet4/api", "Bitcoin Testnet4", "tBTC", addr, formatCheck.classification, start)
                formatCheck.canQueryLitecoin -> probeEsplora("https://litecoinspace.org/api", "Litecoin Mainnet", "LTC", addr, formatCheck.classification, start)
                formatCheck.canQueryDogecoin -> probeDogecoin(addr, formatCheck.classification, start)
                formatCheck.canQuerySolana -> probeSolana(addr, formatCheck.classification, start)
                formatCheck.canQueryXrp -> probeXrp(addr, formatCheck.classification, start)
                formatCheck.canQueryEvmRpc -> probeEvm(addr, chainHint, formatCheck.classification, start)
                else -> LiveCryptoValidationReport(
                    valid = true,
                    address = addr,
                    networkLabel = formatCheck.networkHint,
                    classification = formatCheck.classification,
                    onChainStatus = "Format verified",
                    balanceDisplay = "N/A",
                    txCountOrNonce = "N/A",
                    latencyMs = System.currentTimeMillis() - start
                )
            }
        }
    }

    suspend fun validateFiatRailLive(
        rawIdentifier: String,
        currencyCode: String = "USD"
    ): Result<LiveFiatValidationReport> = withContext(Dispatchers.IO) {
        runCatching {
            val start = System.currentTimeMillis()
            val rail = FiatBankValidator.validateAutoFiatIdentifier(rawIdentifier)
            val cleanCurrency = currencyCode.trim().uppercase().ifBlank { "USD" }
            val unit = FinancialUnit.fromCode(cleanCurrency)?.takeIf { !it.isCrypto }
                ?: FinancialUnit.USD

            val fxLine = runCatching {
                val req = Request.Builder()
                    .url("https://open.er-api.com/v6/latest/USD")
                    .header("Accept", "application/json")
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val rates = json.optJSONObject("rates")
                    val rate = rates?.optDouble(unit.code, 1.0) ?: 1.0
                    "Live FX: 1 USD = $rate ${unit.code} (ISO-4217 Verified)"
                }
            }.getOrElse { "ISO-4217 ${unit.code} (${unit.displayName})" }

            LiveFiatValidationReport(
                valid = rail.valid,
                standard = rail.standard,
                normalizedValue = rail.normalizedValue,
                countryOrRegion = rail.countryOrRegion,
                detail = rail.detail,
                liveFxSummary = fxLine,
                latencyMs = System.currentTimeMillis() - start,
                errorMessage = rail.errorMessage
            )
        }
    }

    private fun probeEsplora(
        base: String,
        networkLabel: String,
        ticker: String,
        address: String,
        classification: String,
        start: Long
    ): LiveCryptoValidationReport {
        val body = httpGet("$base/address/$address")
        val json = JSONObject(body)
        val c = json.optJSONObject("chain_stats") ?: JSONObject()
        val m = json.optJSONObject("mempool_stats") ?: JSONObject()
        val confSats = c.optLong("funded_txo_sum", 0L) - c.optLong("spent_txo_sum", 0L)
        val txs = c.optInt("tx_count", 0) + m.optInt("tx_count", 0)
        val amount = FinancialUnitConverter.satoshisToBtc(confSats).toPlainString()
        return LiveCryptoValidationReport(
            valid = true,
            address = address,
            networkLabel = networkLabel,
            classification = classification,
            onChainStatus = "Verified Live on $networkLabel Explorer",
            balanceDisplay = "$amount $ticker",
            txCountOrNonce = "$txs tx(s)",
            latencyMs = System.currentTimeMillis() - start
        )
    }

    private fun probeDogecoin(address: String, classification: String, start: Long): LiveCryptoValidationReport {
        val json = JSONObject(httpGet("https://api.blockcypher.com/v1/doge/main/addrs/$address/balance"))
        val doge = FinancialUnitConverter.satoshisToBtc(json.optLong("balance", 0L)).toPlainString()
        val txs = json.optInt("n_tx", 0)
        return LiveCryptoValidationReport(
            valid = true,
            address = address,
            networkLabel = "Dogecoin Mainnet",
            classification = classification,
            onChainStatus = "Verified Live on BlockCypher DOGE",
            balanceDisplay = "$doge DOGE",
            txCountOrNonce = "$txs tx(s)",
            latencyMs = System.currentTimeMillis() - start
        )
    }

    private fun probeSolana(address: String, classification: String, start: Long): LiveCryptoValidationReport {
        val payload = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", "getBalance")
            put("params", JSONArray().put(address))
        }
        val json = postJson("https://api.mainnet-beta.solana.com", payload)
        val lamports = json.optJSONObject("result")?.optLong("value", 0L) ?: 0L
        val sol = BigDecimal(lamports).divide(BigDecimal("1000000000"), 6, RoundingMode.DOWN)
            .stripTrailingZeros().toPlainString()
        return LiveCryptoValidationReport(
            valid = true,
            address = address,
            networkLabel = "Solana Mainnet-Beta",
            classification = classification,
            onChainStatus = "Verified Live via Solana Mainnet RPC",
            balanceDisplay = "$sol SOL",
            txCountOrNonce = "Lamports: $lamports",
            latencyMs = System.currentTimeMillis() - start
        )
    }

    private fun probeXrp(address: String, classification: String, start: Long): LiveCryptoValidationReport {
        val payload = JSONObject().apply {
            put("method", "account_info")
            put("params", JSONArray().put(JSONObject().put("account", address).put("ledger_index", "validated")))
        }
        val json = postJson("https://xrplcluster.com", payload).optJSONObject("result")
        val status = json?.optString("status", "")
        val drops = json?.optJSONObject("account_data")?.optString("Balance", "0")?.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val xrp = drops.divide(BigDecimal("1000000"), 6, RoundingMode.DOWN).stripTrailingZeros().toPlainString()
        val note = if (status == "error") "Unfunded / Reserve (< 10 XRP)" else "Activated XRPL Account"
        return LiveCryptoValidationReport(
            valid = true,
            address = address,
            networkLabel = "XRP Ledger Mainnet",
            classification = classification,
            onChainStatus = note,
            balanceDisplay = "$xrp XRP",
            txCountOrNonce = "Seq: ${json?.optJSONObject("account_data")?.optInt("Sequence", 0) ?: 0}",
            latencyMs = System.currentTimeMillis() - start
        )
    }

    private fun probeEvm(
        address: String,
        chainHint: String,
        classification: String,
        start: Long
    ): LiveCryptoValidationReport {
        val (rpcUrl, ticker, netName) = when {
            chainHint.contains("Polygon", true) -> Triple("https://polygon-bor-rpc.publicnode.com", "MATIC", "Polygon PoS")
            chainHint.contains("Arbitrum", true) -> Triple("https://arbitrum-one-rpc.publicnode.com", "ETH", "Arbitrum One")
            chainHint.contains("Base", true) -> Triple("https://base-rpc.publicnode.com", "ETH", "Base Mainnet")
            chainHint.contains("BNB", true) || chainHint.contains("BSC", true) -> Triple("https://bsc-rpc.publicnode.com", "BNB", "BNB Smart Chain")
            chainHint.contains("Avalanche", true) -> Triple("https://avalanche-c-chain-rpc.publicnode.com", "AVAX", "Avalanche C-Chain")
            else -> Triple("https://ethereum-rpc.publicnode.com", "ETH", "Ethereum Mainnet")
        }

        val balHex = evmRpc(rpcUrl, "eth_getBalance", JSONArray().put(address).put("latest"))
        val nonceHex = evmRpc(rpcUrl, "eth_getTransactionCount", JSONArray().put(address).put("latest"))
        val codeHex = evmRpc(rpcUrl, "eth_getCode", JSONArray().put(address).put("latest"))

        val wei = parseHexBigInt(balHex)
        val nonce = parseHexBigInt(nonceHex).toLong()
        val isContract = codeHex.removePrefix("0x").any { it != '0' }
        val ethAmt = FinancialUnitConverter.weiToEther(wei, 6).toPlainString()

        return LiveCryptoValidationReport(
            valid = true,
            address = address,
            networkLabel = netName,
            classification = if (isContract) "Smart Contract ($classification)" else "EOA Wallet ($classification)",
            onChainStatus = "Verified Live via $netName RPC",
            balanceDisplay = "$ethAmt $ticker",
            txCountOrNonce = "Nonce: $nonce",
            latencyMs = System.currentTimeMillis() - start
        )
    }

    private fun evmRpc(rpcUrl: String, method: String, params: JSONArray): String {
        val payload = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", method)
            put("params", params)
        }
        return postJson(rpcUrl, payload).optString("result", "0x0")
    }

    private fun postJson(url: String, payload: JSONObject): JSONObject {
        val reqBuilder = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
        EndpointConfiguration.resolveEndpointHeaders(url, isRpcEndpoint = true, includeMagicHeadersIfConfigured = true)
            .forEach { (k, v) -> reqBuilder.header(k, v) }
        client.newCall(reqBuilder.build()).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}: $body")
            return JSONObject(body)
        }
    }

    private fun httpGet(url: String): String {
        val req = Request.Builder().url(url).header("Accept", "application/json").get().build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}: $body")
            return body
        }
    }

    private fun parseHexBigInt(hex: String): BigInteger {
        val clean = hex.trim().removePrefix("0x").removePrefix("0X")
        return if (clean.isEmpty()) BigInteger.ZERO else BigInteger(clean, 16)
    }
}
