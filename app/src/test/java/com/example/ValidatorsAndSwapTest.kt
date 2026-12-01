package com.example

import com.example.core.AddressValidator
import com.example.core.BankAndCardCatalog
import com.example.core.FiatBankValidator
import com.example.core.wallet.HdWalletEngine
import com.example.core.wallet.WalletNetwork
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorsAndSwapTest {

    private val testMnemonic =
        "abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about"

    @Test
    fun fiatBankValidator_validatesIbanAbaSwiftSortCodeAndIso4217() {
        val deIban = FiatBankValidator.validateIban("DE89 3704 0044 0532 0130 00")
        assertTrue(deIban.valid)
        assertEquals("DE", deIban.countryOrRegion)

        val gbIban = FiatBankValidator.validateIban("GB29NWBK60161331926819")
        assertTrue(gbIban.valid)
        assertEquals("GB", gbIban.countryOrRegion)

        val badIban = FiatBankValidator.validateIban("DE89370400440532013001")
        assertFalse(badIban.valid)

        val validAba1 = FiatBankValidator.validateUsAbaRouting("021000021")
        assertTrue(validAba1.valid)
        assertTrue(validAba1.countryOrRegion.startsWith("US"))

        val validAba2 = FiatBankValidator.validateUsAbaRouting("121000358")
        assertTrue(validAba2.valid)

        val badAba = FiatBankValidator.validateUsAbaRouting("021000022")
        assertFalse(badAba.valid)

        val swift8 = FiatBankValidator.validateSwiftBic("DEUTDEFF")
        assertTrue(swift8.valid)
        assertEquals("DE", swift8.countryOrRegion)

        val swift11 = FiatBankValidator.validateSwiftBic("CHASUS33XXX")
        assertTrue(swift11.valid)
        assertEquals("US", swift11.countryOrRegion)

        val ukSort = FiatBankValidator.validateUkSortCode("200000")
        assertTrue(ukSort.valid)
        assertEquals("20-00-00", ukSort.normalizedValue)

        assertTrue(FiatBankValidator.validateAutoFiatIdentifier("DE89370400440532013000").valid)
        assertTrue(FiatBankValidator.validateAutoFiatIdentifier("021000021").valid)
        assertTrue(FiatBankValidator.validateAutoFiatIdentifier("CHASUS33").valid)
        assertTrue(FiatBankValidator.validateAutoFiatIdentifier("EUR").valid)
    }

    @Test
    fun fiatBankValidator_validatesLuhnCardsAndMasksPan() {
        val visa = FiatBankValidator.validateCardNumber("4111 1111 1111 1111")
        assertTrue(visa.valid)
        assertTrue(visa.standard.contains("Visa"))
        assertEquals("**** **** **** 1111", visa.normalizedValue)

        val visaPlus = FiatBankValidator.validateCardNumber("4111111111111111", networkHint = "Visa Plus")
        assertTrue(visaPlus.valid)
        assertTrue(visaPlus.standard.contains("Visa Plus"))

        val mc = FiatBankValidator.validateCardNumber("5500000000000004")
        assertTrue(mc.valid)
        assertTrue(mc.standard.contains("Mastercard"))

        val discover = FiatBankValidator.validateCardNumber("6011000990139424")
        assertTrue(discover.valid)
        assertTrue(discover.standard.contains("Discover"))

        val amex = FiatBankValidator.validateCardNumber("378282246310005")
        assertTrue(amex.valid)
        assertTrue(amex.standard.contains("American Express"))

        val badLuhn = FiatBankValidator.validateCardNumber("4111111111111112")
        assertFalse(badLuhn.valid)

        assertTrue(FiatBankValidator.validateAutoFiatIdentifier("4111111111111111").valid)
    }

    @Test
    fun bankAndCardCatalog_containsRequestedIssuersAndValidRoutingAndSwift() {
        assertTrue(BankAndCardCatalog.institutions.size >= 30)
        assertTrue(BankAndCardCatalog.search("IBM").isNotEmpty())
        assertTrue(BankAndCardCatalog.search("Visa Plus").isNotEmpty())
        assertTrue(BankAndCardCatalog.search("Discover").isNotEmpty())
        assertTrue(BankAndCardCatalog.search("Mastercard").isNotEmpty())
        assertTrue(BankAndCardCatalog.search("Capital One").isNotEmpty())
        assertTrue(BankAndCardCatalog.search("Credit One").isNotEmpty())
        assertTrue(BankAndCardCatalog.search("Chase").isNotEmpty())

        BankAndCardCatalog.institutions.forEach { inst ->
            if (inst.defaultRoutingAba.isNotBlank()) {
                val res = FiatBankValidator.validateUsAbaRouting(inst.defaultRoutingAba)
                assertTrue("Invalid ABA for ${inst.name}: ${inst.defaultRoutingAba}", res.valid)
            }
            if (inst.swiftBic.isNotBlank()) {
                val res = FiatBankValidator.validateSwiftBic(inst.swiftBic)
                assertTrue("Invalid SWIFT for ${inst.name}: ${inst.swiftBic}", res.valid)
            }
        }
    }

    @Test
    fun addressValidator_validatesMultiChainAddressesAndBlocksSecrets() {
        val ltcAddr = HdWalletEngine.deriveWalletBundle(
            mnemonic = testMnemonic,
            network = WalletNetwork.LTC_MAINNET
        ).receiveAddress
        val ltcRes = AddressValidator.validatePublicAddress(ltcAddr, "Litecoin Mainnet")
        assertTrue(ltcRes.valid)
        assertTrue(ltcRes.canQueryLitecoin)
        assertEquals(AddressValidator.AddressFamily.LITECOIN, ltcRes.family)

        val dogeAddr = HdWalletEngine.deriveWalletBundle(
            mnemonic = testMnemonic,
            network = WalletNetwork.DOGE_MAINNET
        ).receiveAddress
        val dogeRes = AddressValidator.validatePublicAddress(dogeAddr, "Dogecoin Mainnet")
        assertTrue(dogeRes.valid)
        assertTrue(dogeRes.canQueryDogecoin)
        assertEquals(AddressValidator.AddressFamily.DOGECOIN, dogeRes.family)

        val evmRes = AddressValidator.validatePublicAddress(
            "0xd8dA6BF26964aF9D7eEd9e03E53415D37aA96045",
            "Ethereum Mainnet"
        )
        assertTrue(evmRes.valid)
        assertTrue(evmRes.canQueryEvmRpc)
        assertEquals(AddressValidator.AddressFamily.EVM_HEX, evmRes.family)

        val solRes = AddressValidator.validatePublicAddress(
            "So11111111111111111111111111111111111111112",
            "Solana Mainnet"
        )
        assertTrue(solRes.valid)
        assertTrue(solRes.canQuerySolana)
        assertEquals(AddressValidator.AddressFamily.SOLANA, solRes.family)

        val xrpRes = AddressValidator.validatePublicAddress(
            "rPT1Sjq2YGrBMTttX4GZHjKu9dyfzbpAYe",
            "XRP Ledger"
        )
        assertTrue(xrpRes.valid)
        assertTrue(xrpRes.canQueryXrp)
        assertEquals(AddressValidator.AddressFamily.XRP, xrpRes.family)

        val mnemonicBlocked = AddressValidator.validatePublicAddress(testMnemonic)
        assertFalse(mnemonicBlocked.valid)
        assertEquals(AddressValidator.AddressFamily.REJECTED_SECRET, mnemonicBlocked.family)

        val rawHexBlocked = AddressValidator.validatePublicAddress(
            "0x0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
        )
        assertFalse(rawHexBlocked.valid)
        assertEquals(AddressValidator.AddressFamily.REJECTED_SECRET, rawHexBlocked.family)
    }
}
