package com.example.core.wallet

import com.example.core.BitcoinCrypto
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * BIP-39 Mnemonic generator, checksum validator, and PBKDF2-HMAC-SHA512 seed expander.
 */
object Bip39Mnemonic {

    private val random = SecureRandom()

    fun generateMnemonic(wordCount: Int = 12): String {
        val entropyBits = when (wordCount) {
            12 -> 128
            15 -> 160
            18 -> 192
            21 -> 224
            24 -> 256
            else -> throw IllegalArgumentException("Mnemonic word count must be 12, 15, 18, 21, or 24")
        }
        val entropy = ByteArray(entropyBits / 8)
        random.nextBytes(entropy)
        return entropyToMnemonic(entropy)
    }

    fun entropyToMnemonic(entropy: ByteArray): String {
        val entBits = entropy.size * 8
        require(entBits in listOf(128, 160, 192, 224, 256)) {
            "Invalid entropy byte length: ${entropy.size}"
        }
        val checksumBits = entBits / 32
        val hash = BitcoinCrypto.sha256(entropy)
        val totalBits = entBits + checksumBits
        val words = Bip39Wordlist.words
        require(words.size == 2048) { "BIP-39 wordlist must have 2048 words (found ${words.size})" }

        val out = mutableListOf<String>()
        var bitIndex = 0
        while (bitIndex < totalBits) {
            var wordIdx = 0
            for (b in 0 until 11) {
                val pos = bitIndex + b
                val byteVal = if (pos < entBits) {
                    entropy[pos / 8].toInt() and 0xFF
                } else {
                    hash[(pos - entBits) / 8].toInt() and 0xFF
                }
                val bit = (byteVal ushr (7 - (pos % 8))) and 1
                wordIdx = (wordIdx shl 1) or bit
            }
            out.add(words[wordIdx])
            bitIndex += 11
        }
        return out.joinToString(" ")
    }

    fun validateMnemonic(phrase: String): Result<List<String>> = runCatching {
        val tokens = phrase.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.size !in listOf(12, 15, 18, 21, 24)) {
            throw IllegalArgumentException("Mnemonic must contain 12, 15, 18, 21, or 24 words (found ${tokens.size}).")
        }
        val indexMap = Bip39Wordlist.indexByWord
        val indices = tokens.map { word ->
            indexMap[word] ?: throw IllegalArgumentException("Word '$word' is not in the BIP-39 English wordlist.")
        }

        val totalBits = tokens.size * 11
        val checksumBits = totalBits / 33
        val entBits = totalBits - checksumBits
        val entBytes = ByteArray(entBits / 8)
        var extractedChecksum = 0

        for (i in 0 until totalBits) {
            val wordVal = indices[i / 11]
            val bitPosInWord = 10 - (i % 11)
            val bit = (wordVal ushr bitPosInWord) and 1
            if (i < entBits) {
                if (bit == 1) {
                    entBytes[i / 8] = (entBytes[i / 8].toInt() or (1 shl (7 - (i % 8)))).toByte()
                }
            } else {
                extractedChecksum = (extractedChecksum shl 1) or bit
            }
        }

        val hashFirstByte = BitcoinCrypto.sha256(entBytes)[0].toInt() and 0xFF
        val expectedChecksum = hashFirstByte ushr (8 - checksumBits)
        if (extractedChecksum != expectedChecksum) {
            throw IllegalArgumentException("BIP-39 mnemonic checksum mismatch. Verify word order and spelling.")
        }
        tokens
    }

    fun mnemonicToSeed(mnemonic: String, passphrase: String = ""): ByteArray {
        val normalizedMnemonic = mnemonic.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")
        val salt = "mnemonic$passphrase".toByteArray(Charsets.UTF_8)
        val spec = PBEKeySpec(normalizedMnemonic.toCharArray(), salt, 2048, 512)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA512")
        return factory.generateSecret(spec).encoded
    }
}
