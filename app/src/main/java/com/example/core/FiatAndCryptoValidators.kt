package com.example.core

import java.math.BigInteger
import java.util.Locale

data class FiatRailValidationResult(
    val valid: Boolean,
    val standard: String,
    val normalizedValue: String,
    val countryOrRegion: String,
    val detail: String,
    val errorMessage: String? = null
)

/**
 * Pure-Kotlin banking & fiat rail validators implementing ISO-13616 (IBAN MOD-97),
 * ISO-9362 (SWIFT/BIC), US Fedwire ABA 9-digit routing checksum, UK Sort Code, and ISO-4217 currency validation.
 */
object FiatBankValidator {

    private val IBAN_LENGTHS: Map<String, Int> = mapOf(
        "AD" to 24, "AE" to 23, "AL" to 28, "AT" to 20, "AZ" to 28, "BA" to 20, "BE" to 16,
        "BG" to 22, "BH" to 22, "BR" to 29, "BY" to 28, "CH" to 21, "CR" to 22, "CY" to 28,
        "CZ" to 24, "DE" to 22, "DK" to 18, "DO" to 28, "EE" to 20, "EG" to 29, "ES" to 24,
        "FI" to 18, "FO" to 18, "FR" to 27, "GB" to 22, "GE" to 22, "GI" to 23, "GL" to 18,
        "GR" to 27, "GT" to 28, "HR" to 21, "HU" to 28, "IE" to 22, "IL" to 23, "IQ" to 23,
        "IS" to 26, "IT" to 27, "JO" to 30, "KW" to 30, "KZ" to 20, "LB" to 28, "LC" to 32,
        "LI" to 21, "LT" to 20, "LU" to 20, "LV" to 21, "LY" to 25, "MC" to 27, "MD" to 24,
        "ME" to 22, "MK" to 19, "MR" to 27, "MT" to 31, "MU" to 30, "NL" to 18, "NO" to 15,
        "PK" to 24, "PL" to 28, "PS" to 29, "PT" to 25, "QA" to 29, "RO" to 24, "RS" to 22,
        "SA" to 24, "SC" to 31, "SD" to 18, "SE" to 24, "SI" to 19, "SK" to 24, "SM" to 27,
        "ST" to 25, "SV" to 28, "TL" to 23, "TN" to 24, "TR" to 26, "UA" to 29, "VA" to 22,
        "VG" to 24, "XK" to 20
    )

    private val SWIFT_BIC_REGEX = Regex("^[A-Z]{4}[A-Z]{2}[A-Z0-9]{2}([A-Z0-9]{3})?$")
    private val MOD_97 = BigInteger.valueOf(97L)

    fun validateIban(rawIban: String): FiatRailValidationResult {
        val clean = rawIban.replace("\\s+".toRegex(), "").uppercase(Locale.US)
        if (clean.length < 15 || !clean.all { it.isLetterOrDigit() }) {
            return FiatRailValidationResult(
                valid = false,
                standard = "ISO-13616 IBAN",
                normalizedValue = clean,
                countryOrRegion = "Unknown",
                detail = "Invalid length or characters",
                errorMessage = "IBAN must be at least 15 alphanumeric characters"
            )
        }
        val country = clean.substring(0, 2)
        val checkDigits = clean.substring(2, 4)
        if (!country.all { it in 'A'..'Z' } || !checkDigits.all { it in '0'..'9' }) {
            return FiatRailValidationResult(
                valid = false,
                standard = "ISO-13616 IBAN",
                normalizedValue = clean,
                countryOrRegion = country,
                detail = "Invalid country/check prefix",
                errorMessage = "IBAN must start with 2 country letters and 2 check digits"
            )
        }
        val expectedLen = IBAN_LENGTHS[country]
        if (expectedLen != null && clean.length != expectedLen) {
            return FiatRailValidationResult(
                valid = false,
                standard = "ISO-13616 IBAN",
                normalizedValue = clean,
                countryOrRegion = country,
                detail = "Length mismatch",
                errorMessage = "IBAN for $country must be exactly $expectedLen characters (got ${clean.length})"
            )
        }
        val rearranged = clean.substring(4) + clean.substring(0, 4)
        val numericString = buildString(rearranged.length * 2) {
            for (ch in rearranged) {
                if (ch in '0'..'9') append(ch) else append((ch - 'A') + 10)
            }
        }
        val remainder = BigInteger(numericString).mod(MOD_97).toInt()
        if (remainder != 1) {
            return FiatRailValidationResult(
                valid = false,
                standard = "ISO-13616 IBAN",
                normalizedValue = clean,
                countryOrRegion = country,
                detail = "MOD-97 remainder $remainder != 1",
                errorMessage = "IBAN MOD-97 checksum failed"
            )
        }
        return FiatRailValidationResult(
            valid = true,
            standard = "ISO-13616 IBAN (MOD-97 Verified)",
            normalizedValue = clean.chunked(4).joinToString(" "),
            countryOrRegion = country,
            detail = "Check=$checkDigits · BBAN=${clean.substring(4)} · ${clean.length} chars"
        )
    }

    fun validateUsAbaRouting(rawRouting: String): FiatRailValidationResult {
        val clean = rawRouting.replace("[\\s-]".toRegex(), "")
        if (clean.length != 9 || !clean.all { it in '0'..'9' }) {
            return FiatRailValidationResult(
                valid = false,
                standard = "US ABA Routing (Fedwire/ACH)",
                normalizedValue = clean,
                countryOrRegion = "US",
                detail = "Invalid length",
                errorMessage = "US ABA Routing Number must be exactly 9 digits"
            )
        }
        val d = clean.map { it - '0' }
        val prefix = clean.substring(0, 2).toInt()
        val validPrefix = prefix in 0..12 || prefix in 21..32 || prefix in 61..72 || prefix == 80
        val checksum = 3 * (d[0] + d[3] + d[6]) + 7 * (d[1] + d[4] + d[7]) + (d[2] + d[5] + d[8])
        if (!validPrefix || checksum % 10 != 0) {
            return FiatRailValidationResult(
                valid = false,
                standard = "US ABA Routing (Fedwire/ACH)",
                normalizedValue = clean,
                countryOrRegion = "US",
                detail = "Checksum failed",
                errorMessage = "ABA Routing Fedwire checksum or Federal Reserve district failed"
            )
        }
        return FiatRailValidationResult(
            valid = true,
            standard = "US ABA Routing (Fedwire Checksum Verified)",
            normalizedValue = clean,
            countryOrRegion = "US (District ${clean.substring(0, 2)})",
            detail = "ACH/Fedwire eligible · Bank ID=${clean.substring(4, 8)} · Check=${d[8]}"
        )
    }

    fun validateSwiftBic(rawBic: String): FiatRailValidationResult {
        val clean = rawBic.trim().uppercase(Locale.US)
        if (!SWIFT_BIC_REGEX.matches(clean)) {
            return FiatRailValidationResult(
                valid = false,
                standard = "ISO-9362 SWIFT/BIC",
                normalizedValue = clean,
                countryOrRegion = "Unknown",
                detail = "Invalid format",
                errorMessage = "SWIFT/BIC must be 8 or 11 chars: BBBBCCLL(BBB)"
            )
        }
        val bank = clean.substring(0, 4)
        val country = clean.substring(4, 6)
        val location = clean.substring(6, 8)
        val branch = if (clean.length == 11) clean.substring(8, 11) else "XXX (Primary)"
        return FiatRailValidationResult(
            valid = true,
            standard = "ISO-9362 SWIFT/BIC",
            normalizedValue = clean,
            countryOrRegion = country,
            detail = "Bank=$bank · Loc=$location · Branch=$branch"
        )
    }

    fun validateUkSortCode(rawSort: String): FiatRailValidationResult {
        val digits = rawSort.replace("[\\s-]".toRegex(), "")
        if (digits.length != 6 || !digits.all { it in '0'..'9' }) {
            return FiatRailValidationResult(
                valid = false,
                standard = "UK Faster Payments Sort Code",
                normalizedValue = digits,
                countryOrRegion = "GB",
                detail = "Invalid format",
                errorMessage = "UK Sort Code must be 6 digits (XX-XX-XX)"
            )
        }
        val formatted = "${digits.substring(0, 2)}-${digits.substring(2, 4)}-${digits.substring(4, 6)}"
        return FiatRailValidationResult(
            valid = true,
            standard = "UK Faster Payments / BACS Sort Code",
            normalizedValue = formatted,
            countryOrRegion = "GB",
            detail = "Clearing bank code $formatted"
        )
    }

    fun validateCardNumber(
        rawCardNumber: String,
        networkHint: String? = null
    ): FiatRailValidationResult {
        val digits = rawCardNumber.replace("[\\s-]".toRegex(), "")
        if (digits.length !in 13..19 || !digits.all { it in '0'..'9' }) {
            return FiatRailValidationResult(
                valid = false,
                standard = "ISO/IEC 7812 Card BIN + Luhn",
                normalizedValue = if (digits.length >= 4) "****-${digits.takeLast(4)}" else digits,
                countryOrRegion = "Global Card Rail",
                detail = "Invalid card length",
                errorMessage = "Card number must be 13 to 19 digits"
            )
        }

        // ISO/IEC 7812 Luhn MOD-10 check
        var sum = 0
        var alternate = false
        for (i in digits.length - 1 downTo 0) {
            var n = digits[i] - '0'
            if (alternate) {
                n *= 2
                if (n > 9) n -= 9
            }
            sum += n
            alternate = !alternate
        }
        val luhnOk = sum % 10 == 0

        val bin2 = digits.take(2).toIntOrNull() ?: 0
        val bin3 = digits.take(3).toIntOrNull() ?: 0
        val bin4 = digits.take(4).toIntOrNull() ?: 0
        val bin6 = digits.take(6).toIntOrNull() ?: 0

        val detectedNetwork = when {
            digits.startsWith("4") -> {
                if (networkHint?.contains("Plus", ignoreCase = true) == true) {
                    "Visa Plus (ATM / Debit Rail)"
                } else {
                    "Visa"
                }
            }
            bin2 in 51..55 || bin4 in 2221..2720 -> "Mastercard"
            bin4 == 6011 || bin3 in 644..649 || bin2 == 65 || bin6 in 622126..622925 -> "Discover"
            bin2 == 34 || bin2 == 37 -> "American Express"
            bin2 == 62 -> "UnionPay"
            !networkHint.isNullOrBlank() -> networkHint
            else -> "Corporate / Bank Card"
        }

        val masked = "**** **** **** ${digits.takeLast(4)}"
        if (!luhnOk) {
            return FiatRailValidationResult(
                valid = false,
                standard = "$detectedNetwork (Luhn Failed)",
                normalizedValue = masked,
                countryOrRegion = "Global Card Rail",
                detail = "BIN=${digits.take(6)} · Luhn MOD-10 checksum invalid",
                errorMessage = "Card number failed ISO/IEC 7812 Luhn checksum"
            )
        }

        return FiatRailValidationResult(
            valid = true,
            standard = "$detectedNetwork (Luhn MOD-10 Verified)",
            normalizedValue = masked,
            countryOrRegion = "Global Card / Issuer Rail",
            detail = "BIN=${digits.take(6)} · Last4=${digits.takeLast(4)} · ${digits.length} digits"
        )
    }

    fun validateAutoFiatIdentifier(rawInput: String): FiatRailValidationResult {
        val trimmed = rawInput.trim()
        val compact = trimmed.replace("[\\s-]".toRegex(), "")
        return when {
            compact.length in 13..19 && compact.all { it.isDigit() } -> validateCardNumber(compact)
            compact.length == 9 && compact.all { it.isDigit() } -> validateUsAbaRouting(compact)
            compact.length == 6 && compact.all { it.isDigit() } -> validateUkSortCode(compact)
            compact.length in listOf(8, 11) && compact.substring(0, 6).all { it.isLetter() } ->
                validateSwiftBic(compact)
            compact.length >= 15 && compact.take(2).all { it.isLetter() } ->
                validateIban(compact)
            compact.length == 3 && FinancialUnit.fromCode(compact)?.isCrypto == false ->
                FiatRailValidationResult(
                    valid = true,
                    standard = "ISO-4217 Transferable Fiat",
                    normalizedValue = compact.uppercase(Locale.US),
                    countryOrRegion = "Global FX",
                    detail = FinancialUnit.fromCode(compact)!!.displayName
                )
            else -> FiatRailValidationResult(
                valid = false,
                standard = "Fiat / Card Rail Auto-Detect",
                normalizedValue = trimmed,
                countryOrRegion = "Unknown",
                detail = "Unrecognized bank/card/fiat identifier",
                errorMessage = "Enter a valid Card Number (Luhn), IBAN, 9-digit US ABA Routing, 8/11-char SWIFT/BIC, 6-digit UK Sort Code, or ISO-4217 currency code"
            )
        }
    }
}
