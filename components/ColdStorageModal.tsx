import React, { useState, useEffect } from 'react';
import { TokenType } from '../types';
import { audioService } from '../services/audioService';

interface ColdStorageModalProps {
    isOpen: boolean;
    onClose: () => void;
    activeToken: TokenType;
    onTransfer: (amt: number, direction: 'in' | 'out', method: string) => Promise<void>;
}

type AuthMethod = 'LEDGER' | 'PHRASE' | 'SECRET_KEY';
type Step = 'AUTH' | 'ACTION';

const ColdStorageModal: React.FC<ColdStorageModalProps> = ({ isOpen, onClose, activeToken, onTransfer }) => {
    const [step, setStep] = useState<Step>('AUTH');
    const [authMethod, setAuthMethod] = useState<AuthMethod>('LEDGER');
    
    // Auth States
    const [ledgerStatus, setLedgerStatus] = useState<'WAITING' | 'FOUND' | 'READY'>('WAITING');
    const [inputVal, setInputVal] = useState('');
    const [isValid, setIsValid] = useState(false);
    
    // Action States
    const [direction, setDirection] = useState<'in' | 'out'>('in');
    const [amount, setAmount] = useState('');
    const [processing, setProcessing] = useState(false);
    const [ledgerSignStatus, setLedgerSignStatus] = useState<'IDLE' | 'REVIEW' | 'SIGNED'>('IDLE');

    useEffect(() => {
        if (isOpen) {
            setStep('AUTH');
            setLedgerStatus('WAITING');
            setLedgerSignStatus('IDLE');
            setInputVal('');
            setAmount('');
            setProcessing(false);
            setIsValid(false);
        }
    }, [isOpen]);

    // Ledger Simulation Effect
    useEffect(() => {
        if (isOpen && step === 'AUTH' && authMethod === 'LEDGER') {
            setLedgerStatus('WAITING');
            const t1 = setTimeout(() => {
                setLedgerStatus('FOUND');
                audioService.emitCreation('resolve');
            }, 1500);
            const t2 = setTimeout(() => {
                setLedgerStatus('READY');
                setIsValid(true);
                audioService.emitCreation('triumph');
            }, 3000);
            return () => { clearTimeout(t1); clearTimeout(t2); };
        } else if (authMethod !== 'LEDGER') {
             setIsValid(inputVal.length > 5); // Basic mock validation
        }
    }, [isOpen, step, authMethod, inputVal]);

    const handleAuthenticate = () => {
        if (!isValid) return;
        setStep('ACTION');
    };

    const handleExecute = async () => {
        const val = parseFloat(amount);
        if (val > 0) {
            setProcessing(true);
            
            // Ledger Signing Simulation
            if (authMethod === 'LEDGER') {
                setLedgerSignStatus('REVIEW');
                await new Promise(r => setTimeout(r, 2000));
                setLedgerSignStatus('SIGNED');
                audioService.emitCreation('triumph');
            }

            try {
                await onTransfer(val, direction, authMethod.toLowerCase());
                onClose();
            } catch (e) {
                console.error(e);
            } finally {
                setProcessing(false);
            }
        }
    };

    if (!isOpen) return null;

    return (
        <div className="fixed inset-0 z-[100] bg-black/90 backdrop-blur-md flex items-center justify-center p-4 font-tech">
            <div className="w-full max-w-lg bg-[#080808] border border-gold/40 shadow-[0_0_50px_rgba(197,179,88,0.15)] flex flex-col relative animate-fadeIn overflow-hidden">
                
                {/* Header */}
                <div className="flex justify-between items-center p-4 border-b border-gold/20 bg-[#0a0a0c]">
                    <div className="flex items-center gap-3">
                        <div className={`w-3 h-3 rounded-sm ${isValid ? 'bg-resolve shadow-[0_0_10px_#00f3ff]' : 'bg-rage shadow-[0_0_10px_#ff0000]'} transition-colors`}></div>
                        <span className="font-mythic text-gold tracking-widest text-sm">COLD STORAGE INTERFACE</span>
                    </div>
                    <button onClick={onClose} className="text-dim hover:text-white font-tech text-xs">[ ABORT ]</button>
                </div>

                <div className="p-8">
                    {step === 'AUTH' ? (
                        <>
                            <div className="flex justify-center gap-4 mb-8">
                                {(['LEDGER', 'PHRASE', 'SECRET_KEY'] as AuthMethod[]).map(m => (
                                    <button 
                                        key={m}
                                        onClick={() => setAuthMethod(m)}
                                        className={`font-tech text-xs px-4 py-2 border transition-all duration-300
                                            ${authMethod === m ? 'border-gold text-gold bg-gold/10' : 'border-[#333] text-dim hover:text-white'}
                                        `}
                                    >
                                        {m.replace('_', ' ')}
                                    </button>
                                ))}
                            </div>

                            <div className="min-h-[200px] flex flex-col items-center justify-center border border-[#222] bg-black/50 p-6 relative overflow-hidden mb-6">
                                {authMethod === 'LEDGER' && (
                                    <div className="text-center w-full">
                                        <div className="w-32 h-10 border-2 border-[#555] rounded mx-auto mb-6 flex items-center justify-center relative bg-[#111]">
                                            <div className="w-20 h-4 bg-[#222] rounded-sm flex items-center justify-center">
                                                <div className="text-[0.5rem] text-resolve animate-pulse">
                                                    {ledgerStatus === 'WAITING' ? 'CONNECTING...' : ledgerStatus === 'FOUND' ? 'PLEXUS APP' : 'READY'}
                                                </div>
                                            </div>
                                            {/* USB Cable */}
                                            <div className="absolute -right-4 top-1/2 w-4 h-1 bg-[#333]"></div>
                                        </div>
                                        <div className="font-tech text-dim text-xs tracking-widest uppercase">
                                            {ledgerStatus === 'WAITING' && 'CONNECT USB DEVICE & UNLOCK'}
                                            {ledgerStatus === 'FOUND' && 'OPEN PLEXUS APP ON DEVICE'}
                                            {ledgerStatus === 'READY' && 'DEVICE AUTHENTICATED'}
                                        </div>
                                        {ledgerStatus === 'WAITING' && <div className="mt-4 w-4 h-4 border-2 border-t-transparent border-dim rounded-full animate-spin mx-auto"></div>}
                                    </div>
                                )}

                                {authMethod === 'PHRASE' && (
                                    <div className="w-full">
                                        <div className="text-dim text-[0.6rem] mb-2 uppercase tracking-wider">Mnemonic Phrase (12/24 Words)</div>
                                        <textarea 
                                            value={inputVal}
                                            onChange={e => setInputVal(e.target.value)}
                                            placeholder="Enter seed phrase..."
                                            className="w-full h-32 bg-transparent border border-[#333] p-3 text-gold font-mono text-xs focus:outline-none focus:border-gold/50 resize-none"
                                        />
                                    </div>
                                )}

                                {authMethod === 'SECRET_KEY' && (
                                    <div className="w-full">
                                        <div className="text-dim text-[0.6rem] mb-2 uppercase tracking-wider">Private Key (Hex / WIF)</div>
                                        <input 
                                            type="password"
                                            value={inputVal}
                                            onChange={e => setInputVal(e.target.value)}
                                            placeholder="0x..."
                                            className="w-full bg-transparent border border-[#333] p-3 text-gold font-mono text-xs focus:outline-none focus:border-gold/50"
                                        />
                                    </div>
                                )}
                                
                                {/* Scanline Effect */}
                                <div className="absolute top-0 left-0 w-full h-[1px] bg-white/5 animate-[float_3s_infinite_linear] pointer-events-none"></div>
                            </div>

                            <button 
                                onClick={handleAuthenticate}
                                disabled={!isValid}
                                className="w-full bg-gold/5 border border-gold text-gold py-3 font-mythic font-bold hover:bg-gold hover:text-black transition-all disabled:opacity-30 disabled:cursor-not-allowed uppercase tracking-widest text-sm"
                            >
                                ACCESS VAULT
                            </button>
                        </>
                    ) : (
                        <div className="animate-fadeIn">
                             {/* Ledger Action Overlay */}
                             {authMethod === 'LEDGER' && processing && (
                                 <div className="absolute inset-0 bg-black/90 z-20 flex flex-col items-center justify-center p-8 text-center animate-fadeIn">
                                     <div className="w-32 h-16 border border-gold/30 rounded mb-4 flex items-center justify-center bg-[#111]">
                                         <span className="text-xs text-gold animate-pulse">
                                             {ledgerSignStatus === 'REVIEW' ? 'CONFIRM ON DEVICE' : 'SIGNING...'}
                                         </span>
                                     </div>
                                     <div className="text-dim text-xs tracking-widest uppercase">
                                         {ledgerSignStatus === 'REVIEW' ? 'PLEASE VERIFY TRANSACTION DETAILS' : 'BROADCASTING TO NETWORK'}
                                     </div>
                                 </div>
                             )}

                             <div className="flex justify-between items-end mb-6 border-b border-[#333] pb-4">
                                <div>
                                    <div className="font-tech text-dim text-xs">ASSET CLASS</div>
                                    <div className="font-mythic text-gold text-2xl">{activeToken}</div>
                                </div>
                                <div className="text-right">
                                    <div className="font-tech text-dim text-xs">METHOD</div>
                                    <div className="font-mono text-resolve text-sm uppercase">{authMethod.replace('_', ' ')}</div>
                                </div>
                             </div>

                             <div className="grid grid-cols-2 gap-4 mb-6">
                                <button 
                                    onClick={() => setDirection('in')}
                                    className={`p-4 border text-center transition-all group ${direction === 'in' ? 'border-resolve bg-resolve/10' : 'border-[#333] hover:border-white/20'}`}
                                >
                                    <div className={`font-mythic text-lg mb-1 ${direction === 'in' ? 'text-resolve' : 'text-dim group-hover:text-white'}`}>IMPORT</div>
                                    <div className="font-tech text-[0.6rem] text-dim uppercase">To Vault</div>
                                </button>
                                <button 
                                    onClick={() => setDirection('out')}
                                    className={`p-4 border text-center transition-all group ${direction === 'out' ? 'border-rage bg-rage/10' : 'border-[#333] hover:border-white/20'}`}
                                >
                                    <div className={`font-mythic text-lg mb-1 ${direction === 'out' ? 'text-rage' : 'text-dim group-hover:text-white'}`}>EXPORT</div>
                                    <div className="font-tech text-[0.6rem] text-dim uppercase">From Vault</div>
                                </button>
                             </div>

                             <div className="mb-6 relative">
                                <label className="font-tech text-xs text-dim mb-2 block">QUANTITY</label>
                                <input 
                                    type="number" 
                                    value={amount}
                                    onChange={e => setAmount(e.target.value)}
                                    className="w-full bg-black border border-[#333] p-3 text-white font-mono focus:border-gold focus:outline-none"
                                    placeholder="0.00000000"
                                />
                             </div>

                             <button 
                                onClick={handleExecute}
                                disabled={processing}
                                className={`w-full py-4 font-mythic font-bold uppercase tracking-[0.2em] transition-all
                                    ${direction === 'in' 
                                        ? 'bg-resolve/10 border border-resolve text-resolve hover:bg-resolve hover:text-black' 
                                        : 'bg-rage/10 border border-rage text-rage hover:bg-rage hover:text-white'}
                                `}
                            >
                                {processing ? 'PROCESSING...' : `SIGN & ${direction.toUpperCase()}`}
                            </button>
                        </div>
                    )}
                </div>
            </div>
        </div>
    );
};

export default ColdStorageModal;