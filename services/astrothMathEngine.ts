import { BinaryCoordinatePoint } from '../types';

export const SPEED_OF_LIGHT = 299792458; // m/s
export const PLANCK_CONSTANT = 6.62607015e-34; // J·s
export const GRAVITATIONAL_CONSTANT = 6.67430e-11; // m^3 kg^-1 s^-2

export interface EinsteinCalculationResult {
    massKg: number;
    velocityFractionC: number;
    velocityMetersPerSec: number;
    lorentzGamma: number;
    restEnergyJoules: number;
    totalEnergyJoules: number;
    kineticEnergyJoules: number;
    momentumKgMPerS: number;
    planckFrequencyHz: number;
    timeDilationFactor: number;
    lengthContractionFactor: number;
    schwarzschildRadiusMeters: number;
}

export function computeEinsteinRelativity(
    massKg: number,
    velocityFractionC: number
): EinsteinCalculationResult {
    const safeMass = Math.max(1e-30, Math.min(1e45, Number(massKg) || 1));
    const beta = Math.max(0, Math.min(0.999999999, Math.abs(Number(velocityFractionC) || 0)));
    const velocityMetersPerSec = beta * SPEED_OF_LIGHT;
    const lorentzGamma = 1 / Math.sqrt(1 - beta * beta);
    const c2 = SPEED_OF_LIGHT * SPEED_OF_LIGHT;

    const restEnergyJoules = safeMass * c2;
    const totalEnergyJoules = lorentzGamma * restEnergyJoules;
    const kineticEnergyJoules = totalEnergyJoules - restEnergyJoules;
    const momentumKgMPerS = lorentzGamma * safeMass * velocityMetersPerSec;
    const planckFrequencyHz = totalEnergyJoules / PLANCK_CONSTANT;
    const schwarzschildRadiusMeters = (2 * GRAVITATIONAL_CONSTANT * safeMass) / c2;

    return {
        massKg: safeMass,
        velocityFractionC: beta,
        velocityMetersPerSec,
        lorentzGamma,
        restEnergyJoules,
        totalEnergyJoules,
        kineticEnergyJoules,
        momentumKgMPerS,
        planckFrequencyHz,
        timeDilationFactor: lorentzGamma,
        lengthContractionFactor: 1 / lorentzGamma,
        schwarzschildRadiusMeters
    };
}

export interface DimensionalEquationSpec {
    id: string;
    name: string;
    formulaLatex: string;
    lhsSymbol: string;
    rhsTerms: string;
    dimensions: { M: number; L: number; T: number; Q: number };
    unitLabel: string;
    consistent: boolean;
    proofNote: string;
}

export const EINSTEIN_DIMENSIONAL_MATRIX: DimensionalEquationSpec[] = [
    {
        id: 'rest-energy',
        name: 'Einstein Mass-Energy Equivalence',
        formulaLatex: 'E = m · c²',
        lhsSymbol: '[E]',
        rhsTerms: '[M¹] · [L¹ T⁻¹]² = [M¹ L² T⁻²]',
        dimensions: { M: 1, L: 2, T: -2, Q: 0 },
        unitLabel: 'Joule (kg·m²/s²)',
        consistent: true,
        proofNote: 'Mass [M] multiplied by velocity squared [L² T⁻²] yields exact Energy [M¹ L² T⁻²].'
    },
    {
        id: 'energy-momentum',
        name: 'Relativistic Energy-Momentum Relation',
        formulaLatex: 'E² = (p·c)² + (m₀·c²)²',
        lhsSymbol: '[E²]',
        rhsTerms: '([M¹ L¹ T⁻¹]·[L¹ T⁻¹])² + ([M¹]·[L² T⁻²])²',
        dimensions: { M: 2, L: 4, T: -4, Q: 0 },
        unitLabel: 'J² (kg²·m⁴/s⁴)',
        consistent: true,
        proofNote: 'Both additive RHS terms resolve independently to [M² L⁴ T⁻⁴], matching E².'
    },
    {
        id: 'schwarzschild',
        name: 'Schwarzschild Event Horizon Radius',
        formulaLatex: 'r_s = 2·G·M / c²',
        lhsSymbol: '[r_s]',
        rhsTerms: '[M⁻¹ L³ T⁻²] · [M¹] / [L² T⁻²] = [L¹]',
        dimensions: { M: 0, L: 1, T: 0, Q: 0 },
        unitLabel: 'Meter (m)',
        consistent: true,
        proofNote: 'Mass [M] and time [T⁻²] cancel cleanly, leaving pure spatial length [L¹].'
    },
    {
        id: 'planck-einstein',
        name: 'Planck-Einstein Photon Energy',
        formulaLatex: 'E = h · f',
        lhsSymbol: '[E]',
        rhsTerms: '[M¹ L² T⁻¹] · [T⁻¹] = [M¹ L² T⁻²]',
        dimensions: { M: 1, L: 2, T: -2, Q: 0 },
        unitLabel: 'Joule (kg·m²/s²)',
        consistent: true,
        proofNote: 'Action [M¹ L² T⁻¹] times frequency [T⁻¹] yields Energy [M¹ L² T⁻²].'
    },
    {
        id: 'minkowski-interval',
        name: 'Minkowski Spacetime Metric Interval',
        formulaLatex: 's² = (c·Δt)² - (Δx² + Δy² + Δz²)',
        lhsSymbol: '[s²]',
        rhsTerms: '([L¹ T⁻¹]·[T¹])² - [L²] = [L²]',
        dimensions: { M: 0, L: 2, T: 0, Q: 0 },
        unitLabel: 'Squared Length (m²)',
        consistent: true,
        proofNote: 'Converting time coordinate via c·Δt unifies all 4 binary coordinates into [L²].'
    }
];

export function buildBinaryCoordinatePoint(x: number, y: number, z: number, t: number): BinaryCoordinatePoint {
    const toBin32 = (val: number) => {
        const scaled = Math.trunc(Math.max(-2147483647, Math.min(2147483647, val * 1000)));
        return (scaled >>> 0).toString(2).padStart(32, '0');
    };
    return {
        x,
        y,
        z,
        t,
        bitsX: toBin32(x),
        bitsY: toBin32(y),
        bitsZ: toBin32(z),
        bitsT: toBin32(t)
    };
}

export interface GeometryTrigMetrics {
    euclideanRadius: number;
    polarAngleDeg: number;
    azimuthPhiDeg: number;
    inclinationThetaDeg: number;
    sinTheta: number;
    cosTheta: number;
    pythagoreanCheck: number;
    minkowskiIntervalSq: number;
    regime: 'TIMELIKE' | 'LIGHTLIKE' | 'SPACELIKE';
}

export function computeGeometryAndTrig(x: number, y: number, z: number, t: number): GeometryTrigMetrics {
    const r3d = Math.hypot(x, y, z);
    const polarRad = Math.atan2(y, x);
    const thetaRad = r3d > 0 ? Math.acos(Math.max(-1, Math.min(1, z / r3d))) : 0;

    const sinTheta = Math.sin(polarRad);
    const cosTheta = Math.cos(polarRad);
    const pythagoreanCheck = sinTheta * sinTheta + cosTheta * cosTheta;

    // Using scaled unit c_norm = 10 spatial units per time unit for visual spacetime regime
    const ct = 10 * t;
    const minkowskiIntervalSq = ct * ct - (x * x + y * y + z * z);
    const regime: GeometryTrigMetrics['regime'] =
        Math.abs(minkowskiIntervalSq) < 1e-6
            ? 'LIGHTLIKE'
            : minkowskiIntervalSq > 0
                ? 'TIMELIKE'
                : 'SPACELIKE';

    return {
        euclideanRadius: r3d,
        polarAngleDeg: (polarRad * 180) / Math.PI,
        azimuthPhiDeg: (polarRad * 180) / Math.PI,
        inclinationThetaDeg: (thetaRad * 180) / Math.PI,
        sinTheta,
        cosTheta,
        pythagoreanCheck,
        minkowskiIntervalSq,
        regime
    };
}

// Safe Recursive-Descent Math Parser (no eval / no Function)
type Token =
    | { type: 'num'; value: number }
    | { type: 'ident'; value: string }
    | { type: 'op'; value: string }
    | { type: 'paren'; value: '(' | ')' };

function tokenizeFormula(expr: string): Token[] {
    const tokens: Token[] = [];
    let i = 0;
    const s = expr.trim();
    while (i < s.length) {
        const ch = s[i];
        if (/\s/.test(ch)) {
            i++;
            continue;
        }
        if (/[0-9.]/.test(ch)) {
            let numStr = '';
            while (i < s.length && /[0-9.]/.test(s[i])) {
                numStr += s[i++];
            }
            const parsed = Number(numStr);
            if (!Number.isFinite(parsed)) throw new Error(`Invalid number: ${numStr}`);
            tokens.push({ type: 'num', value: parsed });
            continue;
        }
        if (/[a-zA-Z_]/.test(ch)) {
            let ident = '';
            while (i < s.length && /[a-zA-Z0-9_]/.test(s[i])) {
                ident += s[i++];
            }
            tokens.push({ type: 'ident', value: ident.toLowerCase() });
            continue;
        }
        if (ch === '(' || ch === ')') {
            tokens.push({ type: 'paren', value: ch });
            i++;
            continue;
        }
        if ('+-*/^'.includes(ch)) {
            tokens.push({ type: 'op', value: ch });
            i++;
            continue;
        }
        throw new Error(`Unsupported character in expression: ${ch}`);
    }
    return tokens;
}

export function evaluateMathExpression(expr: string, xValue: number): number {
    const tokens = tokenizeFormula(expr);
    let pos = 0;

    const peek = () => tokens[pos];
    const consume = () => tokens[pos++];

    function parseExpression(): number {
        let left = parseTerm();
        while (peek()?.type === 'op' && (peek()?.value === '+' || peek()?.value === '-')) {
            const op = consume() as { type: 'op'; value: string };
            const right = parseTerm();
            left = op.value === '+' ? left + right : left - right;
        }
        return left;
    }

    function parseTerm(): number {
        let left = parsePower();
        while (peek()?.type === 'op' && (peek()?.value === '*' || peek()?.value === '/')) {
            const op = consume() as { type: 'op'; value: string };
            const right = parsePower();
            if (op.value === '/') {
                if (Math.abs(right) < 1e-12) return NaN;
                left = left / right;
            } else {
                left = left * right;
            }
        }
        return left;
    }

    function parsePower(): number {
        const base = parseUnary();
        if (peek()?.type === 'op' && peek()?.value === '^') {
            consume();
            const exp = parsePower();
            return Math.pow(base, exp);
        }
        return base;
    }

    function parseUnary(): number {
        if (peek()?.type === 'op' && (peek()?.value === '-' || peek()?.value === '+')) {
            const op = consume() as { type: 'op'; value: string };
            const val = parseUnary();
            return op.value === '-' ? -val : val;
        }
        return parsePrimary();
    }

    function parsePrimary(): number {
        const tok = peek();
        if (!tok) throw new Error('Unexpected end of formula');

        if (tok.type === 'num') {
            consume();
            return tok.value;
        }

        if (tok.type === 'paren' && tok.value === '(') {
            consume();
            const inner = parseExpression();
            const close = consume();
            if (!close || close.type !== 'paren' || close.value !== ')') {
                throw new Error('Mismatched parentheses');
            }
            return inner;
        }

        if (tok.type === 'ident') {
            consume();
            if (tok.value === 'x') return xValue;
            if (tok.value === 'pi') return Math.PI;
            if (tok.value === 'e') return Math.E;
            if (tok.value === 'c') return SPEED_OF_LIGHT;

            // Function call
            const next = peek();
            if (!next || next.type !== 'paren' || next.value !== '(') {
                throw new Error(`Unknown identifier: ${tok.value}`);
            }
            consume();
            const arg = parseExpression();
            const close = consume();
            if (!close || close.type !== 'paren' || close.value !== ')') {
                throw new Error(`Expected ')' after ${tok.value}(...)`);
            }

            switch (tok.value) {
                case 'sin':
                    return Math.sin(arg);
                case 'cos':
                    return Math.cos(arg);
                case 'tan':
                    return Math.tan(arg);
                case 'sqrt':
                    return Math.sqrt(Math.max(0, arg));
                case 'abs':
                    return Math.abs(arg);
                case 'ln':
                    return Math.log(Math.max(1e-12, arg));
                case 'exp':
                    return Math.exp(Math.min(50, arg));
                default:
                    throw new Error(`Unsupported function: ${tok.value}`);
            }
        }

        throw new Error('Invalid formula syntax');
    }

    const result = parseExpression();
    if (pos < tokens.length) {
        throw new Error('Trailing tokens in expression');
    }
    return result;
}

export interface CalculusSummary {
    fx: number;
    derivative: number;
    secondDerivative: number;
    integralSimpson: number;
    valid: boolean;
    error?: string;
}

export function evaluateCalculusSuite(
    formula: string,
    xPoint: number,
    lowerBound: number,
    upperBound: number
): CalculusSummary {
    try {
        const fx = evaluateMathExpression(formula, xPoint);
        const h = 1e-4;
        const fPlus = evaluateMathExpression(formula, xPoint + h);
        const fMinus = evaluateMathExpression(formula, xPoint - h);
        const fPlus2 = evaluateMathExpression(formula, xPoint + 2 * h);
        const fMinus2 = evaluateMathExpression(formula, xPoint - 2 * h);

        // 5-point stencil derivative
        const derivative = (-fPlus2 + 8 * fPlus - 8 * fMinus + fMinus2) / (12 * h);
        const secondDerivative = (fPlus - 2 * fx + fMinus) / (h * h);

        // Composite Simpson's rule (100 intervals)
        const a = Math.min(lowerBound, upperBound);
        const b = Math.max(lowerBound, upperBound);
        const n = 100;
        const step = (b - a) / n;
        let sum = evaluateMathExpression(formula, a) + evaluateMathExpression(formula, b);
        for (let i = 1; i < n; i++) {
            const xi = a + i * step;
            const yi = evaluateMathExpression(formula, xi);
            sum += (i % 2 === 0 ? 2 : 4) * (Number.isFinite(yi) ? yi : 0);
        }
        const integralSimpson = (step / 3) * sum;

        return {
            fx,
            derivative,
            secondDerivative,
            integralSimpson,
            valid: Number.isFinite(fx)
        };
    } catch (err) {
        return {
            fx: 0,
            derivative: 0,
            secondDerivative: 0,
            integralSimpson: 0,
            valid: false,
            error: err instanceof Error ? err.message : 'Evaluation error'
        };
    }
}

export interface PqcProposalSpec {
    code: 'SHRINCS' | 'BIP-360' | 'BIP-361' | 'STARK-PQ';
    title: string;
    signatureSizeBytes: string;
    keyPathExposed: boolean;
    mechanism: string;
    hurdleAddressed: string;
    defenseRating: string;
}

export const BITCOIN_PQC_PROPOSALS: PqcProposalSpec[] = [
    {
        code: 'SHRINCS',
        title: 'SHRINCS Hybrid Hash-Based Signature Scheme',
        signatureSizeBytes: '548 B stateful (+ stateless fallback) vs 64 B Schnorr',
        keyPathExposed: false,
        mechanism:
            'Built strictly on SHA-256 hash trees (WOTS/XMSS + stateless SPHINCS+ fallback) avoiding any new elliptic-curve or lattice trust assumptions.',
        hurdleAddressed:
            'Mitigates Shor’s algorithm private-key extraction while controlling block-space bloat relative to kilobyte stateless PQ signatures.',
        defenseRating: '99.8% Quantum Safe'
    },
    {
        code: 'BIP-360',
        title: 'BIP-360 Pay-to-Merkle-Root (P2MR)',
        signatureSizeBytes: 'Merkle commitment output (no key-path spend)',
        keyPathExposed: false,
        mechanism:
            'Eliminates Taproot’s vulnerable bare public-key spending path, forcing script-tree commitment until spend and preparing soft-fork PQ opcodes.',
        hurdleAddressed:
            'Protects outputs from long-exposure attacks against ~6–7M BTC in legacy P2PK/reused keys and Taproot key paths.',
        defenseRating: '98.5% Anti-Exposure'
    },
    {
        code: 'BIP-361',
        title: 'BIP-361 Phased Quantum Migration & Legacy Sunsets',
        signatureSizeBytes: 'Multi-year consensus transition schedule',
        keyPathExposed: false,
        mechanism:
            'Phase 1 blocks new transfers to quantum-vulnerable scripts; Phase 2 restricts unmigrated legacy spends to deter quantum theft shock.',
        hurdleAddressed:
            'Addresses exchange/custodian readiness, mempool on-spend hijacking windows, and dormant coin governance policy.',
        defenseRating: '97.0% Systemic Migration'
    },
    {
        code: 'STARK-PQ',
        title: 'STARK Proofs & Post-Quantum Custodian MPC',
        signatureSizeBytes: 'Hash-based zk-STARK batches (L2 & BitGo MPC)',
        keyPathExposed: false,
        mechanism:
            'Layer-2 STARK validity proofs rely purely on collision-resistant hashing (immune to Shor, modest Grover cost) alongside PQ MPC key shares.',
        hurdleAddressed:
            'Offloads congested L1 migration verification while keeping institutional bridges & withdrawals live.',
        defenseRating: '99.4% L2 / Custody Safe'
    }
];
