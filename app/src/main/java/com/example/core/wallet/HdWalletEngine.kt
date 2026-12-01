package com.example.core.wallet

import com.example.core.Base58Codec
import com.example.core.Bech32Codec
import com.example.core.BitcoinCrypto
import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.nio.ByteBuffer
import java.util.Base64

enum class WalletNetwork(
    val id: String,
    val displayName: String,
    val ticker: String,
    val isMainnet: Boolean,
    val coinType: Int,
    val bech32Hrp: String,
    val p2pkhVersion: Int,
    val p2shVersion: Int,
    val wifVersion: Int,
    val xpubVersion: Int,
    val xprvVersion: Int,
    val defaultPurpose: Int,
    val evmChainId: Long
) {
    BTC_MAINNET(
        id = "btc_mainnet",
        displayName = "Bitcoin Mainnet",
        ticker = "BTC",
        isMainnet = true,
        coinType = 0,
        bech32Hrp = "bc",
        p2pkhVersion = 0x00,
        p2shVersion = 0x05,
        wifVersion = 0x80,
        xpubVersion = 0x04b24746, // zpub (BIP-84)
        xprvVersion = 0x04b2430c,
        defaultPurpose = 84,
        evmChainId = 0L
    ),
    ETH_MAINNET(
        id = "eth_mainnet",
        displayName = "Ethereum Mainnet",
        ticker = "ETH",
        isMainnet = true,
        coinType = 60,
        bech32Hrp = "",
        p2pkhVersion = 0,
        p2shVersion = 0,
        wifVersion = 0,
        xpubVersion = 0x0488B21E,
        xprvVersion = 0x0488ADE4,
        defaultPurpose = 44,
        evmChainId = 1L
    ),
    POLYGON_MAINNET(
        id = "polygon_mainnet",
        displayName = "Polygon PoS",
        ticker = "MATIC",
        isMainnet = true,
        coinType = 60,
        bech32Hrp = "",
        p2pkhVersion = 0,
        p2shVersion = 0,
        wifVersion = 0,
        xpubVersion = 0x0488B21E,
        xprvVersion = 0x0488ADE4,
        defaultPurpose = 44,
        evmChainId = 137L
    ),
    ARBITRUM_MAINNET(
        id = "arbitrum_mainnet",
        displayName = "Arbitrum One",
        ticker = "ETH",
        isMainnet = true,
        coinType = 60,
        bech32Hrp = "",
        p2pkhVersion = 0,
        p2shVersion = 0,
        wifVersion = 0,
        xpubVersion = 0x0488B21E,
        xprvVersion = 0x0488ADE4,
        defaultPurpose = 44,
        evmChainId = 42161L
    ),
    BASE_MAINNET(
        id = "base_mainnet",
        displayName = "Base Mainnet",
        ticker = "ETH",
        isMainnet = true,
        coinType = 60,
        bech32Hrp = "",
        p2pkhVersion = 0,
        p2shVersion = 0,
        wifVersion = 0,
        xpubVersion = 0x0488B21E,
        xprvVersion = 0x0488ADE4,
        defaultPurpose = 44,
        evmChainId = 8453L
    ),
    BSC_MAINNET(
        id = "bsc_mainnet",
        displayName = "BNB Smart Chain",
        ticker = "BNB",
        isMainnet = true,
        coinType = 60,
        bech32Hrp = "",
        p2pkhVersion = 0,
        p2shVersion = 0,
        wifVersion = 0,
        xpubVersion = 0x0488B21E,
        xprvVersion = 0x0488ADE4,
        defaultPurpose = 44,
        evmChainId = 56L
    ),
    AVAX_MAINNET(
        id = "avax_mainnet",
        displayName = "Avalanche C-Chain",
        ticker = "AVAX",
        isMainnet = true,
        coinType = 60,
        bech32Hrp = "",
        p2pkhVersion = 0,
        p2shVersion = 0,
        wifVersion = 0,
        xpubVersion = 0x0488B21E,
        xprvVersion = 0x0488ADE4,
        defaultPurpose = 44,
        evmChainId = 43114L
    ),
    LTC_MAINNET(
        id = "ltc_mainnet",
        displayName = "Litecoin Mainnet",
        ticker = "LTC",
        isMainnet = true,
        coinType = 2,
        bech32Hrp = "ltc",
        p2pkhVersion = 0x30, // L...
        p2shVersion = 0x32,  // M...
        wifVersion = 0xB0,
        xpubVersion = 0x04b24746,
        xprvVersion = 0x04b2430c,
        defaultPurpose = 84,
        evmChainId = 0L
    ),
    DOGE_MAINNET(
        id = "doge_mainnet",
        displayName = "Dogecoin Mainnet",
        ticker = "DOGE",
        isMainnet = true,
        coinType = 3,
        bech32Hrp = "",
        p2pkhVersion = 0x1E, // D...
        p2shVersion = 0x16,
        wifVersion = 0x9E,
        xpubVersion = 0x02facafd, // dgub
        xprvVersion = 0x02fac398,
        defaultPurpose = 44,
        evmChainId = 0L
    ),
    BTC_TESTNET4(
        id = "btc_testnet4",
        displayName = "Bitcoin Testnet4",
        ticker = "tBTC",
        isMainnet = false,
        coinType = 1,
        bech32Hrp = "tb",
        p2pkhVersion = 0x6f,
        p2shVersion = 0xc4,
        wifVersion = 0xef,
        xpubVersion = 0x045f1cf6,
        xprvVersion = 0x045f18bc,
        defaultPurpose = 84,
        evmChainId = 0L
    ),
    ETH_SEPOLIA(
        id = "eth_sepolia",
        displayName = "Ethereum Sepolia",
        ticker = "SepETH",
        isMainnet = false,
        coinType = 60,
        bech32Hrp = "",
        p2pkhVersion = 0,
        p2shVersion = 0,
        wifVersion = 0,
        xpubVersion = 0x0488B21E,
        xprvVersion = 0x0488ADE4,
        defaultPurpose = 44,
        evmChainId = 11155111L
    );

    val isEvm: Boolean get() = coinType == 60
    val isBitcoin: Boolean get() = !isEvm // UTXO secp256k1 family (BTC, LTC, DOGE, Testnet4)
    val usesSegwitDefault: Boolean get() = bech32Hrp.isNotEmpty()

    companion object {
        fun liveMainnets(): List<WalletNetwork> = entries.filter { it.isMainnet }

        fun fromId(id: String): WalletNetwork =
            entries.firstOrNull { it.id == id } ?: BTC_MAINNET
    }
}

enum class BtcAddressScriptType(val label: String, val purpose: Int) {
    NATIVE_SEGWIT_P2WPKH("Native SegWit (BIP-84)", 84),
    WRAPPED_SEGWIT_P2SH("Nested SegWit (BIP-49)", 49),
    LEGACY_P2PKH("Legacy P2PKH (BIP-44)", 44)
}

data class ExtendedKey(
    val keyBytes: ByteArray,
    val chainCode: ByteArray,
    val depth: Int,
    val parentFingerprint: Int,
    val childNumber: Int,
    val isPrivate: Boolean
) {
    fun publicKeyBytes(): ByteArray =
        if (isPrivate) Secp256k1.derivePublicKey(keyBytes, compressed = true) else keyBytes

    fun fingerprint(): Int {
        val h = BitcoinCrypto.hash160(publicKeyBytes())
        return ((h[0].toInt() and 0xFF) shl 24) or
            ((h[1].toInt() and 0xFF) shl 16) or
            ((h[2].toInt() and 0xFF) shl 8) or
            (h[3].toInt() and 0xFF)
    }

    fun deriveChild(index: Int, hardened: Boolean = false): ExtendedKey {
        val childIndex = if (hardened) index or Int.MIN_VALUE else index
        val data = ByteArrayOutputStream()
        if (hardened) {
            require(isPrivate) { "Cannot derive hardened child from public extended key" }
            data.write(0x00)
            data.write(keyBytes)
        } else {
            data.write(publicKeyBytes())
        }
        data.write((childIndex ushr 24) and 0xFF)
        data.write((childIndex ushr 16) and 0xFF)
        data.write((childIndex ushr 8) and 0xFF)
        data.write(childIndex and 0xFF)

        val i = BitcoinCrypto.hmacSha512(chainCode, data.toByteArray())
        val il = i.copyOfRange(0, 32)
        val ir = i.copyOfRange(32, 64)
        val ilInt = BigInteger(1, il)
        require(ilInt < Secp256k1.N) { "Invalid derived child key (IL >= N)" }

        val childKeyBytes = if (isPrivate) {
            val kPar = BigInteger(1, keyBytes)
            val ki = ilInt.add(kPar).mod(Secp256k1.N)
            require(ki != BigInteger.ZERO) { "Invalid derived private key (0)" }
            Secp256k1.bigIntTo32Bytes(ki)
        } else {
            val kParPoint = Secp256k1.decompressPoint(keyBytes)
            val ilPoint = Secp256k1.multiply(Secp256k1.G, ilInt)
            val kiPoint = Secp256k1.pointAdd(ilPoint, kParPoint)
            require(!kiPoint.isInfinity) { "Invalid derived public key (infinity)" }
            Secp256k1.encodePoint(kiPoint, compressed = true)
        }

        return ExtendedKey(
            keyBytes = childKeyBytes,
            chainCode = ir,
            depth = depth + 1,
            parentFingerprint = fingerprint(),
            childNumber = childIndex,
            isPrivate = isPrivate
        )
    }

    fun neutered(): ExtendedKey {
        if (!isPrivate) return this
        return copy(
            keyBytes = publicKeyBytes(),
            isPrivate = false
        )
    }

    fun serialize(version: Int): String {
        val buf = ByteBuffer.allocate(78)
        buf.putInt(version)
        buf.put(depth.toByte())
        buf.putInt(parentFingerprint)
        buf.putInt(childNumber)
        buf.put(chainCode)
        if (isPrivate) {
            buf.put(0x00)
            buf.put(keyBytes)
        } else {
            buf.put(keyBytes)
        }
        return Base58Codec.encodeCheck(buf.array())
    }
}

data class DerivedAddressEntry(
    val index: Int,
    val change: Int,
    val path: String,
    val address: String,
    val publicKeyHex: String
)

data class DerivedWalletBundle(
    val network: WalletNetwork,
    val accountPath: String,
    val receivePath: String,
    val changePath: String,
    val receiveAddress: String,
    val changeAddress: String,
    val accountXpub: String,
    val leafPrivateKey: ByteArray,
    val leafPublicKeyCompressed: ByteArray,
    val wif: String?
)

data class DecodedWif(
    val privateKey: ByteArray,
    val compressed: Boolean,
    val isMainnet: Boolean
)

/**
 * BIP-32 / BIP-44 / BIP-49 / BIP-84 HD key engine for live multi-chain networks
 * (Bitcoin, Ethereum, Polygon, Arbitrum, Base, BNB Chain, Avalanche, Litecoin, Dogecoin),
 * plus WIF/hex key codec and BIP-137 / EIP-191 message signing.
 */
object HdWalletEngine {

    private val BITCOIN_SEED_KEY = "Bitcoin seed".toByteArray(Charsets.UTF_8)

    fun masterKeyFromSeed(seed: ByteArray): ExtendedKey {
        require(seed.size in 16..64) { "Master seed must be between 16 and 64 bytes" }
        val i = BitcoinCrypto.hmacSha512(BITCOIN_SEED_KEY, seed)
        val il = i.copyOfRange(0, 32)
        val ir = i.copyOfRange(32, 64)
        require(Secp256k1.isValidPrivateKey(il)) { "Master seed generated invalid secp256k1 key" }
        return ExtendedKey(
            keyBytes = il,
            chainCode = ir,
            depth = 0,
            parentFingerprint = 0,
            childNumber = 0,
            isPrivate = true
        )
    }

    fun derivePath(master: ExtendedKey, path: String): ExtendedKey {
        val cleaned = path.trim()
        if (cleaned == "m" || cleaned == "M" || cleaned.isEmpty()) return master
        val segments = cleaned.removePrefix("m/").removePrefix("M/").split("/").filter { it.isNotEmpty() }
        var current = master
        for (seg in segments) {
            val hardened = seg.endsWith("'") || seg.endsWith("h") || seg.endsWith("H")
            val indexStr = seg.trimEnd('\'', 'h', 'H')
            val index = indexStr.toIntOrNull()
                ?: throw IllegalArgumentException("Invalid BIP-32 path segment: $seg")
            require(index >= 0) { "Negative BIP-32 index: $seg" }
            current = current.deriveChild(index, hardened = hardened)
        }
        return current
    }

    fun defaultAccountPath(network: WalletNetwork, accountIndex: Int = 0): String =
        "m/${network.defaultPurpose}'/${network.coinType}'/$accountIndex'"

    fun deriveWalletBundle(
        mnemonic: String,
        passphrase: String = "",
        network: WalletNetwork,
        accountIndex: Int = 0,
        addressIndex: Int = 0
    ): DerivedWalletBundle {
        val seed = Bip39Mnemonic.mnemonicToSeed(mnemonic, passphrase)
        val master = masterKeyFromSeed(seed)
        val accountPath = defaultAccountPath(network, accountIndex)
        val accountKey = derivePath(master, accountPath)
        val receivePath = "$accountPath/0/$addressIndex"
        val changePath = "$accountPath/1/$addressIndex"
        val receiveKey = accountKey.deriveChild(0, false).deriveChild(addressIndex, false)
        val changeKey = accountKey.deriveChild(1, false).deriveChild(addressIndex, false)

        val receivePub = receiveKey.publicKeyBytes()
        val receiveAddr = addressFromPrivateKey(receiveKey.keyBytes, network)
        val changeAddr = if (network.isEvm) receiveAddr else addressFromPrivateKey(changeKey.keyBytes, network)
        val wif = if (network.isBitcoin) {
            privateKeyToWif(receiveKey.keyBytes, network.wifVersion, compressed = true)
        } else {
            null
        }

        return DerivedWalletBundle(
            network = network,
            accountPath = accountPath,
            receivePath = receivePath,
            changePath = changePath,
            receiveAddress = receiveAddr,
            changeAddress = changeAddr,
            accountXpub = accountKey.neutered().serialize(network.xpubVersion),
            leafPrivateKey = receiveKey.keyBytes,
            leafPublicKeyCompressed = receivePub,
            wif = wif
        )
    }

    fun deriveReceivingAddresses(
        mnemonic: String,
        passphrase: String = "",
        network: WalletNetwork,
        accountIndex: Int = 0,
        count: Int = 5
    ): List<DerivedAddressEntry> {
        val seed = Bip39Mnemonic.mnemonicToSeed(mnemonic, passphrase)
        val master = masterKeyFromSeed(seed)
        val accountPath = defaultAccountPath(network, accountIndex)
        val externalChain = derivePath(master, "$accountPath/0")
        return (0 until count).map { idx ->
            val child = externalChain.deriveChild(idx, false)
            val addr = addressFromPrivateKey(child.keyBytes, network)
            DerivedAddressEntry(
                index = idx,
                change = 0,
                path = "$accountPath/0/$idx",
                address = addr,
                publicKeyHex = BitcoinCrypto.bytesToHex(child.publicKeyBytes())
            )
        }
    }

    fun addressFromPrivateKey(
        privateKey32: ByteArray,
        network: WalletNetwork,
        compressed: Boolean = true,
        btcScriptType: BtcAddressScriptType = if (network.usesSegwitDefault) {
            BtcAddressScriptType.NATIVE_SEGWIT_P2WPKH
        } else {
            BtcAddressScriptType.LEGACY_P2PKH
        }
    ): String {
        return if (network.isEvm) {
            deriveEthereumAddress(privateKey32)
        } else {
            val pub = Secp256k1.derivePublicKey(privateKey32, compressed = compressed)
            when (btcScriptType) {
                BtcAddressScriptType.NATIVE_SEGWIT_P2WPKH -> {
                    if (network.bech32Hrp.isNotEmpty()) {
                        deriveSegwitBech32Address(pub, network.bech32Hrp)
                    } else {
                        deriveLegacyP2pkhAddress(pub, network.p2pkhVersion)
                    }
                }
                BtcAddressScriptType.LEGACY_P2PKH -> deriveLegacyP2pkhAddress(pub, network.p2pkhVersion)
                BtcAddressScriptType.WRAPPED_SEGWIT_P2SH -> deriveWrappedSegwitP2shAddress(pub, network.p2shVersion)
            }
        }
    }

    fun deriveSegwitBech32Address(compressedPub33: ByteArray, hrp: String): String {
        val h160 = BitcoinCrypto.hash160(compressedPub33)
        return Bech32Codec.encodeSegwitAddress(hrp, 0, h160)
            ?: throw IllegalStateException("Failed to encode SegWit v0 Bech32 address")
    }

    fun deriveLegacyP2pkhAddress(pubKey: ByteArray, versionByte: Int): String {
        val h160 = BitcoinCrypto.hash160(pubKey)
        return Base58Codec.encodeCheck(byteArrayOf(versionByte.toByte()) + h160)
    }

    fun deriveWrappedSegwitP2shAddress(compressedPub33: ByteArray, p2shVersion: Int): String {
        val keyHash = BitcoinCrypto.hash160(compressedPub33)
        val redeemScript = byteArrayOf(0x00, 0x14) + keyHash
        val scriptHash = BitcoinCrypto.hash160(redeemScript)
        return Base58Codec.encodeCheck(byteArrayOf(p2shVersion.toByte()) + scriptHash)
    }

    fun deriveEthereumAddress(privateKey32: ByteArray): String {
        val uncompressed = Secp256k1.derivePublicKey(privateKey32, compressed = false)
        return deriveEthereumAddressFromUncompressedPub(uncompressed)
    }

    fun deriveEthereumAddressFromUncompressedPub(uncompressedPub65: ByteArray): String {
        require(uncompressedPub65.size == 65 && uncompressedPub65[0].toInt() == 0x04) {
            "Expected 65-byte uncompressed secp256k1 public key"
        }
        val hash = BitcoinCrypto.keccak256(uncompressedPub65.copyOfRange(1, 65))
        val rawAddrHex = BitcoinCrypto.bytesToHex(hash.copyOfRange(12, 32))
        return toEip55ChecksumAddress(rawAddrHex)
    }

    fun toEip55ChecksumAddress(addressNoOrWith0x: String): String {
        val clean = addressNoOrWith0x.trim().removePrefix("0x").removePrefix("0X").lowercase()
        require(clean.length == 40 && clean.all { it in '0'..'9' || it in 'a'..'f' }) {
            "Invalid Ethereum address hex"
        }
        val hashHex = BitcoinCrypto.bytesToHex(BitcoinCrypto.keccak256(clean.toByteArray(Charsets.US_ASCII)))
        val out = StringBuilder(42).append("0x")
        for (i in clean.indices) {
            val ch = clean[i]
            val nibble = Character.digit(hashHex[i], 16)
            out.append(if (ch in 'a'..'f' && nibble >= 8) ch.uppercaseChar() else ch)
        }
        return out.toString()
    }

    fun privateKeyToWif(privateKey32: ByteArray, wifVersion: Int, compressed: Boolean = true): String {
        require(Secp256k1.isValidPrivateKey(privateKey32)) { "Invalid private key" }
        val payload = if (compressed) {
            byteArrayOf(wifVersion.toByte()) + privateKey32 + byteArrayOf(0x01)
        } else {
            byteArrayOf(wifVersion.toByte()) + privateKey32
        }
        return Base58Codec.encodeCheck(payload)
    }

    fun wifToPrivateKey(wif: String): DecodedWif {
        val check = Base58Codec.inspectCheck(wif.trim())
        require(check.valid) { check.error ?: "Invalid WIF checksum" }
        val payload = check.payload
        require(payload.size == 33 || (payload.size == 34 && payload[33].toInt() == 0x01)) {
            "Invalid WIF payload length (${payload.size})"
        }
        val ver = payload[0].toInt() and 0xFF
        require(ver == 0x80 || ver == 0xef || ver == 0xB0 || ver == 0x9E) {
            "Unsupported WIF version byte 0x${ver.toString(16)}"
        }
        val key = payload.copyOfRange(1, 33)
        require(Secp256k1.isValidPrivateKey(key)) { "Decoded WIF private key out of secp256k1 range" }
        return DecodedWif(
            privateKey = key,
            compressed = payload.size == 34,
            isMainnet = ver != 0xef
        )
    }

    fun parsePrivateKeyInput(rawInput: String): DecodedWif {
        val trimmed = rawInput.trim()
        val hexCandidate = trimmed.removePrefix("0x").removePrefix("0X")
        if (hexCandidate.length == 64 && hexCandidate.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
            val bytes = BitcoinCrypto.hexToBytesOrNull(hexCandidate)
                ?: throw IllegalArgumentException("Malformed 64-char hex private key")
            require(Secp256k1.isValidPrivateKey(bytes)) { "Private key outside secp256k1 curve order" }
            return DecodedWif(privateKey = bytes, compressed = true, isMainnet = true)
        }
        return wifToPrivateKey(trimmed)
    }

    fun signBitcoinMessage(message: String, privateKey32: ByteArray, compressed: Boolean = true): String {
        val msgBytes = message.toByteArray(Charsets.UTF_8)
        val prefix = "\u0018Bitcoin Signed Message:\n".toByteArray(Charsets.UTF_8)
        val out = ByteArrayOutputStream()
        out.write(prefix)
        writeCompactSize(out, msgBytes.size.toLong())
        out.write(msgBytes)
        val digest = BitcoinCrypto.doubleSha256(out.toByteArray())
        val sig = Secp256k1.ecdsaSign(digest, privateKey32)
        val header = 27 + sig.recoveryId + (if (compressed) 4 else 0)
        val compact = byteArrayOf(header.toByte()) +
            Secp256k1.bigIntTo32Bytes(sig.r) +
            Secp256k1.bigIntTo32Bytes(sig.s)
        return Base64.getEncoder().encodeToString(compact)
    }

    fun signEthereumMessage(message: String, privateKey32: ByteArray): String {
        val msgBytes = message.toByteArray(Charsets.UTF_8)
        val prefix = "\u0019Ethereum Signed Message:\n${msgBytes.size}".toByteArray(Charsets.UTF_8)
        val digest = BitcoinCrypto.keccak256(prefix + msgBytes)
        val sig = Secp256k1.ecdsaSign(digest, privateKey32)
        val v = (27 + sig.recoveryId).toByte()
        val sigBytes = Secp256k1.bigIntTo32Bytes(sig.r) +
            Secp256k1.bigIntTo32Bytes(sig.s) +
            byteArrayOf(v)
        return "0x" + BitcoinCrypto.bytesToHex(sigBytes)
    }

    internal fun writeCompactSize(out: ByteArrayOutputStream, n: Long) {
        when {
            n < 0xFD -> out.write(n.toInt() and 0xFF)
            n <= 0xFFFF -> {
                out.write(0xFD)
                out.write((n and 0xFF).toInt())
                out.write(((n ushr 8) and 0xFF).toInt())
            }
            n <= 0xFFFFFFFFL -> {
                out.write(0xFE)
                for (i in 0 until 4) out.write(((n ushr (i * 8)) and 0xFF).toInt())
            }
            else -> {
                out.write(0xFF)
                for (i in 0 until 8) out.write(((n ushr (i * 8)) and 0xFF).toInt())
            }
        }
    }
}
