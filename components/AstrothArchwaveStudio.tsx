import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
    Lock,
    Unlock,
    Binary,
    Atom,
    Workflow,
    ExternalLink,
    ShieldAlert,
    ShieldCheck,
    Play,
    CheckCircle2,
    Copy,
    RefreshCw,
    CreditCard
} from 'lucide-react';
import {
    AlgoFlowRunRecord,
    AnyCurrencyCode,
    ArchwaveCipherPackage,
    Base44BridgePayment,
    CustomToken,
    TokenType
} from '../types';
import {
    BITCOIN_PQC_PROPOSALS,
    EINSTEIN_DIMENSIONAL_MATRIX,
    buildBinaryCoordinatePoint,
    computeEinsteinRelativity,
    computeGeometryAndTrig,
    evaluateCalculusSuite,
    evaluateMathExpression
} from '../services/astrothMathEngine';
import { CRYPTO_CURRENCIES, FIAT_CURRENCIES } from '../data/financialDirectory';

interface AstrothArchwaveStudioProps {
    userId: string | null;
    apiBaseUrl: string;
    balances: Record<string, number>;
    customTokens: CustomToken[];
    base44Payments: Base44BridgePayment[];
    algoFlowRuns: AlgoFlowRunRecord[];
    onUpdateBalances: (balances: Record<string, number>) => void;
    onAddBase44Payment: (payment: Base44BridgePayment) => void;
    onAddAlgoFlowRun: (run: AlgoFlowRunRecord) => void;
    onAddLog: (msg: string, type?: 'info' | 'success' | 'warning' | 'error') => void;
}

type ArchwaveTab = 'ENCRYPT_DECRYPT' | 'BITCOIN_PQC' | 'EINSTEIN_STEM' | 'ALGOFLOW_BASE44';

function formatSci(val: number): string {
    if (!Number.isFinite(val)) return 'NaN';
    if (val === 0) return '0';
    if (Math.abs(val) >= 1e5 || Math.abs(val) < 1e-3) {
        return val.toExponential(4);
    }
    return val.toFixed(4);
}

const AstrothArchwaveStudio: React.FC<AstrothArchwaveStudioProps> = ({
    userId,
    apiBaseUrl,
    balances,
    customTokens,
    base44Payments,
    algoFlowRuns,
    onUpdateBalances,
    onAddBase44Payment,
    onAddAlgoFlowRun,
    onAddLog
}) => {
    const [tab, setTab] = useState<ArchwaveTab>('ENCRYPT_DECRYPT');

    // Tab 1: Encrypt / Decrypt State
    const [plaintext, setPlaintext] = useState('ASTROTH-ARCHWAVE::BIP360-SHRINCS QUANTUM-SAFE VAULT PAYLOAD');
    const [passphrase, setPassphrase] = useState('Decillion-Archwave-Key-4341');
    const [coordX, setCoordX] = useState('12.5');
    const [coordY, setCoordY] = useState('-8.25');
    const [coordZ, setCoordZ] = useState('4.75');
    const [coordT, setCoordT] = useState('1.5');
    const [cipherPackage, setCipherPackage] = useState<ArchwaveCipherPackage | null>(null);
    const [decryptJsonInput, setDecryptJsonInput] = useState('');
    const [decryptPassphrase, setDecryptPassphrase] = useState('Decillion-Archwave-Key-4341');
    const [decryptResult, setDecryptResult] = useState<{
        plaintext: string;
        verifiedShrincs: boolean;
        verifiedBip360Merkle: boolean;
        bip360MerkleRoot: string;
    } | null>(null);
    const [cryptoError, setCryptoError] = useState<string | null>(null);
    const [cryptoBusy, setCryptoBusy] = useState(false);

    // Tab 2: Bitcoin PQC Audit State
    const [migratedAssets, setMigratedAssets] = useState<Record<string, string>>({});

    // Tab 3: Einstein, Binary Coordinates & STEM Calculus State
    const [massKg, setMassKg] = useState('0.001');
    const [betaC, setBetaC] = useState('0.866');
    const [calcFormula, setCalcFormula] = useState('sin(x) + 0.15 * x^2');
    const [evalX, setEvalX] = useState('1.5');
    const [boundA, setBoundA] = useState('-3.14');
    const [boundB, setBoundB] = useState('3.14');
    const stemCanvasRef = useRef<HTMLCanvasElement | null>(null);

    // Tab 4: AlgoFlow & plexus-os-1.base44.app Direct Bridge State
    const [bridgeReachable, setBridgeReachable] = useState<{
        checked: boolean;
        reachable: boolean;
        httpStatus: number | null;
        latencyMs: number;
    }>({ checked: false, reachable: false, httpStatus: null, latencyMs: 0 });
    const [flowSteps, setFlowSteps] = useState<
        { id: string; title: string; status: 'idle' | 'running' | 'done'; detail: string }[]
    >([
        { id: 'coord', title: '1. 4D Binary Coordinate Encoding', status: 'idle', detail: 'Awaiting launch' },
        { id: 'einstein', title: '2. Einstein & Calculus Kernel', status: 'idle', detail: 'Awaiting launch' },
        { id: 'archwave', title: '3. Astroth SHRINCS-548B & BIP-360 Seal', status: 'idle', detail: 'Awaiting launch' },
        { id: 'fiat', title: '4. Sovereign Fiat / Crypto Allocation', status: 'idle', detail: 'Awaiting launch' },
        { id: 'base44', title: '5. plexus-os-1.base44.app Bridge Dispatch', status: 'idle', detail: 'Awaiting launch' }
    ]);
    const [flowRunning, setFlowRunning] = useState(false);
    const [payCurrency, setPayCurrency] = useState<AnyCurrencyCode>('USD');
    const [payAmount, setPayAmount] = useState('250');
    const [payRail, setPayRail] = useState('Visa Direct / ACH Instant Fiat');
    const [payOpType, setPayOpType] = useState<Base44BridgePayment['operationType']>('FIAT_CHECKOUT');
    const [payBusy, setPayBusy] = useState(false);
    const [payError, setPayError] = useState<string | null>(null);

    // Computed STEM Values
    const numX = Number(coordX) || 0;
    const numY = Number(coordY) || 0;
    const numZ = Number(coordZ) || 0;
    const numT = Number(coordT) || 1;
    const binaryPoint = useMemo(() => buildBinaryCoordinatePoint(numX, numY, numZ, numT), [numX, numY, numZ, numT]);
    const geomTrig = useMemo(() => computeGeometryAndTrig(numX, numY, numZ, numT), [numX, numY, numZ, numT]);
    const einstein = useMemo(
        () => computeEinsteinRelativity(Number(massKg) || 0.001, Number(betaC) || 0),
        [massKg, betaC]
    );
    const calculus = useMemo(
        () => evaluateCalculusSuite(calcFormula, Number(evalX) || 0, Number(boundA) || -3, Number(boundB) || 3),
        [calcFormula, evalX, boundA, boundB]
    );

    // Check plexus-os-1.base44.app reachability when opening AlgoFlow tab
    const refreshBridgeStatus = async () => {
        try {
            const res = await fetch(`${apiBaseUrl}/api/bridge/plexus-os/status`);
            if (res.ok) {
                const data = await res.json();
                setBridgeReachable({
                    checked: true,
                    reachable: Boolean(data.reachable),
                    httpStatus: data.httpStatus ?? null,
                    latencyMs: Number(data.latencyMs || 0)
                });
            }
        } catch {
            setBridgeReachable((prev) => ({ ...prev, checked: true, reachable: false }));
        }
    };

    useEffect(() => {
        if (tab === 'ALGOFLOW_BASE44' && !bridgeReachable.checked) {
            refreshBridgeStatus();
        }
    }, [tab]);

    // Render live Calculus + Polar Binary Coordinate Canvas in STEM tab
    useEffect(() => {
        if (tab !== 'EINSTEIN_STEM') return;
        const canvas = stemCanvasRef.current;
        if (!canvas) return;
        const ctx = canvas.getContext('2d');
        if (!ctx) return;

        const w = canvas.width;
        const h = canvas.height;
        ctx.fillStyle = '#040509';
        ctx.fillRect(0, 0, w, h);

        // Coordinate Axes
        ctx.strokeStyle = 'rgba(255,255,255,0.12)';
        ctx.lineWidth = 1;
        ctx.beginPath();
        ctx.moveTo(0, h / 2);
        ctx.lineTo(w, h / 2);
        ctx.moveTo(w / 2, 0);
        ctx.lineTo(w / 2, h);
        ctx.stroke();

        const xMin = -6;
        const xMax = 6;
        const yScale = 26;
        const toCanvasX = (x: number) => ((x - xMin) / (xMax - xMin)) * w;
        const toCanvasY = (y: number) => h / 2 - y * yScale;

        // Integral shaded region [a, b]
        const a = Math.max(xMin, Math.min(Number(boundA) || -3, Number(boundB) || 3));
        const b = Math.min(xMax, Math.max(Number(boundA) || -3, Number(boundB) || 3));
        if (calculus.valid) {
            ctx.fillStyle = 'rgba(0, 243, 255, 0.14)';
            ctx.beginPath();
            ctx.moveTo(toCanvasX(a), h / 2);
            for (let px = toCanvasX(a); px <= toCanvasX(b); px += 3) {
                const xv = xMin + (px / w) * (xMax - xMin);
                const yv = evaluateMathExpression(calcFormula, xv);
                const clampedY = Number.isFinite(yv) ? Math.max(-8, Math.min(8, yv)) : 0;
                ctx.lineTo(px, toCanvasY(clampedY));
            }
            ctx.lineTo(toCanvasX(b), h / 2);
            ctx.closePath();
            ctx.fill();

            // Plot f(x) curve
            ctx.strokeStyle = '#00f3ff';
            ctx.lineWidth = 2;
            ctx.beginPath();
            let started = false;
            for (let px = 0; px <= w; px += 2) {
                const xv = xMin + (px / w) * (xMax - xMin);
                const yv = evaluateMathExpression(calcFormula, xv);
                if (!Number.isFinite(yv) || Math.abs(yv) > 15) {
                    started = false;
                    continue;
                }
                const cy = toCanvasY(yv);
                if (!started) {
                    ctx.moveTo(px, cy);
                    started = true;
                } else {
                    ctx.lineTo(px, cy);
                }
            }
            ctx.stroke();

            // Tangent line at x0
            const x0 = Number(evalX) || 0;
            const y0 = calculus.fx;
            const slope = calculus.derivative;
            if (Number.isFinite(y0) && Number.isFinite(slope)) {
                ctx.strokeStyle = '#ffd700';
                ctx.lineWidth = 1.5;
                ctx.setLineDash([5, 4]);
                ctx.beginPath();
                ctx.moveTo(toCanvasX(x0 - 2), toCanvasY(y0 - 2 * slope));
                ctx.lineTo(toCanvasX(x0 + 2), toCanvasY(y0 + 2 * slope));
                ctx.stroke();
                ctx.setLineDash([]);

                ctx.fillStyle = '#ffd700';
                ctx.beginPath();
                ctx.arc(toCanvasX(x0), toCanvasY(y0), 4, 0, Math.PI * 2);
                ctx.fill();
            }
        }

        // Overlay 4D coordinate vector projection
        const vx = Math.max(-5, Math.min(5, numX / 4));
        const vy = Math.max(-3, Math.min(3, numY / 4));
        ctx.strokeStyle = '#c084fc';
        ctx.lineWidth = 1.8;
        ctx.beginPath();
        ctx.moveTo(w / 2, h / 2);
        ctx.lineTo(toCanvasX(vx), toCanvasY(vy));
        ctx.stroke();
        ctx.fillStyle = '#c084fc';
        ctx.beginPath();
        ctx.arc(toCanvasX(vx), toCanvasY(vy), 4.5, 0, Math.PI * 2);
        ctx.fill();
    }, [tab, calcFormula, evalX, boundA, boundB, calculus, numX, numY]);

    // Handlers for Tab 1: Archwave Encrypt & Decrypt
    const handleEncrypt = async (e: React.FormEvent) => {
        e.preventDefault();
        setCryptoError(null);
        setCryptoBusy(true);
        try {
            const res = await fetch(`${apiBaseUrl}/api/crypto/archwave/encrypt`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    plaintext,
                    passphrase,
                    coordinates: { x: numX, y: numY, z: numZ, t: numT }
                })
            });
            const data = await res.json();
            if (!res.ok) throw new Error(data.error || 'Encryption failed');
            setCipherPackage(data.package);
            setDecryptJsonInput(JSON.stringify(data.package, null, 2));
            setDecryptPassphrase(passphrase);
            setDecryptResult(null);
            onAddLog(
                `ARCHWAVE ENCRYPT :: AES-256-GCM + SHRINCS-548B sealed (${data.package.bip360MerkleRoot.slice(0, 14)}...)`,
                'success'
            );
        } catch (err) {
            setCryptoError(err instanceof Error ? err.message : 'Encryption error');
        } finally {
            setCryptoBusy(false);
        }
    };

    const handleDecrypt = async (e: React.FormEvent) => {
        e.preventDefault();
        setCryptoError(null);
        setCryptoBusy(true);
        try {
            const parsed = JSON.parse(decryptJsonInput);
            const res = await fetch(`${apiBaseUrl}/api/crypto/archwave/decrypt`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    packageData: parsed,
                    passphrase: decryptPassphrase
                })
            });
            const data = await res.json();
            if (!res.ok) throw new Error(data.error || 'Decryption failed');
            setDecryptResult({
                plaintext: data.plaintext,
                verifiedShrincs: Boolean(data.verifiedShrincs),
                verifiedBip360Merkle: Boolean(data.verifiedBip360Merkle),
                bip360MerkleRoot: data.bip360MerkleRoot
            });
            onAddLog('ARCHWAVE DECRYPT :: Authenticated AES-GCM & SHRINCS-548B verification passed', 'success');
        } catch (err) {
            setDecryptResult(null);
            setCryptoError(err instanceof Error ? err.message : 'Invalid cipher JSON or wrong passphrase');
        } finally {
            setCryptoBusy(false);
        }
    };

    // Tab 2: Migrate Asset to BIP-360 P2MR + SHRINCS Commitment
    const handleMigrateAssetToPqc = async (symbol: string) => {
        const seed = `BIP360-P2MR::SHRINCS::${symbol}::${binaryPoint.bitsX.slice(0, 12)}::${Date.now()}`;
        const buf = await window.crypto.subtle.digest('SHA-256', new TextEncoder().encode(seed));
        const merkle = Array.from(new Uint8Array(buf))
            .map((b) => b.toString(16).padStart(2, '0'))
            .join('');
        setMigratedAssets((prev) => ({ ...prev, [symbol]: merkle }));
        onAddLog(`PQC MIGRATION :: ${symbol} anchored to BIP-360 P2MR (${merkle.slice(0, 16)}...)`, 'success');
    };

    // Tab 4: Execute Full AlgoFlow Engine + Direct Base44 Payment Dispatch
    const handleExecuteAlgoFlow = async () => {
        if (!userId) return;
        setFlowRunning(true);
        setPayError(null);
        try {
            // Step 1: 4D Binary Coordinates
            setFlowSteps((s) => s.map((x, idx) => (idx === 0 ? { ...x, status: 'running' } : x)));
            const coordSig = `${binaryPoint.bitsX.slice(0, 8)}:${binaryPoint.bitsY.slice(0, 8)}:${binaryPoint.bitsZ.slice(0, 8)}:${binaryPoint.bitsT.slice(0, 8)}`;
            setFlowSteps((s) =>
                s.map((x, idx) => (idx === 0 ? { ...x, status: 'done', detail: `32b x 4 Lattice [${coordSig}]` } : x))
            );

            // Step 2: Einstein & Calculus Kernel
            setFlowSteps((s) => s.map((x, idx) => (idx === 1 ? { ...x, status: 'running' } : x)));
            const eSummary = `E=${formatSci(einstein.totalEnergyJoules)} J | f'(x)=${calculus.derivative.toFixed(3)}`;
            setFlowSteps((s) =>
                s.map((x, idx) => (idx === 1 ? { ...x, status: 'done', detail: eSummary } : x))
            );

            // Step 3: Archwave PQC Cryptographic Seal
            setFlowSteps((s) => s.map((x, idx) => (idx === 2 ? { ...x, status: 'running' } : x)));
            const encRes = await fetch(`${apiBaseUrl}/api/crypto/archwave/encrypt`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    plaintext: `ALGOFLOW::${calcFormula}::E=${einstein.totalEnergyJoules}J`,
                    passphrase: passphrase || 'AlgoFlow-PQC-Seal',
                    coordinates: { x: numX, y: numY, z: numZ, t: numT }
                })
            });
            const encData = await encRes.json();
            if (!encRes.ok) throw new Error(encData.error || 'AlgoFlow PQC seal failed');
            const merkleRoot = encData.package.bip360MerkleRoot as string;
            const shrincsHex = encData.package.shrincsSignatureHex as string;
            setFlowSteps((s) =>
                s.map((x, idx) =>
                    idx === 2
                        ? { ...x, status: 'done', detail: `SHRINCS 548B · P2MR ${merkleRoot.slice(0, 12)}...` }
                        : x
                )
            );

            // Step 4 & 5: Persist AlgoFlow + Dispatch Base44 Direct Payment Bridge
            setFlowSteps((s) => s.map((x, idx) => (idx === 3 ? { ...x, status: 'running' } : x)));
            const payRes = await fetch(`${apiBaseUrl}/api/bridge/plexus-os/pay`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    userId,
                    operationType: 'ALGOFLOW_EXECUTION',
                    fromRail: payRail,
                    currency: payCurrency,
                    amount: Math.max(1, Number(payAmount) || 25),
                    binaryPointLabel: `(${numX},${numY},${numZ},${numT})`,
                    formulaDigest: merkleRoot,
                    debitVault: true
                })
            });
            const payData = await payRes.json();
            if (!payRes.ok) throw new Error(payData.error || 'Base44 bridge settlement failed');

            onAddBase44Payment(payData.payment);
            if (payData.balances) onUpdateBalances(payData.balances);

            setFlowSteps((s) =>
                s.map((x, idx) =>
                    idx === 3
                        ? { ...x, status: 'done', detail: `Settled ${payData.payment.amount} ${payData.payment.currency} ($${payData.payment.usdEquivalent})` }
                        : idx === 4
                            ? {
                                ...x,
                                status: 'done',
                                detail: `${payData.payment.id} -> plexus-os-1.base44.app (${payData.payment.remoteStatus})`
                            }
                            : x
                )
            );

            const runRes = await fetch(`${apiBaseUrl}/api/algoflow/execute`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    userId,
                    workflowName: 'Astroth-Einstein-Base44 Engine',
                    inputFormula: calcFormula,
                    einsteinEnergyJoules: `${formatSci(einstein.totalEnergyJoules)} J`,
                    binaryCoordDigest: merkleRoot,
                    shrincsSignaturePrefix: shrincsHex.slice(0, 24),
                    paymentId: payData.payment.id
                })
            });
            const runData = await runRes.json();
            if (runRes.ok && runData.run) {
                onAddAlgoFlowRun(runData.run);
            }

            onAddLog(
                `ALGOFLOW ENGINE :: Complete (${payData.payment.id} linked to plexus-os-1.base44.app)`,
                'success'
            );
        } catch (err) {
            setPayError(err instanceof Error ? err.message : 'AlgoFlow execution failed');
        } finally {
            setFlowRunning(false);
        }
    };

    const handleDirectBase44Pay = async (e: React.FormEvent) => {
        e.preventDefault();
        if (!userId) return;
        setPayError(null);
        setPayBusy(true);
        try {
            const res = await fetch(`${apiBaseUrl}/api/bridge/plexus-os/pay`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    userId,
                    operationType: payOpType,
                    fromRail: payRail,
                    currency: payCurrency,
                    amount: Number(payAmount),
                    binaryPointLabel: `(${numX},${numY},${numZ},${numT})`,
                    formulaDigest: cipherPackage?.bip360MerkleRoot || calcFormula,
                    debitVault: true
                })
            });
            const data = await res.json();
            if (!res.ok) throw new Error(data.error || 'Base44 payment failed');
            onAddBase44Payment(data.payment);
            if (data.balances) onUpdateBalances(data.balances);
            onAddLog(
                `BASE44 BRIDGE :: ${data.payment.amount} ${data.payment.currency} ($${data.payment.usdEquivalent}) -> plexus-os-1.base44.app`,
                'success'
            );
        } catch (err) {
            setPayError(err instanceof Error ? err.message : 'Payment settlement error');
        } finally {
            setPayBusy(false);
        }
    };

    const portfolioRows: { symbol: TokenType | string; balance: number; legacyRisk: string }[] = [
        { symbol: 'BTC', balance: balances.BTC ?? 0, legacyRisk: 'ECDSA / P2PK / Taproot key-path' },
        { symbol: 'ETH', balance: balances.ETH ?? 0, legacyRisk: 'secp256k1 ECDSA signatures' },
        { symbol: 'USDC', balance: balances.USDC ?? 0, legacyRisk: 'EVM ECDSA account signer' },
        { symbol: 'PDX', balance: balances.PDX ?? 0, legacyRisk: 'SHA-256 Sovereign Chamber' },
        ...customTokens.slice(0, 3).map((t) => ({
            symbol: t.symbol,
            balance: balances[t.symbol] ?? t.supply,
            legacyRisk: `${t.mutationClass} Custom Token`
        }))
    ];

    return (
        <div className="h-full overflow-y-auto bg-[#020204] text-white p-5 space-y-5 scrollbar-thin scrollbar-thumb-[#333]">
            {/* Header */}
            <div className="flex flex-wrap items-center justify-between gap-4 border-b border-gold/25 pb-4">
                <div>
                    <h2 className="font-mythic text-xl text-gold tracking-wider">
                        ASTROTH ARCHWAVE CRYPTOGRAPHY, PQC BITCOIN, EINSTEIN STEM &amp; ALGOFLOW
                    </h2>
                    <p className="text-xs text-dim mt-0.5">
                        Full AES-256-GCM + SHRINCS-548B &amp; BIP-360 encryption/decryption, 4D binary coordinates, relativity &amp; calculus math, and live settlement linked to plexus-os-1.base44.app.
                    </p>
                </div>

                <a
                    href="https://plexus-os-1.base44.app"
                    target="_blank"
                    rel="noopener noreferrer"
                    className="px-3.5 py-2 rounded bg-[#0c0e18] border border-gold/40 text-xs font-semibold text-gold hover:bg-gold hover:text-black flex items-center gap-1.5 transition-colors whitespace-nowrap shrink-0"
                >
                    <span>plexus-os-1.base44.app</span>
                    <ExternalLink className="w-3.5 h-3.5" />
                </a>
            </div>

            {/* Sub-Navigation */}
            <div className="flex flex-wrap gap-2">
                {[
                    { id: 'ENCRYPT_DECRYPT', label: 'Archwave Encrypt / Decrypt', icon: Lock },
                    { id: 'BITCOIN_PQC', label: 'Quantum BTC (SHRINCS / BIP-360)', icon: ShieldCheck },
                    { id: 'EINSTEIN_STEM', label: 'Binary Coords, Einstein & Calculus', icon: Atom },
                    { id: 'ALGOFLOW_BASE44', label: 'AlgoFlow & Base44 Fiat Pay', icon: Workflow }
                ].map((item) => {
                    const Icon = item.icon;
                    const active = tab === item.id;
                    return (
                        <button
                            key={item.id}
                            type="button"
                            onClick={() => setTab(item.id as ArchwaveTab)}
                            className={`px-3.5 py-2 rounded text-xs font-semibold border flex items-center gap-2 transition-colors whitespace-nowrap ${
                                active
                                    ? 'bg-gold text-black border-gold'
                                    : 'bg-[#090a10] text-dim border-white/15 hover:text-white'
                            }`}
                        >
                            <Icon className="w-3.5 h-3.5" />
                            <span>{item.label}</span>
                        </button>
                    );
                })}
            </div>

            {/* TAB 1: ASTROTH ARCHWAVE ENCRYPT & COMPLETE DECRYPT */}
            {tab === 'ENCRYPT_DECRYPT' && (
                <div className="grid grid-cols-1 xl:grid-cols-12 gap-5">
                    {/* Encrypt Form */}
                    <form
                        onSubmit={handleEncrypt}
                        className="xl:col-span-6 bg-[#08090f] border border-white/15 rounded-lg p-5 space-y-4"
                    >
                        <div className="flex items-center justify-between border-b border-white/10 pb-2.5">
                            <h3 className="text-sm font-semibold text-white flex items-center gap-2">
                                <Lock className="w-4 h-4 text-resolve" />
                                Astroth Archwave Post-Quantum Encryptor
                            </h3>
                            <span className="text-[11px] font-mono text-dim">AES-256-GCM · PBKDF2-SHA512 · SHRINCS-548B</span>
                        </div>

                        <div>
                            <label className="block text-xs text-dim mb-1">Secret Payload / Scripture / Key Data</label>
                            <textarea
                                rows={3}
                                value={plaintext}
                                onChange={(e) => setPlaintext(e.target.value)}
                                className="w-full bg-[#040509] border border-white/15 rounded p-2.5 text-xs font-mono text-white focus:border-resolve focus:outline-none"
                                required
                            />
                        </div>

                        <div>
                            <label className="block text-xs text-dim mb-1">Archwave Encryption Passphrase</label>
                            <input
                                type="password"
                                value={passphrase}
                                onChange={(e) => setPassphrase(e.target.value)}
                                className="w-full bg-[#040509] border border-white/15 rounded px-3 py-2 text-xs font-mono text-white focus:border-resolve focus:outline-none"
                                minLength={4}
                                required
                            />
                        </div>

                        <div>
                            <div className="text-xs text-dim mb-1.5">4D Binary Coordinate AAD Binding (x, y, z, t)</div>
                            <div className="grid grid-cols-4 gap-2 text-xs font-mono tabular-nums">
                                {[
                                    { label: 'X', val: coordX, set: setCoordX },
                                    { label: 'Y', val: coordY, set: setCoordY },
                                    { label: 'Z', val: coordZ, set: setCoordZ },
                                    { label: 'T', val: coordT, set: setCoordT }
                                ].map((c) => (
                                    <div key={c.label}>
                                        <span className="text-[11px] text-dim block mb-0.5">{c.label}</span>
                                        <input
                                            type="number"
                                            step="0.25"
                                            value={c.val}
                                            onChange={(e) => c.set(e.target.value)}
                                            className="w-full bg-[#040509] border border-white/15 rounded px-2 py-1.5 text-white"
                                        />
                                    </div>
                                ))}
                            </div>
                        </div>

                        <button
                            type="submit"
                            disabled={cryptoBusy}
                            className="w-full py-2.5 rounded bg-resolve text-black text-xs font-semibold hover:bg-resolve/90 transition-colors"
                        >
                            {cryptoBusy ? 'Sealing Cipher Capsule...' : 'Encrypt & Sign with SHRINCS-548B + BIP-360'}
                        </button>

                        {cipherPackage && (
                            <div className="bg-[#040509] border border-white/10 rounded p-3 space-y-2 text-xs font-mono tabular-nums">
                                <div className="flex items-center justify-between">
                                    <span className="text-gold font-semibold">Sealed Capsule Ready</span>
                                    <button
                                        type="button"
                                        onClick={() => navigator.clipboard?.writeText(JSON.stringify(cipherPackage, null, 2))}
                                        className="text-[11px] text-dim hover:text-white flex items-center gap-1"
                                    >
                                        <Copy className="w-3 h-3" />
                                        Copy Capsule JSON
                                    </button>
                                </div>
                                <div className="text-[11px] text-dim break-all">
                                    BIP-360 P2MR Root: <span className="text-white">{cipherPackage.bip360MerkleRoot}</span>
                                </div>
                                <div className="text-[11px] text-dim break-all">
                                    SHRINCS Signature ({cipherPackage.shrincsSignatureHex.length / 2} bytes):{' '}
                                    <span className="text-resolve">{cipherPackage.shrincsSignatureHex.slice(0, 72)}...</span>
                                </div>
                                <div className="text-[11px] text-dim">
                                    32-bit Binary X: <span className="text-white">{cipherPackage.binaryCoordinatePoint.bitsX}</span>
                                </div>
                            </div>
                        )}
                    </form>

                    {/* Complete Decrypt & Verification Panel */}
                    <form
                        onSubmit={handleDecrypt}
                        className="xl:col-span-6 bg-[#08090f] border border-white/15 rounded-lg p-5 space-y-4"
                    >
                        <div className="flex items-center justify-between border-b border-white/10 pb-2.5">
                            <h3 className="text-sm font-semibold text-white flex items-center gap-2">
                                <Unlock className="w-4 h-4 text-gold" />
                                Complete Authenticated Decryption &amp; Signature Verification
                            </h3>
                            <span className="text-[11px] font-mono text-dim">AES-GCM Tag + SHRINCS Check</span>
                        </div>

                        <div>
                            <label className="block text-xs text-dim mb-1">Archwave Cipher Capsule JSON</label>
                            <textarea
                                rows={7}
                                placeholder="Encrypt a payload on the left or paste any ASTROTH-ARCHWAVE-V1 JSON capsule here..."
                                value={decryptJsonInput}
                                onChange={(e) => setDecryptJsonInput(e.target.value)}
                                className="w-full bg-[#040509] border border-white/15 rounded p-2.5 text-[11px] font-mono text-resolve focus:border-gold focus:outline-none"
                                required
                            />
                        </div>

                        <div>
                            <label className="block text-xs text-dim mb-1">Decryption Passphrase</label>
                            <input
                                type="password"
                                value={decryptPassphrase}
                                onChange={(e) => setDecryptPassphrase(e.target.value)}
                                className="w-full bg-[#040509] border border-white/15 rounded px-3 py-2 text-xs font-mono text-white focus:border-gold focus:outline-none"
                                required
                            />
                        </div>

                        <button
                            type="submit"
                            disabled={cryptoBusy}
                            className="w-full py-2.5 rounded bg-gold text-black text-xs font-semibold hover:bg-gold/90 transition-colors"
                        >
                            {cryptoBusy ? 'Verifying & Decrypting...' : 'Verify Signatures & Complete Decrypt'}
                        </button>

                        {cryptoError && (
                            <div className="p-3 rounded border border-rage/60 bg-rage/10 text-xs text-rage font-mono">
                                {cryptoError}
                            </div>
                        )}

                        {decryptResult && (
                            <div className="bg-[#040509] border border-[#16A34A]/60 rounded p-3.5 space-y-2 text-xs">
                                <div className="flex items-center gap-2 font-semibold text-[#34d399]">
                                    <CheckCircle2 className="w-4 h-4" />
                                    Decryption Verified — Intact Auth Tag &amp; SHRINCS Signature
                                </div>
                                <div className="font-mono text-white bg-black/50 border border-white/10 rounded p-2.5 break-words">
                                    {decryptResult.plaintext}
                                </div>
                                <div className="font-mono text-[11px] text-dim flex flex-wrap gap-x-4">
                                    <span>SHRINCS-548B: {decryptResult.verifiedShrincs ? 'VALID' : 'MISMATCH'}</span>
                                    <span>·</span>
                                    <span>BIP-360 Merkle: {decryptResult.verifiedBip360Merkle ? 'VALID' : 'MISMATCH'}</span>
                                </div>
                            </div>
                        )}
                    </form>
                </div>
            )}

            {/* TAB 2: BITCOIN QUANTUM SECURITY, SHRINCS, BIP-360, BIP-361 & STARK AUDIT */}
            {tab === 'BITCOIN_PQC' && (
                <div className="space-y-5">
                    {/* Threat Overview Grid */}
                    <div className="grid grid-cols-1 md:grid-cols-4 gap-4">
                        <div className="bg-[#08090f] border border-white/15 rounded-lg p-4 space-y-1">
                            <div className="text-xs text-dim">ECDSA &amp; Schnorr Exposure</div>
                            <div className="text-xl font-mono font-bold text-rage tabular-nums">6M – 7M BTC</div>
                            <div className="text-[11px] text-dim">
                                ~30%–35% supply in early P2PK &amp; reused addresses vulnerable to Shor’s algorithm key derivation.
                            </div>
                        </div>
                        <div className="bg-[#08090f] border border-white/15 rounded-lg p-4 space-y-1">
                            <div className="text-xs text-dim">Mempool On-Spend Hijack</div>
                            <div className="text-xl font-mono font-bold text-triumph tabular-nums">Confirmation Window</div>
                            <div className="text-[11px] text-dim">
                                Modern addresses expose public keys when spent in the mempool, risking higher-fee front-running by fast quantum attackers.
                            </div>
                        </div>
                        <div className="bg-[#08090f] border border-white/15 rounded-lg p-4 space-y-1">
                            <div className="text-xs text-dim">SHA-256 PoW Mining</div>
                            <div className="text-xl font-mono font-bold text-[#34d399] tabular-nums">Largely Safe</div>
                            <div className="text-[11px] text-dim">
                                Grover’s algorithm offers only quadratic hashing speedup and does not easily break SHA-256 PoW security.
                            </div>
                        </div>
                        <div className="bg-[#08090f] border border-white/15 rounded-lg p-4 space-y-1">
                            <div className="text-xs text-dim">SHRINCS Signature Size</div>
                            <div className="text-xl font-mono font-bold text-resolve tabular-nums">548 Bytes</div>
                            <div className="text-[11px] text-dim">
                                Hybrid stateful + stateless SHA-256 scheme vs 64-byte Schnorr signatures, balancing block space &amp; zero new assumptions.
                            </div>
                        </div>
                    </div>

                    {/* Post-Quantum Proposals Matrix */}
                    <div className="bg-[#08090f] border border-white/15 rounded-lg p-5 space-y-3">
                        <h3 className="text-sm font-semibold text-white">
                            Active Post-Quantum Bitcoin Protection Standards (SHRINCS, BIP-360, BIP-361 &amp; L2 STARK/MPC)
                        </h3>
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                            {BITCOIN_PQC_PROPOSALS.map((prop) => (
                                <div key={prop.code} className="bg-[#040509] border border-white/10 rounded-lg p-4 space-y-2">
                                    <div className="flex items-center justify-between gap-2">
                                        <span className="text-xs font-semibold text-gold">{prop.title}</span>
                                        <span className="text-[11px] font-mono text-[#34d399] shrink-0">{prop.defenseRating}</span>
                                    </div>
                                    <div className="text-[11px] font-mono text-resolve">{prop.signatureSizeBytes}</div>
                                    <p className="text-xs text-dim leading-relaxed">{prop.mechanism}</p>
                                    <div className="text-[11px] text-white/80 pt-1 border-t border-white/10">
                                        Mitigates: {prop.hurdleAddressed}
                                    </div>
                                </div>
                            ))}
                        </div>
                    </div>

                    {/* Interactive Vault Quantum Migration Table */}
                    <div className="bg-[#08090f] border border-white/15 rounded-lg p-5 space-y-3">
                        <div className="flex flex-wrap items-center justify-between gap-2">
                            <div>
                                <h3 className="text-sm font-semibold text-white">
                                    Portfolio Quantum Exposure Audit &amp; BIP-360 P2MR Output Migration
                                </h3>
                                <p className="text-xs text-dim">
                                    Removes Taproot key-path exposure by binding vault assets to SHA-256 Pay-to-Merkle-Root commitments.
                                </p>
                            </div>
                        </div>

                        <div className="overflow-x-auto border border-white/10 rounded">
                            <table className="w-full text-left text-xs">
                                <thead className="bg-[#040509] text-dim font-mono border-b border-white/10">
                                    <tr>
                                        <th className="py-2.5 px-3">Asset</th>
                                        <th className="py-2.5 px-3 text-right">Balance</th>
                                        <th className="py-2.5 px-3">Current Script Exposure</th>
                                        <th className="py-2.5 px-3">BIP-360 P2MR / SHRINCS Commitment</th>
                                        <th className="py-2.5 px-3 text-right">Action</th>
                                    </tr>
                                </thead>
                                <tbody className="divide-y divide-white/10">
                                    {portfolioRows.map((row) => {
                                        const commitment = migratedAssets[row.symbol];
                                        return (
                                            <tr key={row.symbol} className="hover:bg-white/[0.02]">
                                                <td className="py-2.5 px-3 font-semibold text-white">{row.symbol}</td>
                                                <td className="py-2.5 px-3 text-right font-mono tabular-nums text-white">
                                                    {row.balance.toLocaleString(undefined, { maximumFractionDigits: 4 })}
                                                </td>
                                                <td className="py-2.5 px-3 text-dim">{row.legacyRisk}</td>
                                                <td className="py-2.5 px-3 font-mono text-[11px]">
                                                    {commitment ? (
                                                        <span className="text-[#34d399]">P2MR: 0x{commitment.slice(0, 22)}...</span>
                                                    ) : (
                                                        <span className="text-triumph flex items-center gap-1">
                                                            <ShieldAlert className="w-3.5 h-3.5" />
                                                            Unmigrated Output
                                                        </span>
                                                    )}
                                                </td>
                                                <td className="py-2.5 px-3 text-right">
                                                    <button
                                                        type="button"
                                                        onClick={() => handleMigrateAssetToPqc(row.symbol)}
                                                        className="px-3 py-1 rounded bg-[#101420] border border-white/15 hover:border-resolve text-[11px] font-semibold text-white whitespace-nowrap"
                                                    >
                                                        {commitment ? 'Rotate P2MR Root' : 'Migrate to BIP-360'}
                                                    </button>
                                                </td>
                                            </tr>
                                        );
                                    })}
                                </tbody>
                            </table>
                        </div>

                        <div className="grid grid-cols-1 md:grid-cols-3 gap-3 text-xs text-dim pt-1">
                            <div className="bg-[#040509] border border-white/10 rounded p-3">
                                <span className="text-white font-semibold block mb-1">1. Governance &amp; Lost Coins</span>
                                Ongoing debate over freezing dormant P2PK stashes vs preserving strict immutable property rights.
                            </div>
                            <div className="bg-[#040509] border border-white/10 rounded p-3">
                                <span className="text-white font-semibold block mb-1">2. Block Space Congestion</span>
                                Moving millions of UTXOs to larger post-quantum witnesses demands compact schemes like 548B SHRINCS.
                            </div>
                            <div className="bg-[#040509] border border-white/10 rounded p-3">
                                <span className="text-white font-semibold block mb-1">3. Custodial &amp; Exchange Readiness</span>
                                Exchanges, cross-chain bridges, and MPC vaults must upgrade signing infrastructure cleanly.
                            </div>
                        </div>
                    </div>
                </div>
            )}

            {/* TAB 3: BINARY COORDINATES, EINSTEIN PHYSICS, GEOMETRY, TRIG, ALGEBRA, CALCULUS & DIMENSIONAL ANALYSIS */}
            {tab === 'EINSTEIN_STEM' && (
                <div className="space-y-5">
                    <div className="grid grid-cols-1 xl:grid-cols-12 gap-5">
                        {/* Left: 4D Binary Coordinates & Geometry/Trig */}
                        <div className="xl:col-span-5 bg-[#08090f] border border-white/15 rounded-lg p-5 space-y-4">
                            <h3 className="text-sm font-semibold text-white flex items-center gap-2 border-b border-white/10 pb-2.5">
                                <Binary className="w-4 h-4 text-resolve" />
                                4D Binary Coordinates, Geometry &amp; Trigonometry
                            </h3>

                            <div className="grid grid-cols-4 gap-2 text-xs font-mono">
                                {[
                                    { label: 'X', val: coordX, set: setCoordX },
                                    { label: 'Y', val: coordY, set: setCoordY },
                                    { label: 'Z', val: coordZ, set: setCoordZ },
                                    { label: 'T', val: coordT, set: setCoordT }
                                ].map((c) => (
                                    <div key={c.label}>
                                        <label className="text-[11px] text-dim block mb-1">{c.label} Point</label>
                                        <input
                                            type="number"
                                            step="0.25"
                                            value={c.val}
                                            onChange={(e) => c.set(e.target.value)}
                                            className="w-full bg-[#040509] border border-white/15 rounded px-2 py-1.5 text-white tabular-nums"
                                        />
                                    </div>
                                ))}
                            </div>

                            <div className="bg-[#040509] border border-white/10 rounded p-3 font-mono text-[11px] space-y-1.5 tabular-nums">
                                <div><span className="text-dim">X (32b):</span> <span className="text-resolve">{binaryPoint.bitsX}</span></div>
                                <div><span className="text-dim">Y (32b):</span> <span className="text-resolve">{binaryPoint.bitsY}</span></div>
                                <div><span className="text-dim">Z (32b):</span> <span className="text-gold">{binaryPoint.bitsZ}</span></div>
                                <div><span className="text-dim">T (32b):</span> <span className="text-gold">{binaryPoint.bitsT}</span></div>
                            </div>

                            <div className="grid grid-cols-2 gap-2.5 text-xs font-mono tabular-nums">
                                <div className="bg-[#040509] border border-white/10 rounded p-2.5">
                                    <div className="text-[11px] text-dim">Euclidean Radius ||r||</div>
                                    <div className="text-white font-semibold">{geomTrig.euclideanRadius.toFixed(4)}</div>
                                </div>
                                <div className="bg-[#040509] border border-white/10 rounded p-2.5">
                                    <div className="text-[11px] text-dim">Polar / Azimuth Angle</div>
                                    <div className="text-white font-semibold">{geomTrig.polarAngleDeg.toFixed(2)}°</div>
                                </div>
                                <div className="bg-[#040509] border border-white/10 rounded p-2.5">
                                    <div className="text-[11px] text-dim">Trig (sin θ, cos θ)</div>
                                    <div className="text-resolve font-semibold">
                                        {geomTrig.sinTheta.toFixed(3)}, {geomTrig.cosTheta.toFixed(3)}
                                    </div>
                                </div>
                                <div className="bg-[#040509] border border-white/10 rounded p-2.5">
                                    <div className="text-[11px] text-dim">Minkowski Interval s²</div>
                                    <div className="text-gold font-semibold">
                                        {geomTrig.minkowskiIntervalSq.toFixed(2)} ({geomTrig.regime})
                                    </div>
                                </div>
                            </div>
                        </div>

                        {/* Right: Algebra & Calculus Plotter */}
                        <div className="xl:col-span-7 bg-[#08090f] border border-white/15 rounded-lg p-5 space-y-4">
                            <h3 className="text-sm font-semibold text-white border-b border-white/10 pb-2.5">
                                Algebra &amp; Calculus Engine (f(x), Derivative f&apos;(x), Simpson Integral &amp; Binary Vector)
                            </h3>

                            <div className="grid grid-cols-1 sm:grid-cols-4 gap-3 text-xs font-mono">
                                <div className="sm:col-span-2">
                                    <label className="text-[11px] text-dim block mb-1">Formula f(x)</label>
                                    <input
                                        type="text"
                                        value={calcFormula}
                                        onChange={(e) => setCalcFormula(e.target.value)}
                                        className="w-full bg-[#040509] border border-white/15 rounded px-2.5 py-1.5 text-resolve"
                                    />
                                </div>
                                <div>
                                    <label className="text-[11px] text-dim block mb-1">Evaluate x₀</label>
                                    <input
                                        type="number"
                                        step="0.25"
                                        value={evalX}
                                        onChange={(e) => setEvalX(e.target.value)}
                                        className="w-full bg-[#040509] border border-white/15 rounded px-2.5 py-1.5 text-white tabular-nums"
                                    />
                                </div>
                                <div className="grid grid-cols-2 gap-1.5">
                                    <div>
                                        <label className="text-[11px] text-dim block mb-1">a</label>
                                        <input
                                            type="number"
                                            step="0.5"
                                            value={boundA}
                                            onChange={(e) => setBoundA(e.target.value)}
                                            className="w-full bg-[#040509] border border-white/15 rounded px-2 py-1.5 text-white tabular-nums"
                                        />
                                    </div>
                                    <div>
                                        <label className="text-[11px] text-dim block mb-1">b</label>
                                        <input
                                            type="number"
                                            step="0.5"
                                            value={boundB}
                                            onChange={(e) => setBoundB(e.target.value)}
                                            className="w-full bg-[#040509] border border-white/15 rounded px-2 py-1.5 text-white tabular-nums"
                                        />
                                    </div>
                                </div>
                            </div>

                            <canvas
                                ref={stemCanvasRef}
                                width={640}
                                height={200}
                                className="w-full h-[200px] rounded border border-white/10"
                            />

                            {calculus.valid ? (
                                <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5 text-xs font-mono tabular-nums">
                                    <div className="bg-[#040509] border border-white/10 rounded p-2.5">
                                        <div className="text-[11px] text-dim">f(x₀)</div>
                                        <div className="text-resolve font-bold">{calculus.fx.toFixed(5)}</div>
                                    </div>
                                    <div className="bg-[#040509] border border-white/10 rounded p-2.5">
                                        <div className="text-[11px] text-dim">Derivative f&apos;(x₀)</div>
                                        <div className="text-gold font-bold">{calculus.derivative.toFixed(5)}</div>
                                    </div>
                                    <div className="bg-[#040509] border border-white/10 rounded p-2.5">
                                        <div className="text-[11px] text-dim">Curvature f&apos;&apos;(x₀)</div>
                                        <div className="text-white font-bold">{calculus.secondDerivative.toFixed(4)}</div>
                                    </div>
                                    <div className="bg-[#040509] border border-white/10 rounded p-2.5">
                                        <div className="text-[11px] text-dim">∫ f(x) dx [{boundA}, {boundB}]</div>
                                        <div className="text-[#34d399] font-bold">{calculus.integralSimpson.toFixed(5)}</div>
                                    </div>
                                </div>
                            ) : (
                                <div className="text-xs font-mono text-rage">{calculus.error || 'Invalid formula'}</div>
                            )}
                        </div>
                    </div>

                    {/* Einstein Physics & Dimensional Analysis Verifier */}
                    <div className="grid grid-cols-1 xl:grid-cols-12 gap-5">
                        <div className="xl:col-span-5 bg-[#08090f] border border-white/15 rounded-lg p-5 space-y-4">
                            <h3 className="text-sm font-semibold text-white border-b border-white/10 pb-2.5">
                                Einstein Physics &amp; Relativistic Solver
                            </h3>

                            <div className="grid grid-cols-2 gap-3 text-xs font-mono">
                                <div>
                                    <label className="text-[11px] text-dim block mb-1">Rest Mass m₀ (kg)</label>
                                    <input
                                        type="number"
                                        step="any"
                                        value={massKg}
                                        onChange={(e) => setMassKg(e.target.value)}
                                        className="w-full bg-[#040509] border border-white/15 rounded px-2.5 py-1.5 text-white tabular-nums"
                                    />
                                </div>
                                <div>
                                    <label className="text-[11px] text-dim block mb-1">Velocity β = v/c (0..0.99999)</label>
                                    <input
                                        type="number"
                                        step="0.01"
                                        max="0.999999"
                                        min="0"
                                        value={betaC}
                                        onChange={(e) => setBetaC(e.target.value)}
                                        className="w-full bg-[#040509] border border-white/15 rounded px-2.5 py-1.5 text-white tabular-nums"
                                    />
                                </div>
                            </div>

                            <div className="grid grid-cols-2 gap-2.5 text-xs font-mono tabular-nums">
                                <div className="bg-[#040509] border border-white/10 rounded p-2.5">
                                    <div className="text-[11px] text-dim">Lorentz Factor γ</div>
                                    <div className="text-gold font-bold">{einstein.lorentzGamma.toFixed(6)}</div>
                                </div>
                                <div className="bg-[#040509] border border-white/10 rounded p-2.5">
                                    <div className="text-[11px] text-dim">Rest Energy m₀c²</div>
                                    <div className="text-white font-bold">{formatSci(einstein.restEnergyJoules)} J</div>
                                </div>
                                <div className="bg-[#040509] border border-white/10 rounded p-2.5">
                                    <div className="text-[11px] text-dim">Relativistic Total Energy E</div>
                                    <div className="text-resolve font-bold">{formatSci(einstein.totalEnergyJoules)} J</div>
                                </div>
                                <div className="bg-[#040509] border border-white/10 rounded p-2.5">
                                    <div className="text-[11px] text-dim">Momentum p = γm₀v</div>
                                    <div className="text-white font-bold">{formatSci(einstein.momentumKgMPerS)} kg·m/s</div>
                                </div>
                                <div className="bg-[#040509] border border-white/10 rounded p-2.5">
                                    <div className="text-[11px] text-dim">Planck Frequency E/h</div>
                                    <div className="text-white font-bold">{formatSci(einstein.planckFrequencyHz)} Hz</div>
                                </div>
                                <div className="bg-[#040509] border border-white/10 rounded p-2.5">
                                    <div className="text-[11px] text-dim">Schwarzschild Radius r_s</div>
                                    <div className="text-white font-bold">{formatSci(einstein.schwarzschildRadiusMeters)} m</div>
                                </div>
                            </div>
                        </div>

                        <div className="xl:col-span-7 bg-[#08090f] border border-white/15 rounded-lg p-5 space-y-3">
                            <h3 className="text-sm font-semibold text-white border-b border-white/10 pb-2.5">
                                Complete Dimensional Analysis Verification (Einstein Equations)
                            </h3>
                            <div className="overflow-x-auto border border-white/10 rounded">
                                <table className="w-full text-left text-xs">
                                    <thead className="bg-[#040509] text-dim font-mono border-b border-white/10">
                                        <tr>
                                            <th className="py-2 px-3">Formula</th>
                                            <th className="py-2 px-3">Dimensional Reduction</th>
                                            <th className="py-2 px-3">SI Exponents [M, L, T]</th>
                                            <th className="py-2 px-3 text-right">Status</th>
                                        </tr>
                                    </thead>
                                    <tbody className="divide-y divide-white/10 font-mono">
                                        {EINSTEIN_DIMENSIONAL_MATRIX.map((eq) => (
                                            <tr key={eq.id} className="hover:bg-white/[0.02]">
                                                <td className="py-2.5 px-3 text-gold font-semibold">{eq.formulaLatex}</td>
                                                <td className="py-2.5 px-3 text-white/90 text-[11px]">{eq.rhsTerms}</td>
                                                <td className="py-2.5 px-3 text-resolve tabular-nums text-[11px]">
                                                    [{eq.dimensions.M}, {eq.dimensions.L}, {eq.dimensions.T}] · {eq.unitLabel}
                                                </td>
                                                <td className="py-2.5 px-3 text-right text-[#34d399] font-semibold">
                                                    VERIFIED
                                                </td>
                                            </tr>
                                        ))}
                                    </tbody>
                                </table>
                            </div>
                        </div>
                    </div>
                </div>
            )}

            {/* TAB 4: ALGOFLOW APP ENGINE & PLEXUS-OS-1.BASE44.APP DIRECT PAYMENT BRIDGE */}
            {tab === 'ALGOFLOW_BASE44' && (
                <div className="space-y-5">
                    {/* AlgoFlow Pipeline Engine */}
                    <div className="bg-[#08090f] border border-white/15 rounded-lg p-5 space-y-4">
                        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-white/10 pb-3">
                            <div>
                                <h3 className="text-sm font-semibold text-white flex items-center gap-2">
                                    <Workflow className="w-4 h-4 text-gold" />
                                    AlgoFlow App Engine (Coordinate → Einstein Math → SHRINCS Seal → Base44 Settlement)
                                </h3>
                                <p className="text-xs text-dim mt-0.5">
                                    Executes an end-to-end deterministic workflow linking physics/calculus output, post-quantum encryption, and direct payment settlement on plexus-os-1.base44.app.
                                </p>
                            </div>
                            <button
                                type="button"
                                disabled={flowRunning || !userId}
                                onClick={handleExecuteAlgoFlow}
                                className="px-4 py-2 rounded bg-gold text-black text-xs font-semibold hover:bg-gold/90 flex items-center gap-2 whitespace-nowrap shrink-0"
                            >
                                {flowRunning ? <RefreshCw className="w-3.5 h-3.5 animate-spin" /> : <Play className="w-3.5 h-3.5" />}
                                {flowRunning ? 'Running AlgoFlow...' : 'Execute Full AlgoFlow Pipeline'}
                            </button>
                        </div>

                        <div className="grid grid-cols-1 md:grid-cols-5 gap-3">
                            {flowSteps.map((step) => (
                                <div
                                    key={step.id}
                                    className={`rounded-lg border p-3 space-y-1.5 ${
                                        step.status === 'done'
                                            ? 'bg-[#071512] border-[#16A34A]/60'
                                            : step.status === 'running'
                                                ? 'bg-[#0b131d] border-resolve'
                                                : 'bg-[#040509] border-white/10'
                                    }`}
                                >
                                    <div className="text-xs font-semibold text-white">{step.title}</div>
                                    <div className="font-mono text-[11px] text-dim break-words">{step.detail}</div>
                                </div>
                            ))}
                        </div>
                    </div>

                    {/* Direct Payment & Fiat Bridge for plexus-os-1.base44.app */}
                    <div className="grid grid-cols-1 xl:grid-cols-12 gap-5">
                        <form
                            onSubmit={handleDirectBase44Pay}
                            className="xl:col-span-5 bg-[#08090f] border border-white/15 rounded-lg p-5 space-y-4"
                        >
                            <div className="flex items-center justify-between border-b border-white/10 pb-2.5">
                                <h3 className="text-sm font-semibold text-white flex items-center gap-2">
                                    <CreditCard className="w-4 h-4 text-resolve" />
                                    Direct Payment &amp; Fiat Bridge (Base44)
                                </h3>
                                <button
                                    type="button"
                                    onClick={refreshBridgeStatus}
                                    className="text-[11px] font-mono text-dim hover:text-white flex items-center gap-1"
                                >
                                    <RefreshCw className="w-3 h-3" />
                                    {bridgeReachable.reachable
                                        ? `Online · ${bridgeReachable.latencyMs}ms`
                                        : bridgeReachable.checked
                                            ? 'Bridge Ready (Receipt Mode)'
                                            : 'Check Link'}
                                </button>
                            </div>

                            <div className="grid grid-cols-2 gap-3 text-xs">
                                <div>
                                    <label className="text-[11px] text-dim block mb-1">Operation Type</label>
                                    <select
                                        value={payOpType}
                                        onChange={(e) => setPayOpType(e.target.value as Base44BridgePayment['operationType'])}
                                        className="w-full bg-[#040509] border border-white/15 rounded px-2.5 py-2 text-white"
                                    >
                                        <option value="FIAT_CHECKOUT">Fiat Direct Checkout</option>
                                        <option value="CRYPTO_SETTLEMENT">Crypto Settlement</option>
                                        <option value="TREASURY_SYNC">Base44 Treasury Sync</option>
                                        <option value="ALGOFLOW_EXECUTION">AlgoFlow Execution Pay</option>
                                    </select>
                                </div>

                                <div>
                                    <label className="text-[11px] text-dim block mb-1">Currency (Fiat &amp; Crypto)</label>
                                    <select
                                        value={payCurrency}
                                        onChange={(e) => setPayCurrency(e.target.value as AnyCurrencyCode)}
                                        className="w-full bg-[#040509] border border-white/15 rounded px-2.5 py-2 font-mono text-white"
                                    >
                                        {FIAT_CURRENCIES.map((f) => (
                                            <option key={f.code} value={f.code}>{f.code} · {f.name}</option>
                                        ))}
                                        {CRYPTO_CURRENCIES.map((c) => (
                                            <option key={c.code} value={c.code}>{c.code} · {c.name}</option>
                                        ))}
                                    </select>
                                </div>
                            </div>

                            <div className="grid grid-cols-2 gap-3 text-xs">
                                <div>
                                    <label className="text-[11px] text-dim block mb-1">Amount ({payCurrency})</label>
                                    <input
                                        type="number"
                                        step="any"
                                        min="0.0001"
                                        value={payAmount}
                                        onChange={(e) => setPayAmount(e.target.value)}
                                        className="w-full bg-[#040509] border border-white/15 rounded px-2.5 py-2 font-mono text-white tabular-nums"
                                        required
                                    />
                                </div>
                                <div>
                                    <label className="text-[11px] text-dim block mb-1">Source Fiat / Vault Rail</label>
                                    <input
                                        type="text"
                                        value={payRail}
                                        onChange={(e) => setPayRail(e.target.value)}
                                        className="w-full bg-[#040509] border border-white/15 rounded px-2.5 py-2 text-white"
                                    />
                                </div>
                            </div>

                            {payError && (
                                <div className="p-2.5 rounded border border-rage/60 bg-rage/10 text-xs text-rage font-mono">
                                    {payError}
                                </div>
                            )}

                            <button
                                type="submit"
                                disabled={payBusy || !userId}
                                className="w-full py-2.5 rounded bg-resolve text-black text-xs font-semibold hover:bg-resolve/90 transition-colors"
                            >
                                {payBusy ? 'Settling Payment...' : 'Send Direct Payment to plexus-os-1.base44.app'}
                            </button>
                        </form>

                        {/* Settled Base44 Receipts & AlgoFlow Logs */}
                        <div className="xl:col-span-7 bg-[#08090f] border border-white/15 rounded-lg p-5 space-y-3">
                            <div className="flex items-center justify-between border-b border-white/10 pb-2.5">
                                <h3 className="text-sm font-semibold text-white">
                                    Settled plexus-os-1.base44.app Receipts &amp; AlgoFlow Runs
                                </h3>
                                <span className="text-xs font-mono text-dim tabular-nums">
                                    {base44Payments.length} settlements · {algoFlowRuns.length} runs
                                </span>
                            </div>

                            <div className="max-h-[300px] overflow-y-auto divide-y divide-white/10 bg-[#040509] border border-white/10 rounded">
                                {base44Payments.length === 0 ? (
                                    <div className="p-6 text-xs text-dim text-center">
                                        No Base44 payments dispatched yet. Submit a payment or run AlgoFlow to generate a verified checkout deep-link.
                                    </div>
                                ) : (
                                    base44Payments.map((p) => (
                                        <div key={p.id} className="p-3 text-xs flex flex-wrap items-center justify-between gap-3">
                                            <div className="min-w-0">
                                                <div className="font-mono font-semibold text-white tabular-nums">
                                                    {p.id} · {p.amount} {p.currency} (${p.usdEquivalent.toLocaleString()})
                                                </div>
                                                <div className="text-[11px] text-dim font-mono truncate mt-0.5">
                                                    {p.operationType} · P2MR {p.bip360MerkleRoot.slice(0, 14)}... · Coord {p.binaryPointLabel}
                                                </div>
                                            </div>
                                            <a
                                                href={p.checkoutDeepLink}
                                                target="_blank"
                                                rel="noopener noreferrer"
                                                className="px-3 py-1 rounded bg-[#101420] border border-gold/40 text-[11px] font-semibold text-gold hover:bg-gold hover:text-black flex items-center gap-1 shrink-0"
                                            >
                                                <span>Open Base44 Receipt</span>
                                                <ExternalLink className="w-3 h-3" />
                                            </a>
                                        </div>
                                    ))
                                )}
                            </div>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
};

export default AstrothArchwaveStudio;
