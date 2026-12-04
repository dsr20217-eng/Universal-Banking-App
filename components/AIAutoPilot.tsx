
import React from 'react';

interface AIAutoPilotProps {
    enabled: boolean;
    onToggle: () => void;
}

const AIAutoPilot: React.FC<AIAutoPilotProps> = ({ enabled, onToggle }) => {
    return (
        <div className={`p-4 border transition-all duration-300 ${enabled ? 'border-resolve bg-resolve/5 shadow-[0_0_15px_rgba(0,243,255,0.1)]' : 'border-[#333] bg-[#080808]'}`}>
            <div className="flex justify-between items-center mb-3">
                <span className="font-mythic text-gold text-xs tracking-widest">AI AUTOPILOT</span>
                <div className={`w-2 h-2 rounded-full transition-colors duration-300 ${enabled ? 'bg-resolve shadow-[0_0_8px_#00f3ff] animate-ping' : 'bg-[#333]'}`}></div>
            </div>
            
            <div className="text-[0.6rem] text-dim mb-4 font-tech leading-relaxed border-l-2 border-[#333] pl-2">
                High-Frequency Trading Node.<br/>
                Auto-Optimization: {enabled ? <span className="text-resolve">ONLINE</span> : 'OFFLINE'}
            </div>

            <button 
                onClick={onToggle}
                className={`w-full py-2 text-[0.65rem] font-bold font-tech uppercase border transition-all duration-300
                    ${enabled 
                        ? 'border-resolve text-resolve bg-resolve/10 hover:bg-resolve/20' 
                        : 'border-[#444] text-[#666] hover:border-gold hover:text-gold'
                    }`}
            >
                {enabled ? 'DEACTIVATE MODULE' : 'ENGAGE PROTOCOL'}
            </button>
        </div>
    );
};
export default AIAutoPilot;
