
import React, { useState } from 'react';
import { TokenType } from '../types';

interface ForgePanelProps {
    token: TokenType;
    rate: number;
    onForge: (amt: number) => void;
}

const ForgePanel: React.FC<ForgePanelProps> = ({ token, rate, onForge }) => {
    const [val, setVal] = useState('');

    const handleSubmit = () => {
        const num = parseFloat(val);
        if (num > 0) {
            onForge(num);
            setVal('');
        }
    };

    const estUsd = val ? (parseFloat(val) * rate).toFixed(2) : '0.00';

    return (
        <div className="p-4 bg-[#080808] border border-[#333] relative group hover:border-gold/30 transition-colors">
            <div className="font-mythic text-gold text-xs tracking-widest mb-3 flex justify-between items-center">
                <span>TRADE TERMINAL</span>
                <span className="text-white font-bold font-tech px-2 py-0.5 bg-[#222] rounded text-[0.6rem]">{token}</span>
            </div>
            
            <div className="mb-2">
                <input 
                    type="number" 
                    value={val}
                    onChange={e => setVal(e.target.value)}
                    className="w-full bg-black/50 border border-[#333] text-white text-sm p-3 font-tech focus:border-gold focus:outline-none transition-colors mb-1"
                    placeholder="ENTER AMOUNT..."
                />
                <div className="text-right text-[0.6rem] text-dim font-tech">
                    ESTIMATED VALUE: <span className="text-[#e0e0e0]">${estUsd}</span>
                </div>
            </div>

            <button 
                onClick={handleSubmit}
                className="w-full bg-gold/10 border border-gold text-gold text-xs py-2 font-mythic font-bold hover:bg-gold hover:text-black transition-all shadow-[0_0_10px_rgba(197,179,88,0.1)] uppercase tracking-wider"
            >
                EXECUTE ORDER
            </button>
        </div>
    );
};
export default ForgePanel;
