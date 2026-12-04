import React, { useState, useEffect, useRef } from 'react';
import {
    HardDrive,
    Cpu,
    MemoryStick,
    Monitor,
    FolderTree,
    Settings,
    Wrench,
    ExternalLink,
    Upload,
    Volume2,
    RefreshCw,
    X,
    Link2,
    FileCode2,
    Play
} from 'lucide-react';
import { HardwareTelemetry, SystemSettings, TokenType } from '../types';
import { MainViewMode } from './Header';
import { audioService } from '../services/audioService';

interface ArtifactsSchemaPayload {
    schemaVersion: string;
    directories: Record<string, string[]>;
    routingParameters: {
        param: string;
        type: string;
        values: string[];
        description: string;
    }[];
    apiEndpoints: string[];
    schemas: Record<string, unknown>;
}

interface SystemMatrixLabProps {
    telemetry: HardwareTelemetry | null;
    schemaData: ArtifactsSchemaPayload | null;
    settings: SystemSettings;
    activeView: MainViewMode;
    activeToken: TokenType;
    onUpdateSettings: (next: Partial<SystemSettings>) => void;
    onRefreshTelemetry: () => void;
    onNavigateRoute: (view: MainViewMode, token?: TokenType) => void;
    onEmitEmulatorNode: (symbol: TokenType, amount: number, digest: string) => void;
    onAddLog: (msg: string, type?: 'info' | 'success' | 'warning' | 'error') => void;
}

function formatBytes(bytes: number): string {
    if (!Number.isFinite(bytes) || bytes <= 0) return '0 B';
    const units = ['B', 'KB', 'MB', 'GB', 'TB'];
    const idx = Math.min(units.length - 1, Math.floor(Math.log(bytes) / Math.log(1024)));
    return `${(bytes / Math.pow(1024, idx)).toFixed(2)} ${units[idx]}`;
}

const DEV_BOOTSTRAP_LINKS = [
    { label: 'Ethereum JSON-RPC Docs', href: 'https://ethereum.org/en/developers/docs/apis/json-rpc/', group: 'Protocol' },
    { label: 'Mempool.space REST API', href: 'https://mempool.space/docs/api/rest', group: 'Bitcoin' },
    { label: 'Google DNS-over-HTTPS (DoH)', href: 'https://developers.google.com/speed/public-dns/docs/doh/json', group: 'DNS' },
    { label: 'W3C WebCrypto SHA-256 Spec', href: 'https://developer.mozilla.org/en-US/docs/Web/API/SubtleCrypto/digest', group: 'Crypto' },
    { label: 'Vite Production Build Docs', href: 'https://vite.dev/guide/build.html', group: 'Bootstrap' },
    { label: 'Node.js v22 TypeScript Docs', href: 'https://nodejs.org/api/typescript.html', group: 'Runtime' },
    { label: 'CoinGecko Simple Price API', href: 'https://docs.coingecko.com/reference/simple-price', group: 'Market' },
    { label: 'W3C Web App Manifest', href: 'https://developer.mozilla.org/en-US/docs/Web/Manifest', group: 'Open Web' }
];

const SystemMatrixLab: React.FC<SystemMatrixLabProps> = ({
    telemetry,
    schemaData,
    settings,
    activeView,
    activeToken,
    onUpdateSettings,
    onRefreshTelemetry,
    onNavigateRoute,
    onEmitEmulatorNode,
    onAddLog
}) => {
    const [tab, setTab] = useState<'HARDWARE' | 'SCHEMA' | 'EMULATOR' | 'SETTINGS'>('HARDWARE');
    const [gpuInfo, setGpuInfo] = useState<{ vendor: string; renderer: string; concurrency: number; deviceMemory: string }>({
        vendor: 'Detecting WebGL...',
        renderer: 'Probing GPU Adapter...',
        concurrency: navigator.hardwareConcurrency || 4,
        deviceMemory: (navigator as any).deviceMemory ? `${(navigator as any).deviceMemory} GB` : 'Browser Protected'
    });

    // Routing Parameters State
    const [paramView, setParamView] = useState<MainViewMode>(activeView);
    const [paramToken, setParamToken] = useState<TokenType>(activeToken);
    const [paramTab, setParamTab] = useState('telemetry');
    const [paramCmd, setParamCmd] = useState('CMD-000001');

    // Real-Time SHA-256 Protocol Emulator State
    const [emuInput, setEmuInput] = useState('PLEXUS::EMULATOR::BLOCK_PAYLOAD_V4');
    const [emuAmount, setEmuAmount] = useState('1.25');
    const [emuDigest, setEmuDigest] = useState('');
    const [emuRunning, setEmuRunning] = useState(false);

    // Drop Box & Pop Box State
    const [droppedJson, setDroppedJson] = useState<string>('');
    const [popModalOpen, setPopModalOpen] = useState(false);

    // Media Canvas Visualizer
    const canvasRef = useRef<HTMLCanvasElement | null>(null);

    // Detect Real GPU via WebGL
    useEffect(() => {
        try {
            const canvas = document.createElement('canvas');
            const gl = (canvas.getContext('webgl') || canvas.getContext('experimental-webgl')) as WebGLRenderingContext | null;
            if (gl) {
                const dbg = gl.getExtension('WEBGL_debug_renderer_info');
                const vendor = dbg ? gl.getParameter(dbg.UNMASKED_VENDOR_WEBGL) : gl.getParameter(gl.VENDOR);
                const renderer = dbg ? gl.getParameter(dbg.UNMASKED_RENDERER_WEBGL) : gl.getParameter(gl.RENDERER);
                setGpuInfo({
                    vendor: String(vendor || 'WebGL Standard Vendor'),
                    renderer: String(renderer || 'WebGL Hardware Renderer'),
                    concurrency: navigator.hardwareConcurrency || 4,
                    deviceMemory: (navigator as any).deviceMemory ? `${(navigator as any).deviceMemory} GB` : 'Standard Web Sandbox'
                });
            }
        } catch {
            setGpuInfo((prev) => ({ ...prev, renderer: 'Software / Headless GL' }));
        }
    }, []);

    // Live Real SHA-256 Computation whenever emuInput changes
    useEffect(() => {
        let cancelled = false;
        const compute = async () => {
            const buf = await window.crypto.subtle.digest('SHA-256', new TextEncoder().encode(emuInput));
            const hex = Array.from(new Uint8Array(buf))
                .map((b) => b.toString(16).padStart(2, '0'))
                .join('');
            if (!cancelled) setEmuDigest(hex);
        };
        compute();
        return () => {
            cancelled = true;
        };
    }, [emuInput]);

    // Real-time deterministic harmonic canvas driven by telemetry load & digest bytes
    useEffect(() => {
        const canvas = canvasRef.current;
        if (!canvas) return;
        const ctx = canvas.getContext('2d');
        if (!ctx) return;
        let raf = 0;
        let phase = 0;

        const draw = () => {
            const w = canvas.width;
            const h = canvas.height;
            ctx.fillStyle = '#040407';
            ctx.fillRect(0, 0, w, h);

            // Grid
            ctx.strokeStyle = 'rgba(212, 175, 55, 0.08)';
            ctx.lineWidth = 1;
            for (let x = 0; x < w; x += 24) {
                ctx.beginPath();
                ctx.moveTo(x, 0);
                ctx.lineTo(x, h);
                ctx.stroke();
            }

            const loadFactor = Math.max(0.4, Math.min(2.5, (telemetry?.cpu.loadAvg[0] || 0.5) + 0.5));
            ctx.strokeStyle = settings.renderQuality === 'ultra' ? '#10b981' : '#D4AF37';
            ctx.lineWidth = 1.75;
            ctx.beginPath();
            for (let x = 0; x < w; x++) {
                const byteVal = emuDigest.length >= 2 ? parseInt(emuDigest.slice((x % 30) * 2, (x % 30) * 2 + 2) || '80', 16) / 255 : 0.5;
                const y =
                    h / 2 +
                    Math.sin(x * 0.04 * loadFactor + phase) * (h * 0.24) +
                    Math.cos(x * 0.09 - phase * 1.4) * (h * 0.1 * byteVal);
                if (x === 0) ctx.moveTo(x, y);
                else ctx.lineTo(x, y);
            }
            ctx.stroke();
            phase += 0.05;
            raf = requestAnimationFrame(draw);
        };
        raf = requestAnimationFrame(draw);
        return () => cancelAnimationFrame(raf);
    }, [telemetry, emuDigest, settings.renderQuality]);

    const applyUrlParams = () => {
        const params = new URLSearchParams(window.location.search);
        params.set('view', paramView);
        params.set('token', paramToken);
        params.set('tab', paramTab);
        params.set('cmd', paramCmd);
        const nextUrl = `${window.location.pathname}?${params.toString()}`;
        window.history.pushState({}, '', nextUrl);
        onAddLog(`ROUTING SYNC :: ${nextUrl}`, 'info');
        onNavigateRoute(paramView, paramToken);
    };

    const runEmulatorDispatch = async () => {
        setEmuRunning(true);
        try {
            const payloadText = `${emuInput}::${Date.now()}`;
            const buf = await window.crypto.subtle.digest('SHA-256', new TextEncoder().encode(payloadText));
            const hex = Array.from(new Uint8Array(buf))
                .map((b) => b.toString(16).padStart(2, '0'))
                .join('');
            setEmuDigest(hex);
            onEmitEmulatorNode(paramToken, Math.max(0.01, Number(emuAmount) || 0.25), hex);
            if (settings.audioEnabled) audioService.emitCreation('resolve');
        } finally {
            setEmuRunning(false);
        }
    };

    const handleFileDrop = async (e: React.DragEvent<HTMLDivElement>) => {
        e.preventDefault();
        const file = e.dataTransfer.files?.[0];
        if (!file) return;
        const content = await file.text();
        setDroppedJson(content.slice(0, 8000));
        onAddLog(`DROP BOX :: LOADED ARTIFACT [${file.name}] (${file.size} bytes)`, 'success');
    };

    return (
        <div className="h-full overflow-y-auto bg-[#020204] text-white p-5 space-y-5 scrollbar-thin scrollbar-thumb-[#333]">
            {/* Header */}
            <div className="flex flex-wrap items-center justify-between gap-4 border-b border-gold/25 pb-4">
                <div>
                    <h2 className="font-mythic text-xl text-gold tracking-wider">
                        SYSTEM MATRIX, HARDWARE TELEMETRY &amp; ARTIFACT COMPILER
                    </h2>
                    <p className="text-xs text-dim mt-0.5">
                        Real OS CPU/RAM/Drive/WebGL GPU telemetry, workspace directories, URL routing parameters, real SHA-256 protocol emulator, and dev bootstraps.
                    </p>
                </div>

                <div className="flex items-center gap-2">
                    <button
                        onClick={onRefreshTelemetry}
                        className="px-3 py-1.5 rounded bg-[#0c0d14] border border-white/15 text-xs text-white hover:border-gold flex items-center gap-1.5 transition-colors"
                    >
                        <RefreshCw className="w-3.5 h-3.5 text-gold" />
                        Refresh Hardware
                    </button>
                    <button
                        onClick={() => setPopModalOpen(true)}
                        className="px-3 py-1.5 rounded bg-gold text-black text-xs font-semibold hover:bg-gold/90 transition-colors"
                    >
                        Runtime Pop-Box
                    </button>
                </div>
            </div>

            {/* Sub-Tabs */}
            <div className="flex flex-wrap gap-2">
                {[
                    { id: 'HARDWARE', label: 'Drives, RAM, CPU & GPU', icon: Cpu },
                    { id: 'SCHEMA', label: 'Artifacts Schema, Dirs & Routes', icon: FolderTree },
                    { id: 'EMULATOR', label: 'Real-Time Emulators, Media & Links', icon: Wrench },
                    { id: 'SETTINGS', label: 'Basic & Advanced Settings + Drop Box', icon: Settings }
                ].map((item) => {
                    const Icon = item.icon;
                    const active = tab === item.id;
                    return (
                        <button
                            key={item.id}
                            onClick={() => setTab(item.id as typeof tab)}
                            className={`px-3.5 py-2 rounded text-xs font-semibold border flex items-center gap-2 transition-colors ${
                                active
                                    ? 'bg-gold text-black border-gold'
                                    : 'bg-[#0a0a0f] text-dim border-white/10 hover:text-white'
                            }`}
                        >
                            <Icon className="w-3.5 h-3.5" />
                            {item.label}
                        </button>
                    );
                })}
            </div>

            {/* TAB 1: REAL HARDWARE TELEMETRY */}
            {tab === 'HARDWARE' && (
                <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-4 gap-4">
                    <div className="bg-[#08080c] border border-white/15 rounded-lg p-4 space-y-2">
                        <div className="flex items-center justify-between text-gold">
                            <span className="text-xs font-semibold">CPU Architecture</span>
                            <Cpu className="w-4 h-4" />
                        </div>
                        <div className="text-sm font-mono font-semibold text-white truncate" title={telemetry?.cpu.model}>
                            {telemetry?.cpu.model || 'Probing Host CPU...'}
                        </div>
                        <div className="text-xs font-mono text-dim space-y-1">
                            <div>Host Cores: {telemetry?.cpu.cores ?? '-'} | Browser Threads: {gpuInfo.concurrency}</div>
                            <div>Load Avg (1/5/15m): {telemetry?.cpu.loadAvg.join(' / ') || '0 / 0 / 0'}</div>
                            <div>Arch: {telemetry?.arch || '-'} · {telemetry?.nodeVersion || ''}</div>
                        </div>
                    </div>

                    <div className="bg-[#08080c] border border-white/15 rounded-lg p-4 space-y-2">
                        <div className="flex items-center justify-between text-resolve">
                            <span className="text-xs font-semibold">System RAM</span>
                            <MemoryStick className="w-4 h-4" />
                        </div>
                        <div className="text-lg font-mono font-bold tabular-nums text-white">
                            {telemetry ? `${formatBytes(telemetry.ram.usedBytes)} / ${formatBytes(telemetry.ram.totalBytes)}` : 'Reading RAM...'}
                        </div>
                        <div className="text-xs font-mono text-dim space-y-1">
                            <div>Free Memory: {telemetry ? formatBytes(telemetry.ram.freeBytes) : '-'}</div>
                            <div>Node Process RSS: {telemetry ? formatBytes(telemetry.ram.processRssBytes) : '-'}</div>
                            <div>Client Memory: {gpuInfo.deviceMemory}</div>
                        </div>
                    </div>

                    <div className="bg-[#08080c] border border-white/15 rounded-lg p-4 space-y-2">
                        <div className="flex items-center justify-between text-triumph">
                            <span className="text-xs font-semibold">WebGL GPU Adapter</span>
                            <Monitor className="w-4 h-4" />
                        </div>
                        <div className="text-xs font-mono font-semibold text-white break-words">
                            {gpuInfo.renderer}
                        </div>
                        <div className="text-xs font-mono text-dim space-y-1">
                            <div>Vendor: {gpuInfo.vendor}</div>
                            <div>Quality Mode: {settings.renderQuality.toUpperCase()}</div>
                            <div>Uptime: {telemetry ? `${Math.floor(telemetry.uptimeSeconds / 60)}m ${telemetry.uptimeSeconds % 60}s` : '-'}</div>
                        </div>
                    </div>

                    <div className="bg-[#08080c] border border-white/15 rounded-lg p-4 space-y-2">
                        <div className="flex items-center justify-between text-gold">
                            <span className="text-xs font-semibold">Mounted Drives</span>
                            <HardDrive className="w-4 h-4" />
                        </div>
                        <div className="space-y-2">
                            {(telemetry?.drives || []).map((drv) => {
                                const usedPct = drv.totalBytes > 0 ? Math.round((drv.usedBytes / drv.totalBytes) * 100) : 0;
                                return (
                                    <div key={drv.mount} className="text-xs font-mono bg-[#040407] p-2 rounded border border-white/10">
                                        <div className="text-white truncate" title={drv.mount}>{drv.mount}</div>
                                        <div className="text-dim mt-0.5">
                                            {formatBytes(drv.usedBytes)} / {formatBytes(drv.totalBytes)} ({usedPct}%)
                                        </div>
                                        <div className="w-full h-1.5 bg-white/10 rounded mt-1 overflow-hidden">
                                            <div className="h-full bg-gold" style={{ width: `${Math.min(100, usedPct)}%` }} />
                                        </div>
                                    </div>
                                );
                            })}
                        </div>
                    </div>
                </div>
            )}

            {/* TAB 2: ARTIFACTS SCHEMA, DIRECTORIES & ROUTING PARAMETERS */}
            {tab === 'SCHEMA' && (
                <div className="grid grid-cols-1 xl:grid-cols-12 gap-5">
                    {/* Workspace Directories Tree */}
                    <div className="xl:col-span-5 bg-[#08080c] border border-white/15 rounded-lg p-4 space-y-3">
                        <div className="flex items-center justify-between border-b border-white/10 pb-2">
                            <h3 className="text-sm font-semibold text-white flex items-center gap-2">
                                <FolderTree className="w-4 h-4 text-gold" />
                                Live Workspace Directories
                            </h3>
                            <span className="text-[11px] font-mono text-dim">{schemaData?.schemaVersion || 'loading...'}</span>
                        </div>

                        <div className="space-y-2.5 max-h-[340px] overflow-y-auto font-mono text-xs">
                            {schemaData &&
                                (Object.entries(schemaData.directories) as [string, string[]][]).map(([dirName, files]) => (
                                    <div key={dirName} className="bg-[#040407] border border-white/10 rounded p-2.5">
                                        <div className="text-gold font-semibold mb-1">/{dirName}</div>
                                        <div className="flex flex-wrap gap-1.5 text-[11px] text-dim">
                                            {files.map((f) => (
                                                <span key={f} className="px-1.5 py-0.5 bg-white/5 rounded text-white/80">
                                                    {f}
                                                </span>
                                            ))}
                                        </div>
                                    </div>
                                ))}
                        </div>
                    </div>

                    {/* URL Routing Parameters + JSON Schema */}
                    <div className="xl:col-span-7 space-y-4">
                        <div className="bg-[#08080c] border border-gold/25 rounded-lg p-4 space-y-3">
                            <div className="flex items-center justify-between border-b border-white/10 pb-2">
                                <h3 className="text-sm font-semibold text-white flex items-center gap-2">
                                    <Link2 className="w-4 h-4 text-resolve" />
                                    URL Routing Parameters Synchronizer
                                </h3>
                                <span className="text-[11px] font-mono text-dim">history.pushState</span>
                            </div>

                            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs">
                                <div>
                                    <label className="block text-[11px] text-dim mb-1">?view=</label>
                                    <select
                                        value={paramView}
                                        onChange={(e) => setParamView(e.target.value as MainViewMode)}
                                        className="w-full bg-[#030305] border border-white/15 rounded px-2.5 py-1.5 font-mono text-white"
                                    >
                                        {['DIRECTORY', 'TRANSFER', 'TOKEN_FORGE', 'ORIGIN_IP', 'SYS_MATRIX', 'ETHER', 'EVOLUTION', 'ARMOR', 'SHIELD', 'ARCHWAVE', 'WAIVER'].map((v) => (
                                            <option key={v} value={v}>{v}</option>
                                        ))}
                                    </select>
                                </div>
                                <div>
                                    <label className="block text-[11px] text-dim mb-1">&amp;token=</label>
                                    <select
                                        value={paramToken}
                                        onChange={(e) => setParamToken(e.target.value as TokenType)}
                                        className="w-full bg-[#030305] border border-white/15 rounded px-2.5 py-1.5 font-mono text-white"
                                    >
                                        {['BTC', 'ETH', 'USDC', 'PDX'].map((t) => (
                                            <option key={t} value={t}>{t}</option>
                                        ))}
                                    </select>
                                </div>
                                <div>
                                    <label className="block text-[11px] text-dim mb-1">&amp;tab=</label>
                                    <input
                                        type="text"
                                        value={paramTab}
                                        onChange={(e) => setParamTab(e.target.value)}
                                        className="w-full bg-[#030305] border border-white/15 rounded px-2.5 py-1.5 font-mono text-white"
                                    />
                                </div>
                                <div>
                                    <label className="block text-[11px] text-dim mb-1">&amp;cmd=</label>
                                    <input
                                        type="text"
                                        value={paramCmd}
                                        onChange={(e) => setParamCmd(e.target.value)}
                                        className="w-full bg-[#030305] border border-white/15 rounded px-2.5 py-1.5 font-mono text-white"
                                    />
                                </div>
                            </div>

                            <button
                                onClick={applyUrlParams}
                                className="px-4 py-2 bg-resolve text-black text-xs font-semibold rounded hover:bg-resolve/90 transition-colors"
                            >
                                Apply Route Parameters &amp; Navigate
                            </button>
                        </div>

                        <div className="bg-[#08080c] border border-white/15 rounded-lg p-4 space-y-2">
                            <h3 className="text-xs font-semibold text-gold flex items-center gap-2">
                                <FileCode2 className="w-4 h-4" />
                                Artifacts JSON Schema &amp; Live API Contract
                            </h3>
                            <pre className="text-[11px] font-mono text-resolve bg-[#040407] border border-white/10 rounded p-3 max-h-56 overflow-auto">
                                {JSON.stringify(schemaData?.schemas || {}, null, 2)}
                            </pre>
                        </div>
                    </div>
                </div>
            )}

            {/* TAB 3: REAL-TIME PROTOCOL EMULATORS, CONTENT/MEDIA & DEV BOOTSTRAPS */}
            {tab === 'EMULATOR' && (
                <div className="grid grid-cols-1 xl:grid-cols-12 gap-5">
                    <div className="xl:col-span-6 bg-[#08080c] border border-gold/20 rounded-lg p-4 space-y-3.5">
                        <div className="flex items-center justify-between border-b border-white/10 pb-2">
                            <h3 className="text-sm font-semibold text-white">Real-Time SHA-256 Protocol &amp; Mempool Emulator</h3>
                            <span className="text-[11px] font-mono text-resolve">Zero Synthetic Noise</span>
                        </div>

                        <div className="grid grid-cols-3 gap-3">
                            <div className="col-span-2">
                                <label className="block text-[11px] text-dim mb-1">Raw Transaction / Block Payload</label>
                                <input
                                    type="text"
                                    value={emuInput}
                                    onChange={(e) => setEmuInput(e.target.value)}
                                    className="w-full bg-[#030305] border border-white/15 rounded px-3 py-1.5 text-xs font-mono text-white focus:border-gold focus:outline-none"
                                />
                            </div>
                            <div>
                                <label className="block text-[11px] text-dim mb-1">Value ({activeToken})</label>
                                <input
                                    type="number"
                                    step="0.01"
                                    value={emuAmount}
                                    onChange={(e) => setEmuAmount(e.target.value)}
                                    className="w-full bg-[#030305] border border-white/15 rounded px-3 py-1.5 text-xs font-mono text-white focus:border-gold focus:outline-none"
                                />
                            </div>
                        </div>

                        <div className="bg-[#040407] border border-white/10 rounded p-3 font-mono text-xs space-y-1">
                            <div className="text-[11px] text-dim">Live WebCrypto SHA-256 Digest</div>
                            <div className="text-gold break-all">{emuDigest || 'Computing...'}</div>
                        </div>

                        <div className="flex flex-wrap gap-2">
                            <button
                                onClick={runEmulatorDispatch}
                                disabled={emuRunning}
                                className="px-4 py-2 bg-gold text-black text-xs font-semibold rounded hover:bg-gold/90 flex items-center gap-1.5 transition-colors"
                            >
                                <Play className="w-3.5 h-3.5" />
                                Emit Real SHA-256 Mempool Packet
                            </button>
                            <button
                                onClick={() => audioService.emitEvolution(true)}
                                className="px-3.5 py-2 bg-[#11131c] border border-white/15 text-xs text-white rounded hover:border-gold flex items-center gap-1.5 transition-colors"
                            >
                                <Volume2 className="w-3.5 h-3.5 text-resolve" />
                                Test WebAudio Harmonic Media
                            </button>
                        </div>

                        <div>
                            <div className="text-[11px] text-dim mb-1">Real-Time Harmonic Media &amp; Entropy Waveform Canvas</div>
                            <canvas
                                ref={canvasRef}
                                width={520}
                                height={110}
                                className="w-full h-[110px] rounded border border-white/10"
                            />
                        </div>
                    </div>

                    {/* Connected <a> href Dev Bootstraps & Elemental Protocol Links */}
                    <div className="xl:col-span-6 bg-[#08080c] border border-white/15 rounded-lg p-4 space-y-3">
                        <div className="flex items-center justify-between border-b border-white/10 pb-2">
                            <h3 className="text-sm font-semibold text-white">Connected Dev Bootstraps &amp; Protocol Documentation</h3>
                            <span className="text-[11px] font-mono text-dim">&lt;a href&gt; Live Links</span>
                        </div>

                        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                            {DEV_BOOTSTRAP_LINKS.map((lnk) => (
                                <a
                                    key={lnk.href}
                                    href={lnk.href}
                                    target="_blank"
                                    rel="noopener noreferrer"
                                    className="bg-[#040407] border border-white/10 rounded p-3 hover:border-gold/50 transition-colors flex items-center justify-between gap-2 group"
                                >
                                    <div className="min-w-0">
                                        <div className="text-xs font-semibold text-white group-hover:text-gold truncate">
                                            {lnk.label}
                                        </div>
                                        <div className="text-[10px] font-mono text-dim truncate">{lnk.group} · {lnk.href}</div>
                                    </div>
                                    <ExternalLink className="w-3.5 h-3.5 text-dim group-hover:text-gold shrink-0" />
                                </a>
                            ))}
                        </div>
                    </div>
                </div>
            )}

            {/* TAB 4: BASIC & ADVANCED SETTINGS + ARTIFACT DROP BOX */}
            {tab === 'SETTINGS' && (
                <div className="grid grid-cols-1 xl:grid-cols-12 gap-5">
                    <div className="xl:col-span-6 bg-[#08080c] border border-white/15 rounded-lg p-4 space-y-4">
                        <h3 className="text-sm font-semibold text-white border-b border-white/10 pb-2">
                            Basic &amp; Advanced Compile/Runtime Settings
                        </h3>

                        <div className="space-y-3 text-xs">
                            <label className="flex items-center justify-between p-2.5 rounded bg-[#040407] border border-white/10 cursor-pointer">
                                <span>WebAudio Synth Feedback</span>
                                <input
                                    type="checkbox"
                                    checked={settings.audioEnabled}
                                    onChange={(e) => onUpdateSettings({ audioEnabled: e.target.checked })}
                                    className="accent-[#D4AF37]"
                                />
                            </label>

                            <label className="flex items-center justify-between p-2.5 rounded bg-[#040407] border border-white/10 cursor-pointer">
                                <span>Auto-Sync URL Routing Parameters (?view=&amp;token=)</span>
                                <input
                                    type="checkbox"
                                    checked={settings.autoSyncUrlParams}
                                    onChange={(e) => onUpdateSettings({ autoSyncUrlParams: e.target.checked })}
                                    className="accent-[#D4AF37]"
                                />
                            </label>

                            <label className="flex items-center justify-between p-2.5 rounded bg-[#040407] border border-white/10 cursor-pointer">
                                <span>Advanced Hardware Telemetry Diagnostics</span>
                                <input
                                    type="checkbox"
                                    checked={settings.advancedTelemetry}
                                    onChange={(e) => onUpdateSettings({ advancedTelemetry: e.target.checked })}
                                    className="accent-[#D4AF37]"
                                />
                            </label>

                            <div className="p-2.5 rounded bg-[#040407] border border-white/10">
                                <div className="flex justify-between mb-1">
                                    <span>Dashboard Poll Interval</span>
                                    <span className="font-mono text-gold">{settings.pollIntervalMs} ms</span>
                                </div>
                                <input
                                    type="range"
                                    min="2000"
                                    max="15000"
                                    step="1000"
                                    value={settings.pollIntervalMs}
                                    onChange={(e) => onUpdateSettings({ pollIntervalMs: Number(e.target.value) })}
                                    className="w-full accent-[#D4AF37]"
                                />
                            </div>

                            <div className="p-2.5 rounded bg-[#040407] border border-white/10">
                                <div className="flex justify-between mb-1">
                                    <span>Chamber WebCrypto Hash Lanes</span>
                                    <span className="font-mono text-gold">{settings.chamberThreads} lanes</span>
                                </div>
                                <input
                                    type="range"
                                    min="1"
                                    max="8"
                                    step="1"
                                    value={settings.chamberThreads}
                                    onChange={(e) => onUpdateSettings({ chamberThreads: Number(e.target.value) })}
                                    className="w-full accent-[#D4AF37]"
                                />
                            </div>

                            <div className="p-2.5 rounded bg-[#040407] border border-white/10 flex items-center justify-between">
                                <span>Visual Render Quality</span>
                                <select
                                    value={settings.renderQuality}
                                    onChange={(e) => onUpdateSettings({ renderQuality: e.target.value as 'standard' | 'ultra' })}
                                    className="bg-[#0a0a0f] border border-white/15 rounded px-2.5 py-1 font-mono text-white"
                                >
                                    <option value="ultra">Ultra</option>
                                    <option value="standard">Standard</option>
                                </select>
                            </div>
                        </div>
                    </div>

                    {/* Drop Box for JSON Schemas / Scriptures */}
                    <div
                        onDragOver={(e) => e.preventDefault()}
                        onDrop={handleFileDrop}
                        className="xl:col-span-6 bg-[#08080c] border border-dashed border-gold/40 rounded-lg p-4 flex flex-col justify-between space-y-3"
                    >
                        <div className="flex items-center justify-between">
                            <h3 className="text-sm font-semibold text-white flex items-center gap-2">
                                <Upload className="w-4 h-4 text-gold" />
                                Artifact Schema &amp; Scripture Drop Box
                            </h3>
                            <span className="text-[11px] font-mono text-dim">Drag JSON or Paste Below</span>
                        </div>

                        <textarea
                            rows={10}
                            placeholder="Drop any .json schema/manifest file here or paste JSON scripture payload..."
                            value={droppedJson}
                            onChange={(e) => setDroppedJson(e.target.value)}
                            className="w-full flex-1 bg-[#030305] border border-white/15 rounded p-3 text-xs font-mono text-resolve focus:border-gold focus:outline-none"
                        />

                        <div className="flex justify-between items-center text-[11px] text-dim">
                            <span>{droppedJson ? `${droppedJson.length} chars loaded in buffer` : 'Awaiting artifact drop'}</span>
                            <button
                                type="button"
                                onClick={() => setDroppedJson(JSON.stringify(schemaData?.schemas || {}, null, 2))}
                                className="px-3 py-1 rounded bg-[#141622] border border-white/15 text-white hover:border-gold"
                            >
                                Load Live Schema into Drop Box
                            </button>
                        </div>
                    </div>
                </div>
            )}

            {/* Pop-Box Runtime Diagnostic Modal */}
            {popModalOpen && (
                <div className="fixed inset-0 z-50 bg-black/80 backdrop-blur-sm flex items-center justify-center p-4">
                    <div className="bg-[#09090e] border border-gold/40 rounded-lg max-w-2xl w-full max-h-[85vh] flex flex-col shadow-2xl">
                        <div className="flex items-center justify-between px-4 py-3 border-b border-white/10">
                            <span className="font-mythic text-sm text-gold">RUNTIME HARDWARE &amp; ROUTE POP-BOX</span>
                            <button onClick={() => setPopModalOpen(false)} className="text-dim hover:text-white">
                                <X className="w-4 h-4" />
                            </button>
                        </div>
                        <pre className="p-4 text-xs font-mono text-resolve overflow-auto flex-1 bg-black/50">
                            {JSON.stringify({ telemetry, gpuInfo, settings, route: window.location.search || '(root)' }, null, 2)}
                        </pre>
                    </div>
                </div>
            )}
        </div>
    );
};

export default SystemMatrixLab;
