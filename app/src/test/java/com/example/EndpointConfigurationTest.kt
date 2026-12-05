package com.example

import com.example.core.EndpointConfiguration
import com.example.core.EndpointSecrets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EndpointConfigurationTest {

    private val configuredProvider = object : EndpointConfiguration.SecretProvider {
        override fun readRawSecrets(): EndpointSecrets = EndpointSecrets(
            magicApiKey = "sk_live_magic_12345",
            coingeckoApiKey = "CG-demo-67890",
            rpcEndpointApiKey = "rpc_secret_abc",
            publicOrigin = "https://proxy.example.com/"
        )
    }

    private val placeholderProvider = object : EndpointConfiguration.SecretProvider {
        override fun readRawSecrets(): EndpointSecrets = EndpointSecrets(
            magicApiKey = "MY_MAGIC_API_KEY",
            coingeckoApiKey = "MY_COINGECKO_API_KEY",
            rpcEndpointApiKey = "YOUR_RPC_KEY",
            publicOrigin = ""
        )
    }

    @Test
    fun placeholderSecretsAreRejectedSafely() {
        assertFalse(EndpointConfiguration.isConfiguredSecret(""))
        assertFalse(EndpointConfiguration.isConfiguredSecret("MY_MAGIC_API_KEY"))
        assertFalse(EndpointConfiguration.isConfiguredSecret("YOUR_API_KEY"))
        assertFalse(EndpointConfiguration.isConfiguredSecret("{{MAGIC_API_KEY}}"))
        assertTrue(EndpointConfiguration.isConfiguredSecret("sk_live_magic_12345"))

        val sanitized = EndpointConfiguration.currentSecrets(placeholderProvider)
        assertNull(sanitized.magicApiKey)
        assertNull(sanitized.coingeckoApiKey)
        assertNull(sanitized.rpcEndpointApiKey)
        assertNull(sanitized.publicOrigin)
    }

    @Test
    fun templateInterpolation_resolvesMagicAndRpcKeys() {
        val resolved = EndpointConfiguration.interpolateTemplate(
            rawValue = "https://rpc.example.com/v1/{{MAGIC_API_KEY}}?auth=\${RPC_ENDPOINT_API_KEY}",
            requireSecrets = true,
            provider = configuredProvider
        )
        assertEquals("https://rpc.example.com/v1/sk_live_magic_12345?auth=rpc_secret_abc", resolved)
    }

    @Test(expected = IllegalStateException::class)
    fun templateInterpolation_throwsWhenRequiredSecretIsUnconfigured() {
        EndpointConfiguration.interpolateTemplate(
            rawValue = "https://rpc.example.com/v1/{{MAGIC_API_KEY}}",
            requireSecrets = true,
            provider = placeholderProvider
        )
    }

    @Test
    fun normalizeRpcEndpointUrl_handlesIpv6AndMissingPorts() {
        assertEquals(
            "http://127.0.0.1:8332",
            EndpointConfiguration.normalizeRpcEndpointUrl("127.0.0.1", 8332, placeholderProvider)
        )
        assertEquals(
            "http://[::1]:8332",
            EndpointConfiguration.normalizeRpcEndpointUrl("http://[::1]", 8332, placeholderProvider)
        )
        assertEquals(
            "https://eth.example.com/v2/sk_live_magic_12345",
            EndpointConfiguration.normalizeRpcEndpointUrl(
                "https://eth.example.com/v2/{{MAGIC_API_KEY}}",
                8545,
                configuredProvider
            )
        )
    }

    @Test
    fun joinUrlAndPath_alwaysInsertsSlashSeparator() {
        assertEquals(
            "https://node.example.com/status",
            EndpointConfiguration.joinUrlAndPath("https://node.example.com/", "GET status")
        )
        assertEquals(
            "https://node.example.com/chains/main/blocks/head/header",
            EndpointConfiguration.joinUrlAndPath("https://node.example.com", "GET /chains/main/blocks/head/header")
        )
    }

    @Test
    fun resolveOracleEndpoints_tracksEnvironmentAndCoinGeckoHeader() {
        val mainnet = EndpointConfiguration.resolveOracleEndpoints("mainnet_local", configuredProvider)
        assertEquals("https://mempool.space/api/v1/fees/recommended", mainnet.mempoolFeesUrl)
        assertEquals("x-cg-demo-api-key", mainnet.coinGeckoHeaderName)
        assertEquals("CG-demo-67890", mainnet.coinGeckoHeaderValue)

        val multichain = EndpointConfiguration.resolveOracleEndpoints("multichain_public", placeholderProvider)
        assertEquals("https://mempool.space/api", multichain.explorerApiBase)
        assertNull(multichain.coinGeckoHeaderName)
    }

    @Test
    fun resolveEndpointHeaders_wiresMagicAndBearerAuthCorrectly() {
        val headers = EndpointConfiguration.resolveEndpointHeaders(
            endpointUrl = "https://api.magic.link/v1/admin",
            explicitAuthHeaderName = "Authorization",
            explicitAuthHeaderValue = "",
            isRpcEndpoint = false,
            includeMagicHeadersIfConfigured = true,
            provider = configuredProvider
        )
        assertEquals("Bearer sk_live_magic_12345", headers["Authorization"])
        assertEquals("sk_live_magic_12345", headers["X-Magic-API-Key"])
        assertEquals("sk_live_magic_12345", headers["X-Magic-Secret-Key"])
    }

    @Test
    fun resolveEndpointHeaders_wiresApiSecretForDeployWebhook() {
        val deployProvider = object : EndpointConfiguration.SecretProvider {
            override fun readRawSecrets(): EndpointSecrets = EndpointSecrets(
                publicOrigin = "https://deploy.example.com",
                apiSecret = "super_deploy_secret_xyz"
            )
        }
        val url = EndpointConfiguration.interpolateTemplate(
            rawValue = "{{PUBLIC_ORIGIN}}/api/deploy",
            requireSecrets = true,
            provider = deployProvider
        )
        assertEquals("https://deploy.example.com/api/deploy", url)
        val headers = EndpointConfiguration.resolveEndpointHeaders(
            endpointUrl = url,
            explicitAuthHeaderName = "Authorization",
            explicitAuthHeaderValue = "Bearer {{API_SECRET}}",
            provider = deployProvider
        )
        assertEquals("Bearer super_deploy_secret_xyz", headers["Authorization"])
    }

    @Test
    fun resolveRpcCredentials_enforcesSuperuserBypassOverAutopilotAndCustom() {
        val fullRpcProvider = object : EndpointConfiguration.SecretProvider {
            override fun readRawSecrets(): EndpointSecrets = EndpointSecrets(
                magicPublishableKey = "pk_live_abc",
                magicSecretKey = "sk_live_xyz",
                rpcUsername = "auto_user",
                rpcPassword = "auto_password",
                rpcEndpointApiKey = "auto_rpc_key",
                rpcSuperuser = "su_root",
                rpcSuperuserPassword = "su_secret_password",
                apiSecret = "su_bypass_bearer"
            )
        }

        val customResolved = EndpointConfiguration.resolveRpcCredentials(
            mode = com.example.core.RpcCredentialMode.CUSTOM,
            customUsername = "custom_alice",
            customPassword = "alice_pw",
            autopilotAutoAuth = false,
            autopilotOverrideEnabled = false,
            superuserBypassEnabled = false,
            provider = fullRpcProvider
        )
        assertEquals(com.example.core.RpcCredentialMode.CUSTOM, customResolved.appliedMode)
        assertEquals("custom_alice", customResolved.username)
        assertEquals("alice_pw", customResolved.password)
        assertFalse(customResolved.bypassHeaderInjected)

        val autopilotResolved = EndpointConfiguration.resolveRpcCredentials(
            mode = com.example.core.RpcCredentialMode.CUSTOM,
            customUsername = "custom_alice",
            customPassword = "alice_pw",
            autopilotAutoAuth = true,
            autopilotOverrideEnabled = true,
            superuserBypassEnabled = false,
            provider = fullRpcProvider
        )
        assertEquals(com.example.core.RpcCredentialMode.AUTOPILOT, autopilotResolved.appliedMode)
        assertEquals("auto_user", autopilotResolved.username)
        assertEquals("auto_password", autopilotResolved.password)
        assertEquals("X-API-Key", autopilotResolved.authHeaderName)
        assertEquals("auto_rpc_key", autopilotResolved.authHeaderValue)
        assertTrue(autopilotResolved.overrideApplied)

        val superuserResolved = EndpointConfiguration.resolveRpcCredentials(
            mode = com.example.core.RpcCredentialMode.AUTOPILOT,
            customUsername = "custom_alice",
            customPassword = "alice_pw",
            autopilotOverrideEnabled = true,
            superuserBypassEnabled = true,
            provider = fullRpcProvider
        )
        assertEquals(com.example.core.RpcCredentialMode.SUPERUSER, superuserResolved.appliedMode)
        assertEquals("su_root", superuserResolved.username)
        assertEquals("su_secret_password", superuserResolved.password)
        assertEquals("Authorization", superuserResolved.authHeaderName)
        assertEquals("Bearer su_bypass_bearer", superuserResolved.authHeaderValue)
        assertTrue(superuserResolved.bypassHeaderInjected)

        val magicHeaders = EndpointConfiguration.resolveEndpointHeaders(
            endpointUrl = "https://api.magic.link/v1/admin/client/get",
            provider = fullRpcProvider
        )
        assertEquals("pk_live_abc", magicHeaders["X-Magic-Publishable-Key"])
        assertEquals("sk_live_xyz", magicHeaders["X-Magic-Secret-Key"])
    }

    @Test
    fun githubAndDeployTokens_resolveInTemplatesAndSanitizePlaceholders() {
        val ciProvider = object : EndpointConfiguration.SecretProvider {
            override fun readRawSecrets(): EndpointSecrets = EndpointSecrets(
                githubToken = "ghp_synthetic_ci_token_001",
                deployToken = "deploy_synthetic_token_002"
            )
        }
        val resolved = EndpointConfiguration.interpolateTemplate(
            rawValue = "Bearer {{DEPLOY_TOKEN}} / gh={{GITHUB_TOKEN}}",
            requireSecrets = true,
            provider = ciProvider
        )
        assertEquals("Bearer deploy_synthetic_token_002 / gh=ghp_synthetic_ci_token_001", resolved)

        val unconfigured = EndpointConfiguration.currentSecrets(placeholderProvider)
        assertNull(unconfigured.githubToken)
        assertNull(unconfigured.deployToken)
    }

    @Test
    fun stripeKeys_injectBearerAuthAndRejectPlaceholders() {
        val stripeProvider = object : EndpointConfiguration.SecretProvider {
            override fun readRawSecrets(): EndpointSecrets = EndpointSecrets(
                stripeSecretKey = "sk_live_stripe_synthetic_001",
                stripePublishableKey = "pk_live_stripe_synthetic_002"
            )
        }
        val headers = EndpointConfiguration.resolveEndpointHeaders(
            endpointUrl = "https://api.stripe.com/v1/balance",
            provider = stripeProvider
        )
        assertEquals("Bearer sk_live_stripe_synthetic_001", headers["Authorization"])

        val placeholderStripe = object : EndpointConfiguration.SecretProvider {
            override fun readRawSecrets(): EndpointSecrets = EndpointSecrets(
                stripeSecretKey = "MY_STRIPE_SECRET_KEY",
                stripePublishableKey = "YOUR_STRIPE_PUBLISHABLE_KEY"
            )
        }
        val sanitized = EndpointConfiguration.currentSecrets(placeholderStripe)
        assertNull(sanitized.stripeSecretKey)
        assertNull(sanitized.stripePublishableKey)
    }

    @Test
    fun localhost8332Override_resolvesAutoCascadeCustomTargetAndForcedHeaders() {
        val originProvider = object : EndpointConfiguration.SecretProvider {
            override fun readRawSecrets(): EndpointSecrets = EndpointSecrets(
                publicOrigin = "https://node-gateway.example.com",
                rpcEndpointApiKey = "rpc_key_8332",
                apiSecret = "su_8332_secret"
            )
        }

        assertTrue(EndpointConfiguration.isLoopback8332Url("http://127.0.0.1:8332"))
        assertTrue(EndpointConfiguration.isLoopback8332Url("http://127.0.0.1:8332/wallet/vault"))
        assertFalse(EndpointConfiguration.isLoopback8332Url("https://ethereum-rpc.publicnode.com"))

        val autoCascade = EndpointConfiguration.resolveLoopback8332OverrideCandidates(
            primaryUrl = "http://127.0.0.1:8332/wallet/main",
            overrideEnabled = true,
            overrideTargetUrl = "",
            autoFallbackHostBridge = true,
            provider = originProvider
        )
        assertEquals(
            listOf(
                "http://127.0.0.1:8332/wallet/main",
                "http://10.0.2.2:8332/wallet/main",
                "https://node-gateway.example.com/wallet/main"
            ),
            autoCascade
        )

        val customFirst = EndpointConfiguration.resolveLoopback8332OverrideCandidates(
            primaryUrl = "http://127.0.0.1:8332",
            overrideEnabled = true,
            overrideTargetUrl = "{{PUBLIC_ORIGIN}}",
            autoFallbackHostBridge = true,
            provider = originProvider
        )
        assertEquals("https://node-gateway.example.com", customFirst.first())
        assertTrue(customFirst.contains("http://10.0.2.2:8332"))

        val disabled = EndpointConfiguration.resolveLoopback8332OverrideCandidates(
            primaryUrl = "http://127.0.0.1:8332",
            overrideEnabled = false,
            overrideTargetUrl = "http://10.0.2.2:8332",
            autoFallbackHostBridge = true,
            provider = originProvider
        )
        assertEquals(listOf("http://127.0.0.1:8332"), disabled)

        val forcedHeaders = EndpointConfiguration.resolveEndpointHeaders(
            endpointUrl = "http://127.0.0.1:8332",
            isRpcEndpoint = true,
            forceLoopback8332OverrideHeaders = true,
            provider = originProvider
        )
        assertEquals("127.0.0.1:8332", forcedHeaders["X-RPC-Override"])
        assertEquals("127.0.0.1:8332", forcedHeaders["X-Forwarded-Host"])
        assertEquals("http://127.0.0.1:8332", forcedHeaders["Origin"])
        assertEquals("Bearer su_8332_secret", forcedHeaders["Authorization"])
        assertEquals("rpc_key_8332", forcedHeaders["X-API-Key"])
    }

    @Test
    fun parseAuthorityAndPort_handlesSchemesPortsAndIpv6() {
        assertEquals("http://10.0.2.2" to 8332, EndpointConfiguration.parseAuthorityAndPort("10.0.2.2:8332", 8332))
        assertEquals("https://rpc.example.com" to 8443, EndpointConfiguration.parseAuthorityAndPort("https://rpc.example.com:8443/", 8332))
        assertEquals("https://node.example.com" to 443, EndpointConfiguration.parseAuthorityAndPort("https://node.example.com", 8332))
        assertEquals("http://[::1]" to 8332, EndpointConfiguration.parseAuthorityAndPort("[::1]:8332", 8332))
    }

    @Test
    fun resolveOverrideAndJumperCandidates_prioritizesJumperAndModifiedAddressAndInjectsHeaders() {
        val originProvider = object : EndpointConfiguration.SecretProvider {
            override fun readRawSecrets(): EndpointSecrets = EndpointSecrets(
                publicOrigin = "https://gateway.example.com",
                rpcEndpointApiKey = "rpc_key_jumper",
                apiSecret = "su_jumper_secret"
            )
        }

        val multiHop = EndpointConfiguration.resolveOverrideAndJumperCandidates(
            primaryUrl = "http://127.0.0.1:8332/wallet/ops",
            overrideEnabled = true,
            overrideTargetUrl = "https://direct-override.example.com",
            modifiedAddress = "192.168.1.55:8332",
            jumperServerUrl = "https://jumper.example.com:8443",
            jumperOverrideEnabled = true,
            autoFallbackHostBridge = true,
            provider = originProvider
        )
        assertEquals("https://jumper.example.com:8443/wallet/ops", multiHop[0])
        assertEquals("http://192.168.1.55:8332/wallet/ops", multiHop[1])
        assertEquals("https://direct-override.example.com/wallet/ops", multiHop[2])
        assertEquals("http://127.0.0.1:8332/wallet/ops", multiHop[3])
        assertTrue(multiHop.contains("http://10.0.2.2:8332/wallet/ops"))
        assertTrue(multiHop.contains("https://gateway.example.com/wallet/ops"))

        // Jumper/Modified routes apply even when primary is non-loopback
        val nonLoopbackModified = EndpointConfiguration.resolveOverrideAndJumperCandidates(
            primaryUrl = "https://ethereum-rpc.publicnode.com",
            overrideEnabled = false,
            modifiedAddress = "https://modified-eth.example.com",
            jumperServerUrl = "https://jumper.example.com",
            jumperOverrideEnabled = true,
            autoFallbackHostBridge = false,
            provider = originProvider
        )
        assertEquals(
            listOf(
                "https://jumper.example.com",
                "https://modified-eth.example.com",
                "https://ethereum-rpc.publicnode.com"
            ),
            nonLoopbackModified
        )

        val jumperHeaders = EndpointConfiguration.resolveEndpointHeaders(
            endpointUrl = "https://jumper.example.com",
            isRpcEndpoint = true,
            forceLoopback8332OverrideHeaders = true,
            modifiedAddress = "http://192.168.1.55:8332",
            jumperServerUrl = "https://jumper.example.com",
            originalTargetUrl = "http://127.0.0.1:8332",
            provider = originProvider
        )
        assertEquals("https://jumper.example.com", jumperHeaders["X-Jumper-Server"])
        assertEquals("http://127.0.0.1:8332", jumperHeaders["X-Target-Address"])
        assertEquals("127.0.0.1", jumperHeaders["X-Forwarded-For"])
        assertEquals("http://192.168.1.55:8332", jumperHeaders["X-Modified-Address"])
        assertEquals("http://192.168.1.55:8332", jumperHeaders["X-RPC-Override"])
    }
}

