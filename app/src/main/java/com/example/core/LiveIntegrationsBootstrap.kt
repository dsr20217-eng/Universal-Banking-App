package com.example.core

import android.content.Context
import com.example.data.local.CoreLensRepository
import com.example.data.local.RelayEndpointEntity

data class SecretBindingStatus(
    val envKey: String,
    val buildConfigField: String,
    val category: String,
    val injectionTarget: String,
    val isConfigured: Boolean
)

data class LiveServiceLink(
    val id: String,
    val name: String,
    val category: String,
    val chainName: String,
    val ticker: String,
    val protocolType: String,
    val endpointUrl: String,
    val probeMethod: String,
    val probeParamsJson: String = "[]",
    val authHeaderName: String = "",
    val authHeaderValue: String = "",
    val customHeadersText: String = "",
    val timeoutMs: Int = 8000,
    val retryCount: Int = 2,
    val requiresPublicOrigin: Boolean = false,
    val requiresSecretsToProbe: Boolean = false
) {
    fun toRelayEndpointEntity(): RelayEndpointEntity = RelayEndpointEntity(
        name = name,
        chainName = chainName,
        ticker = ticker,
        protocolType = protocolType,
        endpointUrl = endpointUrl,
        probeMethod = probeMethod,
        probeParamsJson = probeParamsJson,
        routingTimeoutMs = timeoutMs,
        retryCount = retryCount,
        authHeaderName = authHeaderName,
        authHeaderValue = authHeaderValue,
        customHeadersText = customHeadersText
    )
}

data class LiveBootstrapResult(
    val environment: String,
    val purgedTestConnectors: Int,
    val addedConnectors: Int,
    val totalActiveConnectors: Int,
    val configuredSecretCount: Int,
    val totalSecretCount: Int
)

/**
 * Production-only bootstrap registry uniting Secrets Gradle Plugin BuildConfig bindings,
 * Magic APIs, Plaid Production & clearing bank rails, Webhooks, Service Providers (Coinbase,
 * Open FX, CoinGecko, ParaSwap, 0x, RDAP), and elemental multi-chain crypto network links.
 */
object LiveIntegrationsBootstrap {

    const val ASSET_FILE_NAME = "live_integrations_bootstrap.json"

    val magicApis: List<LiveServiceLink> = listOf(
        LiveServiceLink(
            id = "magic_admin_user",
            name = "Magic Admin Auth API",
            category = "Magic API",
            chainName = "Magic Auth",
            ticker = "MAGIC",
            protocolType = "REST_GET",
            endpointUrl = "https://api.magic.link/v1/admin/auth/user/get",
            probeMethod = "GET /",
            authHeaderName = "X-Magic-Secret-Key",
            authHeaderValue = "{{MAGIC_API_KEY}}",
            customHeadersText = "X-Magic-API-Key: {{MAGIC_API_KEY}}\nAuthorization: Bearer {{MAGIC_API_KEY}}",
            requiresSecretsToProbe = true
        ),
        LiveServiceLink(
            id = "magic_client_metadata",
            name = "Magic Client Config API",
            category = "Magic API",
            chainName = "Magic Auth",
            ticker = "MAGIC",
            protocolType = "REST_GET",
            endpointUrl = "https://api.magic.link/v1/admin/client/get",
            probeMethod = "GET /",
            authHeaderName = "X-Magic-API-Key",
            authHeaderValue = "{{MAGIC_API_KEY}}",
            customHeadersText = "X-Magic-Secret-Key: {{MAGIC_API_KEY}}",
            requiresSecretsToProbe = true
        ),
        LiveServiceLink(
            id = "magic_evm_gateway",
            name = "Magic Authenticated EVM Relay",
            category = "Magic API",
            chainName = "Ethereum",
            ticker = "ETH",
            protocolType = "JSON_RPC",
            endpointUrl = "https://ethereum-rpc.publicnode.com",
            probeMethod = "eth_chainId",
            probeParamsJson = "[]",
            authHeaderName = "X-Magic-API-Key",
            authHeaderValue = "{{MAGIC_API_KEY}}",
            customHeadersText = "X-API-Key: {{RPC_ENDPOINT_API_KEY}}"
        )
    )

    val bankRails: List<LiveServiceLink> = listOf(
        LiveServiceLink(
            id = "plaid_live_institutions",
            name = "Plaid Production Banking API",
            category = "Bank Rail (Plaid Live)",
            chainName = "Plaid Production",
            ticker = "FIAT",
            protocolType = "REST_POST",
            endpointUrl = "https://production.plaid.com/institutions/get",
            probeMethod = "POST /institutions/get",
            probeParamsJson = "{\"client_id\":\"{{PLAID_CLIENT_ID}}\",\"secret\":\"{{PLAID_SECRET}}\",\"count\":10,\"offset\":0,\"country_codes\":[\"US\",\"GB\",\"CA\"]}",
            timeoutMs = 10000,
            retryCount = 1,
            requiresSecretsToProbe = true
        ),
        LiveServiceLink(
            id = "plaid_live_auth_ach",
            name = "Plaid Production ACH & Balances",
            category = "Bank Rail (ACH / Fedwire)",
            chainName = "Plaid Production",
            ticker = "USD",
            protocolType = "REST_POST",
            endpointUrl = "https://production.plaid.com/auth/get",
            probeMethod = "POST /auth/get",
            probeParamsJson = "{\"client_id\":\"{{PLAID_CLIENT_ID}}\",\"secret\":\"{{PLAID_SECRET}}\",\"access_token\":\"{{PLAID_ACCESS_TOKEN}}\"}",
            timeoutMs = 10000,
            retryCount = 1,
            requiresSecretsToProbe = true
        )
    )

    val webhooks: List<LiveServiceLink> = listOf(
        LiveServiceLink(
            id = "webhook_plaid_events",
            name = "Plaid Bank & ACH Webhook",
            category = "Webhook",
            chainName = "Plaid Production",
            ticker = "HOOK",
            protocolType = "WEBHOOK",
            endpointUrl = "{{PUBLIC_ORIGIN}}/webhooks/plaid",
            probeMethod = "POST /webhooks/plaid",
            authHeaderName = "Authorization",
            authHeaderValue = "Bearer {{MAGIC_API_KEY}}",
            requiresPublicOrigin = true
        ),
        LiveServiceLink(
            id = "webhook_tx_settlement",
            name = "On-Chain Settlement Webhook",
            category = "Webhook",
            chainName = "Multi-Chain",
            ticker = "HOOK",
            protocolType = "WEBHOOK",
            endpointUrl = "{{PUBLIC_ORIGIN}}/webhooks/tx-settlement",
            probeMethod = "POST /webhooks/tx-settlement",
            authHeaderName = "X-Magic-API-Key",
            authHeaderValue = "{{MAGIC_API_KEY}}",
            requiresPublicOrigin = true
        ),
        LiveServiceLink(
            id = "webhook_swap_fill",
            name = "DEX & Coinbase Execution Webhook",
            category = "Webhook",
            chainName = "Swap & Trade",
            ticker = "HOOK",
            protocolType = "WEBHOOK",
            endpointUrl = "{{PUBLIC_ORIGIN}}/webhooks/swap-fill",
            probeMethod = "POST /webhooks/swap-fill",
            authHeaderName = "X-API-Key",
            authHeaderValue = "{{RPC_ENDPOINT_API_KEY}}",
            requiresPublicOrigin = true
        ),
        LiveServiceLink(
            id = "webhook_deploy_app",
            name = "Protected Deploy Webhook API",
            category = "Webhook",
            chainName = "Deploy API",
            ticker = "API",
            protocolType = "WEBHOOK",
            endpointUrl = "{{PUBLIC_ORIGIN}}/api/deploy",
            probeMethod = "POST /api/deploy",
            authHeaderName = "Authorization",
            authHeaderValue = "Bearer {{API_SECRET}}",
            requiresPublicOrigin = true,
            requiresSecretsToProbe = true
        )
    )

    val serviceProviders: List<LiveServiceLink> = listOf(
        LiveServiceLink(
            id = "provider_coinbase_spot",
            name = "Coinbase Live Spot Oracle",
            category = "Service Provider (Exchange)",
            chainName = "Coinbase Exchange",
            ticker = "FX",
            protocolType = "REST_GET",
            endpointUrl = "https://api.coinbase.com/v2/prices/BTC-USD/spot",
            probeMethod = "GET /"
        ),
        LiveServiceLink(
            id = "provider_open_fx",
            name = "Open Exchange Rates Live FX",
            category = "Service Provider (24 Fiats)",
            chainName = "Global Fiat FX",
            ticker = "USD",
            protocolType = "REST_GET",
            endpointUrl = "https://open.er-api.com/v6/latest/USD",
            probeMethod = "GET /"
        ),
        LiveServiceLink(
            id = "provider_coingecko",
            name = "CoinGecko Live Markets Oracle",
            category = "Service Provider (Oracle)",
            chainName = "CoinGecko",
            ticker = "MKT",
            protocolType = "REST_GET",
            endpointUrl = "https://api.coingecko.com/api/v3/ping",
            probeMethod = "GET /",
            authHeaderName = "x-cg-demo-api-key",
            authHeaderValue = "{{COINGECKO_API_KEY}}"
        ),
        LiveServiceLink(
            id = "provider_paraswap_dex",
            name = "ParaSwap v5 Live DEX Router",
            category = "Service Provider (DEX)",
            chainName = "Ethereum DEX",
            ticker = "SWAP",
            protocolType = "REST_GET",
            endpointUrl = "https://apiv5.paraswap.io/tokens/1",
            probeMethod = "GET /"
        ),
        LiveServiceLink(
            id = "provider_zerox_dex",
            name = "0x Swap v2 Live DEX API",
            category = "Service Provider (DEX)",
            chainName = "0x Protocol",
            ticker = "ZRX",
            protocolType = "REST_GET",
            endpointUrl = "https://api.0x.org/sources?chainId=1",
            probeMethod = "GET /",
            authHeaderName = "0x-api-key",
            authHeaderValue = "{{ZEROX_API_KEY}}",
            requiresSecretsToProbe = true
        ),
        LiveServiceLink(
            id = "provider_rdap",
            name = "RDAP Authority Registry",
            category = "Service Provider (Registry)",
            chainName = "RDAP",
            ticker = "DNS",
            protocolType = "REST_GET",
            endpointUrl = "https://rdap.org/domain/bitcoin.org",
            probeMethod = "GET /"
        ),
        LiveServiceLink(
            id = "stripe_live_balance",
            name = "Stripe Live Settlement API",
            category = "Payment Rail (Stripe Live)",
            chainName = "Stripe Live",
            ticker = "USD",
            protocolType = "REST_GET",
            endpointUrl = "https://api.stripe.com/v1/balance",
            probeMethod = "GET /",
            authHeaderName = "Authorization",
            authHeaderValue = "Bearer {{STRIPE_SECRET_KEY}}",
            requiresSecretsToProbe = true
        ),
        LiveServiceLink(
            id = "lifi_bridge_chains",
            name = "LI.FI Cross-Chain Bridge Router",
            category = "Service Provider (Bridge)",
            chainName = "Multi-Chain Bridge",
            ticker = "BRIDGE",
            protocolType = "REST_GET",
            endpointUrl = "https://li.quest/v1/chains",
            probeMethod = "GET /"
        ),
        LiveServiceLink(
            id = "lido_staking_apr",
            name = "Lido Ethereum Staking Oracle",
            category = "Service Provider (Staking)",
            chainName = "Ethereum Staking",
            ticker = "stETH",
            protocolType = "REST_GET",
            endpointUrl = "https://eth-api.lido.fi/v1/protocol/steth/apr/sma",
            probeMethod = "GET /"
        ),
        LiveServiceLink(
            id = "okx_futures_ticker",
            name = "OKX Perpetual Futures Feed",
            category = "Service Provider (Futures)",
            chainName = "Perpetuals",
            ticker = "PERP",
            protocolType = "REST_GET",
            endpointUrl = "https://www.okx.com/api/v5/market/ticker?instId=BTC-USD-SWAP",
            probeMethod = "GET /"
        ),
        LiveServiceLink(
            id = "cloudflare_doh",
            name = "Cloudflare DoH Authority Probe",
            category = "Internet Infrastructure",
            chainName = "Cloudflare DNS",
            ticker = "DNS",
            protocolType = "REST_GET",
            endpointUrl = "https://cloudflare-dns.com/dns-query?name=icann.org&type=A",
            probeMethod = "GET /",
            customHeadersText = "Accept: application/dns-json"
        ),
        LiveServiceLink(
            id = "treasury_fiscal_data",
            name = "US Treasury Fiscal Data Feed",
            category = "Public Authority Data",
            chainName = "Public Fiscal API",
            ticker = "TREAS",
            protocolType = "REST_GET",
            endpointUrl = "https://api.fiscaldata.treasury.gov/services/api/fiscal_service/v2/accounting/od/avg_interest_rates?page[size]=1",
            probeMethod = "GET /"
        ),
        LiveServiceLink(
            id = "icann_authority",
            name = "ICANN Root Authority Portal",
            category = "Internet Infrastructure",
            chainName = "ICANN",
            ticker = "ROOT",
            protocolType = "REST_GET",
            endpointUrl = "https://www.icann.org",
            probeMethod = "GET /"
        )
    )

    val elementalCryptoLinks: List<LiveServiceLink> = listOf(
        LiveServiceLink(
            id = "btc_mempool_mainnet",
            name = "Mempool.space Bitcoin Mainnet",
            category = "Elemental Crypto Relay",
            chainName = "Bitcoin",
            ticker = "BTC",
            protocolType = "REST_GET",
            endpointUrl = "https://mempool.space/api",
            probeMethod = "GET /v1/fees/recommended"
        ),
        LiveServiceLink(
            id = "btc_core_local_mainnet",
            name = "Bitcoin Core Local Mainnet RPC",
            category = "Elemental Crypto Relay",
            chainName = "Bitcoin",
            ticker = "BTC",
            protocolType = "JSON_RPC",
            endpointUrl = "http://127.0.0.1:8332",
            probeMethod = "getblockchaininfo",
            timeoutMs = 5000,
            retryCount = 1
        ),
        LiveServiceLink(
            id = "eth_mainnet_rpc",
            name = "Ethereum Mainnet Live RPC",
            category = "Elemental Crypto Relay",
            chainName = "Ethereum",
            ticker = "ETH",
            protocolType = "JSON_RPC",
            endpointUrl = "https://ethereum-rpc.publicnode.com",
            probeMethod = "eth_blockNumber"
        ),
        LiveServiceLink(
            id = "polygon_mainnet_rpc",
            name = "Polygon PoS Mainnet Live RPC",
            category = "Elemental Crypto Relay",
            chainName = "Polygon",
            ticker = "MATIC",
            protocolType = "JSON_RPC",
            endpointUrl = "https://polygon-bor-rpc.publicnode.com",
            probeMethod = "eth_blockNumber"
        ),
        LiveServiceLink(
            id = "arbitrum_mainnet_rpc",
            name = "Arbitrum One Mainnet Live RPC",
            category = "Elemental Crypto Relay",
            chainName = "Arbitrum",
            ticker = "ETH",
            protocolType = "JSON_RPC",
            endpointUrl = "https://arbitrum-one-rpc.publicnode.com",
            probeMethod = "eth_blockNumber"
        ),
        LiveServiceLink(
            id = "base_mainnet_rpc",
            name = "Base Mainnet Live RPC",
            category = "Elemental Crypto Relay",
            chainName = "Base",
            ticker = "ETH",
            protocolType = "JSON_RPC",
            endpointUrl = "https://base-rpc.publicnode.com",
            probeMethod = "eth_blockNumber"
        ),
        LiveServiceLink(
            id = "bsc_mainnet_rpc",
            name = "BNB Smart Chain Mainnet RPC",
            category = "Elemental Crypto Relay",
            chainName = "BNB Chain",
            ticker = "BNB",
            protocolType = "JSON_RPC",
            endpointUrl = "https://bsc-rpc.publicnode.com",
            probeMethod = "eth_blockNumber"
        ),
        LiveServiceLink(
            id = "avax_mainnet_rpc",
            name = "Avalanche C-Chain Mainnet RPC",
            category = "Elemental Crypto Relay",
            chainName = "Avalanche",
            ticker = "AVAX",
            protocolType = "JSON_RPC",
            endpointUrl = "https://avalanche-c-chain-rpc.publicnode.com",
            probeMethod = "eth_blockNumber"
        ),
        LiveServiceLink(
            id = "ltc_mainnet_explorer",
            name = "Litecoin.space Mainnet Explorer",
            category = "Elemental Crypto Relay",
            chainName = "Litecoin",
            ticker = "LTC",
            protocolType = "REST_GET",
            endpointUrl = "https://litecoinspace.org/api",
            probeMethod = "GET /v1/fees/recommended"
        ),
        LiveServiceLink(
            id = "doge_mainnet_explorer",
            name = "Dogecoin BlockCypher Mainnet",
            category = "Elemental Crypto Relay",
            chainName = "Dogecoin",
            ticker = "DOGE",
            protocolType = "REST_GET",
            endpointUrl = "https://api.blockcypher.com/v1/doge/main",
            probeMethod = "GET /",
            retryCount = 1
        ),
        LiveServiceLink(
            id = "sol_mainnet_rpc",
            name = "Solana Mainnet-Beta Live RPC",
            category = "Elemental Crypto Relay",
            chainName = "Solana",
            ticker = "SOL",
            protocolType = "JSON_RPC",
            endpointUrl = "https://api.mainnet-beta.solana.com",
            probeMethod = "getHealth"
        ),
        LiveServiceLink(
            id = "xrp_mainnet_cluster",
            name = "XRP Ledger Mainnet Cluster",
            category = "Elemental Crypto Relay",
            chainName = "XRP Ledger",
            ticker = "XRP",
            protocolType = "JSON_RPC",
            endpointUrl = "https://xrplcluster.com",
            probeMethod = "server_info",
            probeParamsJson = "[{}]",
            retryCount = 1
        )
    )

    fun allConfiguredLinks(
        includeWebhooksIfOriginSet: Boolean = true,
        provider: EndpointConfiguration.SecretProvider? = null
    ): List<LiveServiceLink> {
        val secrets = if (provider != null) {
            EndpointConfiguration.currentSecrets(provider)
        } else {
            EndpointConfiguration.currentSecrets()
        }
        val includeHooks = includeWebhooksIfOriginSet && secrets.publicOrigin != null
        return buildList {
            addAll(elementalCryptoLinks)
            addAll(magicApis)
            addAll(bankRails)
            addAll(serviceProviders)
            if (includeHooks) {
                addAll(webhooks)
            }
        }
    }

    fun inspectSecretBindings(
        provider: EndpointConfiguration.SecretProvider? = null
    ): List<SecretBindingStatus> {
        val secrets = if (provider != null) {
            EndpointConfiguration.currentSecrets(provider)
        } else {
            EndpointConfiguration.currentSecrets()
        }
        return listOf(
            SecretBindingStatus("MAGIC_API_KEY", "BuildConfig.MAGIC_API_KEY", "Magic API & Relay", "X-Magic-API-Key / Bearer", secrets.magicApiKey != null),
            SecretBindingStatus("MAGIC_PUBLISHABLE_KEY", "BuildConfig.MAGIC_PUBLISHABLE_KEY", "Magic Publishable SDK", "X-Magic-Publishable-Key", secrets.magicPublishableKey != null),
            SecretBindingStatus("MAGIC_SECRET_KEY", "BuildConfig.MAGIC_SECRET_KEY", "Magic Admin Secret", "X-Magic-Secret-Key / Bearer", secrets.magicSecretKey != null),
            SecretBindingStatus("COINGECKO_API_KEY", "BuildConfig.COINGECKO_API_KEY", "Market Oracle", "x-cg-demo/pro-api-key", secrets.coingeckoApiKey != null),
            SecretBindingStatus("RPC_ENDPOINT_API_KEY", "BuildConfig.RPC_ENDPOINT_API_KEY", "Cloud RPC", "X-API-Key / Bearer", secrets.rpcEndpointApiKey != null),
            SecretBindingStatus("RPC_USERNAME", "BuildConfig.RPC_USERNAME", "Node Autopilot Auth", "Authorization: Basic", secrets.rpcUsername != null),
            SecretBindingStatus("RPC_PASSWORD", "BuildConfig.RPC_PASSWORD", "Node Autopilot Auth", "Authorization: Basic", secrets.rpcPassword != null),
            SecretBindingStatus("RPC_SUPERUSER", "BuildConfig.RPC_SUPERUSER", "Superuser RPC Login", "Superuser Override BasicAuth", secrets.rpcSuperuser != null),
            SecretBindingStatus("RPC_SUPERUSER_PASSWORD", "BuildConfig.RPC_SUPERUSER_PASSWORD", "Superuser RPC Password", "Superuser Override BasicAuth", secrets.rpcSuperuserPassword != null),
            SecretBindingStatus("PLAID_CLIENT_ID", "BuildConfig.PLAID_CLIENT_ID", "Live Bank Rails", "Plaid Production client_id", secrets.plaidClientId != null),
            SecretBindingStatus("PLAID_SECRET", "BuildConfig.PLAID_SECRET", "Live Bank Rails", "Plaid Production secret", secrets.plaidSecret != null),
            SecretBindingStatus("PLAID_ACCESS_TOKEN", "BuildConfig.PLAID_ACCESS_TOKEN", "Live Bank Item", "Plaid access_token", secrets.plaidAccessToken != null),
            SecretBindingStatus("ZEROX_API_KEY", "BuildConfig.ZEROX_API_KEY", "DEX Swap v2", "0x-api-key header", secrets.zeroxApiKey != null),
            SecretBindingStatus("PUBLIC_ORIGIN", "BuildConfig.PUBLIC_ORIGIN", "Webhooks & Proxy", "{{PUBLIC_ORIGIN}}/webhooks/*", secrets.publicOrigin != null),
            SecretBindingStatus("API_SECRET", "BuildConfig.API_SECRET", "Deploy & Superuser Bypass", "Authorization: Bearer {{API_SECRET}}", secrets.apiSecret != null),
            SecretBindingStatus("GITHUB_TOKEN", "BuildConfig.GITHUB_TOKEN", "GitHub Actions CI/CD", "Workflow Dispatch & Artifact Sync", secrets.githubToken != null),
            SecretBindingStatus("DEPLOY_TOKEN", "BuildConfig.DEPLOY_TOKEN", "Deploy Automation", "Protected Deploy Bearer Auth", secrets.deployToken != null),
            SecretBindingStatus("STRIPE_SECRET_KEY", "BuildConfig.STRIPE_SECRET_KEY", "Stripe Live Payment Rail", "Authorization: Bearer {{STRIPE_SECRET_KEY}}", secrets.stripeSecretKey != null),
            SecretBindingStatus("STRIPE_PUBLISHABLE_KEY", "BuildConfig.STRIPE_PUBLISHABLE_KEY", "Stripe Publishable Client", "Stripe Client Tokenization", secrets.stripePublishableKey != null)
        )
    }

    fun readAssetManifestOrNull(context: Context): String? = runCatching {
        context.assets.open(ASSET_FILE_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }.getOrNull()

    fun isLegacyTestConnector(entity: RelayEndpointEntity): Boolean {
        val url = entity.endpointUrl.lowercase()
        val name = entity.name.lowercase()
        return url.contains("sandbox.plaid.com") ||
            url.contains("testnet") ||
            url.contains("signet") ||
            url.contains("sepolia") ||
            url.contains(":18443") ||
            url.contains(":48332") ||
            url.contains(":38332") ||
            name.contains("sandbox") ||
            name.contains("regtest")
    }

    suspend fun bootstrapIntoRepository(
        repository: CoreLensRepository,
        context: Context? = null
    ): LiveBootstrapResult {
        if (context != null) {
            // Ensure bootstrap and magic production config manifests are readable at startup
            readAssetManifestOrNull(context)
            MagicProductionConfig.inspectProductionReadiness(context)
        }
        val existing = repository.getRelaysSnapshot()
        var purged = 0
        existing.forEach { relay ->
            if (isLegacyTestConnector(relay)) {
                repository.deleteRelay(relay.id)
                purged++
            }
        }

        val currentAfterPurge = if (purged > 0) repository.getRelaysSnapshot() else existing
        val linksToSeed = allConfiguredLinks(includeWebhooksIfOriginSet = true)
        var added = 0
        linksToSeed.forEach { link ->
            val exists = currentAfterPurge.any {
                it.endpointUrl.equals(link.endpointUrl, ignoreCase = true) &&
                    it.probeMethod.equals(link.probeMethod, ignoreCase = true)
            }
            if (!exists) {
                repository.saveRelay(link.toRelayEndpointEntity().copy(updatedAt = System.currentTimeMillis()))
                added++
            }
        }

        // Also seed any extra connectors customized in autopilot_rpc_config.json
        val autopilotConnectors = if (context != null) {
            AutopilotConfigManager.loadFromAssets(context).getOrElse { AutopilotConfigManager.loadDefaultConfig() }.connectors
        } else {
            AutopilotConfigManager.loadDefaultConfig().connectors
        }
        val latest = if (added > 0) repository.getRelaysSnapshot() else currentAfterPurge
        autopilotConnectors.forEach { spec ->
            if (!isLegacyTestConnector(spec)) {
                val exists = latest.any {
                    it.endpointUrl.equals(spec.endpointUrl, ignoreCase = true) &&
                        it.probeMethod.equals(spec.probeMethod, ignoreCase = true)
                }
                if (!exists) {
                    repository.saveRelay(spec.copy(updatedAt = System.currentTimeMillis()))
                    added++
                }
            }
        }

        val bindings = inspectSecretBindings()
        return LiveBootstrapResult(
            environment = "PRODUCTION_LIVE",
            purgedTestConnectors = purged,
            addedConnectors = added,
            totalActiveConnectors = repository.getRelaysSnapshot().size,
            configuredSecretCount = bindings.count { it.isConfigured },
            totalSecretCount = bindings.size
        )
    }
}
