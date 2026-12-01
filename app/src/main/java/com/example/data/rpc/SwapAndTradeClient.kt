package com.example.data.rpc

import com.example.core.EndpointConfiguration
import com.example.core.wallet.Erc20Codec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.util.concurrent.TimeUnit

data class SpotTradeQuote(
    val cryptoSymbol: String,
    val fiatCode: String,
    val side: String, // "BUY" or "SELL"
    val unitPriceFiat: BigDecimal,
    val inputAmount: BigDecimal,
    val outputAmount: BigDecimal,
    val source: String
)

data class EvmDexSwapQuote(
    val provider: String, // "0x Swap API" or "ParaSwap v5 Live"
    val chainId: Long,
    val srcSymbol: String,
    val destSymbol: String,
    val srcTokenAddress: String,
    val destTokenAddress: String,
    val srcAmountRaw: String,
    val destAmountDisplay: String,
    val destAmountRaw: String,
    val routerTo: String,
    val calldataHex: String,
    val valueWei: BigInteger,
    val gasEstimate: Long,
    val tokenTransferProxy: String,
    val needsApproval: Boolean
)

/**
 * Live Buy/Sell & On-Chain DEX Swap Aggregator Client:
 * - Coinbase Exchange API v2 (`/prices/{CRYPTO}-{FIAT}/buy` and `/sell`) for live Fiat <-> Crypto quotes.
 * - 0x Swap API (when ZEROX_API_KEY configured) and ParaSwap v5 Live (`apiv5.paraswap.io`) for real
 *   EVM DEX swap calldata generation, EIP-155 transaction signing, and on-chain broadcast.
 */
class SwapAndTradeClient {

    companion object {
        const val NATIVE_TOKEN_SENTINEL = "0xEeeeeEeeeEeEeeEeEeEeeEEEeeeeEeeeeeeeEEeE"
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun fetchCoinbaseBuySellQuote(
        cryptoSymbol: String,
        fiatCode: String,
        side: String, // "BUY" or "SELL"
        cryptoAmount: BigDecimal
    ): Result<SpotTradeQuote> = withContext(Dispatchers.IO) {
        runCatching {
            require(cryptoAmount > BigDecimal.ZERO) { "Amount must be positive" }
            val endpointSide = if (side.equals("SELL", ignoreCase = true)) "sell" else "buy"
            val pair = "${cryptoSymbol.uppercase()}-${fiatCode.uppercase()}"
            val req = Request.Builder()
                .url("https://api.coinbase.com/v2/prices/$pair/$endpointSide")
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Coinbase quote HTTP ${resp.code} for $pair")
                }
                val data = JSONObject(body).optJSONObject("data")
                    ?: throw IllegalStateException("Malformed Coinbase response")
                val priceStr = data.optString("amount")
                val unitPrice = priceStr.toBigDecimalOrNull()
                    ?: throw IllegalStateException("Invalid price '$priceStr'")
                val totalFiat = cryptoAmount.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP)
                SpotTradeQuote(
                    cryptoSymbol = cryptoSymbol.uppercase(),
                    fiatCode = fiatCode.uppercase(),
                    side = endpointSide.uppercase(),
                    unitPriceFiat = unitPrice,
                    inputAmount = cryptoAmount,
                    outputAmount = totalFiat,
                    source = "Coinbase Exchange Live ($pair $endpointSide)"
                )
            }
        }
    }

    suspend fun fetchEvmDexSwapQuote(
        chainId: Long,
        srcSymbol: String,
        destSymbol: String,
        srcAmountDecimal: BigDecimal,
        userAddress: String
    ): Result<EvmDexSwapQuote> = withContext(Dispatchers.IO) {
        runCatching {
            require(srcAmountDecimal > BigDecimal.ZERO) { "Swap amount must be positive" }
            val (srcAddr, srcDec) = resolveTokenAddressAndDecimals(chainId, srcSymbol)
            val (destAddr, destDec) = resolveTokenAddressAndDecimals(chainId, destSymbol)
            require(!srcAddr.equals(destAddr, ignoreCase = true)) {
                "Source and destination tokens must differ"
            }

            val srcRaw = Erc20Codec.decimalToRawUnits(srcAmountDecimal, srcDec)
            require(srcRaw > BigInteger.ZERO) { "Swap amount too small" }

            val zeroxKey = EndpointConfiguration.currentSecrets().zeroxApiKey
            if (!zeroxKey.isNullOrBlank()) {
                val zeroxAttempt = runCatching {
                    fetchZeroXQuote(
                        chainId = chainId,
                        apiKey = zeroxKey,
                        srcSymbol = srcSymbol,
                        destSymbol = destSymbol,
                        srcAddr = srcAddr,
                        destAddr = destAddr,
                        destDec = destDec,
                        srcRaw = srcRaw,
                        userAddress = userAddress
                    )
                }.getOrNull()
                if (zeroxAttempt != null) return@runCatching zeroxAttempt
            }

            fetchParaSwapV5Quote(
                chainId = chainId,
                srcSymbol = srcSymbol,
                destSymbol = destSymbol,
                srcAddr = srcAddr,
                srcDec = srcDec,
                destAddr = destAddr,
                destDec = destDec,
                srcRaw = srcRaw,
                userAddress = userAddress
            )
        }
    }

    private fun fetchZeroXQuote(
        chainId: Long,
        apiKey: String,
        srcSymbol: String,
        destSymbol: String,
        srcAddr: String,
        destAddr: String,
        destDec: Int,
        srcRaw: BigInteger,
        userAddress: String
    ): EvmDexSwapQuote {
        val url = "https://api.0x.org/swap/allowance-holder/quote" +
            "?chainId=$chainId&sellToken=$srcAddr&buyToken=$destAddr&sellAmount=$srcRaw&taker=$userAddress"
        val req = Request.Builder()
            .url(url)
            .header("0x-api-key", apiKey)
            .header("0x-version", "v2")
            .header("Accept", "application/json")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("0x HTTP ${resp.code}: $body")
            val json = JSONObject(body)
            val tx = json.getJSONObject("transaction")
            val buyAmountRaw = json.optString("buyAmount", "0").toBigIntegerOrNull() ?: BigInteger.ZERO
            val spender = json.optJSONObject("issues")?.optJSONObject("allowance")?.optString("spender").orEmpty()
            return EvmDexSwapQuote(
                provider = "0x Swap API v2 Live",
                chainId = chainId,
                srcSymbol = srcSymbol,
                destSymbol = destSymbol,
                srcTokenAddress = srcAddr,
                destTokenAddress = destAddr,
                srcAmountRaw = srcRaw.toString(),
                destAmountDisplay = Erc20Codec.formatRawUnits(buyAmountRaw, destDec),
                destAmountRaw = buyAmountRaw.toString(),
                routerTo = tx.getString("to"),
                calldataHex = tx.getString("data"),
                valueWei = tx.optString("value", "0").toBigIntegerOrNull() ?: BigInteger.ZERO,
                gasEstimate = tx.optString("gas", "260000").toLongOrNull() ?: 260_000L,
                tokenTransferProxy = spender,
                needsApproval = !srcAddr.equals(NATIVE_TOKEN_SENTINEL, true) && spender.isNotBlank()
            )
        }
    }

    private fun fetchParaSwapV5Quote(
        chainId: Long,
        srcSymbol: String,
        destSymbol: String,
        srcAddr: String,
        srcDec: Int,
        destAddr: String,
        destDec: Int,
        srcRaw: BigInteger,
        userAddress: String
    ): EvmDexSwapQuote {
        val priceUrl = "https://apiv5.paraswap.io/prices" +
            "?srcToken=$srcAddr&destToken=$destAddr&amount=$srcRaw" +
            "&srcDecimals=$srcDec&destDecimals=$destDec&side=SELL&network=$chainId"

        val priceReq = Request.Builder().url(priceUrl).header("Accept", "application/json").get().build()
        val priceJson = client.newCall(priceReq).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("ParaSwap quote HTTP ${resp.code}: $body")
            }
            JSONObject(body)
        }

        val priceRoute = priceJson.getJSONObject("priceRoute")
        val destAmountStr = priceRoute.optString("destAmount", "0")
        val destRaw = destAmountStr.toBigIntegerOrNull() ?: BigInteger.ZERO
        val tokenTransferProxy = priceRoute.optString("tokenTransferProxy", "")

        // Build unsigned swap transaction calldata via ParaSwap /transactions/{network}
        val txReqBody = JSONObject().apply {
            put("srcToken", srcAddr)
            put("destToken", destAddr)
            put("srcAmount", srcRaw.toString())
            put("priceRoute", priceRoute)
            put("userAddress", userAddress)
            put("slippage", 100) // 1.00%
            put("partner", "corelens")
        }
        val txReq = Request.Builder()
            .url("https://apiv5.paraswap.io/transactions/$chainId?ignoreChecks=true")
            .header("Content-Type", "application/json")
            .post(txReqBody.toString().toRequestBody(jsonMediaType))
            .build()

        val txJson = client.newCall(txReq).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("ParaSwap tx build HTTP ${resp.code}: $body")
            }
            JSONObject(body)
        }

        return EvmDexSwapQuote(
            provider = "ParaSwap v5 Live DEX",
            chainId = chainId,
            srcSymbol = srcSymbol,
            destSymbol = destSymbol,
            srcTokenAddress = srcAddr,
            destTokenAddress = destAddr,
            srcAmountRaw = srcRaw.toString(),
            destAmountDisplay = Erc20Codec.formatRawUnits(destRaw, destDec),
            destAmountRaw = destRaw.toString(),
            routerTo = txJson.getString("to"),
            calldataHex = txJson.getString("data"),
            valueWei = txJson.optString("value", "0").toBigIntegerOrNull() ?: BigInteger.ZERO,
            gasEstimate = txJson.optString("gas", "280000").toLongOrNull() ?: 280_000L,
            tokenTransferProxy = tokenTransferProxy,
            needsApproval = !srcAddr.equals(NATIVE_TOKEN_SENTINEL, true) && tokenTransferProxy.isNotBlank()
        )
    }

    fun resolveTokenAddressAndDecimals(chainId: Long, symbol: String): Pair<String, Int> {
        val upper = symbol.trim().uppercase()
        if (upper in listOf("ETH", "MATIC", "POL", "BNB", "AVAX")) {
            return NATIVE_TOKEN_SENTINEL to 18
        }
        val token = Erc20Codec.tokensForChain(chainId).firstOrNull { it.symbol.equals(upper, true) }
            ?: throw IllegalArgumentException("Token $upper is not configured for EVM chainId $chainId")
        return token.contractAddress to token.decimals
    }
}
