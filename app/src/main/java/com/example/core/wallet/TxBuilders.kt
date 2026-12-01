package com.example.core.wallet

import com.example.core.Base58Codec
import com.example.core.Bech32Codec
import com.example.core.BitcoinCrypto
import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode

data class BitcoinUtxo(
    val txid: String,
    val vout: Int,
    val valueSats: Long,
    val scriptPubKeyHex: String = "",
    val confirmations: Int = 0
)

data class SignedBitcoinTx(
    val rawHex: String,
    val txid: String,
    val virtualBytes: Int,
    val feeSats: Long,
    val changeSats: Long,
    val inputsUsed: List<BitcoinUtxo>,
    val recipientScriptHex: String
)

data class SignedEvmTx(
    val rawHex: String,
    val txHash: String,
    val fromAddress: String,
    val toAddress: String,
    val nonce: Long,
    val chainId: Long
)

data class Erc20TokenSpec(
    val symbol: String,
    val name: String,
    val contractAddress: String,
    val decimals: Int,
    val chainId: Long
)

data class Erc20BalanceSnapshot(
    val token: Erc20TokenSpec,
    val rawUnits: BigInteger,
    val formattedBalance: String
)

/**
 * Pure Kotlin UTXO (Bitcoin BIP-143 SegWit / Legacy P2PKH, Litecoin, Dogecoin)
 * and EVM (RLP + EIP-155 + EIP-20 token ABI) transaction builder & ECDSA signer.
 */
object BitcoinTxBuilder {

    private const val DUST_LIMIT_SATS = 546L
    private const val SIGHASH_ALL = 0x01

    fun decodeAddressToScriptPubKey(address: String): ByteArray {
        val trimmed = address.trim()
        require(trimmed.isNotEmpty()) { "Recipient address cannot be empty" }

        // 1. Check Bech32 / Bech32m (bc1, tb1, ltc1)
        val lower = trimmed.lowercase()
        if (lower.startsWith("bc1") || lower.startsWith("tb1") || lower.startsWith("ltc1")) {
            val decoded = Bech32Codec.decode(trimmed)
            require(decoded.encoding != Bech32Codec.Encoding.INVALID && decoded.data.isNotEmpty()) {
                "Invalid Bech32/Bech32m address checksum"
            }
            val witVer = decoded.data[0]
            require(witVer in 0..16) { "Invalid witness version $witVer" }
            val prog = Bech32Codec.convertBits(
                decoded.data.copyOfRange(1, decoded.data.size),
                fromBits = 5,
                toBits = 8,
                pad = false
            ) ?: throw IllegalArgumentException("Invalid witness program padding")
            require(prog.size in 2..40) { "Invalid witness program length" }
            val opVer = if (witVer == 0) 0x00 else (0x50 + witVer)
            return byteArrayOf(opVer.toByte(), prog.size.toByte()) + prog
        }

        // 2. Check Base58Check (P2PKH / P2SH for Bitcoin, Litecoin, Dogecoin)
        val check = Base58Codec.inspectCheck(trimmed)
        require(check.valid && check.payload.size == 21) {
            check.error ?: "Invalid Base58Check address"
        }
        val ver = check.payload[0].toInt() and 0xFF
        val hash20 = check.payload.copyOfRange(1, 21)
        return when (ver) {
            0x00, 0x6f, 0x30, 0x1E ->
                byteArrayOf(0x76, 0xa9.toByte(), 0x14) + hash20 + byteArrayOf(0x88.toByte(), 0xac.toByte())
            0x05, 0xc4, 0x32, 0x16 ->
                byteArrayOf(0xa9.toByte(), 0x14) + hash20 + byteArrayOf(0x87.toByte())
            else -> throw IllegalArgumentException("Unsupported Base58 address version 0x${ver.toString(16)}")
        }
    }

    fun buildAndSign(
        utxos: List<BitcoinUtxo>,
        senderAddress: String,
        recipientAddress: String,
        amountSats: Long,
        feeRateSatPerVb: Long,
        changeAddress: String,
        privateKey32: ByteArray,
        compressedPubKey: Boolean = true
    ): SignedBitcoinTx {
        require(amountSats >= DUST_LIMIT_SATS) {
            "Send amount must be at least $DUST_LIMIT_SATS satoshis (dust threshold)"
        }
        require(feeRateSatPerVb >= 1L) { "Fee rate must be at least 1 sat/vB" }
        require(utxos.isNotEmpty()) { "No spendable UTXOs available" }

        val recipientScript = decodeAddressToScriptPubKey(recipientAddress)
        val changeScript = decodeAddressToScriptPubKey(changeAddress)
        val senderScript = decodeAddressToScriptPubKey(senderAddress)
        val pubKey = Secp256k1.derivePublicKey(privateKey32, compressed = compressedPubKey)
        val keyHash20 = BitcoinCrypto.hash160(pubKey)

        val isSegwitInput = senderScript.size == 22 && senderScript[0].toInt() == 0x00 && senderScript[1].toInt() == 0x14
        val perInputVb = if (isSegwitInput) 68 else 148
        val recipientOutVb = if (recipientScript.size <= 22) 31 else 43
        val changeOutVb = if (changeScript.size <= 22) 31 else 34

        val sortedUtxos = utxos.sortedByDescending { it.valueSats }
        val selected = mutableListOf<BitcoinUtxo>()
        var totalIn = 0L
        var estimatedFee = 0L
        var hasChange = false
        var sufficient = false

        for (utxo in sortedUtxos) {
            selected.add(utxo)
            totalIn += utxo.valueSats

            val vbWithChange = 11 + (selected.size * perInputVb) + recipientOutVb + changeOutVb
            val feeWithChange = vbWithChange * feeRateSatPerVb
            val surplusAfterChangeFee = totalIn - amountSats - feeWithChange

            if (surplusAfterChangeFee >= DUST_LIMIT_SATS) {
                estimatedFee = feeWithChange
                hasChange = true
                sufficient = true
                break
            }

            val vbNoChange = 11 + (selected.size * perInputVb) + recipientOutVb
            val feeNoChange = vbNoChange * feeRateSatPerVb
            if (totalIn >= amountSats + feeNoChange) {
                estimatedFee = totalIn - amountSats
                hasChange = false
                sufficient = true
                break
            }
        }

        if (!sufficient || totalIn < amountSats + estimatedFee || selected.isEmpty()) {
            val minNeededFee = (11 + utxos.size * perInputVb + recipientOutVb) * feeRateSatPerVb
            val maxSpendable = (utxos.sumOf { it.valueSats } - minNeededFee).coerceAtLeast(0L)
            throw IllegalStateException(
                "Insufficient UTXO balance: need ${amountSats + minNeededFee} sats, available $totalIn sats (max send ~$maxSpendable sats)."
            )
        }

        val changeSats = if (hasChange) (totalIn - amountSats - estimatedFee) else 0L
        val outputs = mutableListOf<Pair<Long, ByteArray>>()
        outputs.add(amountSats to recipientScript)
        if (changeSats >= DUST_LIMIT_SATS) {
            outputs.add(changeSats to changeScript)
        }

        val witnessStacks = if (isSegwitInput) {
            signBip143SegwitInputs(
                inputs = selected,
                outputs = outputs,
                keyHash20 = keyHash20,
                pubKey = pubKey,
                privateKey32 = privateKey32
            )
        } else {
            null
        }

        val legacyInputScripts = if (!isSegwitInput) {
            signLegacyP2pkhInputs(
                inputs = selected,
                outputs = outputs,
                senderScript = senderScript,
                pubKey = pubKey,
                privateKey32 = privateKey32
            )
        } else {
            selected.map { ByteArray(0) }
        }

        val legacyBytes = serializeLegacyTx(selected, legacyInputScripts, outputs)
        val txid = BitcoinCrypto.bytesToReversedHex(BitcoinCrypto.doubleSha256(legacyBytes))

        val finalBytes = if (isSegwitInput && witnessStacks != null) {
            serializeSegwitTx(selected, outputs, witnessStacks)
        } else {
            legacyBytes
        }

        val totalWeight = if (isSegwitInput) {
            legacyBytes.size * 3 + finalBytes.size
        } else {
            legacyBytes.size * 4
        }
        val actualVBytes = (totalWeight + 3) / 4

        return SignedBitcoinTx(
            rawHex = BitcoinCrypto.bytesToHex(finalBytes),
            txid = txid,
            virtualBytes = actualVBytes,
            feeSats = totalIn - outputs.sumOf { it.first },
            changeSats = changeSats,
            inputsUsed = selected,
            recipientScriptHex = BitcoinCrypto.bytesToHex(recipientScript)
        )
    }

    private fun signBip143SegwitInputs(
        inputs: List<BitcoinUtxo>,
        outputs: List<Pair<Long, ByteArray>>,
        keyHash20: ByteArray,
        pubKey: ByteArray,
        privateKey32: ByteArray
    ): List<List<ByteArray>> {
        val prevoutsOut = ByteArrayOutputStream()
        for (inp in inputs) {
            prevoutsOut.write(txidToLittleEndianBytes(inp.txid))
            writeUint32LE(prevoutsOut, inp.vout.toLong())
        }
        val hashPrevouts = BitcoinCrypto.doubleSha256(prevoutsOut.toByteArray())

        val seqOut = ByteArrayOutputStream()
        repeat(inputs.size) { writeUint32LE(seqOut, 0xFFFFFFFDL) }
        val hashSequence = BitcoinCrypto.doubleSha256(seqOut.toByteArray())

        val outsStream = ByteArrayOutputStream()
        for ((value, script) in outputs) {
            writeUint64LE(outsStream, value)
            HdWalletEngine.writeCompactSize(outsStream, script.size.toLong())
            outsStream.write(script)
        }
        val hashOutputs = BitcoinCrypto.doubleSha256(outsStream.toByteArray())

        val scriptCode = byteArrayOf(0x19, 0x76, 0xa9.toByte(), 0x14) + keyHash20 + byteArrayOf(0x88.toByte(), 0xac.toByte())

        return inputs.map { inp ->
            val preimage = ByteArrayOutputStream()
            writeUint32LE(preimage, 2L)
            preimage.write(hashPrevouts)
            preimage.write(hashSequence)
            preimage.write(txidToLittleEndianBytes(inp.txid))
            writeUint32LE(preimage, inp.vout.toLong())
            preimage.write(scriptCode)
            writeUint64LE(preimage, inp.valueSats)
            writeUint32LE(preimage, 0xFFFFFFFDL)
            preimage.write(hashOutputs)
            writeUint32LE(preimage, 0L)
            writeUint32LE(preimage, SIGHASH_ALL.toLong())

            val sigHash = BitcoinCrypto.doubleSha256(preimage.toByteArray())
            val sigDer = Secp256k1.ecdsaSign(sigHash, privateKey32).toDer() + byteArrayOf(SIGHASH_ALL.toByte())
            listOf(sigDer, pubKey)
        }
    }

    private fun signLegacyP2pkhInputs(
        inputs: List<BitcoinUtxo>,
        outputs: List<Pair<Long, ByteArray>>,
        senderScript: ByteArray,
        pubKey: ByteArray,
        privateKey32: ByteArray
    ): List<ByteArray> {
        return inputs.indices.map { idx ->
            val placeholderScripts = inputs.indices.map { i ->
                if (i == idx) senderScript else ByteArray(0)
            }
            val preimage = serializeLegacyTx(inputs, placeholderScripts, outputs) +
                byteArrayOf(SIGHASH_ALL.toByte(), 0x00, 0x00, 0x00)
            val sigHash = BitcoinCrypto.doubleSha256(preimage)
            val sigWithType = Secp256k1.ecdsaSign(sigHash, privateKey32).toDer() + byteArrayOf(SIGHASH_ALL.toByte())
            val scriptSig = ByteArrayOutputStream()
            writePushData(scriptSig, sigWithType)
            writePushData(scriptSig, pubKey)
            scriptSig.toByteArray()
        }
    }

    private fun serializeLegacyTx(
        inputs: List<BitcoinUtxo>,
        scriptSigs: List<ByteArray>,
        outputs: List<Pair<Long, ByteArray>>
    ): ByteArray {
        val out = ByteArrayOutputStream()
        writeUint32LE(out, 2L)
        HdWalletEngine.writeCompactSize(out, inputs.size.toLong())
        for (i in inputs.indices) {
            out.write(txidToLittleEndianBytes(inputs[i].txid))
            writeUint32LE(out, inputs[i].vout.toLong())
            val script = scriptSigs[i]
            HdWalletEngine.writeCompactSize(out, script.size.toLong())
            out.write(script)
            writeUint32LE(out, 0xFFFFFFFDL)
        }
        HdWalletEngine.writeCompactSize(out, outputs.size.toLong())
        for ((value, script) in outputs) {
            writeUint64LE(out, value)
            HdWalletEngine.writeCompactSize(out, script.size.toLong())
            out.write(script)
        }
        writeUint32LE(out, 0L)
        return out.toByteArray()
    }

    private fun serializeSegwitTx(
        inputs: List<BitcoinUtxo>,
        outputs: List<Pair<Long, ByteArray>>,
        witnesses: List<List<ByteArray>>
    ): ByteArray {
        val out = ByteArrayOutputStream()
        writeUint32LE(out, 2L)
        out.write(0x00)
        out.write(0x01)
        HdWalletEngine.writeCompactSize(out, inputs.size.toLong())
        for (inp in inputs) {
            out.write(txidToLittleEndianBytes(inp.txid))
            writeUint32LE(out, inp.vout.toLong())
            out.write(0x00)
            writeUint32LE(out, 0xFFFFFFFDL)
        }
        HdWalletEngine.writeCompactSize(out, outputs.size.toLong())
        for ((value, script) in outputs) {
            writeUint64LE(out, value)
            HdWalletEngine.writeCompactSize(out, script.size.toLong())
            out.write(script)
        }
        for (stack in witnesses) {
            HdWalletEngine.writeCompactSize(out, stack.size.toLong())
            for (item in stack) {
                HdWalletEngine.writeCompactSize(out, item.size.toLong())
                out.write(item)
            }
        }
        writeUint32LE(out, 0L)
        return out.toByteArray()
    }

    private fun txidToLittleEndianBytes(txidHex: String): ByteArray {
        val bytes = BitcoinCrypto.hexToBytesOrNull(txidHex.trim())
            ?: throw IllegalArgumentException("Invalid UTXO txid hex")
        require(bytes.size == 32) { "UTXO txid must be 32 bytes" }
        return bytes.reversedArray()
    }

    private fun writePushData(out: ByteArrayOutputStream, data: ByteArray) {
        require(data.size < 0x4C) { "Push data exceeds OP_PUSHDATA direct length" }
        out.write(data.size)
        out.write(data)
    }

    private fun writeUint32LE(out: ByteArrayOutputStream, value: Long) {
        out.write((value and 0xFF).toInt())
        out.write(((value ushr 8) and 0xFF).toInt())
        out.write(((value ushr 16) and 0xFF).toInt())
        out.write(((value ushr 24) and 0xFF).toInt())
    }

    private fun writeUint64LE(out: ByteArrayOutputStream, value: Long) {
        for (i in 0 until 8) {
            out.write(((value ushr (i * 8)) and 0xFF).toInt())
        }
    }
}

object EvmTxBuilder {

    fun buildAndSignLegacyEip155(
        nonce: Long,
        gasPriceWei: BigInteger,
        gasLimit: Long,
        toAddress: String,
        valueWei: BigInteger,
        dataHex: String = "",
        chainId: Long,
        privateKey32: ByteArray
    ): SignedEvmTx {
        require(nonce >= 0L) { "Nonce must be >= 0" }
        require(gasPriceWei > BigInteger.ZERO) { "Gas price must be > 0 wei" }
        require(gasLimit >= 21_000L) { "Gas limit must be >= 21000" }
        require(valueWei >= BigInteger.ZERO) { "Value cannot be negative" }

        val cleanTo = toAddress.trim().removePrefix("0x").removePrefix("0X")
        val toBytes = if (cleanTo.isEmpty()) {
            ByteArray(0)
        } else {
            val bytes = BitcoinCrypto.hexToBytesOrNull(cleanTo)
                ?: throw IllegalArgumentException("Invalid Ethereum recipient hex")
            require(bytes.size == 20) { "Ethereum address must be 20 bytes" }
            bytes
        }
        val cleanData = dataHex.trim().removePrefix("0x").removePrefix("0X")
        val dataBytes = if (cleanData.isEmpty()) {
            ByteArray(0)
        } else {
            BitcoinCrypto.hexToBytesOrNull(cleanData)
                ?: throw IllegalArgumentException("Invalid EVM call data hex")
        }

        val unsignedItems = listOf(
            encodeBigInt(BigInteger.valueOf(nonce)),
            encodeBigInt(gasPriceWei),
            encodeBigInt(BigInteger.valueOf(gasLimit)),
            encodeBytes(toBytes),
            encodeBigInt(valueWei),
            encodeBytes(dataBytes),
            encodeBigInt(BigInteger.valueOf(chainId)),
            encodeBytes(ByteArray(0)),
            encodeBytes(ByteArray(0))
        )
        val unsignedRlp = encodeList(unsignedItems)
        val sigHash = BitcoinCrypto.keccak256(unsignedRlp)
        val sig = Secp256k1.ecdsaSign(sigHash, privateKey32)
        val eip155V = BigInteger.valueOf(chainId * 2L + 35L + sig.recoveryId.toLong())

        val signedItems = listOf(
            encodeBigInt(BigInteger.valueOf(nonce)),
            encodeBigInt(gasPriceWei),
            encodeBigInt(BigInteger.valueOf(gasLimit)),
            encodeBytes(toBytes),
            encodeBigInt(valueWei),
            encodeBytes(dataBytes),
            encodeBigInt(eip155V),
            encodeBigInt(sig.r),
            encodeBigInt(sig.s)
        )
        val rawTx = encodeList(signedItems)
        val txHash = "0x" + BitcoinCrypto.bytesToHex(BitcoinCrypto.keccak256(rawTx))
        val fromAddr = HdWalletEngine.deriveEthereumAddress(privateKey32)

        return SignedEvmTx(
            rawHex = "0x" + BitcoinCrypto.bytesToHex(rawTx),
            txHash = txHash,
            fromAddress = fromAddr,
            toAddress = if (toBytes.isEmpty()) "(contract deploy)" else HdWalletEngine.toEip55ChecksumAddress(cleanTo),
            nonce = nonce,
            chainId = chainId
        )
    }

    fun encodeBigInt(value: BigInteger): ByteArray {
        if (value == BigInteger.ZERO) return encodeBytes(ByteArray(0))
        val raw = value.toByteArray()
        val unsigned = if (raw.size > 1 && raw[0].toInt() == 0) raw.copyOfRange(1, raw.size) else raw
        return encodeBytes(unsigned)
    }

    fun encodeBytes(bytes: ByteArray): ByteArray {
        if (bytes.size == 1 && (bytes[0].toInt() and 0xFF) < 0x80) {
            return bytes
        }
        return encodeLength(bytes.size, 0x80) + bytes
    }

    fun encodeList(encodedItems: List<ByteArray>): ByteArray {
        val body = ByteArrayOutputStream()
        for (item in encodedItems) body.write(item)
        val payload = body.toByteArray()
        return encodeLength(payload.size, 0xC0) + payload
    }

    private fun encodeLength(len: Int, offset: Int): ByteArray {
        if (len < 56) {
            return byteArrayOf((offset + len).toByte())
        }
        val lenBytes = BigInteger.valueOf(len.toLong()).toByteArray().let {
            if (it.size > 1 && it[0].toInt() == 0) it.copyOfRange(1, it.size) else it
        }
        return byteArrayOf((offset + 55 + lenBytes.size).toByte()) + lenBytes
    }
}

/**
 * EIP-20 ABI calldata encoder & verified mainnet contract directory for USDC, USDT, WBTC, and DAI.
 */
object Erc20Codec {

    private val KNOWN_TOKENS: List<Erc20TokenSpec> = listOf(
        // Ethereum Mainnet (1)
        Erc20TokenSpec("USDC", "USD Coin", "0xA0b86991c6218b36c1d19D4a2e9Eb0cE3606eB48", 6, 1L),
        Erc20TokenSpec("USDT", "Tether USD", "0xdAC17F958D2ee523a2206206994597C13D831ec7", 6, 1L),
        Erc20TokenSpec("WBTC", "Wrapped BTC", "0x2260FAC5E5542a773Aa44fBCfeDf7C193bc2C599", 8, 1L),
        Erc20TokenSpec("DAI", "Dai Stablecoin", "0x6B175474E89094C44Da98b954EedeAC495271d0F", 18, 1L),
        // Polygon PoS (137)
        Erc20TokenSpec("USDC", "USD Coin", "0x3c499c542cEF5E3811e1192ce70d8cC03d5c3359", 6, 137L),
        Erc20TokenSpec("USDT", "Tether USD", "0xc2132D05D31c914a87C6611C10748AEb04B58e8F", 6, 137L),
        // Arbitrum One (42161)
        Erc20TokenSpec("USDC", "USD Coin", "0xaf88d065e77c8cC2239327C5EDb3A432268e5831", 6, 42161L),
        Erc20TokenSpec("USDT", "Tether USD", "0xFd086bC7CD5C481DCC9C85ebE478A1C0b69FCbb9", 6, 42161L),
        // Base (8453)
        Erc20TokenSpec("USDC", "USD Coin", "0x833589fCD6eDb6E08f4c7C32D4f71b54bdA02913", 6, 8453L),
        // BNB Smart Chain (56)
        Erc20TokenSpec("USDC", "USD Coin", "0x8AC76a51cc950d9822D68b83fE1Ad97B32Cd580d", 18, 56L),
        Erc20TokenSpec("USDT", "Tether USD", "0x55d398326f99059fF775485246999027B3197955", 18, 56L),
        // Avalanche C-Chain (43114)
        Erc20TokenSpec("USDC", "USD Coin", "0xB97EF9Ef8734C71904D8002F8b6Bc66Dd9c48a6E", 6, 43114L),
        Erc20TokenSpec("USDT", "Tether USD", "0x9702230A8Ea53601f5cD2dc00fDBc13d4dF4A8c7", 6, 43114L)
    )

    fun tokensForChain(chainId: Long): List<Erc20TokenSpec> =
        KNOWN_TOKENS.filter { it.chainId == chainId }

    fun encodeBalanceOf(ownerAddress: String): String =
        "0x70a08231" + padAddress20(ownerAddress)

    fun encodeTransfer(toAddress: String, rawAmount: BigInteger): String =
        "0xa9059cbb" + padAddress20(toAddress) + padUint256(rawAmount)

    fun encodeApprove(spenderAddress: String, rawAmount: BigInteger): String =
        "0x095ea7b3" + padAddress20(spenderAddress) + padUint256(rawAmount)

    fun decimalToRawUnits(amount: BigDecimal, decimals: Int): BigInteger =
        amount.multiply(BigDecimal.TEN.pow(decimals)).setScale(0, RoundingMode.DOWN).toBigInteger()

    fun formatRawUnits(raw: BigInteger, decimals: Int): String =
        BigDecimal(raw).divide(BigDecimal.TEN.pow(decimals), minOf(decimals, 6), RoundingMode.DOWN)
            .stripTrailingZeros().toPlainString()

    private fun padAddress20(address: String): String {
        val clean = address.trim().removePrefix("0x").removePrefix("0X").lowercase()
        require(clean.length == 40 && clean.all { it in '0'..'9' || it in 'a'..'f' }) {
            "Invalid 20-byte EVM address '$address'"
        }
        return clean.padStart(64, '0')
    }

    private fun padUint256(value: BigInteger): String {
        require(value >= BigInteger.ZERO) { "ERC-20 uint256 cannot be negative" }
        val hex = value.toString(16)
        require(hex.length <= 64) { "uint256 overflow" }
        return hex.padStart(64, '0')
    }
}
