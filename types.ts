
export type EmotionType = 'resolve' | 'rage' | 'triumph';
export type TokenType = 'BTC' | 'ETH' | 'USDC' | 'PDX';

export interface TransactionNode {
    id: string;
    amt: number;
    usdValue: number; // Real money equivalent
    src: 'keeper' | 'echo' | 'network' | 'bot';
    token: TokenType;
    x: number;
    y: number;
    speed: number;
    timestamp: number;
}

export interface Block {
    index: number;
    hash: string;
    prev: string;
    txs: TransactionNode[];
    time: string;
    emotion: EmotionType;
}

export interface Applet {
    name: string;
    description: string;
    lastAccessTime: string;
    firstAccessTime: string;
    source: {
        drive?: { resourceId: string; revisionId: string };
        sourceType?: string;
        bundled?: { id: string };
    };
}

export interface TerminalLog {
    id: string;
    timestamp: string;
    message: string;
    type: 'info' | 'success' | 'warning' | 'error';
}

export interface TokenArmor {
    token: TokenType;
    armorName: string;
    archetype: string;
    tier: number;
    securityRating: number; // e.g. 84.5%
    encryptionStandard: string; // e.g. "Kyber-1024 Quantum Lattice"
    deflectionRatio: number; // e.g. 96.2%
    kineticFirewall: string; // e.g. "Anti-MEV Re-entrancy Dampener"
    integrityStatus: number; // e.g. 100%
    equipped: boolean;
    lastUpgradedBlock?: number;
    auraColor: string;
    description: string;
}

export interface EvolutionStatBoosts {
    hashVelocity?: string;
    yieldBoost?: string;
    defenseRating?: string;
    mevDampening?: string;
}

export interface EvolutionAppearanceEffect {
    name: string;
    type: 'corona' | 'orbitals' | 'shroud' | 'ascendant' | 'chroma';
    color?: string;
}

export interface EvolutionNode {
    id: string;
    name: string;
    branch: 'stats' | 'appearance' | 'hybrid' | 'apex';
    tier: number;
    costPDX: number;
    description: string;
    statBoosts?: EvolutionStatBoosts;
    appearanceEffect?: EvolutionAppearanceEffect;
    prerequisites: string[];
    position: { x: number; y: number };
}

export interface TokenEvolutionState {
    token: TokenType;
    unlockedNodeIds: string[];
    activeAppearance: {
        corona: boolean;
        orbitals: boolean;
        shroud: boolean;
        ascendant: boolean;
        auraColor: string;
    };
    stats: {
        hashMultiplier: number;
        yieldBoostPercent: number;
        defenseRating: number;
        evolutionTier: number;
    };
    totalPdxSpent: number;
}

export interface SystemState {
    mempool: TransactionNode[];
    chain: Block[];
    height: number;
    token: TokenType;
    emotion: EmotionType;
    balances: Record<TokenType, number>;
    rates: Record<TokenType, number>; // Live exchange rates
    history: TransactionNode[];
    logs: TerminalLog[];
    autoPilot: boolean;
    armors: Record<TokenType, TokenArmor>;
    evolutions: Record<TokenType, TokenEvolutionState>;
}

export type CryptoCurrencyCode =
    | 'BTC' | 'ETH' | 'SOL' | 'BNB' | 'USDC' | 'USDT' | 'XRP'
    | 'ADA' | 'AVAX' | 'DOT' | 'MATIC' | 'LINK' | 'LTC' | 'TRX' | 'DOGE' | 'TON' | 'SUI' | 'PDX';

export type FiatCurrencyCode =
    | 'USD' | 'EUR' | 'GBP' | 'JPY' | 'CAD' | 'AUD' | 'CHF' | 'CNY'
    | 'INR' | 'BRL' | 'MXN' | 'SGD' | 'AED' | 'NGN' | 'KRW' | 'ZAR';

export type AnyCurrencyCode = CryptoCurrencyCode | FiatCurrencyCode;

export interface LiveMarketAsset {
    symbol: CryptoCurrencyCode;
    name: string;
    priceUsd: number;
    change24h: number;
    volume24hUsd: number;
    source: 'live' | 'cached';
}

export interface LiveNetworkProbe {
    id: string;
    name: string;
    symbol: string;
    chainId?: number | string;
    status: 'online' | 'degraded' | 'offline';
    blockHeight: number | string;
    latencyMs: number;
    rpcUrl: string;
    explorerUrl: string;
    checkedAt: string;
}

export interface WalletProviderEntry {
    id: string;
    letter: string;
    name: string;
    custody: 'Software' | 'Hardware' | 'Institutional' | 'Multi-Sig';
    networks: string[];
    url: string;
    description: string;
}

export interface NetworkDirectoryEntry {
    id: string;
    name: string;
    symbol: string;
    category: 'Layer 1' | 'Layer 2' | 'Bitcoin & UTXO' | 'Privacy' | 'Enterprise & Mesh';
    chainId: string;
    consensus: string;
    rpcUrl: string;
    explorerUrl: string;
    bridgeUrl: string;
}

export interface BankRailEntry {
    id: string;
    name: string;
    type: 'Global Bank' | 'Clearing Rail' | 'Neobank & Treasury';
    region: string;
    currencies: FiatCurrencyCode[];
    settlementSpeed: string;
    routingSchema: string;
    url: string;
    description: string;
}

export interface PrepaidProviderEntry {
    id: string;
    name: string;
    network: 'Visa' | 'Mastercard' | 'Amex' | 'Discover' | 'Multi-Network';
    currencies: AnyCurrencyCode[];
    settlementSpeed: string;
    url: string;
    description: string;
}

export interface ElementalLinkEntry {
    id: string;
    name: string;
    category: 'Crypto Exchange' | 'DeFi & Liquidity' | 'Fiat On-Ramp' | 'Explorer & Data' | 'Security & Oracle';
    url: string;
    currencies: string;
    description: string;
}

export interface LinkedExternalAccount {
    id: string;
    kind: 'wallet' | 'bank' | 'prepaid';
    providerName: string;
    label: string;
    networkOrRail: string;
    identifierMasked: string;
    currency: AnyCurrencyCode;
    connectedAt: string;
}

export interface UniversalTransferRecord {
    id: string;
    kind: 'transfer' | 'convert' | 'onramp' | 'offramp';
    fromRail: string;
    toRail: string;
    fromCurrency: AnyCurrencyCode;
    toCurrency: AnyCurrencyCode;
    fromAmount: number;
    toAmount: number;
    rateUsed: number;
    feeUsd: number;
    referenceId: string;
    status: 'settled' | 'broadcast';
    timestamp: number;
}

export interface PlayWaiverStatus {
    waived: boolean;
    distributionMode: 'OPEN_WEB_DIRECT';
    waiverId: string;
    acknowledgedAt: string;
    exemptions: string[];
}

export interface TokenAttributes {
    throughputTps: number;
    cryptoHardness: number;
    liquidityVelocity: number;
    stabilityIndex: number;
    gasReductionPct: number;
    finalityMs: number;
}

export interface CustomToken {
    id: string;
    symbol: string;
    name: string;
    contractAddress: string;
    supply: number;
    decimals: number;
    unitValueUsd: number;
    mutationLevel: number;
    mutationClass: 'Genesis' | 'Quantum' | 'Sovereign' | 'Hyperion' | 'Decillion';
    superPowers: string[];
    attributes: TokenAttributes;
    chamberMinedTotal: number;
    chamberHashesComputed: number;
    chamberDifficulty: number;
    injectedNsRecordIds: string[];
    createdAt: string;
}

export interface DnsNsRecord {
    id: string;
    zone: string;
    nameserver: string;
    ttl: number;
    dnssec: boolean;
    expirationDisabled: boolean;
    expiresAt: string | null;
    resolvedIps: string[];
    verified: boolean;
    stabilityBonusPct: number;
    injectedTokenIds: string[];
    createdAt: string;
}

export interface HardwareTelemetry {
    hostname: string;
    platform: string;
    arch: string;
    nodeVersion: string;
    uptimeSeconds: number;
    cpu: {
        model: string;
        cores: number;
        loadAvg: number[];
    };
    ram: {
        totalBytes: number;
        freeBytes: number;
        usedBytes: number;
        processRssBytes: number;
    };
    drives: {
        mount: string;
        totalBytes: number;
        freeBytes: number;
        usedBytes: number;
    }[];
    timestamp: string;
}

export interface SystemSettings {
    audioEnabled: boolean;
    pollIntervalMs: number;
    chamberThreads: number;
    advancedTelemetry: boolean;
    autoSyncUrlParams: boolean;
    renderQuality: 'standard' | 'ultra';
}

export type GovernanceRole = 'admin' | 'curator' | 'auditor' | 'viewer';
export type PermissionKey =
    | 'token:create'
    | 'token:auth'
    | 'form:write'
    | 'ip:certify'
    | 'role:manage'
    | 'artifact:mint';

export interface UserRoleAssignment {
    uid: string;
    displayName: string;
    role: GovernanceRole;
    permissions: PermissionKey[];
    updatedBy: string;
    createdAt: unknown;
    updatedAt: unknown;
}

export interface OriginFormRecord {
    id: string;
    title: string;
    category: 'Token Genesis Origin' | 'Cross-Rail Issuance' | 'Custody Assignment' | 'DNS Sovereign Anchor';
    tokenId: string;
    tokenSymbol: string;
    jurisdiction: string;
    inventorName: string;
    originNetwork: string;
    provenanceNotes: string;
    originSha256: string;
    status: 'submitted' | 'authorized' | 'revoked';
    autoPatentId: string;
    ownerUid: string;
    createdAt: unknown;
    updatedAt: unknown;
}

export interface TokenDatabaseRecord {
    id: string;
    symbol: string;
    name: string;
    contractAddress: string;
    supply: number;
    unitValueUsd: number;
    mutationClass: 'Genesis' | 'Quantum' | 'Sovereign' | 'Hyperion' | 'Decillion';
    authorizationStatus: 'pending' | 'authorized' | 'frozen';
    authorizedByUid: string;
    authorizedByName: string;
    latestOriginFormId: string;
    latestPatentId: string;
    ownerUid: string;
    createdAt: unknown;
    updatedAt: unknown;
}

export interface PatentIpRecord {
    id: string;
    filingNumber: string;
    title: string;
    ipClass: 'Utility Patent' | 'Cryptographic Protocol Patent' | 'Token Design & Trademark' | 'Trade Secret Artifact';
    claimSummary: string;
    inventorName: string;
    tokenId: string;
    tokenSymbol: string;
    originFormId: string;
    filingStatus: 'auto-recorded' | 'examining' | 'granted';
    contentSha256: string;
    ownerUid: string;
    createdAt: unknown;
    updatedAt: unknown;
}

export interface IpArtifactRecord {
    id: string;
    title: string;
    artifactType: 'Patent Filing Certificate' | 'Origin Deed' | 'Token Auth Seal' | 'Source Hash Proof';
    patentId: string;
    tokenId: string;
    tokenSymbol: string;
    artifactHash: string;
    metadata: Record<string, string | number | boolean>;
    ownerUid: string;
    createdAt: unknown;
}

export type ShieldEvolutionStage = 1 | 2 | 3 | 4 | 5;

export type ShieldModuleId =
    | 'header_armor'
    | 'payload_inspector'
    | 'rate_damper'
    | 'doh_tunnel'
    | 'origin_cloak';

export interface ShieldModuleItem {
    id: ShieldModuleId;
    name: string;
    cuteAlias: string;
    componentTarget: string;
    unlockStage: ShieldEvolutionStage;
    enabled: boolean;
    description: string;
    blockedCount: number;
}

export interface FirewallEvent {
    id: string;
    timestamp: string;
    action: 'BLOCKED' | 'PASSED' | 'THROTTLED' | 'SHIELD_EVENT';
    method: string;
    path: string;
    ruleMatched: string;
    clientIpMasked: string;
    moduleId: ShieldModuleId;
}

export interface NitroShieldState {
    enabled: boolean;
    evolutionStage: ShieldEvolutionStage;
    nitroChargePct: number;
    pdxInvested: number;
    tunnelSignature: string;
    activeHeaders: string[];
    inspectedCount: number;
    blockedCount: number;
    modules: ShieldModuleItem[];
    recentEvents: FirewallEvent[];
    lastUpdatedAt: string;
}

export interface BinaryCoordinatePoint {
    x: number;
    y: number;
    z: number;
    t: number;
    bitsX: string;
    bitsY: string;
    bitsZ: string;
    bitsT: string;
}

export interface ArchwaveCipherPackage {
    version: 'ASTROTH-ARCHWAVE-V1';
    algorithm: 'AES-256-GCM + PBKDF2-SHA512 + SHRINCS-548B';
    kdfIterations: number;
    saltHex: string;
    ivHex: string;
    authTagHex: string;
    ciphertextBase64: string;
    shrincsSignatureHex: string;
    bip360MerkleRoot: string;
    binaryCoordinatePoint: BinaryCoordinatePoint;
    createdAt: string;
}

export interface Base44BridgePayment {
    id: string;
    targetAppUrl: string;
    operationType: 'FIAT_CHECKOUT' | 'CRYPTO_SETTLEMENT' | 'TREASURY_SYNC' | 'ALGOFLOW_EXECUTION';
    fromRail: string;
    currency: AnyCurrencyCode;
    amount: number;
    usdEquivalent: number;
    shrincsProofHash: string;
    bip360MerkleRoot: string;
    binaryPointLabel: string;
    remoteStatus: 'dispatched' | 'settled_local_receipt';
    remoteHttpStatus: number | null;
    checkoutDeepLink: string;
    timestamp: string;
}

export interface AlgoFlowRunRecord {
    id: string;
    workflowName: string;
    inputFormula: string;
    einsteinEnergyJoules: string;
    binaryCoordDigest: string;
    shrincsSignaturePrefix: string;
    paymentId?: string;
    timestamp: string;
}


