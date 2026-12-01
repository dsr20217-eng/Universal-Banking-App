package com.example.core

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

enum class FinancialUnit(
    val code: String,
    val displayName: String,
    val symbol: String,
    val isCrypto: Boolean,
    val defaultScale: Int,
    val isBitcoinSubunit: Boolean = false
) {
    // Crypto units (Bitcoin subunits + major transferable multi-chain crypto & stablecoins)
    SATOSHI("SATS", "Satoshis", "sats", true, 0, isBitcoinSubunit = true),
    UBTC("UBTC", "Bits (μBTC)", "bits", true, 2, isBitcoinSubunit = true),
    MBTC("MBTC", "Millibitcoin", "mBTC", true, 5, isBitcoinSubunit = true),
    BTC("BTC", "Bitcoin", "BTC", true, 8, isBitcoinSubunit = true),
    ETH("ETH", "Ethereum", "ETH", true, 8),
    SOL("SOL", "Solana", "SOL", true, 6),
    BNB("BNB", "BNB Chain", "BNB", true, 6),
    MATIC("MATIC", "Polygon", "MATIC", true, 6),
    AVAX("AVAX", "Avalanche", "AVAX", true, 6),
    LTC("LTC", "Litecoin", "LTC", true, 8),
    DOGE("DOGE", "Dogecoin", "DOGE", true, 4),
    XRP("XRP", "XRP Ledger", "XRP", true, 6),
    USDC("USDC", "USD Coin", "USDC", true, 2),
    USDT("USDT", "Tether USD", "USDT", true, 2),

    // Major Transferable Global Fiat Currencies (ISO-4217)
    USD("USD", "US Dollar", "USD", false, 2),
    EUR("EUR", "Euro", "EUR", false, 2),
    GBP("GBP", "British Pound", "GBP", false, 2),
    JPY("JPY", "Japanese Yen", "JPY", false, 0),
    CHF("CHF", "Swiss Franc", "CHF", false, 2),
    CAD("CAD", "Canadian Dollar", "CAD", false, 2),
    AUD("AUD", "Australian Dollar", "AUD", false, 2),
    SGD("SGD", "Singapore Dollar", "SGD", false, 2),
    INR("INR", "Indian Rupee", "INR", false, 2),
    BRL("BRL", "Brazilian Real", "BRL", false, 2),
    MXN("MXN", "Mexican Peso", "MXN", false, 2),
    KRW("KRW", "South Korean Won", "KRW", false, 0),
    HKD("HKD", "Hong Kong Dollar", "HKD", false, 2),
    SEK("SEK", "Swedish Krona", "SEK", false, 2),
    NOK("NOK", "Norwegian Krone", "NOK", false, 2),
    NZD("NZD", "New Zealand Dollar", "NZD", false, 2),
    PLN("PLN", "Polish Zloty", "PLN", false, 2),
    ZAR("ZAR", "South African Rand", "ZAR", false, 2),
    AED("AED", "UAE Dirham", "AED", false, 2),
    SAR("SAR", "Saudi Riyal", "SAR", false, 2),
    TRY("TRY", "Turkish Lira", "TRY", false, 2),
    CNY("CNY", "Chinese Yuan", "CNY", false, 2),
    TWD("TWD", "Taiwan Dollar", "TWD", false, 2),
    THB("THB", "Thai Baht", "THB", false, 2);

    companion object {
        fun cryptoUnits(): List<FinancialUnit> = entries.filter { it.isCrypto }
        fun fiatUnits(): List<FinancialUnit> = entries.filter { !it.isCrypto }

        fun fromCode(code: String): FinancialUnit? {
            val normalized = code.trim().uppercase(Locale.US)
            return when (normalized) {
                "SAT", "SATS", "SATOSHI", "SATOSHIS" -> SATOSHI
                "BITS", "BIT", "UBTC", "ΜBTC" -> UBTC
                "MBTC", "MILLIBITCOIN" -> MBTC
                "POL" -> MATIC
                else -> entries.find { it.code == normalized }
            }
        }
    }
}

data class ConversionSnapshot(
    val sourceAmount: BigDecimal,
    val sourceUnit: FinancialUnit,
    val targetUnit: FinancialUnit,
    val targetValue: BigDecimal,
    val formattedTarget: String,
    val satoshis: BigDecimal?,
    val ubtc: BigDecimal?,
    val mbtc: BigDecimal?,
    val btc: BigDecimal?,
    val usd: BigDecimal?,
    val preferredFiatUnit: FinancialUnit,
    val preferredFiat: BigDecimal?
)

/**
 * Lossless BigDecimal financial unit conversion engine supporting Bitcoin subunits,
 * multi-chain transferable crypto/stablecoins (BTC, ETH, SOL, BNB, MATIC, AVAX, LTC, DOGE, XRP, USDC, USDT),
 * Wei/Ether formatting, and 24 global ISO-4217 fiat currencies backed by live FX & spot rates.
 */
object FinancialUnitConverter {

    private val SATOSHIS_PER_BTC = BigDecimal("100000000")
    private val UBTC_PER_BTC = BigDecimal("1000000")
    private val MBTC_PER_BTC = BigDecimal("1000")
    private val WEI_PER_ETH = BigDecimal.TEN.pow(18)
    private val MATH_CTX = MathContext(24, RoundingMode.HALF_UP)

    val defaultFxRates: Map<String, Double> = mapOf(
        "USD" to 1.0,
        "EUR" to 0.92,
        "GBP" to 0.79,
        "JPY" to 154.0,
        "CHF" to 0.88,
        "CAD" to 1.39,
        "AUD" to 1.53,
        "SGD" to 1.34,
        "INR" to 84.5,
        "BRL" to 5.75,
        "MXN" to 20.1,
        "KRW" to 1395.0,
        "HKD" to 7.78,
        "SEK" to 10.85,
        "NOK" to 11.02,
        "NZD" to 1.68,
        "PLN" to 4.05,
        "ZAR" to 18.1,
        "AED" to 3.6725,
        "SAR" to 3.75,
        "TRY" to 34.4,
        "CNY" to 7.24,
        "TWD" to 32.5,
        "THB" to 34.5
    )

    fun parseAmount(raw: String): BigDecimal? {
        val cleaned = raw.trim().replace(",", "").replace(" ", "")
        if (cleaned.isEmpty()) return null
        return runCatching { BigDecimal(cleaned) }.getOrNull()
    }

    fun convert(
        amount: BigDecimal,
        from: FinancialUnit,
        to: FinancialUnit,
        btcPriceUsd: Double = 0.0,
        fxRatesPerUsd: Map<String, Double> = defaultFxRates,
        cryptoPricesUsd: Map<String, Double> = emptyMap()
    ): Result<BigDecimal> = runCatching {
        if (from == to) {
            return@runCatching normalizeScale(amount, to.defaultScale)
        }

        // BTC subunit -> BTC subunit never requires external spot price
        if (from.isBitcoinSubunit && to.isBitcoinSubunit) {
            val btc = cryptoSubunitToBtc(amount, from)
            val converted = btcToCryptoSubunit(btc, to)
            return@runCatching normalizeScale(converted, to.defaultScale)
        }

        // Fiat -> Fiat only requires FX rates relative to USD
        if (!from.isCrypto && !to.isCrypto) {
            val usd = fiatToUsd(amount, fxRateFor(from.code, fxRatesPerUsd))
            val converted = usdToFiat(usd, fxRateFor(to.code, fxRatesPerUsd))
            return@runCatching normalizeScale(converted, to.defaultScale)
        }

        // Any other Crypto <-> Crypto or Crypto <-> Fiat routes cleanly through USD value
        val usdValue = unitToUsd(
            amount = amount,
            unit = from,
            btcPriceUsd = btcPriceUsd,
            fxRatesPerUsd = fxRatesPerUsd,
            cryptoPricesUsd = cryptoPricesUsd
        )
        val targetAmount = usdToUnit(
            usd = usdValue,
            unit = to,
            btcPriceUsd = btcPriceUsd,
            fxRatesPerUsd = fxRatesPerUsd,
            cryptoPricesUsd = cryptoPricesUsd
        )
        normalizeScale(targetAmount, to.defaultScale)
    }

    fun convertAll(
        amountInput: String,
        from: FinancialUnit,
        to: FinancialUnit,
        preferredFiatCode: String = "USD",
        btcPriceUsd: Double = 0.0,
        fxRatesPerUsd: Map<String, Double> = defaultFxRates,
        cryptoPricesUsd: Map<String, Double> = emptyMap()
    ): Result<ConversionSnapshot> = runCatching {
        val parsed = parseAmount(amountInput)
            ?: throw IllegalArgumentException("Enter a valid numeric amount.")
        val target = convert(parsed, from, to, btcPriceUsd, fxRatesPerUsd, cryptoPricesUsd).getOrThrow()
        val preferredFiat = FinancialUnit.fromCode(preferredFiatCode)?.takeIf { !it.isCrypto }
            ?: FinancialUnit.USD

        ConversionSnapshot(
            sourceAmount = parsed,
            sourceUnit = from,
            targetUnit = to,
            targetValue = target,
            formattedTarget = formatAmount(target, to),
            satoshis = convert(parsed, from, FinancialUnit.SATOSHI, btcPriceUsd, fxRatesPerUsd, cryptoPricesUsd).getOrNull(),
            ubtc = convert(parsed, from, FinancialUnit.UBTC, btcPriceUsd, fxRatesPerUsd, cryptoPricesUsd).getOrNull(),
            mbtc = convert(parsed, from, FinancialUnit.MBTC, btcPriceUsd, fxRatesPerUsd, cryptoPricesUsd).getOrNull(),
            btc = convert(parsed, from, FinancialUnit.BTC, btcPriceUsd, fxRatesPerUsd, cryptoPricesUsd).getOrNull(),
            usd = convert(parsed, from, FinancialUnit.USD, btcPriceUsd, fxRatesPerUsd, cryptoPricesUsd).getOrNull(),
            preferredFiatUnit = preferredFiat,
            preferredFiat = convert(parsed, from, preferredFiat, btcPriceUsd, fxRatesPerUsd, cryptoPricesUsd).getOrNull()
        )
    }

    fun satoshisToBtc(satoshis: Long): BigDecimal =
        BigDecimal(satoshis)
            .divide(SATOSHIS_PER_BTC, 8, RoundingMode.DOWN)
            .let { stripZeroesSafely(it) }

    fun btcToSatoshis(btc: BigDecimal): BigDecimal =
        btc.multiply(SATOSHIS_PER_BTC, MATH_CTX)
            .setScale(0, RoundingMode.HALF_UP)

    fun satoshisToFiat(satoshis: Long, btcPriceUsd: Double, fxRatePerUsd: Double = 1.0): BigDecimal {
        if (btcPriceUsd <= 0.0 || fxRatePerUsd <= 0.0) return BigDecimal.ZERO.setScale(2)
        val btc = BigDecimal(satoshis).divide(SATOSHIS_PER_BTC, MATH_CTX)
        return btc.multiply(BigDecimal.valueOf(btcPriceUsd), MATH_CTX)
            .multiply(BigDecimal.valueOf(fxRatePerUsd), MATH_CTX)
            .setScale(2, RoundingMode.HALF_UP)
    }

    fun fiatToSatoshis(fiatAmount: BigDecimal, btcPriceUsd: Double, fxRatePerUsd: Double = 1.0): BigDecimal {
        require(btcPriceUsd > 0.0 && fxRatePerUsd > 0.0) { "Positive BTC/USD and FX rates are required" }
        val usd = fiatAmount.divide(BigDecimal.valueOf(fxRatePerUsd), MATH_CTX)
        val btc = usd.divide(BigDecimal.valueOf(btcPriceUsd), MATH_CTX)
        return btcToSatoshis(btc)
    }

    fun usdToFiat(usdAmount: BigDecimal, fxRatePerUsd: Double): BigDecimal {
        require(fxRatePerUsd > 0.0) { "FX rate must be positive" }
        return usdAmount.multiply(BigDecimal.valueOf(fxRatePerUsd), MATH_CTX)
    }

    fun fiatToUsd(fiatAmount: BigDecimal, fxRatePerUsd: Double): BigDecimal {
        require(fxRatePerUsd > 0.0) { "FX rate must be positive" }
        return fiatAmount.divide(BigDecimal.valueOf(fxRatePerUsd), MATH_CTX)
    }

    fun feeSatVbToSatoshis(satPerVb: Int, vbytes: Int): Long =
        satPerVb.coerceAtLeast(0).toLong() * vbytes.coerceAtLeast(1).toLong()

    fun feeSatVbToFiat(satPerVb: Int, vbytes: Int, btcPriceUsd: Double, fxRatePerUsd: Double = 1.0): BigDecimal =
        satoshisToFiat(feeSatVbToSatoshis(satPerVb, vbytes), btcPriceUsd, fxRatePerUsd)

    fun weiToEther(wei: BigInteger, maxScale: Int = 6): BigDecimal =
        BigDecimal(wei)
            .divide(WEI_PER_ETH, maxScale, RoundingMode.DOWN)
            .let { stripZeroesSafely(it) }

    fun etherToWei(ether: BigDecimal): BigInteger =
        ether.multiply(WEI_PER_ETH, MATH_CTX).toBigInteger()

    fun formatAmount(
        value: BigDecimal,
        unit: FinancialUnit,
        includeUnitSuffix: Boolean = true
    ): String {
        val rounded = if (unit.isCrypto) {
            stripZeroesSafely(value.setScale(unit.defaultScale, RoundingMode.HALF_UP))
        } else {
            value.setScale(unit.defaultScale, RoundingMode.HALF_UP)
        }

        val symbols = DecimalFormatSymbols(Locale.US)
        val pattern = when {
            unit == FinancialUnit.SATOSHI -> "#,##0"
            !unit.isCrypto && unit.defaultScale == 0 -> "#,##0"
            !unit.isCrypto -> "#,##0." + "0".repeat(unit.defaultScale)
            else -> {
                val fracDigits = rounded.scale().coerceIn(0, unit.defaultScale)
                if (fracDigits == 0) "#,##0" else "#,##0." + "#".repeat(fracDigits)
            }
        }
        val formattedNumber = DecimalFormat(pattern, symbols).format(rounded)
        return if (includeUnitSuffix) "$formattedNumber ${unit.symbol}" else formattedNumber
    }

    private fun unitToUsd(
        amount: BigDecimal,
        unit: FinancialUnit,
        btcPriceUsd: Double,
        fxRatesPerUsd: Map<String, Double>,
        cryptoPricesUsd: Map<String, Double>
    ): BigDecimal {
        if (!unit.isCrypto) {
            return fiatToUsd(amount, fxRateFor(unit.code, fxRatesPerUsd))
        }
        if (unit.isBitcoinSubunit) {
            val btcUsd = resolveCryptoUsdPrice("BTC", btcPriceUsd, cryptoPricesUsd)
            return cryptoSubunitToBtc(amount, unit).multiply(BigDecimal.valueOf(btcUsd), MATH_CTX)
        }
        val spotUsd = resolveCryptoUsdPrice(unit.code, btcPriceUsd, cryptoPricesUsd)
        return amount.multiply(BigDecimal.valueOf(spotUsd), MATH_CTX)
    }

    private fun usdToUnit(
        usd: BigDecimal,
        unit: FinancialUnit,
        btcPriceUsd: Double,
        fxRatesPerUsd: Map<String, Double>,
        cryptoPricesUsd: Map<String, Double>
    ): BigDecimal {
        if (!unit.isCrypto) {
            return usdToFiat(usd, fxRateFor(unit.code, fxRatesPerUsd))
        }
        if (unit.isBitcoinSubunit) {
            val btcUsd = resolveCryptoUsdPrice("BTC", btcPriceUsd, cryptoPricesUsd)
            val btc = usd.divide(BigDecimal.valueOf(btcUsd), MATH_CTX)
            return btcToCryptoSubunit(btc, unit)
        }
        val spotUsd = resolveCryptoUsdPrice(unit.code, btcPriceUsd, cryptoPricesUsd)
        return usd.divide(BigDecimal.valueOf(spotUsd), MATH_CTX)
    }

    private fun resolveCryptoUsdPrice(
        code: String,
        btcPriceUsd: Double,
        cryptoPricesUsd: Map<String, Double>
    ): Double {
        val upper = code.uppercase(Locale.US)
        val price = when (upper) {
            "BTC", "SATS", "UBTC", "MBTC" -> if (btcPriceUsd > 0.0) btcPriceUsd else (cryptoPricesUsd["BTC"] ?: 0.0)
            "USDC", "USDT", "DAI" -> cryptoPricesUsd[upper]?.takeIf { it > 0.0 } ?: 1.0
            "POL" -> cryptoPricesUsd["MATIC"] ?: cryptoPricesUsd["POL"] ?: 0.0
            else -> cryptoPricesUsd[upper] ?: 0.0
        }
        if (price <= 0.0 || price.isNaN() || price.isInfinite()) {
            throw IllegalStateException("Live $upper/USD rate is required. Sync Market Oracle or enter BTC/USD rate.")
        }
        return price
    }

    private fun cryptoSubunitToBtc(amount: BigDecimal, unit: FinancialUnit): BigDecimal = when (unit) {
        FinancialUnit.SATOSHI -> amount.divide(SATOSHIS_PER_BTC, MATH_CTX)
        FinancialUnit.UBTC -> amount.divide(UBTC_PER_BTC, MATH_CTX)
        FinancialUnit.MBTC -> amount.divide(MBTC_PER_BTC, MATH_CTX)
        FinancialUnit.BTC -> amount
        else -> throw IllegalArgumentException("${unit.code} is not a Bitcoin subunit")
    }

    private fun btcToCryptoSubunit(btc: BigDecimal, unit: FinancialUnit): BigDecimal = when (unit) {
        FinancialUnit.SATOSHI -> btc.multiply(SATOSHIS_PER_BTC, MATH_CTX)
        FinancialUnit.UBTC -> btc.multiply(UBTC_PER_BTC, MATH_CTX)
        FinancialUnit.MBTC -> btc.multiply(MBTC_PER_BTC, MATH_CTX)
        FinancialUnit.BTC -> btc
        else -> throw IllegalArgumentException("${unit.code} is not a Bitcoin subunit")
    }

    private fun fxRateFor(fiatCode: String, fxRatesPerUsd: Map<String, Double>): Double {
        if (fiatCode.equals("USD", ignoreCase = true)) return 1.0
        val rate = fxRatesPerUsd[fiatCode.uppercase(Locale.US)]
            ?: defaultFxRates[fiatCode.uppercase(Locale.US)]
            ?: throw IllegalArgumentException("Unsupported fiat currency '$fiatCode'")
        require(rate > 0.0 && !rate.isNaN() && !rate.isInfinite()) { "Invalid FX rate for $fiatCode" }
        return rate
    }

    private fun normalizeScale(value: BigDecimal, targetScale: Int): BigDecimal {
        val scaled = value.setScale(targetScale, RoundingMode.HALF_UP)
        return if (targetScale > 2) stripZeroesSafely(scaled) else scaled
    }

    private fun stripZeroesSafely(value: BigDecimal): BigDecimal {
        if (value.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
        val stripped = value.stripTrailingZeros()
        return if (stripped.scale() < 0) stripped.setScale(0) else stripped
    }
}
