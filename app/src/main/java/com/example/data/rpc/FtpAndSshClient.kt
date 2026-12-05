package com.example.data.rpc

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.File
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

data class FtpBatchFileEntry(
    val relativePath: String,
    val sizeBytes: Long,
    val status: String
)

data class FtpBatchSyncResult(
    val targetsSummary: String,
    val totalFilesAttempted: Int,
    val succeededCount: Int,
    val failedCount: Int,
    val totalBytesTransferred: Long,
    val pulledLocalDir: String,
    val entries: List<FtpBatchFileEntry>,
    val logSummary: String
)

data class FtpServerTarget(
    val label: String,
    val host: String,
    val port: Int = 21,
    val username: String = "anonymous",
    val password: String = "corelens@device"
)

data class StagedLocalFile(
    val relativeRemotePath: String,
    val file: File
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
 * Autopiloted raw RFC-959 FTP client supporting single-file Push (STOR), Pull (RETR),
 * full app directory batch Push/Pull, Jumper FTP mirroring, PASV + EPSV fallback,
 * and automatic MKD directory creation over real TCP sockets.
 */
class FtpAndSshClient {

    fun collectAppSyncFiles(
        context: Context,
        snapshotJson: String = "",
        diagnosticJson: String = "",
        autopilotConfigJson: String = ""
    ): List<StagedLocalFile> {
        val bundleDir = File(context.filesDir, "ftp_bundle").apply { mkdirs() }
        if (snapshotJson.isNotBlank()) {
            runCatching { File(bundleDir, "autosaved_memory_snapshot.json").writeText(snapshotJson, Charsets.UTF_8) }
        }
        if (diagnosticJson.isNotBlank()) {
            runCatching { File(bundleDir, "device_telemetry.json").writeText(diagnosticJson, Charsets.UTF_8) }
        }
        if (autopilotConfigJson.isNotBlank()) {
            runCatching { File(bundleDir, "autopilot_rpc_config.json").writeText(autopilotConfigJson, Charsets.UTF_8) }
        }

        val collected = linkedMapOf<String, StagedLocalFile>()
        fun addDirectoryFiles(rootDir: File?, prefix: String, skipSubdirName: String? = null) {
            if (rootDir == null || !rootDir.exists()) return
            rootDir.walkTopDown()
                .onEnter { dir -> skipSubdirName == null || dir.name != skipSubdirName }
                .filter { it.isFile && it.canRead() && it.length() <= 64L * 1024L * 1024L }
                .forEach { file ->
                    val rel = file.relativeTo(rootDir).invariantSeparatorsPath.trimStart('/')
                    if (rel.isNotEmpty()) {
                        val remoteRel = "$prefix/$rel"
                        collected[remoteRel] = StagedLocalFile(remoteRel, file)
                    }
                }
        }

        addDirectoryFiles(context.filesDir, "files", skipSubdirName = "ftp_pulled")
        addDirectoryFiles(context.getDatabasePath("corelens_local.db").parentFile, "databases")
        addDirectoryFiles(File(context.filesDir.parentFile, "shared_prefs"), "shared_prefs")
        return collected.values.toList()
    }

    suspend fun ftpPushAllFilesToServers(
        context: Context,
        targets: List<FtpServerTarget>,
        remoteBaseDir: String = "/corelens_sync",
        snapshotJson: String = "",
        diagnosticJson: String = "",
        autopilotConfigJson: String = ""
    ): Result<FtpBatchSyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTargets = targets.mapNotNull { target ->
                val cleanHost = cleanFtpHost(target.host)
                if (cleanHost.isBlank()) null else target.copy(host = cleanHost, port = target.port.coerceIn(1, 65535))
            }
            require(cleanTargets.isNotEmpty()) { "Enter at least one FTP or Jumper FTP server host." }

            val cleanBaseDir = normalizeRemoteBaseDir(remoteBaseDir)
            val staged = collectAppSyncFiles(context, snapshotJson, diagnosticJson, autopilotConfigJson)
            require(staged.isNotEmpty()) { "No readable local app files found to push." }

            val allEntries = mutableListOf<FtpBatchFileEntry>()
            val logs = mutableListOf<String>()
            var totalSucceeded = 0
            var totalFailed = 0
            var totalBytes = 0L

            cleanTargets.forEach { target ->
                runCatching {
                    openAuthenticatedSession(target.host, target.port, target.username, target.password) { session ->
                        logs.add("[${target.label}] Connected ${target.host}:${target.port} -> ${session.greeting}")
                        ensureRemoteDirectories(session, cleanBaseDir)
                        val createdDirs = hashSetOf(cleanBaseDir)

                        for (item in staged) {
                            val remoteFilePath = "$cleanBaseDir/${item.relativeRemotePath}"
                            val remoteParent = remoteFilePath.substringBeforeLast('/', cleanBaseDir)
                            if (createdDirs.add(remoteParent)) {
                                ensureRemoteDirectories(session, remoteParent)
                            }
                            runCatching {
                                val data = item.file.readBytes()
                                uploadBytes(session, remoteFilePath, data)
                                totalSucceeded++
                                totalBytes += data.size.toLong()
                                allEntries.add(
                                    FtpBatchFileEntry(
                                        relativePath = "${target.label}:$remoteFilePath",
                                        sizeBytes = data.size.toLong(),
                                        status = "PUSHED"
                                    )
                                )
                            }.onFailure { fileErr ->
                                totalFailed++
                                allEntries.add(
                                    FtpBatchFileEntry(
                                        relativePath = "${target.label}:$remoteFilePath",
                                        sizeBytes = item.file.length(),
                                        status = "ERR: ${fileErr.message}"
                                    )
                                )
                            }
                        }
                    }
                }.onFailure { connErr ->
                    totalFailed += staged.size
                    logs.add("[${target.label}] ${target.host}:${target.port} failed: ${connErr.message}")
                    allEntries.add(
                        FtpBatchFileEntry(
                            relativePath = "${target.label}:${target.host}:${target.port}",
                            sizeBytes = 0L,
                            status = "CONNECT_ERR: ${connErr.message}"
                        )
                    )
                }
            }

            if (totalSucceeded == 0) {
                throw IllegalStateException(logs.joinToString(" | ").ifBlank { "All FTP batch push transfers failed." })
            }

            val pulledDir = File(context.filesDir, "ftp_pulled").apply { mkdirs() }
            FtpBatchSyncResult(
                targetsSummary = cleanTargets.joinToString(" + ") { "${it.label}(${it.host}:${it.port})" },
                totalFilesAttempted = staged.size * cleanTargets.size,
                succeededCount = totalSucceeded,
                failedCount = totalFailed,
                totalBytesTransferred = totalBytes,
                pulledLocalDir = pulledDir.absolutePath,
                entries = allEntries,
                logSummary = buildString {
                    logs.forEach { appendLine(it) }
                    allEntries.take(12).forEach { entry ->
                        appendLine("${entry.status} ${entry.relativePath} (${entry.sizeBytes} B)")
                    }
                    if (allEntries.size > 12) {
                        appendLine("… +${allEntries.size - 12} more files")
                    }
                }.trim()
            )
        }
    }

    suspend fun ftpPullAllFiles(
        context: Context,
        target: FtpServerTarget,
        remoteBaseDir: String = "/corelens_sync"
    ): Result<FtpBatchSyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanHost = cleanFtpHost(target.host)
            require(cleanHost.isNotBlank()) { "Enter an FTP server hostname or IPv4/IPv6 address to pull from." }
            val cleanPort = target.port.coerceIn(1, 65535)
            val cleanBaseDir = normalizeRemoteBaseDir(remoteBaseDir)
            val pulledDir = File(context.filesDir, "ftp_pulled").apply { mkdirs() }

            val entries = mutableListOf<FtpBatchFileEntry>()
            val logs = mutableListOf<String>()
            var totalSucceeded = 0
            var totalFailed = 0
            var totalBytes = 0L

            openAuthenticatedSession(cleanHost, cleanPort, target.username, target.password) { session ->
                logs.add("[${target.label}] Connected $cleanHost:$cleanPort -> ${session.greeting}")
                sendCommand(session.writer, "CWD $cleanBaseDir")
                val cwdReply = readFtpReply(session.reader)
                val effectiveBase = if (cwdReply.first in 200..299) cleanBaseDir else "/"
                logs.add("Active remote dir: $effectiveBase (${cwdReply.second})")

                val remoteFiles = collectRemoteFilesRecursive(session, effectiveBase, depth = 0, maxDepth = 2)
                logs.add("Discovered ${remoteFiles.size} remote files")

                for (remoteFile in remoteFiles) {
                    val relName = remoteFile
                        .removePrefix(effectiveBase)
                        .trimStart('/')
                        .replace("..", "_")
                        .ifBlank { remoteFile.substringAfterLast('/') }
                    val destFile = File(pulledDir, relName)
                    destFile.parentFile?.mkdirs()

                    runCatching {
                        val bytes = downloadBytes(session, remoteFile)
                        destFile.writeBytes(bytes)
                        totalSucceeded++
                        totalBytes += bytes.size.toLong()
                        entries.add(
                            FtpBatchFileEntry(
                                relativePath = remoteFile,
                                sizeBytes = bytes.size.toLong(),
                                status = "PULLED"
                            )
                        )
                    }.onFailure { err ->
                        totalFailed++
                        entries.add(
                            FtpBatchFileEntry(
                                relativePath = remoteFile,
                                sizeBytes = 0L,
                                status = "ERR: ${err.message}"
                            )
                        )
                    }
                }
            }

            FtpBatchSyncResult(
                targetsSummary = "${target.label}($cleanHost:$cleanPort)",
                totalFilesAttempted = entries.size,
                succeededCount = totalSucceeded,
                failedCount = totalFailed,
                totalBytesTransferred = totalBytes,
                pulledLocalDir = pulledDir.absolutePath,
                entries = entries,
                logSummary = buildString {
                    logs.forEach { appendLine(it) }
                    entries.take(12).forEach { e ->
                        appendLine("${e.status} ${e.relativePath} (${e.sizeBytes} B)")
                    }
                    if (entries.size > 12) {
                        appendLine("… +${entries.size - 12} more files")
                    }
                }.trim()
            )
        }
    }

    suspend fun ftpListAndPullOrPush(
        host: String,
        port: Int = 21,
        username: String = "anonymous",
        password: String = "corelens@device",
        remotePath: String = "/corelens_state.json",
        uploadPayload: String? = null // non-null => PUSH (STOR), null => PULL (RETR) or LIST
    ): Result<FtpSyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanHost = cleanFtpHost(host)
            require(cleanHost.isNotBlank()) { "Enter an FTP server hostname or IPv4/IPv6 address." }
            val cleanPort = port.coerceIn(1, 65535)
            val cleanRemote = remotePath.trim().ifBlank { "/corelens_state.json" }

            var greetingText = ""
            var listLines = emptyList<String>()
            var actionLabel = ""
            var preview = ""

            openAuthenticatedSession(cleanHost, cleanPort, username, password) { session ->
                greetingText = session.greeting
                listLines = listNamesPassive(session, targetDir = null)

                if (uploadPayload != null) {
                    val parentDir = cleanRemote.substringBeforeLast('/', "")
                    if (parentDir.isNotBlank() && parentDir != "/") {
                        ensureRemoteDirectories(session, parentDir)
                    }
                    val storMsg = uploadBytes(session, cleanRemote, uploadPayload.toByteArray(Charsets.UTF_8))
                    actionLabel = "PUSH (STOR)"
                    preview = "Uploaded ${uploadPayload.length} bytes to $cleanRemote ($storMsg)"
                } else {
                    val (pasvHost, pasvPort) = enterPasvOrEpsv(session)
                    sendCommand(session.writer, "RETR $cleanRemote")
                    val retrInit = readFtpReply(session.reader)
                    if (retrInit.first in 100..199 || retrInit.first in 200..299) {
                        val content = Socket().use { dataSock ->
                            dataSock.connect(InetSocketAddress(pasvHost, pasvPort), 10_000)
                            dataSock.soTimeout = 10_000
                            BufferedInputStream(dataSock.getInputStream()).readBytes().toString(Charsets.UTF_8)
                        }
                        readFtpReply(session.reader)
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
            }

            FtpSyncResult(
                host = cleanHost,
                port = cleanPort,
                action = actionLabel,
                remotePath = cleanRemote,
                payloadPreview = preview,
                serverGreeting = greetingText,
                listingCount = listLines.size
            )
        }
    }

    private data class FtpSession(
        val host: String,
        val port: Int,
        val greeting: String,
        val reader: BufferedReader,
        val writer: OutputStreamWriter
    )

    private inline fun openAuthenticatedSession(
        host: String,
        port: Int,
        username: String,
        password: String,
        block: (FtpSession) -> Unit
    ) {
        val cleanUser = username.trim().ifBlank { "anonymous" }
        Socket().use { controlSocket ->
            controlSocket.connect(InetSocketAddress(host, port), 10_000)
            controlSocket.soTimeout = 15_000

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

            try {
                block(FtpSession(host, port, greeting.second, reader, writer))
            } finally {
                runCatching {
                    sendCommand(writer, "QUIT")
                    readFtpReply(reader)
                }
            }
        }
    }

    private fun ensureRemoteDirectories(session: FtpSession, dirPath: String) {
        val clean = dirPath.trim().trim('/')
        if (clean.isEmpty()) return
        var current = ""
        for (segment in clean.split('/').filter { it.isNotBlank() }) {
            current += "/$segment"
            sendCommand(session.writer, "MKD $current")
            readFtpReply(session.reader) // 257 created or 550 already exists
        }
    }

    private fun uploadBytes(session: FtpSession, remotePath: String, bytes: ByteArray): String {
        val (pasvHost, pasvPort) = enterPasvOrEpsv(session)
        sendCommand(session.writer, "STOR $remotePath")
        val storInit = readFtpReply(session.reader)
        require(storInit.first in 100..199 || storInit.first in 200..299) {
            "FTP STOR rejected ($remotePath): ${storInit.second}"
        }
        Socket().use { dataSock ->
            dataSock.connect(InetSocketAddress(pasvHost, pasvPort), 10_000)
            dataSock.soTimeout = 15_000
            BufferedOutputStream(dataSock.getOutputStream()).use { out ->
                out.write(bytes)
                out.flush()
            }
        }
        val storDone = readFtpReply(session.reader)
        require(storDone.first in 200..299) { "FTP STOR completion error: ${storDone.second}" }
        return storDone.second
    }

    private fun downloadBytes(session: FtpSession, remotePath: String): ByteArray {
        val (pasvHost, pasvPort) = enterPasvOrEpsv(session)
        sendCommand(session.writer, "RETR $remotePath")
        val retrInit = readFtpReply(session.reader)
        require(retrInit.first in 100..199 || retrInit.first in 200..299) {
            "FTP RETR rejected ($remotePath): ${retrInit.second}"
        }
        val data = Socket().use { dataSock ->
            dataSock.connect(InetSocketAddress(pasvHost, pasvPort), 10_000)
            dataSock.soTimeout = 15_000
            BufferedInputStream(dataSock.getInputStream()).readBytes()
        }
        val retrDone = readFtpReply(session.reader)
        require(retrDone.first in 200..299) { "FTP RETR completion error: ${retrDone.second}" }
        return data
    }

    private fun collectRemoteFilesRecursive(
        session: FtpSession,
        dirPath: String,
        depth: Int,
        maxDepth: Int
    ): List<String> {
        val normalizedDir = if (dirPath == "/") "/" else dirPath.trimEnd('/')
        val results = mutableListOf<String>()
        val entries = listDetailedEntries(session, normalizedDir)
        if (entries.isEmpty()) {
            val names = listNamesPassive(session, normalizedDir)
            names.forEach { raw ->
                val cleanName = raw.trim().substringAfterLast('/')
                if (cleanName.isNotBlank() && cleanName != "." && cleanName != "..") {
                    val full = if (normalizedDir == "/") "/$cleanName" else "$normalizedDir/$cleanName"
                    results.add(full)
                }
            }
            return results
        }
        for ((name, isDirectory) in entries) {
            if (name == "." || name == "..") continue
            val full = if (normalizedDir == "/") "/$name" else "$normalizedDir/$name"
            if (isDirectory) {
                if (depth < maxDepth) {
                    results.addAll(collectRemoteFilesRecursive(session, full, depth + 1, maxDepth))
                }
            } else {
                results.add(full)
            }
        }
        return results
    }

    private fun listDetailedEntries(session: FtpSession, targetDir: String): List<Pair<String, Boolean>> {
        return runCatching {
            val (pasvHost, pasvPort) = enterPasvOrEpsv(session)
            sendCommand(session.writer, if (targetDir.isBlank()) "LIST" else "LIST $targetDir")
            val init = readFtpReply(session.reader)
            if (init.first !in 100..199 && init.first !in 200..299) return emptyList()
            val text = Socket().use { dataSock ->
                dataSock.connect(InetSocketAddress(pasvHost, pasvPort), 8_000)
                dataSock.soTimeout = 8_000
                dataSock.getInputStream().bufferedReader().readText()
            }
            readFtpReply(session.reader)
            text.lines().mapNotNull { line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty()) return@mapNotNull null
                val isDir = trimmed.startsWith("d") || trimmed.contains("<DIR>", ignoreCase = true)
                val name = trimmed.split(Regex("\\s+"), limit = 9).lastOrNull()?.trim().orEmpty()
                if (name.isBlank() || name == "." || name == "..") null else name to isDir
            }
        }.getOrDefault(emptyList())
    }

    private fun listNamesPassive(session: FtpSession, targetDir: String?): List<String> = runCatching {
        val (pasvHost, pasvPort) = enterPasvOrEpsv(session)
        val cmd = if (targetDir.isNullOrBlank()) "NLST" else "NLST $targetDir"
        sendCommand(session.writer, cmd)
        val listInit = readFtpReply(session.reader)
        if (listInit.first !in 100..199 && listInit.first !in 200..299) {
            emptyList()
        } else {
            Socket().use { dataSock ->
                dataSock.connect(InetSocketAddress(pasvHost, pasvPort), 8_000)
                dataSock.soTimeout = 8_000
                val text = dataSock.getInputStream().bufferedReader().readText()
                readFtpReply(session.reader)
                text.lines().filter { it.isNotBlank() }
            }
        }
    }.getOrDefault(emptyList())

    private fun enterPasvOrEpsv(session: FtpSession): Pair<String, Int> {
        sendCommand(session.writer, "PASV")
        val reply = readFtpReply(session.reader)
        if (reply.first == 227) {
            val insideParens = reply.second.substringAfter('(', "").substringBefore(')', "")
            val nums = insideParens.split(',').mapNotNull { it.trim().toIntOrNull() }
            if (nums.size >= 6) {
                val pasvHost = "${nums[0]}.${nums[1]}.${nums[2]}.${nums[3]}"
                val resolvedHost = if (pasvHost.startsWith("0.") || pasvHost.startsWith("10.") || pasvHost.startsWith("127.")) {
                    session.host
                } else {
                    pasvHost
                }
                val pasvPort = (nums[4] shl 8) + nums[5]
                return resolvedHost to pasvPort
            }
        }
        // RFC-2428 EPSV fallback (supports IPv6 and NAT/jumper firewalls)
        sendCommand(session.writer, "EPSV")
        val epsvReply = readFtpReply(session.reader)
        require(epsvReply.first == 229) { "FTP PASV/EPSV failed: ${reply.second} | ${epsvReply.second}" }
        val token = epsvReply.second.substringAfter('(', "").substringBefore(')', "")
        val portNum = token.trim('|').toIntOrNull()
            ?: throw IllegalStateException("Invalid FTP EPSV port: ${epsvReply.second}")
        return session.host to portNum
    }

    private fun cleanFtpHost(rawHost: String): String = rawHost.trim()
        .removePrefix("ftp://")
        .removePrefix("ftps://")
        .substringBefore("/")

    private fun normalizeRemoteBaseDir(rawPath: String): String {
        val cleaned = rawPath.trim()
        if (cleaned.isEmpty() || cleaned == "/") return "/corelens_sync"
        val stripped = if (cleaned.endsWith(".json", ignoreCase = true) || cleaned.endsWith(".txt", ignoreCase = true)) {
            cleaned.substringBeforeLast('/', "/corelens_sync").ifBlank { "/corelens_sync" }
        } else {
            cleaned
        }
        val prefixed = if (stripped.startsWith("/")) stripped else "/$stripped"
        return prefixed.trimEnd('/').ifBlank { "/corelens_sync" }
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
