import React, { useEffect, useRef, useState } from 'react';
import {
    Shield,
    ShieldCheck,
    ShieldOff,
    Zap,
    Sparkles,
    Lock,
    Activity,
    CheckCircle2,
    AlertTriangle,
    Play,
    RefreshCw
} from 'lucide-react';
import { NitroShieldState, ShieldEvolutionStage, ShieldModuleId } from '../types';
import {
    SHIELD_EVOLUTION_STAGES,
    FirewallProbeResult,
    runFirewallSelfTestProbes
} from '../services/nitroShieldClient';

interface NitroVpnShieldProps {
    shield: NitroShieldState;
    pdxBalance: number;
    apiBaseUrl: string;
    onToggleShield: (enabled: boolean) => Promise<void>;
    onEvolveShield: (nextStage: ShieldEvolutionStage) => Promise<void>;
    onToggleModule: (moduleId: ShieldModuleId, enabled: boolean) => Promise<void>;
    onRechargeNitro: () => Promise<void>;
    onRefreshShieldStatus: () => Promise<void>;
    onAddLog: (msg: string, type?: 'info' | 'success' | 'warning' | 'error') => void;
}

export const ShieldGuardianArt: React.FC<{
    stage: ShieldEvolutionStage;
    enabled: boolean;
    size?: number;
}> = ({ stage, enabled, size = 160 }) => {
    const spec = SHIELD_EVOLUTION_STAGES[stage - 1] || SHIELD_EVOLUTION_STAGES[0];
    const primary = enabled ? spec.primaryColor : '#525866';
    const secondary = enabled ? spec.secondaryColor : '#363b47';
    const glowOpacity = enabled ? 0.5 : 0.12;

    return (
        <svg
            width={size}
            height={size}
            viewBox="0 0 180 180"
            fill="none"
            xmlns="http://www.w3.org/2000/svg"
            className="select-none transition-all duration-500"
            style={{
                filter: enabled ? `drop-shadow(0 0 18px ${primary}66)` : 'none'
            }}
        >
            <defs>
                <linearGradient id={`shieldGrad-${stage}-${size}`} x1="30" y1="20" x2="150" y2="160" gradientUnits="userSpaceOnUse">
                    <stop offset="0%" stopColor={primary} stopOpacity="0.92" />
                    <stop offset="100%" stopColor={secondary} stopOpacity="0.72" />
                </linearGradient>
                <radialGradient id={`coreGlow-${stage}-${size}`} cx="50%" cy="48%" r="50%">
                    <stop offset="0%" stopColor={primary} stopOpacity={glowOpacity} />
                    <stop offset="100%" stopColor={primary} stopOpacity="0" />
                </radialGradient>
            </defs>

            {/* Ambient Core Halo */}
            <circle cx="90" cy="92" r="76" fill={`url(#coreGlow-${stage}-${size})`} />

            {/* Stage 4 & 5 Cute Feathered Energy Wings */}
            {stage >= 4 && (
                <g opacity={enabled ? 0.92 : 0.3}>
                    <path
                        d="M42 74 C16 56, 12 88, 34 98 C18 104, 22 124, 46 116 Z"
                        fill={secondary}
                        fillOpacity="0.35"
                        stroke={primary}
                        strokeWidth="2"
                    />
                    <path
                        d="M138 74 C164 56, 168 88, 146 98 C162 104, 158 124, 134 116 Z"
                        fill={secondary}
                        fillOpacity="0.35"
                        stroke={primary}
                        strokeWidth="2"
                    />
                </g>
            )}

            {/* Stage 5 Quad Seraph Upper Wings */}
            {stage === 5 && (
                <g opacity={enabled ? 0.95 : 0.3}>
                    <path
                        d="M48 56 C24 22, 16 48, 38 68 Z"
                        fill="#ffd700"
                        fillOpacity="0.35"
                        stroke="#ffd700"
                        strokeWidth="2"
                    />
                    <path
                        d="M132 56 C156 22, 164 48, 142 68 Z"
                        fill="#ffd700"
                        fillOpacity="0.35"
                        stroke="#ffd700"
                        strokeWidth="2"
                    />
                </g>
            )}

            {/* Stage 2+ Cute Crystal Ear Fins / Fox Ears */}
            {stage >= 2 && (
                <g>
                    <path
                        d={stage >= 3 ? 'M54 52 L44 22 L72 44 Z' : 'M56 54 C46 34, 58 26, 70 46 Z'}
                        fill={primary}
                        fillOpacity="0.45"
                        stroke={primary}
                        strokeWidth="2.2"
                        strokeLinejoin="round"
                    />
                    <path
                        d={stage >= 3 ? 'M126 52 L136 22 L108 44 Z' : 'M124 54 C134 34, 122 26, 110 46 Z'}
                        fill={primary}
                        fillOpacity="0.45"
                        stroke={primary}
                        strokeWidth="2.2"
                        strokeLinejoin="round"
                    />
                </g>
            )}

            {/* Stage 3+ Twin Nitro Thruster Pods */}
            {stage >= 3 && (
                <g opacity={enabled ? 0.95 : 0.3}>
                    <rect x="40" y="114" width="12" height="22" rx="4" fill="#0c101b" stroke={secondary} strokeWidth="2" />
                    <rect x="128" y="114" width="12" height="22" rx="4" fill="#0c101b" stroke={secondary} strokeWidth="2" />
                    {enabled && (
                        <>
                            <path d="M42 136 L46 152 L50 136 Z" fill={primary} />
                            <path d="M130 136 L134 152 L138 136 Z" fill={primary} />
                        </>
                    )}
                </g>
            )}

            {/* Main Cute Rounded Shield Body */}
            <path
                d="M90 30 C118 30, 138 40, 140 62 C142 98, 126 132, 90 152 C54 132, 38 98, 40 62 C42 40, 62 30, 90 30 Z"
                fill="#090c14"
                stroke={`url(#shieldGrad-${stage}-${size})`}
                strokeWidth="4"
            />
            <path
                d="M90 39 C112 39, 128 47, 130 65 C132 95, 118 124, 90 141 C62 124, 48 95, 50 65 C52 47, 68 39, 90 39 Z"
                fill={primary}
                fillOpacity={enabled ? 0.12 : 0.04}
                stroke={secondary}
                strokeOpacity="0.45"
                strokeWidth="1.5"
            />

            {/* Crown Crest / Gem */}
            {stage >= 4 ? (
                <path
                    d="M78 32 L84 18 L90 26 L96 18 L102 32 Z"
                    fill="#ffd700"
                    stroke="#fff3b0"
                    strokeWidth="1.5"
                />
            ) : (
                <polygon points="90,22 97,32 90,42 83,32" fill={primary} stroke="#ffffff" strokeWidth="1.2" />
            )}

            {/* Cute Shield Face Expression */}
            {enabled ? (
                <g>
                    {/* Rosy Nitro Cheeks */}
                    <ellipse cx="64" cy="95" rx="6.5" ry="3.8" fill="#fb7185" fillOpacity="0.6" />
                    <ellipse cx="116" cy="95" rx="6.5" ry="3.8" fill="#fb7185" fillOpacity="0.6" />

                    {/* Happy Sparkling Eyes */}
                    <circle cx="72" cy="83" r="6.5" fill="#ffffff" />
                    <circle cx="108" cy="83" r="6.5" fill="#ffffff" />
                    <circle cx="73" cy="83" r="4" fill="#090c14" />
                    <circle cx="107" cy="83" r="4" fill="#090c14" />
                    <circle cx="75" cy="80.5" r="1.8" fill="#ffffff" />
                    <circle cx="109" cy="80.5" r="1.8" fill="#ffffff" />

                    {/* Cute Smile */}
                    <path
                        d="M83 95 Q90 102 97 95"
                        stroke="#ffffff"
                        strokeWidth="2.4"
                        strokeLinecap="round"
                        fill="none"
                    />
                </g>
            ) : (
                <g opacity="0.65">
                    {/* Standby Sleepy Eyes */}
                    <path d="M65 84 Q72 88 79 84" stroke="#9ca3af" strokeWidth="2.4" strokeLinecap="round" />
                    <path d="M101 84 Q108 88 115 84" stroke="#9ca3af" strokeWidth="2.4" strokeLinecap="round" />
                    <line x1="85" y1="96" x2="95" y2="96" stroke="#9ca3af" strokeWidth="2" strokeLinecap="round" />
                </g>
            )}

            {/* Chest Nitro Core Emblem */}
            <polygon
                points="90,108 97,118 90,128 83,118"
                fill={enabled ? primary : '#374151'}
                stroke="#ffffff"
                strokeOpacity={enabled ? 0.8 : 0.25}
                strokeWidth="1.2"
            />
        </svg>
    );
};

const NitroVpnShield: React.FC<NitroVpnShieldProps> = ({
    shield,
    pdxBalance,
    apiBaseUrl,
    onToggleShield,
    onEvolveShield,
    onToggleModule,
    onRechargeNitro,
    onRefreshShieldStatus,
    onAddLog
}) => {
    const canvasRef = useRef<HTMLCanvasElement | null>(null);
    const [busyAction, setBusyAction] = useState<string | null>(null);
    const [probeResults, setProbeResults] = useState<FirewallProbeResult[]>([]);
    const [runningProbe, setRunningProbe] = useState(false);

    const currentSpec = SHIELD_EVOLUTION_STAGES[shield.evolutionStage - 1] || SHIELD_EVOLUTION_STAGES[0];
    const nextSpec = shield.evolutionStage < 5 ? SHIELD_EVOLUTION_STAGES[shield.evolutionStage] : null;

    // Animated Nitro Energy Reactor Canvas
    useEffect(() => {
        const canvas = canvasRef.current;
        if (!canvas) return;
        const ctx = canvas.getContext('2d');
        if (!ctx) return;

        let raf = 0;
        let phase = 0;

        const render = () => {
            const w = canvas.width;
            const h = canvas.height;
            const cx = w / 2;
            const cy = h / 2;

            ctx.clearRect(0, 0, w, h);

            // Subtle radial backdrop
            const bgGrad = ctx.createRadialGradient(cx, cy, 10, cx, cy, w * 0.5);
            bgGrad.addColorStop(0, shield.enabled ? `${currentSpec.primaryColor}22` : 'rgba(100,116,139,0.06)');
            bgGrad.addColorStop(1, 'rgba(4,4,8,0)');
            ctx.fillStyle = bgGrad;
            ctx.fillRect(0, 0, w, h);

            const ringCount = 1 + shield.evolutionStage;
            const speed = shield.enabled ? 0.025 * (1 + shield.evolutionStage * 0.25) : 0.004;

            for (let i = 0; i < ringCount; i++) {
                const radius = 56 + i * 17;
                ctx.save();
                ctx.translate(cx, cy);
                ctx.rotate(phase * (i % 2 === 0 ? 1 : -1) * (1 + i * 0.15));

                ctx.strokeStyle = shield.enabled ? currentSpec.primaryColor : '#3b4252';
                ctx.globalAlpha = shield.enabled ? 0.48 - i * 0.06 : 0.15;
                ctx.lineWidth = i === 0 ? 2 : 1.25;
                ctx.setLineDash(i % 2 === 0 ? [12, 8] : [4, 6]);

                ctx.beginPath();
                ctx.arc(0, 0, radius, 0, Math.PI * 2);
                ctx.stroke();

                // Orbital energy spark nodes when active
                if (shield.enabled) {
                    const nodeCount = 2 + shield.evolutionStage;
                    for (let n = 0; n < nodeCount; n++) {
                        const angle = (Math.PI * 2 * n) / nodeCount;
                        const nx = Math.cos(angle) * radius;
                        const ny = Math.sin(angle) * radius;
                        ctx.fillStyle = i % 2 === 0 ? currentSpec.secondaryColor : '#ffffff';
                        ctx.globalAlpha = 0.85;
                        ctx.beginPath();
                        ctx.arc(nx, ny, 2.4, 0, Math.PI * 2);
                        ctx.fill();
                    }
                }
                ctx.restore();
            }

            phase += speed;
            raf = requestAnimationFrame(render);
        };

        raf = requestAnimationFrame(render);
        return () => cancelAnimationFrame(raf);
    }, [shield.enabled, shield.evolutionStage, currentSpec.primaryColor, currentSpec.secondaryColor]);

    const handleMasterToggle = async () => {
        setBusyAction('toggle');
        try {
            await onToggleShield(!shield.enabled);
        } finally {
            setBusyAction(null);
        }
    };

    const handleEvolve = async () => {
        if (!nextSpec) return;
        setBusyAction('evolve');
        try {
            await onEvolveShield(nextSpec.stage);
        } finally {
            setBusyAction(null);
        }
    };

    const handleRecharge = async () => {
        setBusyAction('recharge');
        try {
            await onRechargeNitro();
        } finally {
            setBusyAction(null);
        }
    };

    const handleRunProbes = async () => {
        setRunningProbe(true);
        try {
            const rateMod = shield.modules.find((m) => m.id === 'rate_damper');
            const includeRate = Boolean(rateMod && rateMod.unlockStage <= shield.evolutionStage && rateMod.enabled);
            const results = await runFirewallSelfTestProbes(apiBaseUrl, includeRate);
            setProbeResults(results);
            await onRefreshShieldStatus();
            const blockedHits = results.filter((r) => r.outcome === 'BLOCKED' || r.outcome === 'THROTTLED').length;
            onAddLog(
                `NITRO FIREWALL PROBE :: ${results.length} tests executed (${blockedHits} threat vectors intercepted)`,
                blockedHits > 0 ? 'success' : 'warning'
            );
        } finally {
            setRunningProbe(false);
        }
    };

    return (
        <div className="h-full overflow-y-auto bg-[#020204] text-white p-5 space-y-5 scrollbar-thin scrollbar-thumb-[#333]">
            {/* Master Top Control Bar with Single On/Off VPN Shield Switch */}
            <div className="bg-[#08090f] border border-white/15 rounded-lg p-5 flex flex-wrap items-center justify-between gap-5">
                <div className="space-y-1.5 min-w-0">
                    <div className="flex items-center gap-2.5">
                        {shield.enabled ? (
                            <ShieldCheck className="w-5 h-5 shrink-0" style={{ color: currentSpec.primaryColor }} />
                        ) : (
                            <ShieldOff className="w-5 h-5 text-dim shrink-0" />
                        )}
                        <h2 className="font-mythic text-xl tracking-wider text-white">
                            NITRO ENERGY VPN SHIELD &amp; FIREWALL
                        </h2>
                    </div>
                    <p className="text-xs text-dim">
                        Single master toggle activating real Express HTTP header hardening, XSS/SQLi payload inspection, rate damping, and client policy guards across the entire app.
                    </p>
                    <div className="text-xs font-mono text-dim flex flex-wrap items-center gap-x-3 gap-y-1 pt-0.5 tabular-nums">
                        <span style={{ color: shield.enabled ? currentSpec.primaryColor : '#9ca3af' }}>
                            {shield.enabled ? 'PROTECTION ACTIVE' : 'STANDBY (EXPOSED)'}
                        </span>
                        <span>·</span>
                        <span>Stage {shield.evolutionStage}/5: {currentSpec.name}</span>
                        <span>·</span>
                        <span>Output: {currentSpec.energyWatts}</span>
                        <span>·</span>
                        <span>Tunnel Sig: {shield.tunnelSignature.slice(0, 12)}</span>
                    </div>
                </div>

                {/* Single Master On/Off Switch */}
                <div className="flex items-center gap-4 shrink-0">
                    <div className="text-right font-mono text-xs tabular-nums">
                        <div className="text-dim">PDX Reserve</div>
                        <div className="text-gold font-semibold">{pdxBalance.toLocaleString()} PDX</div>
                    </div>

                    <button
                        type="button"
                        role="switch"
                        aria-checked={shield.enabled}
                        disabled={busyAction === 'toggle'}
                        onClick={handleMasterToggle}
                        className={`relative flex items-center gap-3 px-4 py-2.5 rounded-lg border transition-all duration-300 cursor-pointer ${
                            shield.enabled
                                ? 'bg-[#0b151a] border-resolve text-white shadow-[0_0_24px_rgba(0,243,255,0.22)]'
                                : 'bg-[#0c0c10] border-white/20 text-dim hover:text-white'
                        }`}
                    >
                        <div
                            className={`w-12 h-6 rounded-md p-0.5 transition-colors flex items-center ${
                                shield.enabled ? 'bg-resolve/30 justify-end' : 'bg-white/10 justify-start'
                            }`}
                        >
                            <div
                                className="w-5 h-5 rounded transition-all"
                                style={{
                                    backgroundColor: shield.enabled ? currentSpec.primaryColor : '#6b7280'
                                }}
                            />
                        </div>
                        <div className="text-left">
                            <div className="text-xs font-semibold tracking-wide whitespace-nowrap">
                                {busyAction === 'toggle'
                                    ? 'Switching...'
                                    : shield.enabled
                                        ? 'VPN SHIELD ON'
                                        : 'VPN SHIELD OFF'}
                            </div>
                            <div className="text-[11px] font-mono text-dim">
                                {shield.enabled ? 'Whole App Firewalled' : 'Click to Activate'}
                            </div>
                        </div>
                    </button>
                </div>
            </div>

            {/* Hero Grid: Cute Evolving Nitro Core + Stage Evolution Path */}
            <div className="grid grid-cols-1 xl:grid-cols-12 gap-5">
                {/* Left: Energized Reactor & Cute Guardian */}
                <div className="xl:col-span-5 bg-[#08090f] border border-white/15 rounded-lg p-5 flex flex-col justify-between">
                    <div className="flex items-center justify-between border-b border-white/10 pb-3">
                        <div>
                            <div className="text-sm font-semibold text-white">{currentSpec.name}</div>
                            <div className="text-xs text-dim">{currentSpec.subtitle} · {currentSpec.cuteTrait}</div>
                        </div>
                        <button
                            type="button"
                            onClick={handleRecharge}
                            disabled={busyAction === 'recharge'}
                            className="px-3 py-1.5 rounded bg-[#10131e] border border-white/15 text-xs font-medium text-white hover:border-gold flex items-center gap-1.5 transition-colors whitespace-nowrap shrink-0"
                        >
                            <Zap className="w-3.5 h-3.5 text-triumph" />
                            Nitro Surge (250 PDX)
                        </button>
                    </div>

                    <div className="relative h-[260px] flex items-center justify-center my-2">
                        <canvas
                            ref={canvasRef}
                            width={340}
                            height={260}
                            className="absolute inset-0 m-auto pointer-events-none"
                        />
                        <div className={`relative z-10 ${shield.enabled ? 'animate-[float_5s_infinite_ease-in-out]' : ''}`}>
                            <ShieldGuardianArt stage={shield.evolutionStage} enabled={shield.enabled} size={172} />
                        </div>
                    </div>

                    {/* Core Metrics Bar */}
                    <div className="space-y-3 border-t border-white/10 pt-3">
                        <div>
                            <div className="flex justify-between text-xs font-mono tabular-nums mb-1">
                                <span className="text-dim">Nitro Energy Core</span>
                                <span style={{ color: currentSpec.primaryColor }}>{shield.nitroChargePct}% Charged</span>
                            </div>
                            <div className="w-full h-2 bg-white/10 rounded overflow-hidden">
                                <div
                                    className="h-full transition-all duration-500"
                                    style={{
                                        width: `${shield.nitroChargePct}%`,
                                        background: `linear-gradient(90deg, ${currentSpec.primaryColor}, ${currentSpec.secondaryColor})`
                                    }}
                                />
                            </div>
                        </div>

                        <div className="grid grid-cols-3 gap-2 text-center bg-[#040509] border border-white/10 rounded p-2.5 font-mono tabular-nums">
                            <div>
                                <div className="text-[11px] text-dim">Packets Inspected</div>
                                <div className="text-sm font-bold text-white">{shield.inspectedCount.toLocaleString()}</div>
                            </div>
                            <div>
                                <div className="text-[11px] text-dim">Threats Blocked</div>
                                <div className="text-sm font-bold text-rage">{shield.blockedCount.toLocaleString()}</div>
                            </div>
                            <div>
                                <div className="text-[11px] text-dim">PDX Invested</div>
                                <div className="text-sm font-bold text-gold">{shield.pdxInvested.toLocaleString()}</div>
                            </div>
                        </div>
                    </div>
                </div>

                {/* Right: 5-Stage Evolution Matrix + Evolvable Modules */}
                <div className="xl:col-span-7 space-y-5">
                    {/* Evolution Stages 1 -> 5 */}
                    <div className="bg-[#08090f] border border-white/15 rounded-lg p-5 space-y-4">
                        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-white/10 pb-3">
                            <div>
                                <h3 className="text-sm font-semibold text-white flex items-center gap-2">
                                    <Sparkles className="w-4 h-4 text-gold" />
                                    Sheer Cute Shield Evolutions (Stages 1 to 5)
                                </h3>
                                <p className="text-xs text-dim mt-0.5">
                                    Evolving unlocks new guardian forms and arms real firewall modules across the backend and browser.
                                </p>
                            </div>
                            {nextSpec ? (
                                <button
                                    type="button"
                                    disabled={busyAction === 'evolve' || pdxBalance < nextSpec.pdxCost}
                                    onClick={handleEvolve}
                                    className={`px-4 py-2 rounded text-xs font-semibold flex items-center gap-2 transition-colors whitespace-nowrap shrink-0 ${
                                        pdxBalance >= nextSpec.pdxCost
                                            ? 'bg-gold text-black hover:bg-gold/90'
                                            : 'bg-white/10 text-dim cursor-not-allowed'
                                    }`}
                                >
                                    <Zap className="w-3.5 h-3.5" />
                                    {busyAction === 'evolve'
                                        ? 'Evolving...'
                                        : `Evolve to ${nextSpec.name} (${nextSpec.pdxCost.toLocaleString()} PDX)`}
                                </button>
                            ) : (
                                <span className="text-xs font-mono text-triumph">MAX EVOLUTION REACHED · SERAPH APEX</span>
                            )}
                        </div>

                        <div className="grid grid-cols-1 sm:grid-cols-5 gap-2.5">
                            {SHIELD_EVOLUTION_STAGES.map((spec) => {
                                const unlocked = shield.evolutionStage >= spec.stage;
                                const isCurrent = shield.evolutionStage === spec.stage;
                                return (
                                    <div
                                        key={spec.stage}
                                        className={`rounded-lg border p-2.5 flex flex-col items-center text-center transition-colors ${
                                            isCurrent
                                                ? 'bg-[#0e131f] border-gold'
                                                : unlocked
                                                    ? 'bg-[#05070c] border-white/20'
                                                    : 'bg-[#040407] border-white/10 opacity-60'
                                        }`}
                                    >
                                        <ShieldGuardianArt stage={spec.stage} enabled={unlocked && shield.enabled} size={58} />
                                        <div className="text-xs font-semibold text-white mt-1.5">{spec.name}</div>
                                        <div className="text-[11px] font-mono tabular-nums text-dim mt-0.5">
                                            Stage {spec.stage} · {spec.pdxCost === 0 ? 'Base' : `${spec.pdxCost.toLocaleString()} PDX`}
                                        </div>
                                        <div className="text-[11px] text-dim mt-1 leading-tight">{spec.unlockedFeature}</div>
                                    </div>
                                );
                            })}
                        </div>
                    </div>

                    {/* Evolvable Modules & Components */}
                    <div className="bg-[#08090f] border border-white/15 rounded-lg p-5 space-y-3">
                        <div className="flex items-center justify-between border-b border-white/10 pb-2.5">
                            <h3 className="text-sm font-semibold text-white flex items-center gap-2">
                                <Lock className="w-4 h-4 text-resolve" />
                                Evolved Firewall Modules &amp; Protected Components
                            </h3>
                            <span className="text-xs font-mono text-dim tabular-nums">
                                {shield.modules.filter((m) => m.unlockStage <= shield.evolutionStage && m.enabled).length}/{shield.modules.length} Armed
                            </span>
                        </div>

                        <div className="space-y-2.5">
                            {shield.modules.map((mod) => {
                                const unlocked = mod.unlockStage <= shield.evolutionStage;
                                const active = unlocked && mod.enabled && shield.enabled;
                                return (
                                    <div
                                        key={mod.id}
                                        className="bg-[#040509] border border-white/10 rounded-lg p-3 flex flex-wrap items-center justify-between gap-3"
                                    >
                                        <div className="min-w-0 flex-1">
                                            <div className="flex flex-wrap items-center gap-x-2 gap-y-0.5">
                                                <span className="text-xs font-semibold text-white">{mod.cuteAlias}</span>
                                                <span className="text-[11px] font-mono text-dim">({mod.name})</span>
                                            </div>
                                            <div className="text-[11px] text-dim mt-0.5">{mod.description}</div>
                                            <div className="text-[11px] font-mono text-dim mt-1 flex flex-wrap gap-x-3 tabular-nums">
                                                <span>Protects: {mod.componentTarget}</span>
                                                <span>·</span>
                                                <span>Unlocks Stage {mod.unlockStage}</span>
                                                <span>·</span>
                                                <span className={mod.blockedCount > 0 ? 'text-rage' : 'text-dim'}>
                                                    Blocked: {mod.blockedCount}
                                                </span>
                                            </div>
                                        </div>

                                        <button
                                            type="button"
                                            disabled={!unlocked}
                                            onClick={() => onToggleModule(mod.id, !mod.enabled)}
                                            className={`px-3 py-1.5 rounded text-xs font-mono border transition-colors whitespace-nowrap shrink-0 ${
                                                !unlocked
                                                    ? 'bg-white/5 border-white/10 text-dim cursor-not-allowed'
                                                    : active
                                                        ? 'bg-[#091c18] border-[#16A34A] text-[#34d399]'
                                                        : 'bg-[#0b0c12] border-white/20 text-dim hover:text-white'
                                            }`}
                                        >
                                            {!unlocked
                                                ? `Locked (Stage ${mod.unlockStage})`
                                                : active
                                                    ? 'ARMED'
                                                    : shield.enabled
                                                        ? 'PAUSED'
                                                        : 'STANDBY'}
                                        </button>
                                    </div>
                                );
                            })}
                        </div>
                    </div>
                </div>
            </div>

            {/* Bottom Grid: Live Verification Probe & Express Firewall Event Feed */}
            <div className="grid grid-cols-1 xl:grid-cols-12 gap-5">
                {/* Live Self-Test Probe & Active HTTP Headers */}
                <div className="xl:col-span-6 bg-[#08090f] border border-white/15 rounded-lg p-5 space-y-4">
                    <div className="flex flex-wrap items-center justify-between gap-2 border-b border-white/10 pb-2.5">
                        <div>
                            <h3 className="text-sm font-semibold text-white flex items-center gap-2">
                                <Shield className="w-4 h-4 text-gold" />
                                Live Whole-App Firewall Probe &amp; Response Headers
                            </h3>
                            <p className="text-xs text-dim mt-0.5">
                                Dispatches real test requests to Express to prove active security headers and payload blocking.
                            </p>
                        </div>
                        <button
                            type="button"
                            onClick={handleRunProbes}
                            disabled={runningProbe}
                            className="px-3.5 py-2 rounded bg-resolve text-black text-xs font-semibold hover:bg-resolve/90 flex items-center gap-1.5 transition-colors whitespace-nowrap shrink-0"
                        >
                            {runningProbe ? <RefreshCw className="w-3.5 h-3.5 animate-spin" /> : <Play className="w-3.5 h-3.5" />}
                            {runningProbe ? 'Probing...' : 'Run Live Firewall Probe'}
                        </button>
                    </div>

                    <div className="bg-[#040509] border border-white/10 rounded p-3 space-y-1.5">
                        <div className="text-[11px] font-mono text-dim uppercase tracking-wider">Enforced Express Security Headers</div>
                        <div className="grid grid-cols-1 gap-1 font-mono text-xs text-white/90">
                            {shield.activeHeaders.map((hdr) => (
                                <div key={hdr} className="flex items-center gap-2">
                                    <CheckCircle2 className="w-3.5 h-3.5 shrink-0 text-[#34d399]" />
                                    <span className="truncate">{hdr}</span>
                                </div>
                            ))}
                        </div>
                    </div>

                    {probeResults.length > 0 ? (
                        <div className="space-y-2">
                            {probeResults.map((res) => (
                                <div
                                    key={res.id}
                                    className="bg-[#040509] border border-white/10 rounded p-3 flex items-start justify-between gap-3 text-xs"
                                >
                                    <div className="min-w-0">
                                        <div className="font-semibold text-white">{res.label}</div>
                                        <div className="font-mono text-[11px] text-dim truncate mt-0.5">{res.endpoint}</div>
                                        <div className="font-mono text-[11px] text-dim mt-1">{res.detail}</div>
                                    </div>
                                    <div className="text-right font-mono tabular-nums shrink-0">
                                        <div
                                            className={`font-bold ${
                                                res.outcome === 'BLOCKED' || res.outcome === 'THROTTLED'
                                                    ? 'text-[#34d399]'
                                                    : res.outcome === 'ALLOWED'
                                                        ? 'text-gold'
                                                        : 'text-rage'
                                            }`}
                                        >
                                            HTTP {res.httpStatus} · {res.outcome}
                                        </div>
                                        <div className="text-[11px] text-dim">{res.latencyMs} ms</div>
                                    </div>
                                </div>
                            ))}
                        </div>
                    ) : (
                        <div className="bg-[#040509] border border-white/10 rounded p-4 text-xs text-dim text-center">
                            Click &ldquo;Run Live Firewall Probe&rdquo; to verify XSS/SQLi interception and active Express headers in real time.
                        </div>
                    )}
                </div>

                {/* Live Firewall Inspection Log */}
                <div className="xl:col-span-6 bg-[#08090f] border border-white/15 rounded-lg p-5 space-y-3">
                    <div className="flex items-center justify-between border-b border-white/10 pb-2.5">
                        <h3 className="text-sm font-semibold text-white flex items-center gap-2">
                            <Activity className="w-4 h-4 text-resolve" />
                            Real-Time Firewall Inspection Ledger
                        </h3>
                        <button
                            type="button"
                            onClick={onRefreshShieldStatus}
                            className="text-xs font-mono text-dim hover:text-white flex items-center gap-1"
                        >
                            <RefreshCw className="w-3 h-3" />
                            Sync
                        </button>
                    </div>

                    <div className="max-h-[320px] overflow-y-auto divide-y divide-white/10 bg-[#040509] border border-white/10 rounded">
                        {shield.recentEvents.length === 0 ? (
                            <div className="p-6 text-xs text-dim text-center">
                                No firewall events recorded yet.
                            </div>
                        ) : (
                            shield.recentEvents.map((evt) => (
                                <div key={evt.id} className="p-3 text-xs flex items-start justify-between gap-3">
                                    <div className="min-w-0">
                                        <div className="flex items-center gap-2 font-mono">
                                            {evt.action === 'BLOCKED' || evt.action === 'THROTTLED' ? (
                                                <AlertTriangle className="w-3.5 h-3.5 text-rage shrink-0" />
                                            ) : (
                                                <ShieldCheck className="w-3.5 h-3.5 text-resolve shrink-0" />
                                            )}
                                            <span
                                                className={`font-semibold ${
                                                    evt.action === 'BLOCKED' || evt.action === 'THROTTLED'
                                                        ? 'text-rage'
                                                        : 'text-resolve'
                                                }`}
                                            >
                                                {evt.action}
                                            </span>
                                            <span className="text-dim">
                                                {evt.method} {evt.path}
                                            </span>
                                        </div>
                                        <div className="text-white/90 mt-1">{evt.ruleMatched}</div>
                                    </div>
                                    <div className="text-right font-mono text-[11px] text-dim shrink-0 tabular-nums">
                                        <div>{evt.clientIpMasked}</div>
                                        <div>{new Date(evt.timestamp).toLocaleTimeString()}</div>
                                    </div>
                                </div>
                            ))
                        )}
                    </div>
                </div>
            </div>
        </div>
    );
};

export default NitroVpnShield;
