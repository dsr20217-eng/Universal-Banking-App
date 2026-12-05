package com.example.data.rpc

import com.example.core.EndpointConfiguration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class StripeLiveBalanceSnapshot(
    val availableAmounts: Map<String, Double>,
    val pendingAmounts: Map<String, Double>,
    val livemode: Boolean,
    val latencyMs: Long,
    val summary: String
)

data class StripePaymentIntentResult(
    val id: String,
    val status: String,
    val amountCents: Long,
    val currency: String,
    val livemode: Boolean,
    val clientSecretPrefix: String
)

data class StripePayoutResult(
    val id: String,
    val status: String,
    val amountCents: Long,
    val currency: String,
    val arrivalDateEpoch: Long,
    val livemode: Boolean
)

/**
 * Live Stripe REST API client (`https://api.stripe.com/v1`) wired to BuildConfig.STRIPE_SECRET_KEY.
 */
class StripeLiveClient {

    companion object {
        const val STRIPE_API_BASE = "https://api.stripe.com/v1"
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private fun requireSecretKey(): String {
        return EndpointConfiguration.currentSecrets().stripeSecretKey
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException(
                "STRIPE_SECRET_KEY is unset. Configure STRIPE_SECRET_KEY in the AI Studio Secrets panel."
            )
    }

    suspend fun fetchLiveBalance(): Result<StripeLiveBalanceSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val secretKey = requireSecretKey()
            val start = System.currentTimeMillis()
            val req = Request.Builder()
                .url("$STRIPE_API_BASE/balance")
                .header("Authorization", "Bearer $secretKey")
                .header("Accept", "application/json")
                .get()
                .build()

            client.newCall(req).execute().use { resp ->
                val latency = System.currentTimeMillis() - start
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errMsg = runCatching {
                        JSONObject(body).optJSONObject("error")?.optString("message")
                    }.getOrNull().orEmpty().ifBlank { "HTTP ${resp.code}" }
                    throw IllegalStateException("Stripe /balance failed: $errMsg")
                }
                val json = JSONObject(body)
                val avail = parseCurrencyBuckets(json.optJSONArray("available"))
                val pend = parseCurrencyBuckets(json.optJSONArray("pending"))
                val livemode = json.optBoolean("livemode", false)
                val summary = if (avail.isEmpty()) {
                    "Connected (${if (livemode) "Live" else "Restricted"} · ${latency}ms)"
                } else {
                    avail.entries.joinToString(", ") { (cur, amt) ->
                        String.format(java.util.Locale.US, "%.2f %s", amt, cur)
                    } + " · ${latency}ms"
                }
                StripeLiveBalanceSnapshot(
                    availableAmounts = avail,
                    pendingAmounts = pend,
                    livemode = livemode,
                    latencyMs = latency,
                    summary = summary
                )
            }
        }
    }

    suspend fun createPaymentIntent(
        amountCents: Long,
        currency: String = "usd",
        description: String = "CoreLens Live Deposit"
    ): Result<StripePaymentIntentResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(amountCents >= 50L) { "Stripe deposit minimum is $0.50 (50 cents)." }
            val secretKey = requireSecretKey()
            val cleanCurrency = currency.trim().lowercase().ifBlank { "usd" }
            val form = FormBody.Builder()
                .add("amount", amountCents.toString())
                .add("currency", cleanCurrency)
                .add("description", description.take(200))
                .add("automatic_payment_methods[enabled]", "true")
                .build()

            val req = Request.Builder()
                .url("$STRIPE_API_BASE/payment_intents")
                .header("Authorization", "Bearer $secretKey")
                .header("Accept", "application/json")
                .post(form)
                .build()

            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errMsg = runCatching {
                        JSONObject(body).optJSONObject("error")?.optString("message")
                    }.getOrNull().orEmpty().ifBlank { "HTTP ${resp.code}" }
                    throw IllegalStateException("Stripe PaymentIntent failed: $errMsg")
                }
                val json = JSONObject(body)
                StripePaymentIntentResult(
                    id = json.optString("id"),
                    status = json.optString("status", "requires_payment_method"),
                    amountCents = json.optLong("amount", amountCents),
                    currency = json.optString("currency", cleanCurrency).uppercase(),
                    livemode = json.optBoolean("livemode", false),
                    clientSecretPrefix = json.optString("client_secret").take(24)
                )
            }
        }
    }

    suspend fun createPayout(
        amountCents: Long,
        currency: String = "usd",
        description: String = "CoreLens Bank Payout"
    ): Result<StripePayoutResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(amountCents >= 100L) { "Stripe payout minimum is $1.00 (100 cents)." }
            val secretKey = requireSecretKey()
            val cleanCurrency = currency.trim().lowercase().ifBlank { "usd" }
            val form = FormBody.Builder()
                .add("amount", amountCents.toString())
                .add("currency", cleanCurrency)
                .add("description", description.take(200))
                .build()

            val req = Request.Builder()
                .url("$STRIPE_API_BASE/payouts")
                .header("Authorization", "Bearer $secretKey")
                .header("Accept", "application/json")
                .post(form)
                .build()

            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errMsg = runCatching {
                        JSONObject(body).optJSONObject("error")?.optString("message")
                    }.getOrNull().orEmpty().ifBlank { "HTTP ${resp.code}" }
                    throw IllegalStateException("Stripe Payout failed: $errMsg")
                }
                val json = JSONObject(body)
                StripePayoutResult(
                    id = json.optString("id"),
                    status = json.optString("status", "pending"),
                    amountCents = json.optLong("amount", amountCents),
                    currency = json.optString("currency", cleanCurrency).uppercase(),
                    arrivalDateEpoch = json.optLong("arrival_date", 0L),
                    livemode = json.optBoolean("livemode", false)
                )
            }
        }
    }

    private fun parseCurrencyBuckets(arr: JSONArray?): Map<String, Double> {
        if (arr == null) return emptyMap()
        val map = linkedMapOf<String, Double>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val cur = item.optString("currency", "USD").uppercase()
            val cents = item.optLong("amount", 0L)
            map[cur] = (map[cur] ?: 0.0) + (cents / 100.0)
        }
        return map
    }
}
