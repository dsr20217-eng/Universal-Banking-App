import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import type {
    AlgoFlowRunRecord,
    AnyCurrencyCode,
    Base44BridgePayment,
    CustomToken,
    DnsNsRecord,
    FirewallEvent,
    LinkedExternalAccount,
    NitroShieldState,
    PlayWaiverStatus,
    ShieldEvolutionStage,
    ShieldModuleId,
    ShieldModuleItem,
    UniversalTransferRecord
} from '../types.ts';

export interface StoredBlock {
    id: string;
    height: number;
    mode: string;
    keeper: string;
    payload: Record<string, unknown>;
    created_at: string;
}

export interface StoredTx {
    id: string;
    amt: number;
    token: AnyCurrencyCode;
    src: 'keeper' | 'network' | 'bot';
    timestamp: number;
    metadata?: Record<string, unknown>;
}

export interface PlexusStoreData {
    userId: string;
    keeperName: string;
    balances: Record<string, number>;
    blocks: StoredBlock[];
    history: StoredTx[];
    transfers: UniversalTransferRecord[];
    linkedAccounts: LinkedExternalAccount[];
    playWaiver: PlayWaiverStatus;
    customTokens: CustomToken[];
    dnsRecords: DnsNsRecord[];
    nitroShield: NitroShieldState;
    base44Payments: Base44BridgePayment[];
    algoFlowRuns: AlgoFlowRunRecord[];
}

function computeTunnelSignature(seed: string): string {
    return crypto.createHash('sha256').update(seed).digest('hex');
}

function createDefaultModules(): ShieldModuleItem[] {
    return [
        {
            id: 'header_armor',
            name: 'Strict Header & CSP Armor',
            cuteAlias: 'Bubble Header Guard',
            componentTarget: 'Express Global Response Middleware',
            unlockStage: 1,
            enabled: true,
            description: 'Enforces CSP, Permissions-Policy, X-Content-Type-Options, COOP popup safety, and HSTS across all routes.',
            blockedCount: 0
        },
        {
            id: 'payload_inspector',
            name: 'XSS, SQLi & Proto-Pollution Firewall',
            cuteAlias: 'Sparkle Payload Sieve',
            componentTarget: 'All /api/* Query & JSON Payloads',
            unlockStage: 1,
            enabled: true,
            description: 'Deep-inspects URL parameters and JSON bodies for script tags, SQL/NoSQL operators, and prototype pollution keys.',
            blockedCount: 0
        },
        {
            id: 'rate_damper',
            name: 'Sliding-Window Burst Damper',
            cuteAlias: 'Nitro Burst Cushion',
            componentTarget: 'Per-IP Request Throttler',
            unlockStage: 2,
            enabled: false,
            description: 'Limits burst floods per masked IP over a 15-second sliding window with HTTP 429 enforcement.',
            blockedCount: 0
        },
        {
            id: 'doh_tunnel',
            name: 'Encrypted DoH & Safe-Link Tunnel',
            cuteAlias: 'Starlight DNS Vault',
            componentTarget: 'DNS NS Capsule & Outbound URLs',
            unlockStage: 3,
            enabled: false,
            description: 'Anchors DNS-over-HTTPS resolution paths and sanitizes outbound hrefs against unsafe schemes.',
            blockedCount: 0
        },
        {
            id: 'origin_cloak',
            name: 'Origin Lock & Referrer Cloak',
            cuteAlias: 'Ghost Ribbon Cloak',
            componentTarget: 'State-Changing POST/DELETE Endpoints',
            unlockStage: 4,
            enabled: false,
            description: 'Upgrades Referrer-Policy to no-referrer and validates same-origin headers on mutation requests.',
            blockedCount: 0
        }
    ];
}

function createDefaultNitroShield(now: string): NitroShieldState {
    return {
        enabled: true,
        evolutionStage: 1,
        nitroChargePct: 100,
        pdxInvested: 0,
        tunnelSignature: computeTunnelSignature(`PLEXUS-SHIELD-INIT-${now}`),
        activeHeaders: [
            'X-Content-Type-Options: nosniff',
            'Referrer-Policy: strict-origin-when-cross-origin',
            'Permissions-Policy: camera=(), microphone=(), geolocation=()',
            'Cross-Origin-Opener-Policy: same-origin-allow-popups',
            'Content-Security-Policy (Iframe-Safe)'
        ],
        inspectedCount: 0,
        blockedCount: 0,
        modules: createDefaultModules(),
        recentEvents: [
            {
                id: 'evt-genesis-shield',
                timestamp: now,
                action: 'SHIELD_EVENT',
                method: 'SYSTEM',
                path: '/api/*',
                ruleMatched: 'Nitro VPN Shield Initialized (Stage 1: Spark Pip)',
                clientIpMasked: 'local-core',
                moduleId: 'header_armor'
            }
        ],
        lastUpdatedAt: now
    };
}

const DATA_DIR = path.resolve(process.cwd(), 'data');
const STORE_PATH = path.join(DATA_DIR, 'plexus-store.json');

function createDefaultStore(): PlexusStoreData {
    const now = new Date().toISOString();
    return {
        userId: 'keeper-michael-0x4341-sovereign',
        keeperName: 'MICHAEL',
        balances: {
            BTC: 0.4502,
            ETH: 12.5,
            SOL: 48.0,
            BNB: 14.2,
            USDC: 25400.0,
            USDT: 15000.0,
            XRP: 8500.0,
            ADA: 12000.0,
            AVAX: 160.0,
            DOT: 420.0,
            MATIC: 6500.0,
            LINK: 280.0,
            LTC: 35.0,
            TRX: 22000.0,
            DOGE: 18500.0,
            TON: 450.0,
            SUI: 900.0,
            PDX: 1000000.0,
            USD: 50000.0,
            EUR: 18500.0,
            GBP: 12000.0,
            JPY: 1500000.0,
            CAD: 9500.0,
            AUD: 8200.0,
            CHF: 7400.0,
            CNY: 42000.0,
            INR: 250000.0,
            BRL: 24000.0,
            MXN: 95000.0,
            SGD: 11000.0,
            AED: 22000.0,
            NGN: 3200000.0,
            KRW: 4800000.0,
            ZAR: 68000.0
        },
        blocks: [
            {
                id: '0xGENESIS' + crypto.randomBytes(6).toString('hex').toUpperCase(),
                height: 1,
                mode: 'GENESIS_TRI',
                keeper: 'MICHAEL',
                payload: { event: 'SYSTEM_INIT', distribution: 'OPEN_WEB_DIRECT' },
                created_at: now
            }
        ],
        history: [],
        transfers: [],
        linkedAccounts: [
            {
                id: 'link-ledger-btc',
                kind: 'wallet',
                providerName: 'Ledger Live & Stax / Nano X',
                label: 'Primary Hardware Vault',
                networkOrRail: 'Bitcoin / Ethereum / Solana',
                identifierMasked: 'bc1q...9f4k',
                currency: 'BTC',
                connectedAt: now
            },
            {
                id: 'link-chase-ach',
                kind: 'bank',
                providerName: 'JPMorgan Chase & Onyx Rail',
                label: 'Operating Treasury Checking',
                networkOrRail: 'ACH / FedNow / Fedwire',
                identifierMasked: 'ABA ••••0021 / Acct ••••4341',
                currency: 'USD',
                connectedAt: now
            },
            {
                id: 'link-wise-eur',
                kind: 'bank',
                providerName: 'Wise Multi-Currency Account',
                label: 'Euro SEPA Instant Treasury',
                networkOrRail: 'SEPA Instant (IBAN)',
                identifierMasked: 'BE94 •••• •••• 7812',
                currency: 'EUR',
                connectedAt: now
            },
            {
                id: 'link-visa-prepaid',
                kind: 'prepaid',
                providerName: 'Visa Direct / Prepaid Push-to-Card',
                label: 'Sovereign Virtual Expense Card',
                networkOrRail: 'Visa Direct Real-Time',
                identifierMasked: 'VISA •••• 4341',
                currency: 'USD',
                connectedAt: now
            }
        ],
        playWaiver: {
            waived: true,
            distributionMode: 'OPEN_WEB_DIRECT',
            waiverId: 'GPCE-WAIVER-OPENWEB-2026-4341',
            acknowledgedAt: now,
            exemptions: [
                'Google Play Creator Eligibility Program Waived (Direct Web / PWA Distribution)',
                'Google Play Billing Library Mandate Exempted (Multi-Rail Fiat & Crypto Settlement)',
                'Closed Testing 12-Tester Gate Bypassed via Sovereign Web Hosting',
                'Play Console Financial App Restrictions Exempted under Open-Web Direct Execution'
            ]
        },
        customTokens: [
            {
                id: 'tok-pdx-prime',
                symbol: 'PDX-P',
                name: 'Plexus Decillion Prime',
                contractAddress: '0x43417a9f2d8e1090c1b4a6f0e888888decillion',
                supply: 10000000,
                decimals: 18,
                unitValueUsd: 1.45,
                mutationLevel: 3,
                mutationClass: 'Sovereign',
                superPowers: ['Zero-Gas Super Lower', 'Sub-ms Finality', 'Anti-MEV Shield'],
                attributes: {
                    throughputTps: 125000,
                    cryptoHardness: 96.4,
                    liquidityVelocity: 92.8,
                    stabilityIndex: 98.2,
                    gasReductionPct: 99.4,
                    finalityMs: 12
                },
                chamberMinedTotal: 1450.25,
                chamberHashesComputed: 124800,
                chamberDifficulty: 2,
                injectedNsRecordIds: ['ns-plexus-1'],
                createdAt: now
            },
            {
                id: 'tok-btc-vault',
                symbol: 'BTC-V',
                name: 'Sovereign Bitcoin Chamber Token',
                contractAddress: '0x7109ab44e39001f7cc22d10a2100000000000btc',
                supply: 21000000,
                decimals: 8,
                unitValueUsd: 89450.0,
                mutationLevel: 4,
                mutationClass: 'Hyperion',
                superPowers: ['SHA-256 Chamber Anchor', 'Zero-Slippage Cross-Rail', 'Perpetual NS Lock'],
                attributes: {
                    throughputTps: 68000,
                    cryptoHardness: 99.1,
                    liquidityVelocity: 95.0,
                    stabilityIndex: 99.4,
                    gasReductionPct: 97.5,
                    finalityMs: 18
                },
                chamberMinedTotal: 0.285,
                chamberHashesComputed: 312000,
                chamberDifficulty: 3,
                injectedNsRecordIds: ['ns-plexus-1', 'ns-cloudflare-2'],
                createdAt: now
            }
        ],
        dnsRecords: [
            {
                id: 'ns-plexus-1',
                zone: 'plexus-decillion.org',
                nameserver: 'ns1.cloudflare.com',
                ttl: 86400,
                dnssec: true,
                expirationDisabled: true,
                expiresAt: null,
                resolvedIps: ['173.245.59.100'],
                verified: true,
                stabilityBonusPct: 14.5,
                injectedTokenIds: ['tok-pdx-prime', 'tok-btc-vault'],
                createdAt: now
            },
            {
                id: 'ns-cloudflare-2',
                zone: 'google.com',
                nameserver: 'ns1.google.com',
                ttl: 21600,
                dnssec: true,
                expirationDisabled: true,
                expiresAt: null,
                resolvedIps: ['216.239.32.10'],
                verified: true,
                stabilityBonusPct: 12.0,
                injectedTokenIds: ['tok-btc-vault'],
                createdAt: now
            }
        ],
        nitroShield: createDefaultNitroShield(now),
        base44Payments: [],
        algoFlowRuns: []
    };
}

class PlexusStore {
    private state: PlexusStoreData;

    constructor() {
        this.state = this.load();
    }

    private load(): PlexusStoreData {
        try {
            if (!fs.existsSync(DATA_DIR)) {
                fs.mkdirSync(DATA_DIR, { recursive: true });
            }
            if (fs.existsSync(STORE_PATH)) {
                const raw = fs.readFileSync(STORE_PATH, 'utf-8');
                const parsed = JSON.parse(raw) as Partial<PlexusStoreData>;
                if (parsed && parsed.userId && parsed.balances) {
                    const defaults = createDefaultStore();
                    return {
                        ...defaults,
                        ...parsed,
                        customTokens: Array.isArray(parsed.customTokens) ? parsed.customTokens : defaults.customTokens,
                        dnsRecords: Array.isArray(parsed.dnsRecords) ? parsed.dnsRecords : defaults.dnsRecords,
                        nitroShield: parsed.nitroShield && Array.isArray(parsed.nitroShield.modules)
                            ? { ...defaults.nitroShield, ...parsed.nitroShield }
                            : defaults.nitroShield,
                        base44Payments: Array.isArray(parsed.base44Payments) ? parsed.base44Payments : [],
                        algoFlowRuns: Array.isArray(parsed.algoFlowRuns) ? parsed.algoFlowRuns : []
                    };
                }
            }
        } catch (err) {
            console.error('[PlexusStore] Failed to load store, recreating:', err);
        }

        const fresh = createDefaultStore();
        this.save(fresh);
        return fresh;
    }

    private save(data: PlexusStoreData): void {
        try {
            if (!fs.existsSync(DATA_DIR)) {
                fs.mkdirSync(DATA_DIR, { recursive: true });
            }
            const tempPath = `${STORE_PATH}.tmp`;
            fs.writeFileSync(tempPath, JSON.stringify(data, null, 2), 'utf-8');
            fs.renameSync(tempPath, STORE_PATH);
        } catch (err) {
            console.error('[PlexusStore] Save error:', err);
        }
    }

    public getState(): PlexusStoreData {
        return this.state;
    }

    public appendBlock(mode: string, payload: Record<string, unknown>): StoredBlock {
        const nextHeight = (this.state.blocks[0]?.height || 0) + 1;
        const block: StoredBlock = {
            id: '0x' + crypto.randomBytes(8).toString('hex').toUpperCase(),
            height: nextHeight,
            mode,
            keeper: this.state.keeperName,
            payload,
            created_at: new Date().toISOString()
        };
        this.state.blocks = [block, ...this.state.blocks].slice(0, 60);
        this.save(this.state);
        return block;
    }

    public executeTrade(currency: string, amount: number): { newBalance: number; block: StoredBlock } {
        const current = Number(this.state.balances[currency] ?? 0);
        if (current < amount) {
            throw new Error(`Insufficient ${currency} liquidity`);
        }
        const next = Number((current - amount).toFixed(8));
        this.state.balances[currency] = next;

        const txId = crypto.randomBytes(4).toString('hex').toUpperCase();
        this.state.history = [
            {
                id: txId,
                amt: amount,
                token: currency as AnyCurrencyCode,
                src: 'keeper' as const,
                timestamp: Date.now()
            },
            ...this.state.history
        ].slice(0, 50);

        const block = this.appendBlock(`${currency}_TRADE`, { event: 'FORGE_EXECUTION', amount, currency });
        this.save(this.state);
        return { newBalance: next, block };
    }

    public externalTransfer(
        currency: string,
        amount: number,
        direction: 'in' | 'out',
        method: string
    ): { newBalance: number; block: StoredBlock } {
        const current = Number(this.state.balances[currency] ?? 0);
        if (direction === 'out' && current < amount) {
            throw new Error(`Insufficient ${currency} balance`);
        }

        const next = direction === 'in'
            ? Number((current + amount).toFixed(8))
            : Number((current - amount).toFixed(8));

        this.state.balances[currency] = next;

        const txId = crypto.randomBytes(4).toString('hex').toUpperCase();
        const srcType: StoredTx['src'] = direction === 'in' ? 'network' : 'keeper';
        this.state.history = [
            {
                id: txId,
                amt: amount,
                token: currency as AnyCurrencyCode,
                src: srcType,
                timestamp: Date.now(),
                metadata: { method, direction }
            },
            ...this.state.history
        ].slice(0, 50);

        const block = this.appendBlock(direction === 'in' ? 'IMPORT_EVENT' : 'EXPORT_EVENT', {
            event: `EXTERNAL_${direction.toUpperCase()}`,
            amount,
            currency,
            method: method.toUpperCase()
        });
        this.save(this.state);
        return { newBalance: next, block };
    }

    public universalTransfer(params: {
        kind: UniversalTransferRecord['kind'];
        fromRail: string;
        toRail: string;
        fromCurrency: AnyCurrencyCode;
        toCurrency: AnyCurrencyCode;
        fromAmount: number;
        toAmount: number;
        rateUsed: number;
        feeUsd: number;
    }): { record: UniversalTransferRecord; balances: Record<string, number>; block: StoredBlock } {
        const { kind, fromRail, toRail, fromCurrency, toCurrency, fromAmount, toAmount, rateUsed, feeUsd } = params;

        const isFromVault = fromRail.startsWith('Sovereign Vault');
        const isToVault = toRail.startsWith('Sovereign Vault');

        if (isFromVault || kind === 'convert' || kind === 'offramp' || kind === 'transfer') {
            const currentFrom = Number(this.state.balances[fromCurrency] ?? 0);
            if (isFromVault && currentFrom < fromAmount) {
                throw new Error(`Insufficient ${fromCurrency} balance in Sovereign Vault`);
            }
            if (isFromVault || kind === 'convert') {
                this.state.balances[fromCurrency] = Number(Math.max(0, currentFrom - fromAmount).toFixed(8));
            }
        }

        if (isToVault || kind === 'convert' || kind === 'onramp') {
            const currentTo = Number(this.state.balances[toCurrency] ?? 0);
            this.state.balances[toCurrency] = Number((currentTo + toAmount).toFixed(8));
        }

        const record: UniversalTransferRecord = {
            id: 'TX-' + crypto.randomBytes(5).toString('hex').toUpperCase(),
            kind,
            fromRail,
            toRail,
            fromCurrency,
            toCurrency,
            fromAmount,
            toAmount,
            rateUsed,
            feeUsd,
            referenceId: 'PLX-' + crypto.randomBytes(4).toString('hex').toUpperCase(),
            status: 'settled',
            timestamp: Date.now()
        };

        this.state.transfers = [record, ...this.state.transfers].slice(0, 100);
        const srcType: StoredTx['src'] = kind === 'onramp' ? 'network' : 'keeper';
        this.state.history = [
            {
                id: record.referenceId,
                amt: toAmount,
                token: toCurrency,
                src: srcType,
                timestamp: record.timestamp,
                metadata: { fromRail, toRail, fromCurrency, fromAmount }
            },
            ...this.state.history
        ].slice(0, 50);

        const block = this.appendBlock(`${toCurrency}_SETTLEMENT`, {
            kind,
            fromRail,
            toRail,
            fromCurrency,
            toCurrency,
            fromAmount,
            toAmount,
            referenceId: record.referenceId
        });

        this.save(this.state);
        return { record, balances: this.state.balances, block };
    }

    public linkExternalAccount(account: Omit<LinkedExternalAccount, 'id' | 'connectedAt'>): LinkedExternalAccount {
        const entry: LinkedExternalAccount = {
            ...account,
            id: 'link-' + crypto.randomBytes(4).toString('hex'),
            connectedAt: new Date().toISOString()
        };
        this.state.linkedAccounts = [entry, ...this.state.linkedAccounts].slice(0, 50);
        this.appendBlock('RAIL_LINKED', {
            kind: entry.kind,
            provider: entry.providerName,
            rail: entry.networkOrRail
        });
        this.save(this.state);
        return entry;
    }

    public unlinkExternalAccount(id: string): boolean {
        const before = this.state.linkedAccounts.length;
        this.state.linkedAccounts = this.state.linkedAccounts.filter((a) => a.id !== id);
        if (this.state.linkedAccounts.length !== before) {
            this.save(this.state);
            return true;
        }
        return false;
    }

    public setPlayWaiver(waived: boolean): PlayWaiverStatus {
        this.state.playWaiver = {
            ...this.state.playWaiver,
            waived,
            acknowledgedAt: new Date().toISOString()
        };
        this.appendBlock('COMPLIANCE_WAIVER', {
            waived,
            distributionMode: this.state.playWaiver.distributionMode,
            waiverId: this.state.playWaiver.waiverId
        });
        this.save(this.state);
        return this.state.playWaiver;
    }

    public createCustomToken(params: {
        name: string;
        symbol: string;
        supply: number;
        decimals: number;
        unitValueUsd: number;
        superPowers: string[];
    }): CustomToken {
        const hash = crypto
            .createHash('sha256')
            .update(`${params.symbol}:${params.name}:${Date.now()}`)
            .digest('hex');

        const token: CustomToken = {
            id: 'tok-' + crypto.randomBytes(4).toString('hex'),
            symbol: params.symbol.toUpperCase(),
            name: params.name,
            contractAddress: '0x' + hash.slice(0, 40),
            supply: params.supply,
            decimals: params.decimals,
            unitValueUsd: params.unitValueUsd,
            mutationLevel: 1,
            mutationClass: 'Genesis',
            superPowers: params.superPowers,
            attributes: {
                throughputTps: 25000,
                cryptoHardness: 84.0,
                liquidityVelocity: 78.5,
                stabilityIndex: 82.0,
                gasReductionPct: 85.0,
                finalityMs: 45
            },
            chamberMinedTotal: 0,
            chamberHashesComputed: 0,
            chamberDifficulty: 2,
            injectedNsRecordIds: [],
            createdAt: new Date().toISOString()
        };

        this.state.customTokens = [token, ...this.state.customTokens];
        this.state.balances[token.symbol] = (this.state.balances[token.symbol] ?? 0) + params.supply;
        this.appendBlock('TOKEN_CREATED', {
            symbol: token.symbol,
            contractAddress: token.contractAddress,
            supply: token.supply
        });
        this.save(this.state);
        return token;
    }

    public mutateCustomToken(params: {
        tokenId: string;
        superPowers?: string[];
        gasReductionDelta?: number;
        tpsBoost?: number;
        hardnessBoost?: number;
        stabilityBoost?: number;
        upgradeMutation?: boolean;
    }): CustomToken {
        const idx = this.state.customTokens.findIndex((t) => t.id === params.tokenId);
        if (idx === -1) throw new Error('Token not found');
        const tok = this.state.customTokens[idx];

        const classes: CustomToken['mutationClass'][] = ['Genesis', 'Quantum', 'Sovereign', 'Hyperion', 'Decillion'];
        const nextLevel = params.upgradeMutation ? Math.min(5, tok.mutationLevel + 1) : tok.mutationLevel;
        const nextClass = classes[Math.min(classes.length - 1, nextLevel - 1)];

        const updated: CustomToken = {
            ...tok,
            mutationLevel: nextLevel,
            mutationClass: nextClass,
            superPowers: params.superPowers ?? tok.superPowers,
            unitValueUsd: Number((tok.unitValueUsd * (params.upgradeMutation ? 1.18 : 1.04)).toFixed(4)),
            attributes: {
                throughputTps: Math.round(tok.attributes.throughputTps + (params.tpsBoost ?? 12500)),
                cryptoHardness: Math.min(99.9, Number((tok.attributes.cryptoHardness + (params.hardnessBoost ?? 2.4)).toFixed(1))),
                liquidityVelocity: Math.min(99.9, Number((tok.attributes.liquidityVelocity + 3.2).toFixed(1))),
                stabilityIndex: Math.min(99.9, Number((tok.attributes.stabilityIndex + (params.stabilityBoost ?? 2.8)).toFixed(1))),
                gasReductionPct: Math.min(99.99, Number((tok.attributes.gasReductionPct + (params.gasReductionDelta ?? 1.5)).toFixed(2))),
                finalityMs: Math.max(1, Math.round(tok.attributes.finalityMs * 0.85))
            }
        };

        this.state.customTokens[idx] = updated;
        this.appendBlock('TOKEN_MUTATED', {
            symbol: updated.symbol,
            mutationClass: updated.mutationClass,
            newUnitValueUsd: updated.unitValueUsd
        });
        this.save(this.state);
        return updated;
    }

    public mineInsideTokenChamber(params: {
        tokenId: string;
        hashesComputed: number;
        validNonceHash: string;
        rewardTokens: number;
        valueGainUsd: number;
    }): CustomToken {
        const idx = this.state.customTokens.findIndex((t) => t.id === params.tokenId);
        if (idx === -1) throw new Error('Token not found');
        const tok = this.state.customTokens[idx];

        const updated: CustomToken = {
            ...tok,
            chamberMinedTotal: Number((tok.chamberMinedTotal + params.rewardTokens).toFixed(6)),
            chamberHashesComputed: tok.chamberHashesComputed + params.hashesComputed,
            unitValueUsd: Number((tok.unitValueUsd + params.valueGainUsd).toFixed(4)),
            attributes: {
                ...tok.attributes,
                cryptoHardness: Math.min(99.9, Number((tok.attributes.cryptoHardness + 0.1).toFixed(1)))
            }
        };

        this.state.customTokens[idx] = updated;
        this.state.balances[updated.symbol] = Number(((this.state.balances[updated.symbol] ?? 0) + params.rewardTokens).toFixed(6));
        this.appendBlock('CHAMBER_MINE_PROOF', {
            symbol: updated.symbol,
            nonceHash: params.validNonceHash.slice(0, 18),
            rewardTokens: params.rewardTokens,
            newValueUsd: updated.unitValueUsd
        });
        this.save(this.state);
        return updated;
    }

    public addDnsNsRecord(params: {
        zone: string;
        nameserver: string;
        ttl: number;
        dnssec: boolean;
        expirationDisabled: boolean;
        resolvedIps: string[];
        verified: boolean;
    }): DnsNsRecord {
        const rec: DnsNsRecord = {
            id: 'ns-' + crypto.randomBytes(4).toString('hex'),
            zone: params.zone,
            nameserver: params.nameserver,
            ttl: params.ttl,
            dnssec: params.dnssec,
            expirationDisabled: params.expirationDisabled,
            expiresAt: params.expirationDisabled ? null : new Date(Date.now() + 365 * 86400 * 1000).toISOString(),
            resolvedIps: params.resolvedIps,
            verified: params.verified,
            stabilityBonusPct: params.verified ? 14.5 : 8.5,
            injectedTokenIds: [],
            createdAt: new Date().toISOString()
        };

        this.state.dnsRecords = [rec, ...this.state.dnsRecords];
        this.appendBlock('DNS_NS_CAPSULE', {
            zone: rec.zone,
            nameserver: rec.nameserver,
            expirationDisabled: rec.expirationDisabled
        });
        this.save(this.state);
        return rec;
    }

    public toggleDnsExpiration(recordId: string, expirationDisabled: boolean): DnsNsRecord {
        const idx = this.state.dnsRecords.findIndex((r) => r.id === recordId);
        if (idx === -1) throw new Error('NS Record not found');
        const current = this.state.dnsRecords[idx];
        const updated: DnsNsRecord = {
            ...current,
            expirationDisabled,
            expiresAt: expirationDisabled ? null : new Date(Date.now() + 365 * 86400 * 1000).toISOString(),
            stabilityBonusPct: expirationDisabled ? Number((current.stabilityBonusPct + 3.5).toFixed(1)) : current.stabilityBonusPct
        };
        this.state.dnsRecords[idx] = updated;
        this.appendBlock('DNS_EXPIRY_LOCK', {
            nameserver: updated.nameserver,
            expirationDisabled
        });
        this.save(this.state);
        return updated;
    }

    public injectDnsIntoToken(recordId: string, tokenId: string, injectionBoostPct: number): {
        record: DnsNsRecord;
        token: CustomToken;
    } {
        const rIdx = this.state.dnsRecords.findIndex((r) => r.id === recordId);
        const tIdx = this.state.customTokens.findIndex((t) => t.id === tokenId);
        if (rIdx === -1) throw new Error('NS Record not found');
        if (tIdx === -1) throw new Error('Target token not found');

        const rec = this.state.dnsRecords[rIdx];
        const tok = this.state.customTokens[tIdx];

        const nextRec: DnsNsRecord = {
            ...rec,
            injectedTokenIds: rec.injectedTokenIds.includes(tokenId) ? rec.injectedTokenIds : [...rec.injectedTokenIds, tokenId]
        };

        const multiplier = 1 + Math.max(1, Math.min(50, injectionBoostPct)) / 100;
        const nextTok: CustomToken = {
            ...tok,
            unitValueUsd: Number((tok.unitValueUsd * multiplier).toFixed(4)),
            injectedNsRecordIds: tok.injectedNsRecordIds.includes(recordId)
                ? tok.injectedNsRecordIds
                : [...tok.injectedNsRecordIds, recordId],
            superPowers: tok.superPowers.includes('Perpetual NS Anchor')
                ? tok.superPowers
                : [...tok.superPowers, 'Perpetual NS Anchor'],
            attributes: {
                ...tok.attributes,
                stabilityIndex: Math.min(99.9, Number((tok.attributes.stabilityIndex + 4.2).toFixed(1))),
                cryptoHardness: Math.min(99.9, Number((tok.attributes.cryptoHardness + 2.5).toFixed(1))),
                liquidityVelocity: Math.min(99.9, Number((tok.attributes.liquidityVelocity + 3.0).toFixed(1)))
            }
        };

        this.state.dnsRecords[rIdx] = nextRec;
        this.state.customTokens[tIdx] = nextTok;
        this.appendBlock('DNS_TOKEN_INJECTION', {
            nameserver: nextRec.nameserver,
            targetToken: nextTok.symbol,
            newValueUsd: nextTok.unitValueUsd,
            stabilityIndex: nextTok.attributes.stabilityIndex
        });
        this.save(this.state);
        return { record: nextRec, token: nextTok };
    }

    public getNitroShieldState(): NitroShieldState {
        return this.state.nitroShield;
    }

    private computeShieldHeaders(shield: NitroShieldState): string[] {
        if (!shield.enabled) {
            return ['X-Content-Type-Options: nosniff', 'Referrer-Policy: strict-origin-when-cross-origin'];
        }
        const headers: string[] = [];
        const headerArmor = shield.modules.find((m) => m.id === 'header_armor');
        const originCloak = shield.modules.find((m) => m.id === 'origin_cloak');
        if (headerArmor?.enabled) {
            headers.push(
                'X-Content-Type-Options: nosniff',
                'Permissions-Policy: camera=(), microphone=(), geolocation=(), payment=()',
                'Cross-Origin-Opener-Policy: same-origin-allow-popups',
                'Content-Security-Policy (Iframe & Auth Popup Safe)',
                'X-Plexus-Nitro-Shield: ACTIVE'
            );
        }
        headers.push(
            originCloak && originCloak.unlockStage <= shield.evolutionStage && originCloak.enabled
                ? 'Referrer-Policy: no-referrer'
                : 'Referrer-Policy: strict-origin-when-cross-origin'
        );
        return headers;
    }

    public toggleNitroShield(enabled: boolean): NitroShieldState {
        const now = new Date().toISOString();
        const sig = computeTunnelSignature(`TOGGLE:${enabled}:${now}:${crypto.randomBytes(6).toString('hex')}`);
        const evt: FirewallEvent = {
            id: 'evt-' + crypto.randomBytes(4).toString('hex'),
            timestamp: now,
            action: 'SHIELD_EVENT',
            method: 'SWITCH',
            path: '/api/*',
            ruleMatched: enabled
                ? `Nitro VPN Firewall ACTIVATED (Stage ${this.state.nitroShield.evolutionStage})`
                : 'Nitro VPN Firewall STANDBY (Exposed)',
            clientIpMasked: 'keeper-console',
            moduleId: 'header_armor'
        };

        const next: NitroShieldState = {
            ...this.state.nitroShield,
            enabled,
            nitroChargePct: enabled ? Math.max(85, this.state.nitroShield.nitroChargePct) : this.state.nitroShield.nitroChargePct,
            tunnelSignature: sig,
            recentEvents: [evt, ...this.state.nitroShield.recentEvents].slice(0, 40),
            lastUpdatedAt: now
        };
        next.activeHeaders = this.computeShieldHeaders(next);
        this.state.nitroShield = next;

        this.appendBlock(enabled ? 'NITRO_SHIELD_ON' : 'NITRO_SHIELD_OFF', {
            enabled,
            stage: next.evolutionStage,
            signature: sig.slice(0, 16)
        });
        this.save(this.state);
        return this.state.nitroShield;
    }

    public evolveNitroShield(targetStage?: ShieldEvolutionStage): {
        shield: NitroShieldState;
        balances: Record<string, number>;
    } {
        const current = this.state.nitroShield;
        const nextStage = (targetStage ?? Math.min(5, current.evolutionStage + 1)) as ShieldEvolutionStage;
        if (nextStage <= current.evolutionStage) {
            throw new Error(`Shield is already at Stage ${current.evolutionStage}`);
        }
        if (nextStage > current.evolutionStage + 1) {
            throw new Error(`Must evolve sequentially from Stage ${current.evolutionStage} to Stage ${current.evolutionStage + 1}`);
        }

        const stageCosts: Record<ShieldEvolutionStage, number> = {
            1: 0,
            2: 2500,
            3: 7500,
            4: 18000,
            5: 45000
        };
        const cost = stageCosts[nextStage];
        const currentPdx = Number(this.state.balances.PDX ?? 0);
        if (currentPdx < cost) {
            throw new Error(`Insufficient PDX balance (${cost.toLocaleString()} PDX required)`);
        }

        this.state.balances.PDX = Number((currentPdx - cost).toFixed(4));
        const now = new Date().toISOString();
        const sig = computeTunnelSignature(`EVOLVE:${nextStage}:${now}:${crypto.randomBytes(6).toString('hex')}`);

        const nextModules = current.modules.map((mod) =>
            mod.unlockStage <= nextStage ? { ...mod, enabled: true } : mod
        );

        const stageNames: Record<ShieldEvolutionStage, string> = {
            1: 'Spark Pip',
            2: 'Prism Sprout',
            3: 'Nitro Kit',
            4: 'Aegis Fox',
            5: 'Decillion Seraph'
        };

        const evt: FirewallEvent = {
            id: 'evt-' + crypto.randomBytes(4).toString('hex'),
            timestamp: now,
            action: 'SHIELD_EVENT',
            method: 'EVOLVE',
            path: '/api/shield/evolve',
            ruleMatched: `Shield Evolved -> Stage ${nextStage} (${stageNames[nextStage]})`,
            clientIpMasked: 'keeper-console',
            moduleId: nextStage === 2 ? 'rate_damper' : nextStage === 3 ? 'doh_tunnel' : nextStage >= 4 ? 'origin_cloak' : 'header_armor'
        };

        const nextShield: NitroShieldState = {
            ...current,
            enabled: true,
            evolutionStage: nextStage,
            nitroChargePct: 100,
            pdxInvested: current.pdxInvested + cost,
            tunnelSignature: sig,
            modules: nextModules,
            recentEvents: [evt, ...current.recentEvents].slice(0, 40),
            lastUpdatedAt: now
        };
        nextShield.activeHeaders = this.computeShieldHeaders(nextShield);
        this.state.nitroShield = nextShield;

        this.appendBlock('NITRO_SHIELD_EVOLVED', {
            stage: nextStage,
            form: stageNames[nextStage],
            pdxSpent: cost
        });
        this.save(this.state);
        return { shield: this.state.nitroShield, balances: this.state.balances };
    }

    public toggleShieldModule(moduleId: ShieldModuleId, moduleEnabled: boolean): NitroShieldState {
        const current = this.state.nitroShield;
        const target = current.modules.find((m) => m.id === moduleId);
        if (!target) throw new Error('Shield module not found');
        if (target.unlockStage > current.evolutionStage) {
            throw new Error(`Requires Shield Evolution Stage ${target.unlockStage} to unlock`);
        }

        const now = new Date().toISOString();
        const nextModules = current.modules.map((m) =>
            m.id === moduleId ? { ...m, enabled: moduleEnabled } : m
        );
        const evt: FirewallEvent = {
            id: 'evt-' + crypto.randomBytes(4).toString('hex'),
            timestamp: now,
            action: 'SHIELD_EVENT',
            method: 'MODULE',
            path: `/shield/${moduleId}`,
            ruleMatched: `${target.cuteAlias} ${moduleEnabled ? 'ARMED' : 'PAUSED'}`,
            clientIpMasked: 'keeper-console',
            moduleId
        };

        const nextShield: NitroShieldState = {
            ...current,
            modules: nextModules,
            recentEvents: [evt, ...current.recentEvents].slice(0, 40),
            lastUpdatedAt: now
        };
        nextShield.activeHeaders = this.computeShieldHeaders(nextShield);
        this.state.nitroShield = nextShield;
        this.save(this.state);
        return this.state.nitroShield;
    }

    public rechargeNitroShield(): { shield: NitroShieldState; balances: Record<string, number> } {
        const cost = 250;
        const currentPdx = Number(this.state.balances.PDX ?? 0);
        if (currentPdx < cost) {
            throw new Error('Need 250 PDX to supercharge Nitro Core');
        }
        this.state.balances.PDX = Number((currentPdx - cost).toFixed(4));
        const now = new Date().toISOString();
        const sig = computeTunnelSignature(`RECHARGE:${now}:${crypto.randomBytes(6).toString('hex')}`);

        const evt: FirewallEvent = {
            id: 'evt-' + crypto.randomBytes(4).toString('hex'),
            timestamp: now,
            action: 'SHIELD_EVENT',
            method: 'NITRO',
            path: '/api/shield/recharge',
            ruleMatched: 'Nitro Plasma Surge -> 100% Overdrive + Key Rotated',
            clientIpMasked: 'keeper-console',
            moduleId: 'header_armor'
        };

        this.state.nitroShield = {
            ...this.state.nitroShield,
            nitroChargePct: 100,
            pdxInvested: this.state.nitroShield.pdxInvested + cost,
            tunnelSignature: sig,
            recentEvents: [evt, ...this.state.nitroShield.recentEvents].slice(0, 40),
            lastUpdatedAt: now
        };
        this.save(this.state);
        return { shield: this.state.nitroShield, balances: this.state.balances };
    }

    public recordFirewallInspection(params: {
        blocked: boolean;
        throttled?: boolean;
        method: string;
        path: string;
        ruleMatched: string;
        clientIpMasked: string;
        moduleId: ShieldModuleId;
    }): void {
        const current = this.state.nitroShield;
        const now = new Date().toISOString();
        const nextInspected = current.inspectedCount + 1;
        const nextBlocked = params.blocked || params.throttled ? current.blockedCount + 1 : current.blockedCount;

        const nextModules = params.blocked || params.throttled
            ? current.modules.map((m) =>
                m.id === params.moduleId ? { ...m, blockedCount: m.blockedCount + 1 } : m
            )
            : current.modules;

        let nextEvents = current.recentEvents;
        if (params.blocked || params.throttled) {
            const evt: FirewallEvent = {
                id: 'evt-' + crypto.randomBytes(4).toString('hex'),
                timestamp: now,
                action: params.throttled ? 'THROTTLED' : 'BLOCKED',
                method: params.method,
                path: params.path.slice(0, 120),
                ruleMatched: params.ruleMatched,
                clientIpMasked: params.clientIpMasked,
                moduleId: params.moduleId
            };
            nextEvents = [evt, ...current.recentEvents].slice(0, 40);
        }

        this.state.nitroShield = {
            ...current,
            inspectedCount: nextInspected,
            blockedCount: nextBlocked,
            modules: nextModules,
            recentEvents: nextEvents,
            lastUpdatedAt: now
        };

        // Persist immediately on blocked events or every 25 inspected packets
        if (params.blocked || params.throttled || nextInspected % 25 === 0) {
            this.save(this.state);
        }
    }

    public recordBase44Payment(params: {
        payment: Base44BridgePayment;
        debitVault: boolean;
    }): { payment: Base44BridgePayment; balances: Record<string, number>; block: StoredBlock } {
        const { payment, debitVault } = params;
        if (debitVault) {
            const current = Number(this.state.balances[payment.currency] ?? 0);
            if (current < payment.amount) {
                throw new Error(`Insufficient ${payment.currency} liquidity in Sovereign Vault`);
            }
            this.state.balances[payment.currency] = Number((current - payment.amount).toFixed(8));
        }

        this.state.base44Payments = [payment, ...this.state.base44Payments].slice(0, 60);
        this.state.history = [
            {
                id: payment.id,
                amt: payment.amount,
                token: payment.currency,
                src: 'keeper' as const,
                timestamp: Date.now(),
                metadata: {
                    target: payment.targetAppUrl,
                    operationType: payment.operationType,
                    fromRail: payment.fromRail
                }
            },
            ...this.state.history
        ].slice(0, 50);

        const block = this.appendBlock('BASE44_FIAT_BRIDGE', {
            paymentId: payment.id,
            targetAppUrl: payment.targetAppUrl,
            currency: payment.currency,
            amount: payment.amount,
            usdEquivalent: payment.usdEquivalent,
            shrincsProofPrefix: payment.shrincsProofHash.slice(0, 20)
        });
        this.save(this.state);
        return { payment, balances: this.state.balances, block };
    }

    public recordAlgoFlowRun(run: AlgoFlowRunRecord): { run: AlgoFlowRunRecord; block: StoredBlock } {
        this.state.algoFlowRuns = [run, ...this.state.algoFlowRuns].slice(0, 50);
        const block = this.appendBlock('ALGOFLOW_KERNEL', {
            runId: run.id,
            workflowName: run.workflowName,
            einsteinEnergyJoules: run.einsteinEnergyJoules,
            binaryCoordDigest: run.binaryCoordDigest.slice(0, 18)
        });
        this.save(this.state);
        return { run, block };
    }
}

export const plexusStore = new PlexusStore();
