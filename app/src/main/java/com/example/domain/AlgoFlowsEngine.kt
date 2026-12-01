package com.example.domain

import com.example.core.AddressValidator
import com.example.core.BitcoinCrypto
import com.example.core.FinancialUnitConverter
import com.example.data.local.AlgoFlowEntity
import com.example.data.local.AlgoFlowRunEntity
import com.example.data.local.CoreLensRepository
import com.example.data.local.DispatchMessageEntity
import com.example.data.rpc.MarketAndExplorerClient
import com.example.data.rpc.RelayNetworkClient
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sqrt

enum class AlgoStepType(
    val title: String,
    val description: String
) {
    MARKET_ORACLE_SYNC("Market Oracle Sync", "Fetch/read live BTC, ETH & top asset spot quotes"),
    MEMPOOL_FEE_PROBE("Mempool Fee Probe", "Fetch live sat/vB recommended fees & tip height"),
    WATCHLIST_AUDIT("Watchlist Integrity Audit", "Cryptographically verify watch addresses & sum balances"),
    RELAY_FLEET_PROBE("Relay Fleet Health", "Probe saved multi-chain relays via OkHttp"),
    MATH_EVALUATE("Formula AppEngine Eval", "Evaluate deterministic math expression over live telemetry"),
    CRYPTO_ATTEST_SHA256("SHA-256 Digest Seal", "Compute SHA-256 & Double-SHA256 integrity proof"),
    INBOX_LOG("Dispatch Inbox Log", "Record execution report in CoreLens Dispatch Inbox"),
    WEBHOOK_POST("Webhook Dispatch", "POST signed JSON execution report to configured webhook URL")
}

/**
 * Pure deterministic recursive-descent math expression evaluator for AlgoFlows AppEngine.
 * Supports: + - * / % ^, parentheses, variables, and min/max/abs/round/floor/ceil/sqrt.
 */
object MathExpressionEvaluator {

    fun evaluate(expression: String, variables: Map<String, Double> = emptyMap()): Double {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) throw IllegalArgumentException("Formula expression cannot be empty")
        val parser = Parser(trimmed, variables)
        val result = parser.parseExpression()
        parser.expectEnd()
        if (result.isNaN() || result.isInfinite()) {
            throw IllegalArgumentException("Formula produced non-finite value")
        }
        return result
    }

    private class Parser(
        private val input: String,
        private val variables: Map<String, Double>
    ) {
        private var pos = 0

        fun expectEnd() {
            skipWhitespace()
            if (pos < input.length) {
                throw IllegalArgumentException("Unexpected token '${input[pos]}' at position $pos")
            }
        }

        fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                skipWhitespace()
                when {
                    eat('+') -> x += parseTerm()
                    eat('-') -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parsePower()
            while (true) {
                skipWhitespace()
                when {
                    eat('*') -> x *= parsePower()
                    eat('/') -> {
                        val d = parsePower()
                        if (d == 0.0) throw IllegalArgumentException("Division by zero in formula")
                        x /= d
                    }
                    eat('%') -> {
                        val d = parsePower()
                        if (d == 0.0) throw IllegalArgumentException("Modulo by zero in formula")
                        x %= d
                    }
                    else -> return x
                }
            }
        }

        private fun parsePower(): Double {
            val base = parseUnary()
            skipWhitespace()
            return if (eat('^')) {
                base.pow(parsePower())
            } else {
                base
            }
        }

        private fun parseUnary(): Double {
            skipWhitespace()
            return when {
                eat('+') -> parseUnary()
                eat('-') -> -parseUnary()
                else -> parsePrimary()
            }
        }

        private fun parsePrimary(): Double {
            skipWhitespace()
            if (eat('(')) {
                val x = parseExpression()
                if (!eat(')')) throw IllegalArgumentException("Missing closing ')'")
                return x
            }

            val start = pos
            if (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) {
                while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
                return input.substring(start, pos).toDoubleOrNull()
                    ?: throw IllegalArgumentException("Invalid number literal '${input.substring(start, pos)}'")
            }

            if (pos < input.length && (input[pos].isLetter() || input[pos] == '_')) {
                while (pos < input.length && (input[pos].isLetterOrDigit() || input[pos] == '_')) pos++
                val name = input.substring(start, pos)
                skipWhitespace()
                if (eat('(')) {
                    val args = mutableListOf<Double>()
                    skipWhitespace()
                    if (!eat(')')) {
                        do {
                            args.add(parseExpression())
                            skipWhitespace()
                        } while (eat(','))
                        if (!eat(')')) throw IllegalArgumentException("Missing ')' after arguments to $name")
                    }
                    return invokeFunction(name, args)
                }
                return variables[name]
                    ?: variables[name.lowercase(Locale.US)]
                    ?: throw IllegalArgumentException("Unknown variable '$name'")
            }

            throw IllegalArgumentException("Unexpected character at index $pos")
        }

        private fun invokeFunction(name: String, args: List<Double>): Double {
            return when (name.lowercase(Locale.US)) {
                "min" -> {
                    require(args.size >= 2) { "min() requires at least 2 arguments" }
                    args.reduce { a, b -> min(a, b) }
                }
                "max" -> {
                    require(args.size >= 2) { "max() requires at least 2 arguments" }
                    args.reduce { a, b -> max(a, b) }
                }
                "abs" -> {
                    require(args.size == 1) { "abs() requires 1 argument" }
                    abs(args[0])
                }
                "round" -> {
                    require(args.size == 1) { "round() requires 1 argument" }
                    round(args[0])
                }
                "floor" -> {
                    require(args.size == 1) { "floor() requires 1 argument" }
                    floor(args[0])
                }
                "ceil" -> {
                    require(args.size == 1) { "ceil() requires 1 argument" }
                    ceil(args[0])
                }
                "sqrt" -> {
                    require(args.size == 1) { "sqrt() requires 1 argument" }
                    require(args[0] >= 0.0) { "sqrt() requires non-negative input" }
                    sqrt(args[0])
                }
                else -> throw IllegalArgumentException("Unknown function '$name'")
            }
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        private fun eat(ch: Char): Boolean {
            if (pos < input.length && input[pos] == ch) {
                pos++
                return true
            }
            return false
        }
    }
}

object AlgoFlowPresets {
    fun defaultFlows(): List<AlgoFlowEntity> = listOf(
        AlgoFlowEntity(
            name = "Mempool 140-vB Cost Oracle",
            description = "Fetches live BTC spot + mempool.space recommended sat/vB and calculates USD fee for a 140 vB SegWit P2WPKH tx.",
            category = "ORACLE",
            stepsCsv = listOf(
                AlgoStepType.MARKET_ORACLE_SYNC,
                AlgoStepType.MEMPOOL_FEE_PROBE,
                AlgoStepType.MATH_EVALUATE,
                AlgoStepType.CRYPTO_ATTEST_SHA256,
                AlgoStepType.INBOX_LOG
            ).joinToString(",") { it.name },
            mathFormula = "(fastest_fee_satvb * 140) * btc_usd / 100000000",
            triggerMode = "MANUAL",
            isEnabled = true
        ),
        AlgoFlowEntity(
            name = "Watchlist Integrity & Valuation Seal",
            description = "Validates all saved watch-only public addresses via Bech32/Base58/EVM codecs, values holdings in USD, and seals SHA-256 digest.",
            category = "WATCHLIST",
            stepsCsv = listOf(
                AlgoStepType.WATCHLIST_AUDIT,
                AlgoStepType.MARKET_ORACLE_SYNC,
                AlgoStepType.MATH_EVALUATE,
                AlgoStepType.CRYPTO_ATTEST_SHA256,
                AlgoStepType.INBOX_LOG
            ).joinToString(",") { it.name },
            mathFormula = "watchlist_btc_total * btc_usd",
            triggerMode = "MANUAL",
            isEnabled = true
        ),
        AlgoFlowEntity(
            name = "Multi-Chain Relay Latency Sweep",
            description = "Probes configured JSON-RPC/REST relay endpoints, computes mean HTTP latency, and attests fleet status.",
            category = "RELAY",
            stepsCsv = listOf(
                AlgoStepType.RELAY_FLEET_PROBE,
                AlgoStepType.MATH_EVALUATE,
                AlgoStepType.CRYPTO_ATTEST_SHA256,
                AlgoStepType.INBOX_LOG
            ).joinToString(",") { it.name },
            mathFormula = "relay_avg_latency_ms",
            triggerMode = "AUTO_300S",
            isEnabled = true
        ),
        AlgoFlowEntity(
            name = "ETH / BTC Ratio Index Pipeline",
            description = "Synchronizes live Market Oracle prices and computes the live ETH-to-BTC relative ratio with SHA-256 verification.",
            category = "HYBRID",
            stepsCsv = listOf(
                AlgoStepType.MARKET_ORACLE_SYNC,
                AlgoStepType.MATH_EVALUATE,
                AlgoStepType.CRYPTO_ATTEST_SHA256
            ).joinToString(",") { it.name },
            mathFormula = "eth_usd / max(btc_usd, 1)",
            triggerMode = "AUTO_60S",
            isEnabled = false
        )
    )
}

/**
 * CoreLens AlgoFlows AppEngine: orchestrates deterministic multi-step workflows across
 * Market Oracle, Mempool telemetry, Watchlist integrity, Multi-Chain Relays, Math Eval,
 * Cryptographic SHA-256 attestation, and Inbox/Webhook dispatch.
 */
class AlgoFlowsEngine(
    private val repository: CoreLensRepository,
    private val marketClient: MarketAndExplorerClient = MarketAndExplorerClient(),
    private val relayClient: RelayNetworkClient = RelayNetworkClient()
) {
    suspend fun executeFlow(flow: AlgoFlowEntity): AlgoFlowRunEntity {
        val startedAt = System.currentTimeMillis()
        val traceLines = mutableListOf<String>()
        val contextVars = mutableMapOf(
            "btc_usd" to 0.0,
            "eth_usd" to 0.0,
            "sol_usd" to 0.0,
            "market_assets_count" to 0.0,
            "fastest_fee_satvb" to 12.0,
            "half_hour_fee_satvb" to 8.0,
            "hour_fee_satvb" to 5.0,
            "tip_height" to 0.0,
            "watchlist_count" to 0.0,
            "valid_address_count" to 0.0,
            "invalid_address_count" to 0.0,
            "watchlist_btc_total" to 0.0,
            "relay_total_count" to 0.0,
            "relay_ok_count" to 0.0,
            "relay_avg_latency_ms" to 0.0
        )

        // Seed initial market vars from Room cache in case network fails or flow doesn't re-sync
        val initialQuotes = repository.getMarketQuotesSnapshot()
        if (initialQuotes.isNotEmpty()) {
            contextVars["market_assets_count"] = initialQuotes.size.toDouble()
            initialQuotes.find { it.symbol.equals("BTC", ignoreCase = true) }?.let { contextVars["btc_usd"] = it.priceUsd }
            initialQuotes.find { it.symbol.equals("ETH", ignoreCase = true) }?.let { contextVars["eth_usd"] = it.priceUsd }
            initialQuotes.find { it.symbol.equals("SOL", ignoreCase = true) }?.let { contextVars["sol_usd"] = it.priceUsd }
        }

        val activeEnvironmentId = runCatching {
            repository.preferences.settingsFlow.first().activeEnvironmentId
        }.getOrDefault("mainnet_local")

        val steps = flow.stepsCsv.split(",")
            .mapNotNull { token -> AlgoStepType.entries.find { it.name == token.trim() } }
            .ifEmpty { listOf(AlgoStepType.MATH_EVALUATE, AlgoStepType.CRYPTO_ATTEST_SHA256) }

        var computedValue: Double? = null
        var digestSha256 = ""
        var finalStatus = "SUCCESS"

        for (step in steps) {
            try {
                when (step) {
                    AlgoStepType.MARKET_ORACLE_SYNC -> {
                        val liveResult = marketClient.fetchLiveMarketOracle(activeEnvironmentId)
                        liveResult.onSuccess { oracle ->
                            repository.replaceMarketQuotes(oracle.quotes)
                            contextVars["market_assets_count"] = oracle.quotes.size.toDouble()
                            oracle.quotes.find { it.symbol == "BTC" }?.let { contextVars["btc_usd"] = it.priceUsd }
                            oracle.quotes.find { it.symbol == "ETH" }?.let { contextVars["eth_usd"] = it.priceUsd }
                            oracle.quotes.find { it.symbol == "SOL" }?.let { contextVars["sol_usd"] = it.priceUsd }
                            oracle.mempoolFees?.let { fees ->
                                contextVars["fastest_fee_satvb"] = fees.fastestFeeSatVb.toDouble()
                                contextVars["half_hour_fee_satvb"] = fees.halfHourFeeSatVb.toDouble()
                                contextVars["hour_fee_satvb"] = fees.hourFeeSatVb.toDouble()
                                contextVars["tip_height"] = (fees.tipHeight ?: 0L).toDouble()
                            }
                            traceLines += "[OK] Market Oracle synced (${oracle.quotes.size} assets; BTC=$${String.format(Locale.US, "%.2f", contextVars["btc_usd"])})"
                        }.onFailure { err ->
                            traceLines += "[WARN] Live Market sync unavailable (${err.message}); using Room cache (${initialQuotes.size} assets)"
                        }
                    }

                    AlgoStepType.MEMPOOL_FEE_PROBE -> {
                        marketClient.fetchMempoolFees(activeEnvironmentId).onSuccess { fees ->
                            contextVars["fastest_fee_satvb"] = fees.fastestFeeSatVb.toDouble()
                            contextVars["half_hour_fee_satvb"] = fees.halfHourFeeSatVb.toDouble()
                            contextVars["hour_fee_satvb"] = fees.hourFeeSatVb.toDouble()
                            contextVars["tip_height"] = (fees.tipHeight ?: 0L).toDouble()
                            traceLines += "[OK] Mempool Fees: fast=${fees.fastestFeeSatVb} sat/vB, 30m=${fees.halfHourFeeSatVb} sat/vB, tip=${fees.tipHeight ?: "-"}"
                        }.onFailure { err ->
                            traceLines += "[WARN] Mempool fee probe failed (${err.message}); fallback=${contextVars["fastest_fee_satvb"]?.toInt()} sat/vB"
                        }
                    }

                    AlgoStepType.WATCHLIST_AUDIT -> {
                        val watches = repository.getWatchAddressesSnapshot()
                        var validCount = 0
                        var invalidCount = 0
                        var totalSats = 0L
                        watches.forEach { w ->
                            val check = AddressValidator.validatePublicAddress(w.address, w.chainName)
                            if (check.valid) validCount++ else invalidCount++
                            if (w.ticker.equals("BTC", ignoreCase = true) || w.ticker.equals("tBTC", ignoreCase = true)) {
                                totalSats += w.confirmedSatoshis
                            }
                        }
                        val totalBtc = FinancialUnitConverter.satoshisToBtc(totalSats).toDouble()
                        contextVars["watchlist_count"] = watches.size.toDouble()
                        contextVars["valid_address_count"] = validCount.toDouble()
                        contextVars["invalid_address_count"] = invalidCount.toDouble()
                        contextVars["watchlist_btc_total"] = totalBtc
                        traceLines += "[OK] Watchlist Audit: ${watches.size} watched ($validCount valid, $invalidCount invalid), BTC total=${String.format(Locale.US, "%.8f", totalBtc)}"
                    }

                    AlgoStepType.RELAY_FLEET_PROBE -> {
                        val relays = repository.getRelaysSnapshot()
                        contextVars["relay_total_count"] = relays.size.toDouble()
                        if (relays.isEmpty()) {
                            traceLines += "[INFO] Relay Fleet: 0 saved connectors configured"
                        } else {
                            var ok = 0
                            var latencySum = 0L
                            var measured = 0
                            relays.take(5).forEach { relay ->
                                if (relay.endpointUrl.startsWith("http")) {
                                    val probe = relayClient.probeEndpoint(relay)
                                    repository.saveRelay(
                                        relay.copy(
                                            lastStatus = probe.statusLabel,
                                            lastLatencyMs = probe.latencyMs,
                                            lastResponseSnippet = probe.responseSnippet,
                                            updatedAt = System.currentTimeMillis()
                                        )
                                    )
                                    if (probe.success) ok++
                                    latencySum += probe.latencyMs
                                    measured++
                                }
                            }
                            val avgLat = if (measured > 0) latencySum.toDouble() / measured else 0.0
                            contextVars["relay_ok_count"] = ok.toDouble()
                            contextVars["relay_avg_latency_ms"] = avgLat
                            traceLines += "[OK] Relay Fleet: $ok/$measured healthy · avg ${String.format(Locale.US, "%.1f", avgLat)} ms"
                        }
                    }

                    AlgoStepType.MATH_EVALUATE -> {
                        val value = MathExpressionEvaluator.evaluate(flow.mathFormula, contextVars)
                        computedValue = value
                        contextVars["last_result"] = value
                        traceLines += "[OK] Formula `${flow.mathFormula}` = ${String.format(Locale.US, "%.6f", value)}"
                    }

                    AlgoStepType.CRYPTO_ATTEST_SHA256 -> {
                        val canonical = buildString {
                            append("flow=").append(flow.name)
                            append("|formula=").append(flow.mathFormula)
                            append("|result=").append(computedValue?.let { String.format(Locale.US, "%.8f", it) } ?: "none")
                            append("|vars=").append(contextVars.entries.sortedBy { it.key }.joinToString(";") { "${it.key}=${it.value}" })
                        }
                        digestSha256 = BitcoinCrypto.bytesToHex(
                            BitcoinCrypto.sha256(canonical.toByteArray(Charsets.UTF_8))
                        )
                        traceLines += "[OK] SHA-256 Proof: $digestSha256"
                    }

                    AlgoStepType.INBOX_LOG -> {
                        if (flow.dispatchToInbox) {
                            val body = buildString {
                                appendLine("AlgoFlows AppEngine Execution Report")
                                appendLine("Flow: ${flow.name} (${flow.category})")
                                appendLine("Formula: ${flow.mathFormula}")
                                appendLine("Computed Result: ${computedValue?.let { String.format(Locale.US, "%.6f", it) } ?: "N/A"}")
                                if (digestSha256.isNotEmpty()) appendLine("SHA-256 Digest: $digestSha256")
                                appendLine("---")
                                traceLines.forEach { appendLine(it) }
                            }
                            repository.saveDispatchMessage(
                                DispatchMessageEntity(
                                    boxType = "INBOX",
                                    subject = "[AlgoFlows] ${flow.name}",
                                    senderDomain = "algoflows.corelens.local",
                                    senderEmail = "appengine@corelens.local",
                                    recipientEmail = "inbox@corelens.local",
                                    targetWebhookUrl = flow.webhookTargetUrl,
                                    payloadBody = body,
                                    status = "ALGOFLOW_LOG"
                                )
                            )
                            traceLines += "[OK] Report logged to Dispatch Inbox"
                        }
                    }

                    AlgoStepType.WEBHOOK_POST -> {
                        val url = flow.webhookTargetUrl.trim()
                        if (url.startsWith("http://") || url.startsWith("https://")) {
                            val jsonPayload = JSONObject().apply {
                                put("engine", "CoreLens-AlgoFlows-AppEngine")
                                put("flow", flow.name)
                                put("category", flow.category)
                                put("formula", flow.mathFormula)
                                put("result", computedValue ?: 0.0)
                                put("sha256", digestSha256)
                                put("timestampMs", System.currentTimeMillis())
                            }.toString(2)
                            val post = relayClient.dispatchWebhook(
                                url = url,
                                customDomain = "algoflows.corelens.local",
                                senderEmail = "appengine@corelens.local",
                                recipientEmail = "webhook@remote",
                                subject = "[AlgoFlows] ${flow.name}",
                                payloadBody = jsonPayload
                            )
                            traceLines += if (post.success) {
                                "[OK] Webhook POST -> HTTP ${post.httpStatusCode} (${post.latencyMs}ms)"
                            } else {
                                "[WARN] Webhook POST -> ${post.responseBody}"
                            }
                        } else {
                            traceLines += "[SKIP] Webhook step configured without HTTP(S) URL"
                        }
                    }
                }
            } catch (e: Exception) {
                finalStatus = "FAILED"
                traceLines += "[ERR] ${step.title}: ${e.message ?: "Execution failed"}"
                break
            }
        }

        if (digestSha256.isEmpty()) {
            digestSha256 = BitcoinCrypto.bytesToHex(
                BitcoinCrypto.sha256(traceLines.joinToString("\n").toByteArray(Charsets.UTF_8))
            )
        }

        val durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        val summary = buildString {
            if (computedValue != null) {
                append("Result = ${String.format(Locale.US, "%.6f", computedValue)}")
            } else {
                append(finalStatus)
            }
            append(" · ${durationMs}ms")
        }

        val updatedFlow = flow.copy(
            lastRunStatus = finalStatus,
            lastOutputSummary = summary,
            lastSha256Proof = digestSha256,
            executionCount = flow.executionCount + 1,
            lastRunAt = System.currentTimeMillis()
        )
        repository.saveAlgoFlow(updatedFlow)

        val runEntity = AlgoFlowRunEntity(
            flowId = flow.id,
            flowName = flow.name,
            status = finalStatus,
            computedNumericResult = computedValue,
            stepTraceText = traceLines.joinToString("\n"),
            digestSha256 = digestSha256,
            durationMs = durationMs
        )
        repository.recordAlgoFlowRun(runEntity)
        return runEntity
    }
}
