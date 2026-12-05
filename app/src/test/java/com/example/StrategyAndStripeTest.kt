package com.example

import com.example.data.rpc.SshKeyAlgorithm
import com.example.data.rpc.SshKeyGenerator
import com.example.data.rpc.StrategyDirection
import com.example.data.rpc.StrategyPermutationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StrategyAndStripeTest {

    @Test
    fun strategyPermutations_evaluateDirectionalYieldAndStopsDeterministically() {
        val bullPerms = StrategyPermutationEngine.evaluatePermutations(
            instId = "BTC-USD-SWAP",
            markPriceUsd = 95_000.0,
            change24hPct = 4.2,
            capitalUsd = 2000.0,
            riskTier = "BALANCED"
        )
        assertEquals(4, bullPerms.size)
        assertTrue(bullPerms.all { it.projectedAnnualYieldPct > 0.0 })
        assertTrue(bullPerms.first().score >= bullPerms.last().score)

        val longStrategy = bullPerms.first { it.direction == StrategyDirection.LONG_UP && it.id == "perm_long_momentum" }
        assertTrue(longStrategy.takeProfitPrice > longStrategy.entryPrice)
        assertTrue(longStrategy.stopLossPrice < longStrategy.entryPrice)

        val shortStrategy = bullPerms.first { it.direction == StrategyDirection.SHORT_DOWN }
        assertTrue(shortStrategy.takeProfitPrice < shortStrategy.entryPrice)
        assertTrue(shortStrategy.stopLossPrice > shortStrategy.entryPrice)
    }

    @Test
    fun sshKeyGenerator_generatesValidOpenSshEcP256AndPem() {
        val kp = SshKeyGenerator.generateKeyPair(
            algorithm = SshKeyAlgorithm.EC_P256,
            comment = "ci@corelens"
        )
        assertTrue(kp.publicKeyOpenSsh.startsWith("ecdsa-sha2-nistp256 "))
        assertTrue(kp.publicKeyOpenSsh.endsWith(" ci@corelens"))
        assertTrue(kp.sha256Fingerprint.startsWith("SHA256:"))
        assertTrue(kp.privateKeyPemPkcs8.contains("-----BEGIN PRIVATE KEY-----"))
        assertTrue(kp.privateKeyPemPkcs8.contains("-----END PRIVATE KEY-----"))
    }
}
