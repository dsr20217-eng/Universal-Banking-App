import React, { useState, useMemo, useEffect } from 'react';
import {
    ExternalLink,
    Search,
    RefreshCw,
    Plus,
    Trash2,
    ArrowRightLeft,
    Globe,
    Wallet,
    Landmark,
    CreditCard,
    Layers,
    CheckCircle2,
    X
} from 'lucide-react';
import {
    ALPHABET,
    AZ_WALLETS,
    ALL_NETWORKS,
    BANK_RAILS,
    PREPAID_PROVIDERS,
    ELEMENTAL_LINKS,
    ALL_CURRENCIES
} from '../data/financialDirectory';
import type {
    AnyCurrencyCode,
    LinkedExternalAccount,
    LiveNetworkProbe
} from '../types';

interface GlobalDirectoryHubProps {
    linkedAccounts: LinkedExternalAccount[];
    liveProbes: LiveNetworkProbe[];
    loadingProbes: boolean;
    onRefreshProbes: () => void;
    onLinkAccount: (payload: {
        kind: 'wallet' | 'bank' | 'prepaid';
        providerName: string;
        label: string;
        networkOrRail: string;
        identifier: string;
        currency: AnyCurrencyCode;
    }) => Promise<void>;
    onUnlinkAccount: (id: string) => Promise<void>;
    onRouteTransfer: (railName: string, currency?: AnyCurrencyCode) => void;
}

type DirectoryTab = 'ELEMENTAL' | 'WALLETS_AZ' | 'NETWORKS' | 'BANKS_PREPAID';

const GlobalDirectoryHub: React.FC<GlobalDirectoryHubProps> = ({
    linkedAccounts,
    liveProbes,
    loadingProbes,
    onRefreshProbes,
    onLinkAccount,
    onUnlinkAccount,
    onRouteTransfer
}) => {
    const [activeTab, setActiveTab] = useState<DirectoryTab>('ELEMENTAL');
    const [searchQuery, setSearchQuery] = useState('');
    const [selectedLetter, setSelectedLetter] = useState<string>('ALL');
    const [custodyFilter, setCustodyFilter] = useState<string>('ALL');
    const [elementalCategory, setElementalCategory] = useState<string>('ALL');
    const [networkCategory, setNetworkCategory] = useState<string>('ALL');
    const [railSubFilter, setRailSubFilter] = useState<'ALL' | 'BANKS' | 'PREPAID'>('ALL');

    // Link Account Modal State
    const [linkModalOpen, setLinkModalOpen] = useState(false);
    const [linkKind, setLinkKind] = useState<'wallet' | 'bank' | 'prepaid'>('wallet');
    const [linkProvider, setLinkProvider] = useState('');
    const [linkRail, setLinkRail] = useState('');
    const [linkLabel, setLinkLabel] = useState('');
    const [linkIdentifier, setLinkIdentifier] = useState('');
    const [linkCurrency, setLinkCurrency] = useState<AnyCurrencyCode>('USD');
    const [linkingBusy, setLinkingBusy] = useState(false);
    const [linkError, setLinkError] = useState<string | null>(null);

    useEffect(() => {
        if (activeTab === 'NETWORKS' && liveProbes.length === 0) {
            onRefreshProbes();
        }
    }, [activeTab]);

    const openLinkModal = (
        kind: 'wallet' | 'bank' | 'prepaid',
        providerName: string,
        networkOrRail: string,
        defaultCurrency: AnyCurrencyCode
    ) => {
        setLinkKind(kind);
        setLinkProvider(providerName);
        setLinkRail(networkOrRail);
        setLinkLabel(`${providerName} Primary`);
        setLinkIdentifier('');
        setLinkCurrency(defaultCurrency);
        setLinkError(null);
        setLinkModalOpen(true);
    };

    const handleConfirmLink = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!linkLabel.trim() || !linkIdentifier.trim()) {
            setLinkError('Please enter both an account label and address/account identifier.');
            return;
        }
        setLinkingBusy(true);
        setLinkError(null);
        try {
            await onLinkAccount({
                kind: linkKind,
                providerName: linkProvider,
                label: linkLabel.trim(),
                networkOrRail: linkRail,
                identifier: linkIdentifier.trim(),
                currency: linkCurrency
            });
            setLinkModalOpen(false);
        } catch (err) {
            setLinkError(err instanceof Error ? err.message : 'Failed to link account');
        } finally {
            setLinkingBusy(false);
        }
    };

    const probeMap = useMemo(() => {
        const map = new Map<string, LiveNetworkProbe>();
        liveProbes.forEach((p) => map.set(p.id, p));
        return map;
    }, [liveProbes]);

    const filteredElemental = useMemo(() => {
        const q = searchQuery.toLowerCase();
        return ELEMENTAL_LINKS.filter((item) => {
            const matchesCat = elementalCategory === 'ALL' || item.category === elementalCategory;
            const matchesSearch =
                !q ||
                item.name.toLowerCase().includes(q) ||
                item.description.toLowerCase().includes(q) ||
                item.currencies.toLowerCase().includes(q);
            return matchesCat && matchesSearch;
        });
    }, [searchQuery, elementalCategory]);

    const filteredWallets = useMemo(() => {
        const q = searchQuery.toLowerCase();
        return AZ_WALLETS.filter((w) => {
            const matchesLetter = selectedLetter === 'ALL' || w.letter === selectedLetter;
            const matchesCustody = custodyFilter === 'ALL' || w.custody === custodyFilter;
            const matchesSearch =
                !q ||
                w.name.toLowerCase().includes(q) ||
                w.description.toLowerCase().includes(q) ||
                w.networks.some((n) => n.toLowerCase().includes(q));
            return matchesLetter && matchesCustody && matchesSearch;
        });
    }, [searchQuery, selectedLetter, custodyFilter]);

    const filteredNetworks = useMemo(() => {
        const q = searchQuery.toLowerCase();
        return ALL_NETWORKS.filter((n) => {
            const matchesCat = networkCategory === 'ALL' || n.category === networkCategory;
            const matchesSearch =
                !q ||
                n.name.toLowerCase().includes(q) ||
                n.symbol.toLowerCase().includes(q) ||
                n.consensus.toLowerCase().includes(q);
            return matchesCat && matchesSearch;
        });
    }, [searchQuery, networkCategory]);

    const filteredBanks = useMemo(() => {
        const q = searchQuery.toLowerCase();
        if (railSubFilter === 'PREPAID') return [];
        return BANK_RAILS.filter((b) => {
            return (
                !q ||
                b.name.toLowerCase().includes(q) ||
                b.region.toLowerCase().includes(q) ||
                b.currencies.some((c) => c.toLowerCase().includes(q)) ||
                b.routingSchema.toLowerCase().includes(q)
            );
        });
    }, [searchQuery, railSubFilter]);

    const filteredPrepaid = useMemo(() => {
        const q = searchQuery.toLowerCase();
        if (railSubFilter === 'BANKS') return [];
        return PREPAID_PROVIDERS.filter((p) => {
            return (
                !q ||
                p.name.toLowerCase().includes(q) ||
                p.network.toLowerCase().includes(q) ||
                p.currencies.some((c) => String(c).toLowerCase().includes(q))
            );
        });
    }, [searchQuery, railSubFilter]);

    return (
        <div className="flex flex-col h-full bg-[#050508] text-[#e0e0e0] overflow-hidden">
            {/* Directory Header & Sub-Navigation */}
            <div className="border-b border-gold/25 bg-[#08080c] px-5 py-3.5 flex flex-wrap items-center justify-between gap-4 shrink-0">
                <div>
                    <h2 className="font-mythic text-base font-bold text-gold tracking-wider">
                        Global Financial &amp; Elemental Links Directory
                    </h2>
                    <p className="text-xs text-dim mt-0.5">
                        {AZ_WALLETS.length} A-Z Wallets · {ALL_NETWORKS.length} Networks · {BANK_RAILS.length} Bank Rails · {PREPAID_PROVIDERS.length} Prepaid Programs · {ELEMENTAL_LINKS.length} Elemental Providers
                    </p>
                </div>

                <div className="flex items-center gap-1 p-1 bg-black/70 border border-[#2a2a32] rounded-md overflow-x-auto">
                    <button
                        onClick={() => setActiveTab('ELEMENTAL')}
                        className={`px-3 py-1.5 text-xs font-medium rounded transition-colors whitespace-nowrap shrink-0 flex items-center gap-1.5 ${
                            activeTab === 'ELEMENTAL' ? 'bg-gold text-black font-semibold' : 'text-dim hover:text-white'
                        }`}
                    >
                        <Globe className="w-3.5 h-3.5" />
                        <span>Elemental Links</span>
                    </button>
                    <button
                        onClick={() => setActiveTab('WALLETS_AZ')}
                        className={`px-3 py-1.5 text-xs font-medium rounded transition-colors whitespace-nowrap shrink-0 flex items-center gap-1.5 ${
                            activeTab === 'WALLETS_AZ' ? 'bg-gold text-black font-semibold' : 'text-dim hover:text-white'
                        }`}
                    >
                        <Wallet className="w-3.5 h-3.5" />
                        <span>A-Z Wallets</span>
                    </button>
                    <button
                        onClick={() => setActiveTab('NETWORKS')}
                        className={`px-3 py-1.5 text-xs font-medium rounded transition-colors whitespace-nowrap shrink-0 flex items-center gap-1.5 ${
                            activeTab === 'NETWORKS' ? 'bg-gold text-black font-semibold' : 'text-dim hover:text-white'
                        }`}
                    >
                        <Layers className="w-3.5 h-3.5" />
                        <span>All Networks</span>
                    </button>
                    <button
                        onClick={() => setActiveTab('BANKS_PREPAID')}
                        className={`px-3 py-1.5 text-xs font-medium rounded transition-colors whitespace-nowrap shrink-0 flex items-center gap-1.5 ${
                            activeTab === 'BANKS_PREPAID' ? 'bg-gold text-black font-semibold' : 'text-dim hover:text-white'
                        }`}
                    >
                        <Landmark className="w-3.5 h-3.5" />
                        <span>Banks &amp; Prepaid</span>
                    </button>
                </div>
            </div>

            {/* Search & Contextual Filter Bar */}
            <div className="border-b border-[#1e1e26] bg-[#040407] px-5 py-2.5 flex flex-wrap items-center justify-between gap-3 shrink-0">
                <div className="relative flex-1 min-w-[220px] max-w-md">
                    <Search className="w-3.5 h-3.5 text-dim absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
                    <input
                        type="text"
                        value={searchQuery}
                        onChange={(e) => setSearchQuery(e.target.value)}
                        placeholder="Filter providers, currencies, networks, or regions..."
                        className="w-full bg-black/70 border border-[#2a2a32] rounded pl-8 pr-3 py-1.5 text-xs text-white placeholder:text-dim focus:outline-none focus:border-gold"
                    />
                </div>

                {activeTab === 'ELEMENTAL' && (
                    <div className="flex items-center gap-1 overflow-x-auto">
                        {['ALL', 'Crypto Exchange', 'DeFi & Liquidity', 'Fiat On-Ramp', 'Explorer & Data', 'Security & Oracle'].map((cat) => (
                            <button
                                key={cat}
                                onClick={() => setElementalCategory(cat)}
                                className={`px-2.5 py-1 text-xs rounded transition-colors whitespace-nowrap shrink-0 ${
                                    elementalCategory === cat
                                        ? 'bg-resolve/15 text-resolve border border-resolve/40'
                                        : 'text-dim hover:text-white border border-transparent'
                                }`}
                            >
                                {cat === 'ALL' ? 'All Categories' : cat}
                            </button>
                        ))}
                    </div>
                )}

                {activeTab === 'WALLETS_AZ' && (
                    <div className="flex items-center gap-1 overflow-x-auto">
                        {['ALL', 'Hardware', 'Software', 'Institutional', 'Multi-Sig'].map((c) => (
                            <button
                                key={c}
                                onClick={() => setCustodyFilter(c)}
                                className={`px-2.5 py-1 text-xs rounded transition-colors whitespace-nowrap shrink-0 ${
                                    custodyFilter === c
                                        ? 'bg-resolve/15 text-resolve border border-resolve/40'
                                        : 'text-dim hover:text-white border border-transparent'
                                }`}
                            >
                                {c === 'ALL' ? 'All Custody' : c}
                            </button>
                        ))}
                    </div>
                )}

                {activeTab === 'NETWORKS' && (
                    <div className="flex items-center gap-2">
                        <div className="flex items-center gap-1 overflow-x-auto">
                            {['ALL', 'Layer 1', 'Layer 2', 'Bitcoin & UTXO', 'Privacy', 'Enterprise & Mesh'].map((cat) => (
                                <button
                                    key={cat}
                                    onClick={() => setNetworkCategory(cat)}
                                    className={`px-2.5 py-1 text-xs rounded transition-colors whitespace-nowrap shrink-0 ${
                                        networkCategory === cat
                                            ? 'bg-resolve/15 text-resolve border border-resolve/40'
                                            : 'text-dim hover:text-white border border-transparent'
                                    }`}
                                >
                                    {cat === 'ALL' ? 'All Layers' : cat}
                                </button>
                            ))}
                        </div>
                        <button
                            onClick={onRefreshProbes}
                            disabled={loadingProbes}
                            className="px-3 py-1.5 text-xs bg-gold/15 border border-gold/50 text-gold hover:bg-gold hover:text-black rounded transition-colors whitespace-nowrap shrink-0 flex items-center gap-1.5"
                        >
                            <RefreshCw className={`w-3.5 h-3.5 ${loadingProbes ? 'animate-spin' : ''}`} />
                            <span>{loadingProbes ? 'Probing Live RPCs...' : 'Probe Live RPCs'}</span>
                        </button>
                    </div>
                )}

                {activeTab === 'BANKS_PREPAID' && (
                    <div className="flex items-center gap-2">
                        <div className="flex items-center gap-1">
                            {(['ALL', 'BANKS', 'PREPAID'] as const).map((sub) => (
                                <button
                                    key={sub}
                                    onClick={() => setRailSubFilter(sub)}
                                    className={`px-2.5 py-1 text-xs rounded transition-colors whitespace-nowrap shrink-0 ${
                                        railSubFilter === sub
                                            ? 'bg-resolve/15 text-resolve border border-resolve/40'
                                            : 'text-dim hover:text-white border border-transparent'
                                    }`}
                                >
                                    {sub === 'ALL' ? 'All Fiat & Card Rails' : sub === 'BANKS' ? 'Banks & Clearing' : 'Prepaid Cards'}
                                </button>
                            ))}
                        </div>
                        <button
                            onClick={() => openLinkModal('bank', 'Custom Bank Account', 'ACH / SWIFT / SEPA', 'USD')}
                            className="px-3 py-1.5 text-xs bg-gold text-black font-semibold rounded hover:bg-gold/90 transition-colors whitespace-nowrap shrink-0 flex items-center gap-1.5"
                        >
                            <Plus className="w-3.5 h-3.5" />
                            <span>Link Custom Account</span>
                        </button>
                    </div>
                )}
            </div>

            {/* A-Z Index Bar (only shown on Wallets A-Z tab) */}
            {activeTab === 'WALLETS_AZ' && (
                <div className="border-b border-[#1c1c22] bg-[#060609] px-5 py-2 flex items-center gap-1 overflow-x-auto shrink-0">
                    <button
                        onClick={() => setSelectedLetter('ALL')}
                        className={`px-2 py-0.5 text-xs font-mono rounded transition-colors shrink-0 ${
                            selectedLetter === 'ALL' ? 'bg-gold text-black font-bold' : 'text-dim hover:text-white'
                        }`}
                    >
                        ALL
                    </button>
                    {ALPHABET.map((letter) => (
                        <button
                            key={letter}
                            onClick={() => setSelectedLetter(letter)}
                            className={`w-6 h-6 text-xs font-mono rounded flex items-center justify-center transition-colors shrink-0 ${
                                selectedLetter === letter
                                    ? 'bg-gold text-black font-bold'
                                    : 'text-dim hover:text-white hover:bg-white/5'
                            }`}
                        >
                            {letter}
                        </button>
                    ))}
                </div>
            )}

            {/* Main Scrollable Content Area */}
            <div className="flex-1 overflow-y-auto p-5 space-y-6">
                {/* 1. ELEMENTAL LINKS & PROVIDERS */}
                {activeTab === 'ELEMENTAL' && (
                    <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
                        {filteredElemental.map((entry) => (
                            <div
                                key={entry.id}
                                className="border border-[#24242c] bg-[#09090d] p-4 flex flex-col justify-between gap-3 hover:border-gold/40 transition-colors"
                            >
                                <div>
                                    <div className="flex items-start justify-between gap-2">
                                        <h3 className="font-semibold text-white text-sm">{entry.name}</h3>
                                        <a
                                            href={entry.url}
                                            target="_blank"
                                            rel="noopener noreferrer"
                                            className="text-resolve hover:text-white transition-colors shrink-0"
                                            title={`Open ${entry.name}`}
                                        >
                                            <ExternalLink className="w-4 h-4" />
                                        </a>
                                    </div>
                                    <div className="text-xs text-dim mt-1">
                                        {entry.category} · {entry.currencies}
                                    </div>
                                    <p className="text-xs text-[#a3a8b8] leading-relaxed mt-2.5">
                                        {entry.description}
                                    </p>
                                </div>

                                <div className="pt-3 border-t border-[#1b1b22] flex items-center justify-between gap-2">
                                    <a
                                        href={entry.url}
                                        target="_blank"
                                        rel="noopener noreferrer"
                                        className="text-xs text-gold hover:underline font-medium flex items-center gap-1 whitespace-nowrap"
                                    >
                                        <span>Open Official Portal</span>
                                        <ExternalLink className="w-3 h-3" />
                                    </a>
                                    <button
                                        onClick={() => onRouteTransfer(entry.name)}
                                        className="px-3 py-1.5 text-xs border border-[#30303a] hover:border-resolve text-[#d0d5e0] hover:text-resolve rounded transition-colors whitespace-nowrap shrink-0 flex items-center gap-1"
                                    >
                                        <ArrowRightLeft className="w-3 h-3" />
                                        <span>Route Transfer</span>
                                    </button>
                                </div>
                            </div>
                        ))}
                    </div>
                )}

                {/* 2. A-Z WALLETS */}
                {activeTab === 'WALLETS_AZ' && (
                    <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
                        {filteredWallets.map((wallet) => (
                            <div
                                key={wallet.id}
                                className="border border-[#24242c] bg-[#09090d] p-4 flex flex-col justify-between gap-3 hover:border-gold/40 transition-colors"
                            >
                                <div>
                                    <div className="flex items-start justify-between gap-2">
                                        <h3 className="font-semibold text-white text-sm">{wallet.name}</h3>
                                        <span className="font-mono text-xs text-gold font-semibold shrink-0">
                                            [{wallet.letter}]
                                        </span>
                                    </div>
                                    <div className="text-xs text-dim mt-1">
                                        {wallet.custody} · {wallet.networks.join(' / ')}
                                    </div>
                                    <p className="text-xs text-[#a3a8b8] leading-relaxed mt-2.5">
                                        {wallet.description}
                                    </p>
                                </div>

                                <div className="pt-3 border-t border-[#1b1b22] flex items-center justify-between gap-2">
                                    <a
                                        href={wallet.url}
                                        target="_blank"
                                        rel="noopener noreferrer"
                                        className="text-xs text-dim hover:text-white flex items-center gap-1 whitespace-nowrap"
                                    >
                                        <span>Website</span>
                                        <ExternalLink className="w-3 h-3" />
                                    </a>
                                    <div className="flex items-center gap-2">
                                        <button
                                            onClick={() => openLinkModal('wallet', wallet.name, wallet.networks[0] || 'Multi-Chain', 'BTC')}
                                            className="px-3 py-1.5 text-xs bg-gold/10 border border-gold/40 text-gold hover:bg-gold hover:text-black rounded transition-colors whitespace-nowrap shrink-0"
                                        >
                                            Link Wallet
                                        </button>
                                        <button
                                            onClick={() => onRouteTransfer(wallet.name)}
                                            className="px-2.5 py-1.5 text-xs border border-[#30303a] text-[#d0d5e0] hover:border-resolve hover:text-resolve rounded transition-colors whitespace-nowrap shrink-0"
                                        >
                                            Transfer
                                        </button>
                                    </div>
                                </div>
                            </div>
                        ))}
                    </div>
                )}

                {/* 3. ALL BLOCKCHAIN NETWORKS + LIVE RPC PROBES */}
                {activeTab === 'NETWORKS' && (
                    <div className="border border-[#24242c] bg-[#08080c] overflow-x-auto">
                        <table className="w-full text-left border-collapse text-xs">
                            <thead>
                                <tr className="border-b border-[#24242c] bg-[#0d0d13] text-dim font-medium">
                                    <th className="py-3 px-4">Network</th>
                                    <th className="py-3 px-4">Layer / Consensus</th>
                                    <th className="py-3 px-4">Chain ID</th>
                                    <th className="py-3 px-4 text-right">Live Block / Slot</th>
                                    <th className="py-3 px-4 text-right">Live Ping</th>
                                    <th className="py-3 px-4">Links &amp; Action</th>
                                </tr>
                            </thead>
                            <tbody className="divide-y divide-[#181820]">
                                {filteredNetworks.map((net) => {
                                    const probe = probeMap.get(net.id);
                                    return (
                                        <tr key={net.id} className="hover:bg-white/[0.02] transition-colors">
                                            <td className="py-3 px-4">
                                                <div className="font-semibold text-white">{net.name}</div>
                                                <div className="text-dim">{net.symbol} · {net.category}</div>
                                            </td>
                                            <td className="py-3 px-4 text-[#b4b9c7]">{net.consensus}</td>
                                            <td className="py-3 px-4 font-mono tabular-nums text-dim">{net.chainId}</td>
                                            <td className="py-3 px-4 text-right font-mono tabular-nums">
                                                {probe ? (
                                                    <span className={probe.status === 'online' ? 'text-resolve' : 'text-amber-400'}>
                                                        {typeof probe.blockHeight === 'number'
                                                            ? probe.blockHeight.toLocaleString()
                                                            : probe.blockHeight}
                                                    </span>
                                                ) : (
                                                    <span className="text-dim">Configured</span>
                                                )}
                                            </td>
                                            <td className="py-3 px-4 text-right font-mono tabular-nums">
                                                {probe ? (
                                                    <span className={probe.status === 'online' ? 'text-emerald-400' : 'text-amber-400'}>
                                                        {probe.latencyMs} ms ({probe.status})
                                                    </span>
                                                ) : (
                                                    <span className="text-dim">—</span>
                                                )}
                                            </td>
                                            <td className="py-3 px-4">
                                                <div className="flex items-center gap-3 whitespace-nowrap">
                                                    {net.explorerUrl.startsWith('http') && (
                                                        <a
                                                            href={net.explorerUrl}
                                                            target="_blank"
                                                            rel="noopener noreferrer"
                                                            className="text-dim hover:text-white inline-flex items-center gap-1"
                                                        >
                                                            <span>Explorer</span>
                                                            <ExternalLink className="w-3 h-3" />
                                                        </a>
                                                    )}
                                                    {net.bridgeUrl.startsWith('http') && (
                                                        <a
                                                            href={net.bridgeUrl}
                                                            target="_blank"
                                                            rel="noopener noreferrer"
                                                            className="text-dim hover:text-gold inline-flex items-center gap-1"
                                                        >
                                                            <span>Bridge</span>
                                                            <ExternalLink className="w-3 h-3" />
                                                        </a>
                                                    )}
                                                    <button
                                                        onClick={() => onRouteTransfer(`${net.name} (${net.symbol})`)}
                                                        className="px-2.5 py-1 border border-gold/40 text-gold hover:bg-gold hover:text-black rounded transition-colors"
                                                    >
                                                        Transfer
                                                    </button>
                                                </div>
                                            </td>
                                        </tr>
                                    );
                                })}
                            </tbody>
                        </table>
                    </div>
                )}

                {/* 4. BANK ACCOUNTS, PREPAID CARDS & LINKED ACCOUNTS REGISTRY */}
                {activeTab === 'BANKS_PREPAID' && (
                    <div className="space-y-6">
                        {/* Linked External Accounts Section */}
                        <div>
                            <div className="flex items-center justify-between mb-3">
                                <h3 className="font-mythic text-sm font-bold text-gold tracking-wider">
                                    Connected External Wallets, Banks &amp; Prepaid Cards ({linkedAccounts.length})
                                </h3>
                            </div>
                            <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-4 gap-3">
                                {linkedAccounts.map((acc) => (
                                    <div
                                        key={acc.id}
                                        className="border border-[#2a2a34] bg-[#0a0a0f] p-3.5 flex flex-col justify-between gap-2.5"
                                    >
                                        <div>
                                            <div className="flex items-start justify-between gap-2">
                                                <span className="font-semibold text-white text-xs truncate">{acc.label}</span>
                                                <CheckCircle2 className="w-3.5 h-3.5 text-emerald-400 shrink-0" />
                                            </div>
                                            <div className="text-xs text-dim mt-1 truncate">
                                                {acc.providerName} · {acc.currency}
                                            </div>
                                            <div className="font-mono tabular-nums text-xs text-resolve mt-1.5">
                                                {acc.identifierMasked}
                                            </div>
                                            <div className="text-[0.7rem] text-dim mt-0.5">{acc.networkOrRail}</div>
                                        </div>
                                        <div className="pt-2 border-t border-[#1b1b22] flex items-center justify-between gap-2">
                                            <button
                                                onClick={() => onRouteTransfer(`${acc.label} (${acc.providerName})`, acc.currency)}
                                                className="text-xs text-gold hover:underline font-medium"
                                            >
                                                Transfer Funds
                                            </button>
                                            <button
                                                onClick={() => onUnlinkAccount(acc.id)}
                                                className="text-xs text-dim hover:text-rage transition-colors"
                                                title="Unlink account"
                                            >
                                                <Trash2 className="w-3.5 h-3.5" />
                                            </button>
                                        </div>
                                    </div>
                                ))}
                            </div>
                        </div>

                        {/* Global Banks & Clearing Rails */}
                        {filteredBanks.length > 0 && (
                            <div>
                                <h3 className="font-mythic text-sm font-bold text-white tracking-wider mb-3">
                                    Global Bank Accounts &amp; Interbank Clearing Rails ({filteredBanks.length})
                                </h3>
                                <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
                                    {filteredBanks.map((bank) => (
                                        <div
                                            key={bank.id}
                                            className="border border-[#24242c] bg-[#09090d] p-4 flex flex-col justify-between gap-3 hover:border-gold/40 transition-colors"
                                        >
                                            <div>
                                                <div className="flex items-start justify-between gap-2">
                                                    <h4 className="font-semibold text-white text-sm">{bank.name}</h4>
                                                    <a
                                                        href={bank.url}
                                                        target="_blank"
                                                        rel="noopener noreferrer"
                                                        className="text-dim hover:text-white shrink-0"
                                                    >
                                                        <ExternalLink className="w-3.5 h-3.5" />
                                                    </a>
                                                </div>
                                                <div className="text-xs text-dim mt-1">
                                                    {bank.type} · {bank.region} · {bank.currencies.join(', ')}
                                                </div>
                                                <div className="text-xs text-resolve font-mono mt-1.5">
                                                    {bank.settlementSpeed} · {bank.routingSchema}
                                                </div>
                                                <p className="text-xs text-[#a3a8b8] leading-relaxed mt-2">
                                                    {bank.description}
                                                </p>
                                            </div>
                                            <div className="pt-3 border-t border-[#1b1b22] flex items-center justify-between gap-2">
                                                <button
                                                    onClick={() => openLinkModal('bank', bank.name, bank.routingSchema, bank.currencies[0] || 'USD')}
                                                    className="px-3 py-1.5 text-xs bg-gold/10 border border-gold/40 text-gold hover:bg-gold hover:text-black rounded transition-colors whitespace-nowrap"
                                                >
                                                    Link Bank Account
                                                </button>
                                                <button
                                                    onClick={() => onRouteTransfer(bank.name, bank.currencies[0])}
                                                    className="px-3 py-1.5 text-xs border border-[#30303a] text-[#d0d5e0] hover:border-resolve hover:text-resolve rounded transition-colors whitespace-nowrap"
                                                >
                                                    Transfer
                                                </button>
                                            </div>
                                        </div>
                                    ))}
                                </div>
                            </div>
                        )}

                        {/* Prepaid Accounts & Card Networks */}
                        {filteredPrepaid.length > 0 && (
                            <div>
                                <h3 className="font-mythic text-sm font-bold text-white tracking-wider mb-3">
                                    Prepaid Accounts &amp; Card Settlement Networks ({filteredPrepaid.length})
                                </h3>
                                <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
                                    {filteredPrepaid.map((card) => (
                                        <div
                                            key={card.id}
                                            className="border border-[#24242c] bg-[#09090d] p-4 flex flex-col justify-between gap-3 hover:border-gold/40 transition-colors"
                                        >
                                            <div>
                                                <div className="flex items-start justify-between gap-2">
                                                    <h4 className="font-semibold text-white text-sm flex items-center gap-2">
                                                        <CreditCard className="w-4 h-4 text-gold shrink-0" />
                                                        <span>{card.name}</span>
                                                    </h4>
                                                    <a
                                                        href={card.url}
                                                        target="_blank"
                                                        rel="noopener noreferrer"
                                                        className="text-dim hover:text-white shrink-0"
                                                    >
                                                        <ExternalLink className="w-3.5 h-3.5" />
                                                    </a>
                                                </div>
                                                <div className="text-xs text-dim mt-1">
                                                    {card.network} · {card.currencies.join(', ')}
                                                </div>
                                                <div className="text-xs text-resolve font-mono mt-1.5">
                                                    {card.settlementSpeed}
                                                </div>
                                                <p className="text-xs text-[#a3a8b8] leading-relaxed mt-2">
                                                    {card.description}
                                                </p>
                                            </div>
                                            <div className="pt-3 border-t border-[#1b1b22] flex items-center justify-between gap-2">
                                                <button
                                                    onClick={() => openLinkModal('prepaid', card.name, card.network, (card.currencies[0] as AnyCurrencyCode) || 'USD')}
                                                    className="px-3 py-1.5 text-xs bg-gold/10 border border-gold/40 text-gold hover:bg-gold hover:text-black rounded transition-colors whitespace-nowrap"
                                                >
                                                    Link Prepaid Card
                                                </button>
                                                <button
                                                    onClick={() => onRouteTransfer(card.name, card.currencies[0] as AnyCurrencyCode)}
                                                    className="px-3 py-1.5 text-xs border border-[#30303a] text-[#d0d5e0] hover:border-resolve hover:text-resolve rounded transition-colors whitespace-nowrap"
                                                >
                                                    Load / Payout
                                                </button>
                                            </div>
                                        </div>
                                    ))}
                                </div>
                            </div>
                        )}
                    </div>
                )}
            </div>

            {/* Link External Account Modal */}
            {linkModalOpen && (
                <div className="fixed inset-0 z-50 bg-black/85 backdrop-blur-sm flex items-center justify-center p-4">
                    <div className="bg-[#09090e] border border-gold/40 max-w-md w-full p-6 space-y-4">
                        <div className="flex items-center justify-between border-b border-[#24242c] pb-3">
                            <h3 className="font-mythic text-sm font-bold text-gold tracking-wider">
                                Link External {linkKind === 'wallet' ? 'Crypto Wallet' : linkKind === 'bank' ? 'Bank Account' : 'Prepaid Card'}
                            </h3>
                            <button
                                onClick={() => setLinkModalOpen(false)}
                                className="text-dim hover:text-white"
                                aria-label="Close modal"
                            >
                                <X className="w-4 h-4" />
                            </button>
                        </div>

                        <form onSubmit={handleConfirmLink} className="space-y-3 text-xs">
                            <div>
                                <label className="block text-dim mb-1">Account Type</label>
                                <div className="grid grid-cols-3 gap-2">
                                    {(['wallet', 'bank', 'prepaid'] as const).map((k) => (
                                        <button
                                            type="button"
                                            key={k}
                                            onClick={() => setLinkKind(k)}
                                            className={`py-2 border rounded capitalize ${
                                                linkKind === k ? 'border-gold bg-gold/15 text-gold font-semibold' : 'border-[#2a2a32] text-dim'
                                            }`}
                                        >
                                            {k}
                                        </button>
                                    ))}
                                </div>
                            </div>

                            <div>
                                <label className="block text-dim mb-1">Provider / Institution</label>
                                <input
                                    type="text"
                                    value={linkProvider}
                                    onChange={(e) => setLinkProvider(e.target.value)}
                                    className="w-full bg-black border border-[#2a2a32] rounded px-3 py-2 text-white focus:border-gold focus:outline-none"
                                    required
                                />
                            </div>

                            <div>
                                <label className="block text-dim mb-1">Account Label</label>
                                <input
                                    type="text"
                                    value={linkLabel}
                                    onChange={(e) => setLinkLabel(e.target.value)}
                                    placeholder="e.g. Primary Checking or Cold Ledger"
                                    className="w-full bg-black border border-[#2a2a32] rounded px-3 py-2 text-white focus:border-gold focus:outline-none"
                                    required
                                />
                            </div>

                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block text-dim mb-1">Network / Clearing Rail</label>
                                    <input
                                        type="text"
                                        value={linkRail}
                                        onChange={(e) => setLinkRail(e.target.value)}
                                        className="w-full bg-black border border-[#2a2a32] rounded px-3 py-2 text-white focus:border-gold focus:outline-none"
                                    />
                                </div>
                                <div>
                                    <label className="block text-dim mb-1">Primary Currency</label>
                                    <select
                                        value={linkCurrency}
                                        onChange={(e) => setLinkCurrency(e.target.value as AnyCurrencyCode)}
                                        className="w-full bg-black border border-[#2a2a32] rounded px-3 py-2 text-white focus:border-gold focus:outline-none"
                                    >
                                        {ALL_CURRENCIES.map((c) => (
                                            <option key={c} value={c}>{c}</option>
                                        ))}
                                    </select>
                                </div>
                            </div>

                            <div>
                                <label className="block text-dim mb-1">
                                    {linkKind === 'wallet'
                                        ? 'Wallet Address (Masked on save)'
                                        : linkKind === 'bank'
                                        ? 'Routing / IBAN / Account Reference (Masked on save)'
                                        : 'Card Last-4 or Account Token (Masked on save)'}
                                </label>
                                <input
                                    type="text"
                                    value={linkIdentifier}
                                    onChange={(e) => setLinkIdentifier(e.target.value)}
                                    placeholder={linkKind === 'wallet' ? '0x... or bc1q...' : linkKind === 'bank' ? 'IBAN / ABA+Acct' : 'Card ending in 4341'}
                                    className="w-full bg-black border border-[#2a2a32] rounded px-3 py-2 text-white font-mono focus:border-gold focus:outline-none"
                                    required
                                />
                            </div>

                            {linkError && <div className="text-rage text-xs">{linkError}</div>}

                            <div className="pt-2 flex justify-end gap-2">
                                <button
                                    type="button"
                                    onClick={() => setLinkModalOpen(false)}
                                    className="px-4 py-2 border border-[#333] text-dim hover:text-white rounded"
                                >
                                    Cancel
                                </button>
                                <button
                                    type="submit"
                                    disabled={linkingBusy}
                                    className="px-4 py-2 bg-gold text-black font-semibold rounded hover:bg-gold/90 disabled:opacity-50"
                                >
                                    {linkingBusy ? 'Linking...' : 'Save & Connect'}
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );
};

export default GlobalDirectoryHub;
