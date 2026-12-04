import React, { useState, useEffect, useRef } from 'react';
import { TokenType, TokenArmor, EmotionType } from '../types';
import { TOKENS, COLORS } from '../constants';
import { audioService } from '../services/audioService';

interface ArmorForgeProps {
    activeToken: TokenType;
    armors: Record<TokenType, TokenArmor>;
    emotion: EmotionType;
    balance: number;
    pdxBalance: number;
    onSwitchToken: (token: TokenType) => void;
    onUpgradeArmor: (token: TokenType) => Promise<void>;
    onEquipArmor: (token: TokenType, armor: TokenArmor) => void;
}

// Procedural catalog of generator archetypes
const ARCHETYPES = [
    {
        name: 'Quantum Hyper-Lattice Bastion',
        archetype: 'Quantum Lattice',
        encryptionStandard: 'Dilithium-5 Multi-Ring Kyber',
        deflectionRatio: 98.4,
        kineticFirewall: 'Sub-space MEV Disruption Grid',
        auraColor: '#00f3ff',
        description: 'Forged within sub-atomic crystal reactors, deflecting flashloans through multi-dimensional non-linear state verification.'
    },
    {
        name: 'Void-Resonant Sovereign Hull',
        archetype: 'Void Resonator',
        encryptionStandard: 'Post-Quantum Lamport Signature Core',
        deflectionRatio: 99.2,
        kineticFirewall: 'Zero-Knowledge Proof-of-Solvency Shroud',
        auraColor: '#c5b358',
        description: 'Self-repairing dark matter lattice that absorbs network re-organization pressure and redirects energy into staking yields.'
    },
    {
        name: 'Titanium Hex-Mesh Vanguard',
        archetype: 'Kinetic Heavy Armor',
        encryptionStandard: 'SHA-512 Recursive Hash Mesh',
        deflectionRatio: 95.8,
        kineticFirewall: 'Consensus Re-entrancy Deflector',
        auraColor: '#ffd700',
        description: 'Dense interlocking hexagonal barrier offering maximum structural resilience against validator bribe vectors.'
    },
    {
        name: 'Chrono-Stasis Cold Mantle',
        archetype: 'Stasis Shroud',
        encryptionStandard: 'Air-Gapped Merkle-Tree Vault Matrix',
        deflectionRatio: 97.9,
        kineticFirewall: 'Anti-Sybil Proof-of-Time Barrier',
        auraColor: '#9d4edd',
        description: 'Freezes malicious mempool payloads in high-entropy cryptographic suspension before execution reaches the state machine.'
    }
];

const ArmorForge: React.FC<ArmorForgeProps> = ({
    activeToken,
    armors,
    emotion,
    balance,
    pdxBalance,
    onSwitchToken,
    onUpgradeArmor,
    onEquipArmor
}) => {
    const armor = armors[activeToken];
    const canvasRef = useRef<HTMLCanvasElement | null>(null);
    const [isUpgrading, setIsUpgrading] = useState(false);
    const [upgradeSuccessPulse, setUpgradeSuccessPulse] = useState(false);
    const [isGeneratorOpen, setIsGeneratorOpen] = useState(false);
    const [generatedPreview, setGeneratedPreview] = useState<TokenArmor | null>(null);
    const [selectedArchetypeIndex, setSelectedArchetypeIndex] = useState(0);
    const [synthesizing, setSynthesizing] = useState(false);

    // Dynamic upgrade cost: base cost in PDX
    const upgradeCostPDX = Math.round(50 * Math.pow(1.3, armor.tier - 1));

    // Dynamic security grade label
    const getSecurityGrade = (rating: number) => {
        if (rating >= 98.5) return 'GRADE SSS · OMNI-DECILLION';
        if (rating >= 95.0) return 'GRADE SS · SOVEREIGN CITADEL';
        if (rating >= 90.0) return 'GRADE S · QUANTUM HARDENED';
        if (rating >= 85.0) return 'GRADE A · ADVANCED BASTION';
        return 'GRADE B · REINFORCED MESH';
    };

    // Canvas rendering for the AI-generated dynamic visual representation
    useEffect(() => {
        const canvas = canvasRef.current;
        if (!canvas) return;
        const ctx = canvas.getContext('2d');
        if (!ctx) return;

        let animationFrameId: number;
        let angle = 0;

        const render = () => {
            const width = canvas.width;
            const height = canvas.height;
            const centerX = width / 2;
            const centerY = height / 2;

            ctx.clearRect(0, 0, width, height);

            // Background subtle grid
            ctx.strokeStyle = 'rgba(197, 179, 88, 0.05)';
            ctx.lineWidth = 1;
            const gridSize = 25;
            for (let x = 0; x < width; x += gridSize) {
                ctx.beginPath();
                ctx.moveTo(x, 0);
                ctx.lineTo(x, height);
                ctx.stroke();
            }
            for (let y = 0; y < height; y += gridSize) {
                ctx.beginPath();
                ctx.moveTo(0, y);
                ctx.lineTo(width, y);
                ctx.stroke();
            }

            const primaryColor = armor.auraColor || COLORS[emotion] || '#00f3ff';
            const baseRadius = 75;
            const tierMultiplier = Math.min(armor.tier, 8);

            // 1. Outer Hexagonal Kinetic Barrier
            ctx.save();
            ctx.translate(centerX, centerY);
            ctx.rotate(angle * 0.2);
            ctx.strokeStyle = primaryColor;
            ctx.lineWidth = 1.5;
            ctx.shadowColor = primaryColor;
            ctx.shadowBlur = upgradeSuccessPulse ? 25 : 12;

            const hexRadius = baseRadius + 45 + tierMultiplier * 4;
            ctx.beginPath();
            for (let i = 0; i < 6; i++) {
                const a = (i * Math.PI) / 3;
                const hx = hexRadius * Math.cos(a);
                const hy = hexRadius * Math.sin(a);
                if (i === 0) ctx.moveTo(hx, hy);
                else ctx.lineTo(hx, hy);
            }
            ctx.closePath();
            ctx.stroke();

            // Hex vertex energy nodes
            for (let i = 0; i < 6; i++) {
                const a = (i * Math.PI) / 3;
                const hx = hexRadius * Math.cos(a);
                const hy = hexRadius * Math.sin(a);
                ctx.fillStyle = primaryColor;
                ctx.beginPath();
                ctx.arc(hx, hy, 3.5, 0, Math.PI * 2);
                ctx.fill();
            }
            ctx.restore();

            // 2. Middle Cryptographic Lattice Rings (counter-rotating)
            for (let ring = 1; ring <= Math.min(3, armor.tier); ring++) {
                ctx.save();
                ctx.translate(centerX, centerY);
                ctx.rotate(angle * (ring % 2 === 0 ? -0.4 : 0.3) * (0.8 / ring));
                ctx.strokeStyle = ring === 1 ? primaryColor : 'rgba(255, 255, 255, 0.4)';
                ctx.lineWidth = 1;
                ctx.setLineDash([8, 6, 2, 6]);
                ctx.beginPath();
                ctx.arc(0, 0, baseRadius + ring * 18, 0, Math.PI * 2);
                ctx.stroke();
                ctx.restore();
            }

            // 3. Security Rating Energy Arc
            const ratingAngle = (armor.securityRating / 100) * Math.PI * 2;
            ctx.save();
            ctx.translate(centerX, centerY);
            ctx.rotate(-Math.PI / 2);
            ctx.strokeStyle = '#ffd700';
            ctx.lineWidth = 3;
            ctx.shadowColor = '#ffd700';
            ctx.shadowBlur = 10;
            ctx.beginPath();
            ctx.arc(0, 0, baseRadius + 14, 0, ratingAngle);
            ctx.stroke();
            ctx.restore();

            // 4. Inner Token Core Glow & Sigil
            const gradient = ctx.createRadialGradient(centerX, centerY, 10, centerX, centerY, baseRadius);
            gradient.addColorStop(0, primaryColor + '44');
            gradient.addColorStop(0.7, primaryColor + '11');
            gradient.addColorStop(1, 'transparent');
            ctx.fillStyle = gradient;
            ctx.beginPath();
            ctx.arc(centerX, centerY, baseRadius, 0, Math.PI * 2);
            ctx.fill();

            // Token emblem in the core
            ctx.fillStyle = '#ffffff';
            ctx.font = 'bold 24px monospace';
            ctx.textAlign = 'center';
            ctx.textBaseline = 'middle';
            
            const tokenSymbols: Record<TokenType, string> = {
                'BTC': '₿',
                'ETH': 'Ξ',
                'PDX': '◈',
                'USDC': '$'
            };
            ctx.fillText(tokenSymbols[activeToken] || activeToken, centerX, centerY - 6);

            ctx.fillStyle = primaryColor;
            ctx.font = 'bold 10px monospace';
            ctx.fillText(activeToken, centerX, centerY + 18);

            // 5. Radar Scan Sweep
            ctx.save();
            ctx.translate(centerX, centerY);
            ctx.rotate(angle * 0.8);
            const sweepGrad = ctx.createLinearGradient(0, 0, hexRadius, 0);
            sweepGrad.addColorStop(0, 'rgba(0, 243, 255, 0.25)');
            sweepGrad.addColorStop(1, 'transparent');
            ctx.fillStyle = sweepGrad;
            ctx.beginPath();
            ctx.moveTo(0, 0);
            ctx.arc(0, 0, hexRadius, 0, Math.PI / 6);
            ctx.closePath();
            ctx.fill();
            ctx.restore();

            angle += 0.025;
            animationFrameId = requestAnimationFrame(render);
        };

        render();

        return () => {
            cancelAnimationFrame(animationFrameId);
        };
    }, [activeToken, armor, emotion, upgradeSuccessPulse]);

    // Handle connected blockchain upgrade transaction
    const handleUpgradeClick = async () => {
        if (isUpgrading) return;
        setIsUpgrading(true);
        try {
            audioService.emitForging();
            await onUpgradeArmor(activeToken);
            setUpgradeSuccessPulse(true);
            setTimeout(() => setUpgradeSuccessPulse(false), 2000);
        } catch (err) {
            console.error('Upgrade transaction failed:', err);
        } finally {
            setIsUpgrading(false);
        }
    };

    // Synthesize new AI armor
    const handleSynthesizeArmor = () => {
        setSynthesizing(true);
        audioService.emitCreation('resolve');
        setTimeout(() => {
            const template = ARCHETYPES[selectedArchetypeIndex];
            const randomVariance = (Math.random() * 2.5 - 1.25);
            const newSecurityRating = Math.min(99.9, Math.max(85, parseFloat((armor.securityRating + randomVariance).toFixed(1))));
            
            const newArmor: TokenArmor = {
                token: activeToken,
                armorName: `${activeToken} ${template.name}`,
                archetype: template.archetype,
                tier: Math.max(1, armor.tier),
                securityRating: newSecurityRating,
                encryptionStandard: template.encryptionStandard,
                deflectionRatio: template.deflectionRatio,
                kineticFirewall: template.kineticFirewall,
                integrityStatus: 100,
                equipped: false,
                auraColor: template.auraColor,
                description: template.description
            };
            setGeneratedPreview(newArmor);
            setSynthesizing(false);
            audioService.emitCreation('triumph');
        }, 800);
    };

    const handleEquipGenerated = () => {
        if (!generatedPreview) return;
        onEquipArmor(activeToken, { ...generatedPreview, equipped: true });
        audioService.emitForging();
        setIsGeneratorOpen(false);
        setGeneratedPreview(null);
    };

    return (
        <div className="flex flex-col h-full bg-[#050508]/90 text-white overflow-y-auto p-4 space-y-4 scrollbar-thin scrollbar-thumb-gray-800">
            {/* Header: Title and Token Selector */}
            <div className="flex flex-wrap items-center justify-between gap-3 border-b border-gold/30 pb-3 shrink-0">
                <div className="flex items-center gap-3">
                    <div className="w-3 h-3 rounded-full bg-gold shadow-[0_0_8px_#ffd700]" />
                    <div>
                        <h2 className="font-mythic font-bold text-gold text-base tracking-widest uppercase">
                            ARMOR FORGE &middot; TOKEN DEFENSE MATRIX
                        </h2>
                        <p className="font-tech text-[0.65rem] text-dim">
                            AI-GENERATED CRYPTOGRAPHIC SHIELDING &middot; ON-CHAIN INTEGRITY HARNESS
                        </p>
                    </div>
                </div>

                {/* Token Selector Tabs */}
                <div className="flex items-center gap-1.5 p-1 bg-black/70 border border-[#333] rounded">
                    {TOKENS.map(t => (
                        <button
                            key={t}
                            onClick={() => onSwitchToken(t)}
                            className={`px-3 py-1 font-tech text-xs tracking-wider transition-all rounded-sm ${
                                activeToken === t
                                    ? 'bg-gold text-black font-bold shadow-[0_0_10px_rgba(197,179,88,0.4)]'
                                    : 'text-dim hover:text-white hover:bg-white/5'
                            }`}
                        >
                            {t}
                        </button>
                    ))}
                </div>
            </div>

            {/* Main Stage Grid: Left = Visualizer Canvas, Right = Defense HUD */}
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-4 items-stretch">
                {/* Visual Representation (Left 6 cols) */}
                <div className="lg:col-span-6 bg-black/60 border border-gold/30 p-4 flex flex-col items-center justify-between relative shadow-[inset_0_0_30px_rgba(0,0,0,0.8)] overflow-hidden rounded-sm">
                    {/* Top status overlay in canvas */}
                    <div className="w-full flex justify-between items-center text-xs font-tech z-10">
                        <span className="text-dim">
                            HULL RESIDUAL: <strong className="text-resolve font-mono tabular-nums">{armor.integrityStatus}%</strong>
                        </span>
                        <span className="text-gold font-bold tracking-widest">
                            TIER {armor.tier}
                        </span>
                    </div>

                    {/* Canvas Display */}
                    <div className="relative my-2 w-full flex justify-center items-center">
                        <canvas
                            ref={canvasRef}
                            width={340}
                            height={340}
                            className="max-w-full h-auto drop-shadow-[0_0_20px_rgba(0,243,255,0.2)]"
                        />
                        {/* Floating live security badge */}
                        <div className="absolute bottom-2 bg-black/85 border border-[#333] px-3 py-1 text-center font-tech text-xs rounded shadow-lg backdrop-blur-sm">
                            <span className="text-dim text-[0.6rem] block">SECURITY RATING</span>
                            <span className="text-white font-mono font-bold text-sm tabular-nums text-gold">
                                {armor.securityRating.toFixed(1)}%
                            </span>
                        </div>
                    </div>

                    {/* Canvas Bottom Legend */}
                    <div className="w-full pt-2 border-t border-[#222] flex justify-between items-center text-[0.65rem] font-tech text-dim">
                        <span>RADAR FREQUENCY: 14.8 GHz</span>
                        <span className="text-resolve">{getSecurityGrade(armor.securityRating)}</span>
                    </div>
                </div>

                {/* Defense Status & Upgrade Controls (Right 6 cols) */}
                <div className="lg:col-span-6 flex flex-col justify-between space-y-3 bg-[#0a0a0d] border border-[#333] p-4 rounded-sm">
                    {/* Active Armor Meta */}
                    <div className="border-b border-[#222] pb-3">
                        <div className="flex justify-between items-start">
                            <div>
                                <span className="font-tech text-[0.6rem] text-gold tracking-widest uppercase block mb-1">
                                    ACTIVE EQUIPPED ARMOR
                                </span>
                                <h3 className="font-mythic font-bold text-white text-base">
                                    {armor.armorName}
                                </h3>
                                <p className="font-tech text-xs text-dim mt-1">
                                    {armor.description}
                                </p>
                            </div>
                            <span className="font-tech text-[0.6rem] px-2 py-0.5 border border-resolve/50 bg-resolve/10 text-resolve uppercase rounded-sm">
                                {armor.archetype}
                            </span>
                        </div>
                    </div>

                    {/* Telemetry Stats Table */}
                    <div className="space-y-2 py-1 font-tech text-xs">
                        <div className="flex justify-between items-center border-b border-[#1a1a20] pb-1.5">
                            <span className="text-dim">ENCRYPTION STANDARD:</span>
                            <span className="text-white font-mono text-right">{armor.encryptionStandard}</span>
                        </div>
                        <div className="flex justify-between items-center border-b border-[#1a1a20] pb-1.5">
                            <span className="text-dim">DEFLECTION RATIO:</span>
                            <span className="text-resolve font-mono tabular-nums font-bold">
                                {armor.deflectionRatio.toFixed(1)}% RE-ENTRANCY SHIELD
                            </span>
                        </div>
                        <div className="flex justify-between items-center border-b border-[#1a1a20] pb-1.5">
                            <span className="text-dim">KINETIC FIREWALL:</span>
                            <span className="text-white font-mono">{armor.kineticFirewall}</span>
                        </div>
                        <div className="flex justify-between items-center border-b border-[#1a1a20] pb-1.5">
                            <span className="text-dim">TOKEN BALANCE IN FORGE:</span>
                            <span className="text-white font-mono tabular-nums">
                                {balance.toFixed(4)} {activeToken}
                            </span>
                        </div>
                        <div className="flex justify-between items-center">
                            <span className="text-dim">PDX PROTOCOL FUEL:</span>
                            <span className="text-gold font-mono tabular-nums">
                                {pdxBalance.toLocaleString()} PDX
                            </span>
                        </div>
                    </div>

                    {/* Action Buttons: Upgrade Armor (Blockchain TX) & Generate Armor */}
                    <div className="pt-2 space-y-2 border-t border-[#222]">
                        <button
                            onClick={handleUpgradeClick}
                            disabled={isUpgrading}
                            className={`w-full py-3 px-4 font-mythic font-bold text-xs uppercase tracking-widest border transition-all duration-200 flex items-center justify-center gap-2 ${
                                isUpgrading
                                    ? 'bg-[#333] border-[#555] text-dim cursor-wait'
                                    : 'bg-gold text-black border-gold hover:bg-gold/90 shadow-[0_0_20px_rgba(197,179,88,0.3)] active:scale-[0.99]'
                            }`}
                        >
                            {isUpgrading ? (
                                <>
                                    <span className="w-2 h-2 rounded-full bg-black animate-ping" />
                                    TRANSACTING ON-CHAIN UPGRADE...
                                </>
                            ) : (
                                <>
                                    <svg className="w-4 h-4 text-black" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M13 10V3L4 14h7v7l9-11h-7z" />
                                    </svg>
                                    UPGRADE ARMOR &middot; INCREASES SECURITY RATING (+3.5%)
                                </>
                            )}
                        </button>

                        <div className="flex items-center justify-between text-[0.65rem] font-tech text-dim px-1">
                            <span>UPGRADE GAS FEE: <strong className="text-gold font-mono tabular-nums">{upgradeCostPDX} PDX</strong></span>
                            <span>CONNECTED BLOCKCHAIN VERIFICATION</span>
                        </div>

                        {/* Open AI Armor Generator Button */}
                        <button
                            onClick={() => setIsGeneratorOpen(true)}
                            className="w-full py-2 px-3 border border-[#333] hover:border-gold/50 bg-black/40 hover:bg-gold/5 text-dim hover:text-white font-tech text-xs tracking-wider transition-all rounded-sm flex items-center justify-center gap-2"
                        >
                            <svg className="w-3.5 h-3.5 text-gold" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19.428 15.428a2 2 0 00-1.022-.547l-2.387-.477a6 6 0 00-3.86.517l-.318.158a6 6 0 01-3.86.517L6.05 15.21a2 2 0 00-1.806.547M8 4h8l-1 1v5.172a2 2 0 00.586 1.414l5 5c1.26 1.26.367 3.414-1.415 3.414H4.828c-1.782 0-2.674-2.154-1.414-3.414l5-5A2 2 0 009 10.172V5L8 4z" />
                            </svg>
                            GENERATE NEW ARMOR BLUEPRINT (AI SYNTHESIZER)
                        </button>
                    </div>
                </div>
            </div>

            {/* AI Generator Modal Drawer */}
            {isGeneratorOpen && (
                <div className="fixed inset-0 z-50 bg-black/85 backdrop-blur-md flex items-center justify-center p-4">
                    <div className="bg-[#09090c] border border-gold/40 max-w-xl w-full p-6 space-y-4 shadow-[0_0_50px_rgba(0,0,0,0.9)] relative">
                        {/* Modal Header */}
                        <div className="flex justify-between items-center border-b border-[#333] pb-3">
                            <div className="flex items-center gap-2">
                                <span className="w-2 h-2 bg-resolve rounded-full" />
                                <h3 className="font-mythic font-bold text-gold text-sm tracking-widest uppercase">
                                    AI ARMOR SYNTHESIZER &middot; {activeToken}
                                </h3>
                            </div>
                            <button
                                onClick={() => {
                                    setIsGeneratorOpen(false);
                                    setGeneratedPreview(null);
                                }}
                                className="text-dim hover:text-white font-tech text-xs"
                            >
                                [ CLOSE &times; ]
                            </button>
                        </div>

                        {/* Select Archetype */}
                        <div>
                            <label className="font-tech text-xs text-dim block mb-2 uppercase tracking-wider">
                                1. Select Cryptographic Archetype
                            </label>
                            <div className="grid grid-cols-2 gap-2">
                                {ARCHETYPES.map((arch, idx) => (
                                    <button
                                        key={arch.name}
                                        onClick={() => setSelectedArchetypeIndex(idx)}
                                        className={`p-2.5 text-left border rounded-sm font-tech text-xs transition-all ${
                                            selectedArchetypeIndex === idx
                                                ? 'border-gold bg-gold/10 text-white shadow-[0_0_10px_rgba(197,179,88,0.2)]'
                                                : 'border-[#222] bg-black/40 text-dim hover:text-white'
                                        }`}
                                    >
                                        <div className="font-bold text-white text-[0.7rem]">{arch.name}</div>
                                        <div className="text-[0.6rem] text-gold mt-0.5">{arch.archetype}</div>
                                    </button>
                                ))}
                            </div>
                        </div>

                        {/* Generate Trigger */}
                        <button
                            onClick={handleSynthesizeArmor}
                            disabled={synthesizing}
                            className={`w-full py-2.5 font-mythic font-bold text-xs uppercase tracking-widest border transition-all ${
                                synthesizing
                                    ? 'bg-[#222] border-[#444] text-dim cursor-wait'
                                    : 'bg-resolve/10 border-resolve text-resolve hover:bg-resolve hover:text-black shadow-[0_0_15px_rgba(0,243,255,0.2)]'
                            }`}
                        >
                            {synthesizing ? 'SYNTHESIZING NEURAL SHIELD BLUEPRINT...' : 'RUN AI GENERATOR SEQUENCE'}
                        </button>

                        {/* Preview of newly generated armor */}
                        {generatedPreview && (
                            <div className="bg-black/70 border border-gold/40 p-4 space-y-2 rounded-sm font-tech text-xs animate-fadeIn">
                                <div className="flex justify-between items-center text-gold font-bold">
                                    <span>{generatedPreview.armorName}</span>
                                    <span className="text-resolve font-mono tabular-nums">
                                        SEC: {generatedPreview.securityRating.toFixed(1)}%
                                    </span>
                                </div>
                                <p className="text-dim text-[0.65rem] leading-relaxed">
                                    {generatedPreview.description}
                                </p>
                                <div className="grid grid-cols-2 gap-2 text-[0.65rem] pt-1 text-dim border-t border-[#222]">
                                    <div>ENCRYPTION: <strong className="text-white">{generatedPreview.encryptionStandard}</strong></div>
                                    <div>DEFLECTION: <strong className="text-white">{generatedPreview.deflectionRatio}%</strong></div>
                                </div>
                                <button
                                    onClick={handleEquipGenerated}
                                    className="w-full mt-2 py-2 bg-gold text-black font-mythic font-bold text-xs uppercase tracking-widest hover:bg-gold/90 transition-all shadow-[0_0_15px_rgba(197,179,88,0.3)]"
                                >
                                    EQUIP ARMOR ONTO {activeToken}
                                </button>
                            </div>
                        )}
                    </div>
                </div>
            )}
        </div>
    );
};

export default ArmorForge;
