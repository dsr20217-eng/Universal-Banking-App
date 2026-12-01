package com.example.data.local

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.example.core.BitcoinCrypto
import java.security.KeyStore
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class EncryptedSecret(
    val ciphertextBase64: String,
    val ivBase64: String
)

interface VaultCipher {
    fun encrypt(plaintext: String): EncryptedSecret
    fun decrypt(ciphertextBase64: String, ivBase64: String): String
}

/**
 * Hardware-backed Android Keystore AES-256-GCM vault for encrypting mnemonics,
 * WIF/hex private keys, and Plaid access tokens at rest.
 */
object AndroidKeystoreVaultCipher : VaultCipher {

    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "corelens_wallet_master_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    override fun encrypt(plaintext: String): EncryptedSecret {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return EncryptedSecret(
            ciphertextBase64 = Base64.getEncoder().encodeToString(encrypted),
            ivBase64 = Base64.getEncoder().encodeToString(cipher.iv)
        )
    }

    override fun decrypt(ciphertextBase64: String, ivBase64: String): String {
        if (ciphertextBase64.isBlank() || ivBase64.isBlank()) return ""
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val iv = Base64.getDecoder().decode(ivBase64)
        val spec = GCMParameterSpec(GCM_TAG_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), spec)
        val decrypted = cipher.doFinal(Base64.getDecoder().decode(ciphertextBase64))
        return String(decrypted, Charsets.UTF_8)
    }
}

/**
 * Software AES-256-GCM cipher for JVM unit tests and deterministic verification.
 */
class SoftwareAesGcmCipher(keyBytes32: ByteArray) : VaultCipher {
    private val keySpec = SecretKeySpec(keyBytes32.copyOf(32), "AES")
    private val random = SecureRandom()

    override fun encrypt(plaintext: String): EncryptedSecret {
        val iv = ByteArray(12).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return EncryptedSecret(
            ciphertextBase64 = Base64.getEncoder().encodeToString(encrypted),
            ivBase64 = Base64.getEncoder().encodeToString(iv)
        )
    }

    override fun decrypt(ciphertextBase64: String, ivBase64: String): String {
        if (ciphertextBase64.isBlank() || ivBase64.isBlank()) return ""
        val iv = Base64.getDecoder().decode(ivBase64)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, keySpec, GCMParameterSpec(128, iv))
        val decrypted = cipher.doFinal(Base64.getDecoder().decode(ciphertextBase64))
        return String(decrypted, Charsets.UTF_8)
    }
}

class WalletVault(
    private val cipher: VaultCipher = AndroidKeystoreVaultCipher
) {
    fun encryptSecret(plaintext: String): EncryptedSecret = cipher.encrypt(plaintext)

    fun decryptSecret(ciphertextBase64: String, ivBase64: String): String =
        cipher.decrypt(ciphertextBase64, ivBase64)

    companion object {
        private val random = SecureRandom()

        fun generateSaltHex(): String {
            val bytes = ByteArray(16)
            random.nextBytes(bytes)
            return BitcoinCrypto.bytesToHex(bytes)
        }

        fun hashPin(pin: String, saltHex: String): String {
            val spec = PBEKeySpec(
                pin.trim().toCharArray(),
                BitcoinCrypto.hexToBytesOrNull(saltHex) ?: saltHex.toByteArray(Charsets.UTF_8),
                12_000,
                256
            )
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            return BitcoinCrypto.bytesToHex(factory.generateSecret(spec).encoded)
        }

        fun verifyPin(pin: String, saltHex: String, expectedHashHex: String): Boolean {
            if (expectedHashHex.isBlank()) return true
            val actual = hashPin(pin, saltHex)
            return constantTimeEquals(actual, expectedHashHex)
        }

        private fun constantTimeEquals(a: String, b: String): Boolean {
            if (a.length != b.length) return false
            var diff = 0
            for (i in a.indices) {
                diff = diff or (a[i].code xor b[i].code)
            }
            return diff == 0
        }
    }
}
