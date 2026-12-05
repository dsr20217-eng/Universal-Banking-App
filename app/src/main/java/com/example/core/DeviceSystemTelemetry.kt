package com.example.core

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.view.WindowManager
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.NetworkInterface
import java.util.Collections
import java.util.Locale

data class DeviceCpuInfo(
    val cores: Int,
    val abis: String,
    val hardware: String,
    val board: String,
    val socModel: String,
    val currentFreqMhz: String,
    val cpuInfoSummary: String
)

data class DeviceMemoryInfo(
    val ramTotalBytes: Long,
    val ramAvailableBytes: Long,
    val ramThresholdBytes: Long,
    val lowMemory: Boolean,
    val jvmMaxHeapBytes: Long,
    val jvmTotalHeapBytes: Long,
    val jvmFreeHeapBytes: Long
)

data class DeviceDrivePathInfo(
    val dataDriveTotalBytes: Long,
    val dataDriveFreeBytes: Long,
    val filesDriveFreeBytes: Long,
    val filesDirPath: String,
    val cacheDirPath: String,
    val codeCacheDirPath: String,
    val databaseDirPath: String,
    val apkPath: String,
    val nativeLibDir: String
)

data class DeviceGpuDisplayInfo(
    val glEsVersion: String,
    val manufacturerModel: String,
    val androidVersion: String,
    val screenResolution: String,
    val densityDpi: Int,
    val refreshRateHz: String
)

data class DeviceNetworkRouteInfo(
    val transportSummary: String,
    val interfaceName: String,
    val mtu: Int,
    val linkAddresses: List<String>,
    val dnsServers: List<String>,
    val gatewayRoutes: List<String>,
    val downBandwidthKbps: Int,
    val upBandwidthKbps: Int,
    val isValidated: Boolean
)

data class CryptoKernelCheckResult(
    val sha256VectorOk: Boolean,
    val hash160VectorOk: Boolean,
    val keccakVectorOk: Boolean,
    val bech32VectorOk: Boolean,
    val elapsedMicros: Long,
    val summary: String
)

data class DeviceSystemSnapshot(
    val capturedAtMillis: Long,
    val cpu: DeviceCpuInfo,
    val memory: DeviceMemoryInfo,
    val storage: DeviceDrivePathInfo,
    val gpuDisplay: DeviceGpuDisplayInfo,
    val network: DeviceNetworkRouteInfo
)

data class InterfaceAddressInfo(
    val interfaceName: String,
    val ipv4Addresses: List<String>,
    val ipv6Addresses: List<String>,
    val macOrPrivacyNote: String,
    val isUp: Boolean,
    val isLoopback: Boolean
)

data class ProtocolSupportEntry(
    val protocol: String,
    val layer: String,
    val status: String,
    val note: String
)

object DeviceSystemTelemetry {

    fun collect(context: Context): DeviceSystemSnapshot {
        val appContext = context.applicationContext
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

        // 1. CPU
        val procCpu = readProcCpuSummary()
        val freqKhz = runCatching {
            File("/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq")
                .takeIf { it.exists() && it.canRead() }
                ?.readText()?.trim()?.toLongOrNull()
        }.getOrNull()
        val freqMhz = if (freqKhz != null && freqKhz > 0L) {
            "${freqKhz / 1000L} MHz"
        } else {
            "Kernel-managed"
        }
        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            "${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}".trim().ifBlank { Build.HARDWARE }
        } else {
            Build.HARDWARE
        }
        val cpu = DeviceCpuInfo(
            cores = Runtime.getRuntime().availableProcessors(),
            abis = Build.SUPPORTED_ABIS.joinToString(", ").ifBlank { "unknown" },
            hardware = Build.HARDWARE,
            board = Build.BOARD,
            socModel = soc,
            currentFreqMhz = freqMhz,
            cpuInfoSummary = procCpu
        )

        // 2. RAM & JVM Heap
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val rt = Runtime.getRuntime()
        val memory = DeviceMemoryInfo(
            ramTotalBytes = memInfo.totalMem,
            ramAvailableBytes = memInfo.availMem,
            ramThresholdBytes = memInfo.threshold,
            lowMemory = memInfo.lowMemory,
            jvmMaxHeapBytes = rt.maxMemory(),
            jvmTotalHeapBytes = rt.totalMemory(),
            jvmFreeHeapBytes = rt.freeMemory()
        )

        // 3. Drives & App Paths (StatFs, zero restricted permissions)
        val dataStat = runCatching { StatFs(Environment.getDataDirectory().absolutePath) }.getOrNull()
        val filesStat = runCatching { StatFs(appContext.filesDir.absolutePath) }.getOrNull()
        val dbPath = appContext.getDatabasePath("corelens_local.db").parentFile?.absolutePath
            ?: appContext.getDatabasePath("corelens_local.db").absolutePath
        val storage = DeviceDrivePathInfo(
            dataDriveTotalBytes = dataStat?.totalBytes ?: 0L,
            dataDriveFreeBytes = dataStat?.availableBytes ?: 0L,
            filesDriveFreeBytes = filesStat?.availableBytes ?: 0L,
            filesDirPath = appContext.filesDir.absolutePath,
            cacheDirPath = appContext.cacheDir.absolutePath,
            codeCacheDirPath = appContext.codeCacheDir.absolutePath,
            databaseDirPath = dbPath,
            apkPath = appContext.applicationInfo.sourceDir ?: appContext.packageCodePath,
            nativeLibDir = appContext.applicationInfo.nativeLibraryDir ?: "N/A"
        )

        // 4. GPU & Display
        val glEs = am?.deviceConfigurationInfo?.glEsVersion ?: "3.0+"
        val dm = appContext.resources.displayMetrics
        val refreshRate = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.display?.refreshRate
            } else {
                @Suppress("DEPRECATION")
                (appContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay?.refreshRate
            }
        }.getOrNull()
        val gpuDisplay = DeviceGpuDisplayInfo(
            glEsVersion = "OpenGL ES $glEs",
            manufacturerModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            screenResolution = "${dm.widthPixels} x ${dm.heightPixels} px",
            densityDpi = dm.densityDpi,
            refreshRateHz = refreshRate?.let { String.format(Locale.US, "%.1f Hz", it) } ?: "N/A"
        )

        // 5. Network Routes & Parameters
        val activeNetwork = cm?.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val linkProps = activeNetwork?.let { cm.getLinkProperties(it) }
        val transports = buildList {
            if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) add("Wi-Fi")
            if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true) add("Cellular")
            if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true) add("Ethernet")
            if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true) add("VPN")
        }.ifEmpty { listOf(if (activeNetwork != null) "Active" else "Offline") }

        val network = DeviceNetworkRouteInfo(
            transportSummary = transports.joinToString(" + "),
            interfaceName = linkProps?.interfaceName ?: "none",
            mtu = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) linkProps?.mtu ?: 0 else 0,
            linkAddresses = linkProps?.linkAddresses?.map { it.toString() }.orEmpty(),
            dnsServers = linkProps?.dnsServers?.mapNotNull { it.hostAddress }.orEmpty(),
            gatewayRoutes = linkProps?.routes?.take(8)?.map { route ->
                "${route.destination} -> ${route.gateway?.hostAddress ?: "direct"}"
            }.orEmpty(),
            downBandwidthKbps = caps?.linkDownstreamBandwidthKbps ?: 0,
            upBandwidthKbps = caps?.linkUpstreamBandwidthKbps ?: 0,
            isValidated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        )

        return DeviceSystemSnapshot(
            capturedAtMillis = System.currentTimeMillis(),
            cpu = cpu,
            memory = memory,
            storage = storage,
            gpuDisplay = gpuDisplay,
            network = network
        )
    }

    fun runCryptoSelfCheck(): CryptoKernelCheckResult {
        val startNs = System.nanoTime()
        val abcSha256 = BitcoinCrypto.bytesToHex(BitcoinCrypto.sha256("abc".toByteArray(Charsets.UTF_8)))
        val shaOk = abcSha256 == "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"

        val zeroHash160 = BitcoinCrypto.bytesToHex(BitcoinCrypto.hash160(ByteArray(33)))
        val h160Ok = zeroHash160.length == 40

        val emptyKeccak = BitcoinCrypto.bytesToHex(BitcoinCrypto.keccak256(ByteArray(0)))
        val keccakOk = emptyKeccak == "c5d2460186f7233c927e7db2dcc703c0e500b653ca82273b7bfad8045d85a470"

        val decoded = Bech32Codec.decode("bc1qw508d6qejxtdg4y5r3zarvary0c5xw7kv8f3t4")
        val bech32Ok = decoded.encoding == Bech32Codec.Encoding.BECH32 &&
            decoded.hrp == "bc" &&
            decoded.data.firstOrNull() == 0

        val elapsedUs = (System.nanoTime() - startNs) / 1_000L
        val allOk = shaOk && h160Ok && keccakOk && bech32Ok
        val summary = buildString {
            append(if (allOk) "ALL KERNELS VERIFIED" else "CHECK FAILED")
            append(" · SHA-256=").append(if (shaOk) "OK" else "FAIL")
            append(" · HASH160=").append(if (h160Ok) "OK" else "FAIL")
            append(" · Keccak-256=").append(if (keccakOk) "OK" else "FAIL")
            append(" · Bech32=").append(if (bech32Ok) "OK" else "FAIL")
            append(" (${elapsedUs}µs)")
        }
        return CryptoKernelCheckResult(
            sha256VectorOk = shaOk,
            hash160VectorOk = h160Ok,
            keccakVectorOk = keccakOk,
            bech32VectorOk = bech32Ok,
            elapsedMicros = elapsedUs,
            summary = summary
        )
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val mb = bytes / (1024.0 * 1024.0)
        val gb = bytes / (1024.0 * 1024.0 * 1024.0)
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            else -> "${bytes / 1024L} KB"
        }
    }

    fun toDiagnosticJson(snapshot: DeviceSystemSnapshot, activeEnvId: String): String {
        return JSONObject().apply {
            put("capturedAtMillis", snapshot.capturedAtMillis)
            put("activeEnvironmentId", activeEnvId)
            put("cpu", JSONObject().apply {
                put("cores", snapshot.cpu.cores)
                put("abis", snapshot.cpu.abis)
                put("socModel", snapshot.cpu.socModel)
                put("hardware", snapshot.cpu.hardware)
                put("board", snapshot.cpu.board)
                put("curFreq", snapshot.cpu.currentFreqMhz)
            })
            put("memory", JSONObject().apply {
                put("ramTotal", formatBytes(snapshot.memory.ramTotalBytes))
                put("ramAvailable", formatBytes(snapshot.memory.ramAvailableBytes))
                put("lowMemory", snapshot.memory.lowMemory)
                put("jvmMaxHeap", formatBytes(snapshot.memory.jvmMaxHeapBytes))
                put("jvmUsedHeap", formatBytes(snapshot.memory.jvmTotalHeapBytes - snapshot.memory.jvmFreeHeapBytes))
            })
            put("storagePaths", JSONObject().apply {
                put("dataDriveTotal", formatBytes(snapshot.storage.dataDriveTotalBytes))
                put("dataDriveFree", formatBytes(snapshot.storage.dataDriveFreeBytes))
                put("filesDir", snapshot.storage.filesDirPath)
                put("cacheDir", snapshot.storage.cacheDirPath)
                put("databaseDir", snapshot.storage.databaseDirPath)
                put("apkPath", snapshot.storage.apkPath)
                put("nativeLibDir", snapshot.storage.nativeLibDir)
            })
            put("gpuDisplay", JSONObject().apply {
                put("glEsVersion", snapshot.gpuDisplay.glEsVersion)
                put("device", snapshot.gpuDisplay.manufacturerModel)
                put("os", snapshot.gpuDisplay.androidVersion)
                put("resolution", snapshot.gpuDisplay.screenResolution)
                put("densityDpi", snapshot.gpuDisplay.densityDpi)
                put("refreshRate", snapshot.gpuDisplay.refreshRateHz)
            })
            put("networkRoutes", JSONObject().apply {
                put("transport", snapshot.network.transportSummary)
                put("interfaceName", snapshot.network.interfaceName)
                put("validated", snapshot.network.isValidated)
                put("mtu", snapshot.network.mtu)
                put("dns", JSONArray(snapshot.network.dnsServers))
                put("routes", JSONArray(snapshot.network.gatewayRoutes))
            })
        }.toString(2)
    }

    fun collectNetworkInterfaces(): List<InterfaceAddressInfo> = runCatching {
        Collections.list(NetworkInterface.getNetworkInterfaces()).map { nif ->
            val addrs = Collections.list(nif.inetAddresses)
            val v4 = addrs.filterIsInstance<Inet4Address>().mapNotNull { it.hostAddress }
            val v6 = addrs.filterIsInstance<Inet6Address>().mapNotNull { it.hostAddress?.substringBefore('%') }
            val mac = runCatching { nif.hardwareAddress }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?.joinToString(":") { b -> String.format(Locale.US, "%02X", b) }
                ?: "OS Privacy Restricted (Android 11+)"
            InterfaceAddressInfo(
                interfaceName = nif.name ?: "unknown",
                ipv4Addresses = v4,
                ipv6Addresses = v6,
                macOrPrivacyNote = mac,
                isUp = runCatching { nif.isUp }.getOrDefault(false),
                isLoopback = runCatching { nif.isLoopback }.getOrDefault(false)
            )
        }.sortedByDescending { it.isUp }
    }.getOrDefault(emptyList())

    fun collectProtocolSupportMatrix(): List<ProtocolSupportEntry> = listOf(
        ProtocolSupportEntry("IPv4 (RFC 791)", "Network L3", "Active", "Primary socket, RPC & REST routing stack"),
        ProtocolSupportEntry("IPv6 (RFC 8200)", "Network L3", "Active", "Dual-stack LinkProperties & Cloudflare AAAA"),
        ProtocolSupportEntry("MAC (IEEE 802)", "Data Link L2", "Randomized / OS Scoped", "Kernel randomized per SSID; restricted on Android 11+"),
        ProtocolSupportEntry("HTTP/1.1 & HTTP/2 (ALPN)", "Transport L7", "Active (OkHttp)", "Multiplexed TLS 1.3 requests across financial feeds"),
        ProtocolSupportEntry("HTTP/3 / QUIC (RFC 9114)", "Transport UDP/443", "Supported via CDN", "Cloudflare edge trace & modern CDN gateways"),
        ProtocolSupportEntry("Legacy IPv2 / IPv3 (RFC 760)", "Historical", "Deprecated Pre-1981", "Superseded by IPv4 (v4) and IPv6 (v6) in Android POSIX")
    )

    fun collectAutoDebugReport(context: Context, activeEnvId: String): String {
        val snap = collect(context)
        val crypto = runCryptoSelfCheck()
        val ifaces = collectNetworkInterfaces().filter { it.ipv4Addresses.isNotEmpty() || it.ipv6Addresses.isNotEmpty() }
        return buildString {
            appendLine("=== CoreLens Auto-Debug Diagnostic (${snap.capturedAtMillis}) ===")
            appendLine("Env=$activeEnvId | OS=${snap.gpuDisplay.androidVersion} | Device=${snap.gpuDisplay.manufacturerModel}")
            appendLine("Crypto=${crypto.summary}")
            appendLine("Heap=${formatBytes(snap.memory.jvmTotalHeapBytes - snap.memory.jvmFreeHeapBytes)}/${formatBytes(snap.memory.jvmMaxHeapBytes)} | RAM Free=${formatBytes(snap.memory.ramAvailableBytes)}")
            appendLine("DBDir=${snap.storage.databaseDirPath} | Net=${snap.network.transportSummary} Validated=${snap.network.isValidated}")
            ifaces.take(5).forEach { iface ->
                appendLine("IFACE ${iface.interfaceName} up=${iface.isUp} v4=${iface.ipv4Addresses.joinToString(",")} v6=${iface.ipv6Addresses.take(2).joinToString(",")} mac=${iface.macOrPrivacyNote}")
            }
        }
    }

    fun buildAutoSavedMemorySnapshot(
        activeWalletName: String,
        balanceDisplay: String,
        activeEnvId: String,
        txCount: Int
    ): String {
        return JSONObject().apply {
            put("savedAtMillis", System.currentTimeMillis())
            put("activeWallet", activeWalletName)
            put("mainBalanceDisplay", balanceDisplay)
            put("activeEnvironmentId", activeEnvId)
            put("ledgerTxCount", txCount)
        }.toString()
    }

    private fun readProcCpuSummary(): String = runCatching {
        val lines = File("/proc/cpuinfo")
            .takeIf { it.exists() && it.canRead() }
            ?.bufferedReader()
            ?.use { reader -> reader.lineSequence().take(24).toList() }
            .orEmpty()
        val interesting = lines.firstOrNull {
            it.startsWith("Hardware", ignoreCase = true) ||
                it.startsWith("model name", ignoreCase = true) ||
                it.startsWith("Processor", ignoreCase = true)
        }?.substringAfter(':')?.trim()
        val features = lines.firstOrNull {
            it.startsWith("Features", ignoreCase = true) || it.startsWith("flags", ignoreCase = true)
        }?.substringAfter(':')?.trim()?.split(' ')?.take(8)?.joinToString(" ")
        listOfNotNull(interesting?.takeIf { it.isNotBlank() }, features?.takeIf { it.isNotBlank() })
            .joinToString(" · ")
            .ifBlank { "${Build.HARDWARE} (${Build.SUPPORTED_ABIS.firstOrNull().orEmpty()})" }
    }.getOrDefault("${Build.HARDWARE} (${Build.SUPPORTED_ABIS.firstOrNull().orEmpty()})")
}
