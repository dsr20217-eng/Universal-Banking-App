import React, { useState } from 'react';
import { ShieldCheck, ShieldOff, Zap } from 'lucide-react';
import { NitroShieldState } from '../types';
import { SHIELD_EVOLUTION_STAGES } from '../services/nitroShieldClient';
import { ShieldGuardianArt } from './NitroVpnShield';

interface StealthModuleProps {
    shield: NitroShieldState;
    onToggleShield: (enabled: boolean) => Promise<void>;
    onOpenShieldView: () => void;
}

const StealthModule: React.FC<StealthModuleProps> = ({
    shield,
    onToggleShield,
    onOpenShieldView
}) => {
    const [switching, setSwitching] = useState(false);
    const spec = SHIELD_EVOLUTION_STAGES[shield.evolutionStage - 1] || SHIELD_EVOLUTION_STAGES[0];
    const armedCount = shield.modules.filter((m) => m.unlockStage <= shield.evolutionStage && m.enabled).length;

    const handleToggle = async () => {
        setSwitching(true);
        try {
            await onToggleShield(!shield.enabled);
        } finally {
            setSwitching(false);
        }
    };

    return (
        <div
            className={`p-3.5 border rounded-lg transition-all duration-300 ${
                shield.enabled
                    ? 'border-resolve/50 bg-[#070c12]'
                    : 'border-white/15 bg-[#050508]'
            }`}
        >
            <div className="flex items-center justify-between gap-2 mb-2.5">
                <div className="flex items-center gap-1.5 min-w-0">
                    {shield.enabled ? (
                        <ShieldCheck className="w-4 h-4 shrink-0" style={{ color: spec.primaryColor }} />
                    ) : (
                        <ShieldOff className="w-4 h-4 text-dim shrink-0" />
                    )}
                    <span className="font-mythic text-xs tracking-wider text-white truncate">
                        NITRO VPN SHIELD
                    </span>
                </div>

                {/* Single Master Switch */}
                <button
                    type="button"
                    role="switch"
                    aria-checked={shield.enabled}
                    disabled={switching}
                    onClick={handleToggle}
                    className={`flex items-center gap-1.5 px-2 py-1 rounded border text-[11px] font-mono transition-colors shrink-0 cursor-pointer ${
                        shield.enabled
                            ? 'border-resolve bg-resolve/15 text-resolve'
                            : 'border-white/20 bg-white/5 text-dim hover:text-white'
                    }`}
                >
                    <span
                        className="w-2.5 h-2.5 rounded-sm transition-colors"
                        style={{ backgroundColor: shield.enabled ? spec.primaryColor : '#6b7280' }}
                    />
                    <span>{switching ? '...' : shield.enabled ? 'ON' : 'OFF'}</span>
                </button>
            </div>

            <div className="bg-[#030407] border border-white/10 rounded p-2.5 flex items-center gap-3">
                <div className="shrink-0">
                    <ShieldGuardianArt stage={shield.evolutionStage} enabled={shield.enabled} size={46} />
                </div>
                <div className="min-w-0 flex-1 space-y-1">
                    <div className="flex items-center justify-between text-xs">
                        <span className="font-semibold text-white truncate">{spec.name}</span>
                        <span className="font-mono text-[11px] text-dim tabular-nums">S{shield.evolutionStage}/5</span>
                    </div>
                    <div className="w-full h-1.5 bg-white/10 rounded overflow-hidden">
                        <div
                            className="h-full transition-all duration-300"
                            style={{
                                width: `${shield.enabled ? shield.nitroChargePct : 12}%`,
                                background: shield.enabled ? spec.primaryColor : '#4b5563'
                            }}
                        />
                    </div>
                    <div className="font-mono text-[11px] text-dim tabular-nums truncate">
                        {armedCount}/{shield.modules.length} modules · Blocked: {shield.blockedCount}
                    </div>
                </div>
            </div>

            <button
                type="button"
                onClick={onOpenShieldView}
                className="mt-2.5 w-full py-1.5 px-2.5 rounded bg-[#0c0e16] border border-white/15 hover:border-gold text-xs font-medium text-white flex items-center justify-center gap-1.5 transition-colors"
            >
                <Zap className="w-3.5 h-3.5 text-gold" />
                <span>Manage Shield &amp; Evolutions</span>
            </button>
        </div>
    );
};

export default StealthModule;
