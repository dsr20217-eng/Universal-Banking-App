
import { EmotionType, TokenType } from './types';

export const COLORS: Record<EmotionType, string> = {
    resolve: '#00f3ff', // Cyan (Stable)
    rage: '#ff3838',    // Crimson (High Volatility)
    triumph: '#ffd700', // Gold (Success)
};

export const INITIAL_BALANCES: Record<TokenType, number> = {
    'BTC': 0.4502,
    'ETH': 12.5000,
    'USDC': 25400.00,
    'PDX': 1000000.00 // Native Protocol Token
};

export const INITIAL_RATES: Record<TokenType, number> = {
    'BTC': 64230.50,
    'ETH': 3450.25,
    'USDC': 1.00,
    'PDX': 0.15
};

export const TOKENS: TokenType[] = ['BTC', 'ETH', 'USDC', 'PDX'];

export const INITIAL_ARMORS: Record<TokenType, import('./types').TokenArmor> = {
    'BTC': {
        token: 'BTC',
        armorName: 'Aegis SHA-256 Citadel Carapace',
        archetype: 'Sovereign Heavy Bastion',
        tier: 3,
        securityRating: 94.8,
        encryptionStandard: 'Kyber-1024 Quantum Lattice',
        deflectionRatio: 97.4,
        kineticFirewall: 'Sub-Zero Proof-of-Work Grid',
        integrityStatus: 100,
        equipped: true,
        auraColor: '#f7931a',
        description: 'Hardened cryptographic outer carapace forged from immutable proof-of-work hash commitments, impervious to state-actor reorganizations.'
    },
    'ETH': {
        token: 'ETH',
        armorName: 'EVM Zero-Knowledge Mantle',
        archetype: 'ZK-Rollup Kinetic Veil',
        tier: 2,
        securityRating: 88.5,
        encryptionStandard: 'PlonKish Multi-Scalar Shroud',
        deflectionRatio: 94.2,
        kineticFirewall: 'Anti-MEV Flashloan Dampener',
        integrityStatus: 100,
        equipped: true,
        auraColor: '#627eea',
        description: 'Multi-layer zero-knowledge kinetic mesh neutralizing re-entrancy anomalies, sandwich vectors, and validator extraction.'
    },
    'PDX': {
        token: 'PDX',
        armorName: 'Decillion Hyper-Resonance Core',
        archetype: 'Decillion Class Bulwark',
        tier: 4,
        securityRating: 98.7,
        encryptionStandard: 'Quantum-Flux Resonant Matrix',
        deflectionRatio: 99.1,
        kineticFirewall: 'Neural Sybil Liquidity Shield',
        integrityStatus: 100,
        equipped: true,
        auraColor: '#c5b358',
        description: 'The crowning achievement of Plexus Decillion engineering: a self-healing cryptographic barrier tuned to protocol heartbeat frequencies.'
    },
    'USDC': {
        token: 'USDC',
        armorName: 'Vault-Anchored Titanium Hex-Mesh',
        archetype: 'Deterministic Reserve Armor',
        tier: 1,
        securityRating: 81.2,
        encryptionStandard: 'Attestation Cryptographic Seal',
        deflectionRatio: 88.0,
        kineticFirewall: 'Blacklist Isolation Interceptor',
        integrityStatus: 100,
        equipped: true,
        auraColor: '#2775ca',
        description: 'Institutional-grade cryptographic mesh guaranteeing reserve parity defense against cross-chain bridge slippage.'
    }
};

export const TOKEN_SYMBOLS: Record<TokenType, string> = {
    'BTC': '₿',
    'ETH': 'Ξ',
    'USDC': '$',
    'PDX': '◈'
};

export const TOKEN_THEMES: Record<TokenType, { primaryColor: string; secondaryColor: string; archetype: string; network: string }> = {
    'BTC': {
        primaryColor: '#f7931a',
        secondaryColor: '#ffd700',
        archetype: 'Sovereign Proof-of-Work Monolith',
        network: 'Bitcoin Mainnet Core'
    },
    'ETH': {
        primaryColor: '#627eea',
        secondaryColor: '#a855f7',
        archetype: 'EVM Zero-Knowledge Nexus',
        network: 'Ethereum Execution Layer'
    },
    'USDC': {
        primaryColor: '#2775ca',
        secondaryColor: '#00f3ff',
        archetype: 'Fiat-Collateralized Reserve Pillar',
        network: 'Circle Multi-Chain Wire'
    },
    'PDX': {
        primaryColor: '#c5b358',
        secondaryColor: '#10b981',
        archetype: 'Decillion Hyper-Resonance Core',
        network: 'Plexus Decillion Sovereign Mesh'
    }
};

export const EVOLUTION_NODES: import('./types').EvolutionNode[] = [
    {
        id: 'genesis_core',
        name: 'Genesis Sovereign Core',
        branch: 'apex',
        tier: 0,
        costPDX: 0,
        description: 'Base cryptographic archetype anchoring the token to the Plexus Decillion distributed ledger.',
        statBoosts: {
            hashVelocity: '1.0x Base',
            yieldBoost: '0% Staking Bonus',
            defenseRating: '75.0% Baseline'
        },
        appearanceEffect: {
            name: 'Native Cryptographic Core',
            type: 'corona'
        },
        prerequisites: [],
        position: { x: 80, y: 240 }
    },
    // --- STATS BRANCH ---
    {
        id: 's1_hash_overdrive',
        name: 'Quantum Hash Overdrive',
        branch: 'stats',
        tier: 1,
        costPDX: 2500,
        description: 'Overclocks transaction throughput and state verification speed via quantum-tunneling hash processors.',
        statBoosts: {
            hashVelocity: '+25% Block Speed',
            yieldBoost: '+12% Mining Yield'
        },
        prerequisites: ['genesis_core'],
        position: { x: 260, y: 110 }
    },
    {
        id: 's2_mev_dampener',
        name: 'Sub-Space MEV Deflector',
        branch: 'stats',
        tier: 2,
        costPDX: 7500,
        description: 'Neutralizes predatory sandwich attacks, flashbots extraction, and mempool front-running algorithms.',
        statBoosts: {
            defenseRating: '+18.5% Security',
            mevDampening: '88% Shield Absorption'
        },
        prerequisites: ['s1_hash_overdrive'],
        position: { x: 470, y: 80 }
    },
    {
        id: 's3_zk_proof_weave',
        name: 'Recursive ZK-Proof Weave',
        branch: 'stats',
        tier: 3,
        costPDX: 18000,
        description: 'Deep cryptographic polynomial folding compresses state verification to constant time, drastically boosting yields.',
        statBoosts: {
            yieldBoost: '+45% Staking APY',
            hashVelocity: '+50% Settlement Velocity'
        },
        prerequisites: ['s2_mev_dampener'],
        position: { x: 690, y: 80 }
    },
    {
        id: 's4_decillion_apex',
        name: 'Decillion Singularity Core',
        branch: 'stats',
        tier: 4,
        costPDX: 50000,
        description: 'Highest echelon of computational sovereignty. Multiplies token velocity and yield tenfold across decentralized networks.',
        statBoosts: {
            hashVelocity: '+100% Omni-Speed',
            yieldBoost: '+80% APY Booster',
            defenseRating: '+35.0% Hardened'
        },
        prerequisites: ['s3_zk_proof_weave'],
        position: { x: 890, y: 110 }
    },
    // --- APPEARANCE BRANCH ---
    {
        id: 'a1_prismatic_corona',
        name: 'Prismatic Radiant Corona',
        branch: 'appearance',
        tier: 1,
        costPDX: 2000,
        description: 'Manifests a multi-spectral high-frequency coronal photon flare radiating outward from the token sigil.',
        appearanceEffect: {
            name: 'Pulsating Prismatic Corona',
            type: 'corona'
        },
        prerequisites: ['genesis_core'],
        position: { x: 260, y: 370 }
    },
    {
        id: 'a2_orbital_satellites',
        name: 'Tri-Orbital Energy Glyphs',
        branch: 'appearance',
        tier: 2,
        costPDX: 6000,
        description: 'Binds three orbiting cryptographic polyhedra leaving luminescent particle trails around the central token orbit.',
        appearanceEffect: {
            name: '3x Quantum Satellite Drones',
            type: 'orbitals'
        },
        prerequisites: ['a1_prismatic_corona'],
        position: { x: 470, y: 400 }
    },
    {
        id: 'a3_hyper_shroud',
        name: 'Kinetic Lattice Tesseract',
        branch: 'appearance',
        tier: 3,
        costPDX: 15000,
        description: 'Encloses the token within dual-frequency counter-rotating geometric shields with runic cryptographic inscriptions.',
        appearanceEffect: {
            name: 'Tesseract Wireframe Lattice',
            type: 'shroud'
        },
        prerequisites: ['a2_orbital_satellites'],
        position: { x: 690, y: 400 }
    },
    {
        id: 'a4_celestial_ascendant',
        name: 'Celestial Ascendance Matrix',
        branch: 'appearance',
        tier: 4,
        costPDX: 45000,
        description: 'Transcendent visual manifestation: golden radiant solar flare, warp dimensional distortion, and cosmic particle vortex.',
        appearanceEffect: {
            name: 'God-Tier Celestial Halo',
            type: 'ascendant'
        },
        prerequisites: ['a3_hyper_shroud'],
        position: { x: 890, y: 370 }
    },
    // --- HYBRID & APEX SYNTHESIS ---
    {
        id: 'h1_flux_capacitor',
        name: 'Resonance Flux Capacitor',
        branch: 'hybrid',
        tier: 2,
        costPDX: 10000,
        description: 'Harmonizes raw computation with luminous visual energy, unlocking rhythmic audio-reactive pulse frequencies.',
        statBoosts: {
            hashVelocity: '+20% Frequency',
            yieldBoost: '+20% APY Bonus'
        },
        appearanceEffect: {
            name: 'Harmonic Audio Resonator',
            type: 'chroma'
        },
        prerequisites: ['s1_hash_overdrive', 'a1_prismatic_corona'],
        position: { x: 470, y: 240 }
    },
    {
        id: 'h2_omega_transmutation',
        name: 'Omega Transmutation God-Code',
        branch: 'apex',
        tier: 4,
        costPDX: 100000,
        description: 'The supreme culmination of cryptographic science and cosmic aesthetics: permanently transmutes token into a universal sovereign singularity.',
        statBoosts: {
            hashVelocity: '+150% Super-luminal',
            yieldBoost: '+120% APY Surge',
            defenseRating: '+50.0% Invulnerable'
        },
        appearanceEffect: {
            name: 'Omega Singularity Ascension',
            type: 'ascendant'
        },
        prerequisites: ['s4_decillion_apex', 'a4_celestial_ascendant', 'h1_flux_capacitor'],
        position: { x: 970, y: 240 }
    }
];

export const INITIAL_EVOLUTIONS: Record<TokenType, import('./types').TokenEvolutionState> = {
    'BTC': {
        token: 'BTC',
        unlockedNodeIds: ['genesis_core'],
        activeAppearance: {
            corona: true,
            orbitals: false,
            shroud: false,
            ascendant: false,
            auraColor: '#f7931a'
        },
        stats: {
            hashMultiplier: 1.0,
            yieldBoostPercent: 0,
            defenseRating: 75.0,
            evolutionTier: 0
        },
        totalPdxSpent: 0
    },
    'ETH': {
        token: 'ETH',
        unlockedNodeIds: ['genesis_core'],
        activeAppearance: {
            corona: true,
            orbitals: false,
            shroud: false,
            ascendant: false,
            auraColor: '#627eea'
        },
        stats: {
            hashMultiplier: 1.0,
            yieldBoostPercent: 0,
            defenseRating: 75.0,
            evolutionTier: 0
        },
        totalPdxSpent: 0
    },
    'USDC': {
        token: 'USDC',
        unlockedNodeIds: ['genesis_core'],
        activeAppearance: {
            corona: true,
            orbitals: false,
            shroud: false,
            ascendant: false,
            auraColor: '#2775ca'
        },
        stats: {
            hashMultiplier: 1.0,
            yieldBoostPercent: 0,
            defenseRating: 75.0,
            evolutionTier: 0
        },
        totalPdxSpent: 0
    },
    'PDX': {
        token: 'PDX',
        unlockedNodeIds: ['genesis_core'],
        activeAppearance: {
            corona: true,
            orbitals: false,
            shroud: false,
            ascendant: false,
            auraColor: '#c5b358'
        },
        stats: {
            hashMultiplier: 1.0,
            yieldBoostPercent: 0,
            defenseRating: 75.0,
            evolutionTier: 0
        },
        totalPdxSpent: 0
    }
};

