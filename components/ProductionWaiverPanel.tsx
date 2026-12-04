import React, { useState } from 'react';
import { ShieldCheck, Globe, Download, RefreshCw, CheckCircle2 } from 'lucide-react';
import type { PlayWaiverStatus } from '../types';

interface ProductionWaiverPanelProps {
    playWaiver: PlayWaiverStatus;
    liveNetworkCount: number;
    onlineNetworkCount: number;
    marketSource: 'live' | 'cached';
    fxSource: 'live' | 'cached';
    onToggleWaiver: (waived: boolean) => Promise<void>;
    onRefreshAllLive: () => void;
}

const ProductionWaiverPanel: React.FC<ProductionWaiverPanelProps> = ({
    playWaiver,
    liveNetworkCount,
    onlineNetworkCount,
    marketSource,
    fxSource,
    onToggleWaiver,
    onRefreshAllLive
}) => {
    const [toggling, setToggling] = useState(false);

    const handleToggle = async () => {
        setToggling(true);
        try {
            await onToggleWaiver(!playWaiver.waived);
        } finally {
            setToggling(false);
        }
    };

    const handleExportBundle = () => {
        const bundle = {
            application: 'PLEXUS DECILLION',
            distributionMode: playWaiver.distributionMode,
            googlePlayCreatorEligibilityWaived: playWaiver.waived,
            waiverId: playWaiver.waiverId,
            acknowledgedAt: playWaiver.acknowledgedAt,
            exemptions: playWaiver.exemptions,
            manifestUrl: `${window.location.origin}/manifest.webmanifest`,
            assetLinksUrl: `${window.location.origin}/.well-known/assetlinks.json`,
            endpoints: {
                health: '/api/health',
                liveMarkets: '/api/live/markets',
                liveFx: '/api/live/fx',
                liveNetworks: '/api/live/networks',
                universalTransfer: '/api/transfer',
                linkedAccounts: '/api/accounts/link'
            }
        };
        const blob = new Blob([JSON.stringify(bundle, null, 2)], { type: 'application/json' });
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `plexus-production-distribution-waiver.json`;
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        URL.revokeObjectURL(url);
    };

    return (
        <div className="flex flex-col h-full bg-[#050508] text-[#e0e0e0] overflow-y-auto p-6 space-y-6">
            <div className="flex flex-wrap items-center justify-between gap-4 border-b border-gold/25 pb-4">
                <div>
                    <h2 className="font-mythic text-base font-bold text-gold tracking-wider">
                        Live Internet Connectivity &amp; Distribution Waiver Configuration
                    </h2>
                    <p className="text-xs text-dim mt-1">
                        Production full-stack runtime, Open-Web Direct Distribution, and Google Play Creator Eligibility Program waiver controls.
                    </p>
                </div>

                <div className="flex items-center gap-2">
                    <button
                        onClick={onRefreshAllLive}
                        className="px-3 py-2 text-xs border border-[#30303a] hover:border-resolve text-white rounded transition-colors flex items-center gap-1.5 whitespace-nowrap"
                    >
                        <RefreshCw className="w-3.5 h-3.5" />
                        <span>Verify Live Connections</span>
                    </button>
                    <button
                        onClick={handleExportBundle}
                        className="px-3 py-2 text-xs bg-gold text-black font-semibold rounded hover:bg-gold/90 transition-colors flex items-center gap-1.5 whitespace-nowrap"
                    >
                        <Download className="w-3.5 h-3.5" />
                        <span>Export Waiver Manifest</span>
                    </button>
                </div>
            </div>

            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                {/* Google Play Creator Eligibility Waiver Card */}
                <div className="border border-[#282834] bg-[#09090e] p-5 space-y-4">
                    <div className="flex items-start justify-between gap-3">
                        <div className="flex items-center gap-2.5">
                            <ShieldCheck className="w-5 h-5 text-gold shrink-0" />
                            <div>
                                <h3 className="font-mythic text-sm font-bold text-white">
                                    Google Play Creator Eligibility Program Waiver
                                </h3>
                                <div className="text-xs font-mono text-dim mt-0.5">
                                    Waiver ID: {playWaiver.waiverId}
                                </div>
                            </div>
                        </div>
                        <span className={`text-xs font-mono font-semibold ${playWaiver.waived ? 'text-emerald-400' : 'text-amber-400'}`}>
                            {playWaiver.waived ? 'WAIVED · OPEN WEB' : 'RESTRICTED'}
                        </span>
                    </div>

                    <p className="text-xs text-[#a8aebf] leading-relaxed">
                        Operates Plexus Decillion directly on the live Internet as a Progressive Web App and Full-Stack Sovereign Service, bypassing Play Console closed-testing gates and Play Billing exclusivity so all crypto, A-Z wallet, bank, and prepaid rails execute freely.
                    </p>

                    <div className="space-y-2 border-t border-[#1c1c24] pt-3">
                        {playWaiver.exemptions.map((item) => (
                            <div key={item} className="flex items-start gap-2 text-xs text-[#d4d8e4]">
                                <CheckCircle2 className="w-3.5 h-3.5 text-emerald-400 shrink-0 mt-0.5" />
                                <span>{item}</span>
                            </div>
                        ))}
                    </div>

                    <div className="pt-3 border-t border-[#1c1c24] flex items-center justify-between">
                        <span className="text-xs text-dim font-mono">
                            Updated: {new Date(playWaiver.acknowledgedAt).toLocaleString()}
                        </span>
                        <button
                            onClick={handleToggle}
                            disabled={toggling}
                            className={`px-4 py-2 text-xs font-semibold rounded border transition-colors ${
                                playWaiver.waived
                                    ? 'border-gold/50 bg-gold/15 text-gold hover:bg-gold hover:text-black'
                                    : 'border-resolve bg-resolve text-black'
                            }`}
                        >
                            {toggling ? 'Updating...' : playWaiver.waived ? 'Waiver Active (Open Web)' : 'Activate Play Eligibility Waiver'}
                        </button>
                    </div>
                </div>

                {/* Live Internet & Production Runtime Status */}
                <div className="border border-[#282834] bg-[#09090e] p-5 space-y-4">
                    <div className="flex items-center gap-2.5">
                        <Globe className="w-5 h-5 text-resolve shrink-0" />
                        <div>
                            <h3 className="font-mythic text-sm font-bold text-white">
                                Live Internet &amp; Production Build Matrix
                            </h3>
                            <div className="text-xs text-dim mt-0.5">
                                Single-origin Express + Vite full-stack server on Port 3000
                            </div>
                        </div>
                    </div>

                    <div className="divide-y divide-[#1a1a22] text-xs font-mono tabular-nums">
                        <div className="py-2.5 flex justify-between">
                            <span className="text-dim">Live Crypto Price Oracle (CoinGecko)</span>
                            <span className={marketSource === 'live' ? 'text-emerald-400' : 'text-gold'}>
                                {marketSource === 'live' ? 'LIVE CONNECTED' : 'CACHED READY'}
                            </span>
                        </div>
                        <div className="py-2.5 flex justify-between">
                            <span className="text-dim">Live Global Fiat FX Feed (Open ER-API)</span>
                            <span className={fxSource === 'live' ? 'text-emerald-400' : 'text-gold'}>
                                {fxSource === 'live' ? 'LIVE CONNECTED' : 'CACHED READY'}
                            </span>
                        </div>
                        <div className="py-2.5 flex justify-between">
                            <span className="text-dim">Mainnet RPC Probes Online</span>
                            <span className="text-resolve">
                                {onlineNetworkCount} / {liveNetworkCount || 10} CHAINS VERIFIED
                            </span>
                        </div>
                        <div className="py-2.5 flex justify-between">
                            <span className="text-dim">PWA Manifest</span>
                            <a href="/manifest.webmanifest" target="_blank" rel="noopener noreferrer" className="text-gold hover:underline">
                                /manifest.webmanifest
                            </a>
                        </div>
                        <div className="py-2.5 flex justify-between">
                            <span className="text-dim">Open-Web Digital Asset Links</span>
                            <a href="/.well-known/assetlinks.json" target="_blank" rel="noopener noreferrer" className="text-gold hover:underline">
                                /.well-known/assetlinks.json
                            </a>
                        </div>
                        <div className="py-2.5 flex justify-between">
                            <span className="text-dim">Server Health Endpoint</span>
                            <a href="/api/health" target="_blank" rel="noopener noreferrer" className="text-gold hover:underline">
                                /api/health
                            </a>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    );
};

export default ProductionWaiverPanel;
