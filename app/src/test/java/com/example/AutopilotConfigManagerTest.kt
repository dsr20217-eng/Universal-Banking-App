package com.example

import com.example.core.AddressValidator
import com.example.core.AutopilotConfigManager
import com.example.core.EndpointConfiguration
import com.example.core.EndpointSecrets
import com.example.core.FinancialUnit
import com.example.core.FinancialUnitConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class AutopilotConfigManagerTest {

    @Test
    fun loadDefaultConfig_containsScriptsAndConnectors() {
        val config = AutopilotConfigManager.loadDefaultConfig()
        assertEquals("2.0", config.schemaVersion)
        assertEquals("CoreLens-Live-Mainnet-Autopilot", config.autopilotProfile)
        assertEquals("http://127.0.0.1", config.nodeRpc.hostUrl)
        assertEquals(8332, config.nodeRpc.port)
        assertTrue(config.nodeRpc.useSecretsAuthFallback)
        assertEquals(10, config.scripts.size)
        assertEquals(15, config.connectors.size)
        assertTrue(config.scripts.any { it.id == "btc_blockchain_info" })
        assertTrue(config.scripts.any { it.id == "btc_node_addresses" })
        assertTrue(config.scripts.any { it.id == "evm_gas_price" })
        assertTrue(config.scripts.any { it.id == "plaid_live_institutions" })
        assertTrue(config.connectors.any { it.endpointUrl.contains("production.plaid.com") })
        assertTrue(config.connectors.any { it.endpointUrl.contains("mempool.space") })
        assertTrue(config.connectors.any { it.endpointUrl.contains("xrplcluster.com") })
        assertTrue(config.connectors.any { it.endpointUrl.contains("api.coinbase.com") })
        assertTrue(config.connectors.any { it.endpointUrl.contains("open.er-api.com") })
        assertTrue(config.connectors.any { it.endpointUrl == "http://127.0.0.1:8332" })
    }

    @Test
    fun parseJson_parsesCustomScriptsAndConnectors() {
        val customJson = """
            {
              "schemaVersion": "1.1",
              "autopilotProfile": "Custom-Lab-Profile",
              "nodeRpc": {
                "environmentId": "regtest_local",
                "hostUrl": "http://10.0.2.2",
                "port": 18443,
                "chainId": "regtest",
                "useSecretsAuthFallback": true
              },
              "preconfiguredScripts": [
                {
                  "id": "custom_fee",
                  "title": "Smart Fee 2",
                  "ecosystem": "Bitcoin Core",
                  "protocolType": "JSON_RPC",
                  "method": "estimatesmartfee",
                  "paramsJson": "[2]"
                }
              ],
              "autopilotConnectors": [
                {
                  "name": "Local Regtest Relay",
                  "chainName": "Bitcoin Regtest",
                  "ticker": "rBTC",
                  "protocolType": "JSON_RPC",
                  "endpointUrl": "http://127.0.0.1:18443",
                  "probeMethod": "getblockchaininfo",
                  "probeParamsJson": "[]"
                }
              ]
            }
        """.trimIndent()

        val parsed = AutopilotConfigManager.parseJson(customJson).getOrThrow()
        assertEquals("Custom-Lab-Profile", parsed.autopilotProfile)
        assertEquals("regtest_local", parsed.nodeRpc.environmentId)
        assertEquals(18443, parsed.nodeRpc.port)
        assertEquals(1, parsed.scripts.size)
        assertEquals("estimatesmartfee", parsed.scripts.first().method)
        assertEquals(1, parsed.connectors.size)
        assertEquals("Local Regtest Relay", parsed.connectors.first().name)
    }

    @Test
    fun parseJson_rejectsMalformedJson() {
        val result = AutopilotConfigManager.parseJson("{not valid json")
        assertTrue(result.isFailure)
    }

    @Test
    fun endpointConfiguration_resolvesRpcCredentialsAndPlaidSecrets() {
        val provider = object : EndpointConfiguration.SecretProvider {
            override fun readRawSecrets(): EndpointSecrets = EndpointSecrets(
                rpcUsername = "core_rpc_user",
                rpcPassword = "core_rpc_pass_xyz",
                plaidClientId = "plaid_client_test",
                plaidSecret = "plaid_secret_test"
            )
        }

        val (user, pass) = EndpointConfiguration.defaultRpcCredentials(provider)
        assertEquals("core_rpc_user", user)
        assertEquals("core_rpc_pass_xyz", pass)

        val plaidBody = EndpointConfiguration.interpolateTemplate(
            rawValue = "{\"client_id\":\"{{PLAID_CLIENT_ID}}\",\"secret\":\"{{PLAID_SECRET}}\"}",
            requireSecrets = true,
            provider = provider
        )
        assertEquals("{\"client_id\":\"plaid_client_test\",\"secret\":\"plaid_secret_test\"}", plaidBody)
    }

    @Test
    fun liveMainnetProfile_passesMainnetValidationAndLosslessConverter() {
        val mainnetAddress = "bc1qcr8te4kr609gcawutmrza0j4xv80jy8z306fyu"
        val validation = AddressValidator.validatePublicAddress(mainnetAddress, "Bitcoin Mainnet")
        assertTrue(validation.valid)
        assertTrue(validation.canQueryMempoolMainnet)
        assertFalse(validation.canQueryMempoolTestnet4)

        val sats = FinancialUnitConverter.btcToSatoshis(BigDecimal("21000000.00000000"))
        assertEquals(BigDecimal("2100000000000000"), sats)

        val roundTrip = FinancialUnitConverter.convertAll(
            amountInput = "1.25",
            from = FinancialUnit.BTC,
            to = FinancialUnit.SATOSHI,
            preferredFiatCode = "USD",
            btcPriceUsd = 95000.0,
            fxRatesPerUsd = FinancialUnitConverter.defaultFxRates
        ).getOrThrow()
        assertEquals("125000000", roundTrip.targetValue.stripTrailingZeros().toPlainString())
    }

    @Test
    fun withUpdatedNodeRpc_andSanitizedExportReport_preserveTemplatesAndRedactLiterals() {
        val base = AutopilotConfigManager.loadDefaultConfig()
        val updated = AutopilotConfigManager.withUpdatedNodeRpc(
            base,
            base.nodeRpc.copy(
                hostUrl = "https://custom-rpc.example.com",
                port = 8545,
                chainId = "main",
                authHeaderName = "Authorization",
                authHeaderValue = "Bearer raw_token_do_not_leak",
                customHeadersText = "X-Api: {{API_SECRET}}"
            )
        )
        assertEquals("https://custom-rpc.example.com", updated.nodeRpc.hostUrl)
        assertEquals(8545, updated.nodeRpc.port)
        val reparsed = AutopilotConfigManager.parseJson(updated.rawJson).getOrThrow()
        assertEquals("https://custom-rpc.example.com", reparsed.nodeRpc.hostUrl)
        assertEquals("Authorization", reparsed.nodeRpc.authHeaderName)

        val report = AutopilotConfigManager.buildSanitizedConfigExportReport(
            config = updated,
            activeHostUrl = updated.nodeRpc.hostUrl,
            activePort = updated.nodeRpc.port,
            activeChainId = updated.nodeRpc.chainId,
            activeEnvironmentId = updated.nodeRpc.environmentId,
            autopilotAutoAuth = updated.nodeRpc.useSecretsAuthFallback,
            customAuthHeaderName = updated.nodeRpc.authHeaderName,
            customAuthHeaderValue = updated.nodeRpc.authHeaderValue,
            customHeadersText = updated.nodeRpc.customHeadersText
        )
        assertTrue(report.contains("genisisexodusleviticus@gmail.com"))
        assertTrue(report.contains("{{API_SECRET}}"))
        assertTrue(report.contains("<REDACTED_LITERAL_TOKEN>"))
        assertFalse(report.contains("raw_token_do_not_leak"))
        assertTrue(report.contains("RPC User Auth Profiles"))
    }

    @Test
    fun rpcUsersAndSuperuserBypass_persistAndRedactLiteralPasswords() {
        val base = AutopilotConfigManager.loadDefaultConfig()
        assertEquals(3, base.rpcUsers.size)
        assertTrue(base.rpcUsers.any { it.role == com.example.core.RpcCredentialMode.CUSTOM })
        assertTrue(base.rpcUsers.any { it.role == com.example.core.RpcCredentialMode.AUTOPILOT })
        assertTrue(base.rpcUsers.any { it.role == com.example.core.RpcCredentialMode.SUPERUSER && it.allowBypass })

        val updatedUsers = base.rpcUsers + com.example.core.RpcUserCredentialSpec(
            id = "custom_treasury",
            label = "Treasury Signer",
            role = com.example.core.RpcCredentialMode.CUSTOM,
            username = "treasury_ops",
            passwordTemplate = "literal_secret_pass_42",
            authHeaderName = "X-API-Key",
            authHeaderValueTemplate = "literal_header_99",
            allowBypass = false
        )
        val updated = AutopilotConfigManager.withUpdatedNodeRpcAndUsers(
            config = base,
            nodeRpc = base.nodeRpc.copy(
                activeUserId = "custom_treasury",
                authMode = com.example.core.RpcCredentialMode.SUPERUSER,
                autopilotOverride = true,
                superuserBypass = true
            ),
            rpcUsers = updatedUsers
        )
        val reparsed = AutopilotConfigManager.parseJson(updated.rawJson).getOrThrow()
        assertEquals(4, reparsed.rpcUsers.size)
        assertEquals("custom_treasury", reparsed.nodeRpc.activeUserId)
        assertEquals(com.example.core.RpcCredentialMode.SUPERUSER, reparsed.nodeRpc.authMode)
        assertTrue(reparsed.nodeRpc.superuserBypass)

        val redactedJson = AutopilotConfigManager.redactJsonForExport(reparsed.rawJson)
        assertFalse(redactedJson.contains("literal_secret_pass_42"))
        assertFalse(redactedJson.contains("literal_header_99"))
        assertTrue(redactedJson.contains("{{RPC_SUPERUSER_PASSWORD}}"))
        assertTrue(redactedJson.contains("<REDACTED_LITERAL_TOKEN>"))
    }
}
