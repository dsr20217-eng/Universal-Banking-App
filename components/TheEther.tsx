
import React, { useState } from 'react';
import { EmotionType, TransactionNode } from '../types';
import { COLORS } from '../constants';
import NetworkGrid from './NetworkGrid';

interface TheEtherProps {
    mempool: TransactionNode[];
    emotion: EmotionType;
    oracleMessage: string;
    onSetEmotion: (e: EmotionType) => void;
    onMine: () => void;
    onAppConnect: (appName: string) => void;
}

type ViewMode = 'FLUX' | 'NETWORK';

const TheEther: React.FC<TheEtherProps> = ({ mempool, emotion, oracleMessage, onSetEmotion, onMine, onAppConnect }) => {
    const [viewMode, setViewMode] = useState<ViewMode>('FLUX');
    
    // Determine animation speed class based on emotion
    const getAnimClass = () => {
        if (emotion === 'rage') return 'animate-float-fast';
        if (emotion === 'triumph') return 'animate-float-slow';
        return 'animate-float-normal';
    };

    const animClass = getAnimClass();

    return (
        <div className="flex flex-col flex-1 bg-[#050508]/60 backdrop-blur-sm relative border-r border-gold/30 h-full overflow-hidden">
            {/* Header / Tabs */}
            <div className="p-5 font-mythic border-b border-gold/30 text-sm text-gold uppercase flex justify-between items-center bg-black/40 tracking-wider z-50 relative">
                <div className="flex gap-4">
                    <button 
                        onClick={() => setViewMode('FLUX')}
                        className={`transition-colors duration-300 ${viewMode === 'FLUX' ? 'text-white border-b border-gold' : 'text-dim hover:text-[#aaa]'}`}
                    >
                        The Ether (Flux)
                    </button>
                    <button 
                        onClick={() => setViewMode('NETWORK')}
                        className={`transition-colors duration-300 ${viewMode === 'NETWORK' ? 'text-white border-b border-gold' : 'text-dim hover:text-[#aaa]'}`}
                    >
                        Network Grid
                    </button>
                </div>
                <span className="font-tech text-dim">
                    {viewMode === 'FLUX' ? `${mempool.length} NODES` : 'ONLINE'}
                </span>
            </div>

            <div className="flex-1 relative group">
                
                {/* Viewport Content */}
                {viewMode === 'NETWORK' ? (
                    <NetworkGrid emotion={emotion} onConnect={onAppConnect} />
                ) : (
                    <>
                        {/* Grid Overlay for Flux */}
                        <div className="absolute inset-0 bg-[radial-gradient(circle,transparent_20%,#020204_100%)] pointer-events-none z-10"></div>

                        {/* Nodes */}
                        {mempool.map(node => (
                            <div 
                                key={node.id}
                                className={`absolute p-2 border font-tech text-[0.65rem] w-[140px] text-center cursor-pointer transition-all duration-500 hover:z-50 hover:scale-115 hover:shadow-[0_0_20px_var(--primary-glow)] ${animClass} bg-black/60 shadow-[0_0_5px_var(--primary-glow)]`}
                                style={{
                                    left: `${node.x}%`,
                                    top: `${node.y}%`,
                                    borderColor: node.token.includes('PLX') ? '#c5b358' : 'var(--primary-glow)',
                                    color: node.token.includes('PLX') ? '#c5b358' : 'var(--primary-glow)',
                                    boxShadow: node.token.includes('PLX') ? '0 0 15px rgba(197, 179, 88, 0.4)' : undefined
                                }}
                            >
                                <div>{node.src === 'keeper' ? 'KEEPER' : 'NET'}</div>
                                <div className="text-[0.8rem] font-bold my-1">{node.amt.toFixed(2)}</div>
                                <div className="opacity-60">{node.token}</div>
                            </div>
                        ))}
                    </>
                )}

                {/* Oracle Status (Always Visible) */}
                <div className="absolute top-5 right-5 bg-black/90 border border-dim border-l-[3px] p-4 text-[0.75rem] max-w-[300px] text-[#e0e0e0] font-tech leading-relaxed shadow-[0_0_15px_rgba(0,0,0,0.8)] z-50 transition-colors duration-500 pointer-events-none"
                     style={{ borderLeftColor: COLORS[emotion] }}>
                    <span className="text-gold font-bold mb-1 block">THE ORACLE</span>
                    <span>{oracleMessage}</span>
                </div>
            </div>

            {/* Controls (Only active in Flux mode, but we can keep emotion toggle for both) */}
            <div className="absolute bottom-8 left-1/2 -translate-x-1/2 flex flex-col items-center gap-4 z-50 w-4/5 pointer-events-auto">
                <div className="flex bg-black border border-[#333] rounded-full p-1">
                    {(['resolve', 'rage', 'triumph'] as EmotionType[]).map(e => (
                        <button
                            key={e}
                            onClick={() => onSetEmotion(e)}
                            className={`px-4 py-2 rounded-full font-tech text-[0.7rem] uppercase transition-all duration-300 ${emotion === e ? 'font-bold' : 'text-[#555] hover:text-white'}`}
                            style={{ 
                                backgroundColor: emotion === e ? COLORS[e] : 'transparent',
                                color: emotion === e ? (e === 'rage' ? 'white' : 'black') : undefined
                            }}
                        >
                            {e}
                        </button>
                    ))}
                </div>

                {viewMode === 'FLUX' && (
                    <button 
                        onClick={onMine}
                        className="bg-black/80 border border-[var(--primary-glow)] text-[var(--primary-glow)] py-3 px-10 font-mythic uppercase tracking-[3px] text-[0.9rem] shadow-[0_0_20px_rgba(0,0,0,0.8)] transition-all duration-200 hover:bg-[var(--primary-glow)] hover:text-black hover:shadow-[0_0_40px_var(--primary-glow)]"
                    >
                        ENSCRIBE TO ARCHIVE
                    </button>
                )}
            </div>
        </div>
    );
};

export default TheEther;
