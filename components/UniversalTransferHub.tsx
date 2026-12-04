import React, { useState, useMemo } from 'react';
import { RefreshCw, ArrowRightLeft, ArrowRight, CheckCircle2 } from 'lucide-react';
import {
    CRYPTO_CURRENCIES,
    FIAT_CURRENCIES,
    ALL_CURRENCIES,
    ALL_NETWORKS,
    BANK_RAILS,
    PREPAID_PROVIDERS
} from '../data/financialDirectory';
import type {
    AnyCurrencyCode,
    FiatCurrencyCode,
    LinkedExternalAccount,
    LiveMarketAsset,
    UniversalTransferRecord
} from '../types';

interface UniversalTransferHubProps {
    balances: Record<string, number>;
    liveMarkets: LiveMarketAsset[];
    marketSource: 'live' | 'cached';
    fxRates: Record<FiatCurrencyCode, number>;
    fxSource: 'live' | 'cached';
    linkedAccounts: LinkedExternalAccount[];
    transfers: UniversalTransferRecord[];
    defaultRail?: string;
    defaultCurrency?: AnyCurrencyCode;
    onRefreshLiveRates: () => void;
    onExecuteTransfer: (payload: {
        kind: UniversalTransferRecord['kind'];
        fromRail: string;
        toRail: string;
        fromCurrency: AnyCurrencyCode;
        toCurrency: AnyCurrencyCode;
        amount: number;
    }) => Promise<UniversalTransferRecord | null>;
}

const UniversalTransferHub: React.FC<UniversalTransferHubProps> = ({
    balances,
    liveMarkets,
    marketSource,
    fxRates,
    fxSource,
    linkedAccounts,
    transfers,
    defaultRail,
    defaultCurrency,
    onRefreshLiveRates,
    onExecuteTransfer
}) => {
    const [kind, setKind] = useState<UniversalTransferRecord['kind']>('transfer');
    const [fromRail, setFromRail] = useState<string>('Sovereign Vault (Primary)');
    const [toRail, setToRail] = useState<string>(defaultRail || 'Ledger Live & Stax / Nano X');
    const [fromCurrency, setFromCurrency] = useState<AnyCurrencyCode>('USD');
    const [toCurrency, setToCurrency] = useState<AnyCurrencyCode>(defaultCurrency || 'BTC');
    const [amount, setAmount] = useState<string>('1000');
    const [submitting, setSubmitting] = useState(false);
    const [lastReceipt, setLastReceipt] = useState<UniversalTransferRecord | null>(null);
    const [errorMsg, setErrorMsg] = useState<string | null>(null);
    const [balanceFilter, setBalanceFilter] = useState<'ALL' | 'CRYPTO' | 'FIAT'>('ALL');

    // Sync default rail/currency if navigated from Directory
    React.useEffect(() => {
        if (defaultRail) setToRail(defaultRail);
        if (defaultCurrency) setToCurrency(defaultCurrency);
    }, [defaultRail, defaultCurrency]);

    const railOptions = useMemo(() => {
        const linked = linkedAccounts.map((a) => `${a.label} (${a.providerName})`);
        const nets = ALL_NETWORKS.map((n) => `${n.name} (${n.symbol})`);
        const banks = BANK_RAILS.map((b) => b.name);
        const cards = PREPAID_PROVIDERS.map((p) => p.name);
        return Array.from(new Set(['Sovereign Vault (Primary)', ...linked, ...banks, ...cards, ...nets]));
    }, [linkedAccounts]);

    const getUsdPrice = (code: AnyCurrencyCode): number => {
        const live = liveMarkets.find((m) => m.symbol === code);
        if (live) return live.priceUsd;
        const fallbackCrypto = CRYPTO_CURRENCIES.find((c) => c.code === code);
        if (fallbackCrypto) return fallbackCrypto.defaultUsd;
        const perUsd = fxRates[code as FiatCurrencyCode];
        if (typeof perUsd === 'number' && perUsd > 0) return 1 / perUsd;
        const fallbackFiat = FIAT_CURRENCIES.find((f) => f.code === code);
        if (fallbackFiat) return 1 / fallbackFiat.defaultPerUsd;
        return 1;
    };

    const preview = useMemo(() => {
        const num = parseFloat(amount) || 0;
        const fromUsd = getUsdPrice(fromCurrency);
        const toUsd = getUsdPrice(toCurrency);
        const rate = fromUsd / toUsd;
        const grossUsd = num * fromUsd;
        const feeUsd = num > 0 ? Number((kind === 'convert' ? grossUsd * 0.001 : Math.min(25, Math.max(0.25, grossUsd * 0.0025))).toFixed(2)) : 0;
        const netUsd = Math.max(0, grossUsd - feeUsd);
        const estimatedReceive = netUsd / toUsd;
        return { rate, grossUsd, feeUsd, estimatedReceive };
    }, [amount, fromCurrency, toCurrency, kind, liveMarkets, fxRates]);

    const handleSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        const num = parseFloat(amount);
        if (!Number.isFinite(num) || num <= 0) {
            setErrorMsg('Enter a valid positive amount.');
            return;
        }
        setSubmitting(true);
        setErrorMsg(null);
        try {
            const receipt = await onExecuteTransfer({
                kind,
                fromRail,
                toRail,
                fromCurrency,
                toCurrency,
                amount: num
            });
            if (receipt) {
                setLastReceipt(receipt);
            }
        } catch (err) {
            setErrorMsg(err instanceof Error ? err.message : 'Settlement failed');
        } finally {
            setSubmitting(false);
        }
    };

    const displayedCurrencies = useMemo(() => {
        if (balanceFilter === 'CRYPTO') return CRYPTO_CURRENCIES.map((c) => c.code);
        if (balanceFilter === 'FIAT') return FIAT_CURRENCIES.map((f) => f.code);
        return ALL_CURRENCIES;
    }, [balanceFilter]);

    return (
        <div className="flex flex-col h-full bg-[#050508] text-[#e0e0e0] overflow-hidden">
            {/* Header & Live Feed Status */}
            <div className="border-b border-gold/25 bg-[#08080c] px-5 py-3.5 flex flex-wrap items-center justify-between gap-4 shrink-0">
                <div>
                    <h2 className="font-mythic text-base font-bold text-gold tracking-wider">
                        Universal Multi-Currency &amp; Cross-Rail Transfer Hub
                    </h2>
                    <p className="text-xs text-dim mt-0.5">
                        Live Internet Pricing ({marketSource === 'live' ? 'CoinGecko Live' : 'Cached'}) · Global FX ({fxSource === 'live' ? 'ER-API Live' : 'Cached'}) · 34 Crypto &amp; Fiat Currencies
                    </p>
                </div>

                <button
                    onClick={onRefreshLiveRates}
                    className="px-3 py-1.5 text-xs bg-gold/15 border border-gold/50 text-gold hover:bg-gold hover:text-black rounded transition-colors whitespace-nowrap shrink-0 flex items-center gap-1.5"
                >
                    <RefreshCw className="w-3.5 h-3.5" />
                    <span>Refresh Live Market &amp; FX Rates</span>
                </button>
            </div>

            {/* Live Market Ticker Row */}
            <div className="border-b border-[#1c1c24] bg-[#040407] px-5 py-2 flex items-center gap-6 overflow-x-auto shrink-0 text-xs font-mono tabular-nums">
                {(liveMarkets.length > 0 ? liveMarkets.slice(0, 10) : []).map((asset) => (
                    <div key={asset.symbol} className="flex items-center gap-2 shrink-0">
                        <span className="text-white font-semibold">{asset.symbol}</span>
                        <span className="text-gold">${asset.priceUsd.toLocaleString(undefined, { maximumFractionDigits: asset.priceUsd < 2 ? 4 : 2 })}</span>
                        <span className={asset.change24h >= 0 ? 'text-emerald-400' : 'text-rage'}>
                            {asset.change24h >= 0 ? '+' : ''}{asset.change24h.toFixed(2)}%
                        </span>
                    </div>
                ))}
            </div>

            {/* Main 2-Column Workspace */}
            <div className="flex-1 overflow-y-auto p-5 grid grid-cols-1 xl:grid-cols-12 gap-5">
                {/* Left 5 cols: Transfer & Conversion Form */}
                <div className="xl:col-span-5 border border-[#24242c] bg-[#09090d] p-5 flex flex-col justify-between space-y-4">
                    <form onSubmit={handleSubmit} className="space-y-4">
                        <div className="flex items-center justify-between border-b border-[#1d1d25] pb-3">
                            <span className="font-mythic text-sm text-gold font-bold">Settlement Order</span>
                            <div className="flex items-center gap-1 bg-black border border-[#2a2a32] p-0.5 rounded text-xs">
                                {([
                                    { id: 'transfer', label: 'Transfer' },
                                    { id: 'convert', label: 'Convert' },
                                    { id: 'onramp', label: 'On-Ramp' },
                                    { id: 'offramp', label: 'Payout' }
                                ] as const).map((m) => (
                                    <button
                                        type="button"
                                        key={m.id}
                                        onClick={() => {
                                            setKind(m.id);
                                            if (m.id === 'convert') {
                                                setFromRail('Sovereign Vault (Primary)');
                                                setToRail('Sovereign Vault (Primary)');
                                            } else if (m.id === 'onramp') {
                                                setToRail('Sovereign Vault (Primary)');
                                            }
                                        }}
                                        className={`px-2.5 py-1 rounded transition-colors whitespace-nowrap ${
                                            kind === m.id ? 'bg-gold text-black font-semibold' : 'text-dim hover:text-white'
                                        }`}
                                    >
                                        {m.label}
                                    </button>
                                ))}
                            </div>
                        </div>

                        <div className="space-y-3 text-xs">
                            <div>
                                <label className="block text-dim mb-1">Source Rail / Account</label>
                                <select
                                    value={fromRail}
                                    onChange={(e) => setFromRail(e.target.value)}
                                    className="w-full bg-black border border-[#2a2a32] rounded px-3 py-2 text-white focus:border-gold focus:outline-none"
                                >
                                    {railOptions.map((r) => (
                                        <option key={`from-${r}`} value={r}>{r}</option>
                                    ))}
                                </select>
                            </div>

                            <div>
                                <label className="block text-dim mb-1">Destination Rail / Wallet / Bank / Prepaid Card</label>
                                <select
                                    value={toRail}
                                    onChange={(e) => setToRail(e.target.value)}
                                    className="w-full bg-black border border-[#2a2a32] rounded px-3 py-2 text-white focus:border-gold focus:outline-none"
                                >
                                    {railOptions.map((r) => (
                                        <option key={`to-${r}`} value={r}>{r}</option>
                                    ))}
                                </select>
                            </div>

                            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                                <div>
                                    <label className="block text-dim mb-1">Send Currency</label>
                                    <select
                                        value={fromCurrency}
                                        onChange={(e) => setFromCurrency(e.target.value as AnyCurrencyCode)}
                                        className="w-full bg-black border border-[#2a2a32] rounded px-3 py-2 text-white font-mono focus:border-gold focus:outline-none"
                                    >
                                        {ALL_CURRENCIES.map((c) => (
                                            <option key={`fc-${c}`} value={c}>
                                                {c} (Bal: {(balances[c] ?? 0).toLocaleString(undefined, { maximumFractionDigits: 4 })})
                                            </option>
                                        ))}
                                    </select>
                                </div>
                                <div>
                                    <label className="block text-dim mb-1">Receive Currency</label>
                                    <select
                                        value={toCurrency}
                                        onChange={(e) => setToCurrency(e.target.value as AnyCurrencyCode)}
                                        className="w-full bg-black border border-[#2a2a32] rounded px-3 py-2 text-white font-mono focus:border-gold focus:outline-none"
                                    >
                                        {ALL_CURRENCIES.map((c) => (
                                            <option key={`tc-${c}`} value={c}>{c}</option>
                                        ))}
                                    </select>
                                </div>
                            </div>

                            <div>
                                <div className="flex justify-between mb-1">
                                    <label className="text-dim">Amount ({fromCurrency})</label>
                                    <span className="font-mono tabular-nums text-dim">
                                        Vault Available: {(balances[fromCurrency] ?? 0).toLocaleString(undefined, { maximumFractionDigits: 6 })}
                                    </span>
                                </div>
                                <input
                                    type="number"
                                    step="any"
                                    min="0"
                                    value={amount}
                                    onChange={(e) => setAmount(e.target.value)}
                                    className="w-full bg-black border border-[#2a2a32] rounded px-3 py-2.5 text-white font-mono tabular-nums text-sm focus:border-gold focus:outline-none"
                                    required
                                />
                            </div>
                        </div>

                        {/* Quote Summary */}
                        <div className="border border-[#1f1f28] bg-black/60 p-3.5 space-y-1.5 text-xs font-mono tabular-nums">
                            <div className="flex justify-between">
                                <span className="text-dim">Live Exchange Rate</span>
                                <span className="text-white">
                                    1 {fromCurrency} = {preview.rate.toLocaleString(undefined, { maximumFractionDigits: 6 })} {toCurrency}
                                </span>
                            </div>
                            <div className="flex justify-between">
                                <span className="text-dim">USD Value Equivalent</span>
                                <span className="text-white">${preview.grossUsd.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}</span>
                            </div>
                            <div className="flex justify-between">
                                <span className="text-dim">Network / Clearing Fee</span>
                                <span className="text-gold">${preview.feeUsd.toFixed(2)}</span>
                            </div>
                            <div className="flex justify-between pt-1.5 border-t border-[#1e1e26]">
                                <span className="text-dim">Estimated Net Settlement</span>
                                <span className="text-resolve font-bold">
                                    {preview.estimatedReceive.toLocaleString(undefined, { maximumFractionDigits: 6 })} {toCurrency}
                                </span>
                            </div>
                        </div>

                        {errorMsg && <div className="text-rage text-xs">{errorMsg}</div>}

                        {lastReceipt && (
                            <div className="border border-emerald-500/40 bg-emerald-950/20 p-3 text-xs flex items-start gap-2">
                                <CheckCircle2 className="w-4 h-4 text-emerald-400 shrink-0 mt-0.5" />
                                <div>
                                    <div className="text-emerald-300 font-semibold">
                                        Settled {lastReceipt.referenceId}
                                    </div>
                                    <div className="text-dim font-mono tabular-nums mt-0.5">
                                        {lastReceipt.fromAmount} {lastReceipt.fromCurrency} → {lastReceipt.toAmount} {lastReceipt.toCurrency}
                                    </div>
                                </div>
                            </div>
                        )}

                        <button
                            type="submit"
                            disabled={submitting}
                            className="w-full py-3 px-4 bg-gold text-black font-mythic font-bold text-xs uppercase tracking-wider rounded hover:bg-gold/90 transition-colors disabled:opacity-50 flex items-center justify-center gap-2"
                        >
                            <ArrowRightLeft className="w-4 h-4" />
                            <span>{submitting ? 'Settling Transaction...' : 'Execute Cross-Rail Transfer'}</span>
                        </button>
                    </form>
                </div>

                {/* Right 7 cols: Multi-Currency Treasury + Settlement History */}
                <div className="xl:col-span-7 flex flex-col gap-5">
                    {/* Multi-Currency Balances */}
                    <div className="border border-[#24242c] bg-[#09090d] p-4">
                        <div className="flex flex-wrap items-center justify-between gap-2 mb-3">
                            <h3 className="font-mythic text-sm text-gold font-bold">
                                Global Multi-Currency Balances ({displayedCurrencies.length})
                            </h3>
                            <div className="flex items-center gap-1 text-xs">
                                {(['ALL', 'CRYPTO', 'FIAT'] as const).map((f) => (
                                    <button
                                        key={f}
                                        onClick={() => setBalanceFilter(f)}
                                        className={`px-2.5 py-1 rounded transition-colors ${
                                            balanceFilter === f ? 'bg-resolve/15 text-resolve border border-resolve/40' : 'text-dim hover:text-white'
                                        }`}
                                    >
                                        {f === 'ALL' ? 'All 34' : f === 'CRYPTO' ? 'Crypto (18)' : 'Fiat (16)'}
                                    </button>
                                ))}
                            </div>
                        </div>

                        <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 gap-2.5 max-h-[260px] overflow-y-auto pr-1">
                            {displayedCurrencies.map((code) => {
                                const bal = balances[code] ?? 0;
                                const usdVal = bal * getUsdPrice(code);
                                return (
                                    <button
                                        key={code}
                                        onClick={() => setFromCurrency(code)}
                                        className={`p-2.5 border text-left transition-colors ${
                                            fromCurrency === code
                                                ? 'border-gold bg-gold/10'
                                                : 'border-[#1f1f26] bg-black/50 hover:border-[#383844]'
                                        }`}
                                    >
                                        <div className="flex items-center justify-between text-xs">
                                            <span className="font-semibold text-white">{code}</span>
                                            <span className="text-dim font-mono tabular-nums">${usdVal.toLocaleString(undefined, { maximumFractionDigits: 0 })}</span>
                                        </div>
                                        <div className="font-mono tabular-nums text-xs text-gold mt-1 truncate">
                                            {bal.toLocaleString(undefined, { maximumFractionDigits: 4 })}
                                        </div>
                                    </button>
                                );
                            })}
                        </div>
                    </div>

                    {/* Recent Cross-Rail Settlements */}
                    <div className="border border-[#24242c] bg-[#09090d] p-4 flex-1 min-h-[220px] flex flex-col">
                        <h3 className="font-mythic text-sm text-white font-bold mb-3">
                            Recent Cross-Rail &amp; Currency Settlements ({transfers.length})
                        </h3>

                        {transfers.length === 0 ? (
                            <div className="flex-1 flex flex-col items-center justify-center text-center py-8 border border-dashed border-[#24242c] text-xs text-dim">
                                <p>No universal settlements recorded yet.</p>
                                <p className="mt-1">Use the Settlement Order form to route crypto or fiat across wallets, banks, and prepaid cards.</p>
                            </div>
                        ) : (
                            <div className="overflow-x-auto flex-1">
                                <table className="w-full text-left border-collapse text-xs">
                                    <thead>
                                        <tr className="border-b border-[#22222c] text-dim">
                                            <th className="py-2 pr-3">Ref</th>
                                            <th className="py-2 pr-3">Route</th>
                                            <th className="py-2 pr-3 text-right">Sent</th>
                                            <th className="py-2 pr-3 text-right">Settled</th>
                                            <th className="py-2 text-right">Time</th>
                                        </tr>
                                    </thead>
                                    <tbody className="divide-y divide-[#181820] font-mono tabular-nums">
                                        {transfers.slice(0, 15).map((tx) => (
                                            <tr key={tx.id} className="hover:bg-white/[0.02]">
                                                <td className="py-2 pr-3 text-gold">{tx.referenceId}</td>
                                                <td className="py-2 pr-3 font-sans text-[#cbd0de] max-w-[240px] truncate">
                                                    {tx.fromRail} <ArrowRight className="w-3 h-3 inline mx-1 text-dim" /> {tx.toRail}
                                                </td>
                                                <td className="py-2 pr-3 text-right text-white">
                                                    {tx.fromAmount.toLocaleString(undefined, { maximumFractionDigits: 4 })} {tx.fromCurrency}
                                                </td>
                                                <td className="py-2 pr-3 text-right text-resolve">
                                                    {tx.toAmount.toLocaleString(undefined, { maximumFractionDigits: 4 })} {tx.toCurrency}
                                                </td>
                                                <td className="py-2 text-right text-dim">
                                                    {new Date(tx.timestamp).toLocaleTimeString()}
                                                </td>
                                            </tr>
                                        ))}
                                    </tbody>
                                </table>
                            </div>
                        )}
                    </div>
                </div>
            </div>
        </div>
    );
};

export default UniversalTransferHub;
