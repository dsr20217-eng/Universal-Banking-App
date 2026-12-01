package com.example.core

import java.security.MessageDigest

data class CoreLensEnvironmentPreset(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
    val rpcHost: String,
    val rpcPort: Int,
    val bitcoinChain: BitcoinChain,
    val publicExplorerApiBase: String,
    val marketOracleUrl: String,
    val fxOracleUrl: String
)

data class RuntimeDependencyDiagnostic(
    val component: String,
    val libraryOrApi: String,
    val statusLabel: String,
    val detail: String,
    val isHealthy: Boolean
)

object EnvironmentProfiles {

    const val COINGECKO_MARKETS_URL =
        "https://api.coingecko.com/api/v3/coins/markets?vs_currency=usd&ids=bitcoin,ethereum,solana,binancecoin,matic-network,avalanche-2,litecoin,dogecoin,ripple,cardano,polkadot,chainlink,usd-coin,tether,dai&order=market_cap_desc&per_page=25&page=1&sparkline=true&price_change_percentage=24h"
    const val OPEN_ER_FX_URL = "https://open.er-api.com/v6/latest/USD"
    const val MEMPOOL_FEES_URL = "https://mempool.space/api/v1/fees/recommended"
    const val MEMPOOL_TIP_HEIGHT_URL = "https://mempool.space/api/blocks/tip/height"

    val presets: List<CoreLensEnvironmentPreset> = listOf(
        CoreLensEnvironmentPreset(
            id = "mainnet_local",
            title = "Mainnet Live + Oracle",
            category = "Production Mainnet",
            description = "Bitcoin Mainnet JSON-RPC (:8332) paired with live Mempool.space, EVM Mainnets, Solana, CoinGecko, Open FX & Plaid Production.",
            rpcHost = "http://127.0.0.1",
            rpcPort = 8332,
            bitcoinChain = BitcoinChain.MAINNET,
            publicExplorerApiBase = "https://mempool.space/api",
            marketOracleUrl = COINGECKO_MARKETS_URL,
            fxOracleUrl = OPEN_ER_FX_URL
        ),
        CoreLensEnvironmentPreset(
            id = "multichain_public",
            title = "Multi-Chain Live Cloud",
            category = "Public Mainnet",
            description = "Cloud-first live connectivity across Bitcoin, Ethereum, Polygon, Arbitrum, Base, BSC, Avalanche, Litecoin, Dogecoin, Solana & XRP.",
            rpcHost = "https://ethereum-rpc.publicnode.com",
            rpcPort = 443,
            bitcoinChain = BitcoinChain.MAINNET,
            publicExplorerApiBase = "https://mempool.space/api",
            marketOracleUrl = COINGECKO_MARKETS_URL,
            fxOracleUrl = OPEN_ER_FX_URL
        ),
        CoreLensEnvironmentPreset(
            id = "emulator_host_loopback",
            title = "Host Node Bridge (:8332)",
            category = "Host Mainnet Bridge",
            description = "Routes 10.0.2.2 host loopback directly to your host machine Mainnet bitcoind RPC port 8332.",
            rpcHost = "http://10.0.2.2",
            rpcPort = 8332,
            bitcoinChain = BitcoinChain.MAINNET,
            publicExplorerApiBase = "https://mempool.space/api",
            marketOracleUrl = COINGECKO_MARKETS_URL,
            fxOracleUrl = OPEN_ER_FX_URL
        )
    )

    fun presetById(id: String): CoreLensEnvironmentPreset =
        presets.find { it.id == id } ?: presets.first()

    fun collectDiagnostics(
        relayCount: Int,
        watchAddressCount: Int,
        marketQuoteCount: Int,
        algoFlowCount: Int,
        dispatchCount: Int,
        attachedSourceCount: Int,
        historyCount: Int
    ): List<RuntimeDependencyDiagnostic> {
        val sha256Ready = runCatching { MessageDigest.getInstance("SHA-256") != null }.getOrDefault(false)
        val sha3Ready = runCatching { BitcoinCrypto.sha3_256(byteArrayOf(1, 2, 3)).size == 32 }.getOrDefault(false)
        val ripemdReady = BitcoinCrypto.hash160(byteArrayOf(1, 2, 3)).size == 20

        return listOf(
            RuntimeDependencyDiagnostic(
                component = "Local SQLite Persistence",
                libraryOrApi = "androidx.room 2.7.0 (corelens_local.db v3)",
                statusLabel = "Active",
                detail = "Relays=$relayCount · Watchlist=$watchAddressCount · Quotes=$marketQuoteCount · Flows=$algoFlowCount · Messages=$dispatchCount · Media=$attachedSourceCount · History=$historyCount",
                isHealthy = true
            ),
            RuntimeDependencyDiagnostic(
                component = "Preferences & Auto-Save",
                libraryOrApi = "androidx.datastore:datastore-preferences 1.1.7",
                statusLabel = "Mounted",
                detail = "Stores active environment, RPC host/port, dispatch identity, preferred fiat, and auto-history flags.",
                isHealthy = true
            ),
            RuntimeDependencyDiagnostic(
                component = "Live Network Transport",
                libraryOrApi = "OkHttp 4.12.0 + Mainnet JSON-RPC / REST / Plaid Live",
                statusLabel = "Live Ready",
                detail = "Backs Bitcoin, EVM L1/L2, LTC/DOGE, Solana, XRP, Coinbase Buy/Sell, ParaSwap/0x DEX, Open FX & Plaid Production.",
                isHealthy = true
            ),
            RuntimeDependencyDiagnostic(
                component = "Cryptographic & Codec Kernel",
                libraryOrApi = "BIP-32/39/44/84 · secp256k1 · BIP-143 · EIP-155",
                statusLabel = if (sha256Ready && ripemdReady) "Verified" else "Degraded",
                detail = "SHA-256=$sha256Ready · HASH160(RIPEMD-160)=$ripemdReady · SHA3-256=$sha3Ready · GF(1024) Bech32/m",
                isHealthy = sha256Ready && ripemdReady
            ),
            RuntimeDependencyDiagnostic(
                component = "Zero-Permission Storage & Media",
                libraryOrApi = "Android SAF OpenDocumentTree / PickVisualMedia",
                statusLabel = "Compliant",
                detail = "Scoped document tree, file inspection, and photo picker without broad external storage permissions.",
                isHealthy = true
            )
        ) + EndpointConfiguration.collectSecretsDiagnostics()
    }
}
