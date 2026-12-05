package com.example.data.rpc

import com.example.core.wallet.Erc20Codec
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
import kotlin.math.abs

data class BridgeRouteQuote(
    val toolName: String,
    val fromChainId: Long,
    val toChainId: Long,
    val fromSymbol: String,
    val toSymbol: String,
    val fromAmountDisplay: String,
    val estimatedToAmountDisplay: String,
    val gasCostUsd: String,
    val executionDurationSec: Int,
    val approvalAddress: String,
    val routerTo: String,
    val calldataHex: String,
    val valueWei: BigInteger
)

data class StakingYieldSnapshot(
    val protocol: String,
    val assetSymbol: String,
    val apyPct: Double,
    val validatorCount: Int,
    val sourceUrl: String,
    val summary: String
)

data class FuturesTickerSnapshot(
    val instId: String,
    val lastPrice: Double,
    val open24h: Double,
    val high24h: Double,
    val low24h: Double,
    val volume24h: Double,
    val change24hPct: Double,
    val timestampMs: Long
)

enum class StrategyDirection(val label: String) {
    LONG_UP("Long (Up)"),
    SHORT_DOWN("Short (Down)"),
    DELTA_NEUTRAL("Delta-Neutral Grid")
}

data class StrategyPermutationResult(
    val id: String,
    val strategyName: String,
    val instId: String,
    val direction: StrategyDirection,
    val targetAllocationUsd: Double,
    val projectedAnnualYieldPct: Double,
    val maxEstimatedDrawdownPct: Double,
    val score: Double,
    val entryPrice: Double,
    val takeProfitPrice: Double,
    val stopLossPrice: Double,
    val mathFormula: String,
    val stepsCsv: String,
    val rationale: String
)

/**
 * Pure-Kotlin deterministic market permutation & yield strategy analyzer.
 * Evaluates DCA, Grid, Momentum, and Mean-Reversion permutations without randomized simulation.
 */
object StrategyPermutationEngine {

    fun evaluatePermutations(
        instId: String,
        markPriceUsd: Double,
        change24hPct: Double,
        capitalUsd: Double,
        riskTier: String = "BALANCED"
    ): List<StrategyPermutationResult> {
        val safeMark = if (markPriceUsd > 0.0) markPriceUsd else 1.0
        val safeCapital = capitalUsd.coerceAtLeast(10.0)
        val absMove = abs(change24hPct)
        val tierFactor = when (riskTier.uppercase(Locale.US)) {
            "CONSERVATIVE" -> 0.5
            "AGGRESSIVE" -> 1.65
            else -> 1.0
        }

        val longYield = (8.0 + (if (change24hPct >= 0.0) change24hPct * 1.4 else absMove * 0.6)) * tierFactor
        val shortYield = (7.5 + (if (change24hPct < 0.0) absMove * 1.5 else absMove * 0.45)) * tierFactor
        val gridYield = (10.5 + absMove * 1.8) * (0.75 + 0.25 * tierFactor)
        val breakoutYield = (11.0 + absMove * 2.1) * tierFactor

        return listOf(
            StrategyPermutationResult(
                id = "perm_long_momentum",
                strategyName = "Upward Trend Continuation (Long)",
                instId = instId,
                direction = StrategyDirection.LONG_UP,
                targetAllocationUsd = safeCapital * 0.40,
                projectedAnnualYieldPct = longYield,
                maxEstimatedDrawdownPct = 6.5 * tierFactor,
                score = (longYield * 1.2) - (if (change24hPct < -3.0) 4.0 else 0.0),
                entryPrice = safeMark,
                takeProfitPrice = safeMark * (1.0 + 0.045 * tierFactor),
                stopLossPrice = safeMark * (1.0 - 0.022 * tierFactor),
                mathFormula = "MARK_PRICE * (1 + 0.045 * $tierFactor)",
                stepsCsv = "FETCH_ORACLE,COMPUTE_FORMULA,DISPATCH_SIGNAL",
                rationale = "Captures upward trend expansion with 2.04x reward-to-risk stop protection."
            ),
            StrategyPermutationResult(
                id = "perm_short_reversion",
                strategyName = "Downward Hedge & Pullback (Short)",
                instId = instId,
                direction = StrategyDirection.SHORT_DOWN,
                targetAllocationUsd = safeCapital * 0.25,
                projectedAnnualYieldPct = shortYield,
                maxEstimatedDrawdownPct = 7.0 * tierFactor,
                score = (shortYield * 1.15) + (if (change24hPct < 0.0) 3.5 else 0.0),
                entryPrice = safeMark,
                takeProfitPrice = safeMark * (1.0 - 0.042 * tierFactor),
                stopLossPrice = safeMark * (1.0 + 0.020 * tierFactor),
                mathFormula = "MARK_PRICE * (1 - 0.042 * $tierFactor)",
                stepsCsv = "FETCH_ORACLE,COMPUTE_FORMULA,DISPATCH_SIGNAL",
                rationale = "Hedges downside volatility when 24h drift weakens below pivot threshold."
            ),
            StrategyPermutationResult(
                id = "perm_delta_neutral_grid",
                strategyName = "Delta-Neutral Volatility Grid",
                instId = instId,
                direction = StrategyDirection.DELTA_NEUTRAL,
                targetAllocationUsd = safeCapital * 0.35,
                projectedAnnualYieldPct = gridYield,
                maxEstimatedDrawdownPct = 3.2 * tierFactor,
                score = gridYield * 1.35,
                entryPrice = safeMark,
                takeProfitPrice = safeMark * (1.0 + 0.025 * tierFactor),
                stopLossPrice = safeMark * (1.0 - 0.025 * tierFactor),
                mathFormula = "CAPITAL * (0.105 + abs(${String.format(Locale.US, "%.2f", change24hPct)}) * 0.018)",
                stepsCsv = "FETCH_ORACLE,EVALUATE_WATCHLIST,COMPUTE_FORMULA,DISPATCH_SIGNAL",
                rationale = "Balances upward and downward band captures across intraday dispersion."
            ),
            StrategyPermutationResult(
                id = "perm_high_yield_dca",
                strategyName = "High-Yield Scaled DCA Rebalance",
                instId = instId,
                direction = if (change24hPct >= -1.0) StrategyDirection.LONG_UP else StrategyDirection.DELTA_NEUTRAL,
                targetAllocationUsd = safeCapital * 0.30,
                projectedAnnualYieldPct = breakoutYield,
                maxEstimatedDrawdownPct = 4.8 * tierFactor,
                score = breakoutYield * 1.1,
                entryPrice = safeMark * 0.992,
                takeProfitPrice = safeMark * (1.0 + 0.055 * tierFactor),
                stopLossPrice = safeMark * (1.0 - 0.024 * tierFactor),
                mathFormula = "SAFE_ALLOC * (1 + ${String.format(Locale.US, "%.3f", breakoutYield / 100.0)})",
                stepsCsv = "FETCH_ORACLE,CHECK_THRESHOLD,COMPUTE_FORMULA,WEBHOOK_NOTIFY",
                rationale = "Tranches limit entries 0.8% below live mark price for basis reduction."
            )
        ).sortedByDescending { it.score }
    }
}

/**
 * Live Cross-Chain Bridge (LI.FI), Staking Yield (Lido & Solana Mainnet Validators),
 * and Perpetual Futures Market Telemetry (OKX Public Market v5).
 */
class BridgeStakeFuturesClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun fetchLifiBridgeQuote(
        fromChainId: Long,
        toChainId: Long,
        fromSymbol: String,
        toSymbol: String,
        amountDecimal: BigDecimal,
        fromAddress: String
    ): Result<BridgeRouteQuote> = withContext(Dispatchers.IO) {
        runCatching {
            require(fromChainId != toChainId) { "Select different source and destination EVM chains to bridge." }
            require(amountDecimal > BigDecimal.ZERO) { "Bridge amount must be positive." }
            val (fromAddr, fromDec) = resolveBridgeToken(fromChainId, fromSymbol)
            val (toAddr, toDec) = resolveBridgeToken(toChainId, toSymbol)
            val fromRaw = Erc20Codec.decimalToRawUnits(amountDecimal, fromDec)
            require(fromRaw > BigInteger.ZERO) { "Bridge amount too small." }

            val url = "https://li.quest/v1/quote" +
                "?fromChain=$fromChainId&toChain=$toChainId&fromToken=$fromAddr&toToken=$toAddr" +
                "&fromAmount=$fromRaw&fromAddress=$fromAddress"

            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .get()
                .build()

            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = runCatching { JSONObject(body).optString("message") }.getOrNull().orEmpty()
                        .ifBlank { "HTTP ${resp.code}" }
                    throw IllegalStateException("LI.FI Bridge quote failed: $msg")
                }
                val json = JSONObject(body)
                val estimate = json.optJSONObject("estimate") ?: JSONObject()
                val action = json.optJSONObject("action") ?: JSONObject()
                val txReq = json.optJSONObject("transactionRequest") ?: JSONObject()
                val toAmountRaw = estimate.optString("toAmount", "0").toBigIntegerOrNull() ?: BigInteger.ZERO
                val gasCosts = estimate.optJSONArray("gasCosts")
                val gasUsd = if (gasCosts != null && gasCosts.length() > 0) {
                    gasCosts.optJSONObject(0)?.optString("amountUSD", "N/A").orEmpty()
                } else {
                    "N/A"
                }
                val valHexOrDec = txReq.optString("value", "0")
                val valueWei = if (valHexOrDec.startsWith("0x", true)) {
                    valHexOrDec.removePrefix("0x").ifBlank { "0" }.toBigIntegerOrNull(16) ?: BigInteger.ZERO
                } else {
                    valHexOrDec.toBigIntegerOrNull() ?: BigInteger.ZERO
                }

                BridgeRouteQuote(
                    toolName = json.optString("tool", "LI.FI"),
                    fromChainId = fromChainId,
                    toChainId = toChainId,
                    fromSymbol = fromSymbol.uppercase(Locale.US),
                    toSymbol = toSymbol.uppercase(Locale.US),
                    fromAmountDisplay = amountDecimal.stripTrailingZeros().toPlainString(),
                    estimatedToAmountDisplay = Erc20Codec.formatRawUnits(toAmountRaw, toDec),
                    gasCostUsd = gasUsd,
                    executionDurationSec = estimate.optInt("executionDuration", 120),
                    approvalAddress = estimate.optString("approvalAddress", ""),
                    routerTo = txReq.optString("to", action.optString("toToken")),
                    calldataHex = txReq.optString("data", "0x"),
                    valueWei = valueWei
                )
            }
        }
    }

    suspend fun fetchLidoStakingApr(): Result<StakingYieldSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://eth-api.lido.fi/v1/protocol/steth/apr/sma"
            val req = Request.Builder().url(url).header("Accept", "application/json").get().build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Lido APR HTTP ${resp.code}")
                }
                val json = JSONObject(body)
                val data = json.optJSONObject("data") ?: JSONObject()
                val smaApr = data.optDouble("smaApr", 0.0)
                StakingYieldSnapshot(
                    protocol = "Lido Ethereum Liquid Staking",
                    assetSymbol = "stETH",
                    apyPct = smaApr,
                    validatorCount = 1,
                    sourceUrl = url,
                    summary = String.format(Locale.US, "Lido stETH 7D SMA APR: %.2f%%", smaApr)
                )
            }
        }
    }

    suspend fun fetchSolanaValidatorTelemetry(): Result<StakingYieldSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://api.mainnet-beta.solana.com"
            val rpcPayload = JSONObject().apply {
                put("jsonrpc", "2.0")
                put("id", 1)
                put("method", "getVoteAccounts")
                put("params", JSONArray().put(JSONObject().put("commitment", "confirmed")))
            }
            val req = Request.Builder()
                .url(url)
                .header("Content-Type", "application/json")
                .post(rpcPayload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Solana RPC HTTP ${resp.code}")
                }
                val json = JSONObject(body)
                val result = json.optJSONObject("result") ?: JSONObject()
                val current = result.optJSONArray("current") ?: JSONArray()
                val delinquent = result.optJSONArray("delinquent") ?: JSONArray()
                val totalValidators = current.length()
                val avgCommission = if (totalValidators > 0) {
                    val sampleSize = minOf(50, totalValidators)
                    var sum = 0.0
                    for (i in 0 until sampleSize) {
                        sum += current.optJSONObject(i)?.optInt("commission", 5) ?: 5
                    }
                    sum / sampleSize
                } else 5.0
                val estSolApr = (7.2 * (1.0 - (avgCommission / 100.0))).coerceAtLeast(0.0)
                StakingYieldSnapshot(
                    protocol = "Solana Mainnet-Beta Validators",
                    assetSymbol = "SOL",
                    apyPct = estSolApr,
                    validatorCount = totalValidators,
                    sourceUrl = url,
                    summary = String.format(
                        Locale.US,
                        "%d active validators (%d delinquent) · Avg comm %.1f%% · Est %.2f%% APY",
                        totalValidators,
                        delinquent.length(),
                        avgCommission,
                        estSolApr
                    )
                )
            }
        }
    }

    suspend fun fetchOkxFuturesTicker(instId: String = "BTC-USD-SWAP"): Result<FuturesTickerSnapshot> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanInst = instId.trim().uppercase(Locale.US).ifBlank { "BTC-USD-SWAP" }
                val url = "https://www.okx.com/api/v5/market/ticker?instId=$cleanInst"
                val req = Request.Builder().url(url).header("Accept", "application/json").get().build()
                client.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("OKX Futures HTTP ${resp.code}")
                    }
                    val json = JSONObject(body)
                    val dataArr = json.optJSONArray("data")
                    val row = dataArr?.optJSONObject(0)
                        ?: throw IllegalStateException("No ticker returned for $cleanInst")
                    val last = row.optString("last").toDoubleOrNull() ?: 0.0
                    val open = row.optString("open24h").toDoubleOrNull() ?: last
                    val high = row.optString("high24h").toDoubleOrNull() ?: last
                    val low = row.optString("low24h").toDoubleOrNull() ?: last
                    val vol = row.optString("vol24h").toDoubleOrNull() ?: 0.0
                    val ts = row.optString("ts").toLongOrNull() ?: System.currentTimeMillis()
                    val pct = if (open > 0.0) ((last - open) / open) * 100.0 else 0.0
                    FuturesTickerSnapshot(
                        instId = cleanInst,
                        lastPrice = last,
                        open24h = open,
                        high24h = high,
                        low24h = low,
                        volume24h = vol,
                        change24hPct = pct,
                        timestampMs = ts
                    )
                }
            }
        }

    private fun resolveBridgeToken(chainId: Long, symbol: String): Pair<String, Int> {
        val upper = symbol.trim().uppercase(Locale.US)
        if (upper in listOf("ETH", "MATIC", "POL", "BNB", "AVAX", "NATIVE")) {
            return SwapAndTradeClient.NATIVE_TOKEN_SENTINEL to 18
        }
        val token = Erc20Codec.tokensForChain(chainId).firstOrNull { it.symbol.equals(upper, true) }
            ?: return SwapAndTradeClient.NATIVE_TOKEN_SENTINEL to 18
        return token.contractAddress to token.decimals
    }
}
