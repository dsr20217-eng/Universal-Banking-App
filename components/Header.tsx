import React from 'react';

export type MainViewMode = 'DIRECTORY' | 'TRANSFER' | 'TOKEN_FORGE' | 'ORIGIN_IP' | 'SYS_MATRIX' | 'ETHER' | 'EVOLUTION' | 'ARMOR' | 'SHIELD' | 'ARCHWAVE' | 'WAIVER';

interface HeaderProps {
    activeView?: MainViewMode;
    onSelectView?: (view: MainViewMode) => void;
    liveConnected?: boolean;
}

const NAV_ITEMS: { id: MainViewMode; label: string }[] = [
    { id: 'DIRECTORY', label: 'A-Z Directory' },
    { id: 'TRANSFER', label: 'Transfer Hub' },
    { id: 'TOKEN_FORGE', label: 'Token Forge' },
    { id: 'ORIGIN_IP', label: 'Origin & IP DB' },
    { id: 'SYS_MATRIX', label: 'Sys Matrix' },
    { id: 'ETHER', label: 'The Ether' },
    { id: 'EVOLUTION', label: 'Evolution' },
    { id: 'ARMOR', label: 'Armor Forge' },
    { id: 'SHIELD', label: 'Nitro Shield' },
    { id: 'ARCHWAVE', label: 'Archwave' },
    { id: 'WAIVER', label: 'Live & Waiver' }
];

const Header: React.FC<HeaderProps> = ({ activeView = 'DIRECTORY', onSelectView, liveConnected = true }) => {
    return (
        <header className="h-[60px] border-b border-gold/30 flex items-center justify-between gap-8 px-6 bg-[#050505] z-50 relative shrink-0 overflow-x-auto">
            {/* Zone 1: Brand Wordmark */}
            <div className="font-mythic font-bold text-lg text-gold tracking-wider whitespace-nowrap shrink-0">
                PLEXUS DECILLION
            </div>

            {/* Zone 2: Clean Single-Line Navigation */}
            {onSelectView && (
                <nav className="flex items-center gap-5 text-xs font-medium" aria-label="Workspace Navigation">
                    {NAV_ITEMS.map((item) => {
                        const isActive = activeView === item.id;
                        return (
                            <button
                                key={item.id}
                                onClick={() => onSelectView(item.id)}
                                className={`py-1.5 border-b-2 transition-colors whitespace-nowrap shrink-0 ${
                                    isActive
                                        ? 'border-gold text-white font-semibold'
                                        : 'border-transparent text-dim hover:text-white'
                                }`}
                            >
                                {item.label}
                            </button>
                        );
                    })}
                </nav>
            )}

            {/* Zone 3: Single Primary Status / Action */}
            <div className="flex items-center gap-3 shrink-0">
                <button
                    onClick={() => onSelectView?.('TRANSFER')}
                    className="px-4 py-1.5 text-xs font-semibold bg-gold text-black rounded hover:bg-gold/90 transition-colors whitespace-nowrap shrink-0"
                >
                    {liveConnected ? 'Live Transfer' : 'Connecting...'}
                </button>
            </div>
        </header>
    );
};

export default Header;
