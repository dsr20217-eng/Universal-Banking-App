
import React from 'react';

const XMachinePulse: React.FC<{ active: boolean }> = ({ active }) => {
    return (
        <div className="h-10 bg-black border border-[#333] relative overflow-hidden flex items-center justify-center shrink-0 mb-4">
             <div className={`absolute inset-0 bg-[linear-gradient(90deg,transparent_0%,rgba(0,243,255,0.1)_50%,transparent_100%)] ${active ? 'animate-pulse' : ''}`}></div>
             
             {/* Grid Lines */}
             <div className="absolute inset-0 bg-[linear-gradient(rgba(255,255,255,0.05)_1px,transparent_1px),linear-gradient(90deg,rgba(255,255,255,0.05)_1px,transparent_1px)] bg-[size:10px_10px]"></div>

             <div className="font-tech text-[0.6rem] text-resolve z-10 tracking-[0.3em] flex items-center gap-2">
                 <span className={`w-1 h-1 rounded-full ${active ? 'bg-resolve' : 'bg-dim'}`}></span>
                 {active ? 'SYSTEM_HEARTBEAT :: STABLE' : 'SYSTEM_IDLE'}
             </div>
             
             {/* Scanning Line */}
             <div className="absolute top-0 bottom-0 w-[2px] bg-resolve/50 shadow-[0_0_10px_#00f3ff] animate-[float_2s_infinite_linear] left-0"></div>
        </div>
    );
};
export default XMachinePulse;
