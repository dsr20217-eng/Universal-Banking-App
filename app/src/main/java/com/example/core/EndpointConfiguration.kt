package com.example.core

import com.example.BuildConfig

data class EndpointSecrets(
    val magicApiKey: String? = null,
    val magicPublishableKey: String? = null,
    val magicSecretKey: String? = null,
    val coingeckoApiKey: String? = null,
    val rpcEndpointApiKey: String? = null,
    val rpcUsername: String? = null,
    val rpcPassword: String? = null,
    val rpcSuperuser: String? = null,
    val rpcSuperuserPassword: String? = null,
    val plaidClientId: String? = null,
    val plaidSecret: String? = null,
    val plaidAccessToken: String? = null,
    val zeroxApiKey: String? = null,
    val publicOrigin: String? = null,
    val apiSecret: String? = null,
    val githubToken: String? = null,
    val deployToken: String? = null,
    val stripeSecretKey: String? = null,
    val stripePublishableKey: String? = null
)

enum class RpcCredentialMode(val id: String, val label: String) {
    CUSTOM("CUSTOM", "Custom User"),
    AUTOPILOT("AUTOPILOT", "Autopilot Override"),
    SUPERUSER("SUPERUSER", "Superuser Bypass");

    companion object {
        fun fromId(id: String?): RpcCredentialMode =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: AUTOPILOT
    }
}

data class ResolvedRpcCredentials(
    val username: String,
    val password: String,
    val authHeaderName: String,
    val authHeaderValue: String,
    val appliedMode: RpcCredentialMode,
    val bypassHeaderInjected: Boolean,
    val overrideApplied: Boolean,
    val summary: String
)

data class ResolvedOracleEndpoints(
    val environmentId: String,
    val coinGeckoMarketsUrl: String,
    val coinGeckoHeaderName: String?,
    val coinGeckoHeaderValue: String?,
    val fxOracleUrl: String,
    val explorerApiBase: String,
    val mempoolFeesUrl: String,
    val mempoolTipHeightUrl: String
)

/**
 * Centralized endpoint resolution, URL normalization, multi-mode RPC credential resolution
 * (Custom User -> Autopilot Override -> Superuser Bypass), and BuildConfig secret wiring
 * for CoreLens RPC, Relay, Explorer, Market Oracle, Plaid Production, 0x Swap, and Magic API connections.
 */
object EndpointConfiguration {

    const val DEFAULT_CONFIG_RECIPIENT_EMAIL = "genisisexodusleviticus@gmail.com"

    private val PLACEHOLDER_PREFIXES = listOf(
        "MY_",
        "YOUR_",
        "PLACEHOLDER",
        "CHANGE_ME",
        "REPLACE_",
        "ENTER_"
    )

    interface SecretProvider {
        fun readRawSecrets(): EndpointSecrets
    }

    private object BuildConfigSecretProvider : SecretProvider {
        override fun readRawSecrets(): EndpointSecrets = EndpointSecrets(
            magicApiKey = BuildConfig.MAGIC_API_KEY,
            magicPublishableKey = BuildConfig.MAGIC_PUBLISHABLE_KEY,
            magicSecretKey = BuildConfig.MAGIC_SECRET_KEY,
            coingeckoApiKey = BuildConfig.COINGECKO_API_KEY,
            rpcEndpointApiKey = BuildConfig.RPC_ENDPOINT_API_KEY,
            rpcUsername = BuildConfig.RPC_USERNAME,
            rpcPassword = BuildConfig.RPC_PASSWORD,
            rpcSuperuser = BuildConfig.RPC_SUPERUSER,
            rpcSuperuserPassword = BuildConfig.RPC_SUPERUSER_PASSWORD,
            plaidClientId = BuildConfig.PLAID_CLIENT_ID,
            plaidSecret = BuildConfig.PLAID_SECRET,
            plaidAccessToken = BuildConfig.PLAID_ACCESS_TOKEN,
            zeroxApiKey = BuildConfig.ZEROX_API_KEY,
            publicOrigin = BuildConfig.PUBLIC_ORIGIN,
            apiSecret = BuildConfig.API_SECRET,
            githubToken = BuildConfig.GITHUB_TOKEN,
            deployToken = BuildConfig.DEPLOY_TOKEN,
            stripeSecretKey = BuildConfig.STRIPE_SECRET_KEY,
            stripePublishableKey = BuildConfig.STRIPE_PUBLISHABLE_KEY
        )
    }

    fun isConfiguredSecret(raw: String?): Boolean {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return false
        if (trimmed.equals("null", ignoreCase = true)) return false
        if (trimmed.startsWith("<") && trimmed.endsWith(">")) return false
        if (trimmed.startsWith("{{") && trimmed.endsWith("}}")) return false
        if (trimmed.startsWith("\${") && trimmed.endsWith("}")) return false
        val upper = trimmed.uppercase()
        return PLACEHOLDER_PREFIXES.none { upper.startsWith(it) }
    }

    fun sanitizeSecret(raw: String?): String? {
        val trimmed = raw?.trim()
        return if (isConfiguredSecret(trimmed)) trimmed else null
    }

    fun currentSecrets(provider: SecretProvider = BuildConfigSecretProvider): EndpointSecrets {
        val raw = provider.readRawSecrets()
        val origin = sanitizeSecret(raw.publicOrigin)
            ?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
            ?.trimEnd('/')
        return EndpointSecrets(
            magicApiKey = sanitizeSecret(raw.magicApiKey),
            magicPublishableKey = sanitizeSecret(raw.magicPublishableKey),
            magicSecretKey = sanitizeSecret(raw.magicSecretKey),
            coingeckoApiKey = sanitizeSecret(raw.coingeckoApiKey),
            rpcEndpointApiKey = sanitizeSecret(raw.rpcEndpointApiKey),
            rpcUsername = sanitizeSecret(raw.rpcUsername),
            rpcPassword = sanitizeSecret(raw.rpcPassword),
            rpcSuperuser = sanitizeSecret(raw.rpcSuperuser),
            rpcSuperuserPassword = sanitizeSecret(raw.rpcSuperuserPassword),
            plaidClientId = sanitizeSecret(raw.plaidClientId),
            plaidSecret = sanitizeSecret(raw.plaidSecret),
            plaidAccessToken = sanitizeSecret(raw.plaidAccessToken),
            zeroxApiKey = sanitizeSecret(raw.zeroxApiKey),
            publicOrigin = origin,
            apiSecret = sanitizeSecret(raw.apiSecret),
            githubToken = sanitizeSecret(raw.githubToken),
            deployToken = sanitizeSecret(raw.deployToken),
            stripeSecretKey = sanitizeSecret(raw.stripeSecretKey),
            stripePublishableKey = sanitizeSecret(raw.stripePublishableKey)
        )
    }

    fun defaultRpcCredentials(provider: SecretProvider = BuildConfigSecretProvider): Pair<String, String> {
        val secrets = currentSecrets(provider)
        return (secrets.rpcUsername.orEmpty()) to (secrets.rpcPassword.orEmpty())
    }

    fun superuserRpcCredentials(provider: SecretProvider = BuildConfigSecretProvider): Pair<String, String> {
        val secrets = currentSecrets(provider)
        val suUser = secrets.rpcSuperuser ?: secrets.rpcUsername.orEmpty()
        val suPass = secrets.rpcSuperuserPassword ?: secrets.apiSecret ?: secrets.rpcPassword.orEmpty()
        return suUser to suPass
    }

    /**
     * Resolves final RPC login, password, and auth header using deterministic precedence:
     * 1. SUPERUSER Bypass (superuserBypassEnabled or mode == SUPERUSER)
     * 2. AUTOPILOT Override (autopilotOverrideEnabled or mode == AUTOPILOT)
     * 3. CUSTOM User Credentials (optional Secrets fallback when autopilotAutoAuth is enabled)
     */
    fun resolveRpcCredentials(
        mode: RpcCredentialMode,
        customUsername: String,
        customPassword: String,
        customAuthHeaderName: String = "",
        customAuthHeaderValue: String = "",
        profileUsername: String = "",
        profilePassword: String = "",
        profileAuthHeaderName: String = "",
        profileAuthHeaderValue: String = "",
        profileAllowBypass: Boolean = false,
        autopilotAutoAuth: Boolean = true,
        autopilotOverrideEnabled: Boolean = false,
        superuserBypassEnabled: Boolean = false,
        provider: SecretProvider = BuildConfigSecretProvider
    ): ResolvedRpcCredentials {
        val secrets = currentSecrets(provider)
        val cleanCustomUser = interpolateTemplate(customUsername.trim(), requireSecrets = false, provider = provider)
            .let { if (isConfiguredSecret(it)) it else "" }
        val cleanCustomPass = interpolateTemplate(customPassword, requireSecrets = false, provider = provider)
            .let { if (isConfiguredSecret(it)) it else "" }
        val cleanProfileUser = interpolateTemplate(profileUsername.trim(), requireSecrets = false, provider = provider)
            .let { if (isConfiguredSecret(it)) it else "" }
        val cleanProfilePass = interpolateTemplate(profilePassword, requireSecrets = false, provider = provider)
            .let { if (isConfiguredSecret(it)) it else "" }

        val effectiveMode = when {
            superuserBypassEnabled || mode == RpcCredentialMode.SUPERUSER -> RpcCredentialMode.SUPERUSER
            autopilotOverrideEnabled || mode == RpcCredentialMode.AUTOPILOT -> RpcCredentialMode.AUTOPILOT
            else -> RpcCredentialMode.CUSTOM
        }

        val superUser = secrets.rpcSuperuser ?: cleanProfileUser.ifBlank { cleanCustomUser }
        val superPass = secrets.rpcSuperuserPassword ?: cleanProfilePass.ifBlank { cleanCustomPass }
        val autoUser = secrets.rpcUsername ?: cleanProfileUser
        val autoPass = secrets.rpcPassword ?: cleanProfilePass

        return when (effectiveMode) {
            RpcCredentialMode.SUPERUSER -> {
                val bypassSecret = secrets.apiSecret
                    ?: secrets.rpcEndpointApiKey
                    ?: secrets.magicSecretKey
                    ?: secrets.magicApiKey
                val rawHeaderName = customAuthHeaderName.ifBlank { profileAuthHeaderName }
                val rawHeaderVal = customAuthHeaderValue.ifBlank { profileAuthHeaderValue }
                val canBypass = superuserBypassEnabled || profileAllowBypass || mode == RpcCredentialMode.SUPERUSER
                val resolvedHeaderName = when {
                    rawHeaderName.isNotBlank() -> rawHeaderName
                    canBypass && bypassSecret != null -> "Authorization"
                    else -> ""
                }
                val resolvedHeaderVal = when {
                    rawHeaderVal.isNotBlank() -> interpolateTemplate(rawHeaderVal, requireSecrets = false, provider = provider)
                    canBypass && bypassSecret != null -> "Bearer $bypassSecret"
                    else -> ""
                }
                val finalUser = superUser.ifBlank { autoUser }.ifBlank { cleanCustomUser }
                val finalPass = superPass.ifBlank { autoPass }.ifBlank { cleanCustomPass }
                ResolvedRpcCredentials(
                    username = finalUser,
                    password = finalPass,
                    authHeaderName = resolvedHeaderName,
                    authHeaderValue = resolvedHeaderVal,
                    appliedMode = RpcCredentialMode.SUPERUSER,
                    bypassHeaderInjected = canBypass && (resolvedHeaderVal.isNotBlank() || secrets.rpcSuperuser != null),
                    overrideApplied = true,
                    summary = "Superuser Bypass (${finalUser.ifBlank { "token" }})"
                )
            }
            RpcCredentialMode.AUTOPILOT -> {
                val finalUser = if (autopilotOverrideEnabled || mode == RpcCredentialMode.AUTOPILOT) {
                    autoUser.ifBlank { cleanCustomUser }
                } else {
                    cleanCustomUser.ifBlank { autoUser }
                }
                val finalPass = if (autopilotOverrideEnabled || mode == RpcCredentialMode.AUTOPILOT) {
                    autoPass.ifBlank { cleanCustomPass }
                } else {
                    cleanCustomPass.ifBlank { autoPass }
                }
                val rawHeaderName = customAuthHeaderName.ifBlank { profileAuthHeaderName }
                val rawHeaderVal = customAuthHeaderValue.ifBlank { profileAuthHeaderValue }
                val autopilotKey = secrets.rpcEndpointApiKey ?: secrets.magicSecretKey ?: secrets.magicApiKey
                val resolvedHeaderName = when {
                    rawHeaderName.isNotBlank() -> rawHeaderName
                    autopilotOverrideEnabled && autopilotKey != null -> "X-API-Key"
                    else -> ""
                }
                val resolvedHeaderVal = when {
                    rawHeaderVal.isNotBlank() -> interpolateTemplate(rawHeaderVal, requireSecrets = false, provider = provider)
                    autopilotOverrideEnabled && autopilotKey != null -> autopilotKey
                    else -> ""
                }
                ResolvedRpcCredentials(
                    username = finalUser,
                    password = finalPass,
                    authHeaderName = resolvedHeaderName,
                    authHeaderValue = resolvedHeaderVal,
                    appliedMode = RpcCredentialMode.AUTOPILOT,
                    bypassHeaderInjected = false,
                    overrideApplied = autopilotOverrideEnabled || (finalUser == autoUser && autoUser.isNotBlank()),
                    summary = "Autopilot Override (${finalUser.ifBlank { "key/open" }})"
                )
            }
            RpcCredentialMode.CUSTOM -> {
                val fallbackUser = if (autopilotAutoAuth) autoUser else ""
                val fallbackPass = if (autopilotAutoAuth) autoPass else ""
                val finalUser = cleanCustomUser.ifBlank { cleanProfileUser }.ifBlank { fallbackUser }
                val finalPass = cleanCustomPass.ifBlank { cleanProfilePass }.ifBlank { fallbackPass }
                val resolvedHeaderName = customAuthHeaderName.ifBlank { profileAuthHeaderName }
                val resolvedHeaderVal = customAuthHeaderValue.ifBlank { profileAuthHeaderValue }
                    .let { if (it.isNotBlank()) interpolateTemplate(it, requireSecrets = false, provider = provider) else "" }
                ResolvedRpcCredentials(
                    username = finalUser,
                    password = finalPass,
                    authHeaderName = resolvedHeaderName,
                    authHeaderValue = resolvedHeaderVal,
                    appliedMode = RpcCredentialMode.CUSTOM,
                    bypassHeaderInjected = false,
                    overrideApplied = false,
                    summary = "Custom User (${finalUser.ifBlank { "manual" }})"
                )
            }
        }
    }

    fun resolveOracleEndpoints(
        activeEnvironmentId: String,
        provider: SecretProvider = BuildConfigSecretProvider
    ): ResolvedOracleEndpoints {
        val preset = EnvironmentProfiles.presetById(activeEnvironmentId)
        val secrets = currentSecrets(provider)
        val explorerBase = preset.publicExplorerApiBase.trimEnd('/')

        val cgKey = secrets.coingeckoApiKey
        val isCgPro = cgKey != null && (cgKey.startsWith("CG-pro", ignoreCase = true) || cgKey.startsWith("pro_"))
        val cgUrl = if (isCgPro) {
            EnvironmentProfiles.COINGECKO_MARKETS_URL.replace("https://api.coingecko.com", "https://pro-api.coingecko.com")
        } else {
            preset.marketOracleUrl
        }
        val cgHeaderName = when {
            cgKey != null && isCgPro -> "x-cg-pro-api-key"
            cgKey != null -> "x-cg-demo-api-key"
            else -> null
        }

        return ResolvedOracleEndpoints(
            environmentId = preset.id,
            coinGeckoMarketsUrl = cgUrl,
            coinGeckoHeaderName = cgHeaderName,
            coinGeckoHeaderValue = cgKey,
            fxOracleUrl = preset.fxOracleUrl,
            explorerApiBase = explorerBase,
            mempoolFeesUrl = "$explorerBase/v1/fees/recommended",
            mempoolTipHeightUrl = "$explorerBase/blocks/tip/height"
        )
    }

    fun resolveExplorerBaseForAddress(
        isMainnet: Boolean,
        isTestnetOrSignet: Boolean,
        activeEnvironmentId: String
    ): String {
        val preset = EnvironmentProfiles.presetById(activeEnvironmentId)
        return when {
            isMainnet -> "https://mempool.space/api"
            isTestnetOrSignet && preset.bitcoinChain == BitcoinChain.SIGNET ->
                "https://mempool.space/signet/api"
            isTestnetOrSignet ->
                "https://mempool.space/testnet4/api"
            else ->
                preset.publicExplorerApiBase.trimEnd('/')
        }
    }

    fun rdapDomainUrl(
        cleanedDomain: String,
        provider: SecretProvider = BuildConfigSecretProvider
    ): String {
        val secrets = currentSecrets(provider)
        return if (secrets.publicOrigin != null && secrets.publicOrigin.contains("rdap", ignoreCase = true)) {
            "${secrets.publicOrigin}/domain/$cleanedDomain"
        } else {
            "https://rdap.org/domain/$cleanedDomain"
        }
    }

    fun isLoopback8332Url(url: String): Boolean {
        val lower = url.trim().lowercase()
        return lower.contains("127.0.0.1:8332") ||
            lower.contains("localhost:8332") ||
            lower.contains("[::1]:8332") ||
            lower == "http://127.0.0.1" ||
            lower == "127.0.0.1"
    }

    /**
     * Parses a user-supplied host/URL/address string (e.g. "192.168.1.40:8332",
     * "https://rpc.example.com:8443", or "node.example.com") into (hostUrl, port)
     * suitable for saving into RpcConnectionConfig / CoreLensPreferences.
     */
    fun parseAuthorityAndPort(rawAddress: String, defaultPort: Int = 8332): Pair<String, Int> {
        val trimmed = rawAddress.trim().trimEnd('/')
        if (trimmed.isEmpty()) return "http://127.0.0.1" to defaultPort
        val withScheme = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "http://$trimmed"
        }
        val scheme = withScheme.substringBefore("://").lowercase()
        val afterScheme = withScheme.substringAfter("://")
        val pathIdx = afterScheme.indexOf('/')
        val authority = if (pathIdx >= 0) afterScheme.substring(0, pathIdx) else afterScheme
        val path = if (pathIdx >= 0) afterScheme.substring(pathIdx) else ""
        val hostPart: String
        val parsedPort: Int
        if (authority.startsWith("[")) {
            val closeIdx = authority.indexOf(']')
            if (closeIdx >= 0 && authority.length > closeIdx + 2 && authority[closeIdx + 1] == ':') {
                hostPart = authority.substring(0, closeIdx + 1)
                parsedPort = authority.substring(closeIdx + 2).toIntOrNull()?.coerceIn(1, 65535)
                    ?: if (scheme == "https") 443 else defaultPort
            } else {
                hostPart = authority
                parsedPort = if (scheme == "https") 443 else defaultPort
            }
        } else {
            val userInfoSep = authority.lastIndexOf('@')
            val hostAndPort = if (userInfoSep >= 0) authority.substring(userInfoSep + 1) else authority
            val userInfo = if (userInfoSep >= 0) authority.substring(0, userInfoSep + 1) else ""
            val colonIdx = hostAndPort.indexOf(':')
            if (colonIdx > 0) {
                hostPart = "$userInfo${hostAndPort.substring(0, colonIdx)}"
                parsedPort = hostAndPort.substring(colonIdx + 1).toIntOrNull()?.coerceIn(1, 65535)
                    ?: if (scheme == "https") 443 else defaultPort
            } else {
                hostPart = authority
                parsedPort = if (scheme == "https") 443 else defaultPort
            }
        }
        return "$scheme://$hostPart$path" to parsedPort
    }

    fun normalizeCustomTargetUrl(
        rawTarget: String,
        defaultPort: Int = 8332,
        walletSuffix: String = "",
        provider: SecretProvider = BuildConfigSecretProvider
    ): String? {
        val rawTrimmed = rawTarget.trim()
        if (rawTrimmed.isEmpty()) return null
        val interpolated = interpolateTemplate(rawTrimmed, requireSecrets = false, provider = provider).trim()
        val hasUnresolvedToken = interpolated.contains("{{") || interpolated.contains("\${")
        if (interpolated.isEmpty() || hasUnresolvedToken || !isConfiguredSecret(interpolated)) return null
        val normalized = if (interpolated.startsWith("https://", ignoreCase = true)) {
            interpolated.trimEnd('/')
        } else {
            normalizeRpcEndpointUrl(
                hostUrl = interpolated,
                port = defaultPort,
                provider = provider,
                requireSecrets = false
            )
        }
        return if (walletSuffix.isNotEmpty() && !normalized.contains("/wallet/")) {
            "${normalized.trimEnd('/')}$walletSuffix"
        } else {
            normalized
        }
    }

    fun resolveLoopback8332OverrideCandidates(
        primaryUrl: String,
        overrideEnabled: Boolean = true,
        overrideTargetUrl: String = "",
        autoFallbackHostBridge: Boolean = true,
        provider: SecretProvider = BuildConfigSecretProvider
    ): List<String> = resolveOverrideAndJumperCandidates(
        primaryUrl = primaryUrl,
        overrideEnabled = overrideEnabled,
        overrideTargetUrl = overrideTargetUrl,
        modifiedAddress = "",
        jumperServerUrl = "",
        jumperOverrideEnabled = false,
        autoFallbackHostBridge = autoFallbackHostBridge,
        provider = provider
    )

    fun resolveOverrideAndJumperCandidates(
        primaryUrl: String,
        overrideEnabled: Boolean = true,
        overrideTargetUrl: String = "",
        modifiedAddress: String = "",
        jumperServerUrl: String = "",
        jumperOverrideEnabled: Boolean = false,
        autoFallbackHostBridge: Boolean = true,
        provider: SecretProvider = BuildConfigSecretProvider
    ): List<String> {
        val cleanPrimary = primaryUrl.trim().ifBlank { "http://127.0.0.1:8332" }
        val isLoopback = isLoopback8332Url(cleanPrimary)
        val hasModified = modifiedAddress.trim().isNotEmpty()
        val hasJumper = jumperOverrideEnabled && jumperServerUrl.trim().isNotEmpty()

        if ((!overrideEnabled || !isLoopback) && !hasModified && !hasJumper) {
            return listOf(cleanPrimary)
        }

        val walletIdx = cleanPrimary.indexOf("/wallet/")
        val walletSuffix = if (walletIdx >= 0) cleanPrimary.substring(walletIdx) else ""
        val secrets = currentSecrets(provider)
        val candidates = linkedSetOf<String>()

        if (hasJumper) {
            normalizeCustomTargetUrl(jumperServerUrl, defaultPort = 8332, walletSuffix = walletSuffix, provider = provider)
                ?.let { candidates.add(it) }
        }
        if (hasModified) {
            normalizeCustomTargetUrl(modifiedAddress, defaultPort = 8332, walletSuffix = walletSuffix, provider = provider)
                ?.let { candidates.add(it) }
        }
        if (overrideEnabled && isLoopback && overrideTargetUrl.isNotBlank()) {
            normalizeCustomTargetUrl(overrideTargetUrl, defaultPort = 8332, walletSuffix = walletSuffix, provider = provider)
                ?.let { candidates.add(it) }
        }

        candidates.add(cleanPrimary)

        if (overrideEnabled && autoFallbackHostBridge && isLoopback) {
            val bridgeUrl = "http://10.0.2.2:8332$walletSuffix"
            candidates.add(bridgeUrl)
            if (secrets.publicOrigin != null) {
                val originCandidate = if (walletSuffix.isNotEmpty() && !secrets.publicOrigin.contains("/wallet/")) {
                    "${secrets.publicOrigin.trimEnd('/')}$walletSuffix"
                } else {
                    secrets.publicOrigin
                }
                candidates.add(originCandidate)
            }
        }

        return candidates.toList()
    }

    fun normalizeRpcEndpointUrl(
        hostUrl: String,
        port: Int,
        provider: SecretProvider = BuildConfigSecretProvider,
        requireSecrets: Boolean = true
    ): String {
        val substituted = interpolateTemplate(hostUrl.trim(), requireSecrets = requireSecrets, provider = provider)
        val trimmed = substituted.trim().trimEnd('/')
        if (trimmed.isEmpty()) return "http://127.0.0.1:$port"

        val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "http://$trimmed"
        }

        val schemePrefix = withScheme.substringBefore("://") + "://"
        val authorityAndPath = withScheme.substringAfter("://")
        val pathIndex = authorityAndPath.indexOf('/')
        val authority = if (pathIndex >= 0) authorityAndPath.substring(0, pathIndex) else authorityAndPath
        val path = if (pathIndex >= 0) authorityAndPath.substring(pathIndex) else ""

        val hasExplicitPort = if (authority.startsWith("[")) {
            val closeBracket = authority.indexOf(']')
            closeBracket >= 0 && authority.indexOf(':', closeBracket) > closeBracket
        } else {
            authority.substringAfter('@').contains(':')
        }

        val resolvedAuthority = if (hasExplicitPort || path.isNotEmpty()) authority else "$authority:$port"
        return "$schemePrefix$resolvedAuthority$path"
    }

    fun joinUrlAndPath(baseUrl: String, restMethodOrPath: String): String {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val rawPath = restMethodOrPath
            .removePrefix("GET ")
            .removePrefix("POST ")
            .trim()
        if (rawPath.isEmpty() || rawPath == "/") return cleanBase
        if (rawPath.startsWith("http://") || rawPath.startsWith("https://")) return rawPath
        return if (rawPath.startsWith("/") || rawPath.startsWith("?")) {
            "$cleanBase$rawPath"
        } else {
            "$cleanBase/$rawPath"
        }
    }

    fun interpolateTemplate(
        rawValue: String,
        requireSecrets: Boolean = false,
        provider: SecretProvider = BuildConfigSecretProvider
    ): String {
        if (rawValue.isEmpty()) return rawValue
        val secrets = currentSecrets(provider)
        val replacements = listOf(
            "MAGIC_API_KEY" to secrets.magicApiKey,
            "MAGIC_PUBLISHABLE_KEY" to secrets.magicPublishableKey,
            "MAGIC_SECRET_KEY" to secrets.magicSecretKey,
            "COINGECKO_API_KEY" to secrets.coingeckoApiKey,
            "RPC_ENDPOINT_API_KEY" to secrets.rpcEndpointApiKey,
            "RPC_USERNAME" to secrets.rpcUsername,
            "RPC_PASSWORD" to secrets.rpcPassword,
            "RPC_SUPERUSER" to secrets.rpcSuperuser,
            "RPC_SUPERUSER_PASSWORD" to secrets.rpcSuperuserPassword,
            "PLAID_CLIENT_ID" to secrets.plaidClientId,
            "PLAID_SECRET" to secrets.plaidSecret,
            "PLAID_ACCESS_TOKEN" to secrets.plaidAccessToken,
            "ZEROX_API_KEY" to secrets.zeroxApiKey,
            "PUBLIC_ORIGIN" to secrets.publicOrigin,
            "API_SECRET" to secrets.apiSecret,
            "GITHUB_TOKEN" to secrets.githubToken,
            "DEPLOY_TOKEN" to secrets.deployToken,
            "STRIPE_SECRET_KEY" to secrets.stripeSecretKey,
            "STRIPE_PUBLISHABLE_KEY" to secrets.stripePublishableKey
        )

        var output = rawValue
        for ((name, secretVal) in replacements) {
            val tokens = listOf("{{$name}}", "\${$name}", "{$name}")
            if (tokens.any { output.contains(it) }) {
                if (secretVal == null) {
                    if (requireSecrets) {
                        throw IllegalStateException(
                            "Secret '$name' is referenced by this endpoint but not configured in the Secrets panel."
                        )
                    }
                } else {
                    tokens.forEach { token -> output = output.replace(token, secretVal) }
                }
            }
        }
        return output
    }

    fun resolveEndpointHeaders(
        endpointUrl: String,
        explicitAuthHeaderName: String = "",
        explicitAuthHeaderValue: String = "",
        customHeadersText: String = "",
        isRpcEndpoint: Boolean = false,
        includeMagicHeadersIfConfigured: Boolean = false,
        forceLoopback8332OverrideHeaders: Boolean = false,
        modifiedAddress: String = "",
        jumperServerUrl: String = "",
        originalTargetUrl: String = "",
        provider: SecretProvider = BuildConfigSecretProvider
    ): Map<String, String> {
        val secrets = currentSecrets(provider)
        val headers = linkedMapOf<String, String>()

        val headerName = explicitAuthHeaderName.trim()
        if (headerName.isNotEmpty()) {
            val interpolatedExplicit = if (explicitAuthHeaderValue.isNotBlank()) {
                interpolateTemplate(explicitAuthHeaderValue.trim(), requireSecrets = true, provider = provider)
            } else {
                ""
            }
            val candidateValue = sanitizeSecret(interpolatedExplicit) ?: when {
                headerName.contains("magic-secret", ignoreCase = true) ->
                    secrets.magicSecretKey ?: secrets.magicApiKey
                headerName.contains("magic-publishable", ignoreCase = true) ->
                    secrets.magicPublishableKey ?: secrets.magicApiKey
                headerName.contains("magic", ignoreCase = true) ->
                    secrets.magicApiKey ?: secrets.magicSecretKey ?: secrets.magicPublishableKey
                headerName.contains("coingecko", ignoreCase = true) -> secrets.coingeckoApiKey
                headerName.contains("0x", ignoreCase = true) -> secrets.zeroxApiKey
                isRpcEndpoint ->
                    secrets.rpcEndpointApiKey ?: secrets.apiSecret ?: secrets.magicSecretKey ?: secrets.magicApiKey
                else -> secrets.apiSecret ?: secrets.magicSecretKey ?: secrets.magicApiKey ?: secrets.rpcEndpointApiKey
            }
            if (!candidateValue.isNullOrBlank()) {
                val formattedValue = if (
                    headerName.equals("Authorization", ignoreCase = true) &&
                    !candidateValue.startsWith("Bearer ", ignoreCase = true) &&
                    !candidateValue.startsWith("Basic ", ignoreCase = true)
                ) {
                    "Bearer $candidateValue"
                } else {
                    candidateValue
                }
                headers[headerName] = formattedValue
            }
        }

        customHeadersText.lines().forEach { line ->
            val idx = line.indexOf(':')
            if (idx > 0) {
                val key = line.substring(0, idx).trim()
                val rawVal = line.substring(idx + 1).trim()
                if (key.isNotEmpty() && rawVal.isNotEmpty()) {
                    val resolvedVal = interpolateTemplate(rawVal, requireSecrets = false, provider = provider)
                    if (isConfiguredSecret(resolvedVal)) {
                        headers[key] = resolvedVal
                    }
                }
            }
        }

        val isMagicHost = endpointUrl.contains("magic.link", ignoreCase = true) ||
            (secrets.publicOrigin != null && endpointUrl.startsWith(secrets.publicOrigin, ignoreCase = true))

        val effectiveMagicApiKey = secrets.magicApiKey ?: secrets.magicPublishableKey
        val effectiveMagicSecretKey = secrets.magicSecretKey ?: secrets.magicApiKey
        if ((includeMagicHeadersIfConfigured || isMagicHost) && effectiveMagicApiKey != null) {
            headers.putIfAbsent("X-Magic-API-Key", effectiveMagicApiKey)
            if (secrets.magicPublishableKey != null) {
                headers.putIfAbsent("X-Magic-Publishable-Key", secrets.magicPublishableKey)
            }
            if (isMagicHost) {
                if (effectiveMagicSecretKey != null) {
                    headers.putIfAbsent("X-Magic-Secret-Key", effectiveMagicSecretKey)
                    headers.putIfAbsent("Authorization", "Bearer $effectiveMagicSecretKey")
                } else {
                    headers.putIfAbsent("Authorization", "Bearer $effectiveMagicApiKey")
                }
            }
        }

        val isDeployOrCustomOrigin = endpointUrl.contains("/api/deploy", ignoreCase = true) ||
            (secrets.publicOrigin != null && endpointUrl.startsWith(secrets.publicOrigin, ignoreCase = true))
        if (isDeployOrCustomOrigin && secrets.apiSecret != null) {
            headers.putIfAbsent("Authorization", "Bearer ${secrets.apiSecret}")
        }

        if (endpointUrl.contains("0x.org", ignoreCase = true) && secrets.zeroxApiKey != null) {
            headers.putIfAbsent("0x-api-key", secrets.zeroxApiKey)
        }

        if (endpointUrl.contains("api.stripe.com", ignoreCase = true) && secrets.stripeSecretKey != null) {
            headers.putIfAbsent("Authorization", "Bearer ${secrets.stripeSecretKey}")
        }

        val resolvedJumper = normalizeCustomTargetUrl(jumperServerUrl, provider = provider)
        if (resolvedJumper != null) {
            headers.putIfAbsent("X-Jumper-Server", resolvedJumper)
            headers.putIfAbsent("X-Target-Address", originalTargetUrl.ifBlank { endpointUrl })
            headers.putIfAbsent("X-Forwarded-For", "127.0.0.1")
        }

        val resolvedModified = normalizeCustomTargetUrl(modifiedAddress, provider = provider)
        if (resolvedModified != null) {
            headers.putIfAbsent("X-Modified-Address", resolvedModified)
            headers.putIfAbsent("X-RPC-Override", resolvedModified)
        }

        val isLocalLoopback = endpointUrl.contains("127.0.0.1") ||
            endpointUrl.contains("localhost", ignoreCase = true) ||
            endpointUrl.contains("10.0.2.2")
        if (forceLoopback8332OverrideHeaders) {
            headers.putIfAbsent("X-RPC-Override", "127.0.0.1:8332")
            headers.putIfAbsent("X-Forwarded-Host", "127.0.0.1:8332")
            headers.putIfAbsent("Origin", "http://127.0.0.1:8332")
            if (headers["Authorization"].isNullOrBlank() && secrets.apiSecret != null) {
                headers["Authorization"] = "Bearer ${secrets.apiSecret}"
            }
            val apiKey = secrets.rpcEndpointApiKey ?: secrets.magicSecretKey ?: secrets.magicApiKey
            if (apiKey != null) {
                headers.putIfAbsent("X-API-Key", apiKey)
            }
        } else if (isRpcEndpoint && !isLocalLoopback && headers.isEmpty()) {
            val rpcSecret = secrets.rpcEndpointApiKey ?: secrets.magicSecretKey ?: secrets.magicApiKey ?: secrets.apiSecret
            if (rpcSecret != null) {
                headers["X-API-Key"] = rpcSecret
            }
        }

        return headers
    }

    fun collectSecretsDiagnostics(
        provider: SecretProvider = BuildConfigSecretProvider
    ): List<RuntimeDependencyDiagnostic> {
        val secrets = currentSecrets(provider)
        val configuredCount = listOfNotNull(
            secrets.magicApiKey,
            secrets.magicPublishableKey,
            secrets.magicSecretKey,
            secrets.coingeckoApiKey,
            secrets.rpcEndpointApiKey,
            secrets.rpcUsername,
            secrets.rpcPassword,
            secrets.rpcSuperuser,
            secrets.rpcSuperuserPassword,
            secrets.plaidClientId,
            secrets.plaidSecret,
            secrets.plaidAccessToken,
            secrets.zeroxApiKey,
            secrets.publicOrigin,
            secrets.apiSecret,
            secrets.githubToken,
            secrets.deployToken,
            secrets.stripeSecretKey,
            secrets.stripePublishableKey
        ).size

        val statusSummary = buildList {
            add("MAGIC_SDK=" + if (secrets.magicApiKey != null || secrets.magicPublishableKey != null || secrets.magicSecretKey != null) "Configured" else "Unset")
            add("STRIPE_LIVE=" + if (secrets.stripeSecretKey != null) "Configured" else "Unset")
            add("COINGECKO_API_KEY=" + if (secrets.coingeckoApiKey != null) "Configured" else "Public tier")
            add("RPC_AUTOPILOT=" + if (secrets.rpcUsername != null || secrets.rpcEndpointApiKey != null) "Armed" else "Manual")
            add("RPC_SUPERUSER=" + if (secrets.rpcSuperuser != null || secrets.rpcSuperuserPassword != null || secrets.apiSecret != null) "Bypass Ready" else "Unset")
            add("PLAID_LIVE=" + if (secrets.plaidClientId != null && secrets.plaidSecret != null) "Configured" else "Unset")
            add("DEX_SWAP=" + if (secrets.zeroxApiKey != null) "0x + ParaSwap" else "ParaSwap Live")
            add("DEPLOY_CI=" + if (secrets.githubToken != null || secrets.deployToken != null || secrets.apiSecret != null) "Armed" else "Secrets Panel")
            add("PUBLIC_ORIGIN=" + (secrets.publicOrigin ?: "Default"))
        }.joinToString(" · ")

        return listOf(
            RuntimeDependencyDiagnostic(
                component = "Secrets & Endpoint Wiring",
                libraryOrApi = "Secrets Gradle Plugin 2.0.1 -> BuildConfig",
                statusLabel = if (configuredCount > 0) "$configuredCount Active" else "Public Live",
                detail = statusSummary,
                isHealthy = true
            )
        )
    }
}
