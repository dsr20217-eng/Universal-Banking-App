import React, { useState, useEffect, useRef } from 'react';
import {
    Cpu,
    Sparkles,
    Pickaxe,
    Globe,
    ShieldCheck,
    Lock,
    Unlock,
    Sliders,
    ArrowUpRight,
    Layers,
    Calculator,
    X,
    Check,
    Plus
} from 'lucide-react';
import { CustomToken, DnsNsRecord } from '../types';

interface TokenGeneratorHubProps {
    customTokens: CustomToken[];
    dnsRecords: DnsNsRecord[];
    chamberThreads: number;
    onCreateToken: (payload: {
        name: string;
        symbol: string;
        supply: number;
        decimals: number;
        unitValueUsd: number;
        superPowers: string[];
    }) => Promise<CustomToken | null>;
    onMutateToken: (payload: {
        tokenId: string;
        superPowers?: string[];
        gasReductionDelta?: number;
        tpsBoost?: number;
        hardnessBoost?: number;
        stabilityBoost?: number;
        upgradeMutation?: boolean;
    }) => Promise<CustomToken | null>;
    onMineChamber: (payload: {
        tokenId: string;
        hashesComputed: number;
        validNonceHash: string;
        rewardTokens: number;
        valueGainUsd: number;
    }) => Promise<CustomToken | null>;
    onAddDnsRecord: (payload: {
        zone: string;
        nameserver: string;
        ttl: number;
        dnssec: boolean;
        expirationDisabled: boolean;
    }) => Promise<DnsNsRecord | null>;
    onToggleDnsExpiration: (recordId: string, expirationDisabled: boolean) => Promise<void>;
    onInjectDnsIntoToken: (recordId: string, tokenId: string, injectionBoostPct: number) => Promise<void>;
}

const SUPER_POWER_CATALOG = [
    'Zero-Gas Super Lower',
    'Sub-ms Finality',
    'Anti-MEV Shield',
    'Flash-Liquidity Bridge',
    'Quantum Lattice Sig',
    'Auto-Compounding Yield',
    'Cross-Rail Zero Slippage',
    'Perpetual Stability Anchor'
];

const TokenGeneratorHub: React.FC<TokenGeneratorHubProps> = ({
    customTokens,
    dnsRecords,
    chamberThreads,
    onCreateToken,
    onMutateToken,
    onMineChamber,
    onAddDnsRecord,
    onToggleDnsExpiration,
    onInjectDnsIntoToken
}) => {
    const [activeSection, setActiveSection] = useState<'FORGE' | 'CHAMBER' | 'DNS_CAPSULE'>('FORGE');
    const [selectedTokenId, setSelectedTokenId] = useState<string>(customTokens[0]?.id || '');
    const [inspectorOpen, setInspectorOpen] = useState(false);

    // Token Generator State
    const [genName, setGenName] = useState('');
    const [genSymbol, setGenSymbol] = useState('');
    const [genSupply, setGenSupply] = useState('1000000');
    const [genDecimals, setGenDecimals] = useState('18');
    const [genValue, setGenValue] = useState('2.50');
    const [genPowers, setGenPowers] = useState<string[]>(['Zero-Gas Super Lower', 'Sub-ms Finality']);
    const [creating, setCreating] = useState(false);

    // Mutation & Super-Lower Configuration State
    const [gasLowerDelta, setGasLowerDelta] = useState(1.5);
    const [tpsBoost, setTpsBoost] = useState(15000);
    const [hardnessBoost, setHardnessBoost] = useState(2.0);
    const [stabilityBoost, setStabilityBoost] = useState(2.5);
    const [mutating, setMutating] = useState(false);

    // Chamber Real WebCrypto SHA-256 Miner State
    const [isMining, setIsMining] = useState(false);
    const [chamberHashesSession, setChamberHashesSession] = useState(0);
    const [chamberHashRate, setChamberHashRate] = useState(0);
    const [lastDigest, setLastDigest] = useState<string>('Waiting for SHA-256 chamber ignition...');
    const [lastProofNonce, setLastProofNonce] = useState<number>(0);
    const [difficultyOverride, setDifficultyOverride] = useState<number>(2);
    const [chamberBlocksFound, setChamberBlocksFound] = useState(0);
    const miningAbortRef = useRef(false);

    // DNS NS Capsule State
    const [dnsZone, setDnsZone] = useState('');
    const [dnsNameserver, setDnsNameserver] = useState('');
    const [dnsTtl, setDnsTtl] = useState('86400');
    const [dnsSec, setDnsSec] = useState(true);
    const [dnsDisableExpiry, setDnsDisableExpiry] = useState(true);
    const [addingDns, setAddingDns] = useState(false);
    const [injectRecordId, setInjectRecordId] = useState<string>(dnsRecords[0]?.id || '');
    const [injectTargetTokenId, setInjectTargetTokenId] = useState<string>(customTokens[0]?.id || '');
    const [injectBoostPct, setInjectBoostPct] = useState('12');
    const [injecting, setInjecting] = useState(false);
    const [statusMessage, setStatusMessage] = useState<{ text: string; ok: boolean } | null>(null);

    useEffect(() => {
        if (!selectedTokenId && customTokens.length > 0) {
            setSelectedTokenId(customTokens[0].id);
        }
        if (!injectTargetTokenId && customTokens.length > 0) {
            setInjectTargetTokenId(customTokens[0].id);
        }
    }, [customTokens, selectedTokenId, injectTargetTokenId]);

    useEffect(() => {
        if (!injectRecordId && dnsRecords.length > 0) {
            setInjectRecordId(dnsRecords[0].id);
        }
    }, [dnsRecords, injectRecordId]);

    useEffect(() => {
        return () => {
            miningAbortRef.current = true;
        };
    }, []);

    const activeToken = customTokens.find((t) => t.id === selectedTokenId) || customTokens[0] || null;

    // Real Chamber Math Calculations
    const computeChamberFormulas = (tok: CustomToken | null, difficulty: number) => {
        if (!tok) {
            return {
                stabilityMultiplier: 1,
                rewardPerProof: 0,
                valueGainPerProof: 0,
                difficultyTarget: '00'
            };
        }
        const stabilityMultiplier = Number(
            (1 + tok.attributes.stabilityIndex / 100 + tok.injectedNsRecordIds.length * 0.145).toFixed(4)
        );
        const rewardPerProof = Number(
            (((8 / Math.pow(2, Math.max(0, difficulty - 1))) * tok.mutationLevel * stabilityMultiplier) / 2).toFixed(4)
        );
        const hardnessFactor = tok.attributes.cryptoHardness / 100;
        const supplyDampener = Math.max(1, Math.log10(Math.max(10, tok.supply)));
        const valueGainPerProof = Number(
            Math.max(0.0025, ((rewardPerProof * hardnessFactor * stabilityMultiplier) / supplyDampener) * 0.08).toFixed(4)
        );
        return {
            stabilityMultiplier,
            rewardPerProof,
            valueGainPerProof,
            difficultyTarget: '0'.repeat(difficulty)
        };
    };

    const formulas = computeChamberFormulas(activeToken, difficultyOverride);

    const toggleGenPower = (power: string) => {
        setGenPowers((prev) => (prev.includes(power) ? prev.filter((p) => p !== power) : [...prev, power]));
    };

    const handleCreateSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setCreating(true);
        setStatusMessage(null);
        try {
            const created = await onCreateToken({
                name: genName.trim(),
                symbol: genSymbol.trim().toUpperCase(),
                supply: Number(genSupply),
                decimals: Number(genDecimals),
                unitValueUsd: Number(genValue),
                superPowers: genPowers
            });
            if (created) {
                setSelectedTokenId(created.id);
                setInjectTargetTokenId(created.id);
                setGenName('');
                setGenSymbol('');
                setStatusMessage({ text: `Token ${created.symbol} deployed at ${created.contractAddress.slice(0, 14)}...`, ok: true });
            }
        } catch (err) {
            setStatusMessage({ text: err instanceof Error ? err.message : 'Creation failed', ok: false });
        } finally {
            setCreating(false);
        }
    };

    const handleMutate = async (upgradeTier: boolean, togglePower?: string) => {
        if (!activeToken) return;
        setMutating(true);
        setStatusMessage(null);
        try {
            let nextPowers = activeToken.superPowers;
            if (togglePower) {
                nextPowers = nextPowers.includes(togglePower)
                    ? nextPowers.filter((p) => p !== togglePower)
                    : [...nextPowers, togglePower];
            }
            const updated = await onMutateToken({
                tokenId: activeToken.id,
                superPowers: nextPowers,
                gasReductionDelta: togglePower ? 0.5 : gasLowerDelta,
                tpsBoost: togglePower ? 4000 : tpsBoost,
                hardnessBoost: togglePower ? 0.6 : hardnessBoost,
                stabilityBoost: togglePower ? 0.8 : stabilityBoost,
                upgradeMutation: upgradeTier
            });
            if (updated) {
                setStatusMessage({
                    text: upgradeTier
                        ? `${updated.symbol} evolved to ${updated.mutationClass} (Tier ${updated.mutationLevel}) — Value $${updated.unitValueUsd}`
                        : `${updated.symbol} attributes & super-lowers reconfigured`,
                    ok: true
                });
            }
        } catch (err) {
            setStatusMessage({ text: err instanceof Error ? err.message : 'Mutation failed', ok: false });
        } finally {
            setMutating(false);
        }
    };

    // Real WebCrypto SHA-256 Proof-of-Work Miner inside the selected Token's internal chamber
    const startChamberMining = async () => {
        if (!activeToken || isMining) return;
        setIsMining(true);
        miningAbortRef.current = false;
        const targetToken = activeToken;
        const targetDiff = difficultyOverride;
        const prefix = '0'.repeat(targetDiff);
        const encoder = new TextEncoder();
        let nonce = Math.floor(Date.now() % 100000);
        let batchHashes = 0;
        let windowStart = performance.now();
        const batchSize = Math.max(8, Math.min(64, chamberThreads * 8));

        while (!miningAbortRef.current) {
            const digests = await Promise.all(
                Array.from({ length: batchSize }, async (_, idx) => {
                    const currentNonce = nonce + idx;
                    const payload = `${targetToken.id}:${targetToken.contractAddress}:${currentNonce}:${targetToken.chamberHashesComputed}`;
                    const buf = await window.crypto.subtle.digest('SHA-256', encoder.encode(payload));
                    const hex = Array.from(new Uint8Array(buf))
                        .map((b) => b.toString(16).padStart(2, '0'))
                        .join('');
                    return { currentNonce, hex };
                })
            );

            nonce += batchSize;
            batchHashes += batchSize;
            setChamberHashesSession((prev) => prev + batchSize);

            const elapsedSec = Math.max(0.05, (performance.now() - windowStart) / 1000);
            setChamberHashRate(Math.round(batchHashes / elapsedSec));

            const latest = digests[digests.length - 1];
            if (latest) {
                setLastDigest(latest.hex);
                setLastProofNonce(latest.currentNonce);
            }

            const validMatch = digests.find((d) => d.hex.startsWith(prefix));
            if (validMatch) {
                const liveCalc = computeChamberFormulas(targetToken, targetDiff);
                setChamberBlocksFound((prev) => prev + 1);
                await onMineChamber({
                    tokenId: targetToken.id,
                    hashesComputed: batchHashes,
                    validNonceHash: validMatch.hex,
                    rewardTokens: liveCalc.rewardPerProof,
                    valueGainUsd: liveCalc.valueGainPerProof
                });
                setStatusMessage({
                    text: `Chamber Proof Found (Nonce #${validMatch.currentNonce}): +${liveCalc.rewardPerProof} ${targetToken.symbol} | +$${liveCalc.valueGainPerProof} USD unit value`,
                    ok: true
                });
                batchHashes = 0;
                windowStart = performance.now();
            }

            await new Promise((r) => setTimeout(r, 35));
        }

        setIsMining(false);
    };

    const stopChamberMining = () => {
        miningAbortRef.current = true;
        setIsMining(false);
    };

    const handleAddDnsSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        setAddingDns(true);
        setStatusMessage(null);
        try {
            const rec = await onAddDnsRecord({
                zone: dnsZone.trim(),
                nameserver: dnsNameserver.trim(),
                ttl: Number(dnsTtl) || 86400,
                dnssec: dnsSec,
                expirationDisabled: dnsDisableExpiry
            });
            if (rec) {
                setInjectRecordId(rec.id);
                setDnsZone('');
                setDnsNameserver('');
                setStatusMessage({
                    text: `NS Capsule ${rec.nameserver} added (${rec.verified ? 'DoH Verified' : 'Recorded'}) — Expiry ${rec.expirationDisabled ? 'DISABLED' : 'Active'}`,
                    ok: true
                });
            }
        } catch (err) {
            setStatusMessage({ text: err instanceof Error ? err.message : 'DNS creation failed', ok: false });
        } finally {
            setAddingDns(false);
        }
    };

    const handleInjectSubmit = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!injectRecordId || !injectTargetTokenId) return;
        setInjecting(true);
        setStatusMessage(null);
        try {
            await onInjectDnsIntoToken(injectRecordId, injectTargetTokenId, Number(injectBoostPct) || 10);
            setStatusMessage({
                text: `Injected NS record into token — stability, hardness, and unit value increased`,
                ok: true
            });
        } catch (err) {
            setStatusMessage({ text: err instanceof Error ? err.message : 'Injection failed', ok: false });
        } finally {
            setInjecting(false);
        }
    };

    return (
        <div className="h-full overflow-y-auto bg-[#020204] text-white p-5 space-y-5 scrollbar-thin scrollbar-thumb-[#333]">
            {/* Header & Section Switcher */}
            <div className="flex flex-wrap items-center justify-between gap-4 border-b border-gold/25 pb-4">
                <div>
                    <h2 className="font-mythic text-xl text-gold tracking-wider">
                        TOKEN FORGE, INTERNAL CHAMBERS &amp; DNS NS CAPSULE
                    </h2>
                    <p className="text-xs text-dim mt-0.5">
                        Create mutable tokens with super-lowers, mine inside token chambers with real SHA-256 math, and inject perpetual NS records.
                    </p>
                </div>

                {/* Drop Box Selector + Pop Box Inspector */}
                <div className="flex flex-wrap items-center gap-2">
                    <select
                        value={activeToken?.id || ''}
                        onChange={(e) => setSelectedTokenId(e.target.value)}
                        className="bg-[#0a0a0f] border border-gold/30 rounded px-3 py-1.5 text-xs font-mono text-white focus:outline-none focus:border-gold"
                        aria-label="Select Custom Token"
                    >
                        {customTokens.map((t) => (
                            <option key={t.id} value={t.id}>
                                {t.symbol} — {t.mutationClass} (Tier {t.mutationLevel}) · ${t.unitValueUsd.toFixed(4)}
                            </option>
                        ))}
                    </select>
                    <button
                        onClick={() => setInspectorOpen(true)}
                        className="px-3 py-1.5 text-xs font-medium bg-[#11131c] border border-white/15 rounded hover:border-gold/50 text-gold flex items-center gap-1.5 transition-colors"
                    >
                        <Layers className="w-3.5 h-3.5" />
                        Pop-Box Inspector
                    </button>
                </div>
            </div>

            {/* Sub-Navigation Tabs */}
            <div className="flex flex-wrap items-center gap-2">
                <button
                    onClick={() => setActiveSection('FORGE')}
                    className={`px-4 py-2 rounded text-xs font-semibold flex items-center gap-2 border transition-colors ${
                        activeSection === 'FORGE'
                            ? 'bg-gold text-black border-gold'
                            : 'bg-[#0a0a0f] text-dim border-white/10 hover:text-white'
                    }`}
                >
                    <Sparkles className="w-3.5 h-3.5" />
                    Token Generator &amp; Mutator
                </button>
                <button
                    onClick={() => setActiveSection('CHAMBER')}
                    className={`px-4 py-2 rounded text-xs font-semibold flex items-center gap-2 border transition-colors ${
                        activeSection === 'CHAMBER'
                            ? 'bg-gold text-black border-gold'
                            : 'bg-[#0a0a0f] text-dim border-white/10 hover:text-white'
                    }`}
                >
                    <Pickaxe className="w-3.5 h-3.5" />
                    Internal Chamber Mining
                </button>
                <button
                    onClick={() => setActiveSection('DNS_CAPSULE')}
                    className={`px-4 py-2 rounded text-xs font-semibold flex items-center gap-2 border transition-colors ${
                        activeSection === 'DNS_CAPSULE'
                            ? 'bg-gold text-black border-gold'
                            : 'bg-[#0a0a0f] text-dim border-white/10 hover:text-white'
                    }`}
                >
                    <Globe className="w-3.5 h-3.5" />
                    DNS NS Records Capsule
                </button>
            </div>

            {statusMessage && (
                <div
                    className={`px-4 py-2.5 rounded border text-xs font-mono flex items-center justify-between ${
                        statusMessage.ok
                            ? 'bg-resolve/10 border-resolve/40 text-resolve'
                            : 'bg-rage/10 border-rage/40 text-rage'
                    }`}
                >
                    <span>{statusMessage.text}</span>
                    <button onClick={() => setStatusMessage(null)} className="text-dim hover:text-white">
                        <X className="w-3.5 h-3.5" />
                    </button>
                </div>
            )}

            {/* SECTION 1: TOKEN GENERATOR & MUTATION CONTROLS */}
            {activeSection === 'FORGE' && (
                <div className="grid grid-cols-1 xl:grid-cols-12 gap-5">
                    {/* Create New Token */}
                    <form
                        onSubmit={handleCreateSubmit}
                        className="xl:col-span-5 bg-[#08080c] border border-gold/20 rounded-lg p-4 space-y-4"
                    >
                        <div className="flex items-center justify-between border-b border-white/10 pb-2.5">
                            <h3 className="text-sm font-semibold text-white flex items-center gap-2">
                                <Plus className="w-4 h-4 text-gold" />
                                Deploy New Token
                            </h3>
                            <span className="text-[11px] font-mono text-dim">ERC-20 / SPL / PLEXUS</span>
                        </div>

                        <div className="grid grid-cols-2 gap-3">
                            <div>
                                <label className="block text-[11px] text-dim mb-1">Token Name</label>
                                <input
                                    type="text"
                                    required
                                    placeholder="Hyperion Lattice"
                                    value={genName}
                                    onChange={(e) => setGenName(e.target.value)}
                                    className="w-full bg-[#030305] border border-white/15 rounded px-3 py-1.5 text-xs text-white focus:border-gold focus:outline-none"
                                />
                            </div>
                            <div>
                                <label className="block text-[11px] text-dim mb-1">Symbol</label>
                                <input
                                    type="text"
                                    required
                                    placeholder="HPLX"
                                    value={genSymbol}
                                    onChange={(e) => setGenSymbol(e.target.value.toUpperCase())}
                                    className="w-full bg-[#030305] border border-white/15 rounded px-3 py-1.5 text-xs font-mono text-white focus:border-gold focus:outline-none"
                                />
                            </div>
                        </div>

                        <div className="grid grid-cols-3 gap-3">
                            <div>
                                <label className="block text-[11px] text-dim mb-1">Supply</label>
                                <input
                                    type="number"
                                    min="1"
                                    required
                                    value={genSupply}
                                    onChange={(e) => setGenSupply(e.target.value)}
                                    className="w-full bg-[#030305] border border-white/15 rounded px-3 py-1.5 text-xs font-mono tabular-nums text-white focus:border-gold focus:outline-none"
                                />
                            </div>
                            <div>
                                <label className="block text-[11px] text-dim mb-1">Decimals</label>
                                <input
                                    type="number"
                                    min="0"
                                    max="18"
                                    value={genDecimals}
                                    onChange={(e) => setGenDecimals(e.target.value)}
                                    className="w-full bg-[#030305] border border-white/15 rounded px-3 py-1.5 text-xs font-mono tabular-nums text-white focus:border-gold focus:outline-none"
                                />
                            </div>
                            <div>
                                <label className="block text-[11px] text-dim mb-1">Unit Value (USD)</label>
                                <input
                                    type="number"
                                    step="0.0001"
                                    min="0.0001"
                                    required
                                    value={genValue}
                                    onChange={(e) => setGenValue(e.target.value)}
                                    className="w-full bg-[#030305] border border-white/15 rounded px-3 py-1.5 text-xs font-mono tabular-nums text-white focus:border-gold focus:outline-none"
                                />
                            </div>
                        </div>

                        <div>
                            <label className="block text-[11px] text-dim mb-1.5">
                                Super-Powers &amp; Fee/Latency Super-Lowers
                            </label>
                            <div className="grid grid-cols-2 gap-2">
                                {SUPER_POWER_CATALOG.map((power) => {
                                    const active = genPowers.includes(power);
                                    return (
                                        <button
                                            type="button"
                                            key={power}
                                            onClick={() => toggleGenPower(power)}
                                            className={`px-2.5 py-1.5 rounded border text-left text-[11px] flex items-center justify-between transition-colors ${
                                                active
                                                    ? 'bg-gold/15 border-gold/50 text-gold'
                                                    : 'bg-[#040407] border-white/10 text-dim hover:text-white'
                                            }`}
                                        >
                                            <span className="truncate">{power}</span>
                                            {active && <Check className="w-3 h-3 shrink-0" />}
                                        </button>
                                    );
                                })}
                            </div>
                        </div>

                        <button
                            type="submit"
                            disabled={creating}
                            className="w-full py-2.5 bg-gold text-black font-semibold text-xs rounded hover:bg-gold/90 disabled:opacity-50 transition-colors"
                        >
                            {creating ? 'Deploying Contract & Minting...' : 'Create & Mint Token'}
                        </button>
                    </form>

                    {/* Active Token Mutation & Super-Lowers Controls */}
                    <div className="xl:col-span-7 bg-[#08080c] border border-white/15 rounded-lg p-4 space-y-4">
                        {activeToken ? (
                            <>
                                <div className="flex flex-wrap items-start justify-between gap-3 border-b border-white/10 pb-3">
                                    <div>
                                        <div className="flex items-center gap-2.5">
                                            <span className="text-lg font-bold text-white">{activeToken.name}</span>
                                            <span className="font-mono text-xs px-2 py-0.5 rounded bg-gold/15 text-gold border border-gold/30">
                                                {activeToken.symbol}
                                            </span>
                                            <span className="font-mono text-xs text-resolve">
                                                {activeToken.mutationClass} · Tier {activeToken.mutationLevel}/5
                                            </span>
                                        </div>
                                        <p className="text-[11px] font-mono text-dim mt-1">
                                            Contract: {activeToken.contractAddress} · Supply {activeToken.supply.toLocaleString()}
                                        </p>
                                    </div>
                                    <div className="text-right">
                                        <div className="text-lg font-mono font-bold tabular-nums text-gold">
                                            ${activeToken.unitValueUsd.toFixed(4)}
                                        </div>
                                        <div className="text-[11px] text-dim">
                                            Mined Inside Chamber: {activeToken.chamberMinedTotal.toFixed(4)} {activeToken.symbol}
                                        </div>
                                    </div>
                                </div>

                                {/* Live Attribute Metrics */}
                                <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
                                    <div className="bg-[#040407] border border-white/10 rounded p-3">
                                        <div className="text-[11px] text-dim">Throughput</div>
                                        <div className="text-base font-mono tabular-nums text-white font-semibold">
                                            {activeToken.attributes.throughputTps.toLocaleString()} TPS
                                        </div>
                                    </div>
                                    <div className="bg-[#040407] border border-white/10 rounded p-3">
                                        <div className="text-[11px] text-dim">Crypto Hardness</div>
                                        <div className="text-base font-mono tabular-nums text-resolve font-semibold">
                                            {activeToken.attributes.cryptoHardness}%
                                        </div>
                                    </div>
                                    <div className="bg-[#040407] border border-white/10 rounded p-3">
                                        <div className="text-[11px] text-dim">Stability Index</div>
                                        <div className="text-base font-mono tabular-nums text-gold font-semibold">
                                            {activeToken.attributes.stabilityIndex}%
                                        </div>
                                    </div>
                                    <div className="bg-[#040407] border border-white/10 rounded p-3">
                                        <div className="text-[11px] text-dim">Gas Super-Lower</div>
                                        <div className="text-base font-mono tabular-nums text-resolve font-semibold">
                                            -{activeToken.attributes.gasReductionPct}% Fee
                                        </div>
                                    </div>
                                    <div className="bg-[#040407] border border-white/10 rounded p-3">
                                        <div className="text-[11px] text-dim">Finality Latency Lower</div>
                                        <div className="text-base font-mono tabular-nums text-white font-semibold">
                                            {activeToken.attributes.finalityMs} ms
                                        </div>
                                    </div>
                                    <div className="bg-[#040407] border border-white/10 rounded p-3">
                                        <div className="text-[11px] text-dim">Injected NS Records</div>
                                        <div className="text-base font-mono tabular-nums text-gold font-semibold">
                                            {activeToken.injectedNsRecordIds.length} Anchors
                                        </div>
                                    </div>
                                </div>

                                {/* Super-Lower & Attribute Calibration Sliders */}
                                <div className="bg-[#050509] border border-white/10 rounded p-3.5 space-y-3">
                                    <div className="flex items-center justify-between">
                                        <span className="text-xs font-semibold text-white flex items-center gap-1.5">
                                            <Sliders className="w-3.5 h-3.5 text-gold" />
                                            Mutation Calibration &amp; Super-Lower Controls
                                        </span>
                                        <span className="text-[11px] font-mono text-dim">Instant Ledger Commit</span>
                                    </div>

                                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
                                        <div>
                                            <div className="flex justify-between text-[11px] text-dim mb-1">
                                                <span>Gas Fee Super-Lower Delta</span>
                                                <span className="font-mono text-gold">+{gasLowerDelta}%</span>
                                            </div>
                                            <input
                                                type="range"
                                                min="0.25"
                                                max="5"
                                                step="0.25"
                                                value={gasLowerDelta}
                                                onChange={(e) => setGasLowerDelta(Number(e.target.value))}
                                                className="w-full accent-[#D4AF37]"
                                            />
                                        </div>
                                        <div>
                                            <div className="flex justify-between text-[11px] text-dim mb-1">
                                                <span>TPS Throughput Boost</span>
                                                <span className="font-mono text-gold">+{tpsBoost.toLocaleString()}</span>
                                            </div>
                                            <input
                                                type="range"
                                                min="2500"
                                                max="50000"
                                                step="2500"
                                                value={tpsBoost}
                                                onChange={(e) => setTpsBoost(Number(e.target.value))}
                                                className="w-full accent-[#D4AF37]"
                                            />
                                        </div>
                                        <div>
                                            <div className="flex justify-between text-[11px] text-dim mb-1">
                                                <span>Hardness Calibration</span>
                                                <span className="font-mono text-gold">+{hardnessBoost}%</span>
                                            </div>
                                            <input
                                                type="range"
                                                min="0.5"
                                                max="8"
                                                step="0.5"
                                                value={hardnessBoost}
                                                onChange={(e) => setHardnessBoost(Number(e.target.value))}
                                                className="w-full accent-[#D4AF37]"
                                            />
                                        </div>
                                        <div>
                                            <div className="flex justify-between text-[11px] text-dim mb-1">
                                                <span>Stability Index Boost</span>
                                                <span className="font-mono text-gold">+{stabilityBoost}%</span>
                                            </div>
                                            <input
                                                type="range"
                                                min="0.5"
                                                max="8"
                                                step="0.5"
                                                value={stabilityBoost}
                                                onChange={(e) => setStabilityBoost(Number(e.target.value))}
                                                className="w-full accent-[#D4AF37]"
                                            />
                                        </div>
                                    </div>

                                    {/* Toggle Individual Super-Powers */}
                                    <div className="flex flex-wrap gap-1.5 pt-1">
                                        {SUPER_POWER_CATALOG.map((power) => {
                                            const equipped = activeToken.superPowers.includes(power);
                                            return (
                                                <button
                                                    key={power}
                                                    type="button"
                                                    disabled={mutating}
                                                    onClick={() => handleMutate(false, power)}
                                                    className={`px-2.5 py-1 rounded text-[11px] border transition-colors ${
                                                        equipped
                                                            ? 'bg-resolve/15 border-resolve/40 text-resolve'
                                                            : 'bg-[#030305] border-white/10 text-dim hover:text-white'
                                                    }`}
                                                >
                                                    {equipped ? '✓ ' : '+ '}
                                                    {power}
                                                </button>
                                            );
                                        })}
                                    </div>

                                    <div className="flex flex-wrap gap-2 pt-2">
                                        <button
                                            type="button"
                                            disabled={mutating}
                                            onClick={() => handleMutate(false)}
                                            className="px-4 py-2 rounded bg-[#141622] border border-gold/40 text-gold text-xs font-semibold hover:bg-gold/15 transition-colors"
                                        >
                                            Apply Attribute Config
                                        </button>
                                        <button
                                            type="button"
                                            disabled={mutating || activeToken.mutationLevel >= 5}
                                            onClick={() => handleMutate(true)}
                                            className="px-4 py-2 rounded bg-gold text-black text-xs font-semibold hover:bg-gold/90 disabled:opacity-40 flex items-center gap-1.5 transition-colors"
                                        >
                                            <ArrowUpRight className="w-3.5 h-3.5" />
                                            {activeToken.mutationLevel >= 5 ? 'Max Decillion Tier Reached' : 'Upgrade Mutation Tier (+18% Value)'}
                                        </button>
                                    </div>
                                </div>
                            </>
                        ) : (
                            <p className="text-xs text-dim">Create a token to configure mutations and super-powers.</p>
                        )}
                    </div>
                </div>
            )}

            {/* SECTION 2: INTERNAL TOKEN CHAMBER & REAL WEBCRYPTO SHA-256 MINING */}
            {activeSection === 'CHAMBER' && activeToken && (
                <div className="grid grid-cols-1 xl:grid-cols-12 gap-5">
                    {/* Live Mathematical Equations inside Token Chamber */}
                    <div className="xl:col-span-5 bg-[#08080c] border border-gold/20 rounded-lg p-4 space-y-4">
                        <div className="flex items-center justify-between border-b border-white/10 pb-2.5">
                            <h3 className="text-sm font-semibold text-white flex items-center gap-2">
                                <Calculator className="w-4 h-4 text-gold" />
                                Chamber Yield &amp; Value Equations
                            </h3>
                            <span className="font-mono text-xs text-gold">{activeToken.symbol}</span>
                        </div>

                        <div className="space-y-2.5 font-mono text-xs">
                            <div className="bg-[#040407] border border-white/10 rounded p-3">
                                <div className="text-[11px] text-dim">1. Stability &amp; NS Multiplier</div>
                                <div className="text-white mt-0.5">
                                    M = 1 + ({activeToken.attributes.stabilityIndex} / 100) + ({activeToken.injectedNsRecordIds.length} × 0.145)
                                </div>
                                <div className="text-gold font-semibold mt-1">
                                    M = {formulas.stabilityMultiplier}×
                                </div>
                            </div>

                            <div className="bg-[#040407] border border-white/10 rounded p-3">
                                <div className="text-[11px] text-dim">2. Chamber Proof Reward</div>
                                <div className="text-white mt-0.5">
                                    R = ((8 / 2^{difficultyOverride - 1}) × Tier {activeToken.mutationLevel} × {formulas.stabilityMultiplier}) / 2
                                </div>
                                <div className="text-resolve font-semibold mt-1">
                                    R = +{formulas.rewardPerProof} {activeToken.symbol} / proof
                                </div>
                            </div>

                            <div className="bg-[#040407] border border-white/10 rounded p-3">
                                <div className="text-[11px] text-dim">3. Intrinsic Unit Value Gain</div>
                                <div className="text-white mt-0.5">
                                    ΔV = (R × ({activeToken.attributes.cryptoHardness}/100) × M) / log₁₀(Supply) × 0.08
                                </div>
                                <div className="text-gold font-semibold mt-1">
                                    ΔV = +${formulas.valueGainPerProof} USD per valid SHA-256 block
                                </div>
                            </div>
                        </div>

                        <div>
                            <label className="flex justify-between text-[11px] text-dim mb-1">
                                <span>Chamber Difficulty Target (Leading Zeros)</span>
                                <span className="font-mono text-gold">Prefix "{formulas.difficultyTarget}"</span>
                            </label>
                            <input
                                type="range"
                                min="1"
                                max="4"
                                step="1"
                                value={difficultyOverride}
                                onChange={(e) => setDifficultyOverride(Number(e.target.value))}
                                className="w-full accent-[#D4AF37]"
                            />
                        </div>
                    </div>

                    {/* Real WebCrypto SHA-256 Chamber Execution Engine */}
                    <div className="xl:col-span-7 bg-[#08080c] border border-white/15 rounded-lg p-4 space-y-4">
                        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-white/10 pb-3">
                            <div>
                                <h3 className="text-sm font-semibold text-white flex items-center gap-2">
                                    <Cpu className="w-4 h-4 text-resolve" />
                                    {activeToken.name} — Internal Chamber Reactor
                                </h3>
                                <p className="text-[11px] text-dim mt-0.5">
                                    Executes genuine browser WebCrypto SHA-256 hashing across {chamberThreads} logical worker lanes to mint &amp; appreciate {activeToken.symbol}.
                                </p>
                            </div>
                            <button
                                onClick={isMining ? stopChamberMining : startChamberMining}
                                className={`px-4 py-2 rounded text-xs font-semibold flex items-center gap-2 transition-colors ${
                                    isMining
                                        ? 'bg-rage text-white hover:bg-rage/90'
                                        : 'bg-resolve text-black hover:bg-resolve/90'
                                }`}
                            >
                                <Pickaxe className="w-3.5 h-3.5" />
                                {isMining ? 'Halt Chamber Mining' : 'Ignite SHA-256 Chamber'}
                            </button>
                        </div>

                        <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
                            <div className="bg-[#040407] border border-white/10 rounded p-3">
                                <div className="text-[11px] text-dim">Current Value</div>
                                <div className="text-base font-mono tabular-nums text-gold font-bold">
                                    ${activeToken.unitValueUsd.toFixed(4)}
                                </div>
                            </div>
                            <div className="bg-[#040407] border border-white/10 rounded p-3">
                                <div className="text-[11px] text-dim">Live Hash Rate</div>
                                <div className="text-base font-mono tabular-nums text-resolve font-bold">
                                    {isMining ? `${chamberHashRate.toLocaleString()} H/s` : '0 H/s'}
                                </div>
                            </div>
                            <div className="bg-[#040407] border border-white/10 rounded p-3">
                                <div className="text-[11px] text-dim">Session Hashes</div>
                                <div className="text-base font-mono tabular-nums text-white font-bold">
                                    {chamberHashesSession.toLocaleString()}
                                </div>
                            </div>
                            <div className="bg-[#040407] border border-white/10 rounded p-3">
                                <div className="text-[11px] text-dim">Total Chamber Hashes</div>
                                <div className="text-base font-mono tabular-nums text-white font-bold">
                                    {activeToken.chamberHashesComputed.toLocaleString()}
                                </div>
                            </div>
                        </div>

                        <div className="bg-[#030305] border border-gold/20 rounded p-3.5 space-y-2 font-mono text-xs">
                            <div className="flex justify-between text-[11px] text-dim">
                                <span>LIVE CHAMBER SHA-256 DIGEST STREAM</span>
                                <span>NONCE #{lastProofNonce} · PROOFS COMMITTED: {chamberBlocksFound}</span>
                            </div>
                            <div className="text-resolve break-all bg-black/50 p-2 rounded border border-white/5">
                                {lastDigest}
                            </div>
                            <div className="flex justify-between text-[11px] text-dim pt-1">
                                <span>Cumulative Chamber Mined: {activeToken.chamberMinedTotal.toFixed(4)} {activeToken.symbol}</span>
                                <span>Target Prefix: 0x{formulas.difficultyTarget}...</span>
                            </div>
                        </div>
                    </div>
                </div>
            )}

            {/* SECTION 3: DNS NS RECORDS CAPSULE + DISABLE EXPIRATION + INJECT INTO TOKEN */}
            {activeSection === 'DNS_CAPSULE' && (
                <div className="grid grid-cols-1 xl:grid-cols-12 gap-5">
                    {/* Add NS Record Form + Inject Into Token Field */}
                    <div className="xl:col-span-5 space-y-5">
                        <form
                            onSubmit={handleAddDnsSubmit}
                            className="bg-[#08080c] border border-gold/20 rounded-lg p-4 space-y-3.5"
                        >
                            <div className="flex items-center justify-between border-b border-white/10 pb-2">
                                <h3 className="text-sm font-semibold text-white flex items-center gap-2">
                                    <Globe className="w-4 h-4 text-gold" />
                                    Add DNS NS Record to Capsule
                                </h3>
                                <span className="text-[11px] font-mono text-resolve">Live DoH Verify</span>
                            </div>

                            <div>
                                <label className="block text-[11px] text-dim mb-1">Domain Zone</label>
                                <input
                                    type="text"
                                    required
                                    placeholder="cloudflare.com"
                                    value={dnsZone}
                                    onChange={(e) => setDnsZone(e.target.value)}
                                    className="w-full bg-[#030305] border border-white/15 rounded px-3 py-1.5 text-xs font-mono text-white focus:border-gold focus:outline-none"
                                />
                            </div>

                            <div>
                                <label className="block text-[11px] text-dim mb-1">Authoritative Nameserver (NS)</label>
                                <input
                                    type="text"
                                    required
                                    placeholder="ns3.cloudflare.com"
                                    value={dnsNameserver}
                                    onChange={(e) => setDnsNameserver(e.target.value)}
                                    className="w-full bg-[#030305] border border-white/15 rounded px-3 py-1.5 text-xs font-mono text-white focus:border-gold focus:outline-none"
                                />
                            </div>

                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block text-[11px] text-dim mb-1">TTL (Seconds)</label>
                                    <input
                                        type="number"
                                        min="60"
                                        max="604800"
                                        value={dnsTtl}
                                        onChange={(e) => setDnsTtl(e.target.value)}
                                        className="w-full bg-[#030305] border border-white/15 rounded px-3 py-1.5 text-xs font-mono text-white focus:border-gold focus:outline-none"
                                    />
                                </div>
                                <div className="flex flex-col justify-end gap-1.5">
                                    <label className="flex items-center gap-2 text-xs text-white cursor-pointer">
                                        <input
                                            type="checkbox"
                                            checked={dnsSec}
                                            onChange={(e) => setDnsSec(e.target.checked)}
                                            className="accent-[#D4AF37]"
                                        />
                                        DNSSEC Signed
                                    </label>
                                </div>
                            </div>

                            {/* Disable Expiration Button Toggle */}
                            <button
                                type="button"
                                onClick={() => setDnsDisableExpiry((v) => !v)}
                                className={`w-full py-2 px-3 rounded border text-xs font-semibold flex items-center justify-between transition-colors ${
                                    dnsDisableExpiry
                                        ? 'bg-resolve/15 border-resolve/50 text-resolve'
                                        : 'bg-[#040407] border-white/15 text-dim hover:text-white'
                                }`}
                            >
                                <span className="flex items-center gap-2">
                                    {dnsDisableExpiry ? <Lock className="w-3.5 h-3.5" /> : <Unlock className="w-3.5 h-3.5" />}
                                    Disable Expiration (Perpetual Lock)
                                </span>
                                <span className="font-mono">{dnsDisableExpiry ? 'ENABLED' : 'OFF'}</span>
                            </button>

                            <button
                                type="submit"
                                disabled={addingDns}
                                className="w-full py-2.5 bg-gold text-black font-semibold text-xs rounded hover:bg-gold/90 disabled:opacity-50 transition-colors"
                            >
                                {addingDns ? 'Resolving & Anchoring NS...' : 'Add Verified NS Record'}
                            </button>
                        </form>

                        {/* Inject NS Record into Token Field */}
                        <form
                            onSubmit={handleInjectSubmit}
                            className="bg-[#08080c] border border-resolve/30 rounded-lg p-4 space-y-3.5"
                        >
                            <div className="flex items-center justify-between border-b border-white/10 pb-2">
                                <h3 className="text-sm font-semibold text-white flex items-center gap-2">
                                    <ShieldCheck className="w-4 h-4 text-resolve" />
                                    Inject NS Capsule into Token
                                </h3>
                                <span className="text-[11px] font-mono text-dim">Value + Stability</span>
                            </div>

                            <div>
                                <label className="block text-[11px] text-dim mb-1">Select NS Record</label>
                                <select
                                    value={injectRecordId}
                                    onChange={(e) => setInjectRecordId(e.target.value)}
                                    className="w-full bg-[#030305] border border-white/15 rounded px-3 py-1.5 text-xs font-mono text-white focus:border-gold focus:outline-none"
                                >
                                    {dnsRecords.map((r) => (
                                        <option key={r.id} value={r.id}>
                                            {r.nameserver} ({r.zone}) {r.expirationDisabled ? '[PERPETUAL]' : '[TIMED]'}
                                        </option>
                                    ))}
                                </select>
                            </div>

                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block text-[11px] text-dim mb-1">Target Token</label>
                                    <select
                                        value={injectTargetTokenId}
                                        onChange={(e) => setInjectTargetTokenId(e.target.value)}
                                        className="w-full bg-[#030305] border border-white/15 rounded px-3 py-1.5 text-xs font-mono text-white focus:border-gold focus:outline-none"
                                    >
                                        {customTokens.map((t) => (
                                            <option key={t.id} value={t.id}>
                                                {t.symbol} (${t.unitValueUsd.toFixed(2)})
                                            </option>
                                        ))}
                                    </select>
                                </div>
                                <div>
                                    <label className="block text-[11px] text-dim mb-1">Value &amp; Stability Boost %</label>
                                    <input
                                        type="number"
                                        min="1"
                                        max="50"
                                        value={injectBoostPct}
                                        onChange={(e) => setInjectBoostPct(e.target.value)}
                                        className="w-full bg-[#030305] border border-white/15 rounded px-3 py-1.5 text-xs font-mono text-white focus:border-gold focus:outline-none"
                                    />
                                </div>
                            </div>

                            <button
                                type="submit"
                                disabled={injecting || dnsRecords.length === 0 || customTokens.length === 0}
                                className="w-full py-2.5 bg-resolve text-black font-semibold text-xs rounded hover:bg-resolve/90 disabled:opacity-50 transition-colors"
                            >
                                {injecting ? 'Injecting NS Anchor...' : 'Inject NS Record into Token (+Value & Stability)'}
                            </button>
                        </form>
                    </div>

                    {/* NS Records Capsule Registry */}
                    <div className="xl:col-span-7 bg-[#08080c] border border-white/15 rounded-lg p-4 space-y-3">
                        <div className="flex items-center justify-between border-b border-white/10 pb-2.5">
                            <h3 className="text-sm font-semibold text-white">Active DNS NS Capsules ({dnsRecords.length})</h3>
                            <span className="text-[11px] font-mono text-dim">Perpetual DNSSEC Routing</span>
                        </div>

                        <div className="space-y-2.5">
                            {dnsRecords.map((rec) => (
                                <div
                                    key={rec.id}
                                    className="bg-[#040407] border border-white/10 rounded p-3.5 flex flex-wrap items-center justify-between gap-3"
                                >
                                    <div className="space-y-1">
                                        <div className="flex flex-wrap items-center gap-2">
                                            <span className="font-mono text-sm font-semibold text-white">{rec.nameserver}</span>
                                            <span className="text-xs font-mono text-gold">→ {rec.zone}</span>
                                            <span className={`text-[11px] font-mono ${rec.verified ? 'text-resolve' : 'text-triumph'}`}>
                                                {rec.verified ? 'DoH Verified' : 'Queued'}
                                            </span>
                                        </div>
                                        <div className="text-[11px] font-mono text-dim">
                                            TTL: {rec.ttl}s · DNSSEC: {rec.dnssec ? 'ON' : 'OFF'} · Bonus: +{rec.stabilityBonusPct}% · IPs:{' '}
                                            {rec.resolvedIps.length > 0 ? rec.resolvedIps.join(', ') : 'Resolving'}
                                        </div>
                                        <div className="text-[11px] font-mono text-dim">
                                            Injected Tokens: {rec.injectedTokenIds.length} · Expiry:{' '}
                                            <span className={rec.expirationDisabled ? 'text-resolve' : 'text-triumph'}>
                                                {rec.expirationDisabled ? 'PERPETUAL (EXPIRATION DISABLED)' : rec.expiresAt?.slice(0, 10) || '1 Year'}
                                            </span>
                                        </div>
                                    </div>

                                    <div className="flex items-center gap-2">
                                        <button
                                            type="button"
                                            onClick={() => onToggleDnsExpiration(rec.id, !rec.expirationDisabled)}
                                            className={`px-3 py-1.5 rounded border text-xs font-medium flex items-center gap-1.5 transition-colors ${
                                                rec.expirationDisabled
                                                    ? 'bg-resolve/15 border-resolve/40 text-resolve hover:bg-resolve/25'
                                                    : 'bg-[#12131c] border-white/15 text-white hover:border-gold'
                                            }`}
                                        >
                                            {rec.expirationDisabled ? <Lock className="w-3.5 h-3.5" /> : <Unlock className="w-3.5 h-3.5" />}
                                            {rec.expirationDisabled ? 'Expiration Disabled' : 'Disable Expiration'}
                                        </button>
                                        <button
                                            type="button"
                                            onClick={() => setInjectRecordId(rec.id)}
                                            className="px-3 py-1.5 rounded border border-gold/40 bg-gold/10 text-gold text-xs font-medium hover:bg-gold/20 transition-colors"
                                        >
                                            Select to Inject
                                        </button>
                                    </div>
                                </div>
                            ))}
                        </div>
                    </div>
                </div>
            )}

            {/* Pop-Box Modal Inspector */}
            {inspectorOpen && activeToken && (
                <div className="fixed inset-0 z-50 bg-black/80 backdrop-blur-sm flex items-center justify-center p-4">
                    <div className="bg-[#09090e] border border-gold/40 rounded-lg max-w-2xl w-full max-h-[85vh] flex flex-col shadow-2xl">
                        <div className="flex items-center justify-between px-4 py-3 border-b border-white/10">
                            <span className="font-mythic text-sm text-gold">
                                TOKEN SCHEMA POP-BOX // {activeToken.symbol}
                            </span>
                            <button onClick={() => setInspectorOpen(false)} className="text-dim hover:text-white">
                                <X className="w-4 h-4" />
                            </button>
                        </div>
                        <pre className="p-4 text-xs font-mono text-resolve overflow-auto flex-1 bg-black/50">
                            {JSON.stringify(activeToken, null, 2)}
                        </pre>
                    </div>
                </div>
            )}
        </div>
    );
};

export default TokenGeneratorHub;
