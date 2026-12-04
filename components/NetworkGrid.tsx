
import React, { useState, useMemo } from 'react';
import { NETWORK_APPS } from '../appsData';
import { EmotionType } from '../types';
import { audioService } from '../services/audioService';

interface NetworkGridProps {
    emotion: EmotionType;
    onConnect: (appName: string) => void;
}

const NetworkGrid: React.FC<NetworkGridProps> = ({ emotion, onConnect }) => {
    const [searchTerm, setSearchTerm] = useState('');
    const [connecting, setConnecting] = useState<string | null>(null);
    const [connectedApps, setConnectedApps] = useState<Set<string>>(new Set());

    const filteredApps = useMemo(() => {
        return NETWORK_APPS.filter(app => 
            app.name.toLowerCase().includes(searchTerm.toLowerCase()) ||
            app.description.toLowerCase().includes(searchTerm.toLowerCase())
        );
    }, [searchTerm]);

    const handleConnect = (appName: string) => {
        if (connectedApps.has(appName)) return;
        
        setConnecting(appName);
        audioService.emitCreation(emotion); // Sound effect on click
        
        setTimeout(() => {
            setConnectedApps(prev => new Set(prev).add(appName));
            setConnecting(null);
            audioService.emitForging(); // Sound effect on success
            onConnect(appName); // Trigger blockchain interaction
        }, 1500);
    };

    return (
        <div className="absolute inset-0 flex flex-col bg-black/80 backdrop-blur-md z-40 overflow-hidden">
            {/* Control Bar */}
            <div className="flex justify-between items-center p-4 border-b border-[#333] bg-[#050505] shrink-0">
                <div className="flex items-center gap-2 flex-1 max-w-md">
                    <span className="text-gold font-mythic text-[0.8rem]">::</span>
                    <input 
                        type="text" 
                        placeholder="SEARCH NEURAL NODES..." 
                        value={searchTerm}
                        onChange={(e) => setSearchTerm(e.target.value)}
                        className="bg-transparent border-b border-[#333] text-white font-tech text-[0.7rem] w-full p-1 focus:border-[var(--primary-glow)] focus:outline-none transition-colors"
                    />
                </div>
                <div className="flex gap-4 text-[0.6rem] font-tech text-dim">
                    <span>TOTAL_NODES: {NETWORK_APPS.length}</span>
                    <span>ACTIVE_LINKS: <span className="text-[var(--primary-glow)]">{connectedApps.size}</span></span>
                    <span>NET_INTEGRITY: 99.9%</span>
                </div>
            </div>

            {/* Grid Area */}
            <div className="flex-1 overflow-y-auto p-6 scrollbar-thin scrollbar-thumb-gray-700">
                <div className="grid grid-cols-1 md:grid-cols-2 gap-4 pb-20">
                    {filteredApps.map((app, i) => {
                        const isConnected = connectedApps.has(app.name);
                        const isConnecting = connecting === app.name;
                        
                        return (
                            <div 
                                key={i}
                                className={`group relative border bg-[#080808] p-4 transition-all duration-300 flex flex-col justify-between
                                    ${isConnected 
                                        ? 'border-[var(--primary-glow)] shadow-[0_0_15px_rgba(0,243,255,0.15)]' 
                                        : 'border-[#333] hover:border-gold/50 hover:shadow-[0_0_15px_rgba(197,179,88,0.1)]'
                                    }`}
                            >
                                {/* Active State Indicator */}
                                {isConnected && (
                                    <div className="absolute top-0 right-0 p-1 bg-[var(--primary-glow)] text-black text-[0.5rem] font-bold font-tech px-2">
                                        LINKED
                                    </div>
                                )}

                                <div>
                                    <div className="flex justify-between items-start mb-2">
                                        <h3 className={`font-mythic text-[0.85rem] tracking-wider uppercase pr-2 transition-colors ${isConnected ? 'text-[var(--primary-glow)]' : 'text-gold group-hover:text-white'}`}>
                                            {app.name}
                                        </h3>
                                        <div className="text-[0.55rem] font-tech text-dim border border-[#222] px-1 bg-black">
                                            ID: {(i + 100).toString(16).toUpperCase()}
                                        </div>
                                    </div>
                                    <p className="font-tech text-[0.65rem] text-[#888] leading-relaxed mb-4 group-hover:text-[#aaa]">
                                        {app.description}
                                    </p>
                                </div>

                                <div className="border-t border-[#222] pt-3 mt-2 flex justify-between items-center">
                                    <div className="flex flex-col">
                                        <span className="text-[0.5rem] text-dim font-tech uppercase">Last Sync</span>
                                        <span className="text-[0.6rem] text-resolve font-tech">
                                            {new Date(app.lastAccessTime).toLocaleDateString()}
                                        </span>
                                    </div>
                                    
                                    <button 
                                        disabled={isConnected || isConnecting}
                                        onClick={() => handleConnect(app.name)}
                                        className={`px-4 py-1 border text-[0.6rem] font-tech uppercase tracking-widest transition-all
                                            ${isConnected 
                                                ? 'bg-[var(--primary-glow)]/10 border-[var(--primary-glow)] text-[var(--primary-glow)] cursor-default' 
                                                : isConnecting
                                                    ? 'bg-gold/10 border-gold text-gold cursor-wait animate-pulse'
                                                    : 'bg-transparent border-dim text-dim hover:border-[var(--primary-glow)] hover:text-[var(--primary-glow)] hover:bg-[var(--primary-glow)]/10'
                                            }`}
                                    >
                                        {isConnected ? 'SIGNAL ACTIVE' : isConnecting ? 'HANDSHAKING...' : 'CONNECT'}
                                    </button>
                                </div>
                            </div>
                        );
                    })}
                    
                    {filteredApps.length === 0 && (
                        <div className="col-span-full text-center py-20 border border-dashed border-[#333]">
                            <div className="font-mythic text-gold text-lg">NO SIGNAL DETECTED</div>
                            <div className="font-tech text-dim text-xs mt-2">Adjust search parameters to locate nodes.</div>
                        </div>
                    )}
                </div>
            </div>
        </div>
    );
};

export default NetworkGrid;
