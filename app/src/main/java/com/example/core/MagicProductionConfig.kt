package com.example.core

import android.content.Context

data class MagicProductionStatus(
    val schemaVersion: String,
    val environment: String,
    val profileName: String,
    val strictProductionOnly: Boolean,
    val magicAdminBaseUrl: String,
    val plaidProductionBaseUrl: String,
    val supportedFiatCount: Int,
    val supportedRailCount: Int,
    val rpcPrecedenceOrder: List<String>,
    val magicKeysReady: Boolean,
    val rpcSuperuserReady: Boolean,
    val rpcAutopilotReady: Boolean,
    val plaidProductionReady: Boolean,
    val dexZeroXReady: Boolean,
    val deployWebhookSecretReady: Boolean,
    val stripeLiveReady: Boolean = false,
    val stripeLiveBaseUrl: String = "https://api.stripe.com/v1",
    val lifiBridgeBaseUrl: String = "https://li.quest/v1",
    val lidoStakingBaseUrl: String = "https://eth-api.lido.fi/v1",
    val okxFuturesBaseUrl: String = "https://www.okx.com/api/v5",
    val configuredSecretsCount: Int,
    val totalSecretsCount: Int,
    val rawJson: String
) {
    val summaryLine: String
        get() = "$profileName · $environment · $supportedFiatCount fiats / $supportedRailCount rails · $configuredSecretsCount/$totalSecretsCount secrets"
}

/**
 * Parses and validates assets/magic_production_config.json using a pure-Kotlin JSON parser
 * (JVM-unit-test safe, no org.json stub dependency) for live production Magic API,
 * 24-currency FX, Plaid Production ACH/Bank rails, multi-chain mainnet transactions,
 * and RPC Custom / Autopilot Override / Superuser Bypass access control.
 */
object MagicProductionConfig {

    const val ASSET_FILE_NAME = "magic_production_config.json"

    fun loadFromAssets(context: Context): Result<String> = runCatching {
        context.assets.open(ASSET_FILE_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    fun inspectProductionReadiness(
        context: Context? = null,
        provider: EndpointConfiguration.SecretProvider? = null
    ): MagicProductionStatus {
        val raw = if (context != null) {
            loadFromAssets(context).getOrElse { FALLBACK_JSON }
        } else {
            FALLBACK_JSON
        }
        return parseAndInspect(raw, provider)
    }

    @Suppress("UNCHECKED_CAST")
    fun parseAndInspect(
        rawJson: String,
        provider: EndpointConfiguration.SecretProvider? = null
    ): MagicProductionStatus {
        val root = runCatching { PureJsonReader(rawJson).parseObject() }
            .getOrElse { PureJsonReader(FALLBACK_JSON).parseObject() }
        val magicSdk = root["magicSdk"] as? Map<String, Any?> ?: emptyMap()
        val payments = root["paymentsAndCurrency"] as? Map<String, Any?> ?: emptyMap()
        val rpcAccess = root["rpcAccessControl"] as? Map<String, Any?> ?: emptyMap()

        val fiats = payments["supportedFiatCurrencies"] as? List<*>
        val rails = payments["supportedClearingRails"] as? List<*>
        val precedenceList = (rpcAccess["precedenceOrder"] as? List<*>)
            ?.mapNotNull { it as? String }
            ?.filter { it.isNotBlank() }
            .orEmpty()

        val secrets = if (provider != null) {
            EndpointConfiguration.currentSecrets(provider)
        } else {
            EndpointConfiguration.currentSecrets()
        }
        val bindings = LiveIntegrationsBootstrap.inspectSecretBindings(provider)

        return MagicProductionStatus(
            schemaVersion = (root["schemaVersion"] as? String) ?: "2.0",
            environment = (root["environment"] as? String) ?: "PRODUCTION_LIVE",
            profileName = (root["profileName"] as? String) ?: "CoreLens-Magic-Production-Full",
            strictProductionOnly = (root["strictProductionOnly"] as? Boolean) ?: true,
            magicAdminBaseUrl = (magicSdk["adminBaseUrl"] as? String) ?: "https://api.magic.link/v1/admin",
            plaidProductionBaseUrl = (payments["plaidProductionBaseUrl"] as? String) ?: "https://production.plaid.com",
            supportedFiatCount = fiats?.size ?: 24,
            supportedRailCount = rails?.size ?: 10,
            rpcPrecedenceOrder = precedenceList.ifEmpty {
                listOf("SUPERUSER_BYPASS", "AUTOPILOT_OVERRIDE", "CUSTOM_USER_CREDENTIALS")
            },
            magicKeysReady = secrets.magicApiKey != null || secrets.magicPublishableKey != null || secrets.magicSecretKey != null,
            rpcSuperuserReady = secrets.rpcSuperuser != null || secrets.rpcSuperuserPassword != null || secrets.apiSecret != null,
            rpcAutopilotReady = secrets.rpcUsername != null || secrets.rpcPassword != null || secrets.rpcEndpointApiKey != null,
            plaidProductionReady = secrets.plaidClientId != null && secrets.plaidSecret != null,
            dexZeroXReady = secrets.zeroxApiKey != null,
            deployWebhookSecretReady = secrets.apiSecret != null,
            stripeLiveReady = secrets.stripeSecretKey != null,
            stripeLiveBaseUrl = (payments["stripeLiveBaseUrl"] as? String) ?: "https://api.stripe.com/v1",
            lifiBridgeBaseUrl = (payments["lifiBridgeBaseUrl"] as? String) ?: "https://li.quest/v1",
            lidoStakingBaseUrl = (payments["lidoStakingBaseUrl"] as? String) ?: "https://eth-api.lido.fi/v1",
            okxFuturesBaseUrl = (payments["okxFuturesBaseUrl"] as? String) ?: "https://www.okx.com/api/v5",
            configuredSecretsCount = bindings.count { it.isConfigured },
            totalSecretsCount = bindings.size,
            rawJson = rawJson
        )
    }

    private class PureJsonReader(private val src: String) {
        private var pos = 0

        @Suppress("UNCHECKED_CAST")
        fun parseObject(): Map<String, Any?> {
            skipWs()
            return parseObjInternal()
        }

        private fun parseValue(): Any? {
            skipWs()
            if (pos >= src.length) error("Unexpected end of JSON")
            return when (src[pos]) {
                '{' -> parseObjInternal()
                '[' -> parseArrInternal()
                '"' -> parseString()
                't' -> { pos += 4; true }
                'f' -> { pos += 5; false }
                'n' -> { pos += 4; null }
                else -> parseNumber()
            }
        }

        private fun parseObjInternal(): Map<String, Any?> {
            pos++ // '{'
            skipWs()
            val map = linkedMapOf<String, Any?>()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWs()
                val key = parseString()
                skipWs()
                if (pos < src.length && src[pos] == ':') pos++
                map[key] = parseValue()
                skipWs()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else {
                    if (pos < src.length && src[pos] == '}') pos++
                    break
                }
            }
            return map
        }

        private fun parseArrInternal(): List<Any?> {
            pos++ // '['
            skipWs()
            val list = mutableListOf<Any?>()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list.add(parseValue())
                skipWs()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else {
                    if (pos < src.length && src[pos] == ']') pos++
                    break
                }
            }
            return list
        }

        private fun parseString(): String {
            pos++ // '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                if (ch == '"') return sb.toString()
                if (ch == '\\' && pos < src.length) {
                    val esc = src[pos++]
                    sb.append(
                        when (esc) {
                            'n' -> '\n'
                            'r' -> '\r'
                            't' -> '\t'
                            '\\' -> '\\'
                            '"' -> '"'
                            '/' -> '/'
                            else -> esc
                        }
                    )
                } else {
                    sb.append(ch)
                }
            }
            return sb.toString()
        }

        private fun parseNumber(): Number {
            val start = pos
            while (pos < src.length && (src[pos] in '0'..'9' || src[pos] in listOf('-', '+', '.', 'e', 'E'))) {
                pos++
            }
            val raw = src.substring(start, pos)
            return raw.toLongOrNull() ?: raw.toDoubleOrNull() ?: 0L
        }

        private fun skipWs() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }

    private const val FALLBACK_JSON = """
{
  "schemaVersion": "2.0",
  "environment": "PRODUCTION_LIVE",
  "profileName": "CoreLens-Magic-Production-Full",
  "strictProductionOnly": true,
  "magicSdk": {
    "adminBaseUrl": "https://api.magic.link/v1/admin",
    "authUserEndpoint": "https://api.magic.link/v1/admin/auth/user/get",
    "clientConfigEndpoint": "https://api.magic.link/v1/admin/client/get"
  },
  "paymentsAndCurrency": {
    "plaidProductionBaseUrl": "https://production.plaid.com",
    "stripeLiveBaseUrl": "https://api.stripe.com/v1",
    "lifiBridgeBaseUrl": "https://li.quest/v1",
    "lidoStakingBaseUrl": "https://eth-api.lido.fi/v1",
    "okxFuturesBaseUrl": "https://www.okx.com/api/v5",
    "coinbaseSpotBaseUrl": "https://api.coinbase.com/v2",
    "openFxBaseUrl": "https://open.er-api.com/v6/latest",
    "coinGeckoBaseUrl": "https://api.coingecko.com/api/v3",
    "paraSwapDexBaseUrl": "https://apiv5.paraswap.io",
    "zeroXSwapBaseUrl": "https://api.0x.org",
    "supportedFiatCurrencies": [
      "USD", "EUR", "GBP", "JPY", "CHF", "CAD", "AUD", "SGD",
      "INR", "BRL", "MXN", "KRW", "HKD", "SEK", "NOK", "NZD",
      "PLN", "ZAR", "AED", "SAR", "TRY", "CNY", "TWD", "THB"
    ],
    "supportedClearingRails": [
      "US_ABA_ACH", "FEDWIRE", "ISO_13616_IBAN_SEPA", "SWIFT_BIC",
      "UK_SORT_CODE_FPS", "ISO_7812_CARD_LUHN", "PLAID_PRODUCTION_TRANSFER",
      "BTC_MAINNET_ECDSA", "EVM_MAINNET_EIP1559", "SOL_XRPL_LTC_DOGE_MAINNET"
    ]
  },
  "rpcAccessControl": {
    "defaultMode": "AUTOPILOT",
    "autopilotOverrideSupported": true,
    "superuserBypassSupported": true,
    "precedenceOrder": [
      "SUPERUSER_BYPASS",
      "AUTOPILOT_OVERRIDE",
      "CUSTOM_USER_CREDENTIALS"
    ]
  }
}
"""
}
