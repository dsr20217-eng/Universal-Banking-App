import React, { useState } from 'react';
import { PanelLeftClose, PanelLeftOpen, PanelRightClose, PanelRightOpen, Maximize2, Minimize2 } from 'lucide-react';
import Header, { MainViewMode } from './Header';

interface LayoutProps {
    children: React.ReactNode;
    sidebar: React.ReactNode;
    terminal: React.ReactNode;
    rightPanel: React.ReactNode;
    activeView?: MainViewMode;
    onSelectView?: (view: MainViewMode) => void;
    liveConnected?: boolean;
}

const Layout: React.FC<LayoutProps> = ({ children, sidebar, terminal, rightPanel, activeView, onSelectView, liveConnected }) => {
    const [leftCollapsed, setLeftCollapsed] = useState(false);
    const [rightCollapsed, setRightCollapsed] = useState(false);
    const [centerMaximized, setCenterMaximized] = useState(false);

    return (
        <div className="flex flex-col h-full flex-1 bg-void text-white overflow-hidden selection:bg-gold selection:text-black">
            <Header activeView={activeView} onSelectView={onSelectView} liveConnected={liveConnected} />

            <div className="flex flex-1 overflow-hidden">
                {/* Left Sidebar: Tools & Controls with Collapse Button */}
                {!centerMaximized && (
                    <div
                        className={`hidden lg:flex border-r border-gold/20 bg-panel flex-col z-20 shadow-[5px_0_20px_rgba(0,0,0,0.5)] transition-all ${
                            leftCollapsed ? 'w-11' : 'w-[310px]'
                        }`}
                    >
                        <div className="flex items-center justify-between px-2.5 py-2 border-b border-white/10 bg-[#07070c]">
                            {!leftCollapsed && (
                                <span className="text-[11px] font-mono text-gold tracking-wider truncate">TOOLBOX &amp; VAULT</span>
                            )}
                            <button
                                type="button"
                                onClick={() => setLeftCollapsed((c) => !c)}
                                title={leftCollapsed ? 'Expand Sidebar' : 'Collapse Sidebar'}
                                className="p-1 rounded border border-white/10 text-dim hover:text-white hover:border-gold/40 mx-auto"
                            >
                                {leftCollapsed ? <PanelLeftOpen className="w-3.5 h-3.5" /> : <PanelLeftClose className="w-3.5 h-3.5" />}
                            </button>
                        </div>
                        {!leftCollapsed && (
                            <div className="flex-1 overflow-y-auto p-4 space-y-4 scrollbar-thin scrollbar-thumb-[#333]">
                                {sidebar}
                            </div>
                        )}
                    </div>
                )}

                {/* Center: Main Viewport with Maximize/Collapse Toolbar */}
                <div className="flex-1 flex flex-col relative min-w-0">
                    <div className="h-8 bg-[#06060b] border-b border-white/10 px-3 flex items-center justify-between text-[11px] font-mono text-dim shrink-0">
                        <div className="flex items-center gap-2">
                            <span className="text-gold">VIEWPORT // {activeView || 'ETHER'}</span>
                        </div>
                        <div className="flex items-center gap-2">
                            <button
                                type="button"
                                onClick={() => setCenterMaximized((m) => !m)}
                                className="px-2 py-0.5 rounded border border-white/15 hover:border-gold/50 text-white flex items-center gap-1"
                                title={centerMaximized ? 'Restore Panels' : 'Maximize Main Viewport'}
                            >
                                {centerMaximized ? <Minimize2 className="w-3 h-3 text-gold" /> : <Maximize2 className="w-3 h-3 text-gold" />}
                                <span>{centerMaximized ? 'Restore' : 'Max'}</span>
                            </button>
                            {!centerMaximized && (
                                <button
                                    type="button"
                                    onClick={() => setRightCollapsed((c) => !c)}
                                    className="px-2 py-0.5 rounded border border-white/15 hover:border-gold/50 text-white flex items-center gap-1"
                                    title={rightCollapsed ? 'Expand Archive' : 'Collapse Archive'}
                                >
                                    {rightCollapsed ? <PanelRightOpen className="w-3 h-3" /> : <PanelRightClose className="w-3 h-3" />}
                                    <span>{rightCollapsed ? 'Show Archive' : 'Hide Archive'}</span>
                                </button>
                            )}
                        </div>
                    </div>

                    <div className="flex-1 relative overflow-hidden bg-[#020204]">
                        {children}
                    </div>

                    {/* Bottom: Terminal */}
                    {terminal}
                </div>

                {/* Right Panel: Ledger / Archive */}
                {!centerMaximized && !rightCollapsed && (
                    <div className="hidden md:flex w-[340px] border-l border-gold/20 bg-[#050508]/90 z-10 flex-col">
                        {rightPanel}
                    </div>
                )}
            </div>
        </div>
    );
};

export default Layout;
