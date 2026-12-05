package com.example

import com.example.core.EndpointConfiguration
import com.example.core.EndpointSecrets
import com.example.core.EnvironmentProfiles
import com.example.core.LiveIntegrationsBootstrap
import com.example.core.MagicProductionConfig
import com.example.core.wallet.WalletNetwork
import com.example.data.local.RelayEndpointEntity
import com.example.data.rpc.PlaidApiEnvironment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveIntegrationsBootstrapTest {

    @Test
    fun bootstrapIncludesAll19SecretBindingsMagicStripeDeFiBankRailsWebhooksAndProviders() {
        val fullProvider = object : EndpointConfiguration.SecretProvider {
            override fun readRawSecrets(): EndpointSecrets = EndpointSecrets(
                magicApiKey = "sk_live_magic_123",
                magicPublishableKey = "pk_live_magic_456",
                magicSecretKey = "sk_live_secret_789",
                coingeckoApiKey = "CG-live-123",
                rpcEndpointApiKey = "rpc_live_123",
                rpcUsername = "node_user",
                rpcPassword = "node_password",
                rpcSuperuser = "su_admin",
                rpcSuperuserPassword = "su_password_999",
                plaidClientId = "plaid_cid_123",
                plaidSecret = "plaid_sec_123",
                plaidAccessToken = "access-production-123",
                zeroxApiKey = "0x_live_123",
                stripeSecretKey = "sk_live_stripe_123",
                stripePublishableKey = "pk_live_stripe_456",
                publicOrigin = "https://api.example.com",
                apiSecret = "deploy_secret_123",
                githubToken = "ghp_test_workflow_token_123",
                deployToken = "deploy_ci_token_456"
            )
        }

        val bindings = LiveIntegrationsBootstrap.inspectSecretBindings(fullProvider)
        assertEquals(19, bindings.size)
        assertTrue(bindings.all { it.isConfigured })

        val magicStatus = MagicProductionConfig.inspectProductionReadiness(provider = fullProvider)
        assertEquals("PRODUCTION_LIVE", magicStatus.environment)
        assertTrue(magicStatus.strictProductionOnly)
        assertTrue(magicStatus.magicKeysReady)
        assertTrue(magicStatus.rpcSuperuserReady)
        assertTrue(magicStatus.rpcAutopilotReady)
        assertTrue(magicStatus.plaidProductionReady)
        assertTrue(magicStatus.stripeLiveReady)
        assertEquals(24, magicStatus.supportedFiatCount)
        assertEquals(19, magicStatus.configuredSecretsCount)

        val allLinks = LiveIntegrationsBootstrap.allConfiguredLinks(
            includeWebhooksIfOriginSet = true,
            provider = fullProvider
        )
        assertTrue(allLinks.any { it.id == "magic_admin_user" && it.endpointUrl.contains("api.magic.link") })
        assertTrue(allLinks.any { it.id == "plaid_live_institutions" && it.endpointUrl.contains("production.plaid.com") })
        assertTrue(allLinks.any { it.id == "plaid_live_auth_ach" && it.endpointUrl.contains("/auth/get") })
        assertTrue(allLinks.any { it.id == "stripe_live_balance" && it.endpointUrl.contains("api.stripe.com") })
        assertTrue(allLinks.any { it.id == "lifi_bridge_chains" && it.endpointUrl.contains("li.quest") })
        assertTrue(allLinks.any { it.id == "lido_staking_apr" && it.endpointUrl.contains("lido.fi") })
        assertTrue(allLinks.any { it.id == "okx_futures_ticker" && it.endpointUrl.contains("okx.com") })
        assertTrue(allLinks.any { it.id == "cloudflare_doh" && it.endpointUrl.contains("cloudflare-dns.com") })
        assertTrue(allLinks.any { it.id == "treasury_fiscal_data" && it.endpointUrl.contains("treasury.gov") })
        assertTrue(allLinks.any { it.id == "icann_authority" && it.endpointUrl.contains("icann.org") })
        assertTrue(allLinks.any { it.id == "provider_coinbase_spot" })
        assertTrue(allLinks.any { it.id == "provider_open_fx" })
        assertTrue(allLinks.any { it.id == "provider_paraswap_dex" })
        assertTrue(allLinks.any { it.id == "provider_zerox_dex" })
        assertTrue(allLinks.any { it.id == "webhook_plaid_events" && it.protocolType == "WEBHOOK" })
        assertTrue(allLinks.any { it.id == "webhook_deploy_app" && it.endpointUrl == "{{PUBLIC_ORIGIN}}/api/deploy" })
        assertTrue(allLinks.any { it.id == "btc_mempool_mainnet" })
        assertTrue(allLinks.any { it.id == "eth_mainnet_rpc" })
        assertTrue(allLinks.any { it.id == "xrp_mainnet_cluster" })
    }

    @Test
    fun environmentPresetsPlaidAndLegacyFilter_areStrictlyProduction() {
        assertEquals(1, PlaidApiEnvironment.entries.size)
        assertEquals(PlaidApiEnvironment.PRODUCTION, PlaidApiEnvironment.entries.first())
        assertEquals("https://production.plaid.com", PlaidApiEnvironment.PRODUCTION.baseUrl)

        assertEquals(3, EnvironmentProfiles.presets.size)
        assertTrue(EnvironmentProfiles.presets.none {
            it.id.contains("testnet", ignoreCase = true) ||
                it.id.contains("signet", ignoreCase = true) ||
                it.id.contains("regtest", ignoreCase = true) ||
                it.id.contains("sandbox", ignoreCase = true)
        })

        assertTrue(WalletNetwork.liveMainnets().all { it.isMainnet })
        assertFalse(WalletNetwork.liveMainnets().contains(WalletNetwork.BTC_TESTNET4))
        assertFalse(WalletNetwork.liveMainnets().contains(WalletNetwork.ETH_SEPOLIA))

        val legacyTestRelay = RelayEndpointEntity(
            name = "Old Testnet4 Relay",
            chainName = "Bitcoin",
            ticker = "tBTC",
            protocolType = "REST_GET",
            endpointUrl = "https://mempool.space/testnet4/api",
            probeMethod = "GET /",
            probeParamsJson = "[]"
        )
        assertTrue(LiveIntegrationsBootstrap.isLegacyTestConnector(legacyTestRelay))

        val liveMainnetRelay = RelayEndpointEntity(
            name = "Mempool Mainnet",
            chainName = "Bitcoin",
            ticker = "BTC",
            protocolType = "REST_GET",
            endpointUrl = "https://mempool.space/api",
            probeMethod = "GET /v1/fees/recommended",
            probeParamsJson = "[]"
        )
        assertFalse(LiveIntegrationsBootstrap.isLegacyTestConnector(liveMainnetRelay))
    }
}
