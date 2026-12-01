package com.example.core

/**
 * Cryptographic & format validation for multi-chain public addresses.
 * Rejects private key formats (WIF, extended xprv/tprv, 64-hex raw secrets)
 * in watch-only/validator contexts for safety.
 */
object AddressValidator {

    enum class AddressFamily {
        BITCOIN_SEGWIT,
        BITCOIN_LEGACY,
        LITECOIN,
        DOGECOIN,
        EVM_HEX,
        SOLANA,
        XRP,
        GENERIC_PUBLIC,
        REJECTED_SECRET,
        INVALID
    }

    data class AddressValidationResult(
        val valid: Boolean,
        val family: AddressFamily,
        val classification: String,
        val networkHint: String,
        val normalizedAddress: String,
        val canQueryMempoolMainnet: Boolean = false,
        val canQueryMempoolTestnet4: Boolean = false,
        val canQueryEvmRpc: Boolean = false,
        val canQueryLitecoin: Boolean = false,
        val canQueryDogecoin: Boolean = false,
        val canQuerySolana: Boolean = false,
        val canQueryXrp: Boolean = false,
        val errorMessage: String? = null
    )

    private val EVM_REGEX = Regex("^0x[0-9a-fA-F]{40}$")
    private val RAW_SECRET_HEX_REGEX = Regex("^(0x)?[0-9a-fA-F]{64}$")
    private val SOLANA_B58_REGEX = Regex("^[1-9A-HJ-NP-Za-km-z]{32,44}$")
    private val XRP_REGEX = Regex("^r[1-9A-HJ-NP-Za-km-z]{24,34}$")

    fun validatePublicAddress(rawInput: String, chainNameHint: String = ""): AddressValidationResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return AddressValidationResult(
                valid = false,
                family = AddressFamily.INVALID,
                classification = "Empty",
                networkHint = "Unknown",
                normalizedAddress = "",
                errorMessage = "Enter a public blockchain address"
            )
        }

        // Guard against accidental private key or mnemonic entry
        val wordCount = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }.size
        if (wordCount >= 12) {
            return AddressValidationResult(
                valid = false,
                family = AddressFamily.REJECTED_SECRET,
                classification = "Mnemonic Rejected",
                networkHint = "Blocked",
                normalizedAddress = "",
                errorMessage = "Watch-only & validator mode rejects mnemonic seed phrases for safety."
            )
        }
        if (trimmed.startsWith("xprv") || trimmed.startsWith("tprv") || trimmed.startsWith("zprv")) {
            return AddressValidationResult(
                valid = false,
                family = AddressFamily.REJECTED_SECRET,
                classification = "Extended Private Key Rejected",
                networkHint = "Blocked",
                normalizedAddress = "",
                errorMessage = "Private extended keys (xprv/tprv/zprv) are blocked. Use public addresses only."
            )
        }
        if (RAW_SECRET_HEX_REGEX.matches(trimmed)) {
            return AddressValidationResult(
                valid = false,
                family = AddressFamily.REJECTED_SECRET,
                classification = "256-bit Hex Key Rejected",
                networkHint = "Blocked",
                normalizedAddress = "",
                errorMessage = "64-char raw private hex values are blocked in watch-only/validator mode."
            )
        }

        // 1. Check Bech32 / Bech32m (Bitcoin bc1/tb1 & Litecoin ltc1)
        val lower = trimmed.lowercase()
        if (lower.startsWith("bc1") || lower.startsWith("tb1") || lower.startsWith("bcrt1")) {
            val segwit = Bech32Codec.inspectSegwitAddress(trimmed)
            if (segwit.valid) {
                val isMainnet = segwit.hrp == "bc"
                val isTestnet = segwit.hrp == "tb"
                return AddressValidationResult(
                    valid = true,
                    family = AddressFamily.BITCOIN_SEGWIT,
                    classification = "${segwit.encoding.label} · ${segwit.scriptTypeLabel}",
                    networkHint = segwit.networkLabel,
                    normalizedAddress = lower,
                    canQueryMempoolMainnet = isMainnet,
                    canQueryMempoolTestnet4 = isTestnet
                )
            }
            return AddressValidationResult(
                valid = false,
                family = AddressFamily.INVALID,
                classification = "Invalid Bech32/m",
                networkHint = "Bitcoin",
                normalizedAddress = trimmed,
                errorMessage = segwit.errorMessage ?: "Invalid Bech32 checksum"
            )
        }

        if (lower.startsWith("ltc1")) {
            val decoded = Bech32Codec.decode(trimmed)
            if (decoded.encoding != Bech32Codec.Encoding.INVALID && decoded.hrp == "ltc" && decoded.data.isNotEmpty()) {
                return AddressValidationResult(
                    valid = true,
                    family = AddressFamily.LITECOIN,
                    classification = "${decoded.encoding.label} · Litecoin Native SegWit",
                    networkHint = "Litecoin Mainnet",
                    normalizedAddress = lower,
                    canQueryLitecoin = true
                )
            }
            return AddressValidationResult(
                valid = false,
                family = AddressFamily.INVALID,
                classification = "Invalid Litecoin Bech32",
                networkHint = "Litecoin",
                normalizedAddress = trimmed,
                errorMessage = "Invalid ltc1 Bech32/Bech32m checksum"
            )
        }

        // 2. Check EVM 0x address (Ethereum, Polygon, Arbitrum, Base, BSC, Avalanche C-Chain)
        if (trimmed.startsWith("0x", ignoreCase = true)) {
            return if (EVM_REGEX.matches(trimmed)) {
                AddressValidationResult(
                    valid = true,
                    family = AddressFamily.EVM_HEX,
                    classification = "EVM 20-byte Account / Contract",
                    networkHint = chainNameHint.ifBlank { "Ethereum / EVM Multi-Chain" },
                    normalizedAddress = trimmed,
                    canQueryEvmRpc = true
                )
            } else {
                AddressValidationResult(
                    valid = false,
                    family = AddressFamily.INVALID,
                    classification = "Invalid EVM Hex",
                    networkHint = "EVM",
                    normalizedAddress = trimmed,
                    errorMessage = "EVM address must be 0x followed by exactly 40 hex characters"
                )
            }
        }

        // 3. Check Base58Check (Bitcoin P2PKH/P2SH, Litecoin L/M, Dogecoin D/9/A, or WIF rejection)
        val b58 = Base58Codec.inspectCheck(trimmed)
        if (b58.valid) {
            val version = b58.versionByte ?: -1
            if (version == 0x80 || version == 0xEF || version == 0xB0 || version == 0x9E) {
                return AddressValidationResult(
                    valid = false,
                    family = AddressFamily.REJECTED_SECRET,
                    classification = "WIF Private Key Rejected",
                    networkHint = "Blocked",
                    normalizedAddress = "",
                    errorMessage = "Wallet Import Format (WIF) private keys are blocked in watch-only/validator mode."
                )
            }
            if (b58.payload.size == 21) {
                when (version) {
                    0x30, 0x32 -> return AddressValidationResult(
                        valid = true,
                        family = AddressFamily.LITECOIN,
                        classification = "Litecoin Base58Check (${if (version == 0x30) "P2PKH L..." else "P2SH M..."})",
                        networkHint = "Litecoin Mainnet",
                        normalizedAddress = trimmed,
                        canQueryLitecoin = true
                    )
                    0x1E, 0x16 -> return AddressValidationResult(
                        valid = true,
                        family = AddressFamily.DOGECOIN,
                        classification = "Dogecoin Base58Check (${if (version == 0x1E) "P2PKH D..." else "P2SH"})",
                        networkHint = "Dogecoin Mainnet",
                        normalizedAddress = trimmed,
                        canQueryDogecoin = true
                    )
                }
            }
            val isMain = version == 0x00 || version == 0x05
            val isTest = version == 0x6F || version == 0xC4
            return AddressValidationResult(
                valid = true,
                family = AddressFamily.BITCOIN_LEGACY,
                classification = "Base58Check · ${b58.prefixDescription}",
                networkHint = when {
                    isMain -> "Mainnet"
                    isTest -> "Testnet / Signet"
                    else -> chainNameHint.ifBlank { "Base58Check Network" }
                },
                normalizedAddress = trimmed,
                canQueryMempoolMainnet = isMain && b58.payload.size == 21,
                canQueryMempoolTestnet4 = isTest && b58.payload.size == 21
            )
        }

        // 4. XRP Ledger Classic r-address
        if (XRP_REGEX.matches(trimmed) && (chainNameHint.isBlank() || chainNameHint.contains("XRP", true) || chainNameHint.contains("Ripple", true))) {
            return AddressValidationResult(
                valid = true,
                family = AddressFamily.XRP,
                classification = "XRP Ledger Classic Account",
                networkHint = "XRP Ledger Mainnet",
                normalizedAddress = trimmed,
                canQueryXrp = true
            )
        }

        // 5. Solana Base58 Public Key (32..44 Base58 chars, non-checksum)
        if (SOLANA_B58_REGEX.matches(trimmed) && (chainNameHint.contains("Solana", ignoreCase = true) || trimmed.length in 43..44)) {
            return AddressValidationResult(
                valid = true,
                family = AddressFamily.SOLANA,
                classification = "Solana Ed25519 Public Key",
                networkHint = "Solana Mainnet",
                normalizedAddress = trimmed,
                canQuerySolana = true
            )
        }

        return AddressValidationResult(
            valid = false,
            family = AddressFamily.INVALID,
            classification = "Unrecognized Format",
            networkHint = "Unknown",
            normalizedAddress = trimmed,
            errorMessage = b58.error ?: "Address failed Bech32, Base58Check, EVM 0x, Solana, and XRP validation"
        )
    }
}
