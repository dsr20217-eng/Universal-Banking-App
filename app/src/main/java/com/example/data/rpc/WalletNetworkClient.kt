package com.example.data.rpc

import com.example.core.EndpointConfiguration
import com.example.core.wallet.BitcoinUtxo
import com.example.core.wallet.Erc20BalanceSnapshot
import com.example.core.wallet.Erc20Codec
import com.example.core.wallet.WalletNetwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger
import java.util.concurrent.TimeUnit

data class BitcoinAddressSyncResult(
    val confirmedSats: Long,
    val unconfirmedSats: Long,
    val utxos: List<BitcoinUtxo>,
    val fastFeeSatPerVb: Long,
    val mediumFeeSatPerVb: Long,
    val sourceLabel: String
)

data class EvmAccountSyncResult(
    val balanceWei: BigInteger,
    val nonce: Long,
    val gasPriceWei: BigInteger,
    val rpcUrl: String,
    val tokenBalances: List<Erc20BalanceSnapshot> = emptyList()
)

/**
 * Live multi-chain balance/UTXO/ERC-20/nonce sync and raw transaction broadcaster across
 * Bitcoin, Testnet4, Litecoin, Dogecoin, Ethereum, Polygon, Arbitrum, Base, BSC, Avalanche & Sepolia.
 */
class WalletNetworkClient(
    private val bitcoinRpcClient: BitcoinRpcClient = BitcoinRpcClient()
) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    private val textPlain = "text/plain; charset=utf-8".toMediaType()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun esploraBaseFor(network: WalletNetwork): String = when (network) {
        WalletNetwork.BTC_MAINNET -> "https://mempool.space/api"
        WalletNetwork.BTC_TESTNET4 -> "https://mempool.space/testnet4/api"
        WalletNetwork.LTC_MAINNET -> "https://litecoinspace.org/api"
        else -> "https://mempool.space/api"
    }

    fun defaultEvmRpcUrl(network: WalletNetwork): String = when (network) {
        WalletNetwork.ETH_MAINNET -> "https://ethereum-rpc.publicnode.com"
        WalletNetwork.POLYGON_MAINNET -> "https://polygon-bor-rpc.publicnode.com"
        WalletNetwork.ARBITRUM_MAINNET -> "https://arbitrum-one-rpc.publicnode.com"
        WalletNetwork.BASE_MAINNET -> "https://base-rpc.publicnode.com"
        WalletNetwork.BSC_MAINNET -> "https://bsc-rpc.publicnode.com"
        WalletNetwork.AVAX_MAINNET -> "https://avalanche-c-chain-rpc.publicnode.com"
        WalletNetwork.ETH_SEPOLIA -> "https://ethereum-sepolia-rpc.publicnode.com"
        else -> "https://ethereum-rpc.publicnode.com"
    }

    suspend fun syncBitcoinAddress(
        address: String,
        network: WalletNetwork,
        rpcConfig: RpcConnectionConfig? = null
    ): Result<BitcoinAddressSyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            if (network == WalletNetwork.DOGE_MAINNET) {
                return@runCatching syncDogecoinBlockCypher(address)
            }

            // Try local Bitcoin Core RPC first if configured and on Bitcoin network
            if ((network == WalletNetwork.BTC_MAINNET || network == WalletNetwork.BTC_TESTNET4) &&
                rpcConfig != null &&
                rpcConfig.hostUrl.isNotBlank() &&
                !rpcConfig.hostUrl.contains("publicnode", ignoreCase = true)
            ) {
                val rpcResult = bitcoinRpcClient.executeFullRpcResult(
                    config = rpcConfig,
                    method = "scantxoutset",
                    params = JSONArray().put("start").put(JSONArray().put("addr($address)"))
                )
                if (rpcResult.isSuccess) {
                    val obj = rpcResult.getOrNull() as? JSONObject
                    if (obj != null && obj.optBoolean("success", false)) {
                        val unspents = obj.optJSONArray("unspents") ?: JSONArray()
                        val utxos = buildList {
                            for (i in 0 until unspents.length()) {
                                val u = unspents.optJSONObject(i) ?: continue
                                val btcAmount = u.optDouble("amount", 0.0)
                                val sats = Math.round(btcAmount * 100_000_000.0)
                                add(
                                    BitcoinUtxo(
                                        txid = u.optString("txid"),
                                        vout = u.optInt("vout", 0),
                                        valueSats = sats,
                                        scriptPubKeyHex = u.optString("scriptPubKey", ""),
                                        confirmations = 1
                                    )
                                )
                            }
                        }
                        if (utxos.isNotEmpty()) {
                            return@runCatching BitcoinAddressSyncResult(
                                confirmedSats = utxos.sumOf { it.valueSats },
                                unconfirmedSats = 0L,
                                utxos = utxos,
                                fastFeeSatPerVb = 5L,
                                mediumFeeSatPerVb = 3L,
                                sourceLabel = "Bitcoin Core Node RPC"
                            )
                        }
                    }
                }
            }

            val base = esploraBaseFor(network)
            val addrJson = JSONObject(httpGet("$base/address/$address"))
            val chainStats = addrJson.optJSONObject("chain_stats") ?: JSONObject()
            val mempoolStats = addrJson.optJSONObject("mempool_stats") ?: JSONObject()
            val confirmed = chainStats.optLong("funded_txo_sum", 0L) - chainStats.optLong("spent_txo_sum", 0L)
            val unconfirmed = mempoolStats.optLong("funded_txo_sum", 0L) - mempoolStats.optLong("spent_txo_sum", 0L)

            val utxoArr = JSONArray(httpGet("$base/address/$address/utxo"))
            val utxos = buildList {
                for (i in 0 until utxoArr.length()) {
                    val u = utxoArr.optJSONObject(i) ?: continue
                    val status = u.optJSONObject("status")
                    val conf = if (status?.optBoolean("confirmed", false) == true) 1 else 0
                    add(
                        BitcoinUtxo(
                            txid = u.optString("txid"),
                            vout = u.optInt("vout", 0),
                            valueSats = u.optLong("value", 0L),
                            confirmations = conf
                        )
                    )
                }
            }

            val (fastFee, medFee) = runCatching {
                val fees = JSONObject(httpGet("$base/v1/fees/recommended"))
                fees.optLong("fastestFee", 5L).coerceAtLeast(1L) to
                    fees.optLong("halfHourFee", 3L).coerceAtLeast(1L)
            }.getOrDefault(5L to 2L)

            val label = when (network) {
                WalletNetwork.LTC_MAINNET -> "Litecoin.space Mainnet"
                WalletNetwork.BTC_TESTNET4 -> "Mempool.space Testnet4"
                else -> "Mempool.space Mainnet"
            }

            BitcoinAddressSyncResult(
                confirmedSats = confirmed,
                unconfirmedSats = unconfirmed,
                utxos = utxos,
                fastFeeSatPerVb = fastFee,
                mediumFeeSatPerVb = medFee,
                sourceLabel = label
            )
        }
    }

    private fun syncDogecoinBlockCypher(address: String): BitcoinAddressSyncResult {
        val json = JSONObject(httpGet("https://api.blockcypher.com/v1/doge/main/addrs/$address?unspentOnly=true"))
        val confirmed = json.optLong("balance", 0L)
        val unconfirmed = json.optLong("unconfirmed_balance", 0L)
        val txRefs = json.optJSONArray("txrefs") ?: JSONArray()
        val utxos = buildList {
            for (i in 0 until txRefs.length()) {
                val u = txRefs.optJSONObject(i) ?: continue
                if (u.optBoolean("spent", false)) continue
                add(
                    BitcoinUtxo(
                        txid = u.optString("tx_hash"),
                        vout = u.optInt("tx_output_n", 0),
                        valueSats = u.optLong("value", 0L),
                        confirmations = u.optInt("confirmations", 0)
                    )
                )
            }
        }
        return BitcoinAddressSyncResult(
            confirmedSats = confirmed,
            unconfirmedSats = unconfirmed,
            utxos = utxos,
            fastFeeSatPerVb = 100L,
            mediumFeeSatPerVb = 50L,
            sourceLabel = "BlockCypher Dogecoin Mainnet"
        )
    }

    suspend fun broadcastBitcoinRawTx(
        rawHex: String,
        network: WalletNetwork,
        rpcConfig: RpcConnectionConfig? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (network == WalletNetwork.DOGE_MAINNET) {
                val body = JSONObject().put("tx", rawHex.trim()).toString().toRequestBody(jsonMediaType)
                val req = Request.Builder()
                    .url("https://api.blockcypher.com/v1/doge/main/txs/push")
                    .post(body)
                    .build()
                client.newCall(req).execute().use { resp ->
                    val respText = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) throw IllegalStateException("DOGE push HTTP ${resp.code}: $respText")
                    return@runCatching JSONObject(respText).optJSONObject("tx")?.optString("hash")
                        ?.takeIf { it.isNotBlank() } ?: "pushed"
                }
            }

            if ((network == WalletNetwork.BTC_MAINNET || network == WalletNetwork.BTC_TESTNET4) &&
                rpcConfig != null &&
                rpcConfig.hostUrl.isNotBlank()
            ) {
                val res = bitcoinRpcClient.executeFullRpcResult(
                    config = rpcConfig,
                    method = "sendrawtransaction",
                    params = JSONArray().put(rawHex.trim())
                )
                if (res.isSuccess) {
                    val txid = res.getOrNull()?.toString()
                    if (!txid.isNullOrBlank()) return@runCatching txid
                }
            }

            val base = esploraBaseFor(network)
            val req = Request.Builder()
                .url("$base/tx")
                .post(rawHex.trim().toRequestBody(textPlain))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty().trim()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Broadcast rejected (HTTP ${resp.code}): $body")
                }
                body
            }
        }
    }

    suspend fun syncEvmAccount(
        address: String,
        network: WalletNetwork,
        customRpcUrl: String? = null
    ): Result<EvmAccountSyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            val rpcUrl = customRpcUrl?.takeIf { it.isNotBlank() } ?: defaultEvmRpcUrl(network)
            val balHex = callEvmRpc(rpcUrl, "eth_getBalance", JSONArray().put(address).put("latest"))
                .optString("result", "0x0")
            val nonceHex = callEvmRpc(rpcUrl, "eth_getTransactionCount", JSONArray().put(address).put("pending"))
                .optString("result", "0x0")
            val gasHex = callEvmRpc(rpcUrl, "eth_gasPrice", JSONArray())
                .optString("result", "0x3b9aca00")

            val tokens = Erc20Codec.tokensForChain(network.evmChainId).mapNotNull { spec ->
                runCatching {
                    val callObj = JSONObject()
                        .put("to", spec.contractAddress)
                        .put("data", Erc20Codec.encodeBalanceOf(address))
                    val resHex = callEvmRpc(rpcUrl, "eth_call", JSONArray().put(callObj).put("latest"))
                        .optString("result", "0x0")
                    val rawUnits = parseHexBigInt(resHex)
                    Erc20BalanceSnapshot(
                        token = spec,
                        rawUnits = rawUnits,
                        formattedBalance = Erc20Codec.formatRawUnits(rawUnits, spec.decimals)
                    )
                }.getOrNull()
            }

            EvmAccountSyncResult(
                balanceWei = parseHexBigInt(balHex),
                nonce = parseHexBigInt(nonceHex).toLong(),
                gasPriceWei = parseHexBigInt(gasHex).max(BigInteger.valueOf(1_000_000_000L)),
                rpcUrl = rpcUrl,
                tokenBalances = tokens
            )
        }
    }

    suspend fun broadcastEvmRawTx(
        rawSignedHex: String,
        network: WalletNetwork,
        customRpcUrl: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val rpcUrl = customRpcUrl?.takeIf { it.isNotBlank() } ?: defaultEvmRpcUrl(network)
            val formatted = if (rawSignedHex.startsWith("0x")) rawSignedHex else "0x$rawSignedHex"
            val resp = callEvmRpc(rpcUrl, "eth_sendRawTransaction", JSONArray().put(formatted))
            resp.optString("result").takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("EVM RPC did not return tx hash")
        }
    }

    private fun callEvmRpc(rpcUrl: String, method: String, params: JSONArray): JSONObject {
        val payload = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", method)
            put("params", params)
        }
        val reqBuilder = Request.Builder()
            .url(rpcUrl)
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))

        EndpointConfiguration.resolveEndpointHeaders(
            endpointUrl = rpcUrl,
            isRpcEndpoint = true,
            includeMagicHeadersIfConfigured = true
        ).forEach { (k, v) -> reqBuilder.header(k, v) }

        client.newCall(reqBuilder.build()).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("EVM RPC HTTP ${resp.code}: $body")
            }
            val json = JSONObject(body)
            val err = json.optJSONObject("error")
            if (err != null) {
                throw IllegalStateException("EVM RPC (${err.optInt("code")}): ${err.optString("message")}")
            }
            return json
        }
    }

    private fun httpGet(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code} fetching $url: $body")
            }
            return body
        }
    }

    private fun parseHexBigInt(hex: String): BigInteger {
        val clean = hex.trim().removePrefix("0x").removePrefix("0X")
        return if (clean.isEmpty()) BigInteger.ZERO else BigInteger(clean, 16)
    }
}
