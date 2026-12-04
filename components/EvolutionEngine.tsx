import React, { useState, useEffect, useRef } from 'react';
import { TokenType, EmotionType, EvolutionNode, TokenEvolutionState } from '../types';
import { TOKENS, TOKEN_SYMBOLS, TOKEN_THEMES, EVOLUTION_NODES } from '../constants';
import { audioService } from '../services/audioService';

interface EvolutionEngineProps {
    activeToken: TokenType;
    pdxBalance: number;
    evolutions: Record<TokenType, TokenEvolutionState>;
    emotion: EmotionType;
    onSwitchToken: (token: TokenType) => void;
    onEvolveNode: (token: TokenType, node: EvolutionNode) => void;
    onRespecToken: (token: TokenType) => void;
    onToggleAppearance: (token: TokenType, feature: 'corona' | 'orbitals' | 'shroud' | 'ascendant') => void;
    onChangeAuraColor: (token: TokenType, color: string) => void;
    onAddLog?: (msg: string, type?: 'info' | 'success' | 'warning' | 'error') => void;
}

const COLOR_PALETTES = [
    { label: 'Imperial Gold', hex: '#c5b358' },
    { label: 'Cyan Resolve', hex: '#00f3ff' },
    { label: 'Crimson Rage', hex: '#ff3838' },
    { label: 'Violet Void', hex: '#a855f7' },
    { label: 'Emerald Quantum', hex: '#10b981' },
    { label: 'Solar Amber', hex: '#f7931a' },
    { label: 'Glacial Blue', hex: '#38bdf8' }
];

const EvolutionEngine: React.FC<EvolutionEngineProps> = ({
    activeToken,
    pdxBalance,
    evolutions,
    emotion,
    onSwitchToken,
    onEvolveNode,
    onRespecToken,
    onToggleAppearance,
    onChangeAuraColor,
    onAddLog
}) => {
    const currentEvolution = evolutions[activeToken] || {
        token: activeToken,
        unlockedNodeIds: ['genesis_core'],
        activeAppearance: {
            corona: true,
            orbitals: false,
            shroud: false,
            ascendant: false,
            auraColor: TOKEN_THEMES[activeToken]?.primaryColor || '#00f3ff'
        },
        stats: {
            hashMultiplier: 1.0,
            yieldBoostPercent: 0,
            defenseRating: 75.0,
            evolutionTier: 0
        },
        totalPdxSpent: 0
    };

    const [selectedNodeId, setSelectedNodeId] = useState<string>('s1_hash_overdrive');
    const [isEvolving, setIsEvolving] = useState<boolean>(false);
    const [recentUnlock, setRecentUnlock] = useState<string | null>(null);
    const [zoomLevel, setZoomLevel] = useState<number>(1);
    const [activeTab, setActiveTab] = useState<'TREE' | 'CHAMBER'>('TREE');

    const canvasRef = useRef<HTMLCanvasElement | null>(null);
    const shockwaveRef = useRef<{ radius: number; maxRadius: number; active: boolean }>({
        radius: 0,
        maxRadius: 180,
        active: false
    });

    const selectedNode = EVOLUTION_NODES.find(n => n.id === selectedNodeId) || EVOLUTION_NODES[0];

    // Node status check
    const isUnlocked = (nodeId: string) => currentEvolution.unlockedNodeIds.includes(nodeId);

    const isAvailable = (node: EvolutionNode) => {
        if (isUnlocked(node.id)) return false;
        if (node.prerequisites.length === 0) return true;
        // All prerequisites must be unlocked
        return node.prerequisites.every(prereqId => isUnlocked(prereqId));
    };

    const isLocked = (node: EvolutionNode) => {
        return !isUnlocked(node.id) && !isAvailable(node);
    };

    // Tree Progress
    const totalNodesCount = EVOLUTION_NODES.length;
    const unlockedCount = currentEvolution.unlockedNodeIds.length;
    const progressPercent = Math.round((unlockedCount / totalNodesCount) * 100);

    // Evolution execution
    const handleEvolveClick = () => {
        if (!selectedNode || isUnlocked(selectedNode.id)) return;
        if (!isAvailable(selectedNode)) {
            onAddLog?.(`EVOLUTION LOCK :: Prerequisites not met for ${selectedNode.name}`, 'warning');
            return;
        }
        if (pdxBalance < selectedNode.costPDX) {
            onAddLog?.(`INSUFFICIENT PDX :: Required ${selectedNode.costPDX.toLocaleString()} PDX, have ${pdxBalance.toLocaleString()} PDX`, 'error');
            return;
        }

        setIsEvolving(true);
        const isApex = selectedNode.branch === 'apex';

        // Trigger sound & shockwave
        audioService.emitEvolution(isApex);
        shockwaveRef.current = { radius: 10, maxRadius: 200, active: true };
        setRecentUnlock(selectedNode.id);

        setTimeout(() => {
            onEvolveNode(activeToken, selectedNode);
            setIsEvolving(false);
            setTimeout(() => setRecentUnlock(null), 3000);
        }, 400);
    };

    // Quick auto evolve next available node
    const handleQuickEvolve = () => {
        const nextAvailable = EVOLUTION_NODES.find(n => isAvailable(n) && pdxBalance >= n.costPDX);
        if (nextAvailable) {
            setSelectedNodeId(nextAvailable.id);
            onEvolveNode(activeToken, nextAvailable);
            audioService.emitEvolution(nextAvailable.branch === 'apex');
            shockwaveRef.current = { radius: 10, maxRadius: 180, active: true };
        } else {
            onAddLog?.("EVOLUTION MATRIX :: No affordable or eligible nodes available.", "warning");
        }
    };

    // Reset / Respec tree
    const handleRespec = () => {
        if (currentEvolution.totalPdxSpent <= 0) return;
        onRespecToken(activeToken);
        audioService.emitForging();
        setSelectedNodeId('s1_hash_overdrive');
    };

    // Canvas Live Visualizer Effect
    useEffect(() => {
        const canvas = canvasRef.current;
        if (!canvas) return;
        const ctx = canvas.getContext('2d');
        if (!ctx) return;

        let animId: number;
        let time = 0;

        const satellites = [
            { angle: 0, distance: 75, speed: 0.03, size: 5 },
            { angle: (Math.PI * 2) / 3, distance: 95, speed: -0.022, size: 6 },
            { angle: (Math.PI * 4) / 3, distance: 115, speed: 0.018, size: 4.5 }
        ];

        const particleStorm: Array<{ x: number; y: number; vx: number; vy: number; life: number; maxLife: number; color: string }> = [];

        const render = () => {
            const width = canvas.width;
            const height = canvas.height;
            const cx = width / 2;
            const cy = height / 2;

            ctx.clearRect(0, 0, width, height);

            const primaryColor = currentEvolution.activeAppearance.auraColor || TOKEN_THEMES[activeToken]?.primaryColor || '#c5b358';
            const secondaryColor = TOKEN_THEMES[activeToken]?.secondaryColor || '#00f3ff';

            // 1. Background Grid & Space Vignette
            ctx.strokeStyle = 'rgba(197, 179, 88, 0.04)';
            ctx.lineWidth = 1;
            const step = 20;
            for (let x = 0; x < width; x += step) {
                ctx.beginPath();
                ctx.moveTo(x, 0);
                ctx.lineTo(x, height);
                ctx.stroke();
            }
            for (let y = 0; y < height; y += step) {
                ctx.beginPath();
                ctx.moveTo(0, y);
                ctx.lineTo(width, y);
                ctx.stroke();
            }

            // 2. Shockwave effect on evolution purchase
            if (shockwaveRef.current.active) {
                ctx.save();
                ctx.beginPath();
                ctx.arc(cx, cy, shockwaveRef.current.radius, 0, Math.PI * 2);
                ctx.strokeStyle = '#ffd700';
                ctx.lineWidth = Math.max(1, 4 * (1 - shockwaveRef.current.radius / shockwaveRef.current.maxRadius));
                ctx.shadowColor = '#ffd700';
                ctx.shadowBlur = 20;
                ctx.stroke();
                ctx.restore();

                shockwaveRef.current.radius += 6;
                if (shockwaveRef.current.radius > shockwaveRef.current.maxRadius) {
                    shockwaveRef.current.active = false;
                }
            }

            // 3. Celestial Ascendant: Solar Flare Rays & Dimensional Warp
            if (currentEvolution.activeAppearance.ascendant) {
                ctx.save();
                ctx.translate(cx, cy);
                ctx.rotate(time * 0.15);
                const rayCount = 12;
                for (let i = 0; i < rayCount; i++) {
                    const angle = (i * Math.PI * 2) / rayCount;
                    const rayLength = 130 + Math.sin(time * 2 + i) * 20;
                    ctx.beginPath();
                    ctx.moveTo(0, 0);
                    ctx.lineTo(Math.cos(angle - 0.08) * rayLength, Math.sin(angle - 0.08) * rayLength);
                    ctx.lineTo(Math.cos(angle + 0.08) * rayLength, Math.sin(angle + 0.08) * rayLength);
                    ctx.closePath();
                    const rayGrad = ctx.createLinearGradient(0, 0, Math.cos(angle) * rayLength, Math.sin(angle) * rayLength);
                    rayGrad.addColorStop(0, 'rgba(255, 215, 0, 0.35)');
                    rayGrad.addColorStop(1, 'transparent');
                    ctx.fillStyle = rayGrad;
                    ctx.fill();
                }
                ctx.restore();
            }

            // 4. Kinetic Lattice Tesseract / Shroud
            if (currentEvolution.activeAppearance.shroud) {
                // Outer Hexagon
                ctx.save();
                ctx.translate(cx, cy);
                ctx.rotate(-time * 0.25);
                ctx.strokeStyle = primaryColor;
                ctx.lineWidth = 1.8;
                ctx.shadowColor = primaryColor;
                ctx.shadowBlur = 12;
                ctx.setLineDash([12, 6, 3, 6]);

                const hexR = 85;
                ctx.beginPath();
                for (let i = 0; i < 6; i++) {
                    const a = (i * Math.PI) / 3;
                    const hx = Math.cos(a) * hexR;
                    const hy = Math.sin(a) * hexR;
                    if (i === 0) ctx.moveTo(hx, hy);
                    else ctx.lineTo(hx, hy);
                }
                ctx.closePath();
                ctx.stroke();

                // Inner Counter-rotating Octagon
                ctx.rotate(time * 0.5);
                ctx.strokeStyle = secondaryColor;
                ctx.lineWidth = 1.2;
                ctx.setLineDash([6, 4]);
                const octR = 65;
                ctx.beginPath();
                for (let i = 0; i < 8; i++) {
                    const a = (i * Math.PI) / 4;
                    const ox = Math.cos(a) * octR;
                    const oy = Math.sin(a) * octR;
                    if (i === 0) ctx.moveTo(ox, oy);
                    else ctx.lineTo(ox, oy);
                }
                ctx.closePath();
                ctx.stroke();
                ctx.restore();
            }

            // 5. Prismatic Corona
            if (currentEvolution.activeAppearance.corona) {
                const coronaR = 55 + Math.sin(time * 3) * 5;
                const coronaGrad = ctx.createRadialGradient(cx, cy, 25, cx, cy, coronaR);
                coronaGrad.addColorStop(0, primaryColor + '99');
                coronaGrad.addColorStop(0.5, secondaryColor + '44');
                coronaGrad.addColorStop(1, 'transparent');

                ctx.save();
                ctx.fillStyle = coronaGrad;
                ctx.beginPath();
                ctx.arc(cx, cy, coronaR, 0, Math.PI * 2);
                ctx.fill();
                ctx.restore();
            }

            // 6. Tri-Orbital Energy Glyphs (Satellites)
            if (currentEvolution.activeAppearance.orbitals) {
                satellites.forEach((sat, idx) => {
                    sat.angle += sat.speed;
                    const sx = cx + Math.cos(sat.angle) * sat.distance;
                    const sy = cy + Math.sin(sat.angle) * sat.distance * 0.55; // Elliptical perspective

                    // Orbital track
                    ctx.save();
                    ctx.beginPath();
                    ctx.ellipse(cx, cy, sat.distance, sat.distance * 0.55, 0, 0, Math.PI * 2);
                    ctx.strokeStyle = 'rgba(255, 255, 255, 0.08)';
                    ctx.lineWidth = 1;
                    ctx.stroke();
                    ctx.restore();

                    // Satellite particle
                    ctx.save();
                    ctx.beginPath();
                    ctx.arc(sx, sy, sat.size, 0, Math.PI * 2);
                    ctx.fillStyle = idx === 0 ? primaryColor : idx === 1 ? secondaryColor : '#ffd700';
                    ctx.shadowColor = ctx.fillStyle;
                    ctx.shadowBlur = 14;
                    ctx.fill();

                    // Little orbital tick mark
                    ctx.strokeStyle = '#ffffff';
                    ctx.lineWidth = 1;
                    ctx.stroke();
                    ctx.restore();

                    // Emit particle trail
                    if (Math.random() < 0.4) {
                        particleStorm.push({
                            x: sx,
                            y: sy,
                            vx: (Math.random() - 0.5) * 0.5,
                            vy: (Math.random() - 0.5) * 0.5,
                            life: 1,
                            maxLife: 30,
                            color: ctx.fillStyle as string
                        });
                    }
                });
            }

            // 7. Particle storm update & render
            for (let i = particleStorm.length - 1; i >= 0; i--) {
                const p = particleStorm[i];
                p.x += p.vx;
                p.y += p.vy;
                p.life++;
                const alpha = 1 - p.life / p.maxLife;

                if (alpha <= 0) {
                    particleStorm.splice(i, 1);
                } else {
                    ctx.save();
                    ctx.fillStyle = p.color;
                    ctx.globalAlpha = alpha;
                    ctx.beginPath();
                    ctx.arc(p.x, p.y, 1.5, 0, Math.PI * 2);
                    ctx.fill();
                    ctx.restore();
                }
            }

            // 8. Central Sovereign Crypto Core
            const coreRadius = 42;
            const coreGradient = ctx.createRadialGradient(cx - 10, cy - 10, 5, cx, cy, coreRadius);
            coreGradient.addColorStop(0, '#ffffff');
            coreGradient.addColorStop(0.3, primaryColor);
            coreGradient.addColorStop(1, '#050508');

            ctx.save();
            ctx.beginPath();
            ctx.arc(cx, cy, coreRadius, 0, Math.PI * 2);
            ctx.fillStyle = coreGradient;
            ctx.shadowColor = primaryColor;
            ctx.shadowBlur = 25;
            ctx.fill();

            // Core border ring
            ctx.strokeStyle = '#ffffff';
            ctx.lineWidth = 2;
            ctx.stroke();

            // Crypto Token Emblem
            ctx.fillStyle = '#020204';
            ctx.font = 'bold 36px monospace';
            ctx.textAlign = 'center';
            ctx.textBaseline = 'middle';
            ctx.shadowBlur = 0;
            const symbol = TOKEN_SYMBOLS[activeToken] || activeToken;
            ctx.fillText(symbol, cx, cy);

            ctx.restore();

            // Outer pulse indicator
            ctx.save();
            ctx.font = 'bold 9px monospace';
            ctx.fillStyle = primaryColor;
            ctx.textAlign = 'center';
            ctx.fillText(`${activeToken} · LEVEL ${currentEvolution.stats.evolutionTier}`, cx, cy + coreRadius + 18);
            ctx.restore();

            time += 0.03;
            animId = requestAnimationFrame(render);
        };

        render();
        return () => cancelAnimationFrame(animId);
    }, [activeToken, currentEvolution]);

    return (
        <div className="flex flex-col h-full bg-[#050508] text-white overflow-hidden relative select-none">
            {/* Top Command Bar: Title, Token Switcher, PDX Reserves */}
            <div className="border-b border-gold/30 bg-[#08080c]/90 px-5 py-3 flex flex-wrap items-center justify-between gap-4 z-20 shrink-0">
                <div className="flex items-center gap-3">
                    <div className="w-3.5 h-3.5 rounded-full bg-gold shadow-[0_0_12px_#ffd700] animate-pulse" />
                    <div>
                        <div className="flex items-center gap-2">
                            <h2 className="font-mythic font-bold text-gold text-base tracking-widest uppercase">
                                EVOLUTION ENGINE // PROTOCOL TRANSMUTATION
                            </h2>
                            <span className="font-tech text-[0.6rem] bg-gold/15 text-gold border border-gold/40 px-2 py-0.5 rounded uppercase">
                                TREE PROTOCOL V3.2
                            </span>
                        </div>
                        <p className="font-tech text-[0.65rem] text-dim">
                            TRANSMUTE CRYPTO ATTRIBUTES &middot; BIO-CYBERNETIC ON-CHAIN METAMORPHOSIS VIA PDX FUEL
                        </p>
                    </div>
                </div>

                {/* PDX Fuel Balance Badge */}
                <div className="flex items-center gap-3 font-tech">
                    <div className="border border-gold/40 bg-black/80 px-3.5 py-1.5 rounded-sm flex items-center gap-2.5 shadow-[0_0_15px_rgba(197,179,88,0.15)]">
                        <span className="w-2 h-2 rounded-full bg-[#00f3ff] animate-ping" />
                        <div>
                            <span className="text-[0.6rem] text-dim block leading-tight">AVAILABLE PDX FUEL:</span>
                            <span className="font-mono font-bold text-sm text-gold tabular-nums">
                                {pdxBalance.toLocaleString()} PDX
                            </span>
                        </div>
                    </div>

                    {/* View Mode Toggle (Tree vs Chamber on smaller screens) */}
                    <div className="flex p-0.5 border border-[#333] bg-black/60 rounded">
                        <button
                            onClick={() => setActiveTab('TREE')}
                            className={`px-3 py-1 font-tech text-xs tracking-wider transition-all rounded-sm ${
                                activeTab === 'TREE'
                                    ? 'bg-gold text-black font-bold shadow-[0_0_8px_rgba(197,179,88,0.4)]'
                                    : 'text-dim hover:text-white'
                            }`}
                        >
                            EVOLUTION TREE
                        </button>
                        <button
                            onClick={() => setActiveTab('CHAMBER')}
                            className={`px-3 py-1 font-tech text-xs tracking-wider transition-all rounded-sm ${
                                activeTab === 'CHAMBER'
                                    ? 'bg-gold text-black font-bold shadow-[0_0_8px_rgba(197,179,88,0.4)]'
                                    : 'text-dim hover:text-white'
                            }`}
                        >
                            TRANSMUTATION CHAMBER
                        </button>
                    </div>
                </div>
            </div>

            {/* Token Selector Carousel Bar */}
            <div className="border-b border-[#222] bg-[#030305] px-5 py-2 flex items-center justify-between gap-3 overflow-x-auto scrollbar-none z-10 shrink-0">
                <div className="flex items-center gap-2">
                    <span className="font-tech text-[0.65rem] text-dim uppercase tracking-wider hidden sm:inline mr-2">
                        TARGET ASSET:
                    </span>
                    {TOKENS.map(t => {
                        const evo = evolutions[t];
                        const count = evo?.unlockedNodeIds.length || 1;
                        const pct = Math.round((count / totalNodesCount) * 100);
                        const isSelected = activeToken === t;
                        const theme = TOKEN_THEMES[t];

                        return (
                            <button
                                key={t}
                                onClick={() => {
                                    onSwitchToken(t);
                                    audioService.emitCreation('resolve');
                                }}
                                className={`px-3 py-1.5 border rounded-sm font-tech text-xs flex items-center gap-2.5 transition-all duration-200 ${
                                    isSelected
                                        ? 'border-gold bg-gold/15 text-white shadow-[0_0_15px_rgba(197,179,88,0.25)]'
                                        : 'border-[#222] bg-black/50 text-dim hover:text-white hover:border-[#444]'
                                }`}
                            >
                                <span
                                    className="w-5 h-5 rounded-full flex items-center justify-center font-bold text-xs"
                                    style={{
                                        backgroundColor: theme?.primaryColor + '22',
                                        color: theme?.primaryColor || '#ffd700',
                                        border: `1px solid ${theme?.primaryColor || '#c5b358'}`
                                    }}
                                >
                                    {TOKEN_SYMBOLS[t]}
                                </span>
                                <div className="text-left">
                                    <div className="flex items-center gap-1.5">
                                        <span className="font-bold">{t}</span>
                                        <span className="text-[0.6rem] text-gold font-mono">Lvl {evo?.stats.evolutionTier || 0}</span>
                                    </div>
                                    <div className="text-[0.55rem] text-dim">{pct}% Evolved</div>
                                </div>
                            </button>
                        );
                    })}
                </div>

                {/* Progress summary for current active token */}
                <div className="hidden lg:flex items-center gap-4 text-xs font-tech text-dim">
                    <div className="flex items-center gap-2">
                        <span>EVOLUTION PROGRESS:</span>
                        <div className="w-24 h-2 bg-[#222] rounded-full overflow-hidden border border-[#333]">
                            <div
                                className="h-full bg-gradient-to-r from-resolve to-gold transition-all duration-500"
                                style={{ width: `${progressPercent}%` }}
                            />
                        </div>
                        <span className="text-white font-mono">{unlockedCount}/{totalNodesCount} ({progressPercent}%)</span>
                    </div>
                </div>
            </div>

            {/* Main Interactive Stage Grid */}
            <div className="flex-1 grid grid-cols-1 lg:grid-cols-12 min-h-0 relative overflow-hidden">
                {/* Evolution Tree Viewport (Left 7-8 columns) */}
                <div
                    className={`lg:col-span-8 flex flex-col border-r border-[#222] bg-[#020204] relative min-h-0 ${
                        activeTab === 'CHAMBER' ? 'hidden lg:flex' : 'flex'
                    }`}
                >
                    {/* Visual Tree Canvas & SVG Conduits */}
                    <div className="flex-1 relative overflow-auto scrollbar-thin scrollbar-thumb-gray-800 p-4">
                        {/* Tree Legend & Controls Bar */}
                        <div className="sticky top-0 left-0 right-0 flex justify-between items-center bg-[#050508]/90 border border-[#333] px-3 py-1.5 rounded-sm z-30 mb-4 backdrop-blur-sm text-[0.65rem] font-tech">
                            <div className="flex items-center gap-4">
                                <span className="flex items-center gap-1.5">
                                    <span className="w-2.5 h-2.5 rounded-full bg-gold border border-white shadow-[0_0_6px_#ffd700]" />
                                    <span className="text-white">UNLOCKED / TRANSMUTED</span>
                                </span>
                                <span className="flex items-center gap-1.5">
                                    <span className="w-2.5 h-2.5 rounded-full bg-resolve border border-cyan-300 animate-pulse" />
                                    <span className="text-cyan-400">READY TO EVOLVE</span>
                                </span>
                                <span className="flex items-center gap-1.5">
                                    <span className="w-2.5 h-2.5 rounded-full bg-[#333] border border-[#555]" />
                                    <span className="text-dim">LOCKED PREREQUISITE</span>
                                </span>
                            </div>

                            <div className="flex items-center gap-2">
                                <button
                                    onClick={() => setZoomLevel(prev => Math.max(0.75, prev - 0.1))}
                                    className="px-2 py-0.5 border border-[#333] hover:border-gold/50 text-dim hover:text-white"
                                    title="Zoom Out"
                                >
                                    -
                                </button>
                                <span className="font-mono text-dim">{Math.round(zoomLevel * 100)}%</span>
                                <button
                                    onClick={() => setZoomLevel(prev => Math.min(1.4, prev + 0.1))}
                                    className="px-2 py-0.5 border border-[#333] hover:border-gold/50 text-dim hover:text-white"
                                    title="Zoom In"
                                >
                                    +
                                </button>
                                <button
                                    onClick={() => setZoomLevel(1)}
                                    className="px-2 py-0.5 border border-[#333] hover:border-gold/50 text-dim hover:text-white"
                                    title="Reset Zoom"
                                >
                                    RESET
                                </button>
                            </div>
                        </div>

                        {/* Visual SVG Tree Container with Scaled Coordinates */}
                        <div
                            className="relative min-w-[1020px] min-h-[500px] transition-transform duration-200 origin-top-left"
                            style={{ transform: `scale(${zoomLevel})` }}
                        >
                            {/* Circuit Line Conduits SVG */}
                            <svg className="absolute inset-0 w-full h-full pointer-events-none z-0">
                                <defs>
                                    <linearGradient id="unlockedConduit" x1="0%" y1="0%" x2="100%" y2="0%">
                                        <stop offset="0%" stopColor="#ffd700" stopOpacity="0.9" />
                                        <stop offset="100%" stopColor="#00f3ff" stopOpacity="0.9" />
                                    </linearGradient>
                                    <linearGradient id="availableConduit" x1="0%" y1="0%" x2="100%" y2="0%">
                                        <stop offset="0%" stopColor="#00f3ff" stopOpacity="0.6" />
                                        <stop offset="100%" stopColor="#c5b358" stopOpacity="0.4" />
                                    </linearGradient>
                                    <filter id="glowEffect" x="-20%" y="-20%" width="140%" height="140%">
                                        <feGaussianBlur stdDeviation="3" result="blur" />
                                        <feComposite in="SourceGraphic" in2="blur" operator="over" />
                                    </filter>
                                </defs>

                                {/* Render tree conduit links */}
                                {EVOLUTION_NODES.map(node => {
                                    return node.prerequisites.map(prereqId => {
                                        const parent = EVOLUTION_NODES.find(n => n.id === prereqId);
                                        if (!parent) return null;

                                        const bothUnlocked = isUnlocked(parent.id) && isUnlocked(node.id);
                                        const parentUnlocked = isUnlocked(parent.id);
                                        const linkKey = `${parent.id}-${node.id}`;

                                        const startX = parent.position.x + 85;
                                        const startY = parent.position.y + 40;
                                        const endX = node.position.x + 85;
                                        const endY = node.position.y + 40;

                                        const midX = (startX + endX) / 2;

                                        const pathData = `M ${startX} ${startY} C ${midX} ${startY}, ${midX} ${endY}, ${endX} ${endY}`;

                                        return (
                                            <g key={linkKey}>
                                                {/* Ambient base wire */}
                                                <path
                                                    d={pathData}
                                                    fill="none"
                                                    stroke={bothUnlocked ? 'url(#unlockedConduit)' : parentUnlocked ? 'rgba(0, 243, 255, 0.3)' : 'rgba(255, 255, 255, 0.08)'}
                                                    strokeWidth={bothUnlocked ? 3 : parentUnlocked ? 2 : 1.5}
                                                    filter={bothUnlocked ? 'url(#glowEffect)' : undefined}
                                                />
                                                {/* Animated pulsing flow for unlocked pathways */}
                                                {bothUnlocked && (
                                                    <path
                                                        d={pathData}
                                                        fill="none"
                                                        stroke="#ffffff"
                                                        strokeWidth={2}
                                                        strokeDasharray="6, 12"
                                                        className="animate-pulse"
                                                        strokeOpacity={0.8}
                                                    />
                                                )}
                                            </g>
                                        );
                                    });
                                })}
                            </svg>

                            {/* Tree Path Branch Labels */}
                            <div className="absolute left-[300px] top-[40px] font-tech text-[0.65rem] text-gold tracking-widest uppercase flex items-center gap-1.5 opacity-80">
                                <span className="w-1.5 h-1.5 bg-gold rounded-full" />
                                COMPUTATIONAL & STATS BRANCH (SPEED &bull; DEFENSE &bull; YIELD)
                            </div>
                            <div className="absolute left-[300px] top-[460px] font-tech text-[0.65rem] text-resolve tracking-widest uppercase flex items-center gap-1.5 opacity-80">
                                <span className="w-1.5 h-1.5 bg-resolve rounded-full" />
                                AESTHETIC & AURA BRANCH (CORONA &bull; ORBITALS &bull; TESSERACT)
                            </div>

                            {/* Render Interactive Nodes */}
                            {EVOLUTION_NODES.map(node => {
                                const unlocked = isUnlocked(node.id);
                                const available = isAvailable(node);
                                const isSelected = selectedNodeId === node.id;
                                const isRecent = recentUnlock === node.id;

                                // Icon selection by branch / ID
                                const getIcon = () => {
                                    if (node.id === 'genesis_core') return '◈';
                                    if (node.branch === 'stats') return '⚡';
                                    if (node.branch === 'appearance') return '✦';
                                    if (node.branch === 'hybrid') return '⬡';
                                    return '★';
                                };

                                return (
                                    <div
                                        key={node.id}
                                        onClick={() => {
                                            setSelectedNodeId(node.id);
                                            audioService.emitCreation('resolve');
                                        }}
                                        style={{
                                            left: `${node.position.x}px`,
                                            top: `${node.position.y}px`,
                                            width: '180px'
                                        }}
                                        className={`absolute p-2.5 rounded-sm border cursor-pointer transition-all duration-300 z-10 font-tech ${
                                            isRecent ? 'scale-110 shadow-[0_0_35px_#ffd700]' : ''
                                        } ${
                                            isSelected
                                                ? 'ring-2 ring-white shadow-[0_0_20px_rgba(255,255,255,0.4)]'
                                                : ''
                                        } ${
                                            unlocked
                                                ? 'bg-black/90 border-gold shadow-[0_0_15px_rgba(197,179,88,0.3)] text-white'
                                                : available
                                                ? 'bg-black/80 border-resolve shadow-[0_0_12px_rgba(0,243,255,0.25)] text-resolve hover:scale-105'
                                                : 'bg-black/40 border-[#222] text-dim opacity-70 hover:opacity-90'
                                        }`}
                                    >
                                        {/* Node Header: Branch & Tier */}
                                        <div className="flex justify-between items-center mb-1 text-[0.6rem]">
                                            <span
                                                className={`px-1.5 py-0.2 rounded uppercase font-bold ${
                                                    node.branch === 'stats'
                                                        ? 'bg-amber-500/20 text-amber-300'
                                                        : node.branch === 'appearance'
                                                        ? 'bg-cyan-500/20 text-cyan-300'
                                                        : node.branch === 'apex'
                                                        ? 'bg-purple-500/20 text-purple-300'
                                                        : 'bg-emerald-500/20 text-emerald-300'
                                                }`}
                                            >
                                                {node.branch}
                                            </span>
                                            <span className="font-mono text-dim">TIER {node.tier}</span>
                                        </div>

                                        {/* Node Title & Icon */}
                                        <div className="flex items-center gap-2 my-1">
                                            <span
                                                className={`w-6 h-6 rounded flex items-center justify-center font-bold text-xs ${
                                                    unlocked
                                                        ? 'bg-gold text-black shadow-[0_0_8px_#ffd700]'
                                                        : available
                                                        ? 'bg-resolve/20 text-resolve border border-resolve'
                                                        : 'bg-[#222] text-dim border border-[#333]'
                                                }`}
                                            >
                                                {getIcon()}
                                            </span>
                                            <div className="font-bold text-xs leading-tight line-clamp-1 text-white">
                                                {node.name}
                                            </div>
                                        </div>

                                        {/* Node Status Badge / Cost */}
                                        <div className="mt-2 pt-1 border-t border-white/10 flex justify-between items-center text-[0.6rem]">
                                            {unlocked ? (
                                                <span className="text-gold font-bold flex items-center gap-1">
                                                    <span>✓</span> TRANSMUTED
                                                </span>
                                            ) : available ? (
                                                <span className="text-cyan-400 font-bold flex items-center gap-1 animate-pulse">
                                                    <span>⚡</span> {node.costPDX.toLocaleString()} PDX
                                                </span>
                                            ) : (
                                                <span className="text-dim flex items-center gap-1">
                                                    <span>🔒</span> LOCKED
                                                </span>
                                            )}
                                            <span className="text-dim text-[0.55rem]">
                                                {node.appearanceEffect ? 'VISUAL' : 'STAT'}
                                            </span>
                                        </div>
                                    </div>
                                );
                            })}
                        </div>
                    </div>

                    {/* Bottom Tree Footer / Quick Actions Bar */}
                    <div className="border-t border-[#222] bg-[#050508] px-4 py-2.5 flex flex-wrap items-center justify-between gap-3 text-xs font-tech z-20 shrink-0">
                        <div className="flex items-center gap-3">
                            <button
                                onClick={handleQuickEvolve}
                                className="px-3 py-1.5 bg-resolve/15 border border-resolve text-resolve hover:bg-resolve hover:text-black transition-all rounded-sm font-bold flex items-center gap-1.5 text-[0.7rem]"
                            >
                                <span>⚡</span> AUTO-EVOLVE NEXT ELIGIBLE NODE
                            </button>
                            <button
                                onClick={handleRespec}
                                disabled={currentEvolution.totalPdxSpent <= 0}
                                className={`px-3 py-1.5 border transition-all rounded-sm text-[0.7rem] ${
                                    currentEvolution.totalPdxSpent > 0
                                        ? 'border-red-500/50 bg-red-950/20 text-red-400 hover:bg-red-900/40'
                                        : 'border-[#222] text-dim cursor-not-allowed opacity-50'
                                }`}
                                title="Refund spent PDX and reset this token's tree"
                            >
                                RESPEC TREE (REFUND {currentEvolution.totalPdxSpent.toLocaleString()} PDX)
                            </button>
                        </div>
                        <div className="text-dim text-[0.65rem]">
                            TOTAL FUEL INVESTED: <strong className="text-gold font-mono">{currentEvolution.totalPdxSpent.toLocaleString()} PDX</strong>
                        </div>
                    </div>
                </div>

                {/* Right Panel: Selected Node Inspector & Live Evolution Chamber (4 columns) */}
                <div
                    className={`lg:col-span-4 flex flex-col bg-[#07070a] overflow-y-auto scrollbar-thin scrollbar-thumb-gray-800 ${
                        activeTab === 'TREE' ? 'hidden lg:flex' : 'flex'
                    }`}
                >
                    {/* Live Evolving Token Chamber Visualizer Canvas */}
                    <div className="border-b border-gold/30 bg-black/60 p-4 flex flex-col items-center justify-center relative shadow-[inset_0_0_30px_rgba(0,0,0,0.8)]">
                        <div className="w-full flex justify-between items-center text-xs font-tech mb-1">
                            <span className="text-gold font-bold tracking-widest uppercase">
                                TRANSMUTATION CHAMBER
                            </span>
                            <span className="text-resolve text-[0.65rem] border border-resolve/40 px-2 py-0.5 rounded">
                                {TOKEN_THEMES[activeToken]?.network || 'MAINNET NODE'}
                            </span>
                        </div>

                        {/* Animated Canvas */}
                        <canvas
                            ref={canvasRef}
                            width={280}
                            height={240}
                            className="max-w-full h-auto drop-shadow-[0_0_25px_rgba(0,243,255,0.2)]"
                        />

                        {/* Appearance Feature Toggles */}
                        <div className="w-full pt-3 border-t border-[#222] mt-1">
                            <span className="font-tech text-[0.6rem] text-dim uppercase tracking-wider block mb-1.5">
                                ACTIVE TRANSMUTATION MODULES:
                            </span>
                            <div className="grid grid-cols-2 gap-1.5 font-tech text-[0.65rem]">
                                <button
                                    onClick={() => onToggleAppearance(activeToken, 'corona')}
                                    disabled={!isUnlocked('a1_prismatic_corona') && !isUnlocked('genesis_core')}
                                    className={`p-1.5 border rounded-sm flex items-center justify-between transition-all ${
                                        currentEvolution.activeAppearance.corona
                                            ? 'border-gold bg-gold/15 text-gold'
                                            : 'border-[#222] bg-black/40 text-dim'
                                    }`}
                                >
                                    <span>CORONA AURA</span>
                                    <span>{currentEvolution.activeAppearance.corona ? 'ON' : 'OFF'}</span>
                                </button>
                                <button
                                    onClick={() => onToggleAppearance(activeToken, 'orbitals')}
                                    disabled={!isUnlocked('a2_orbital_satellites')}
                                    className={`p-1.5 border rounded-sm flex items-center justify-between transition-all ${
                                        !isUnlocked('a2_orbital_satellites')
                                            ? 'opacity-40 border-[#222] text-dim cursor-not-allowed'
                                            : currentEvolution.activeAppearance.orbitals
                                            ? 'border-resolve bg-resolve/15 text-resolve'
                                            : 'border-[#222] bg-black/40 text-dim'
                                    }`}
                                >
                                    <span>ORBITAL DRONES</span>
                                    <span>{currentEvolution.activeAppearance.orbitals ? 'ON' : 'OFF'}</span>
                                </button>
                                <button
                                    onClick={() => onToggleAppearance(activeToken, 'shroud')}
                                    disabled={!isUnlocked('a3_hyper_shroud')}
                                    className={`p-1.5 border rounded-sm flex items-center justify-between transition-all ${
                                        !isUnlocked('a3_hyper_shroud')
                                            ? 'opacity-40 border-[#222] text-dim cursor-not-allowed'
                                            : currentEvolution.activeAppearance.shroud
                                            ? 'border-purple-400 bg-purple-950/30 text-purple-300'
                                            : 'border-[#222] bg-black/40 text-dim'
                                    }`}
                                >
                                    <span>TESSERACT SHROUD</span>
                                    <span>{currentEvolution.activeAppearance.shroud ? 'ON' : 'OFF'}</span>
                                </button>
                                <button
                                    onClick={() => onToggleAppearance(activeToken, 'ascendant')}
                                    disabled={!isUnlocked('a4_celestial_ascendant') && !isUnlocked('h2_omega_transmutation')}
                                    className={`p-1.5 border rounded-sm flex items-center justify-between transition-all ${
                                        !isUnlocked('a4_celestial_ascendant') && !isUnlocked('h2_omega_transmutation')
                                            ? 'opacity-40 border-[#222] text-dim cursor-not-allowed'
                                            : currentEvolution.activeAppearance.ascendant
                                            ? 'border-amber-400 bg-amber-950/30 text-amber-300'
                                            : 'border-[#222] bg-black/40 text-dim'
                                    }`}
                                >
                                    <span>ASCENDANT HALO</span>
                                    <span>{currentEvolution.activeAppearance.ascendant ? 'ON' : 'OFF'}</span>
                                </button>
                            </div>

                            {/* Aura Color Picker */}
                            <div className="mt-3">
                                <span className="font-tech text-[0.6rem] text-dim uppercase tracking-wider block mb-1">
                                    AURA RESONANCE PALETTE:
                                </span>
                                <div className="flex items-center gap-1.5 flex-wrap">
                                    {COLOR_PALETTES.map(p => (
                                        <button
                                            key={p.hex}
                                            onClick={() => {
                                                onChangeAuraColor(activeToken, p.hex);
                                                audioService.emitCreation('resolve');
                                            }}
                                            style={{ backgroundColor: p.hex }}
                                            className={`w-5 h-5 rounded-full border transition-all ${
                                                currentEvolution.activeAppearance.auraColor === p.hex
                                                    ? 'border-white scale-125 shadow-[0_0_10px_white]'
                                                    : 'border-transparent opacity-75 hover:opacity-100'
                                            }`}
                                            title={p.label}
                                        />
                                    ))}
                                </div>
                            </div>
                        </div>
                    </div>

                    {/* Selected Node Inspector Section */}
                    <div className="p-4 flex-1 flex flex-col justify-between space-y-4">
                        {/* Node Metadata Card */}
                        <div className="space-y-3">
                            <div className="flex justify-between items-start border-b border-[#222] pb-2">
                                <div>
                                    <span className="font-tech text-[0.6rem] text-gold tracking-widest uppercase block">
                                        NODE INSPECTION &middot; TIER {selectedNode.tier}
                                    </span>
                                    <h3 className="font-mythic font-bold text-white text-base">
                                        {selectedNode.name}
                                    </h3>
                                </div>
                                <span
                                    className={`font-tech text-[0.65rem] px-2 py-0.5 rounded uppercase ${
                                        isUnlocked(selectedNode.id)
                                            ? 'bg-gold/20 text-gold border border-gold/40'
                                            : isAvailable(selectedNode)
                                            ? 'bg-resolve/20 text-resolve border border-resolve/40 animate-pulse'
                                            : 'bg-[#222] text-dim border border-[#333]'
                                    }`}
                                >
                                    {isUnlocked(selectedNode.id)
                                        ? 'UNLOCKED'
                                        : isAvailable(selectedNode)
                                        ? 'AVAILABLE'
                                        : 'LOCKED'}
                                </span>
                            </div>

                            <p className="font-tech text-xs text-dim leading-relaxed">
                                {selectedNode.description}
                            </p>

                            {/* Stat Boosts table */}
                            {selectedNode.statBoosts && (
                                <div className="bg-black/60 border border-[#222] p-2.5 rounded-sm space-y-1.5 font-tech text-xs">
                                    <div className="text-[0.6rem] text-gold uppercase tracking-wider font-bold">
                                        STAT MUTATIONS & BOOSTS:
                                    </div>
                                    {selectedNode.statBoosts.hashVelocity && (
                                        <div className="flex justify-between text-dim">
                                            <span>HASH VELOCITY:</span>
                                            <span className="text-white font-mono font-bold">
                                                {selectedNode.statBoosts.hashVelocity}
                                            </span>
                                        </div>
                                    )}
                                    {selectedNode.statBoosts.yieldBoost && (
                                        <div className="flex justify-between text-dim">
                                            <span>STAKING APY BOOST:</span>
                                            <span className="text-resolve font-mono font-bold">
                                                {selectedNode.statBoosts.yieldBoost}
                                            </span>
                                        </div>
                                    )}
                                    {selectedNode.statBoosts.defenseRating && (
                                        <div className="flex justify-between text-dim">
                                            <span>DEFENSE RESILIENCE:</span>
                                            <span className="text-amber-300 font-mono font-bold">
                                                {selectedNode.statBoosts.defenseRating}
                                            </span>
                                        </div>
                                    )}
                                    {selectedNode.statBoosts.mevDampening && (
                                        <div className="flex justify-between text-dim">
                                            <span>MEV EXTRACTION SHIELD:</span>
                                            <span className="text-purple-300 font-mono font-bold">
                                                {selectedNode.statBoosts.mevDampening}
                                            </span>
                                        </div>
                                    )}
                                </div>
                            )}

                            {/* Appearance Effect */}
                            {selectedNode.appearanceEffect && (
                                <div className="bg-black/60 border border-[#222] p-2.5 rounded-sm font-tech text-xs flex justify-between items-center">
                                    <span className="text-dim text-[0.6rem] uppercase">AURA MUTATION:</span>
                                    <span className="text-cyan-400 font-bold">
                                        {selectedNode.appearanceEffect.name}
                                    </span>
                                </div>
                            )}

                            {/* Prerequisites Display */}
                            {selectedNode.prerequisites.length > 0 && (
                                <div className="font-tech text-[0.65rem] text-dim">
                                    <span>PREREQUISITE NODES: </span>
                                    {selectedNode.prerequisites.map((pId, idx) => {
                                        const pNode = EVOLUTION_NODES.find(n => n.id === pId);
                                        const pUnlocked = isUnlocked(pId);
                                        return (
                                            <span
                                                key={pId}
                                                className={`ml-1 font-mono ${
                                                    pUnlocked ? 'text-green-400' : 'text-red-400'
                                                }`}
                                            >
                                                {pNode?.name || pId} {pUnlocked ? '✓' : '✗'}
                                                {idx < selectedNode.prerequisites.length - 1 ? ',' : ''}
                                            </span>
                                        );
                                    })}
                                </div>
                            )}
                        </div>

                        {/* Action / Transmutation Button */}
                        <div className="pt-3 border-t border-[#222] space-y-2">
                            <div className="flex justify-between items-center text-xs font-tech">
                                <span className="text-dim">TRANSMUTATION COST:</span>
                                <span className="font-mono font-bold text-gold tabular-nums text-sm">
                                    {selectedNode.costPDX.toLocaleString()} PDX
                                </span>
                            </div>

                            <button
                                onClick={handleEvolveClick}
                                disabled={
                                    isUnlocked(selectedNode.id) ||
                                    isLocked(selectedNode) ||
                                    pdxBalance < selectedNode.costPDX ||
                                    isEvolving
                                }
                                className={`w-full py-3 px-4 font-mythic font-bold text-xs uppercase tracking-widest border transition-all duration-200 flex items-center justify-center gap-2 rounded-sm ${
                                    isUnlocked(selectedNode.id)
                                        ? 'bg-[#152515] border-green-500/50 text-green-400 cursor-default shadow-[0_0_15px_rgba(34,197,94,0.2)]'
                                        : isLocked(selectedNode)
                                        ? 'bg-[#111] border-[#333] text-dim cursor-not-allowed opacity-60'
                                        : pdxBalance < selectedNode.costPDX
                                        ? 'bg-red-950/20 border-red-500/40 text-red-400 cursor-not-allowed'
                                        : isEvolving
                                        ? 'bg-gold/40 border-gold text-black cursor-wait animate-pulse'
                                        : 'bg-gold text-black border-gold hover:bg-gold/90 shadow-[0_0_20px_rgba(197,179,88,0.4)] active:scale-[0.99]'
                                }`}
                            >
                                {isUnlocked(selectedNode.id) ? (
                                    <>
                                        <span>✓</span> NODE TRANSMUTED & ACTIVE
                                    </>
                                ) : isLocked(selectedNode) ? (
                                    <>
                                        <span>🔒</span> PREREQUISITES REQUIRED
                                    </>
                                ) : pdxBalance < selectedNode.costPDX ? (
                                    <>
                                        <span>✕</span> INSUFFICIENT PDX FUEL
                                    </>
                                ) : isEvolving ? (
                                    <>
                                        <span className="w-2 h-2 rounded-full bg-black animate-ping" />
                                        TRANSMUTING TOKEN ON-CHAIN...
                                    </>
                                ) : (
                                    <>
                                        <span>⚡</span> SPEND {selectedNode.costPDX.toLocaleString()} PDX & EVOLVE
                                    </>
                                )}
                            </button>

                            <p className="font-tech text-[0.6rem] text-dim text-center">
                                Deducts PDX fuel from Keeper reserves to anchor upgrades into immutable ledger.
                            </p>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    );
};

export default EvolutionEngine;
