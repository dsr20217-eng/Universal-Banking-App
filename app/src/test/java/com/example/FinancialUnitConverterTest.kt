package com.example

import com.example.core.FinancialUnit
import com.example.core.FinancialUnitConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.BigInteger

class FinancialUnitConverterTest {

    @Test
    fun satoshisToBtcAndBack_preservesExactPrecision() {
        val btc = FinancialUnitConverter.convert(
            amount = BigDecimal("123456789"),
            from = FinancialUnit.SATOSHI,
            to = FinancialUnit.BTC
        ).getOrThrow()
        assertEquals(0, btc.compareTo(BigDecimal("1.23456789")))

        val sats = FinancialUnitConverter.convert(
            amount = BigDecimal("1.23456789"),
            from = FinancialUnit.BTC,
            to = FinancialUnit.SATOSHI
        ).getOrThrow()
        assertEquals(0, sats.compareTo(BigDecimal("123456789")))
    }

    @Test
    fun cryptoSubunits_convertAccuratelyWithoutOraclePrice() {
        val mbtc = FinancialUnitConverter.convert(
            amount = BigDecimal("250000"),
            from = FinancialUnit.SATOSHI,
            to = FinancialUnit.MBTC,
            btcPriceUsd = 0.0
        ).getOrThrow()
        assertEquals(0, mbtc.compareTo(BigDecimal("2.5")))

        val bits = FinancialUnitConverter.convert(
            amount = BigDecimal("0.015"),
            from = FinancialUnit.BTC,
            to = FinancialUnit.UBTC,
            btcPriceUsd = 0.0
        ).getOrThrow()
        assertEquals(0, bits.compareTo(BigDecimal("15000")))
    }

    @Test
    fun satoshisAndBtcToUsdAndEur_useFxAndSpotRates() {
        val usdFromBtc = FinancialUnitConverter.convert(
            amount = BigDecimal("0.5"),
            from = FinancialUnit.BTC,
            to = FinancialUnit.USD,
            btcPriceUsd = 100_000.0
        ).getOrThrow()
        assertEquals(0, usdFromBtc.compareTo(BigDecimal("50000.00")))

        val satsFromUsd = FinancialUnitConverter.convert(
            amount = BigDecimal("100"),
            from = FinancialUnit.USD,
            to = FinancialUnit.SATOSHI,
            btcPriceUsd = 100_000.0
        ).getOrThrow()
        assertEquals(0, satsFromUsd.compareTo(BigDecimal("100000")))

        val eurFromBtc = FinancialUnitConverter.convert(
            amount = BigDecimal("1"),
            from = FinancialUnit.BTC,
            to = FinancialUnit.EUR,
            btcPriceUsd = 100_000.0,
            fxRatesPerUsd = mapOf("USD" to 1.0, "EUR" to 0.92)
        ).getOrThrow()
        assertEquals(0, eurFromBtc.compareTo(BigDecimal("92000.00")))
    }

    @Test
    fun fiatToFiat_worksWithoutBtcSpotRate() {
        val jpy = FinancialUnitConverter.convert(
            amount = BigDecimal("100"),
            from = FinancialUnit.USD,
            to = FinancialUnit.JPY,
            btcPriceUsd = 0.0,
            fxRatesPerUsd = mapOf("USD" to 1.0, "JPY" to 154.0)
        ).getOrThrow()
        assertEquals(0, jpy.compareTo(BigDecimal("15400")))
    }

    @Test
    fun cryptoToFiat_withoutPositiveBtcPrice_returnsDescriptiveFailure() {
        val res = FinancialUnitConverter.convert(
            amount = BigDecimal("1000"),
            from = FinancialUnit.SATOSHI,
            to = FinancialUnit.USD,
            btcPriceUsd = 0.0
        )
        assertTrue(res.isFailure)
    }

    @Test
    fun feeAndWeiHelpers_computeExpectedValues() {
        assertEquals(2800L, FinancialUnitConverter.feeSatVbToSatoshis(20, 140))
        val feeUsd = FinancialUnitConverter.feeSatVbToFiat(20, 140, btcPriceUsd = 100_000.0, fxRatePerUsd = 1.0)
        assertEquals(0, feeUsd.compareTo(BigDecimal("2.80")))

        val eth = FinancialUnitConverter.weiToEther(BigInteger("1500000000000000000"))
        assertEquals(0, eth.compareTo(BigDecimal("1.5")))
        assertEquals(BigInteger("1500000000000000000"), FinancialUnitConverter.etherToWei(BigDecimal("1.5")))
    }

    @Test
    fun convertAll_buildsFullSnapshotWithFormattedValues() {
        val snapshot = FinancialUnitConverter.convertAll(
            amountInput = "1,000,000",
            from = FinancialUnit.SATOSHI,
            to = FinancialUnit.EUR,
            preferredFiatCode = "EUR",
            btcPriceUsd = 80_000.0,
            fxRatesPerUsd = mapOf("USD" to 1.0, "EUR" to 0.90)
        ).getOrThrow()

        assertEquals(0, snapshot.btc!!.compareTo(BigDecimal("0.01")))
        assertEquals(0, snapshot.usd!!.compareTo(BigDecimal("800.00")))
        assertEquals(0, snapshot.targetValue.compareTo(BigDecimal("720.00")))
        assertEquals("720.00 EUR", snapshot.formattedTarget)
    }

    @Test
    fun all24FiatCurrencies_andMultiCryptoCrossConversions_workCleanly() {
        val fiatUnits = FinancialUnit.fiatUnits()
        assertEquals(24, fiatUnits.size)

        val pricesUsd = mapOf(
            "BTC" to 96_000.0,
            "ETH" to 3_200.0,
            "SOL" to 200.0,
            "USDC" to 1.0,
            "DOGE" to 0.32
        )

        fiatUnits.forEach { fiat ->
            val converted = FinancialUnitConverter.convert(
                amount = BigDecimal("100"),
                from = FinancialUnit.USD,
                to = fiat,
                btcPriceUsd = 96_000.0,
                fxRatesPerUsd = FinancialUnitConverter.defaultFxRates,
                cryptoPricesUsd = pricesUsd
            ).getOrThrow()
            assertTrue("Expected positive value for ${fiat.code}", converted > BigDecimal.ZERO)
        }

        val ethToEur = FinancialUnitConverter.convert(
            amount = BigDecimal("2"),
            from = FinancialUnit.ETH,
            to = FinancialUnit.EUR,
            btcPriceUsd = 96_000.0,
            fxRatesPerUsd = mapOf("USD" to 1.0, "EUR" to 0.92),
            cryptoPricesUsd = pricesUsd
        ).getOrThrow()
        assertEquals(0, ethToEur.compareTo(BigDecimal("5888.00")))

        val solToUsdc = FinancialUnitConverter.convert(
            amount = BigDecimal("3.5"),
            from = FinancialUnit.SOL,
            to = FinancialUnit.USDC,
            btcPriceUsd = 96_000.0,
            cryptoPricesUsd = pricesUsd
        ).getOrThrow()
        assertEquals(0, solToUsdc.compareTo(BigDecimal("700.00")))

        val satsToAed = FinancialUnitConverter.convert(
            amount = BigDecimal("100000000"),
            from = FinancialUnit.SATOSHI,
            to = FinancialUnit.AED,
            btcPriceUsd = 96_000.0,
            fxRatesPerUsd = FinancialUnitConverter.defaultFxRates,
            cryptoPricesUsd = pricesUsd
        ).getOrThrow()
        assertEquals(0, satsToAed.compareTo(BigDecimal("352560.00")))
    }
}
