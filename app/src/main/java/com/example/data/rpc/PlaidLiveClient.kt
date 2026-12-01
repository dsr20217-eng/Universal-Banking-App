package com.example.data.rpc

import com.example.core.EndpointConfiguration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.concurrent.TimeUnit

enum class PlaidApiEnvironment(val label: String, val baseUrl: String) {
    PRODUCTION("Plaid Production", "https://production.plaid.com")
}

data class PlaidLiveStatus(
    val connected: Boolean,
    val environmentLabel: String,
    val institutionsSample: List<String>,
    val latencyMs: Long,
    val message: String
)

data class PlaidLinkTokenResult(
    val linkToken: String,
    val expiration: String,
    val requestId: String,
    val hostedLinkUrl: String? = null
)

data class PlaidAccountSnapshot(
    val accountId: String,
    val name: String,
    val mask: String,
    val type: String,
    val subtype: String,
    val availableUsd: Double,
    val currentUsd: Double,
    val isoCurrencyCode: String,
    val routingNumber: String = "",
    val accountNumberMask: String = ""
)

data class PlaidLinkedWalletItem(
    val itemId: String,
    val accessToken: String,
    val institutionId: String,
    val institutionName: String,
    val accounts: List<PlaidAccountSnapshot>,
    val totalCurrentUsd: Double,
    val latencyMs: Long,
    val environment: PlaidApiEnvironment = PlaidApiEnvironment.PRODUCTION
)

data class PlaidTransferResult(
    val transferId: String,
    val authorizationId: String,
    val status: String,
    val decision: String,
    val amountUsd: String,
    val direction: String
)

/**
 * Live Plaid Production Banking API client (`https://production.plaid.com`) using
 * Secrets-injected PLAID_CLIENT_ID, PLAID_SECRET, and optional PLAID_ACCESS_TOKEN.
 */
class PlaidLiveClient {

    companion object {
        const val PLAID_PRODUCTION_BASE = "https://production.plaid.com"
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun requireCredentials(): Pair<String, String> {
        val secrets = EndpointConfiguration.currentSecrets()
        val clientId = secrets.plaidClientId
        val secret = secrets.plaidSecret
        if (clientId.isNullOrBlank() || secret.isNullOrBlank()) {
            throw IllegalStateException(
                "Plaid credentials are unset. Configure PLAID_CLIENT_ID and PLAID_SECRET in the AI Studio Secrets panel."
            )
        }
        return clientId to secret
    }

    private fun postPlaid(
        path: String,
        bodyJson: JSONObject,
        environment: PlaidApiEnvironment = PlaidApiEnvironment.PRODUCTION
    ): Pair<JSONObject, Long> {
        val start = System.currentTimeMillis()
        val request = Request.Builder()
            .url("${environment.baseUrl}$path")
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val latency = System.currentTimeMillis() - start
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val errObj = runCatching { JSONObject(body) }.getOrNull()
                val errCode = errObj?.optString("error_code").orEmpty()
                val errMsg = errObj?.optString("error_message").orEmpty()
                    .ifBlank { "HTTP ${response.code}" }
                throw IllegalStateException("${environment.label} $path [$errCode]: $errMsg")
            }
            return JSONObject(body) to latency
        }
    }

    suspend fun probeLiveDirectory(
        environment: PlaidApiEnvironment = PlaidApiEnvironment.PRODUCTION
    ): Result<PlaidLiveStatus> = withContext(Dispatchers.IO) {
        runCatching {
            val (clientId, secret) = requireCredentials()
            val payload = JSONObject().apply {
                put("client_id", clientId)
                put("secret", secret)
                put("count", 8)
                put("offset", 0)
                put("country_codes", JSONArray().put("US").put("GB").put("CA"))
            }
            val (json, latency) = postPlaid("/institutions/get", payload, environment)
            val arr = json.optJSONArray("institutions") ?: JSONArray()
            val names = buildList {
                for (i in 0 until arr.length()) {
                    val n = arr.optJSONObject(i)?.optString("name").orEmpty()
                    if (n.isNotBlank()) add(n)
                }
            }
            val total = json.optInt("total", names.size)
            PlaidLiveStatus(
                connected = true,
                environmentLabel = environment.label,
                institutionsSample = names,
                latencyMs = latency,
                message = "Connected to ${environment.label} ($total institutions · ${latency}ms)"
            )
        }
    }

    suspend fun createLinkToken(
        clientUserId: String = "corelens_user_1",
        products: List<String> = listOf("auth", "transactions"),
        environment: PlaidApiEnvironment = PlaidApiEnvironment.PRODUCTION
    ): Result<PlaidLinkTokenResult> = withContext(Dispatchers.IO) {
        runCatching {
            val (clientId, secret) = requireCredentials()
            val payload = JSONObject().apply {
                put("client_id", clientId)
                put("secret", secret)
                put("client_name", "CoreLens")
                put("user", JSONObject().put("client_user_id", clientUserId))
                put("products", JSONArray(products))
                put("country_codes", JSONArray().put("US").put("GB").put("CA"))
                put("language", "en")
            }
            val (json, _) = postPlaid("/link/token/create", payload, environment)
            val linkToken = json.optString("link_token")
            require(linkToken.isNotBlank()) { "${environment.label} did not return a link_token" }
            PlaidLinkTokenResult(
                linkToken = linkToken,
                expiration = json.optString("expiration"),
                requestId = json.optString("request_id"),
                hostedLinkUrl = json.optString("hosted_link_url").ifBlank { null }
            )
        }
    }

    suspend fun exchangePublicTokenAndFetchAccounts(
        publicToken: String,
        environment: PlaidApiEnvironment = PlaidApiEnvironment.PRODUCTION
    ): Result<PlaidLinkedWalletItem> = withContext(Dispatchers.IO) {
        runCatching {
            val (clientId, secret) = requireCredentials()
            val start = System.currentTimeMillis()
            val exchangeReq = JSONObject().apply {
                put("client_id", clientId)
                put("secret", secret)
                put("public_token", publicToken.trim())
            }
            val (exchangeResp, _) = postPlaid("/item/public_token/exchange", exchangeReq, environment)
            val accessToken = exchangeResp.optString("access_token")
            require(accessToken.isNotBlank()) { "${environment.label} did not return an access_token" }
            fetchItemAndBalancesSync(clientId, secret, accessToken, start, environment)
        }
    }

    suspend fun connectWithAccessToken(
        accessTokenOverride: String? = null,
        environment: PlaidApiEnvironment = PlaidApiEnvironment.PRODUCTION
    ): Result<PlaidLinkedWalletItem> = withContext(Dispatchers.IO) {
        runCatching {
            val (clientId, secret) = requireCredentials()
            val token = accessTokenOverride?.trim()?.takeIf { it.isNotBlank() }
                ?: EndpointConfiguration.currentSecrets().plaidAccessToken
                ?: throw IllegalStateException(
                    "Provide a Plaid public_token / access_token or set PLAID_ACCESS_TOKEN in AI Studio Secrets."
                )
            fetchItemAndBalancesSync(clientId, secret, token, System.currentTimeMillis(), environment)
        }
    }

    suspend fun refreshLinkedAccountBalances(
        accessToken: String,
        environment: PlaidApiEnvironment = PlaidApiEnvironment.PRODUCTION
    ): Result<List<PlaidAccountSnapshot>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val (clientId, secret) = requireCredentials()
                fetchBalancesAndAuthSync(clientId, secret, accessToken, environment)
            }
        }

    suspend fun initiateBankTransfer(
        accessToken: String,
        accountId: String,
        type: String,
        amountUsd: BigDecimal,
        description: String,
        legalName: String = "CoreLens Account Holder",
        environment: PlaidApiEnvironment = PlaidApiEnvironment.PRODUCTION
    ): Result<PlaidTransferResult> = withContext(Dispatchers.IO) {
        runCatching {
            val (clientId, secret) = requireCredentials()
            val formattedAmt = amountUsd.setScale(2, RoundingMode.HALF_UP).toPlainString()

            val authReq = JSONObject().apply {
                put("client_id", clientId)
                put("secret", secret)
                put("access_token", accessToken)
                put("account_id", accountId)
                put("type", type)
                put("network", "ach")
                put("amount", formattedAmt)
                put("ach_class", "ppd")
                put("user", JSONObject().put("legal_name", legalName))
            }
            val (authResp, _) = postPlaid("/transfer/authorization/create", authReq, environment)
            val authObj = authResp.optJSONObject("authorization")
                ?: throw IllegalStateException("Missing transfer authorization object")
            val authId = authObj.optString("id")
            val decision = authObj.optString("decision", "declined")
            if (!decision.equals("approved", ignoreCase = true)) {
                val rationale = authObj.optJSONObject("decision_rationale")?.optString("description")
                    ?: "Authorization declined"
                throw IllegalStateException("Plaid Transfer authorization $decision: $rationale")
            }

            val transferReq = JSONObject().apply {
                put("client_id", clientId)
                put("secret", secret)
                put("access_token", accessToken)
                put("account_id", accountId)
                put("authorization_id", authId)
                put("description", description.take(15))
            }
            val (txResp, _) = postPlaid("/transfer/create", transferReq, environment)
            val txObj = txResp.optJSONObject("transfer") ?: JSONObject()
            PlaidTransferResult(
                transferId = txObj.optString("id"),
                authorizationId = authId,
                status = txObj.optString("status", "pending"),
                decision = decision,
                amountUsd = txObj.optString("amount", formattedAmt),
                direction = type
            )
        }
    }

    private fun fetchItemAndBalancesSync(
        clientId: String,
        secret: String,
        accessToken: String,
        startMillis: Long,
        environment: PlaidApiEnvironment
    ): PlaidLinkedWalletItem {
        val itemReq = JSONObject().apply {
            put("client_id", clientId)
            put("secret", secret)
            put("access_token", accessToken)
        }
        val (itemResp, _) = postPlaid("/item/get", itemReq, environment)
        val itemObj = itemResp.optJSONObject("item") ?: JSONObject()
        val itemId = itemObj.optString("item_id", "item_live")
        val instId = itemObj.optString("institution_id", "")
        val instName = itemObj.optString("institution_name", "").ifBlank {
            if (instId.isNotBlank()) "Institution $instId" else "Plaid Linked Bank"
        }
        val accounts = fetchBalancesAndAuthSync(clientId, secret, accessToken, environment)
        return PlaidLinkedWalletItem(
            itemId = itemId,
            accessToken = accessToken,
            institutionId = instId,
            institutionName = instName,
            accounts = accounts,
            totalCurrentUsd = accounts.sumOf { it.currentUsd },
            latencyMs = System.currentTimeMillis() - startMillis,
            environment = environment
        )
    }

    private fun fetchBalancesAndAuthSync(
        clientId: String,
        secret: String,
        accessToken: String,
        environment: PlaidApiEnvironment
    ): List<PlaidAccountSnapshot> {
        val reqJson = JSONObject().apply {
            put("client_id", clientId)
            put("secret", secret)
            put("access_token", accessToken)
        }
        val (balResp, _) = postPlaid("/accounts/balance/get", reqJson, environment)
        val routingByAccount = mutableMapOf<String, Pair<String, String>>()
        runCatching {
            val (authResp, _) = postPlaid("/auth/get", reqJson, environment)
            val achArr = authResp.optJSONObject("numbers")?.optJSONArray("ach") ?: JSONArray()
            for (i in 0 until achArr.length()) {
                val ach = achArr.optJSONObject(i) ?: continue
                val accId = ach.optString("account_id")
                val routing = ach.optString("routing")
                val acct = ach.optString("account")
                val mask = if (acct.length > 4) "••${acct.takeLast(4)}" else acct
                if (accId.isNotBlank()) routingByAccount[accId] = routing to mask
            }
        }

        val accountsJson = balResp.optJSONArray("accounts") ?: JSONArray()
        return buildList {
            for (i in 0 until accountsJson.length()) {
                val obj = accountsJson.optJSONObject(i) ?: continue
                val accountId = obj.optString("account_id")
                val balances = obj.optJSONObject("balances") ?: JSONObject()
                val current = balances.optDouble("current", 0.0)
                val available = if (!balances.isNull("available")) {
                    balances.optDouble("available", current)
                } else {
                    current
                }
                val routingPair = routingByAccount[accountId]
                add(
                    PlaidAccountSnapshot(
                        accountId = accountId,
                        name = obj.optString("name", "Live Bank Account"),
                        mask = obj.optString("mask", "0000"),
                        type = obj.optString("type", "depository"),
                        subtype = obj.optString("subtype", "checking"),
                        availableUsd = available,
                        currentUsd = current,
                        isoCurrencyCode = balances.optString("iso_currency_code", "USD"),
                        routingNumber = routingPair?.first.orEmpty(),
                        accountNumberMask = routingPair?.second.orEmpty()
                    )
                )
            }
        }
    }
}
