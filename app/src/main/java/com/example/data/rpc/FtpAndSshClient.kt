package com.example.data.rpc

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.math.BigInteger
import java.net.InetSocketAddress
import java.net.Socket
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.interfaces.ECPublicKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.ECGenParameterSpec
import java.util.Base64
import java.util.Locale

data class FtpSyncResult(
    val host: String,
    val port: Int,
    val action: String,
    val remotePath: String,
    val payloadPreview: String,
    val serverGreeting: String,
    val listingCount: Int
)

data class SshKeypairResult(
    val algorithm: String,
    val comment: String,
    val publicKeyOpenSsh: String,
    val privateKeyPemPkcs8: String,
    val sha256Fingerprint: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

enum class SshKeyAlgorithm(val label: String) {
    RSA_4096("RSA-4096"),
    EC_P256("ECDSA P-256")
}

/**
 * Pure JVM SSH deploy keypair generator (OpenSSH public key + PKCS#8 PEM private key)
 * for GitHub repository deploy keys and Codespaces environments.
 */
object SshKeyGenerator {

    fun generateKeyPair(
        algorithm: SshKeyAlgorithm = SshKeyAlgorithm.RSA_4096,
        comment: String = "corelens@device"
    ): SshKeypairResult {
        val cleanComment = comment.trim().ifBlank { "corelens@device" }
        val (algoLabel, publicKey, privEncoded) = when (algorithm) {
            SshKeyAlgorithm.RSA_4096 -> {
                val kpg = KeyPairGenerator.getInstance("RSA")
                kpg.initialize(4096)
                val kp = kpg.generateKeyPair()
                val rsaPub = kp.public as RSAPublicKey
                val blob = buildRsaSshBlob(rsaPub)
                val line = "ssh-rsa ${Base64.getEncoder().encodeToString(blob)} $cleanComment"
                Triple(algorithm.label, line to blob, kp.private.encoded)
            }
            SshKeyAlgorithm.EC_P256 -> {
                val kpg = KeyPairGenerator.getInstance("EC")
                kpg.initialize(ECGenParameterSpec("secp256r1"))
                val kp = kpg.generateKeyPair()
                val ecPub = kp.public as ECPublicKey
                val blob = buildEcP256SshBlob(ecPub)
                val line = "ecdsa-sha2-nistp256 ${Base64.getEncoder().encodeToString(blob)} $cleanComment"
                Triple(algorithm.label, line to blob, kp.private.encoded)
            }
        }

        val (openSshPubLine, rawBlob) = publicKey
        val digest = MessageDigest.getInstance("SHA-256").digest(rawBlob)
        val fp = "SHA256:" + Base64.getEncoder().encodeToString(digest).trimEnd('=')

        val b64Priv = Base64.getMimeEncoder(64, "\n".toByteArray(Charsets.US_ASCII))
            .encodeToString(privEncoded)
        val pem = "-----BEGIN PRIVATE KEY-----\n$b64Priv\n-----END PRIVATE KEY-----"

        return SshKeypairResult(
            algorithm = algoLabel,
            comment = cleanComment,
            publicKeyOpenSsh = openSshPubLine,
            privateKeyPemPkcs8 = pem,
            sha256Fingerprint = fp
        )
    }

    private fun buildRsaSshBlob(pub: RSAPublicKey): ByteArray {
        val out = ByteArrayOutputStream()
        writeSshString(out, "ssh-rsa".toByteArray(Charsets.US_ASCII))
        writeSshMpInt(out, pub.publicExponent)
        writeSshMpInt(out, pub.modulus)
        return out.toByteArray()
    }

    private fun buildEcP256SshBlob(pub: ECPublicKey): ByteArray {
        val w = pub.w
        val x = bigIntToUnsigned32Bytes(w.affineX)
        val y = bigIntToUnsigned32Bytes(w.affineY)
        val point = ByteArray(1 + 32 + 32)
        point[0] = 0x04
        System.arraycopy(x, 0, point, 1, 32)
        System.arraycopy(y, 0, point, 33, 32)

        val out = ByteArrayOutputStream()
        writeSshString(out, "ecdsa-sha2-nistp256".toByteArray(Charsets.US_ASCII))
        writeSshString(out, "nistp256".toByteArray(Charsets.US_ASCII))
        writeSshString(out, point)
        return out.toByteArray()
    }

    private fun bigIntToUnsigned32Bytes(value: BigInteger): ByteArray {
        val raw = value.toByteArray()
        val out = ByteArray(32)
        if (raw.size >= 32) {
            System.arraycopy(raw, raw.size - 32, out, 0, 32)
        } else {
            System.arraycopy(raw, 0, out, 32 - raw.size, raw.size)
        }
        return out
    }

    private fun writeSshMpInt(out: ByteArrayOutputStream, v: BigInteger) {
        if (v == BigInteger.ZERO) {
            writeSshInt(out, 0)
        } else {
            writeSshString(out, v.toByteArray())
        }
    }

    private fun writeSshString(out: ByteArrayOutputStream, bytes: ByteArray) {
        writeSshInt(out, bytes.size)
        out.write(bytes)
    }

    private fun writeSshInt(out: ByteArrayOutputStream, value: Int) {
        out.write((value ushr 24) and 0xFF)
        out.write((value ushr 16) and 0xFF)
        out.write((value ushr 8) and 0xFF)
        out.write(value and 0xFF)
    }
}

/**
 * Autopiloted raw RFC-959 FTP client supporting Push (STOR), Pull (RETR), and PASV LIST
 * over real TCP sockets for CoreLens remote configuration / state sync.
 */
class FtpAndSshClient {

    suspend fun ftpListAndPullOrPush(
        host: String,
        port: Int = 21,
        username: String = "anonymous",
        password: String = "corelens@device",
        remotePath: String = "/corelens_state.json",
        uploadPayload: String? = null // non-null => PUSH (STOR), null => PULL (RETR) or LIST
    ): Result<FtpSyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanHost = host.trim()
                .removePrefix("ftp://")
                .removePrefix("ftps://")
                .substringBefore("/")
            require(cleanHost.isNotBlank()) { "Enter an FTP server hostname or IPv4/IPv6 address." }
            val cleanPort = port.coerceIn(1, 65535)
            val cleanRemote = remotePath.trim().ifBlank { "/corelens_state.json" }
            val cleanUser = username.trim().ifBlank { "anonymous" }

            Socket().use { controlSocket ->
                controlSocket.connect(InetSocketAddress(cleanHost, cleanPort), 10_000)
                controlSocket.soTimeout = 12_000

                val reader = BufferedReader(InputStreamReader(controlSocket.getInputStream(), Charsets.UTF_8))
                val writer = OutputStreamWriter(controlSocket.getOutputStream(), Charsets.UTF_8)

                val greeting = readFtpReply(reader)
                require(greeting.first in 200..299) { "FTP greeting failed: ${greeting.second}" }

                sendCommand(writer, "USER $cleanUser")
                val userReply = readFtpReply(reader)
                if (userReply.first in 300..399) {
                    sendCommand(writer, "PASS ${password.ifBlank { "corelens@device" }}")
                    val passReply = readFtpReply(reader)
                    require(passReply.first in 200..299) { "FTP auth failed: ${passReply.second}" }
                } else {
                    require(userReply.first in 200..299) { "FTP USER failed: ${userReply.second}" }
                }

                sendCommand(writer, "TYPE I")
                readFtpReply(reader)

                // PASV LIST first
                val listLines = runCatching {
                    val (pasvHost, pasvPort) = enterPasv(cleanHost, writer, reader)
                    sendCommand(writer, "NLST")
                    val listInit = readFtpReply(reader)
                    if (listInit.first !in 100..199 && listInit.first !in 200..299) {
                        emptyList()
                    } else {
                        Socket().use { dataSock ->
                            dataSock.connect(InetSocketAddress(pasvHost, pasvPort), 8_000)
                            dataSock.soTimeout = 8_000
                            val text = dataSock.getInputStream().bufferedReader().readText()
                            readFtpReply(reader)
                            text.lines().filter { it.isNotBlank() }
                        }
                    }
                }.getOrDefault(emptyList())

                val actionLabel: String
                val preview: String

                if (uploadPayload != null) {
                    val (pasvHost, pasvPort) = enterPasv(cleanHost, writer, reader)
                    sendCommand(writer, "STOR $cleanRemote")
                    val storInit = readFtpReply(reader)
                    require(storInit.first in 100..199 || storInit.first in 200..299) {
                        "FTP STOR rejected: ${storInit.second}"
                    }
                    Socket().use { dataSock ->
                        dataSock.connect(InetSocketAddress(pasvHost, pasvPort), 10_000)
                        BufferedOutputStream(dataSock.getOutputStream()).use { out ->
                            out.write(uploadPayload.toByteArray(Charsets.UTF_8))
                            out.flush()
                        }
                    }
                    val storDone = readFtpReply(reader)
                    require(storDone.first in 200..299) { "FTP STOR completion error: ${storDone.second}" }
                    actionLabel = "PUSH (STOR)"
                    preview = "Uploaded ${uploadPayload.length} bytes to $cleanRemote (${storDone.second})"
                } else {
                    val (pasvHost, pasvPort) = enterPasv(cleanHost, writer, reader)
                    sendCommand(writer, "RETR $cleanRemote")
                    val retrInit = readFtpReply(reader)
                    if (retrInit.first in 100..199 || retrInit.first in 200..299) {
                        val content = Socket().use { dataSock ->
                            dataSock.connect(InetSocketAddress(pasvHost, pasvPort), 10_000)
                            dataSock.soTimeout = 10_000
                            BufferedInputStream(dataSock.getInputStream()).readBytes().toString(Charsets.UTF_8)
                        }
                        readFtpReply(reader)
                        actionLabel = "PULL (RETR)"
                        preview = content.take(400).ifBlank { "(empty file at $cleanRemote)" }
                    } else {
                        actionLabel = "LIST (PASV)"
                        preview = if (listLines.isEmpty()) {
                            "Connected ($cleanHost:$cleanPort); $cleanRemote not found (${retrInit.second})"
                        } else {
                            "Remote files: ${listLines.take(8).joinToString(", ")}"
                        }
                    }
                }

                runCatching {
                    sendCommand(writer, "QUIT")
                    readFtpReply(reader)
                }

                FtpSyncResult(
                    host = cleanHost,
                    port = cleanPort,
                    action = actionLabel,
                    remotePath = cleanRemote,
                    payloadPreview = preview,
                    serverGreeting = greeting.second,
                    listingCount = listLines.size
                )
            }
        }
    }

    private fun enterPasv(defaultHost: String, writer: OutputStreamWriter, reader: BufferedReader): Pair<String, Int> {
        sendCommand(writer, "PASV")
        val reply = readFtpReply(reader)
        require(reply.first == 227) { "FTP PASV failed: ${reply.second}" }
        val insideParens = reply.second.substringAfter('(', "").substringBefore(')', "")
        val nums = insideParens.split(',').mapNotNull { it.trim().toIntOrNull() }
        require(nums.size >= 6) { "Invalid FTP PASV tuple: ${reply.second}" }
        val pasvHost = "${nums[0]}.${nums[1]}.${nums[2]}.${nums[3]}"
        val resolvedHost = if (pasvHost.startsWith("0.") || pasvHost.startsWith("10.") || pasvHost.startsWith("127.")) {
            defaultHost
        } else {
            pasvHost
        }
        val pasvPort = (nums[4] shl 8) + nums[5]
        return resolvedHost to pasvPort
    }

    private fun sendCommand(writer: OutputStreamWriter, cmd: String) {
        writer.write("$cmd\r\n")
        writer.flush()
    }

    private fun readFtpReply(reader: BufferedReader): Pair<Int, String> {
        val firstLine = reader.readLine() ?: throw IllegalStateException("FTP server closed connection")
        val code = firstLine.take(3).toIntOrNull() ?: 0
        if (firstLine.length >= 4 && firstLine[3] == '-') {
            val sb = StringBuilder(firstLine)
            while (true) {
                val next = reader.readLine() ?: break
                sb.append('\n').append(next)
                if (next.startsWith(String.format(Locale.US, "%03d ", code))) break
            }
            return code to sb.toString()
        }
        return code to firstLine
    }
}
