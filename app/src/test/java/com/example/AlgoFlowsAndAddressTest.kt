package com.example

import com.example.core.AddressValidator
import com.example.core.Base58Codec
import com.example.core.EnvironmentProfiles
import com.example.domain.AlgoFlowPresets
import com.example.domain.MathExpressionEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlgoFlowsAndAddressTest {

    @Test
    fun mathExpressionEvaluatorComputesTxFeeFormulaAndFunctions() {
        val vars = mapOf(
            "fastest_fee_satvb" to 20.0,
            "btc_usd" to 100_000.0,
            "watchlist_btc_total" to 0.25
        )
        val feeUsd = MathExpressionEvaluator.evaluate(
            "(fastest_fee_satvb * 140) * btc_usd / 100000000",
            vars
        )
        assertEquals(2.80, feeUsd, 0.0001)

        val portfolioUsd = MathExpressionEvaluator.evaluate("watchlist_btc_total * btc_usd", vars)
        assertEquals(25_000.0, portfolioUsd, 0.0001)

        val fnResult = MathExpressionEvaluator.evaluate("round(sqrt(16) + min(10, 3) ^ 2)", vars)
        assertEquals(13.0, fnResult, 0.0001)
    }

    @Test(expected = IllegalArgumentException::class)
    fun mathExpressionEvaluatorRejectsDivisionByZero() {
        MathExpressionEvaluator.evaluate("100 / (5 - 5)")
    }

    @Test(expected = IllegalArgumentException::class)
    fun mathExpressionEvaluatorRejectsUnknownSymbol() {
        MathExpressionEvaluator.evaluate("unknown_var * 2")
    }

    @Test
    fun addressValidatorAcceptsValidPublicAddressesAndRejectsSecrets() {
        val segwit = AddressValidator.validatePublicAddress("bc1qw508d6qejxtdg4y5r3zarvary0c5xw7kv8f3t4")
        assertTrue(segwit.valid)
        assertEquals(AddressValidator.AddressFamily.BITCOIN_SEGWIT, segwit.family)
        assertTrue(segwit.canQueryMempoolMainnet)

        val legacy = AddressValidator.validatePublicAddress("1BgGZ9tcN4rm9KBzDn7KprQz87SZ26SAMH")
        assertTrue(legacy.valid)
        assertEquals(AddressValidator.AddressFamily.BITCOIN_LEGACY, legacy.family)
        assertTrue(legacy.canQueryMempoolMainnet)

        val evm = AddressValidator.validatePublicAddress("0xde0B295669a9FD93d5F28D9Ec85E40f4cb697BAe")
        assertTrue(evm.valid)
        assertEquals(AddressValidator.AddressFamily.EVM_HEX, evm.family)
        assertTrue(evm.canQueryEvmRpc)

        // Reject WIF private key (prefix 0x80 + 32 bytes)
        val wif = Base58Codec.encodeCheck(ByteArray(33) { idx -> if (idx == 0) 0x80.toByte() else 0x11 })
        val wifRes = AddressValidator.validatePublicAddress(wif)
        assertFalse(wifRes.valid)
        assertEquals(AddressValidator.AddressFamily.REJECTED_SECRET, wifRes.family)

        // Reject xprv & 12-word mnemonic & raw 64-hex
        assertEquals(
            AddressValidator.AddressFamily.REJECTED_SECRET,
            AddressValidator.validatePublicAddress("xprv9s21ZrQH143K3QTDL4LXw2F7HEK3wJUD2nW2nRk4stbPy6cq3jPPqjiChkVvvNKmPGJxWUtg6LnF5kejMRNNU3TGtRBeJgk33yuGBxrMPHi").family
        )
        assertEquals(
            AddressValidator.AddressFamily.REJECTED_SECRET,
            AddressValidator.validatePublicAddress("abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about").family
        )
        assertEquals(
            AddressValidator.AddressFamily.REJECTED_SECRET,
            AddressValidator.validatePublicAddress("0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef").family
        )
    }

    @Test
    fun environmentProfilesAndAlgoPresetsAreConfigured() {
        assertTrue(EnvironmentProfiles.presets.size >= 3)
        assertTrue(EnvironmentProfiles.presets.all { it.bitcoinChain == com.example.core.BitcoinChain.MAINNET })
        val diag = EnvironmentProfiles.collectDiagnostics(1, 2, 10, 4, 3, 1, 5)
        assertTrue(diag.isNotEmpty())
        assertTrue(diag.all { it.isHealthy })

        val flows = AlgoFlowPresets.defaultFlows()
        assertEquals(4, flows.size)
        flows.forEach { flow ->
            val v = MathExpressionEvaluator.evaluate(
                flow.mathFormula,
                mapOf(
                    "fastest_fee_satvb" to 12.0,
                    "btc_usd" to 90_000.0,
                    "eth_usd" to 3_000.0,
                    "watchlist_btc_total" to 1.0,
                    "relay_avg_latency_ms" to 85.0
                )
            )
            assertTrue(v >= 0.0)
        }
    }

    @Test
    fun pureKotlinSha3_256MatchesFips202AndJvmVectors() {
        assertEquals(
            "a7ffc6f8bf1ed76651c14756a061d662f580ff4de43b49fa82d80a4b80f8434a",
            com.example.core.BitcoinCrypto.bytesToHex(
                com.example.core.BitcoinCrypto.sha3_256(ByteArray(0))
            )
        )
        assertEquals(
            "3a985da74fe225b2045c172d6bd390bd855f086e3e9d525b46bfe24511431532",
            com.example.core.BitcoinCrypto.bytesToHex(
                com.example.core.BitcoinCrypto.sha3_256("abc".toByteArray(Charsets.UTF_8))
            )
        )
        // Multi-block input (> 136 bytes rate)
        val longInput = ByteArray(256) { (it * 31 + 7).toByte() }
        val jvmExpected = java.security.MessageDigest.getInstance("SHA3-256").digest(longInput)
        assertEquals(
            com.example.core.BitcoinCrypto.bytesToHex(jvmExpected),
            com.example.core.BitcoinCrypto.bytesToHex(com.example.core.BitcoinCrypto.sha3_256(longInput))
        )
    }
}
