package com.example

import com.example.core.BitcoinCrypto
import com.example.core.RawTxParser
import com.example.core.wallet.Bip39Mnemonic
import com.example.core.wallet.Bip39Wordlist
import com.example.core.wallet.BitcoinTxBuilder
import com.example.core.wallet.BitcoinUtxo
import com.example.core.wallet.Erc20Codec
import com.example.core.wallet.EvmTxBuilder
import com.example.core.wallet.HdWalletEngine
import com.example.core.wallet.QrMatrixGenerator
import com.example.core.wallet.Secp256k1
import com.example.core.wallet.WalletNetwork
import com.example.data.local.SoftwareAesGcmCipher
import com.example.data.local.WalletVault
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.BigInteger

class WalletCryptoAndTxTest {

    private val testVectorMnemonic =
        "abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about"

    @Test
    fun bip39WordlistHas2048WordsAndVectorsPass() {
        assertEquals(2048, Bip39Wordlist.words.size)
        assertEquals(2048, Bip39Wordlist.indexByWord.size)
        assertEquals("abandon", Bip39Wordlist.words[0])
        assertEquals("baby", Bip39Wordlist.words[136])
        assertEquals("cactus", Bip39Wordlist.words[256])
        assertEquals("divorce", Bip39Wordlist.words[512])
        assertEquals("exotic", Bip39Wordlist.words[640])
        assertEquals("gas", Bip39Wordlist.words[768])
        assertEquals("hybrid", Bip39Wordlist.words[896])
        assertEquals("length", Bip39Wordlist.words[1024])
        assertEquals("mosquito", Bip39Wordlist.words[1152])
        assertEquals("parade", Bip39Wordlist.words[1280])
        assertEquals("quote", Bip39Wordlist.words[1408])
        assertEquals("scale", Bip39Wordlist.words[1536])
        assertEquals("source", Bip39Wordlist.words[1664])
        assertEquals("theme", Bip39Wordlist.words[1792])
        assertEquals("useless", Bip39Wordlist.words[1920])
        assertEquals("zoo", Bip39Wordlist.words[2047])

        // Official BIP-39 test vectors
        assertEquals(
            testVectorMnemonic,
            Bip39Mnemonic.entropyToMnemonic(ByteArray(16) { 0x00 })
        )
        assertEquals(
            "legal winner thank year wave sausage worth useful legal winner thank yellow",
            Bip39Mnemonic.entropyToMnemonic(ByteArray(16) { 0x7F })
        )
        assertEquals(
            "letter advice cage absurd amount doctor acoustic avoid letter advice cage above",
            Bip39Mnemonic.entropyToMnemonic(ByteArray(16) { 0x80.toByte() })
        )
        assertEquals(
            "zoo zoo zoo zoo zoo zoo zoo zoo zoo zoo zoo wrong",
            Bip39Mnemonic.entropyToMnemonic(ByteArray(16) { 0xFF.toByte() })
        )

        val validated = Bip39Mnemonic.validateMnemonic(testVectorMnemonic)
        assertTrue(validated.isSuccess)

        val generated12 = Bip39Mnemonic.generateMnemonic(12)
        assertEquals(12, generated12.split(" ").size)
        assertTrue(Bip39Mnemonic.validateMnemonic(generated12).isSuccess)

        val generated24 = Bip39Mnemonic.generateMnemonic(24)
        assertEquals(24, generated24.split(" ").size)
        assertTrue(Bip39Mnemonic.validateMnemonic(generated24).isSuccess)
    }

    @Test
    fun bip84BitcoinAndBip44EthereumDerivationMatchStandardVectors() {
        val btcBundle = HdWalletEngine.deriveWalletBundle(
            mnemonic = testVectorMnemonic,
            network = WalletNetwork.BTC_MAINNET
        )
        assertEquals("bc1qcr8te4kr609gcawutmrza0j4xv80jy8z306fyu", btcBundle.receiveAddress)
        assertEquals("m/84'/0'/0'/0/0", btcBundle.receivePath)
        assertTrue(btcBundle.accountXpub.startsWith("zpub"))

        val ethBundle = HdWalletEngine.deriveWalletBundle(
            mnemonic = testVectorMnemonic,
            network = WalletNetwork.ETH_MAINNET
        )
        assertEquals("0x9858EfFD232B4033E47d90003D41EC34EcaEda94", ethBundle.receiveAddress)
        assertEquals("m/44'/60'/0'/0/0", ethBundle.receivePath)
    }

    @Test
    fun wifImportAndMessageSigningWorkDeterministically() {
        val bundle = HdWalletEngine.deriveWalletBundle(
            mnemonic = testVectorMnemonic,
            network = WalletNetwork.BTC_MAINNET
        )
        val wif = requireNotNull(bundle.wif)
        val decoded = HdWalletEngine.parsePrivateKeyInput(wif)
        assertTrue(decoded.privateKey.contentEquals(bundle.leafPrivateKey))
        assertTrue(decoded.compressed)

        val digest = BitcoinCrypto.sha256("corelens-test".toByteArray())
        val sig1 = Secp256k1.ecdsaSign(digest, bundle.leafPrivateKey)
        val sig2 = Secp256k1.ecdsaSign(digest, bundle.leafPrivateKey)
        assertEquals(sig1.r, sig2.r)
        assertEquals(sig1.s, sig2.s)
        assertTrue(sig1.s <= Secp256k1.HALF_N)
        assertEquals(0x30, sig1.toDer()[0].toInt() and 0xFF)

        val btcSig = HdWalletEngine.signBitcoinMessage("hello", bundle.leafPrivateKey)
        assertTrue(btcSig.isNotBlank())

        val ethSig = HdWalletEngine.signEthereumMessage("hello", bundle.leafPrivateKey)
        assertTrue(ethSig.startsWith("0x"))
        assertEquals(132, ethSig.length)
    }

    @Test
    fun segwitMainnetTransactionsAndErc20CodecRoundTrip() {
        val bundle = HdWalletEngine.deriveWalletBundle(
            mnemonic = testVectorMnemonic,
            network = WalletNetwork.BTC_MAINNET
        )
        val utxo = BitcoinUtxo(
            txid = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
            vout = 0,
            valueSats = 250_000_000L, // 2.5 BTC
            confirmations = 6
        )
        val signed = BitcoinTxBuilder.buildAndSign(
            utxos = listOf(utxo),
            senderAddress = bundle.receiveAddress,
            recipientAddress = bundle.changeAddress,
            amountSats = 100_000_000L, // 1 BTC
            feeRateSatPerVb = 2L,
            changeAddress = bundle.changeAddress,
            privateKey32 = bundle.leafPrivateKey
        )
        assertTrue(signed.feeSats > 0L)
        assertEquals(150_000_000L - signed.feeSats, signed.changeSats)

        val parsed = RawTxParser.parseHex(signed.rawHex, "bc").getOrThrow()
        assertEquals(signed.txid, parsed.txid)
        assertTrue(parsed.isSegwit)
        assertEquals(2, parsed.outputs.size)
        assertEquals(100_000_000L, parsed.outputs[0].valueSatoshis)

        // Multi-chain derivation (Litecoin, Dogecoin, Polygon, BSC)
        val ltcBundle = HdWalletEngine.deriveWalletBundle(mnemonic = testVectorMnemonic, network = WalletNetwork.LTC_MAINNET)
        assertTrue(ltcBundle.receiveAddress.startsWith("ltc1"))
        assertEquals(22, BitcoinTxBuilder.decodeAddressToScriptPubKey(ltcBundle.receiveAddress).size)

        val dogeBundle = HdWalletEngine.deriveWalletBundle(mnemonic = testVectorMnemonic, network = WalletNetwork.DOGE_MAINNET)
        assertTrue(dogeBundle.receiveAddress.startsWith("D"))
        assertEquals(25, BitcoinTxBuilder.decodeAddressToScriptPubKey(dogeBundle.receiveAddress).size)

        val polyBundle = HdWalletEngine.deriveWalletBundle(mnemonic = testVectorMnemonic, network = WalletNetwork.POLYGON_MAINNET)
        val bscBundle = HdWalletEngine.deriveWalletBundle(mnemonic = testVectorMnemonic, network = WalletNetwork.BSC_MAINNET)
        assertTrue(polyBundle.receiveAddress.startsWith("0x"))
        assertEquals(polyBundle.receiveAddress, bscBundle.receiveAddress)

        // ERC-20 ABI encoding (USDC transfer & approve)
        val usdcMainnet = Erc20Codec.tokensForChain(1L).first { it.symbol == "USDC" }
        val rawUnits = Erc20Codec.decimalToRawUnits(BigDecimal("25.5"), usdcMainnet.decimals)
        assertEquals(BigInteger("25500000"), rawUnits)
        val transferCall = Erc20Codec.encodeTransfer("0x000000000000000000000000000000000000dead", rawUnits)
        assertTrue(transferCall.startsWith("0xa9059cbb"))
        assertEquals(138, transferCall.length)
        val approveCall = Erc20Codec.encodeApprove("0xDEF171Fe48CF0115B1d80b88dc8eAB59176FEe57", rawUnits)
        assertTrue(approveCall.startsWith("0x095ea7b3"))
        assertEquals(138, approveCall.length)
    }

    @Test
    fun evmEip155TransactionSignsCleanly() {
        val ethBundle = HdWalletEngine.deriveWalletBundle(
            mnemonic = testVectorMnemonic,
            network = WalletNetwork.ETH_MAINNET
        )
        val signed = EvmTxBuilder.buildAndSignLegacyEip155(
            nonce = 0L,
            gasPriceWei = BigInteger.valueOf(20_000_000_000L),
            gasLimit = 21_000L,
            toAddress = "0x000000000000000000000000000000000000dead",
            valueWei = BigInteger("1000000000000000000"), // 1 ETH
            chainId = 1L,
            privateKey32 = ethBundle.leafPrivateKey
        )
        assertTrue(signed.rawHex.startsWith("0x"))
        assertEquals(66, signed.txHash.length)
        assertEquals("0x9858EfFD232B4033E47d90003D41EC34EcaEda94", signed.fromAddress)
    }

    @Test
    fun qrMatrixGeneratorEncodesBip21AndEthereumAddresses() {
        val btcQr = QrMatrixGenerator.encode("bitcoin:bc1qcr8te4kr609gcawutmrza0j4xv80jy8z306fyu?amount=0.5")
        assertTrue(btcQr.size >= 29)
        assertTrue(btcQr.isDark(0, 0)) // Finder pattern top-left corner

        val ethQr = QrMatrixGenerator.encode("0x9858EfFD232B4033E47d90003D41EC34EcaEda94")
        assertTrue(ethQr.size >= 25)
    }

    @Test
    fun aesGcmVaultAndPinHashingRoundTrip() {
        val key = BitcoinCrypto.sha256("test-master-key".toByteArray())
        val vault = WalletVault(SoftwareAesGcmCipher(key))
        val encrypted = vault.encryptSecret(testVectorMnemonic)
        assertNotEquals(testVectorMnemonic, encrypted.ciphertextBase64)
        assertEquals(testVectorMnemonic, vault.decryptSecret(encrypted.ciphertextBase64, encrypted.ivBase64))

        val salt = WalletVault.generateSaltHex()
        val hash = WalletVault.hashPin("4829", salt)
        assertTrue(WalletVault.verifyPin("4829", salt, hash))
        assertFalse(WalletVault.verifyPin("0000", salt, hash))
    }
}
