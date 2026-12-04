import React from 'react';
import { TokenType, TransactionNode } from '../types';
import { TOKENS } from '../constants';

interface SovereignVaultProps {
    balances: Record<TokenType, number>;
    rates: Record<TokenType, number>;
    totalValue: number;
    activeToken: TokenType;
    history: TransactionNode[];
    onSwitchToken: (token: TokenType) => void;
    onOpenColdStorage?: () => void;
    onOpenEvolution?: (token: TokenType) => void;
}

const SovereignVault: React.FC<SovereignVaultProps> = ({ 
    balances, rates, totalValue, activeToken, history, onSwitchToken, onOpenColdStorage, onOpenEvolution
}) => {
    
    return (
        <div className="border-r border-gold/30 flex flex-col bg-[#050508]/60 backdrop-blur-sm relative h-full overflow-hidden">
            <div className="p-5 font-mythic border-b border-gold/30 text-sm text-gold uppercase flex justify-between items-center bg-black/40 tracking-wider shrink-0">
                <span>ASSET ALLOCATION</span>
                {onOpenEvolution && (
                    <button
                        onClick={() => onOpenEvolution(activeToken)}
                        className="font-tech text-[0.6rem] text-resolve hover:text-white border border-resolve/40 px-2 py-0.5 rounded flex items-center gap-1 bg-resolve/10 transition-colors"
                        title="Open Evolution Engine for active token"
                    >
                        <span>⚡</span> EVOLVE
                    </button>
                )}
            </div>
            
            <div className="flex-1 overflow-y-auto p-4 scrollbar-thin scrollbar-thumb-gray-700">
                {/* Total Portfolio Value */}
                <div className="bg-gradient-to-r from-[#111] to-[#080808] border border-[#333] p-4 mb-4 relative">
                    <div className="font-tech text-[0.6rem] text-dim tracking-widest uppercase">Total Portfolio Value (USD)</div>
                    <div className="font-mythic text-[1.8rem] text-white mt-1">
                        ${totalValue.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
                    </div>
                </div>

                {/* Asset List */}
                <div className="space-y-2 mb-6">
                    <div className="font-tech text-[0.6rem] text-gold tracking-widest uppercase mb-2">Crypto Assets</div>
                    {TOKENS.map(t => {
                        const balance = balances[t];
                        const value = balance * rates[t];
                        const isActive = activeToken === t;

                        return (
                            <div 
                                key={t}
                                onClick={() => onSwitchToken(t)}
                                className={`flex justify-between items-center p-3 border cursor-pointer transition-all duration-300 group
                                    ${isActive 
                                        ? 'border-gold bg-gold/5 shadow-[0_0_15px_rgba(197,179,88,0.1)]' 
                                        : 'border-[#222] bg-black hover:border-[#444]'
                                    }`}
                            >
                                <div className="flex flex-col">
                                    <div className="flex items-center gap-2">
                                        <span className={`font-bold font-tech text-[0.8rem] ${isActive ? 'text-white' : 'text-[#888]'}`}>{t}</span>
                                        {onOpenEvolution && (
                                            <button
                                                onClick={(e) => {
                                                    e.stopPropagation();
                                                    onOpenEvolution(t);
                                                }}
                                                className="text-[0.55rem] font-tech text-gold hover:text-white bg-gold/10 hover:bg-gold/20 border border-gold/30 px-1.5 py-0.2 rounded transition-colors opacity-80 group-hover:opacity-100"
                                                title={`Upgrade ${t} in Evolution Engine`}
                                            >
                                                ⚡ EVOLVE
                                            </button>
                                        )}
                                    </div>
                                    <span className="text-[0.6rem] text-dim">${rates[t].toLocaleString()}</span>
                                </div>
                                <div className="text-right">
                                    <div className={`font-mono text-[0.8rem] ${isActive ? 'text-gold' : 'text-[#e0e0e0]'}`}>
                                        {balance.toLocaleString(undefined, { maximumFractionDigits: 4 })}
                                    </div>
                                    <div className="text-[0.6rem] text-dim">
                                        ${value.toLocaleString(undefined, { maximumFractionDigits: 2 })}
                                    </div>
                                </div>
                            </div>
                        );
                    })}
                </div>

                {/* Cold Storage Button */}
                <button 
                    onClick={onOpenColdStorage}
                    className="w-full mb-6 border border-[#333] bg-[#0a0a0c] text-dim py-3 font-tech text-[0.65rem] hover:border-gold hover:text-gold transition-all duration-300 group flex items-center justify-center gap-2"
                >
                    <span className="w-1 h-1 bg-dim rounded-full group-hover:bg-gold transition-colors"></span>
                    CONNECT HARDWARE WALLET / USB
                </button>

                <div className="border-t border-[#333] pt-4">
                    <div className="font-tech text-[0.65rem] text-gold tracking-widest mb-4 flex justify-between items-center">
                        <span>LEDGER ACTIVITY</span>
                        <span className="text-dim text-[0.55rem]">{history.length} TXS</span>
                    </div>
                    <div className="space-y-2">
                        {history.map(tx => {
                            const isInbound = tx.src === 'network' || tx.src === 'bot';
                            return (
                                <div key={tx.id} className="flex justify-between items-center font-tech text-[0.65rem] border-b border-[#222] pb-2 last:border-0 hover:bg-white/5 p-1 transition-colors">
                                    <div className="flex flex-col">
                                        <span className="text-dim">{new Date(tx.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' })}</span>
                                        <span className="text-[0.55rem] text-[#555]">{tx.id}</span>
                                    </div>
                                    <div className="text-right">
                                        <div className={`${isInbound ? 'text-resolve' : 'text-[#e0e0e0]'} font-bold`}>
                                            {isInbound ? '+' : '-'}{tx.amt.toFixed(4)} {tx.token}
                                        </div>
                                        <div className="text-dim text-[0.55rem]">
                                            ${tx.usdValue.toFixed(2)}
                                        </div>
                                    </div>
                                </div>
                            );
                        })}
                        {history.length === 0 && (
                            <div className="text-dim italic text-[0.6rem] text-center py-4">
                                NO CONFIRMED TRANSACTIONS
                            </div>
                        )}
                    </div>
                </div>
            </div>

            <div className="p-3 border-t border-gold/30 bg-[#050508]/90 shrink-0">
                <div className="flex justify-between items-center">
                     <div className="font-mythic text-gold text-[0.7rem]">SECURITY LEVEL</div>
                     <div className="font-tech text-resolve text-[0.7rem]">MAXIMUM</div>
                </div>
            </div>
        </div>
    );
};

export default SovereignVault;