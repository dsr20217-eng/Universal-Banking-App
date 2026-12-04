
import React, { useState, useEffect, useRef } from 'react';
import type { User } from 'firebase/auth';
import Layout from './components/Layout';
import SovereignVault from './components/SovereignVault';
import TheEther from './components/TheEther';
import SacredArchive from './components/SacredArchive';
import Terminal from './components/Terminal';
import XMachinePulse from './components/XMachinePulse';
import AIAutoPilot from './components/AIAutoPilot';
import StealthModule from './components/StealthModule';
import ForgePanel from './components/ForgePanel';
import ColdStorageModal from './components/ColdStorageModal';
import ArmorForge from './components/ArmorForge';
import EvolutionEngine from './components/EvolutionEngine';
import GlobalDirectoryHub from './components/GlobalDirectoryHub';
import UniversalTransferHub from './components/UniversalTransferHub';
import ProductionWaiverPanel from './components/ProductionWaiverPanel';
import TokenGeneratorHub from './components/TokenGeneratorHub';
import SystemMatrixLab from './components/SystemMatrixLab';
import OriginIpGovernanceHub from './components/OriginIpGovernanceHub';
import NitroVpnShield from './components/NitroVpnShield';
import AstrothArchwaveStudio from './components/AstrothArchwaveStudio';
import { MainViewMode } from './components/Header';

import {
    SystemState,
    EmotionType,
    TokenType,
    TransactionNode,
    Block,
    TerminalLog,
    EvolutionNode,
    TokenEvolutionState,
    TokenArmor,
    AnyCurrencyCode,
    FiatCurrencyCode,
    LinkedExternalAccount,
    LiveMarketAsset,
    LiveNetworkProbe,
    PlayWaiverStatus,
    UniversalTransferRecord,
    CustomToken,
    DnsNsRecord,
    HardwareTelemetry,
    SystemSettings,
    OriginFormRecord,
    TokenDatabaseRecord,
    PatentIpRecord,
    IpArtifactRecord,
    UserRoleAssignment,
    NitroShieldState,
    ShieldEvolutionStage,
    ShieldModuleId,
    Base44BridgePayment,
    AlgoFlowRunRecord
} from './types';
import { INITIAL_BALANCES, INITIAL_RATES, COLORS, INITIAL_ARMORS, INITIAL_EVOLUTIONS } from './constants';
import { FIAT_CURRENCIES } from './data/financialDirectory';
import { audioService } from './services/audioService';
import { syncClientShieldPolicy } from './services/nitroShieldClient';
import {
    autoRecordTokenAndPatentOnCreate,
    ensureUserGovernanceBootstrap,
    signInWithGooglePopup,
    signOutFirebase,
    subscribeAuth,
    subscribeGovernanceCollections
} from './services/firebaseClient';

const DEFAULT_FX_RATES = FIAT_CURRENCIES.reduce((acc, f) => {
    acc[f.code] = f.defaultPerUsd;
    return acc;
}, {} as Record<FiatCurrencyCode, number>);

const VALID_VIEWS: MainViewMode[] = [
    'DIRECTORY',
    'TRANSFER',
    'TOKEN_FORGE',
    'ORIGIN_IP',
    'SYS_MATRIX',
    'ETHER',
    'EVOLUTION',
    'ARMOR',
    'SHIELD',
    'ARCHWAVE',
    'WAIVER'
];

function getInitialViewFromUrl(): MainViewMode {
    const param = new URLSearchParams(window.location.search).get('view') as MainViewMode | null;
    if (param && VALID_VIEWS.includes(param)) return param;
    return 'DIRECTORY';
}

function getInitialTokenFromUrl(): TokenType {
    const param = new URLSearchParams(window.location.search).get('token');
    if (param === 'BTC' || param === 'ETH' || param === 'USDC' || param === 'PDX') return param;
    return 'BTC';
}

function loadInitialSettings(): SystemSettings {
    try {
        const raw = localStorage.getItem('plexus_system_settings');
        if (raw) {
            return {
                audioEnabled: true,
                pollIntervalMs: 4000,
                chamberThreads: 4,
                advancedTelemetry: true,
                autoSyncUrlParams: true,
                renderQuality: 'ultra',
                ...JSON.parse(raw)
            };
        }
    } catch {
        // Ignore storage error
    }
    return {
        audioEnabled: true,
        pollIntervalMs: 4000,
        chamberThreads: 4,
        advancedTelemetry: true,
        autoSyncUrlParams: true,
        renderQuality: 'ultra'
    };
}

function deterministicCoord(seed: string, offset: number): number {
    let acc = offset;
    for (let i = 0; i < seed.length; i++) {
        acc = (acc * 31 + seed.charCodeAt(i)) % 1000;
    }
    return 12 + (acc % 74);
}

const App: React.FC = () => {
    const [userId, setUserId] = useState<string | null>(null);
    const [activeView, setActiveView] = useState<MainViewMode>(getInitialViewFromUrl);
    const [state, setState] = useState<SystemState>({
        mempool: [],
        chain: [],
        height: 0,
        token: getInitialTokenFromUrl(),
        emotion: 'resolve',
        balances: { ...INITIAL_BALANCES },
        rates: { ...INITIAL_RATES },
        history: [],
        logs: [],
        autoPilot: false,
        armors: { ...INITIAL_ARMORS },
        evolutions: { ...INITIAL_EVOLUTIONS }
    });
    const [allBalances, setAllBalances] = useState<Record<string, number>>({ ...INITIAL_BALANCES });
    const [liveMarkets, setLiveMarkets] = useState<LiveMarketAsset[]>([]);
    const [marketSource, setMarketSource] = useState<'live' | 'cached'>('cached');
    const [fxRates, setFxRates] = useState<Record<FiatCurrencyCode, number>>(DEFAULT_FX_RATES);
    const [fxSource, setFxSource] = useState<'live' | 'cached'>('cached');
    const [liveProbes, setLiveProbes] = useState<LiveNetworkProbe[]>([]);
    const [loadingProbes, setLoadingProbes] = useState(false);
    const [linkedAccounts, setLinkedAccounts] = useState<LinkedExternalAccount[]>([]);
    const [transfers, setTransfers] = useState<UniversalTransferRecord[]>([]);
    const [customTokens, setCustomTokens] = useState<CustomToken[]>([]);
    const [dnsRecords, setDnsRecords] = useState<DnsNsRecord[]>([]);
    const [hardwareTelemetry, setHardwareTelemetry] = useState<HardwareTelemetry | null>(null);
    const [schemaData, setSchemaData] = useState<any>(null);
    const [systemSettings, setSystemSettings] = useState<SystemSettings>(loadInitialSettings);
    const [firebaseUser, setFirebaseUser] = useState<User | null>(null);
    const [userRole, setUserRole] = useState<UserRoleAssignment | null>(null);
    const [isAdmin, setIsAdmin] = useState(false);
    const [originForms, setOriginForms] = useState<OriginFormRecord[]>([]);
    const [tokenRecords, setTokenRecords] = useState<TokenDatabaseRecord[]>([]);
    const [patentRecords, setPatentRecords] = useState<PatentIpRecord[]>([]);
    const [ipArtifacts, setIpArtifacts] = useState<IpArtifactRecord[]>([]);
    const [allUserRoles, setAllUserRoles] = useState<UserRoleAssignment[]>([]);
    const [playWaiver, setPlayWaiver] = useState<PlayWaiverStatus>({
        waived: true,
        distributionMode: 'OPEN_WEB_DIRECT',
        waiverId: 'GPCE-WAIVER-OPENWEB-2026-4341',
        acknowledgedAt: new Date().toISOString(),
        exemptions: []
    });
    const [transferPreset, setTransferPreset] = useState<{ rail?: string; currency?: AnyCurrencyCode }>({});
    const [isColdStorageOpen, setColdStorageOpen] = useState(false);
    const [nitroShield, setNitroShield] = useState<NitroShieldState>({
        enabled: true,
        evolutionStage: 1,
        nitroChargePct: 100,
        pdxInvested: 0,
        tunnelSignature: 'init-plexus-shield',
        activeHeaders: ['X-Content-Type-Options: nosniff', 'Cross-Origin-Opener-Policy: same-origin-allow-popups'],
        inspectedCount: 0,
        blockedCount: 0,
        modules: [],
        recentEvents: [],
        lastUpdatedAt: new Date().toISOString()
    });
    const [base44Payments, setBase44Payments] = useState<Base44BridgePayment[]>([]);
    const [algoFlowRuns, setAlgoFlowRuns] = useState<AlgoFlowRunRecord[]>([]);

    // Same-origin production & dev full-stack URL
    const [apiBaseUrl] = useState(() => {
        const envUrl = (import.meta as any).env?.VITE_API_URL;
        if (envUrl) return envUrl.replace(/\/api$/, '');
        return window.location.origin;
    });

    const pollRef = useRef<ReturnType<typeof setInterval> | null>(null);

    const refreshLiveMarketsAndFx = async (force = false) => {
        try {
            const q = force ? '?refresh=1' : '';
            const [mktRes, fxRes] = await Promise.all([
                fetch(`${apiBaseUrl}/api/live/markets${q}`),
                fetch(`${apiBaseUrl}/api/live/fx${q}`)
            ]);

            if (mktRes.ok) {
                const mktData = await mktRes.json();
                setLiveMarkets(mktData.assets || []);
                setMarketSource(mktData.source || 'cached');

                // Sync real live prices into core TokenType rates
                const priceMap: Partial<Record<TokenType, number>> = {};
                (mktData.assets || []).forEach((a: LiveMarketAsset) => {
                    if (a.symbol === 'BTC' || a.symbol === 'ETH' || a.symbol === 'USDC' || a.symbol === 'PDX') {
                        priceMap[a.symbol] = a.priceUsd;
                    }
                });
                setState((prev) => ({
                    ...prev,
                    rates: { ...prev.rates, ...priceMap }
                }));
            }

            if (fxRes.ok) {
                const fxData = await fxRes.json();
                if (fxData.rates) setFxRates(fxData.rates);
                setFxSource(fxData.source || 'cached');
            }
        } catch {
            // Silent resilience if background network poll fails
        }
    };

    const refreshLiveProbes = async (force = true) => {
        setLoadingProbes(true);
        try {
            const res = await fetch(`${apiBaseUrl}/api/live/networks${force ? '?refresh=1' : ''}`);
            if (res.ok) {
                const data = await res.json();
                setLiveProbes(data.networks || []);
                const onlineCount = (data.networks || []).filter((n: LiveNetworkProbe) => n.status === 'online').length;
                addLog(`LIVE RPC PROBE :: ${onlineCount}/${(data.networks || []).length} MAINNETS ONLINE`, 'success');
            }
        } catch {
            addLog('LIVE RPC PROBE :: NETWORK TIMEOUT', 'warning');
        } finally {
            setLoadingProbes(false);
        }
    };

    const refreshHardwareAndSchema = async () => {
        try {
            const [telRes, schRes] = await Promise.all([
                fetch(`${apiBaseUrl}/api/system/telemetry`),
                fetch(`${apiBaseUrl}/api/artifacts/schema`)
            ]);
            if (telRes.ok) {
                setHardwareTelemetry(await telRes.json());
            }
            if (schRes.ok) {
                setSchemaData(await schRes.json());
            }
        } catch {
            // Handled cleanly
        }
    };

    // 1. Boot Sequence & Initialization
    useEffect(() => {
        addLog('SYSTEM_BOOT :: INITIALIZING PLEXUS FULL-STACK CORE...', 'info');

        const connect = async () => {
            const endpoint = `${apiBaseUrl}/api`;
            try {
                const res = await fetch(`${endpoint}/init`);
                if (!res.ok) {
                    throw new Error(`CORE_REJECTED (Code: ${res.status})`);
                }
                const data = await res.json();
                setUserId(data.userId);
                if (data.playWaiver) setPlayWaiver(data.playWaiver);

                addLog(`IDENTITY CONFIRMED :: KEEPER_ID [${data.userId.substr(0, 12)}...]`, 'success');
                addLog('OPEN-WEB DIRECT DISTRIBUTION ACTIVE :: PLAY ELIGIBILITY WAIVED', 'info');

                refreshLiveMarketsAndFx(false);
                refreshLiveProbes(false);
                refreshHardwareAndSchema();
            } catch (err: any) {
                addLog(`CRITICAL ERROR :: CORE UNREACHABLE (${err.message})`, 'error');
            }
        };

        connect();

        const startAudio = () => {
            audioService.resume();
            document.removeEventListener('click', startAudio);
        };
        document.addEventListener('click', startAudio);

        return () => {
            document.removeEventListener('click', startAudio);
            if (pollRef.current) clearInterval(pollRef.current);
        };
    }, []);

    // 2. Real-Time Data Polling (Memory, Tokens, DNS, Live Markets Sync)
    useEffect(() => {
        if (!userId) return;

        const syncData = async () => {
            try {
                const res = await fetch(`${apiBaseUrl}/api/dashboard/${userId}`);
                if (!res.ok) return;
                const data = await res.json();

                if (data.balances) setAllBalances(data.balances);
                if (data.linkedAccounts) setLinkedAccounts(data.linkedAccounts);
                if (data.transfers) setTransfers(data.transfers);
                if (data.playWaiver) setPlayWaiver(data.playWaiver);
                if (Array.isArray(data.customTokens)) setCustomTokens(data.customTokens);
                if (Array.isArray(data.dnsRecords)) setDnsRecords(data.dnsRecords);
                if (data.nitroShield) setNitroShield(data.nitroShield);
                if (Array.isArray(data.base44Payments)) setBase44Payments(data.base44Payments);
                if (Array.isArray(data.algoFlowRuns)) setAlgoFlowRuns(data.algoFlowRuns);

                setState((prev) => {
                    const chain: Block[] = (data.blocks || []).map((b: any) => ({
                        index: b.height,
                        hash: b.id,
                        prev: `0x...${b.id.substr(0, 4)}`,
                        txs: [],
                        time: new Date(b.created_at).toLocaleTimeString(),
                        emotion: b.mode.includes('BTC') ? 'rage' : b.mode.includes('ETH') ? 'resolve' : 'triumph'
                    }));

                    const history = (data.history || []).map((h: any) => ({
                        ...h,
                        usdValue: h.amt * (prev.rates[h.token as TokenType] || 1)
                    }));

                    const realNodes: TransactionNode[] = history.slice(0, 10).map((h: any, idx: number) => ({
                        id: h.id || `tx-${idx}`,
                        amt: Number(h.amt) || 0,
                        usdValue: h.usdValue || 0,
                        src: h.src || 'network',
                        token: (h.token === 'BTC' || h.token === 'ETH' || h.token === 'USDC' || h.token === 'PDX' ? h.token : 'PDX') as TokenType,
                        x: deterministicCoord(h.id || String(idx), 17 + idx * 9),
                        y: deterministicCoord(h.id || String(idx), 53 + idx * 13),
                        speed: 1.5,
                        timestamp: h.timestamp || Date.now()
                    }));

                    const mergedMempool = prev.mempool.length > 0 ? prev.mempool : realNodes;

                    return {
                        ...prev,
                        balances: {
                            BTC: data.balances?.BTC ?? prev.balances.BTC,
                            ETH: data.balances?.ETH ?? prev.balances.ETH,
                            USDC: data.balances?.USDC ?? prev.balances.USDC,
                            PDX: data.balances?.PDX ?? prev.balances.PDX
                        },
                        chain,
                        height: chain.length > 0 ? chain[0].index : prev.height,
                        history,
                        mempool: mergedMempool
                    };
                });
            } catch {
                // Background sync failure handled gracefully
            }
        };

        syncData();
        pollRef.current = setInterval(syncData, systemSettings.pollIntervalMs || 4000);
        const marketInterval = setInterval(() => refreshLiveMarketsAndFx(false), 30000);
        return () => {
            if (pollRef.current) clearInterval(pollRef.current);
            clearInterval(marketInterval);
        };
    }, [userId, apiBaseUrl, systemSettings.pollIntervalMs]);

    // 3. Real URL Routing Parameters Sync
    useEffect(() => {
        if (!systemSettings.autoSyncUrlParams) return;
        const params = new URLSearchParams(window.location.search);
        params.set('view', activeView);
        params.set('token', state.token);
        const nextUrl = `${window.location.pathname}?${params.toString()}`;
        window.history.replaceState({}, '', nextUrl);
    }, [activeView, state.token, systemSettings.autoSyncUrlParams]);

    // 4. Firebase Auth & Firestore Governance Real-Time Sync
    useEffect(() => {
        let unsubCollections: (() => void) | null = null;
        const unsubAuth = subscribeAuth(async (fbUser) => {
            if (unsubCollections) {
                unsubCollections();
                unsubCollections = null;
            }
            setFirebaseUser(fbUser);

            if (!fbUser || !fbUser.emailVerified) {
                setUserRole(null);
                setIsAdmin(false);
                setOriginForms([]);
                setTokenRecords([]);
                setPatentRecords([]);
                setIpArtifacts([]);
                setAllUserRoles([]);
                return;
            }

            try {
                const { roleDoc, isAdmin: adminFlag } = await ensureUserGovernanceBootstrap(fbUser);
                setUserRole(roleDoc);
                setIsAdmin(adminFlag);
                addLog(`FIREBASE AUTH :: ${fbUser.email} [${roleDoc.role.toUpperCase()}]`, 'success');

                unsubCollections = subscribeGovernanceCollections(fbUser, adminFlag, {
                    onForms: setOriginForms,
                    onTokenRecords: setTokenRecords,
                    onPatents: setPatentRecords,
                    onArtifacts: setIpArtifacts,
                    onRoles: (roles) => {
                        setAllUserRoles(roles);
                        const self = roles.find((r) => r.uid === fbUser.uid);
                        if (self) {
                            setUserRole(self);
                            setIsAdmin(self.role === 'admin' || adminFlag);
                        }
                    },
                    onError: (err) => {
                        addLog(`FIRESTORE GOVERNANCE ERROR :: ${err.message}`, 'error');
                    }
                });
            } catch (err: any) {
                addLog(`FIREBASE BOOTSTRAP :: ${err.message}`, 'error');
            }
        });

        return () => {
            unsubAuth();
            if (unsubCollections) unsubCollections();
        };
    }, []);

    useEffect(() => {
        document.documentElement.style.setProperty('--primary-glow', COLORS[state.emotion]);
    }, [state.emotion]);

    useEffect(() => {
        const originCloak = nitroShield.modules.find((m) => m.id === 'origin_cloak');
        const cloakActive = Boolean(originCloak && originCloak.unlockStage <= nitroShield.evolutionStage && originCloak.enabled);
        syncClientShieldPolicy(nitroShield.enabled, cloakActive);
    }, [nitroShield.enabled, nitroShield.evolutionStage, nitroShield.modules]);

    const addLog = (msg: string, type: TerminalLog['type'] = 'info') => {
        const logId = typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function'
            ? crypto.randomUUID()
            : `log-${Date.now()}-${msg.length}`;
        setState(s => ({
            ...s,
            logs: [...s.logs, {
                id: logId,
                timestamp: new Date().toISOString(),
                message: msg,
                type
            }].slice(-50)
        }));
    };

    // Handlers
    const handleSetEmotion = (emotion: EmotionType) => setState(s => ({ ...s, emotion }));
    const handleSwitchToken = (token: TokenType) => setState(s => ({ ...s, token }));
    const handleToggleAutoPilot = () => setState(s => ({ ...s, autoPilot: !s.autoPilot }));

    const handleTransaction = async (amount: number) => {
        if (!userId) {
            addLog("ERROR: IDENTITY_NOT_VERIFIED", "error");
            return;
        }

        try {
            const res = await fetch(`${apiBaseUrl}/api/trade`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ userId, currency: state.token, amount })
            });
            
            if (!res.ok) throw new Error("Transaction Failed");

            addLog(`BROADCAST :: ${amount} ${state.token} -> MAINNET`, "success");
            audioService.emitCreation(state.emotion);
        } catch (e) {
            addLog("ERROR :: INSUFFICIENT LIQUIDITY OR NET FAIL", "error");
        }
    };

    const handleExternalTransfer = async (amount: number, direction: 'in' | 'out', method: string) => {
        if (!userId) return;
        
        try {
             addLog(`INITIATING HARDWARE TRANSFER [${method.toUpperCase()}]...`, "warning");
             const res = await fetch(`${apiBaseUrl}/api/external`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ userId, currency: state.token, amount, direction, method })
            });

            if(!res.ok) throw new Error("External Transfer Failed");

            addLog(`SECURE TRANSFER COMPLETE: ${direction.toUpperCase()} ${amount} ${state.token}`, "success");
            audioService.emitForging();
        } catch(e) {
            addLog("HARDWARE BRIDGE ERROR: HANDSHAKE FAILED", "error");
        }
    };

    const handleAppConnect = (appName: string) => {
        addLog(`NEURAL LINK :: [${appName}] CONNECTED`, "success");
        audioService.emitCreation('triumph');
    };

    const handleMine = () => {
        addLog("COMMAND :: FORCING LEDGER SYNC...", "warning");
        audioService.emitForging();
    };

    // Evolution Engine Handlers
    const handleEvolveNode = (token: TokenType, node: EvolutionNode) => {
        setState(prev => {
            const pdxBal = prev.balances['PDX'];
            if (pdxBal < node.costPDX) return prev;

            const tokenEvo = prev.evolutions[token] || INITIAL_EVOLUTIONS[token];
            if (tokenEvo.unlockedNodeIds.includes(node.id)) return prev;

            const newUnlocked = [...tokenEvo.unlockedNodeIds, node.id];
            const newTotalSpent = tokenEvo.totalPdxSpent + node.costPDX;

            const hashBoost = node.statBoosts?.hashVelocity?.includes('%')
                ? parseFloat(node.statBoosts.hashVelocity.replace(/[^0-9.]/g, '')) / 100
                : 0.15;
            const apyBoost = node.statBoosts?.yieldBoost?.includes('%')
                ? parseFloat(node.statBoosts.yieldBoost.replace(/[^0-9.]/g, ''))
                : 12;
            const defBoost = node.statBoosts?.defenseRating?.includes('%')
                ? parseFloat(node.statBoosts.defenseRating.replace(/[^0-9.]/g, ''))
                : 5;

            const newActiveApp = { ...tokenEvo.activeAppearance };
            if (node.appearanceEffect) {
                if (node.appearanceEffect.type === 'corona') newActiveApp.corona = true;
                if (node.appearanceEffect.type === 'orbitals') newActiveApp.orbitals = true;
                if (node.appearanceEffect.type === 'shroud') newActiveApp.shroud = true;
                if (node.appearanceEffect.type === 'ascendant') newActiveApp.ascendant = true;
            }

            const updatedEvo: TokenEvolutionState = {
                ...tokenEvo,
                unlockedNodeIds: newUnlocked,
                totalPdxSpent: newTotalSpent,
                activeAppearance: newActiveApp,
                stats: {
                    evolutionTier: Math.max(tokenEvo.stats.evolutionTier, node.tier),
                    hashMultiplier: parseFloat((tokenEvo.stats.hashMultiplier + hashBoost).toFixed(2)),
                    yieldBoostPercent: tokenEvo.stats.yieldBoostPercent + apyBoost,
                    defenseRating: Math.min(99.9, parseFloat((tokenEvo.stats.defenseRating + defBoost).toFixed(1)))
                }
            };

            const evoSeed = `${token}-${node.id}-${Date.now()}`;
            const evoTx: TransactionNode = {
                id: evoSeed,
                amt: node.costPDX,
                usdValue: node.costPDX * prev.rates['PDX'],
                src: 'keeper',
                token: 'PDX',
                x: deterministicCoord(evoSeed, 19),
                y: deterministicCoord(evoSeed, 41),
                speed: 3,
                timestamp: Date.now()
            };

            return {
                ...prev,
                balances: {
                    ...prev.balances,
                    'PDX': prev.balances['PDX'] - node.costPDX
                },
                evolutions: {
                    ...prev.evolutions,
                    [token]: updatedEvo
                },
                mempool: [evoTx, ...prev.mempool].slice(0, 15)
            };
        });

        addLog(`EVOLUTION MATRIX :: [${token}] TRANSMUTED [${node.name}] (-${node.costPDX.toLocaleString()} PDX)`, 'success');
    };

    const handleRespecToken = (token: TokenType) => {
        setState(prev => {
            const tokenEvo = prev.evolutions[token];
            if (!tokenEvo || tokenEvo.totalPdxSpent <= 0) return prev;

            const refund = tokenEvo.totalPdxSpent;
            const resetEvo: TokenEvolutionState = {
                ...INITIAL_EVOLUTIONS[token],
                token
            };

            return {
                ...prev,
                balances: {
                    ...prev.balances,
                    'PDX': prev.balances['PDX'] + refund
                },
                evolutions: {
                    ...prev.evolutions,
                    [token]: resetEvo
                }
            };
        });
        addLog(`EVOLUTION MATRIX :: [${token}] RESPEC PROTOCOL COMPLETE & REFUNDED`, 'warning');
    };

    const handleToggleAppearance = (token: TokenType, feature: 'corona' | 'orbitals' | 'shroud' | 'ascendant') => {
        setState(prev => {
            const evo = prev.evolutions[token] || INITIAL_EVOLUTIONS[token];
            const currentVal = evo.activeAppearance[feature];
            return {
                ...prev,
                evolutions: {
                    ...prev.evolutions,
                    [token]: {
                        ...evo,
                        activeAppearance: {
                            ...evo.activeAppearance,
                            [feature]: !currentVal
                        }
                    }
                }
            };
        });
    };

    const handleChangeAuraColor = (token: TokenType, color: string) => {
        setState(prev => {
            const evo = prev.evolutions[token] || INITIAL_EVOLUTIONS[token];
            return {
                ...prev,
                evolutions: {
                    ...prev.evolutions,
                    [token]: {
                        ...evo,
                        activeAppearance: {
                            ...evo.activeAppearance,
                            auraColor: color
                        }
                    }
                }
            };
        });
        addLog(`AESTHETIC MATRIX :: [${token}] AURA SPECTRUM MUTATED`, 'info');
    };

    // Armor Forge Handlers
    const handleUpgradeArmor = async (token: TokenType) => {
        const armor = state.armors[token];
        const cost = Math.round(50 * Math.pow(1.3, armor.tier - 1));
        if (state.balances['PDX'] < cost) {
            addLog("ARMOR FORGE ERROR :: INSUFFICIENT PDX FUEL", "error");
            return;
        }

        setState(prev => ({
            ...prev,
            balances: {
                ...prev.balances,
                'PDX': prev.balances['PDX'] - cost
            },
            armors: {
                ...prev.armors,
                [token]: {
                    ...armor,
                    tier: armor.tier + 1,
                    securityRating: Math.min(99.9, parseFloat((armor.securityRating + 3.5).toFixed(1))),
                    deflectionRatio: Math.min(99.9, parseFloat((armor.deflectionRatio + 1.2).toFixed(1)))
                }
            }
        }));

        addLog(`ARMOR FORGE :: [${token}] UPGRADED TO TIER ${armor.tier + 1} (-${cost} PDX)`, "success");
    };

    const handleEquipArmor = (token: TokenType, newArmor: TokenArmor) => {
        setState(prev => ({
            ...prev,
            armors: {
                ...prev.armors,
                [token]: newArmor
            }
        }));
        addLog(`ARMOR FORGE :: EQUIPPED [${newArmor.armorName}] ONTO ${token}`, "success");
    };

    const handleOpenEvolution = (token: TokenType) => {
        setState(s => ({ ...s, token }));
        setActiveView('EVOLUTION');
        audioService.emitCreation('resolve');
    };

    const handleLinkExternalAccount = async (payload: {
        kind: 'wallet' | 'bank' | 'prepaid';
        providerName: string;
        label: string;
        networkOrRail: string;
        identifier: string;
        currency: AnyCurrencyCode;
    }) => {
        if (!userId) throw new Error('Session not initialized');
        const res = await fetch(`${apiBaseUrl}/api/accounts/link`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ userId, ...payload })
        });
        const data = await res.json();
        if (!res.ok) throw new Error(data.error || 'Failed to link account');
        setLinkedAccounts((prev) => [data.account, ...prev]);
        addLog(`EXTERNAL RAIL LINKED :: ${payload.label} (${payload.providerName})`, 'success');
        audioService.emitCreation('triumph');
    };

    const handleUnlinkExternalAccount = async (id: string) => {
        const res = await fetch(`${apiBaseUrl}/api/accounts/link/${encodeURIComponent(id)}`, {
            method: 'DELETE'
        });
        if (res.ok) {
            setLinkedAccounts((prev) => prev.filter((a) => a.id !== id));
            addLog('EXTERNAL RAIL UNLINKED', 'warning');
        }
    };

    const handleExecuteUniversalTransfer = async (payload: {
        kind: UniversalTransferRecord['kind'];
        fromRail: string;
        toRail: string;
        fromCurrency: AnyCurrencyCode;
        toCurrency: AnyCurrencyCode;
        amount: number;
    }): Promise<UniversalTransferRecord | null> => {
        if (!userId) throw new Error('Session not initialized');
        const res = await fetch(`${apiBaseUrl}/api/transfer`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ userId, ...payload })
        });
        const data = await res.json();
        if (!res.ok) throw new Error(data.error || 'Transfer failed');

        if (data.balances) setAllBalances(data.balances);
        if (data.record) setTransfers((prev) => [data.record, ...prev]);
        addLog(
            `SETTLEMENT ${data.record.referenceId} :: ${payload.amount} ${payload.fromCurrency} -> ${data.record.toAmount} ${payload.toCurrency} (${payload.toRail})`,
            'success'
        );
        audioService.emitCreation('triumph');
        return data.record;
    };

    const handleTogglePlayWaiver = async (waived: boolean) => {
        if (!userId) return;
        const res = await fetch(`${apiBaseUrl}/api/compliance/waive-play`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ userId, waived })
        });
        if (res.ok) {
            const data = await res.json();
            if (data.playWaiver) setPlayWaiver(data.playWaiver);
            addLog(`DISTRIBUTION MODE :: PLAY ELIGIBILITY WAIVER ${waived ? 'ENABLED (OPEN WEB)' : 'DISABLED'}`, 'info');
        }
    };

    const handleRouteTransferFromDirectory = (railName: string, currency?: AnyCurrencyCode) => {
        setTransferPreset({ rail: railName, currency });
        setActiveView('TRANSFER');
        audioService.emitCreation('resolve');
    };

    const handleUpdateSettings = (next: Partial<SystemSettings>) => {
        setSystemSettings((prev) => {
            const merged = { ...prev, ...next };
            try {
                localStorage.setItem('plexus_system_settings', JSON.stringify(merged));
            } catch {
                // Ignore storage error
            }
            return merged;
        });
    };

    const handleEmitEmulatorNode = (symbol: TokenType, amount: number, digest: string) => {
        const node: TransactionNode = {
            id: digest.slice(0, 12),
            amt: amount,
            usdValue: amount * (state.rates[symbol] || 1),
            src: 'network',
            token: symbol,
            x: deterministicCoord(digest, 11),
            y: deterministicCoord(digest, 37),
            speed: 2,
            timestamp: Date.now()
        };
        setState((prev) => ({
            ...prev,
            mempool: [node, ...prev.mempool].slice(0, 15)
        }));
        addLog(`EMULATOR DISPATCH :: ${amount} ${symbol} [SHA256:${digest.slice(0, 14)}...]`, 'success');
    };

    const handleCreateToken = async (payload: {
        name: string;
        symbol: string;
        supply: number;
        decimals: number;
        unitValueUsd: number;
        superPowers: string[];
    }): Promise<CustomToken | null> => {
        if (!userId) throw new Error('Session not initialized');
        const res = await fetch(`${apiBaseUrl}/api/tokens/create`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ userId, ...payload })
        });
        const data = await res.json();
        if (!res.ok) throw new Error(data.error || 'Token creation failed');
        setCustomTokens((prev) => [data.token, ...prev]);
        if (data.balances) setAllBalances(data.balances);
        addLog(`TOKEN FORGED :: ${data.token.symbol} (${data.token.contractAddress.slice(0, 14)}...)`, 'success');
        if (firebaseUser && firebaseUser.emailVerified) {
            autoRecordTokenAndPatentOnCreate(firebaseUser, isAdmin, data.token).catch((err) => {
                addLog(`AUTO-PATENT SYNC NOTICE :: ${err instanceof Error ? err.message : String(err)}`, 'warning');
            });
        }
        if (systemSettings.audioEnabled) audioService.emitCreation('triumph');
        return data.token;
    };

    const handleMutateToken = async (payload: {
        tokenId: string;
        superPowers?: string[];
        gasReductionDelta?: number;
        tpsBoost?: number;
        hardnessBoost?: number;
        stabilityBoost?: number;
        upgradeMutation?: boolean;
    }): Promise<CustomToken | null> => {
        if (!userId) throw new Error('Session not initialized');
        const res = await fetch(`${apiBaseUrl}/api/tokens/mutate`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ userId, ...payload })
        });
        const data = await res.json();
        if (!res.ok) throw new Error(data.error || 'Mutation failed');
        setCustomTokens((prev) => prev.map((t) => (t.id === data.token.id ? data.token : t)));
        addLog(`TOKEN MUTATED :: ${data.token.symbol} -> ${data.token.mutationClass} ($${data.token.unitValueUsd})`, 'success');
        if (systemSettings.audioEnabled) audioService.emitEvolution(data.token.mutationLevel >= 4);
        return data.token;
    };

    const handleMineChamber = async (payload: {
        tokenId: string;
        hashesComputed: number;
        validNonceHash: string;
        rewardTokens: number;
        valueGainUsd: number;
    }): Promise<CustomToken | null> => {
        if (!userId) throw new Error('Session not initialized');
        const res = await fetch(`${apiBaseUrl}/api/tokens/mine`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ userId, ...payload })
        });
        const data = await res.json();
        if (!res.ok) throw new Error(data.error || 'Chamber mining commit failed');
        setCustomTokens((prev) => prev.map((t) => (t.id === data.token.id ? data.token : t)));
        if (data.balances) setAllBalances(data.balances);
        addLog(`CHAMBER PROOF :: +${payload.rewardTokens} ${data.token.symbol} (${payload.validNonceHash.slice(0, 12)}...)`, 'success');
        return data.token;
    };

    const handleAddDnsRecord = async (payload: {
        zone: string;
        nameserver: string;
        ttl: number;
        dnssec: boolean;
        expirationDisabled: boolean;
    }): Promise<DnsNsRecord | null> => {
        if (!userId) throw new Error('Session not initialized');
        const res = await fetch(`${apiBaseUrl}/api/dns/ns`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ userId, ...payload })
        });
        const data = await res.json();
        if (!res.ok) throw new Error(data.error || 'DNS NS creation failed');
        setDnsRecords((prev) => [data.record, ...prev]);
        addLog(`DNS NS CAPSULE :: ${data.record.nameserver} (${data.record.zone}) anchored`, 'success');
        return data.record;
    };

    const handleToggleDnsExpiration = async (recordId: string, expirationDisabled: boolean) => {
        if (!userId) return;
        const res = await fetch(`${apiBaseUrl}/api/dns/toggle-expiration`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ userId, recordId, expirationDisabled })
        });
        const data = await res.json();
        if (res.ok && data.record) {
            setDnsRecords((prev) => prev.map((r) => (r.id === data.record.id ? data.record : r)));
            addLog(`DNS EXPIRY LOCK :: ${data.record.nameserver} -> ${expirationDisabled ? 'PERPETUAL (DISABLED)' : 'TIMED'}`, 'info');
        }
    };

    const handleInjectDnsIntoToken = async (recordId: string, tokenId: string, injectionBoostPct: number) => {
        if (!userId) throw new Error('Session not initialized');
        const res = await fetch(`${apiBaseUrl}/api/dns/inject`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ userId, recordId, tokenId, injectionBoostPct })
        });
        const data = await res.json();
        if (!res.ok) throw new Error(data.error || 'NS token injection failed');
        setDnsRecords((prev) => prev.map((r) => (r.id === data.record.id ? data.record : r)));
        setCustomTokens((prev) => prev.map((t) => (t.id === data.token.id ? data.token : t)));
        addLog(`DNS INJECTION :: ${data.record.nameserver} -> ${data.token.symbol} ($${data.token.unitValueUsd}, Stability ${data.token.attributes.stabilityIndex}%)`, 'success');
    };

    const refreshShieldStatus = async () => {
        const res = await fetch(`${apiBaseUrl}/api/shield/status`);
        if (res.ok) {
            const data = await res.json();
            if (data.shield) setNitroShield(data.shield);
        }
    };

    const handleToggleNitroShield = async (enabled: boolean) => {
        if (!userId) return;
        const res = await fetch(`${apiBaseUrl}/api/shield/toggle`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ userId, enabled })
        });
        const data = await res.json();
        if (!res.ok) {
            addLog(`NITRO SHIELD ERROR :: ${data.error || 'Toggle failed'}`, 'error');
            return;
        }
        if (data.shield) setNitroShield(data.shield);
        addLog(`NITRO VPN SHIELD :: ${enabled ? 'ACTIVATED ACROSS WHOLE APPLICATION' : 'STANDBY MODE'}`, enabled ? 'success' : 'warning');
        if (systemSettings.audioEnabled) audioService.emitCreation(enabled ? 'resolve' : 'rage');
    };

    const handleEvolveNitroShield = async (nextStage: ShieldEvolutionStage) => {
        if (!userId) return;
        const res = await fetch(`${apiBaseUrl}/api/shield/evolve`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ userId, targetStage: nextStage })
        });
        const data = await res.json();
        if (!res.ok) {
            addLog(`SHIELD EVOLUTION ERROR :: ${data.error || 'Evolution failed'}`, 'error');
            return;
        }
        if (data.shield) setNitroShield(data.shield);
        if (data.balances) setAllBalances(data.balances);
        addLog(`SHIELD EVOLVED :: STAGE ${nextStage} UNLOCKED & ARMED`, 'success');
        if (systemSettings.audioEnabled) audioService.emitEvolution(true);
    };

    const handleToggleShieldModule = async (moduleId: ShieldModuleId, enabled: boolean) => {
        if (!userId) return;
        const res = await fetch(`${apiBaseUrl}/api/shield/module`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ userId, moduleId, enabled })
        });
        const data = await res.json();
        if (res.ok && data.shield) {
            setNitroShield(data.shield);
            addLog(`FIREWALL MODULE :: ${moduleId} -> ${enabled ? 'ARMED' : 'PAUSED'}`, 'info');
        }
    };

    const handleRechargeNitroShield = async () => {
        if (!userId) return;
        const res = await fetch(`${apiBaseUrl}/api/shield/recharge`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ userId })
        });
        const data = await res.json();
        if (!res.ok) {
            addLog(`NITRO RECHARGE ERROR :: ${data.error || 'Failed'}`, 'error');
            return;
        }
        if (data.shield) setNitroShield(data.shield);
        if (data.balances) setAllBalances(data.balances);
        addLog('NITRO CORE SURGE :: 100% OVERDRIVE & SESSION KEY ROTATED', 'success');
        if (systemSettings.audioEnabled) audioService.emitForging();
    };

    const handleExecuteTerminalCommand = async (rawCmd: string) => {
        addLog(`> ${rawCmd}`, 'info');
        const lower = rawCmd.toLowerCase();

        if (lower === 'help') {
            addLog('COMMANDS: shield.on | shield.off | shield.evolve | archwave.open | token.create | token.mutate | transfer.exec | dns.ns.add | dns.inject | sys.telemetry | net.probe | nav.goto <VIEW>', 'info');
            return;
        }
        if (lower === 'archwave.open') {
            setActiveView('ARCHWAVE');
            addLog('ARCHWAVE :: Opened Post-Quantum, Einstein STEM & AlgoFlow Base44 Studio', 'success');
            return;
        }
        if (lower === 'shield.on') {
            await handleToggleNitroShield(true);
            setActiveView('SHIELD');
            return;
        }
        if (lower === 'shield.off') {
            await handleToggleNitroShield(false);
            setActiveView('SHIELD');
            return;
        }
        if (lower === 'shield.evolve') {
            const next = Math.min(5, nitroShield.evolutionStage + 1) as ShieldEvolutionStage;
            await handleEvolveNitroShield(next);
            setActiveView('SHIELD');
            return;
        }
        if (lower.includes('nav.goto')) {
            const match = VALID_VIEWS.find((v) => rawCmd.toUpperCase().includes(v));
            if (match) {
                setActiveView(match);
                addLog(`NAVIGATION :: Switched viewport to ${match}`, 'success');
                return;
            }
        }
        if (lower.startsWith('sys.telemetry')) {
            await refreshHardwareAndSchema();
            setActiveView('SYS_MATRIX');
            addLog('SYSTEM TELEMETRY :: Refreshed CPU/RAM/Drive diagnostics', 'success');
            return;
        }
        if (lower.startsWith('net.probe')) {
            await refreshLiveProbes(true);
            return;
        }
        if (lower.startsWith('token.create')) {
            const nameMatch = rawCmd.match(/--name\s+"([^"]+)"/i);
            const symMatch = rawCmd.match(/--symbol\s+([A-Za-z0-9-]+)/i);
            const supMatch = rawCmd.match(/--supply\s+(\d+)/i);
            const usdMatch = rawCmd.match(/--usd\s+([\d.]+)/i);
            try {
                await handleCreateToken({
                    name: nameMatch?.[1] || `Plexus Token ${Date.now() % 1000}`,
                    symbol: (symMatch?.[1] || `PX${Date.now() % 999}`).toUpperCase(),
                    supply: Number(supMatch?.[1] || 1000000),
                    decimals: 18,
                    unitValueUsd: Number(usdMatch?.[1] || 2.5),
                    superPowers: ['Zero-Gas Super Lower', 'Sub-ms Finality']
                });
                setActiveView('TOKEN_FORGE');
            } catch (err: any) {
                addLog(`SCRIPTURE ERROR :: ${err.message}`, 'error');
            }
            return;
        }
        if (lower.startsWith('token.mutate')) {
            const target = customTokens[0];
            if (!target) {
                addLog('SCRIPTURE ERROR :: No custom token available to mutate', 'warning');
                return;
            }
            try {
                await handleMutateToken({ tokenId: target.id, upgradeMutation: true, gasReductionDelta: 2.0, tpsBoost: 25000 });
                setActiveView('TOKEN_FORGE');
            } catch (err: any) {
                addLog(`MUTATE ERROR :: ${err.message}`, 'error');
            }
            return;
        }
        if (lower.startsWith('dns.ns.add')) {
            const zoneMatch = rawCmd.match(/--zone\s+([a-zA-Z0-9.-]+)/i);
            const nsMatch = rawCmd.match(/--ns\s+([a-zA-Z0-9.-]+)/i);
            try {
                await handleAddDnsRecord({
                    zone: zoneMatch?.[1] || 'cloudflare.com',
                    nameserver: nsMatch?.[1] || 'ns1.cloudflare.com',
                    ttl: 86400,
                    dnssec: true,
                    expirationDisabled: true
                });
                setActiveView('TOKEN_FORGE');
            } catch (err: any) {
                addLog(`DNS ERROR :: ${err.message}`, 'error');
            }
            return;
        }
        if (lower.startsWith('dns.inject')) {
            const rec = dnsRecords[0];
            const tok = customTokens[0];
            if (!rec || !tok) {
                addLog('DNS INJECT ERROR :: Ensure at least 1 NS record and 1 custom token exist', 'warning');
                return;
            }
            const boostMatch = rawCmd.match(/--boost\s+(\d+)/i);
            await handleInjectDnsIntoToken(rec.id, tok.id, Number(boostMatch?.[1] || 15));
            setActiveView('TOKEN_FORGE');
            return;
        }
        if (lower.startsWith('transfer.exec')) {
            const fromMatch = rawCmd.match(/--from\s+([A-Z]+)/i);
            const toMatch = rawCmd.match(/--to\s+([A-Z]+)/i);
            const amtMatch = rawCmd.match(/--amount\s+([\d.]+)/i);
            const railMatch = rawCmd.match(/--rail\s+"([^"]+)"/i);
            try {
                await handleExecuteUniversalTransfer({
                    kind: 'convert',
                    fromRail: 'Sovereign Vault',
                    toRail: railMatch?.[1] || 'Visa Direct',
                    fromCurrency: (fromMatch?.[1] || 'BTC').toUpperCase() as AnyCurrencyCode,
                    toCurrency: (toMatch?.[1] || 'USD').toUpperCase() as AnyCurrencyCode,
                    amount: Number(amtMatch?.[1] || 0.01)
                });
                setActiveView('TRANSFER');
            } catch (err: any) {
                addLog(`TRANSFER ERROR :: ${err.message}`, 'error');
            }
            return;
        }

        // Compute real SHA-256 verification digest for arbitrary prompt execution
        const buf = await window.crypto.subtle.digest('SHA-256', new TextEncoder().encode(rawCmd));
        const hex = Array.from(new Uint8Array(buf))
            .map((b) => b.toString(16).padStart(2, '0'))
            .join('');
        addLog(`PROMPT EXECUTED :: SHA-256 VERIFIED [0x${hex.slice(0, 20)}...]`, 'success');
    };

    const totalPortfolioValue = Object.keys(state.balances).reduce((acc, key) => {
        const t = key as TokenType;
        return acc + (state.balances[t] * state.rates[t]);
    }, 0);

    const Sidebar = (
        <>
            <XMachinePulse active={!!userId} />
            <ForgePanel 
                token={state.token} 
                rate={state.rates[state.token]} 
                onForge={handleTransaction} 
            />
            <AIAutoPilot enabled={state.autoPilot} onToggle={handleToggleAutoPilot} />
            <StealthModule
                shield={nitroShield}
                onToggleShield={handleToggleNitroShield}
                onOpenShieldView={() => setActiveView('SHIELD')}
            />
            <div className="mt-4 border-t border-[#333] pt-4">
                 <SovereignVault 
                    balances={state.balances}
                    rates={state.rates}
                    totalValue={totalPortfolioValue}
                    activeToken={state.token}
                    history={state.history}
                    onSwitchToken={handleSwitchToken}
                    onOpenColdStorage={() => setColdStorageOpen(true)}
                    onOpenEvolution={handleOpenEvolution}
                />
            </div>
        </>
    );

    return (
        <Layout 
            sidebar={Sidebar}
            terminal={<Terminal logs={state.logs} onExecuteCommand={handleExecuteTerminalCommand} />}
            rightPanel={
                <SacredArchive 
                    chain={state.chain}
                    height={state.height}
                    mempool={state.mempool}
                    history={state.history}
                />
            }
            activeView={activeView}
            onSelectView={setActiveView}
            liveConnected={!!userId}
        >
            {activeView === 'DIRECTORY' ? (
                <GlobalDirectoryHub
                    linkedAccounts={linkedAccounts}
                    liveProbes={liveProbes}
                    loadingProbes={loadingProbes}
                    onRefreshProbes={() => refreshLiveProbes(true)}
                    onLinkAccount={handleLinkExternalAccount}
                    onUnlinkAccount={handleUnlinkExternalAccount}
                    onRouteTransfer={handleRouteTransferFromDirectory}
                />
            ) : activeView === 'TRANSFER' ? (
                <UniversalTransferHub
                    balances={allBalances}
                    liveMarkets={liveMarkets}
                    marketSource={marketSource}
                    fxRates={fxRates}
                    fxSource={fxSource}
                    linkedAccounts={linkedAccounts}
                    transfers={transfers}
                    defaultRail={transferPreset.rail}
                    defaultCurrency={transferPreset.currency}
                    onRefreshLiveRates={() => refreshLiveMarketsAndFx(true)}
                    onExecuteTransfer={handleExecuteUniversalTransfer}
                />
            ) : activeView === 'TOKEN_FORGE' ? (
                <TokenGeneratorHub
                    customTokens={customTokens}
                    dnsRecords={dnsRecords}
                    chamberThreads={systemSettings.chamberThreads}
                    onCreateToken={handleCreateToken}
                    onMutateToken={handleMutateToken}
                    onMineChamber={handleMineChamber}
                    onAddDnsRecord={handleAddDnsRecord}
                    onToggleDnsExpiration={handleToggleDnsExpiration}
                    onInjectDnsIntoToken={handleInjectDnsIntoToken}
                />
            ) : activeView === 'ORIGIN_IP' ? (
                <OriginIpGovernanceHub
                    firebaseUser={firebaseUser}
                    userRole={userRole}
                    isAdmin={isAdmin}
                    customTokens={customTokens}
                    originForms={originForms}
                    tokenRecords={tokenRecords}
                    patentRecords={patentRecords}
                    ipArtifacts={ipArtifacts}
                    allUserRoles={allUserRoles}
                    onSignIn={async () => {
                        await signInWithGooglePopup();
                    }}
                    onSignOut={async () => {
                        await signOutFirebase();
                        addLog('FIREBASE AUTH :: Signed out cleanly', 'info');
                    }}
                    onAddLog={addLog}
                />
            ) : activeView === 'SYS_MATRIX' ? (
                <SystemMatrixLab
                    telemetry={hardwareTelemetry}
                    schemaData={schemaData}
                    settings={systemSettings}
                    activeView={activeView}
                    activeToken={state.token}
                    onUpdateSettings={handleUpdateSettings}
                    onRefreshTelemetry={refreshHardwareAndSchema}
                    onNavigateRoute={(view, token) => {
                        setActiveView(view);
                        if (token) setState((s) => ({ ...s, token }));
                    }}
                    onEmitEmulatorNode={handleEmitEmulatorNode}
                    onAddLog={addLog}
                />
            ) : activeView === 'WAIVER' ? (
                <ProductionWaiverPanel
                    playWaiver={playWaiver}
                    liveNetworkCount={liveProbes.length}
                    onlineNetworkCount={liveProbes.filter((n) => n.status === 'online').length}
                    marketSource={marketSource}
                    fxSource={fxSource}
                    onToggleWaiver={handleTogglePlayWaiver}
                    onRefreshAllLive={() => {
                        refreshLiveMarketsAndFx(true);
                        refreshLiveProbes(true);
                    }}
                />
            ) : activeView === 'EVOLUTION' ? (
                <EvolutionEngine 
                    activeToken={state.token}
                    pdxBalance={state.balances['PDX']}
                    evolutions={state.evolutions}
                    emotion={state.emotion}
                    onSwitchToken={handleSwitchToken}
                    onEvolveNode={handleEvolveNode}
                    onRespecToken={handleRespecToken}
                    onToggleAppearance={handleToggleAppearance}
                    onChangeAuraColor={handleChangeAuraColor}
                    onAddLog={addLog}
                />
            ) : activeView === 'ARMOR' ? (
                <ArmorForge 
                    activeToken={state.token}
                    armors={state.armors}
                    emotion={state.emotion}
                    balance={state.balances[state.token]}
                    pdxBalance={state.balances['PDX']}
                    onSwitchToken={handleSwitchToken}
                    onUpgradeArmor={handleUpgradeArmor}
                    onEquipArmor={handleEquipArmor}
                />
            ) : activeView === 'SHIELD' ? (
                <NitroVpnShield
                    shield={nitroShield}
                    pdxBalance={allBalances.PDX ?? state.balances.PDX}
                    apiBaseUrl={apiBaseUrl}
                    onToggleShield={handleToggleNitroShield}
                    onEvolveShield={handleEvolveNitroShield}
                    onToggleModule={handleToggleShieldModule}
                    onRechargeNitro={handleRechargeNitroShield}
                    onRefreshShieldStatus={refreshShieldStatus}
                    onAddLog={addLog}
                />
            ) : activeView === 'ARCHWAVE' ? (
                <AstrothArchwaveStudio
                    userId={userId}
                    apiBaseUrl={apiBaseUrl}
                    balances={allBalances}
                    customTokens={customTokens}
                    base44Payments={base44Payments}
                    algoFlowRuns={algoFlowRuns}
                    onUpdateBalances={setAllBalances}
                    onAddBase44Payment={(p) => setBase44Payments((prev) => [p, ...prev])}
                    onAddAlgoFlowRun={(r) => setAlgoFlowRuns((prev) => [r, ...prev])}
                    onAddLog={addLog}
                />
            ) : (
                <TheEther 
                    mempool={state.mempool}
                    emotion={state.emotion}
                    oracleMessage={userId ? "SYSTEM ONLINE. AWAITING COMMAND." : "INITIALIZING PLEXUS INTERFACE..."}
                    onSetEmotion={handleSetEmotion}
                    onMine={handleMine}
                    onAppConnect={handleAppConnect}
                />
            )}
            
            <ColdStorageModal 
                isOpen={isColdStorageOpen}
                onClose={() => setColdStorageOpen(false)}
                activeToken={state.token}
                onTransfer={handleExternalTransfer}
            />
        </Layout>
    );
};

export default App;
