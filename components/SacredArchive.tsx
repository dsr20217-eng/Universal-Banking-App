import React, { useState } from 'react';
import { Maximize2, Minimize2, ChevronDown, ChevronUp } from 'lucide-react';
import { Block, TransactionNode } from '../types';
import { COLORS } from '../constants';

interface SacredArchiveProps {
    chain: Block[];
    height: number;
    mempool: TransactionNode[];
    history: TransactionNode[];
}

const SacredArchive: React.FC<SacredArchiveProps> = ({ chain, height, mempool, history }) => {
    const [collapsed, setCollapsed] = useState(false);
    const [maximized, setMaximized] = useState(false);
    const [exportNotice, setExportNotice] = useState<string | null>(null);

    const handleExport = async () => {
        const JSZip = (window as any).JSZip;
        if (!JSZip) {
            setExportNotice('Compression module not loaded.');
            return;
        }

        const zip = new JSZip();
        const timestamp = new Date().toISOString();

        zip.file(
            'SYSTEM_MANIFEST.txt',
            `PLEXUS DECILLION // ARCHIVE EXTRACTION\n` +
                `TIMESTAMP: ${timestamp}\n` +
                `BLOCK_HEIGHT: ${height}\n` +
                `KEEPER: MICHAEL\n` +
                `ENCRYPTION: RESOLVED`
        );
        zip.file('sacred_ledger.json', JSON.stringify(chain, null, 2));
        zip.file('ether_flux_state.json', JSON.stringify(mempool, null, 2));
        zip.file('keeper_transaction_log.json', JSON.stringify(history, null, 2));

        try {
            const content = await zip.generateAsync({ type: 'blob' });
            const url = URL.createObjectURL(content);
            const a = document.createElement('a');
            a.href = url;
            a.download = `PLEXUS_ARCHIVE_${Date.now()}.zip`;
            document.body.appendChild(a);
            a.click();
            document.body.removeChild(a);
            URL.revokeObjectURL(url);
            setExportNotice('Archive exported.');
        } catch (err) {
            console.error('Zip generation failed:', err);
            setExportNotice('Export failed during compression.');
        }
    };

    return (
        <div
            className={`flex flex-col bg-[#050508]/90 backdrop-blur-sm relative ${
                maximized ? 'fixed inset-0 z-50 h-screen' : 'h-full'
            }`}
        >
            <div className="px-4 py-3 font-mythic border-b border-gold/30 text-xs text-gold uppercase flex justify-between items-center bg-black/40 tracking-wider shrink-0">
                <span className="truncate">The Sacred Archive</span>
                <div className="flex items-center gap-2 shrink-0">
                    <button
                        onClick={handleExport}
                        className="font-tech text-[0.55rem] tracking-widest text-dim border border-dim px-2 py-1 hover:text-[#e0e0e0] hover:border-[#e0e0e0] hover:bg-white/5 transition-all"
                        title="Compress & Download Archive Data"
                    >
                        [ ZIP_DATA ]
                    </button>
                    <span className="text-[0.65rem] font-mono">H:{height}</span>
                    <button
                        type="button"
                        onClick={() => setCollapsed((c) => !c)}
                        title={collapsed ? 'Expand Ledger' : 'Collapse Ledger'}
                        className="p-1 rounded border border-white/10 text-dim hover:text-white"
                    >
                        {collapsed ? <ChevronUp className="w-3 h-3" /> : <ChevronDown className="w-3 h-3" />}
                    </button>
                    <button
                        type="button"
                        onClick={() => {
                            setMaximized((m) => !m);
                            setCollapsed(false);
                        }}
                        title={maximized ? 'Restore Archive' : 'Maximize Archive'}
                        className="p-1 rounded border border-white/10 text-dim hover:text-white"
                    >
                        {maximized ? <Minimize2 className="w-3 h-3" /> : <Maximize2 className="w-3 h-3" />}
                    </button>
                </div>
            </div>

            {exportNotice && (
                <div className="px-3 py-1.5 text-[11px] font-mono bg-gold/10 text-gold border-b border-gold/20 flex justify-between">
                    <span>{exportNotice}</span>
                    <button onClick={() => setExportNotice(null)} className="text-dim hover:text-white">×</button>
                </div>
            )}

            {!collapsed && (
                <div className="flex-1 p-4 overflow-y-auto">
                    {chain.map((block, i) => (
                        <div
                            key={block.hash}
                            className="bg-[#0a0a0c]/90 border-l-[2px] p-4 mb-5 relative transition-transform duration-300 hover:translate-x-1 hover:bg-[#141419]/90 animate-fadeIn"
                            style={{ borderColor: COLORS[block.emotion] }}
                        >
                            <div className={`absolute -top-5 left-[-2px] h-5 w-[1px] bg-gold/50 ${i === 0 ? 'hidden' : 'block'}`}></div>

                            <div className="flex justify-between mb-1 border-b border-white/10 pb-1">
                                <span className="font-mythic text-gold text-[0.8rem]">ARTIFACT #{block.index}</span>
                                <span className="font-tech text-[0.6rem] text-dim">{block.time}</span>
                            </div>
                            <div className="font-tech text-[0.65rem] text-dim break-all mt-1">
                                CIPHER: <span style={{ color: COLORS[block.emotion] }}>{block.hash}</span>
                            </div>
                            <div className="font-tech text-[0.65rem] text-dim break-all mt-1">
                                PREV: {block.prev}
                            </div>
                            <div className="text-[0.55rem] text-[var(--primary-glow)] mt-2 uppercase tracking-widest text-right">
                                SIGNED BY KEEPER MICHAEL<br />
                                STATE: {block.emotion}
                            </div>
                        </div>
                    ))}
                </div>
            )}
        </div>
    );
};

export default SacredArchive;