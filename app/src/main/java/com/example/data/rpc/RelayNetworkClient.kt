package com.example.data.rpc

import com.example.core.EndpointConfiguration
import com.example.core.RpcCredentialMode
import com.example.data.local.RelayEndpointEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class EndpointProbeResult(
    val success: Boolean,
    val statusLabel: String,
    val latencyMs: Long,
    val responseSnippet: String
)

data class WebhookDispatchResult(
    val success: Boolean,
    val httpStatusCode: Int?,
    val latencyMs: Long,
    val responseBody: String
)

class RelayNetworkClient {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun probeEndpoint(
        endpoint: RelayEndpointEntity,
        jumperServerUrlOverride: String = "",
        modifiedAddressOverride: String = ""
    ): EndpointProbeResult = withContext(Dispatchers.IO) {
        val timeout = endpoint.routingTimeoutMs.coerceIn(1000, 60000).toLong()
        val client = OkHttpClient.Builder()
            .connectTimeout(timeout, TimeUnit.MILLISECONDS)
            .readTimeout(timeout, TimeUnit.MILLISECONDS)
            .writeTimeout(timeout, TimeUnit.MILLISECONDS)
            .build()

        val maxAttempts = endpoint.retryCount.coerceIn(1, 3)
        var lastErr = "Connection failed"
        var lastLatency = 0L

        repeat(maxAttempts) {
            val start = System.currentTimeMillis()
            try {
                val url = EndpointConfiguration.interpolateTemplate(
                    rawValue = endpoint.endpointUrl.trim(),
                    requireSecrets = true
                )
                if (!url.startsWith("http://") && !url.startsWith("https://")) {
                    throw IllegalArgumentException("Endpoint URL must start with http:// or https://")
                }

                val isRestGet = endpoint.protocolType == "REST_GET" || endpoint.probeMethod.startsWith("GET ")
                val isRestPost = endpoint.protocolType == "REST_POST" || endpoint.probeMethod.startsWith("POST ")
                val primaryTargetUrl = when {
                    isRestGet && endpoint.probeMethod.startsWith("GET ") ->
                        EndpointConfiguration.joinUrlAndPath(url, endpoint.probeMethod)
                    isRestPost && endpoint.probeMethod.startsWith("POST ") && !url.endsWith(endpoint.probeMethod.removePrefix("POST ").trim()) ->
                        EndpointConfiguration.joinUrlAndPath(url, endpoint.probeMethod)
                    else -> url
                }
                val candidateUrls = EndpointConfiguration.resolveOverrideAndJumperCandidates(
                    primaryUrl = primaryTargetUrl,
                    overrideEnabled = true,
                    overrideTargetUrl = "",
                    modifiedAddress = modifiedAddressOverride,
                    jumperServerUrl = jumperServerUrlOverride,
                    jumperOverrideEnabled = jumperServerUrlOverride.isNotBlank(),
                    autoFallbackHostBridge = true
                )

                for (targetUrl in candidateUrls) {
                    val builder = Request.Builder().url(targetUrl)
                    val isLoopback8332 = EndpointConfiguration.isLoopback8332Url(primaryTargetUrl) ||
                        EndpointConfiguration.isLoopback8332Url(targetUrl)
                    val resolvedHeaders = EndpointConfiguration.resolveEndpointHeaders(
                        endpointUrl = targetUrl,
                        explicitAuthHeaderName = endpoint.authHeaderName,
                        explicitAuthHeaderValue = endpoint.authHeaderValue,
                        customHeadersText = endpoint.customHeadersText,
                        isRpcEndpoint = endpoint.protocolType == "JSON_RPC",
                        includeMagicHeadersIfConfigured = true,
                        forceLoopback8332OverrideHeaders = isLoopback8332,
                        modifiedAddress = modifiedAddressOverride,
                        jumperServerUrl = jumperServerUrlOverride,
                        originalTargetUrl = primaryTargetUrl
                    )
                    resolvedHeaders.forEach { (key, value) -> builder.header(key, value) }

                    val isLocalLoopback = targetUrl.contains("127.0.0.1") ||
                        targetUrl.contains("localhost", ignoreCase = true) ||
                        targetUrl.contains("10.0.2.2")
                    if (
                        endpoint.protocolType == "JSON_RPC" &&
                        isLocalLoopback &&
                        resolvedHeaders.keys.none { it.equals("Authorization", ignoreCase = true) }
                    ) {
                        val suSecrets = EndpointConfiguration.currentSecrets()
                        val mode = if (suSecrets.rpcSuperuser != null || suSecrets.rpcSuperuserPassword != null) {
                            RpcCredentialMode.SUPERUSER
                        } else {
                            RpcCredentialMode.AUTOPILOT
                        }
                        val resolvedRpc = EndpointConfiguration.resolveRpcCredentials(
                            mode = mode,
                            customUsername = "",
                            customPassword = "",
                            autopilotAutoAuth = true,
                            autopilotOverrideEnabled = true,
                            superuserBypassEnabled = suSecrets.rpcSuperuser != null
                        )
                        if (resolvedRpc.username.isNotBlank() || resolvedRpc.password.isNotBlank()) {
                            builder.header("Authorization", Credentials.basic(resolvedRpc.username, resolvedRpc.password))
                        }
                    }

                    if (isRestGet) {
                        builder.get()
                    } else {
                        val interpolatedParams = EndpointConfiguration.interpolateTemplate(
                            rawValue = endpoint.probeParamsJson,
                            requireSecrets = isRestPost
                        )
                        val bodyJson = when {
                            isRestPost -> {
                                interpolatedParams.ifBlank { "{}" }
                            }
                            endpoint.protocolType == "WEBHOOK" -> {
                                JSONObject().apply {
                                    put("event", "corelens.relay.ping")
                                    put("chain", endpoint.chainName)
                                    put("timestamp", System.currentTimeMillis())
                                }.toString()
                            }
                            else -> {
                                val paramsArr = runCatching { JSONArray(interpolatedParams) }.getOrDefault(JSONArray())
                                JSONObject().apply {
                                    put("jsonrpc", "2.0")
                                    put("id", 1)
                                    put("method", endpoint.probeMethod.ifBlank { "eth_blockNumber" })
                                    put("params", paramsArr)
                                }.toString()
                            }
                        }
                        builder.post(bodyJson.toRequestBody(jsonMediaType))
                    }

                    try {
                        client.newCall(builder.build()).execute().use { response ->
                            lastLatency = System.currentTimeMillis() - start
                            val bodyStr = response.body?.string().orEmpty()
                            val snippet = bodyStr.take(600)
                            if (response.isSuccessful) {
                                return@withContext EndpointProbeResult(
                                    success = true,
                                    statusLabel = "HTTP ${response.code}",
                                    latencyMs = lastLatency,
                                    responseSnippet = snippet.ifBlank { response.message }
                                )
                            }
                            lastErr = "HTTP ${response.code}: ${snippet.ifBlank { response.message }}"
                        }
                    } catch (inner: Exception) {
                        lastLatency = System.currentTimeMillis() - start
                        lastErr = "$targetUrl -> ${inner.message ?: inner::class.java.simpleName}"
                    }
                }
            } catch (e: Exception) {
                lastLatency = System.currentTimeMillis() - start
                lastErr = e.message ?: e::class.java.simpleName
            }
        }

        EndpointProbeResult(
            success = false,
            statusLabel = "Error",
            latencyMs = lastLatency,
            responseSnippet = lastErr
        )
    }

    suspend fun dispatchWebhook(
        url: String,
        customDomain: String,
        senderEmail: String,
        recipientEmail: String,
        subject: String,
        payloadBody: String,
        authHeaderName: String = "",
        authHeaderValue: String = "",
        timeoutMs: Int = 10000
    ): WebhookDispatchResult = withContext(Dispatchers.IO) {
        val client = OkHttpClient.Builder()
            .connectTimeout(timeoutMs.toLong(), TimeUnit.MILLISECONDS)
            .readTimeout(timeoutMs.toLong(), TimeUnit.MILLISECONDS)
            .build()

        val start = System.currentTimeMillis()
        try {
            val cleanUrl = EndpointConfiguration.interpolateTemplate(
                rawValue = url.trim(),
                requireSecrets = true
            )
            if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
                throw IllegalArgumentException("Webhook URL must start with http:// or https://")
            }

            val jsonEnvelope = JSONObject().apply {
                put("source", "CoreLens")
                put("domain", customDomain)
                put("sender", senderEmail)
                put("recipient", recipientEmail)
                put("subject", subject)
                put("timestamp", System.currentTimeMillis())
                put("payload", payloadBody)
            }.toString()

            val builder = Request.Builder()
                .url(cleanUrl)
                .header("X-CoreLens-Domain", customDomain)
                .header("X-CoreLens-Sender", senderEmail)
                .post(jsonEnvelope.toRequestBody(jsonMediaType))

            EndpointConfiguration.resolveEndpointHeaders(
                endpointUrl = cleanUrl,
                explicitAuthHeaderName = authHeaderName,
                explicitAuthHeaderValue = authHeaderValue,
                includeMagicHeadersIfConfigured = true
            ).forEach { (key, value) ->
                builder.header(key, value)
            }

            client.newCall(builder.build()).execute().use { response ->
                val latency = System.currentTimeMillis() - start
                val respBody = response.body?.string().orEmpty().take(1200)
                WebhookDispatchResult(
                    success = response.isSuccessful,
                    httpStatusCode = response.code,
                    latencyMs = latency,
                    responseBody = respBody.ifBlank { "HTTP ${response.code} ${response.message}" }
                )
            }
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - start
            WebhookDispatchResult(
                success = false,
                httpStatusCode = null,
                latencyMs = latency,
                responseBody = e.message ?: "Webhook request failed"
            )
        }
    }
}
