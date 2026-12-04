import type { CryptoCurrencyCode, FiatCurrencyCode, LiveMarketAsset, LiveNetworkProbe } from '../types.ts';
import { CRYPTO_CURRENCIES, FIAT_CURRENCIES } from '../data/financialDirectory.ts';

interface CachedEntry<T> {
    data: T;
    fetchedAt: number;
}

const CACHE_TTL_MS = 30_000;
let marketCache: CachedEntry<LiveMarketAsset[]> | null = null;
let fxCache: CachedEntry<{ rates: Record<FiatCurrencyCode, number>; source: 'live' | 'cached'; updatedAt: string }> | null = null;
let networkCache: CachedEntry<LiveNetworkProbe[]> | null = null;

const COINGECKO_IDS: Partial<Record<CryptoCurrencyCode, string>> = {
    BTC: 'bitcoin',
    ETH: 'ethereum',
    SOL: 'solana',
    BNB: 'binancecoin',
    USDC: 'usd-coin',
    USDT: 'tether',
    XRP: 'ripple',
    ADA: 'cardano',
    AVAX: 'avalanche-2',
    DOT: 'polkadot',
    MATIC: 'matic-network',
    LINK: 'chainlink',
    LTC: 'litecoin',
    TRX: 'tron',
    DOGE: 'dogecoin',
    TON: 'the-open-network',
    SUI: 'sui'
};

export async function fetchLiveMarkets(forceRefresh = false): Promise<{ assets: LiveMarketAsset[]; source: 'live' | 'cached'; fetchedAt: string }> {
    const now = Date.now();
    if (!forceRefresh && marketCache && now - marketCache.fetchedAt < CACHE_TTL_MS) {
        return {
            assets: marketCache.data,
            source: 'cached',
            fetchedAt: new Date(marketCache.fetchedAt).toISOString()
        };
    }

    const ids = Object.values(COINGECKO_IDS).join(',');
    try {
        const url = `https://api.coingecko.com/api/v3/simple/price?ids=${encodeURIComponent(ids)}&vs_currencies=usd&include_24hr_change=true&include_24hr_vol=true`;
        const res = await fetch(url, {
            signal: AbortSignal.timeout(4500),
            headers: { Accept: 'application/json', 'User-Agent': 'PlexusDecillion/1.0' }
        });

        if (!res.ok) {
            throw new Error(`CoinGecko HTTP ${res.status}`);
        }

        const payload = (await res.json()) as Record<string, { usd?: number; usd_24h_change?: number; usd_24h_vol?: number }>;

        const assets: LiveMarketAsset[] = CRYPTO_CURRENCIES.map((item) => {
            if (item.code === 'PDX') {
                // PDX anchored to BTC/ETH basket momentum with $0.15 base
                const btcChg = payload.bitcoin?.usd_24h_change ?? 1.85;
                const ethChg = payload.ethereum?.usd_24h_change ?? 2.15;
                const composite = (btcChg + ethChg) / 2;
                return {
                    symbol: 'PDX',
                    name: item.name,
                    priceUsd: Number((0.15 * (1 + composite / 500)).toFixed(4)),
                    change24h: Number(composite.toFixed(2)),
                    volume24hUsd: 48_250_000,
                    source: 'live'
                };
            }

            const cgId = COINGECKO_IDS[item.code];
            const entry = cgId ? payload[cgId] : undefined;
            const livePrice = entry?.usd;

            return {
                symbol: item.code,
                name: item.name,
                priceUsd: typeof livePrice === 'number' && livePrice > 0 ? livePrice : item.defaultUsd,
                change24h: typeof entry?.usd_24h_change === 'number' ? Number(entry.usd_24h_change.toFixed(2)) : 0,
                volume24hUsd: typeof entry?.usd_24h_vol === 'number' ? Math.round(entry.usd_24h_vol) : 0,
                source: typeof livePrice === 'number' && livePrice > 0 ? 'live' : 'cached'
            };
        });

        marketCache = { data: assets, fetchedAt: now };
        return { assets, source: 'live', fetchedAt: new Date(now).toISOString() };
    } catch {
        // Fallback to cached or default baseline if rate-limited/offline
        if (marketCache) {
            return {
                assets: marketCache.data,
                source: 'cached',
                fetchedAt: new Date(marketCache.fetchedAt).toISOString()
            };
        }

        const fallbackAssets: LiveMarketAsset[] = CRYPTO_CURRENCIES.map((item) => ({
            symbol: item.code,
            name: item.name,
            priceUsd: item.defaultUsd,
            change24h: 0,
            volume24hUsd: 0,
            source: 'cached'
        }));
        marketCache = { data: fallbackAssets, fetchedAt: now };
        return { assets: fallbackAssets, source: 'cached', fetchedAt: new Date(now).toISOString() };
    }
}

export async function fetchLiveFxRates(forceRefresh = false): Promise<{
    rates: Record<FiatCurrencyCode, number>;
    source: 'live' | 'cached';
    updatedAt: string;
}> {
    const now = Date.now();
    if (!forceRefresh && fxCache && now - fxCache.fetchedAt < CACHE_TTL_MS * 4) {
        return { ...fxCache.data, source: 'cached' };
    }

    const defaultRates = FIAT_CURRENCIES.reduce((acc, f) => {
        acc[f.code] = f.defaultPerUsd;
        return acc;
    }, {} as Record<FiatCurrencyCode, number>);

    try {
        const res = await fetch('https://open.er-api.com/v6/latest/USD', {
            signal: AbortSignal.timeout(4500),
            headers: { Accept: 'application/json' }
        });
        if (!res.ok) throw new Error(`ER-API HTTP ${res.status}`);

        const data = (await res.json()) as { result?: string; rates?: Record<string, number> };
        if (data.result !== 'success' || !data.rates) {
            throw new Error('Invalid FX payload');
        }

        const merged = { ...defaultRates };
        for (const fiat of FIAT_CURRENCIES) {
            const val = data.rates[fiat.code];
            if (typeof val === 'number' && val > 0) {
                merged[fiat.code] = val;
            }
        }

        const payload = {
            rates: merged,
            source: 'live' as const,
            updatedAt: new Date(now).toISOString()
        };
        fxCache = { data: payload, fetchedAt: now };
        return payload;
    } catch {
        if (fxCache) {
            return { ...fxCache.data, source: 'cached' };
        }
        const fallback = {
            rates: defaultRates,
            source: 'cached' as const,
            updatedAt: new Date(now).toISOString()
        };
        fxCache = { data: fallback, fetchedAt: now };
        return fallback;
    }
}

async function probeEvmRpc(id: string, name: string, symbol: string, chainId: number, rpcUrl: string, explorerUrl: string): Promise<LiveNetworkProbe> {
    const started = Date.now();
    try {
        const res = await fetch(rpcUrl, {
            method: 'POST',
            signal: AbortSignal.timeout(3500),
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ jsonrpc: '2.0', id: 1, method: 'eth_blockNumber', params: [] })
        });
        const latencyMs = Date.now() - started;
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const json = (await res.json()) as { result?: string };
        const blockHeight = json.result ? parseInt(json.result, 16) : 0;
        return {
            id,
            name,
            symbol,
            chainId,
            status: blockHeight > 0 ? 'online' : 'degraded',
            blockHeight: blockHeight > 0 ? blockHeight : 'SYNCING',
            latencyMs,
            rpcUrl,
            explorerUrl,
            checkedAt: new Date().toISOString()
        };
    } catch {
        return {
            id,
            name,
            symbol,
            chainId,
            status: 'offline',
            blockHeight: 'UNREACHABLE',
            latencyMs: Date.now() - started,
            rpcUrl,
            explorerUrl,
            checkedAt: new Date().toISOString()
        };
    }
}

async function probeBitcoin(): Promise<LiveNetworkProbe> {
    const started = Date.now();
    const rpcUrl = 'https://mempool.space/api/blocks/tip/height';
    try {
        const res = await fetch(rpcUrl, { signal: AbortSignal.timeout(3500) });
        const latencyMs = Date.now() - started;
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const heightText = await res.text();
        const blockHeight = Number(heightText.trim());
        return {
            id: 'bitcoin',
            name: 'Bitcoin Mainnet',
            symbol: 'BTC',
            chainId: 'mainnet',
            status: Number.isFinite(blockHeight) && blockHeight > 0 ? 'online' : 'degraded',
            blockHeight: Number.isFinite(blockHeight) ? blockHeight : heightText.trim(),
            latencyMs,
            rpcUrl: 'https://mempool.space/api',
            explorerUrl: 'https://mempool.space/',
            checkedAt: new Date().toISOString()
        };
    } catch {
        return {
            id: 'bitcoin',
            name: 'Bitcoin Mainnet',
            symbol: 'BTC',
            chainId: 'mainnet',
            status: 'offline',
            blockHeight: 'UNREACHABLE',
            latencyMs: Date.now() - started,
            rpcUrl: 'https://mempool.space/api',
            explorerUrl: 'https://mempool.space/',
            checkedAt: new Date().toISOString()
        };
    }
}

async function probeSolana(): Promise<LiveNetworkProbe> {
    const started = Date.now();
    const rpcUrl = 'https://api.mainnet-beta.solana.com';
    try {
        const res = await fetch(rpcUrl, {
            method: 'POST',
            signal: AbortSignal.timeout(3500),
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ jsonrpc: '2.0', id: 1, method: 'getSlot' })
        });
        const latencyMs = Date.now() - started;
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const json = (await res.json()) as { result?: number };
        return {
            id: 'solana',
            name: 'Solana Mainnet-Beta',
            symbol: 'SOL',
            chainId: 'mainnet-beta',
            status: typeof json.result === 'number' ? 'online' : 'degraded',
            blockHeight: typeof json.result === 'number' ? json.result : 'SYNCING',
            latencyMs,
            rpcUrl,
            explorerUrl: 'https://solscan.io/',
            checkedAt: new Date().toISOString()
        };
    } catch {
        return {
            id: 'solana',
            name: 'Solana Mainnet-Beta',
            symbol: 'SOL',
            chainId: 'mainnet-beta',
            status: 'offline',
            blockHeight: 'UNREACHABLE',
            latencyMs: Date.now() - started,
            rpcUrl,
            explorerUrl: 'https://solscan.io/',
            checkedAt: new Date().toISOString()
        };
    }
}

export async function probeLiveNetworks(localBlockHeight: number, forceRefresh = false): Promise<LiveNetworkProbe[]> {
    const now = Date.now();
    if (!forceRefresh && networkCache && now - networkCache.fetchedAt < CACHE_TTL_MS) {
        return networkCache.data.map((n) =>
            n.id === 'plexus-mesh' ? { ...n, blockHeight: localBlockHeight, checkedAt: new Date().toISOString() } : n
        );
    }

    const probes = await Promise.all([
        probeBitcoin(),
        probeEvmRpc('ethereum', 'Ethereum Mainnet', 'ETH', 1, 'https://ethereum-rpc.publicnode.com', 'https://etherscan.io/'),
        probeSolana(),
        probeEvmRpc('bsc', 'BNB Smart Chain', 'BNB', 56, 'https://bsc-rpc.publicnode.com', 'https://bscscan.com/'),
        probeEvmRpc('polygon', 'Polygon PoS', 'MATIC', 137, 'https://polygon-bor-rpc.publicnode.com', 'https://polygonscan.com/'),
        probeEvmRpc('arbitrum', 'Arbitrum One', 'ETH', 42161, 'https://arbitrum-one-rpc.publicnode.com', 'https://arbiscan.io/'),
        probeEvmRpc('optimism', 'OP Mainnet', 'ETH', 10, 'https://optimism-rpc.publicnode.com', 'https://optimistic.etherscan.io/'),
        probeEvmRpc('base', 'Base Mainnet', 'ETH', 8453, 'https://base-rpc.publicnode.com', 'https://basescan.org/'),
        probeEvmRpc('avalanche', 'Avalanche C-Chain', 'AVAX', 43114, 'https://avalanche-c-chain-rpc.publicnode.com', 'https://snowtrace.io/')
    ]);

    const localMesh: LiveNetworkProbe = {
        id: 'plexus-mesh',
        name: 'Plexus Decillion Sovereign Mesh',
        symbol: 'PDX',
        chainId: 888888,
        status: 'online',
        blockHeight: localBlockHeight,
        latencyMs: 1,
        rpcUrl: '/api/health',
        explorerUrl: '#archive',
        checkedAt: new Date().toISOString()
    };

    const allProbes = [localMesh, ...probes];
    networkCache = { data: allProbes, fetchedAt: now };
    return allProbes;
}
