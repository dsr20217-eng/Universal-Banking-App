package com.example.core.wallet

import com.example.core.BitcoinCrypto
import java.io.ByteArrayOutputStream
import java.math.BigInteger

/**
 * Pure Kotlin secp256k1 elliptic curve arithmetic and deterministic RFC 6979 ECDSA signing
 * with canonical low-S normalization (BIP-62 / BIP-146) and recovery ID for EVM EIP-155.
 */
object Secp256k1 {

    val P = BigInteger("FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEFFFFFC2F", 16)
    val N = BigInteger("FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEBAAEDCE6AF48A03BBFD25E8CD0364141", 16)
    val HALF_N: BigInteger = N.shiftRight(1)
    private val Gx = BigInteger("79BE667EF9DCBBAC55A06295CE870B07029BFCDB2DCE28D959F2815B16F81798", 16)
    private val Gy = BigInteger("483ADA7726A3C4655DA4FBFC0E1108A8FD17B448A68554199C47D08FFB10D4B8", 16)
    private val TWO = BigInteger.valueOf(2)
    private val THREE = BigInteger.valueOf(3)

    data class ECPoint(val x: BigInteger, val y: BigInteger, val isInfinity: Boolean = false) {
        companion object {
            val INFINITY = ECPoint(BigInteger.ZERO, BigInteger.ZERO, isInfinity = true)
        }
    }

    val G = ECPoint(Gx, Gy)

    data class EcdsaSignature(
        val r: BigInteger,
        val s: BigInteger,
        val recoveryId: Int
    ) {
        fun toDer(): ByteArray {
            val rBytes = toSignedDerInteger(r)
            val sBytes = toSignedDerInteger(s)
            val out = ByteArrayOutputStream()
            out.write(0x30)
            out.write(2 + rBytes.size + 2 + sBytes.size)
            out.write(0x02)
            out.write(rBytes.size)
            out.write(rBytes)
            out.write(0x02)
            out.write(sBytes.size)
            out.write(sBytes)
            return out.toByteArray()
        }

        private fun toSignedDerInteger(value: BigInteger): ByteArray {
            val raw = value.toByteArray()
            return if (raw.size > 1 && raw[0].toInt() == 0 && (raw[1].toInt() and 0x80) == 0) {
                raw.copyOfRange(1, raw.size)
            } else {
                raw
            }
        }
    }

    fun isValidPrivateKey(keyBytes: ByteArray): Boolean {
        if (keyBytes.size != 32) return false
        val k = BigInteger(1, keyBytes)
        return k > BigInteger.ZERO && k < N
    }

    fun bigIntTo32Bytes(value: BigInteger): ByteArray {
        val raw = value.toByteArray()
        val out = ByteArray(32)
        if (raw.size == 32) return raw
        if (raw.size > 32) {
            System.arraycopy(raw, raw.size - 32, out, 0, 32)
        } else {
            System.arraycopy(raw, 0, out, 32 - raw.size, raw.size)
        }
        return out
    }

    fun derivePublicKeyPoint(privateKeyBytes: ByteArray): ECPoint {
        require(isValidPrivateKey(privateKeyBytes)) { "Invalid secp256k1 private key" }
        val k = BigInteger(1, privateKeyBytes)
        return multiply(G, k)
    }

    fun derivePublicKey(privateKeyBytes: ByteArray, compressed: Boolean = true): ByteArray {
        val point = derivePublicKeyPoint(privateKeyBytes)
        return encodePoint(point, compressed)
    }

    fun encodePoint(point: ECPoint, compressed: Boolean = true): ByteArray {
        require(!point.isInfinity) { "Cannot encode point at infinity" }
        val xBytes = bigIntTo32Bytes(point.x)
        return if (compressed) {
            val prefix = if (point.y.testBit(0)) 0x03.toByte() else 0x02.toByte()
            byteArrayOf(prefix) + xBytes
        } else {
            val yBytes = bigIntTo32Bytes(point.y)
            byteArrayOf(0x04.toByte()) + xBytes + yBytes
        }
    }

    fun decompressPoint(encoded: ByteArray): ECPoint {
        if (encoded.size == 65 && encoded[0].toInt() == 0x04) {
            val x = BigInteger(1, encoded.copyOfRange(1, 33))
            val y = BigInteger(1, encoded.copyOfRange(33, 65))
            return ECPoint(x, y)
        }
        require(encoded.size == 33 && (encoded[0].toInt() == 0x02 || encoded[0].toInt() == 0x03)) {
            "Invalid compressed secp256k1 public key"
        }
        val x = BigInteger(1, encoded.copyOfRange(1, 33))
        val ySq = x.modPow(THREE, P).add(BigInteger.valueOf(7)).mod(P)
        // p ≡ 3 (mod 4) => sqrt(a) = a^((p+1)/4) mod p
        val exp = P.add(BigInteger.ONE).shiftRight(2)
        var y = ySq.modPow(exp, P)
        val wantOdd = encoded[0].toInt() == 0x03
        if (y.testBit(0) != wantOdd) {
            y = P.subtract(y)
        }
        return ECPoint(x, y)
    }

    fun pointAdd(p1: ECPoint, p2: ECPoint): ECPoint {
        if (p1.isInfinity) return p2
        if (p2.isInfinity) return p1
        if (p1.x == p2.x) {
            return if (p1.y == p2.y) pointDouble(p1) else ECPoint.INFINITY
        }
        val slope = p2.y.subtract(p1.y).mod(P)
            .multiply(p2.x.subtract(p1.x).mod(P).modInverse(P)).mod(P)
        val rx = slope.multiply(slope).subtract(p1.x).subtract(p2.x).mod(P)
        val ry = slope.multiply(p1.x.subtract(rx)).subtract(p1.y).mod(P)
        return ECPoint(rx, ry)
    }

    fun pointDouble(p: ECPoint): ECPoint {
        if (p.isInfinity || p.y == BigInteger.ZERO) return ECPoint.INFINITY
        val slope = THREE.multiply(p.x).multiply(p.x).mod(P)
            .multiply(TWO.multiply(p.y).mod(P).modInverse(P)).mod(P)
        val rx = slope.multiply(slope).subtract(TWO.multiply(p.x)).mod(P)
        val ry = slope.multiply(p.x.subtract(rx)).subtract(p.y).mod(P)
        return ECPoint(rx, ry)
    }

    fun multiply(point: ECPoint, scalar: BigInteger): ECPoint {
        val k = scalar.mod(N)
        if (k == BigInteger.ZERO || point.isInfinity) return ECPoint.INFINITY
        var result = ECPoint.INFINITY
        var addend = point
        val bitLen = k.bitLength()
        for (i in 0 until bitLen) {
            if (k.testBit(i)) {
                result = pointAdd(result, addend)
            }
            if (i < bitLen - 1) {
                addend = pointDouble(addend)
            }
        }
        return result
    }

    /**
     * Deterministic RFC 6979 ECDSA signing over 32-byte message digest.
     */
    fun ecdsaSign(messageHash32: ByteArray, privateKeyBytes: ByteArray): EcdsaSignature {
        require(messageHash32.size == 32) { "ECDSA message digest must be 32 bytes" }
        require(isValidPrivateKey(privateKeyBytes)) { "Invalid private key for ECDSA signing" }

        val d = BigInteger(1, privateKeyBytes)
        val z = BigInteger(1, messageHash32).mod(N)
        val xBytes = bigIntTo32Bytes(d)
        val hBytes = bigIntTo32Bytes(z)

        // RFC 6979 Section 3.2
        var v = ByteArray(32) { 0x01 }
        var kMac = ByteArray(32) { 0x00 }
        kMac = BitcoinCrypto.hmacSha256(kMac, v + byteArrayOf(0x00) + xBytes + hBytes)
        v = BitcoinCrypto.hmacSha256(kMac, v)
        kMac = BitcoinCrypto.hmacSha256(kMac, v + byteArrayOf(0x01) + xBytes + hBytes)
        v = BitcoinCrypto.hmacSha256(kMac, v)

        while (true) {
            v = BitcoinCrypto.hmacSha256(kMac, v)
            val k = BigInteger(1, v)
            if (k > BigInteger.ZERO && k < N) {
                val rPoint = multiply(G, k)
                val r = rPoint.x.mod(N)
                if (r != BigInteger.ZERO) {
                    val kInv = k.modInverse(N)
                    var s = kInv.multiply(z.add(r.multiply(d)).mod(N)).mod(N)
                    if (s != BigInteger.ZERO) {
                        var recId = (if (rPoint.y.testBit(0)) 1 else 0) or
                            (if (rPoint.x >= N) 2 else 0)
                        if (s > HALF_N) {
                            s = N.subtract(s)
                            recId = recId xor 1
                        }
                        return EcdsaSignature(r = r, s = s, recoveryId = recId)
                    }
                }
            }
            kMac = BitcoinCrypto.hmacSha256(kMac, v + byteArrayOf(0x00))
            v = BitcoinCrypto.hmacSha256(kMac, v)
        }
    }
}
