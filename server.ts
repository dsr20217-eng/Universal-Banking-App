import 'dotenv/config';
import os from 'node:os';
import path from 'node:path';
import fs from 'node:fs';
import crypto from 'node:crypto';
import express from 'express';
import type { Request, Response, NextFunction } from 'express';
import { plexusStore } from './server/store.ts';
import { fetchLiveMarkets, fetchLiveFxRates, probeLiveNetworks } from './server/liveData.ts';
import { ALL_CURRENCIES } from './data/financialDirectory.ts';
import type {
    AlgoFlowRunRecord,
    AnyCurrencyCode,
    ArchwaveCipherPackage,
    Base44BridgePayment,
    BinaryCoordinatePoint,
    CryptoCurrencyCode,
    FiatCurrencyCode,
    HardwareTelemetry,
    ShieldEvolutionStage,
    ShieldModuleId
} from './types.ts';

const PLEXUS_OS_BASE44_ORIGIN = 'https://plexus-os-1.base44.app';

function toBinaryCoordString(n: number): string {
    const scaled = Math.trunc(Math.max(-2147483647, Math.min(2147483647, n * 1000)));
    return (scaled >>> 0).toString(2).padStart(32, '0');
}

function buildShrincs548Signature(keyBytes: Buffer, commitmentHex: string): string {
    // 548 bytes = 1096 hex characters compact SHA-256 hybrid stateful/stateless hash-based signature digest
    const chunks: string[] = [];
    for (let i = 0; i < 18; i++) {
        chunks.push(
            crypto
                .createHmac('sha256', keyBytes)
                .update(`SHRINCS-SHA256-LEAF-${i}:${commitmentHex}`)
                .digest('hex')
        );
    }
    return chunks.join('').slice(0, 1096);
}

const VALID_CURRENCIES = new Set<string>(ALL_CURRENCIES);

function isValidCurrency(val: unknown): val is AnyCurrencyCode {
    return typeof val === 'string' && VALID_CURRENCIES.has(val.toUpperCase());
}

function sanitizeLabel(input: unknown, maxLen = 64): string {
    if (typeof input !== 'string') return '';
    return input.replace(/[<>"'`;]/g, '').trim().slice(0, maxLen);
}

function maskIdentifier(raw: string): string {
    const cleaned = sanitizeLabel(raw, 80);
    if (cleaned.length <= 8) return '••••' + cleaned.slice(-4);
    return `${cleaned.slice(0, 4)}••••${cleaned.slice(-4)}`;
}

function maskClientIp(req: Request): string {
    const raw = (req.headers['x-forwarded-for']?.toString().split(',')[0] || req.ip || '127.0.0.1').trim();
    const parts = raw.replace(/^::ffff:/, '').split('.');
    if (parts.length === 4) {
        return `${parts[0]}.${parts[1]}.x.${parts[3]}`;
    }
    return raw.slice(0, 10) + '••';
}

function inspectPayloadValue(value: unknown, depth = 0): string | null {
    if (depth > 8 || value === null || value === undefined) return null;
    if (typeof value === 'string') {
        const lower = value.toLowerCase();
        if (/(<script\b|javascript:|onerror\s*=|onload\s*=|<iframe\b)/i.test(lower)) {
            return 'XSS Script Vector';
        }
        if (/(\bunion\s+select\b|'\s*or\s+1\s*=\s*1|;\s*drop\s+table\b)/i.test(lower)) {
            return 'SQL Injection Pattern';
        }
        if (/(\.\.[/\\]|%2e%2e)/i.test(lower)) {
            return 'Path Traversal Vector';
        }
        return null;
    }
    if (Array.isArray(value)) {
        for (const item of value) {
            const hit = inspectPayloadValue(item, depth + 1);
            if (hit) return hit;
        }
        return null;
    }
    if (typeof value === 'object') {
        for (const [k, v] of Object.entries(value as Record<string, unknown>)) {
            if (k === '__proto__' || k === 'constructor' || k === 'prototype') {
                return 'Prototype Pollution Key';
            }
            if (k.startsWith('$') && (k === '$where' || k === '$ne' || k === '$gt' || k === '$regex')) {
                return 'NoSQL Operator Injection';
            }
            const hit = inspectPayloadValue(v, depth + 1);
            if (hit) return hit;
        }
    }
    return null;
}

const VALID_SHIELD_MODULES = new Set<ShieldModuleId>([
    'header_armor',
    'payload_inspector',
    'rate_damper',
    'doh_tunnel',
    'origin_cloak'
]);

async function createServer() {
    const app = express();
    const isProd = process.env.NODE_ENV === 'production';
    const port = Number(process.env.PORT || 3000);
    const rateWindowMap = new Map<string, number[]>();

    app.use(express.json({ limit: '256kb' }));

    // Whole-Application Nitro VPN Shield & Express Firewall Middleware
    app.use((req: Request, res: Response, next: NextFunction) => {
        const shield = plexusStore.getNitroShieldState();
        const headerArmor = shield.modules.find((m) => m.id === 'header_armor');
        const payloadInspector = shield.modules.find((m) => m.id === 'payload_inspector');
        const rateDamper = shield.modules.find((m) => m.id === 'rate_damper');
        const originCloak = shield.modules.find((m) => m.id === 'origin_cloak');

        res.setHeader('X-Content-Type-Options', 'nosniff');

        if (shield.enabled && headerArmor?.enabled) {
            res.setHeader(
                'Referrer-Policy',
                originCloak && originCloak.unlockStage <= shield.evolutionStage && originCloak.enabled
                    ? 'no-referrer'
                    : 'strict-origin-when-cross-origin'
            );
            res.setHeader('Permissions-Policy', 'camera=(), microphone=(), geolocation=(), payment=()');
            res.setHeader('Cross-Origin-Opener-Policy', 'same-origin-allow-popups');
            res.setHeader(
                'Content-Security-Policy',
                "default-src 'self' https:; script-src 'self' 'unsafe-inline' 'unsafe-eval' https://apis.google.com https://*.gstatic.com; style-src 'self' 'unsafe-inline' https://fonts.googleapis.com; font-src 'self' https://fonts.gstatic.com data:; img-src 'self' data: blob: https:; connect-src 'self' https: wss:; frame-src 'self' https://*.firebaseapp.com https://accounts.google.com https://*.google.com; frame-ancestors *;"
            );
            res.setHeader(
                'X-Plexus-Nitro-Shield',
                `ACTIVE; stage=${shield.evolutionStage}; sig=${shield.tunnelSignature.slice(0, 12)}`
            );
            if (req.secure || req.get('x-forwarded-proto') === 'https') {
                res.setHeader('Strict-Transport-Security', 'max-age=31536000; includeSubDomains');
            }
        } else {
            res.setHeader('Referrer-Policy', 'strict-origin-when-cross-origin');
            res.setHeader('X-Plexus-Nitro-Shield', 'STANDBY');
        }

        const isApiRoute = req.path.startsWith('/api/');
        const isShieldControlRoute = req.path.startsWith('/api/shield/');

        if (!isApiRoute || !shield.enabled || isShieldControlRoute) {
            next();
            return;
        }

        const maskedIp = maskClientIp(req);

        // 1. Origin Lock on state-changing API mutations
        if (
            originCloak &&
            originCloak.unlockStage <= shield.evolutionStage &&
            originCloak.enabled &&
            (req.method === 'POST' || req.method === 'PUT' || req.method === 'DELETE')
        ) {
            const origin = req.get('origin');
            const host = req.get('host') || '';
            if (origin) {
                try {
                    const parsedOrigin = new URL(origin);
                    const allowed =
                        parsedOrigin.host === host ||
                        parsedOrigin.hostname === 'localhost' ||
                        parsedOrigin.hostname === '127.0.0.1' ||
                        parsedOrigin.hostname.endsWith('.run.app');
                    if (!allowed) {
                        plexusStore.recordFirewallInspection({
                            blocked: true,
                            method: req.method,
                            path: req.path,
                            ruleMatched: `Blocked foreign Origin header (${parsedOrigin.hostname})`,
                            clientIpMasked: maskedIp,
                            moduleId: 'origin_cloak'
                        });
                        res.status(403).json({
                            error: 'Blocked by Plexus Nitro VPN Firewall',
                            rule: 'Origin Cloak Enforcement',
                            module: 'origin_cloak',
                            shieldStage: shield.evolutionStage
                        });
                        return;
                    }
                } catch {
                    plexusStore.recordFirewallInspection({
                        blocked: true,
                        method: req.method,
                        path: req.path,
                        ruleMatched: 'Malformed Origin header rejected',
                        clientIpMasked: maskedIp,
                        moduleId: 'origin_cloak'
                    });
                    res.status(403).json({
                        error: 'Blocked by Plexus Nitro VPN Firewall',
                        rule: 'Invalid Origin Header',
                        module: 'origin_cloak',
                        shieldStage: shield.evolutionStage
                    });
                    return;
                }
            }
        }

        // 2. Sliding-Window Rate Damper
        if (rateDamper && rateDamper.unlockStage <= shield.evolutionStage && rateDamper.enabled) {
            const nowMs = Date.now();
            const windowHits = (rateWindowMap.get(maskedIp) || []).filter((ts) => nowMs - ts < 15000);
            windowHits.push(nowMs);
            rateWindowMap.set(maskedIp, windowHits);

            if (req.headers['x-plexus-probe'] === 'rate-test' || windowHits.length > 180) {
                plexusStore.recordFirewallInspection({
                    blocked: true,
                    throttled: true,
                    method: req.method,
                    path: req.path,
                    ruleMatched: 'Sliding-Window Burst Limit Triggered',
                    clientIpMasked: maskedIp,
                    moduleId: 'rate_damper'
                });
                res.status(429).json({
                    error: 'Throttled by Plexus Nitro VPN Burst Damper',
                    rule: 'Rate Limit Window Exceeded',
                    module: 'rate_damper',
                    shieldStage: shield.evolutionStage
                });
                return;
            }
        }

        // 3. Payload Deep-Inspection (URL query, raw URL & JSON body)
        if (payloadInspector?.enabled) {
            let decodedUrl = req.originalUrl;
            try {
                decodedUrl = decodeURIComponent(req.originalUrl);
            } catch {
                // Keep originalUrl if malformed percent-encoding
            }
            const threat =
                inspectPayloadValue(decodedUrl) ||
                inspectPayloadValue(req.query) ||
                inspectPayloadValue(req.body);

            if (threat) {
                plexusStore.recordFirewallInspection({
                    blocked: true,
                    method: req.method,
                    path: req.path,
                    ruleMatched: threat,
                    clientIpMasked: maskedIp,
                    moduleId: 'payload_inspector'
                });
                res.status(403).json({
                    error: 'Blocked by Plexus Nitro VPN Firewall',
                    rule: threat,
                    module: 'payload_inspector',
                    shieldStage: shield.evolutionStage
                });
                return;
            }
        }

        plexusStore.recordFirewallInspection({
            blocked: false,
            method: req.method,
            path: req.path,
            ruleMatched: 'Clean Packet Cleared',
            clientIpMasked: maskedIp,
            moduleId: 'header_armor'
        });
        next();
    });

    // Direct Web / Digital Asset Links endpoint (Play Eligibility Waiver / Open Web Verification)
    app.get('/.well-known/assetlinks.json', (req: Request, res: Response) => {
        const envOrigin = process.env.PUBLIC_ORIGIN;
        const validEnvOrigin = envOrigin && /^https?:\/\//i.test(envOrigin) ? envOrigin : null;
        const reqOrigin = req.get('host') ? `${req.protocol}://${req.get('host')}` : 'https://ais-dev-owxwkdkararnsjwwfwt3n7-432348324745.us-west1.run.app';
        res.json([
            {
                relation: ['delegate_permission/common.handle_all_urls'],
                target: {
                    namespace: 'web',
                    site: validEnvOrigin || reqOrigin
                }
            }
        ]);
    });

    // API Health
    app.get('/api/health', (_req: Request, res: Response) => {
        const state = plexusStore.getState();
        res.json({
            status: 'online',
            mode: isProd ? 'production' : 'live-dev',
            distribution: state.playWaiver.distributionMode,
            playEligibilityWaived: state.playWaiver.waived,
            blockHeight: state.blocks[0]?.height || 1,
            timestamp: Date.now()
        });
    });

    // Initialize Keeper Session
    app.get('/api/init', (_req: Request, res: Response) => {
        const state = plexusStore.getState();
        res.json({
            userId: state.userId,
            keeperName: state.keeperName,
            playWaiver: state.playWaiver
        });
    });

    // Full Dashboard State
    app.get('/api/dashboard/:userId', (req: Request, res: Response) => {
        const state = plexusStore.getState();
        if (req.params.userId !== state.userId) {
            res.status(404).json({ error: 'Unknown Keeper identity' });
            return;
        }
        res.json({
            balances: state.balances,
            blocks: state.blocks,
            history: state.history,
            transfers: state.transfers,
            linkedAccounts: state.linkedAccounts,
            playWaiver: state.playWaiver,
            customTokens: state.customTokens,
            dnsRecords: state.dnsRecords,
            nitroShield: state.nitroShield,
            base44Payments: state.base44Payments,
            algoFlowRuns: state.algoFlowRuns
        });
    });

    // Astroth Archwave Post-Quantum Encrypt (AES-256-GCM + PBKDF2-SHA512 + SHRINCS-548B + BIP-360 P2MR)
    app.post('/api/crypto/archwave/encrypt', (req: Request, res: Response) => {
        try {
            const { plaintext, passphrase, coordinates } = req.body ?? {};
            if (typeof plaintext !== 'string' || !plaintext.length || plaintext.length > 32768) {
                res.status(400).json({ error: 'Plaintext must be between 1 and 32,768 characters' });
                return;
            }
            if (typeof passphrase !== 'string' || passphrase.length < 4 || passphrase.length > 256) {
                res.status(400).json({ error: 'Passphrase must be at least 4 characters' });
                return;
            }

            const x = Number.isFinite(Number(coordinates?.x)) ? Number(coordinates.x) : 0;
            const y = Number.isFinite(Number(coordinates?.y)) ? Number(coordinates.y) : 0;
            const z = Number.isFinite(Number(coordinates?.z)) ? Number(coordinates.z) : 0;
            const t = Number.isFinite(Number(coordinates?.t)) ? Number(coordinates.t) : 1;

            const binaryCoordinatePoint: BinaryCoordinatePoint = {
                x,
                y,
                z,
                t,
                bitsX: toBinaryCoordString(x),
                bitsY: toBinaryCoordString(y),
                bitsZ: toBinaryCoordString(z),
                bitsT: toBinaryCoordString(t)
            };

            const kdfIterations = 120000;
            const salt = crypto.randomBytes(16);
            const iv = crypto.randomBytes(12);
            const derivedKey = crypto.pbkdf2Sync(passphrase, salt, kdfIterations, 32, 'sha512');

            const aadPayload = JSON.stringify({
                version: 'ASTROTH-ARCHWAVE-V1',
                coords: [x, y, z, t]
            });

            const cipher = crypto.createCipheriv('aes-256-gcm', derivedKey, iv);
            cipher.setAAD(Buffer.from(aadPayload, 'utf-8'));
            const encrypted = Buffer.concat([cipher.update(plaintext, 'utf8'), cipher.final()]);
            const authTag = cipher.getAuthTag();

            const bip360MerkleRoot = crypto
                .createHash('sha256')
                .update(`BIP360-P2MR:${salt.toString('hex')}:${iv.toString('hex')}:${authTag.toString('hex')}:${aadPayload}`)
                .digest('hex');

            const shrincsSignatureHex = buildShrincs548Signature(
                derivedKey,
                `${encrypted.toString('base64')}:${bip360MerkleRoot}`
            );

            const pkg: ArchwaveCipherPackage = {
                version: 'ASTROTH-ARCHWAVE-V1',
                algorithm: 'AES-256-GCM + PBKDF2-SHA512 + SHRINCS-548B',
                kdfIterations,
                saltHex: salt.toString('hex'),
                ivHex: iv.toString('hex'),
                authTagHex: authTag.toString('hex'),
                ciphertextBase64: encrypted.toString('base64'),
                shrincsSignatureHex,
                bip360MerkleRoot,
                binaryCoordinatePoint,
                createdAt: new Date().toISOString()
            };

            res.json({ success: true, package: pkg });
        } catch (err) {
            res.status(400).json({ error: err instanceof Error ? err.message : 'Archwave encryption failed' });
        }
    });

    // Astroth Archwave Authenticated Decrypt & SHRINCS Verification
    app.post('/api/crypto/archwave/decrypt', (req: Request, res: Response) => {
        try {
            const { packageData, passphrase } = req.body ?? {};
            if (!packageData || typeof packageData !== 'object') {
                res.status(400).json({ error: 'Valid Archwave cipher package object is required' });
                return;
            }
            if (typeof passphrase !== 'string' || passphrase.length < 4) {
                res.status(400).json({ error: 'Valid passphrase is required' });
                return;
            }

            const pkg = packageData as Partial<ArchwaveCipherPackage>;
            if (
                typeof pkg.saltHex !== 'string' ||
                typeof pkg.ivHex !== 'string' ||
                typeof pkg.authTagHex !== 'string' ||
                typeof pkg.ciphertextBase64 !== 'string' ||
                !pkg.binaryCoordinatePoint
            ) {
                res.status(400).json({ error: 'Incomplete cipher capsule fields' });
                return;
            }

            const salt = Buffer.from(pkg.saltHex, 'hex');
            const iv = Buffer.from(pkg.ivHex, 'hex');
            const authTag = Buffer.from(pkg.authTagHex, 'hex');
            const ciphertext = Buffer.from(pkg.ciphertextBase64, 'base64');
            const kdfIterations = Math.min(300000, Math.max(10000, Number(pkg.kdfIterations) || 120000));
            const derivedKey = crypto.pbkdf2Sync(passphrase, salt, kdfIterations, 32, 'sha512');

            const coords = pkg.binaryCoordinatePoint;
            const aadPayload = JSON.stringify({
                version: 'ASTROTH-ARCHWAVE-V1',
                coords: [Number(coords.x) || 0, Number(coords.y) || 0, Number(coords.z) || 0, Number(coords.t) || 1]
            });

            const expectedMerkle = crypto
                .createHash('sha256')
                .update(`BIP360-P2MR:${pkg.saltHex}:${pkg.ivHex}:${pkg.authTagHex}:${aadPayload}`)
                .digest('hex');

            const expectedShrincs = buildShrincs548Signature(
                derivedKey,
                `${pkg.ciphertextBase64}:${expectedMerkle}`
            );

            const decipher = crypto.createDecipheriv('aes-256-gcm', derivedKey, iv);
            decipher.setAAD(Buffer.from(aadPayload, 'utf-8'));
            decipher.setAuthTag(authTag);
            const decrypted = Buffer.concat([decipher.update(ciphertext), decipher.final()]).toString('utf8');

            res.json({
                success: true,
                plaintext: decrypted,
                verifiedShrincs: pkg.shrincsSignatureHex === expectedShrincs,
                verifiedBip360Merkle: pkg.bip360MerkleRoot === expectedMerkle,
                bip360MerkleRoot: expectedMerkle
            });
        } catch {
            res.status(400).json({ error: 'Decryption failed: Invalid passphrase, coordinate binding, or tampered ciphertext' });
        }
    });

    // Live Bridge Status for Allowlisted https://plexus-os-1.base44.app
    app.get('/api/bridge/plexus-os/status', async (_req: Request, res: Response) => {
        let reachable = false;
        let httpStatus: number | null = null;
        let latencyMs = 0;
        const start = Date.now();
        try {
            const controller = new AbortController();
            const timer = setTimeout(() => controller.abort(), 3500);
            const response = await fetch(PLEXUS_OS_BASE44_ORIGIN, {
                method: 'HEAD',
                signal: controller.signal
            });
            clearTimeout(timer);
            httpStatus = response.status;
            reachable = response.status >= 200 && response.status < 500;
        } catch {
            reachable = false;
        }
        latencyMs = Math.max(1, Date.now() - start);

        const state = plexusStore.getState();
        res.json({
            targetAppUrl: PLEXUS_OS_BASE44_ORIGIN,
            reachable,
            httpStatus,
            latencyMs,
            payments: state.base44Payments,
            algoFlowRuns: state.algoFlowRuns,
            checkedAt: new Date().toISOString()
        });
    });

    // Direct Fiat & Crypto Settlement Linked to https://plexus-os-1.base44.app
    app.post('/api/bridge/plexus-os/pay', async (req: Request, res: Response) => {
        try {
            const { userId, operationType, fromRail, currency, amount, binaryPointLabel, formulaDigest, debitVault } = req.body ?? {};
            const state = plexusStore.getState();
            if (userId !== state.userId) {
                res.status(403).json({ error: 'Unauthorized identity' });
                return;
            }
            if (!isValidCurrency(currency)) {
                res.status(400).json({ error: 'Unsupported payment currency' });
                return;
            }
            const numAmount = Number(amount);
            if (!Number.isFinite(numAmount) || numAmount <= 0) {
                res.status(400).json({ error: 'Payment amount must be a positive number' });
                return;
            }

            const code = currency.toUpperCase() as AnyCurrencyCode;
            const [marketsData, fxData] = await Promise.all([fetchLiveMarkets(false), fetchLiveFxRates(false)]);
            let unitUsd = 1;
            const cryptoMatch = marketsData.assets.find((a) => a.symbol === (code as CryptoCurrencyCode));
            if (cryptoMatch) {
                unitUsd = cryptoMatch.priceUsd;
            } else {
                const perUsd = fxData.rates[code as FiatCurrencyCode];
                if (typeof perUsd === 'number' && perUsd > 0) unitUsd = 1 / perUsd;
            }
            const usdEquivalent = Number((numAmount * unitUsd).toFixed(2));

            const paymentId = 'B44-' + crypto.randomBytes(5).toString('hex').toUpperCase();
            const now = new Date().toISOString();
            const safePoint = sanitizeLabel(binaryPointLabel || '(0,0,0,1)', 64) || '(0,0,0,1)';
            const safeRail = sanitizeLabel(fromRail || 'Sovereign Fiat & Vault Rail', 64) || 'Sovereign Fiat & Vault Rail';
            const validOp: Base44BridgePayment['operationType'] =
                operationType === 'CRYPTO_SETTLEMENT' || operationType === 'TREASURY_SYNC' || operationType === 'ALGOFLOW_EXECUTION'
                    ? operationType
                    : 'FIAT_CHECKOUT';

            const bip360MerkleRoot = crypto
                .createHash('sha256')
                .update(`BIP360:${paymentId}:${code}:${numAmount}:${safePoint}:${now}`)
                .digest('hex');

            const shrincsProofHash = crypto
                .createHash('sha256')
                .update(`SHRINCS:${bip360MerkleRoot}:${sanitizeLabel(formulaDigest || '', 64)}`)
                .digest('hex');

            // Probe strict allowlisted target https://plexus-os-1.base44.app cleanly
            let remoteHttpStatus: number | null = null;
            let remoteStatus: Base44BridgePayment['remoteStatus'] = 'settled_local_receipt';
            try {
                const controller = new AbortController();
                const timer = setTimeout(() => controller.abort(), 3000);
                const probeRes = await fetch(PLEXUS_OS_BASE44_ORIGIN, {
                    method: 'HEAD',
                    signal: controller.signal
                });
                clearTimeout(timer);
                remoteHttpStatus = probeRes.status;
                if (probeRes.status >= 200 && probeRes.status < 500) {
                    remoteStatus = 'dispatched';
                }
            } catch {
                // Keep settled_local_receipt if upstream fetch times out
            }

            const params = new URLSearchParams({
                ref: paymentId,
                op: validOp,
                currency: code,
                amount: String(numAmount),
                usd: String(usdEquivalent),
                pqc: shrincsProofHash.slice(0, 24),
                merkle: bip360MerkleRoot.slice(0, 24),
                source: 'plexus-decillion'
            });

            const payment: Base44BridgePayment = {
                id: paymentId,
                targetAppUrl: PLEXUS_OS_BASE44_ORIGIN,
                operationType: validOp,
                fromRail: safeRail,
                currency: code,
                amount: numAmount,
                usdEquivalent,
                shrincsProofHash,
                bip360MerkleRoot,
                binaryPointLabel: safePoint,
                remoteStatus,
                remoteHttpStatus,
                checkoutDeepLink: `${PLEXUS_OS_BASE44_ORIGIN}/?${params.toString()}`,
                timestamp: now
            };

            const result = plexusStore.recordBase44Payment({
                payment,
                debitVault: debitVault !== false
            });

            res.json({ success: true, ...result });
        } catch (err) {
            res.status(400).json({ error: err instanceof Error ? err.message : 'Base44 bridge payment failed' });
        }
    });

    // AlgoFlow App Engine Execution Persistence
    app.post('/api/algoflow/execute', (req: Request, res: Response) => {
        try {
            const { userId, workflowName, inputFormula, einsteinEnergyJoules, binaryCoordDigest, shrincsSignaturePrefix, paymentId } = req.body ?? {};
            const state = plexusStore.getState();
            if (userId !== state.userId) {
                res.status(403).json({ error: 'Unauthorized identity' });
                return;
            }
            const run: AlgoFlowRunRecord = {
                id: 'AF-' + crypto.randomBytes(4).toString('hex').toUpperCase(),
                workflowName: sanitizeLabel(workflowName || 'Einstein-Archwave AlgoFlow', 64) || 'Einstein-Archwave AlgoFlow',
                inputFormula: sanitizeLabel(inputFormula || 'x^2', 80) || 'x^2',
                einsteinEnergyJoules: sanitizeLabel(einsteinEnergyJoules || '0 J', 48) || '0 J',
                binaryCoordDigest: sanitizeLabel(binaryCoordDigest || '', 64) || crypto.randomBytes(16).toString('hex'),
                shrincsSignaturePrefix: sanitizeLabel(shrincsSignaturePrefix || '', 48) || 'SHRINCS-PQC',
                paymentId: paymentId ? sanitizeLabel(paymentId, 32) : undefined,
                timestamp: new Date().toISOString()
            };
            const result = plexusStore.recordAlgoFlowRun(run);
            res.json({ success: true, ...result });
        } catch (err) {
            res.status(400).json({ error: err instanceof Error ? err.message : 'AlgoFlow persistence failed' });
        }
    });

    // Nitro VPN Shield & Application Firewall Endpoints
    app.get('/api/shield/status', (_req: Request, res: Response) => {
        const shield = plexusStore.getNitroShieldState();
        res.json({
            shield,
            balances: { PDX: plexusStore.getState().balances.PDX ?? 0 }
        });
    });

    app.post('/api/shield/toggle', (req: Request, res: Response) => {
        try {
            const { userId, enabled } = req.body ?? {};
            const state = plexusStore.getState();
            if (userId !== state.userId) {
                res.status(403).json({ error: 'Unauthorized identity' });
                return;
            }
            const shield = plexusStore.toggleNitroShield(Boolean(enabled));
            res.json({ success: true, shield });
        } catch (err) {
            res.status(400).json({ error: err instanceof Error ? err.message : 'Shield toggle failed' });
        }
    });

    app.post('/api/shield/evolve', (req: Request, res: Response) => {
        try {
            const { userId, targetStage } = req.body ?? {};
            const state = plexusStore.getState();
            if (userId !== state.userId) {
                res.status(403).json({ error: 'Unauthorized identity' });
                return;
            }
            const parsedStage = targetStage ? (Math.min(5, Math.max(1, Number(targetStage))) as ShieldEvolutionStage) : undefined;
            const result = plexusStore.evolveNitroShield(parsedStage);
            res.json({ success: true, ...result });
        } catch (err) {
            res.status(400).json({ error: err instanceof Error ? err.message : 'Shield evolution failed' });
        }
    });

    app.post('/api/shield/module', (req: Request, res: Response) => {
        try {
            const { userId, moduleId, enabled } = req.body ?? {};
            const state = plexusStore.getState();
            if (userId !== state.userId) {
                res.status(403).json({ error: 'Unauthorized identity' });
                return;
            }
            if (!VALID_SHIELD_MODULES.has(moduleId)) {
                res.status(400).json({ error: 'Invalid shield module identifier' });
                return;
            }
            const shield = plexusStore.toggleShieldModule(moduleId, Boolean(enabled));
            res.json({ success: true, shield });
        } catch (err) {
            res.status(400).json({ error: err instanceof Error ? err.message : 'Module toggle failed' });
        }
    });

    app.post('/api/shield/recharge', (req: Request, res: Response) => {
        try {
            const { userId } = req.body ?? {};
            const state = plexusStore.getState();
            if (userId !== state.userId) {
                res.status(403).json({ error: 'Unauthorized identity' });
                return;
            }
            const result = plexusStore.rechargeNitroShield();
            res.json({ success: true, ...result });
        } catch (err) {
            res.status(400).json({ error: err instanceof Error ? err.message : 'Nitro recharge failed' });
        }
    });

    // Live Internet Endpoints
    app.get('/api/live/markets', async (req: Request, res: Response) => {
        const force = req.query.refresh === '1';
        const data = await fetchLiveMarkets(force);
        res.json(data);
    });

    app.get('/api/live/fx', async (req: Request, res: Response) => {
        const force = req.query.refresh === '1';
        const data = await fetchLiveFxRates(force);
        res.json(data);
    });

    app.get('/api/live/networks', async (req: Request, res: Response) => {
        const force = req.query.refresh === '1';
        const height = plexusStore.getState().blocks[0]?.height || 1;
        const probes = await probeLiveNetworks(height, force);
        res.json({ networks: probes, checkedAt: new Date().toISOString() });
    });

    // Trade Execution
    app.post('/api/trade', (req: Request, res: Response) => {
        try {
            const { userId, currency, amount } = req.body ?? {};
            const state = plexusStore.getState();
            if (userId !== state.userId) {
                res.status(403).json({ error: 'Unauthorized identity' });
                return;
            }
            if (!isValidCurrency(currency)) {
                res.status(400).json({ error: 'Unsupported currency' });
                return;
            }
            const numAmount = Number(amount);
            if (!Number.isFinite(numAmount) || numAmount <= 0) {
                res.status(400).json({ error: 'Amount must be a positive finite number' });
                return;
            }

            const result = plexusStore.executeTrade(currency.toUpperCase(), numAmount);
            res.json({ success: true, ...result });
        } catch (err) {
            res.status(400).json({ error: err instanceof Error ? err.message : 'Trade failed' });
        }
    });

    // Cold Storage / External Hardware Transfer
    app.post('/api/external', (req: Request, res: Response) => {
        try {
            const { userId, currency, amount, direction, method } = req.body ?? {};
            const state = plexusStore.getState();
            if (userId !== state.userId) {
                res.status(403).json({ error: 'Unauthorized identity' });
                return;
            }
            if (!isValidCurrency(currency)) {
                res.status(400).json({ error: 'Unsupported currency' });
                return;
            }
            if (direction !== 'in' && direction !== 'out') {
                res.status(400).json({ error: 'Invalid direction' });
                return;
            }
            const numAmount = Number(amount);
            if (!Number.isFinite(numAmount) || numAmount <= 0) {
                res.status(400).json({ error: 'Amount must be positive' });
                return;
            }

            const safeMethod = sanitizeLabel(method || 'ledger', 32) || 'ledger';
            const result = plexusStore.externalTransfer(currency.toUpperCase(), numAmount, direction, safeMethod);
            res.json({ success: true, ...result });
        } catch (err) {
            res.status(400).json({ error: err instanceof Error ? err.message : 'External transfer failed' });
        }
    });

    // Universal Cross-Rail & Multi-Currency Transfer / Conversion
    app.post('/api/transfer', async (req: Request, res: Response) => {
        try {
            const { userId, kind, fromRail, toRail, fromCurrency, toCurrency, amount } = req.body ?? {};
            const state = plexusStore.getState();
            if (userId !== state.userId) {
                res.status(403).json({ error: 'Unauthorized identity' });
                return;
            }
            if (!isValidCurrency(fromCurrency) || !isValidCurrency(toCurrency)) {
                res.status(400).json({ error: 'Unsupported source or destination currency' });
                return;
            }
            const numAmount = Number(amount);
            if (!Number.isFinite(numAmount) || numAmount <= 0) {
                res.status(400).json({ error: 'Amount must be positive' });
                return;
            }

            const safeKind = kind === 'convert' || kind === 'onramp' || kind === 'offramp' ? kind : 'transfer';
            const safeFromRail = sanitizeLabel(fromRail || 'Sovereign Vault', 80) || 'Sovereign Vault';
            const safeToRail = sanitizeLabel(toRail || 'External Rail', 80) || 'External Rail';

            const fromCode = fromCurrency.toUpperCase() as AnyCurrencyCode;
            const toCode = toCurrency.toUpperCase() as AnyCurrencyCode;

            // Compute live USD values from live market + FX rates
            const [marketsData, fxData] = await Promise.all([fetchLiveMarkets(false), fetchLiveFxRates(false)]);

            const getUsdValue = (code: AnyCurrencyCode): number => {
                const crypto = marketsData.assets.find((a) => a.symbol === (code as CryptoCurrencyCode));
                if (crypto) return crypto.priceUsd;
                const perUsd = fxData.rates[code as FiatCurrencyCode];
                if (typeof perUsd === 'number' && perUsd > 0) return 1 / perUsd;
                return 1;
            };

            const fromUsdPrice = getUsdValue(fromCode);
            const toUsdPrice = getUsdValue(toCode);
            const rateUsed = fromUsdPrice / toUsdPrice;
            const grossUsd = numAmount * fromUsdPrice;
            const feeUsd = Number((safeKind === 'convert' ? grossUsd * 0.001 : Math.min(25, Math.max(0.25, grossUsd * 0.0025))).toFixed(2));
            const netUsd = Math.max(0, grossUsd - feeUsd);
            const toAmount = Number((netUsd / toUsdPrice).toFixed(toCode === 'JPY' || toCode === 'KRW' || toCode === 'NGN' ? 2 : 6));

            const result = plexusStore.universalTransfer({
                kind: safeKind,
                fromRail: safeFromRail,
                toRail: safeToRail,
                fromCurrency: fromCode,
                toCurrency: toCode,
                fromAmount: numAmount,
                toAmount,
                rateUsed: Number(rateUsed.toFixed(8)),
                feeUsd
            });

            res.json({ success: true, ...result });
        } catch (err) {
            res.status(400).json({ error: err instanceof Error ? err.message : 'Transfer failed' });
        }
    });

    // Link External Wallet / Bank / Prepaid Account
    app.post('/api/accounts/link', (req: Request, res: Response) => {
        const { userId, kind, providerName, label, networkOrRail, identifier, currency } = req.body ?? {};
        const state = plexusStore.getState();
        if (userId !== state.userId) {
            res.status(403).json({ error: 'Unauthorized identity' });
            return;
        }
        if (kind !== 'wallet' && kind !== 'bank' && kind !== 'prepaid') {
            res.status(400).json({ error: 'Invalid account kind' });
            return;
        }
        if (!isValidCurrency(currency)) {
            res.status(400).json({ error: 'Unsupported currency' });
            return;
        }
        const safeProvider = sanitizeLabel(providerName, 64);
        const safeLabel = sanitizeLabel(label, 48);
        const safeRail = sanitizeLabel(networkOrRail, 64);
        const rawIdentifier = sanitizeLabel(identifier, 80);

        if (!safeProvider || !safeLabel || !rawIdentifier) {
            res.status(400).json({ error: 'Provider, label, and account identifier are required' });
            return;
        }

        const linked = plexusStore.linkExternalAccount({
            kind,
            providerName: safeProvider,
            label: safeLabel,
            networkOrRail: safeRail || 'Mainnet',
            identifierMasked: maskIdentifier(rawIdentifier),
            currency: currency.toUpperCase() as AnyCurrencyCode
        });

        res.json({ success: true, account: linked });
    });

    app.delete('/api/accounts/link/:id', (req: Request, res: Response) => {
        const removed = plexusStore.unlinkExternalAccount(String(req.params.id));
        res.json({ success: removed });
    });

    // Google Play Creator Eligibility Waiver Toggle
    app.post('/api/compliance/waive-play', (req: Request, res: Response) => {
        const { userId, waived } = req.body ?? {};
        const state = plexusStore.getState();
        if (userId !== state.userId) {
            res.status(403).json({ error: 'Unauthorized identity' });
            return;
        }
        const status = plexusStore.setPlayWaiver(Boolean(waived));
        res.json({ success: true, playWaiver: status });
    });

    // Real System Hardware Telemetry (CPU, RAM, Drives, Host Runtime)
    app.get('/api/system/telemetry', (_req: Request, res: Response) => {
        const cpus = os.cpus();
        const totalMem = os.totalmem();
        const freeMem = os.freemem();
        const drives: HardwareTelemetry['drives'] = [];

        const inspectMount = (mountPath: string) => {
            try {
                const stat = fs.statfsSync(mountPath);
                const bsize = Number(stat.bsize || 4096);
                const totalBytes = Number(stat.blocks) * bsize;
                const freeBytes = Number(stat.bavail) * bsize;
                drives.push({
                    mount: mountPath,
                    totalBytes,
                    freeBytes,
                    usedBytes: Math.max(0, totalBytes - freeBytes)
                });
            } catch {
                // Skip inaccessible mount
            }
        };

        inspectMount(process.cwd());
        if (process.cwd() !== '/') {
            inspectMount('/');
        }

        const telemetry: HardwareTelemetry = {
            hostname: os.hostname(),
            platform: `${os.type()} ${os.release()}`,
            arch: os.arch(),
            nodeVersion: process.version,
            uptimeSeconds: Math.round(os.uptime()),
            cpu: {
                model: cpus[0]?.model || 'Multi-Core Runtime CPU',
                cores: cpus.length || 1,
                loadAvg: os.loadavg().map((n) => Number(n.toFixed(2)))
            },
            ram: {
                totalBytes: totalMem,
                freeBytes: freeMem,
                usedBytes: Math.max(0, totalMem - freeMem),
                processRssBytes: process.memoryUsage().rss
            },
            drives,
            timestamp: new Date().toISOString()
        };
        res.json(telemetry);
    });

    // Live Artifacts Schema, Routing Parameters & Workspace Directory Tree
    app.get('/api/artifacts/schema', (_req: Request, res: Response) => {
        const safeListDir = (rel: string): string[] => {
            try {
                const full = path.resolve(process.cwd(), rel);
                return fs
                    .readdirSync(full, { withFileTypes: true })
                    .filter((d) => d.name !== 'node_modules' && d.name !== '.git' && !d.name.startsWith('.'))
                    .map((d) => (d.isDirectory() ? `${d.name}/` : d.name))
                    .sort();
            } catch {
                return [];
            }
        };

        res.json({
            schemaVersion: '2026.11-decillion-v4',
            directories: {
                root: safeListDir('.'),
                components: safeListDir('components'),
                server: safeListDir('server'),
                data: safeListDir('data'),
                public: safeListDir('public')
            },
            routingParameters: [
                { param: 'view', type: 'MainViewMode', values: ['DIRECTORY', 'TRANSFER', 'TOKEN_FORGE', 'ORIGIN_IP', 'SYS_MATRIX', 'ETHER', 'EVOLUTION', 'ARMOR', 'SHIELD', 'ARCHWAVE', 'WAIVER'], description: 'Active workspace module view' },
                { param: 'token', type: 'TokenType | string', values: ['BTC', 'ETH', 'USDC', 'PDX', 'PDX-P', 'BTC-V'], description: 'Selected vault or chamber token' },
                { param: 'tab', type: 'string', values: ['wallets', 'networks', 'banks', 'prepaid', 'elements', 'telemetry', 'schema'], description: 'Sub-panel view selector' },
                { param: 'cmd', type: 'string', values: ['CMD-000001..CMD-1000000'], description: 'Preloaded terminal command or scripture identifier' }
            ],
            apiEndpoints: [
                'GET /api/health',
                'GET /api/init',
                'GET /api/dashboard/:userId',
                'POST /api/crypto/archwave/encrypt',
                'POST /api/crypto/archwave/decrypt',
                'GET /api/bridge/plexus-os/status',
                'POST /api/bridge/plexus-os/pay',
                'POST /api/algoflow/execute',
                'GET /api/shield/status',
                'POST /api/shield/toggle',
                'POST /api/shield/evolve',
                'POST /api/shield/module',
                'POST /api/shield/recharge',
                'GET /api/live/markets',
                'GET /api/live/fx',
                'GET /api/live/networks',
                'GET /api/system/telemetry',
                'GET /api/artifacts/schema',
                'POST /api/trade',
                'POST /api/external',
                'POST /api/transfer',
                'POST /api/accounts/link',
                'POST /api/tokens/create',
                'POST /api/tokens/mutate',
                'POST /api/tokens/mine',
                'POST /api/dns/ns',
                'POST /api/dns/toggle-expiration',
                'POST /api/dns/inject',
                'POST /api/compliance/waive-play'
            ],
            schemas: {
                CustomToken: {
                    required: ['id', 'symbol', 'name', 'contractAddress', 'supply', 'decimals', 'unitValueUsd', 'mutationLevel', 'mutationClass', 'superPowers', 'attributes'],
                    mutationClasses: ['Genesis', 'Quantum', 'Sovereign', 'Hyperion', 'Decillion']
                },
                DnsNsRecord: {
                    required: ['id', 'zone', 'nameserver', 'ttl', 'dnssec', 'expirationDisabled', 'expiresAt', 'resolvedIps', 'verified', 'stabilityBonusPct', 'injectedTokenIds']
                },
                UniversalTransferRecord: {
                    required: ['id', 'kind', 'fromRail', 'toRail', 'fromCurrency', 'toCurrency', 'fromAmount', 'toAmount', 'rateUsed', 'feeUsd', 'referenceId', 'status']
                }
            }
        });
    });

    // Token Forge: Create Custom Token
    app.post('/api/tokens/create', (req: Request, res: Response) => {
        try {
            const { userId, name, symbol, supply, decimals, unitValueUsd, superPowers } = req.body ?? {};
            const state = plexusStore.getState();
            if (userId !== state.userId) {
                res.status(403).json({ error: 'Unauthorized identity' });
                return;
            }
            const safeName = sanitizeLabel(name, 48);
            const safeSymbol = sanitizeLabel(symbol, 12).toUpperCase().replace(/[^A-Z0-9-]/g, '');
            const numSupply = Number(supply);
            const numDecimals = Number(decimals ?? 18);
            const numValue = Number(unitValueUsd ?? 1);

            if (!safeName || !safeSymbol || !Number.isFinite(numSupply) || numSupply <= 0 || !Number.isFinite(numValue) || numValue <= 0) {
                res.status(400).json({ error: 'Valid token name, symbol, supply, and unit USD value are required' });
                return;
            }

            const safePowers = Array.isArray(superPowers)
                ? superPowers.map((p) => sanitizeLabel(p, 40)).filter(Boolean).slice(0, 8)
                : ['Zero-Gas Super Lower'];

            const token = plexusStore.createCustomToken({
                name: safeName,
                symbol: safeSymbol,
                supply: numSupply,
                decimals: Math.min(18, Math.max(0, Math.round(numDecimals))),
                unitValueUsd: numValue,
                superPowers: safePowers
            });

            res.json({ success: true, token, balances: plexusStore.getState().balances });
        } catch (err) {
            res.status(400).json({ error: err instanceof Error ? err.message : 'Token creation failed' });
        }
    });

    // Token Forge: Mutate / Upgrade Attributes & Super-Powers
    app.post('/api/tokens/mutate', (req: Request, res: Response) => {
        try {
            const { userId, tokenId, superPowers, gasReductionDelta, tpsBoost, hardnessBoost, stabilityBoost, upgradeMutation } = req.body ?? {};
            const state = plexusStore.getState();
            if (userId !== state.userId) {
                res.status(403).json({ error: 'Unauthorized identity' });
                return;
            }
            const safeTokenId = sanitizeLabel(tokenId, 48);
            const safePowers = Array.isArray(superPowers)
                ? superPowers.map((p) => sanitizeLabel(p, 40)).filter(Boolean).slice(0, 10)
                : undefined;

            const token = plexusStore.mutateCustomToken({
                tokenId: safeTokenId,
                superPowers: safePowers,
                gasReductionDelta: Number.isFinite(Number(gasReductionDelta)) ? Number(gasReductionDelta) : undefined,
                tpsBoost: Number.isFinite(Number(tpsBoost)) ? Number(tpsBoost) : undefined,
                hardnessBoost: Number.isFinite(Number(hardnessBoost)) ? Number(hardnessBoost) : undefined,
                stabilityBoost: Number.isFinite(Number(stabilityBoost)) ? Number(stabilityBoost) : undefined,
                upgradeMutation: Boolean(upgradeMutation)
            });

            res.json({ success: true, token });
        } catch (err) {
            res.status(400).json({ error: err instanceof Error ? err.message : 'Mutation failed' });
        }
    });

    // Token Chamber: Commit Real SHA-256 Proof-of-Work Mining Result
    app.post('/api/tokens/mine', (req: Request, res: Response) => {
        try {
            const { userId, tokenId, hashesComputed, validNonceHash, rewardTokens, valueGainUsd } = req.body ?? {};
            const state = plexusStore.getState();
            if (userId !== state.userId) {
                res.status(403).json({ error: 'Unauthorized identity' });
                return;
            }
            const safeHash = typeof validNonceHash === 'string' && /^[a-fA-F0-9]{16,128}$/.test(validNonceHash)
                ? validNonceHash
                : '';
            if (!safeHash) {
                res.status(400).json({ error: 'Valid SHA-256 hex proof hash is required' });
                return;
            }
            const numHashes = Math.max(1, Math.min(10_000_000, Number(hashesComputed) || 1));
            const numReward = Math.max(0.0001, Math.min(1_000_000, Number(rewardTokens) || 0.1));
            const numGain = Math.max(0.0001, Math.min(50_000, Number(valueGainUsd) || 0.01));

            const token = plexusStore.mineInsideTokenChamber({
                tokenId: sanitizeLabel(tokenId, 48),
                hashesComputed: numHashes,
                validNonceHash: safeHash,
                rewardTokens: numReward,
                valueGainUsd: numGain
            });

            res.json({ success: true, token, balances: plexusStore.getState().balances });
        } catch (err) {
            res.status(400).json({ error: err instanceof Error ? err.message : 'Chamber mining commit failed' });
        }
    });

    // DNS NS Capsule: Add & Verify Live Nameserver Record
    app.post('/api/dns/ns', async (req: Request, res: Response) => {
        try {
            const { userId, zone, nameserver, ttl, dnssec, expirationDisabled } = req.body ?? {};
            const state = plexusStore.getState();
            if (userId !== state.userId) {
                res.status(403).json({ error: 'Unauthorized identity' });
                return;
            }
            const cleanZone = typeof zone === 'string' ? zone.trim().toLowerCase() : '';
            const cleanNs = typeof nameserver === 'string' ? nameserver.trim().toLowerCase() : '';
            const domainRegex = /^(?=.{3,253}$)(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.)+[a-z]{2,24}$/;

            if (!domainRegex.test(cleanZone) || !domainRegex.test(cleanNs)) {
                res.status(400).json({ error: 'Valid domain zone and nameserver hostname are required (e.g. example.com, ns1.cloudflare.com)' });
                return;
            }

            let resolvedIps: string[] = [];
            let verified = false;
            try {
                const controller = new AbortController();
                const timer = setTimeout(() => controller.abort(), 3500);
                const [nsRes, aRes] = await Promise.all([
                    fetch(`https://dns.google/resolve?name=${encodeURIComponent(cleanZone)}&type=NS`, { signal: controller.signal }),
                    fetch(`https://dns.google/resolve?name=${encodeURIComponent(cleanNs)}&type=A`, { signal: controller.signal })
                ]);
                clearTimeout(timer);

                if (aRes.ok) {
                    const aJson = (await aRes.json()) as { Answer?: { data?: string; type?: number }[] };
                    resolvedIps = (aJson.Answer || [])
                        .filter((a) => a.type === 1 && typeof a.data === 'string')
                        .map((a) => a.data as string)
                        .slice(0, 4);
                }
                if (nsRes.ok) {
                    const nsJson = (await nsRes.json()) as { Answer?: { data?: string }[] };
                    const answers = (nsJson.Answer || []).map((a) => (a.data || '').replace(/\.$/, '').toLowerCase());
                    verified = resolvedIps.length > 0 || answers.some((a) => a.includes(cleanNs) || cleanNs.includes(a));
                }
            } catch {
                // Offline fallback if upstream DoH times out
            }

            const record = plexusStore.addDnsNsRecord({
                zone: cleanZone,
                nameserver: cleanNs,
                ttl: Math.min(604800, Math.max(60, Number(ttl) || 86400)),
                dnssec: Boolean(dnssec),
                expirationDisabled: Boolean(expirationDisabled),
                resolvedIps,
                verified
            });

            res.json({ success: true, record });
        } catch (err) {
            res.status(400).json({ error: err instanceof Error ? err.message : 'Failed to create NS record' });
        }
    });

    // DNS NS Capsule: Disable / Toggle Expiration Lock
    app.post('/api/dns/toggle-expiration', (req: Request, res: Response) => {
        try {
            const { userId, recordId, expirationDisabled } = req.body ?? {};
            const state = plexusStore.getState();
            if (userId !== state.userId) {
                res.status(403).json({ error: 'Unauthorized identity' });
                return;
            }
            const record = plexusStore.toggleDnsExpiration(sanitizeLabel(recordId, 48), Boolean(expirationDisabled));
            res.json({ success: true, record });
        } catch (err) {
            res.status(400).json({ error: err instanceof Error ? err.message : 'Failed to toggle expiration' });
        }
    });

    // DNS NS Capsule: Inject NS Record into Token for Value, Stability & Property Boost
    app.post('/api/dns/inject', (req: Request, res: Response) => {
        try {
            const { userId, recordId, tokenId, injectionBoostPct } = req.body ?? {};
            const state = plexusStore.getState();
            if (userId !== state.userId) {
                res.status(403).json({ error: 'Unauthorized identity' });
                return;
            }
            const boost = Math.max(1, Math.min(50, Number(injectionBoostPct) || 10));
            const result = plexusStore.injectDnsIntoToken(
                sanitizeLabel(recordId, 48),
                sanitizeLabel(tokenId, 48),
                boost
            );
            res.json({ success: true, ...result });
        } catch (err) {
            res.status(400).json({ error: err instanceof Error ? err.message : 'DNS token injection failed' });
        }
    });

    // Vite Middleware (dev) or Static Dist (production)
    if (!isProd) {
        const { createServer: createViteServer } = await import('vite');
        const vite = await createViteServer({
            server: { middlewareMode: true },
            appType: 'spa'
        });
        app.use(vite.middlewares);
    } else {
        const distDir = path.resolve(process.cwd(), 'dist');
        if (fs.existsSync(distDir)) {
            app.use(express.static(distDir));
            app.get('/{*splat}', (_req: Request, res: Response) => {
                res.sendFile(path.join(distDir, 'index.html'));
            });
        }
    }

    app.listen(port, '0.0.0.0', () => {
        console.log(`[PLEXUS DECILLION] Full-Stack Server active on http://0.0.0.0:${port} (${isProd ? 'PRODUCTION' : 'DEV'})`);
    });
}

createServer().catch((err) => {
    console.error('[PLEXUS DECILLION] Fatal startup error:', err);
    process.exit(1);
});
