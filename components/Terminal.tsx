import React, { useEffect, useRef, useState } from 'react';
import {
    Maximize2,
    Minimize2,
    ChevronDown,
    ChevronUp,
    BookOpen,
    Terminal as TerminalIcon,
    Play,
    Search,
    X
} from 'lucide-react';
import { TerminalLog } from '../types';

export interface ScriptureEntry {
    id: string;
    title: string;
    category: string;
    command: string;
    description: string;
}

export const PRECONFIGURED_SCRIPTURES: ScriptureEntry[] = [
    {
        id: 'SCR-01',
        title: 'Scripture of Genesis Token Creation',
        category: 'TOKEN_CREATE',
        command: 'token.create --name "Aether Prime" --symbol AETH --supply 5000000 --usd 3.25 --power "Zero-Gas Super Lower"',
        description: 'Creates and mints a custom token with Zero-Gas Super Lower directly onto the ledger.'
    },
    {
        id: 'SCR-02',
        title: 'Scripture of Super-Lower Mutation',
        category: 'TOKEN_MUTATE',
        command: 'token.mutate --upgrade true --gas-lower 2.5 --tps 25000',
        description: 'Elevates the active custom token to the next Mutation Class and boosts TPS/stability.'
    },
    {
        id: 'SCR-03',
        title: 'Scripture of Cross-Currency Sovereign Transfer',
        category: 'TRANSFER',
        command: 'transfer.exec --from BTC --to USD --amount 0.05 --rail "Chase FedNow"',
        description: 'Executes a real-time settlement conversion from Sovereign Vault BTC to USD clearing rail.'
    },
    {
        id: 'SCR-04',
        title: 'Scripture of Perpetual DNS NS Capsule Lock',
        category: 'DNS_NS',
        command: 'dns.ns.add --zone cloudflare.com --ns ns1.cloudflare.com --disable-expiration true',
        description: 'Resolves authoritative NS via DoH and anchors a perpetual (expiration-disabled) capsule.'
    },
    {
        id: 'SCR-05',
        title: 'Scripture of NS Token Value & Stability Injection',
        category: 'DNS_INJECT',
        command: 'dns.inject --boost 15',
        description: 'Injects the latest verified DNS NS record into the active token to raise value and stability.'
    },
    {
        id: 'SCR-06',
        title: 'Scripture of Hardware & Directory Audit',
        category: 'SYS_AUDIT',
        command: 'sys.telemetry --refresh && nav.goto SYS_MATRIX',
        description: 'Refreshes live OS CPU/RAM/Drive telemetry and opens System Matrix Lab.'
    }
];

const COMMAND_CATEGORIES = [
    'TOKEN_CREATE',
    'TOKEN_MUTATE',
    'CHAMBER_MINE',
    'TRANSFER_RAIL',
    'DNS_NS_ADD',
    'DNS_LOCK_EXPIRY',
    'DNS_INJECT_TOKEN',
    'HARDWARE_SCAN',
    'RPC_PROBE',
    'SCHEMA_SYNC'
] as const;

const SAMPLE_TOKENS = ['BTC', 'ETH', 'USDC', 'PDX', 'SOL', 'BNB', 'AVAX', 'LINK', 'SUI', 'TON'];
const SAMPLE_FIAT = ['USD', 'EUR', 'GBP', 'JPY', 'CHF', 'CAD', 'AUD', 'SGD', 'AED', 'INR'];
const SAMPLE_ZONES = ['cloudflare.com', 'google.com', 'ethereum.org', 'bitcoin.org', 'solana.com'];

// O(1) Deterministic 1,000,000 Command Prompt Generator (indices 1..1,000,000)
export function getCommandPromptAt(index: number): {
    code: string;
    category: string;
    prompt: string;
} {
    const safeIdx = Math.max(1, Math.min(1_000_000, Math.floor(index)));
    const cat = COMMAND_CATEGORIES[(safeIdx - 1) % COMMAND_CATEGORIES.length];
    const tok = SAMPLE_TOKENS[(safeIdx * 7) % SAMPLE_TOKENS.length];
    const fiat = SAMPLE_FIAT[(safeIdx * 3) % SAMPLE_FIAT.length];
    const zone = SAMPLE_ZONES[(safeIdx * 11) % SAMPLE_ZONES.length];
    const code = `CMD-${String(safeIdx).padStart(7, '0')}`;

    let prompt = '';
    switch (cat) {
        case 'TOKEN_CREATE':
            prompt = `token.create --name "Plexus-${safeIdx}" --symbol PX${safeIdx % 999} --supply ${(safeIdx % 90 + 1) * 100000} --usd ${((safeIdx % 45) + 1).toFixed(2)}`;
            break;
        case 'TOKEN_MUTATE':
            prompt = `token.mutate --upgrade true --gas-lower ${((safeIdx % 4) + 1).toFixed(1)} --tps ${10000 + (safeIdx % 40) * 1000}`;
            break;
        case 'CHAMBER_MINE':
            prompt = `chamber.mine --token ${tok} --difficulty ${(safeIdx % 3) + 1} --sha256-verify true`;
            break;
        case 'TRANSFER_RAIL':
            prompt = `transfer.exec --from ${tok} --to ${fiat} --amount ${((safeIdx % 25) + 1) * 0.1} --rail "Visa Direct"`;
            break;
        case 'DNS_NS_ADD':
            prompt = `dns.ns.add --zone ${zone} --ns ns${(safeIdx % 4) + 1}.${zone} --disable-expiration true`;
            break;
        case 'DNS_LOCK_EXPIRY':
            prompt = `dns.expiry.disable --record-slot ${(safeIdx % 10) + 1} --perpetual true`;
            break;
        case 'DNS_INJECT_TOKEN':
            prompt = `dns.inject --boost ${((safeIdx % 20) + 5)}`;
            break;
        case 'HARDWARE_SCAN':
            prompt = `sys.telemetry --scan-drives --scan-ram --scan-gpu`;
            break;
        case 'RPC_PROBE':
            prompt = `net.probe --live-mainnets --timeout 3500`;
            break;
        case 'SCHEMA_SYNC':
            prompt = `nav.goto TOKEN_FORGE && url.sync --cmd ${code}`;
            break;
    }

    return { code, category: cat, prompt };
}

interface TerminalProps {
    logs: TerminalLog[];
    onExecuteCommand?: (commandText: string) => Promise<void> | void;
}

const TOTAL_COMMANDS = 1_000_000;
const PAGE_SIZE = 25;

const Terminal: React.FC<TerminalProps> = ({ logs, onExecuteCommand }) => {
    const bottomRef = useRef<HTMLDivElement>(null);
    const [collapsed, setCollapsed] = useState(false);
    const [maximized, setMaximized] = useState(false);
    const [commandInput, setCommandInput] = useState('');
    const [paletteOpen, setPaletteOpen] = useState(false);
    const [paletteTab, setPaletteTab] = useState<'SCRIPTS' | 'MILLION'>('SCRIPTS');
    const [startIndex, setStartIndex] = useState(1);
    const [jumpInput, setJumpInput] = useState('1');
    const [categoryFilter, setCategoryFilter] = useState<string>('ALL');

    useEffect(() => {
        if (!collapsed) {
            bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
        }
    }, [logs, collapsed]);

    const handleSubmit = (e: React.FormEvent) => {
        e.preventDefault();
        const trimmed = commandInput.trim();
        if (!trimmed) return;
        onExecuteCommand?.(trimmed);
        setCommandInput('');
    };

    const handleRunPreset = (cmd: string) => {
        onExecuteCommand?.(cmd);
        setPaletteOpen(false);
    };

    const handleJump = (e: React.FormEvent) => {
        e.preventDefault();
        const num = Number(jumpInput);
        if (Number.isFinite(num)) {
            setStartIndex(Math.max(1, Math.min(TOTAL_COMMANDS - PAGE_SIZE + 1, Math.floor(num))));
        }
    };

    const visibleCommands = Array.from({ length: PAGE_SIZE * 4 }, (_, offset) => getCommandPromptAt(startIndex + offset))
        .filter((item) => categoryFilter === 'ALL' || item.category === categoryFilter)
        .slice(0, PAGE_SIZE);

    const containerHeightClass = collapsed
        ? 'h-9'
        : maximized
            ? 'fixed inset-0 z-50 h-screen'
            : 'h-56';

    return (
        <>
            <div className={`bg-[#050505] border-t border-[#333] flex flex-col font-tech text-xs w-full z-20 shadow-[0_-5px_20px_rgba(0,0,0,0.5)] transition-all ${containerHeightClass}`}>
                {/* Header with Collapse, Maximize, and 1,000,000 Command Library Trigger */}
                <div className="flex justify-between items-center bg-[#111] px-3 py-1.5 border-b border-[#222] shrink-0">
                    <div className="flex items-center gap-2 min-w-0">
                        <div className="w-2 h-2 rounded-full bg-resolve animate-pulse shrink-0"></div>
                        <span className="text-gold tracking-widest truncate">SYSTEM_TERMINAL · 1,000,000 CMD INDEX</span>
                    </div>

                    <div className="flex items-center gap-2 shrink-0">
                        <button
                            type="button"
                            onClick={() => setPaletteOpen(true)}
                            className="px-2 py-0.5 rounded bg-gold/15 border border-gold/40 text-gold hover:bg-gold/25 flex items-center gap-1 text-[11px]"
                        >
                            <BookOpen className="w-3 h-3" />
                            <span>1M Commands &amp; Scriptures</span>
                        </button>

                        <button
                            type="button"
                            onClick={() => {
                                setCollapsed((c) => !c);
                                if (maximized) setMaximized(false);
                            }}
                            title={collapsed ? 'Expand Terminal' : 'Collapse Terminal'}
                            className="p-1 rounded border border-white/10 text-dim hover:text-white hover:border-white/30"
                        >
                            {collapsed ? <ChevronUp className="w-3.5 h-3.5" /> : <ChevronDown className="w-3.5 h-3.5" />}
                        </button>

                        <button
                            type="button"
                            onClick={() => {
                                setMaximized((m) => !m);
                                setCollapsed(false);
                            }}
                            title={maximized ? 'Restore Terminal' : 'Maximize Terminal'}
                            className="p-1 rounded border border-white/10 text-dim hover:text-white hover:border-white/30"
                        >
                            {maximized ? <Minimize2 className="w-3.5 h-3.5" /> : <Maximize2 className="w-3.5 h-3.5" />}
                        </button>
                    </div>
                </div>

                {/* Output & Interactive Prompt */}
                {!collapsed && (
                    <>
                        <div className="flex-1 overflow-y-auto space-y-1 p-3 font-mono text-[#aaa] scrollbar-thin scrollbar-thumb-[#333]">
                            {logs.map((log) => (
                                <div key={log.id} className="break-all flex gap-2 hover:bg-white/5 py-0.5 px-1">
                                    <span className="text-dim opacity-50 shrink-0">[{new Date(log.timestamp).toLocaleTimeString()}]</span>
                                    <span
                                        className={`shrink-0 ${
                                            log.type === 'success'
                                                ? 'text-resolve'
                                                : log.type === 'error'
                                                    ? 'text-rage'
                                                    : log.type === 'warning'
                                                        ? 'text-triumph'
                                                        : 'text-gold'
                                        }`}
                                    >
                                        ➜
                                    </span>
                                    <span>{log.message}</span>
                                </div>
                            ))}
                            <div ref={bottomRef} />
                        </div>

                        <form onSubmit={handleSubmit} className="flex items-center gap-2 border-t border-[#222] bg-[#08080c] px-3 py-1.5 shrink-0">
                            <TerminalIcon className="w-3.5 h-3.5 text-gold shrink-0" />
                            <input
                                type="text"
                                value={commandInput}
                                onChange={(e) => setCommandInput(e.target.value)}
                                placeholder="Enter command or CMD-000001..CMD-1000000 (type 'help' or open 1M Commands & Scriptures)..."
                                className="flex-1 bg-transparent text-xs font-mono text-white focus:outline-none placeholder:text-dim/60"
                            />
                            <button
                                type="submit"
                                className="px-2.5 py-1 rounded bg-gold text-black font-semibold text-[11px] hover:bg-gold/90 flex items-center gap-1"
                            >
                                <Play className="w-3 h-3" />
                                Execute
                            </button>
                        </form>
                    </>
                )}
            </div>

            {/* Pop-Box Drawer: Preconfigured Scriptures & 1,000,000 Command Prompts */}
            {paletteOpen && (
                <div className="fixed inset-0 z-50 bg-black/85 backdrop-blur-sm flex items-center justify-center p-4">
                    <div className="bg-[#09090e] border border-gold/40 rounded-lg max-w-4xl w-full max-h-[88vh] flex flex-col shadow-2xl overflow-hidden">
                        <div className="flex items-center justify-between px-4 py-3 border-b border-white/10 bg-[#0d0d14]">
                            <div className="flex items-center gap-3">
                                <span className="font-mythic text-sm text-gold">
                                    SCRIPTURES &amp; 1,000,000 COMMAND INDEXER
                                </span>
                                <span className="text-[11px] font-mono text-resolve">
                                    1,000,000 Prompts Ready
                                </span>
                            </div>
                            <button onClick={() => setPaletteOpen(false)} className="text-dim hover:text-white">
                                <X className="w-4 h-4" />
                            </button>
                        </div>

                        <div className="flex flex-wrap items-center justify-between gap-3 px-4 py-2.5 border-b border-white/10 bg-[#06060a]">
                            <div className="flex gap-2">
                                <button
                                    type="button"
                                    onClick={() => setPaletteTab('SCRIPTS')}
                                    className={`px-3 py-1.5 rounded text-xs font-semibold border ${
                                        paletteTab === 'SCRIPTS'
                                            ? 'bg-gold text-black border-gold'
                                            : 'bg-[#0c0d14] text-dim border-white/15 hover:text-white'
                                    }`}
                                >
                                    Preconfigured Scriptures ({PRECONFIGURED_SCRIPTURES.length})
                                </button>
                                <button
                                    type="button"
                                    onClick={() => setPaletteTab('MILLION')}
                                    className={`px-3 py-1.5 rounded text-xs font-semibold border ${
                                        paletteTab === 'MILLION'
                                            ? 'bg-gold text-black border-gold'
                                            : 'bg-[#0c0d14] text-dim border-white/15 hover:text-white'
                                    }`}
                                >
                                    1,000,000 Command Prompts (1..1,000,000)
                                </button>
                            </div>

                            {paletteTab === 'MILLION' && (
                                <form onSubmit={handleJump} className="flex flex-wrap items-center gap-2 text-xs">
                                    <select
                                        value={categoryFilter}
                                        onChange={(e) => setCategoryFilter(e.target.value)}
                                        className="bg-[#030305] border border-white/15 rounded px-2 py-1 font-mono text-white"
                                    >
                                        <option value="ALL">All Categories</option>
                                        {COMMAND_CATEGORIES.map((c) => (
                                            <option key={c} value={c}>{c}</option>
                                        ))}
                                    </select>
                                    <div className="flex items-center bg-[#030305] border border-white/15 rounded px-2 py-1">
                                        <Search className="w-3 h-3 text-dim mr-1.5" />
                                        <input
                                            type="number"
                                            min="1"
                                            max={TOTAL_COMMANDS}
                                            value={jumpInput}
                                            onChange={(e) => setJumpInput(e.target.value)}
                                            className="w-24 bg-transparent font-mono text-white focus:outline-none"
                                            placeholder="Jump #1..1M"
                                        />
                                    </div>
                                    <button type="submit" className="px-2.5 py-1 rounded bg-gold text-black font-semibold">
                                        Jump
                                    </button>
                                </form>
                            )}
                        </div>

                        <div className="flex-1 overflow-y-auto p-4 space-y-2.5">
                            {paletteTab === 'SCRIPTS' ? (
                                PRECONFIGURED_SCRIPTURES.map((scr) => (
                                    <div
                                        key={scr.id}
                                        className="bg-[#040407] border border-white/10 rounded p-3 flex flex-wrap items-center justify-between gap-3 hover:border-gold/40"
                                    >
                                        <div className="space-y-1 min-w-0 flex-1">
                                            <div className="flex items-center gap-2">
                                                <span className="font-mono text-xs text-gold">{scr.id}</span>
                                                <span className="text-sm font-semibold text-white">{scr.title}</span>
                                                <span className="text-[11px] font-mono text-resolve">{scr.category}</span>
                                            </div>
                                            <p className="text-xs text-dim">{scr.description}</p>
                                            <code className="block text-[11px] font-mono text-white/90 bg-black/60 px-2.5 py-1.5 rounded border border-white/5 break-all">
                                                {scr.command}
                                            </code>
                                        </div>
                                        <div className="flex gap-2 shrink-0">
                                            <button
                                                type="button"
                                                onClick={() => {
                                                    setCommandInput(scr.command);
                                                    setPaletteOpen(false);
                                                }}
                                                className="px-3 py-1.5 rounded border border-white/15 text-xs text-white hover:border-gold"
                                            >
                                                Load
                                            </button>
                                            <button
                                                type="button"
                                                onClick={() => handleRunPreset(scr.command)}
                                                className="px-3 py-1.5 rounded bg-resolve text-black font-semibold text-xs hover:bg-resolve/90"
                                            >
                                                Execute
                                            </button>
                                        </div>
                                    </div>
                                ))
                            ) : (
                                <>
                                    <div className="flex items-center justify-between text-xs text-dim pb-1">
                                        <span>
                                            Showing index {startIndex.toLocaleString()} – {Math.min(TOTAL_COMMANDS, startIndex + PAGE_SIZE - 1).toLocaleString()} of {TOTAL_COMMANDS.toLocaleString()}
                                        </span>
                                        <div className="flex gap-2">
                                            <button
                                                type="button"
                                                disabled={startIndex <= 1}
                                                onClick={() => setStartIndex((s) => Math.max(1, s - PAGE_SIZE))}
                                                className="px-2.5 py-1 rounded border border-white/15 text-white disabled:opacity-40"
                                            >
                                                Prev 25
                                            </button>
                                            <button
                                                type="button"
                                                disabled={startIndex + PAGE_SIZE > TOTAL_COMMANDS}
                                                onClick={() => setStartIndex((s) => Math.min(TOTAL_COMMANDS - PAGE_SIZE + 1, s + PAGE_SIZE))}
                                                className="px-2.5 py-1 rounded border border-white/15 text-white disabled:opacity-40"
                                            >
                                                Next 25
                                            </button>
                                        </div>
                                    </div>
                                    {visibleCommands.map((cmd) => (
                                        <div
                                            key={cmd.code}
                                            className="bg-[#040407] border border-white/10 rounded px-3 py-2 flex flex-wrap items-center justify-between gap-2 text-xs font-mono hover:border-gold/40"
                                        >
                                            <div className="min-w-0 flex-1">
                                                <span className="text-gold mr-2">{cmd.code}</span>
                                                <span className="text-resolve mr-2">[{cmd.category}]</span>
                                                <span className="text-white/90 break-all">{cmd.prompt}</span>
                                            </div>
                                            <div className="flex gap-1.5 shrink-0">
                                                <button
                                                    type="button"
                                                    onClick={() => {
                                                        setCommandInput(cmd.prompt);
                                                        setPaletteOpen(false);
                                                    }}
                                                    className="px-2.5 py-1 rounded border border-white/15 text-white hover:border-gold"
                                                >
                                                    Load
                                                </button>
                                                <button
                                                    type="button"
                                                    onClick={() => handleRunPreset(cmd.prompt)}
                                                    className="px-2.5 py-1 rounded bg-gold text-black font-semibold hover:bg-gold/90"
                                                >
                                                    Run
                                                </button>
                                            </div>
                                        </div>
                                    ))}
                                </>
                            )}
                        </div>
                    </div>
                </div>
            )}
        </>
    );
};

export default Terminal;
