package com.example.core

import java.util.Locale

enum class InstitutionCategory(val label: String) {
    CARD_NETWORK("Card Networks & IBM"),
    CREDIT_CARD_ISSUER("Card Issuers"),
    MAINSTREAM_BANK("Mainstream Banks"),
    CREDIT_UNION("Credit Unions")
}

data class BankCardInstitutionSpec(
    val id: String,
    val name: String,
    val shortLabel: String,
    val category: InstitutionCategory,
    val country: String = "US",
    val defaultRoutingAba: String = "",
    val swiftBic: String = "",
    val cardNetworkHint: String = "",
    val supportedRails: List<String> = emptyList(),
    val plaidInstitutionHint: String = name
)

/**
 * Pure-Kotlin directory of IBM Corporate/Credit Union, Visa, Visa Plus, Discover,
 * Mastercard, Capital One, Credit One, and all mainstream retail/commercial banks.
 */
object BankAndCardCatalog {

    val cardNetworks: List<String> = listOf(
        "Visa",
        "Visa Plus",
        "Mastercard",
        "Discover",
        "American Express",
        "IBM Corporate Card"
    )

    val institutions: List<BankCardInstitutionSpec> = listOf(
        // Card Networks & IBM
        BankCardInstitutionSpec(
            id = "ibm_corp",
            name = "IBM Corporate / IBMSECU Card",
            shortLabel = "IBM",
            category = InstitutionCategory.CARD_NETWORK,
            country = "US",
            defaultRoutingAba = "267077834",
            cardNetworkHint = "IBM Corporate Card",
            supportedRails = listOf("Plaid Link", "ACH", "Corporate Card BIN", "Luhn"),
            plaidInstitutionHint = "iTHINK Financial (IBMSECU)"
        ),
        BankCardInstitutionSpec(
            id = "visa",
            name = "Visa Global Network",
            shortLabel = "Visa",
            category = InstitutionCategory.CARD_NETWORK,
            country = "Global",
            cardNetworkHint = "Visa",
            supportedRails = listOf("VisaNet", "Luhn BIN 4xxx", "Direct Card Link"),
            plaidInstitutionHint = "Visa"
        ),
        BankCardInstitutionSpec(
            id = "visa_plus",
            name = "Visa Plus ATM / Interbank Network",
            shortLabel = "Visa Plus",
            category = InstitutionCategory.CARD_NETWORK,
            country = "Global",
            cardNetworkHint = "Visa Plus",
            supportedRails = listOf("Visa Plus Debit", "ATM Interbank", "Luhn BIN 4xxx"),
            plaidInstitutionHint = "Visa Plus"
        ),
        BankCardInstitutionSpec(
            id = "discover",
            name = "Discover Card & Discover Bank",
            shortLabel = "Discover",
            category = InstitutionCategory.CARD_NETWORK,
            country = "US",
            defaultRoutingAba = "031100649",
            cardNetworkHint = "Discover",
            supportedRails = listOf("Discover BIN 6011/65", "Plaid Link", "ACH", "Luhn"),
            plaidInstitutionHint = "Discover"
        ),
        BankCardInstitutionSpec(
            id = "mastercard",
            name = "Mastercard Worldwide Network",
            shortLabel = "Mastercard",
            category = InstitutionCategory.CARD_NETWORK,
            country = "Global",
            cardNetworkHint = "Mastercard",
            supportedRails = listOf("Mastercard BIN 51-55 / 2221-2720", "Luhn", "Direct Card Link"),
            plaidInstitutionHint = "Mastercard"
        ),
        BankCardInstitutionSpec(
            id = "amex",
            name = "American Express National Bank",
            shortLabel = "Amex",
            category = InstitutionCategory.CREDIT_CARD_ISSUER,
            country = "US",
            defaultRoutingAba = "124071889",
            cardNetworkHint = "American Express",
            supportedRails = listOf("Amex BIN 34/37", "Plaid Link", "ACH", "Luhn"),
            plaidInstitutionHint = "American Express"
        ),

        // Major Credit Card Issuers & Capital One / Credit One
        BankCardInstitutionSpec(
            id = "capital_one",
            name = "Capital One Bank & Credit Cards",
            shortLabel = "Capital One",
            category = InstitutionCategory.CREDIT_CARD_ISSUER,
            country = "US",
            defaultRoutingAba = "056073502",
            swiftBic = "NFBKUS33",
            cardNetworkHint = "Mastercard",
            supportedRails = listOf("Plaid Link", "ACH", "Fedwire", "Visa / Mastercard", "Luhn"),
            plaidInstitutionHint = "Capital One"
        ),
        BankCardInstitutionSpec(
            id = "credit_one",
            name = "Credit One Bank",
            shortLabel = "Credit One",
            category = InstitutionCategory.CREDIT_CARD_ISSUER,
            country = "US",
            cardNetworkHint = "Visa",
            supportedRails = listOf("Plaid Link", "Visa / Mastercard / Amex BIN", "Luhn"),
            plaidInstitutionHint = "Credit One Bank"
        ),
        BankCardInstitutionSpec(
            id = "synchrony",
            name = "Synchrony Bank",
            shortLabel = "Synchrony",
            category = InstitutionCategory.CREDIT_CARD_ISSUER,
            country = "US",
            defaultRoutingAba = "021213591",
            cardNetworkHint = "Mastercard",
            supportedRails = listOf("Plaid Link", "ACH", "Card BIN", "Luhn"),
            plaidInstitutionHint = "Synchrony"
        ),
        BankCardInstitutionSpec(
            id = "barclays_us",
            name = "Barclays US / Barclays Bank",
            shortLabel = "Barclays",
            category = InstitutionCategory.CREDIT_CARD_ISSUER,
            country = "US/GB",
            swiftBic = "BARCGB22",
            cardNetworkHint = "Mastercard",
            supportedRails = listOf("Plaid Link", "SWIFT/BIC", "IBAN", "Mastercard", "Luhn"),
            plaidInstitutionHint = "Barclays"
        ),

        // Mainstream Commercial & Retail Banks
        BankCardInstitutionSpec(
            id = "chase",
            name = "JPMorgan Chase Bank",
            shortLabel = "Chase",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US",
            defaultRoutingAba = "021000021",
            swiftBic = "CHASUS33",
            cardNetworkHint = "Visa",
            supportedRails = listOf("Plaid Link", "Fedwire", "ACH", "SWIFT", "Visa"),
            plaidInstitutionHint = "Chase"
        ),
        BankCardInstitutionSpec(
            id = "bofa",
            name = "Bank of America",
            shortLabel = "BofA",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US",
            defaultRoutingAba = "026009593",
            swiftBic = "BOFAUS3N",
            cardNetworkHint = "Visa",
            supportedRails = listOf("Plaid Link", "Fedwire", "ACH", "SWIFT", "Visa"),
            plaidInstitutionHint = "Bank of America"
        ),
        BankCardInstitutionSpec(
            id = "wells_fargo",
            name = "Wells Fargo Bank",
            shortLabel = "Wells Fargo",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US",
            defaultRoutingAba = "121000248",
            swiftBic = "WFBIUS6S",
            cardNetworkHint = "Visa",
            supportedRails = listOf("Plaid Link", "Fedwire", "ACH", "SWIFT", "Visa"),
            plaidInstitutionHint = "Wells Fargo"
        ),
        BankCardInstitutionSpec(
            id = "citibank",
            name = "Citibank (Citi)",
            shortLabel = "Citibank",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US",
            defaultRoutingAba = "021000089",
            swiftBic = "CITIUS33",
            cardNetworkHint = "Mastercard",
            supportedRails = listOf("Plaid Link", "Fedwire", "ACH", "SWIFT", "Mastercard"),
            plaidInstitutionHint = "Citibank"
        ),
        BankCardInstitutionSpec(
            id = "us_bank",
            name = "U.S. Bank",
            shortLabel = "U.S. Bank",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US",
            defaultRoutingAba = "091000022",
            swiftBic = "USBKUS44",
            cardNetworkHint = "Visa",
            supportedRails = listOf("Plaid Link", "ACH", "Fedwire", "Visa"),
            plaidInstitutionHint = "U.S. Bank"
        ),
        BankCardInstitutionSpec(
            id = "pnc",
            name = "PNC Bank",
            shortLabel = "PNC",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US",
            defaultRoutingAba = "043000096",
            swiftBic = "PNCCUS33",
            cardNetworkHint = "Visa",
            supportedRails = listOf("Plaid Link", "ACH", "Fedwire", "Visa"),
            plaidInstitutionHint = "PNC Bank"
        ),
        BankCardInstitutionSpec(
            id = "truist",
            name = "Truist Bank",
            shortLabel = "Truist",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US",
            defaultRoutingAba = "061000104",
            swiftBic = "SNTRUS3A",
            cardNetworkHint = "Visa",
            supportedRails = listOf("Plaid Link", "ACH", "Fedwire", "Visa"),
            plaidInstitutionHint = "Truist"
        ),
        BankCardInstitutionSpec(
            id = "td_bank",
            name = "TD Bank",
            shortLabel = "TD Bank",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US",
            defaultRoutingAba = "211370545",
            swiftBic = "NRTHUS33",
            cardNetworkHint = "Visa",
            supportedRails = listOf("Plaid Link", "ACH", "Fedwire", "Visa"),
            plaidInstitutionHint = "TD Bank"
        ),
        BankCardInstitutionSpec(
            id = "goldman_marcus",
            name = "Goldman Sachs / Marcus",
            shortLabel = "Marcus / GS",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US",
            defaultRoutingAba = "124085024",
            swiftBic = "GSCRUS33",
            supportedRails = listOf("Plaid Link", "ACH", "Fedwire", "SWIFT"),
            plaidInstitutionHint = "Marcus by Goldman Sachs"
        ),
        BankCardInstitutionSpec(
            id = "charles_schwab",
            name = "Charles Schwab Bank",
            shortLabel = "Schwab",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US",
            defaultRoutingAba = "121202211",
            cardNetworkHint = "Visa Plus",
            supportedRails = listOf("Plaid Link", "ACH", "Visa Plus ATM", "Wire"),
            plaidInstitutionHint = "Charles Schwab"
        ),
        BankCardInstitutionSpec(
            id = "ally",
            name = "Ally Bank",
            shortLabel = "Ally",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US",
            defaultRoutingAba = "124003116",
            cardNetworkHint = "Mastercard",
            supportedRails = listOf("Plaid Link", "ACH", "Wire", "Mastercard"),
            plaidInstitutionHint = "Ally Bank"
        ),
        BankCardInstitutionSpec(
            id = "sofi",
            name = "SoFi Bank",
            shortLabel = "SoFi",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US",
            defaultRoutingAba = "031101334",
            cardNetworkHint = "Mastercard",
            supportedRails = listOf("Plaid Link", "ACH", "Mastercard"),
            plaidInstitutionHint = "SoFi"
        ),
        BankCardInstitutionSpec(
            id = "chime",
            name = "Chime (Bancorp / Stride)",
            shortLabel = "Chime",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US",
            defaultRoutingAba = "031101279",
            cardNetworkHint = "Visa",
            supportedRails = listOf("Plaid Link", "ACH", "Visa Debit"),
            plaidInstitutionHint = "Chime"
        ),
        BankCardInstitutionSpec(
            id = "hsbc",
            name = "HSBC Bank",
            shortLabel = "HSBC",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US/GB",
            defaultRoutingAba = "022000020",
            swiftBic = "MRMDUS33",
            cardNetworkHint = "Mastercard",
            supportedRails = listOf("Plaid Link", "ACH", "SWIFT", "IBAN"),
            plaidInstitutionHint = "HSBC"
        ),
        BankCardInstitutionSpec(
            id = "santander",
            name = "Santander Bank",
            shortLabel = "Santander",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US/EU",
            swiftBic = "BSCHESMM",
            cardNetworkHint = "Mastercard",
            supportedRails = listOf("Plaid Link", "SWIFT", "IBAN", "ACH"),
            plaidInstitutionHint = "Santander"
        ),
        BankCardInstitutionSpec(
            id = "bmo",
            name = "BMO Bank",
            shortLabel = "BMO",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US/CA",
            defaultRoutingAba = "071000288",
            swiftBic = "HATRUS44",
            cardNetworkHint = "Mastercard",
            supportedRails = listOf("Plaid Link", "ACH", "Fedwire", "SWIFT"),
            plaidInstitutionHint = "BMO"
        ),
        BankCardInstitutionSpec(
            id = "fifth_third",
            name = "Fifth Third Bank",
            shortLabel = "Fifth Third",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US",
            defaultRoutingAba = "042000314",
            swiftBic = "FTBCUS3C",
            cardNetworkHint = "Mastercard",
            supportedRails = listOf("Plaid Link", "ACH", "Fedwire"),
            plaidInstitutionHint = "Fifth Third Bank"
        ),
        BankCardInstitutionSpec(
            id = "regions",
            name = "Regions Bank",
            shortLabel = "Regions",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US",
            defaultRoutingAba = "062005690",
            swiftBic = "UPNBUS44",
            cardNetworkHint = "Visa",
            supportedRails = listOf("Plaid Link", "ACH", "Fedwire", "Visa"),
            plaidInstitutionHint = "Regions Bank"
        ),
        BankCardInstitutionSpec(
            id = "citizens",
            name = "Citizens Bank",
            shortLabel = "Citizens",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US",
            defaultRoutingAba = "011500120",
            swiftBic = "CTZIUS33",
            cardNetworkHint = "Mastercard",
            supportedRails = listOf("Plaid Link", "ACH", "Fedwire"),
            plaidInstitutionHint = "Citizens Bank"
        ),
        BankCardInstitutionSpec(
            id = "huntington",
            name = "Huntington National Bank",
            shortLabel = "Huntington",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US",
            defaultRoutingAba = "044000024",
            swiftBic = "HUNTUS33",
            cardNetworkHint = "Mastercard",
            supportedRails = listOf("Plaid Link", "ACH", "Fedwire"),
            plaidInstitutionHint = "Huntington"
        ),
        BankCardInstitutionSpec(
            id = "mt_bank",
            name = "M&T Bank",
            shortLabel = "M&T",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US",
            defaultRoutingAba = "022000046",
            swiftBic = "MANTUS33",
            cardNetworkHint = "Visa",
            supportedRails = listOf("Plaid Link", "ACH", "Fedwire"),
            plaidInstitutionHint = "M&T Bank"
        ),
        BankCardInstitutionSpec(
            id = "keybank",
            name = "KeyBank",
            shortLabel = "KeyBank",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US",
            defaultRoutingAba = "041001039",
            swiftBic = "KEYBUS33",
            cardNetworkHint = "Mastercard",
            supportedRails = listOf("Plaid Link", "ACH", "Fedwire"),
            plaidInstitutionHint = "KeyBank"
        ),
        BankCardInstitutionSpec(
            id = "first_citizens",
            name = "First Citizens Bank",
            shortLabel = "First Citizens",
            category = InstitutionCategory.MAINSTREAM_BANK,
            country = "US",
            defaultRoutingAba = "053100300",
            swiftBic = "FCBTUS33",
            cardNetworkHint = "Visa",
            supportedRails = listOf("Plaid Link", "ACH", "Fedwire"),
            plaidInstitutionHint = "First Citizens Bank"
        ),

        // Major Credit Unions
        BankCardInstitutionSpec(
            id = "navy_federal",
            name = "Navy Federal Credit Union",
            shortLabel = "Navy Federal",
            category = InstitutionCategory.CREDIT_UNION,
            country = "US",
            defaultRoutingAba = "256074974",
            cardNetworkHint = "Visa",
            supportedRails = listOf("Plaid Link", "ACH", "Fedwire", "Visa"),
            plaidInstitutionHint = "Navy Federal Credit Union"
        ),
        BankCardInstitutionSpec(
            id = "usaa",
            name = "USAA Federal Savings Bank",
            shortLabel = "USAA",
            category = InstitutionCategory.CREDIT_UNION,
            country = "US",
            defaultRoutingAba = "314074269",
            cardNetworkHint = "Visa",
            supportedRails = listOf("Plaid Link", "ACH", "Fedwire", "Visa / Amex"),
            plaidInstitutionHint = "USAA"
        )
    )

    fun search(
        query: String = "",
        category: InstitutionCategory? = null
    ): List<BankCardInstitutionSpec> {
        val q = query.trim().lowercase(Locale.US)
        return institutions.filter { inst ->
            val catOk = category == null || inst.category == category
            val queryOk = q.isEmpty() ||
                inst.name.lowercase(Locale.US).contains(q) ||
                inst.shortLabel.lowercase(Locale.US).contains(q) ||
                inst.defaultRoutingAba.contains(q) ||
                inst.swiftBic.lowercase(Locale.US).contains(q) ||
                inst.cardNetworkHint.lowercase(Locale.US).contains(q) ||
                inst.supportedRails.any { it.lowercase(Locale.US).contains(q) }
            catOk && queryOk
        }
    }
}
