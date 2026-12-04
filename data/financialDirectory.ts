import type {
    WalletProviderEntry,
    NetworkDirectoryEntry,
    BankRailEntry,
    PrepaidProviderEntry,
    ElementalLinkEntry,
    CryptoCurrencyCode,
    FiatCurrencyCode,
    AnyCurrencyCode
} from '../types';

export const CRYPTO_CURRENCIES: { code: CryptoCurrencyCode; name: string; defaultUsd: number }[] = [
    { code: 'BTC', name: 'Bitcoin', defaultUsd: 89450.00 },
    { code: 'ETH', name: 'Ethereum', defaultUsd: 3320.50 },
    { code: 'SOL', name: 'Solana', defaultUsd: 215.40 },
    { code: 'BNB', name: 'BNB Chain', defaultUsd: 625.80 },
    { code: 'USDC', name: 'USD Coin', defaultUsd: 1.00 },
    { code: 'USDT', name: 'Tether USD', defaultUsd: 1.00 },
    { code: 'XRP', name: 'XRP Ledger', defaultUsd: 1.42 },
    { code: 'ADA', name: 'Cardano', defaultUsd: 0.88 },
    { code: 'AVAX', name: 'Avalanche', defaultUsd: 38.60 },
    { code: 'DOT', name: 'Polkadot', defaultUsd: 7.45 },
    { code: 'MATIC', name: 'Polygon', defaultUsd: 0.56 },
    { code: 'LINK', name: 'Chainlink', defaultUsd: 18.90 },
    { code: 'LTC', name: 'Litecoin', defaultUsd: 96.20 },
    { code: 'TRX', name: 'TRON', defaultUsd: 0.21 },
    { code: 'DOGE', name: 'Dogecoin', defaultUsd: 0.36 },
    { code: 'TON', name: 'Toncoin', defaultUsd: 5.85 },
    { code: 'SUI', name: 'Sui', defaultUsd: 3.40 },
    { code: 'PDX', name: 'Plexus Decillion', defaultUsd: 0.15 }
];

export const FIAT_CURRENCIES: { code: FiatCurrencyCode; name: string; symbol: string; defaultPerUsd: number }[] = [
    { code: 'USD', name: 'US Dollar', symbol: '$', defaultPerUsd: 1.0 },
    { code: 'EUR', name: 'Euro', symbol: '€', defaultPerUsd: 0.94 },
    { code: 'GBP', name: 'British Pound', symbol: '£', defaultPerUsd: 0.79 },
    { code: 'JPY', name: 'Japanese Yen', symbol: '¥', defaultPerUsd: 154.2 },
    { code: 'CAD', name: 'Canadian Dollar', symbol: 'C$', defaultPerUsd: 1.40 },
    { code: 'AUD', name: 'Australian Dollar', symbol: 'A$', defaultPerUsd: 1.54 },
    { code: 'CHF', name: 'Swiss Franc', symbol: 'Fr', defaultPerUsd: 0.88 },
    { code: 'CNY', name: 'Chinese Yuan', symbol: '¥', defaultPerUsd: 7.24 },
    { code: 'INR', name: 'Indian Rupee', symbol: '₹', defaultPerUsd: 84.4 },
    { code: 'BRL', name: 'Brazilian Real', symbol: 'R$', defaultPerUsd: 5.80 },
    { code: 'MXN', name: 'Mexican Peso', symbol: 'MX$', defaultPerUsd: 20.35 },
    { code: 'SGD', name: 'Singapore Dollar', symbol: 'S$', defaultPerUsd: 1.34 },
    { code: 'AED', name: 'UAE Dirham', symbol: 'د.إ', defaultPerUsd: 3.67 },
    { code: 'NGN', name: 'Nigerian Naira', symbol: '₦', defaultPerUsd: 1650.0 },
    { code: 'KRW', name: 'South Korean Won', symbol: '₩', defaultPerUsd: 1395.0 },
    { code: 'ZAR', name: 'South African Rand', symbol: 'R', defaultPerUsd: 18.10 }
];

export const ALL_CURRENCIES: AnyCurrencyCode[] = [
    ...CRYPTO_CURRENCIES.map(c => c.code),
    ...FIAT_CURRENCIES.map(f => f.code)
];

export const ALPHABET = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ'.split('');

// Full A–Z Wallet Coverage (every letter A-Z included)
export const AZ_WALLETS: WalletProviderEntry[] = [
    {
        id: 'argent',
        letter: 'A',
        name: 'Argent Wallet',
        custody: 'Software',
        networks: ['Ethereum', 'Starknet', 'zkSync Era'],
        url: 'https://www.argent.xyz/',
        description: 'Smart contract account abstraction wallet with social recovery and native L2 staking.'
    },
    {
        id: 'atomic',
        letter: 'A',
        name: 'Atomic Wallet',
        custody: 'Software',
        networks: ['Bitcoin', 'Ethereum', 'Solana', 'BNB Chain', 'TRON', 'XRP'],
        url: 'https://atomicwallet.io/',
        description: 'Non-custodial multi-asset desktop and mobile wallet supporting 1,000+ coins and atomic swaps.'
    },
    {
        id: 'bitbox02',
        letter: 'B',
        name: 'BitBox02 (Shift Crypto)',
        custody: 'Hardware',
        networks: ['Bitcoin', 'Ethereum', 'Litecoin', 'Cardano'],
        url: 'https://bitbox.swiss/',
        description: 'Swiss-engineered dual-chip hardware cold wallet with open-source firmware and microSD backup.'
    },
    {
        id: 'brave-wallet',
        letter: 'B',
        name: 'Brave Wallet',
        custody: 'Software',
        networks: ['Ethereum', 'Solana', 'Filecoin', 'Bitcoin', 'Polygon'],
        url: 'https://brave.com/wallet/',
        description: 'Browser-native Web3 wallet built directly into Brave without extension injection overhead.'
    },
    {
        id: 'coinbase-wallet',
        letter: 'C',
        name: 'Coinbase Wallet',
        custody: 'Software',
        networks: ['Base', 'Ethereum', 'Solana', 'Bitcoin', 'Polygon', 'Arbitrum', 'Optimism'],
        url: 'https://www.coinbase.com/wallet',
        description: 'Self-custody smart wallet with passkey onboarding and direct Coinbase fiat rail bridge.'
    },
    {
        id: 'coolwallet',
        letter: 'C',
        name: 'CoolWallet Pro',
        custody: 'Hardware',
        networks: ['Bitcoin', 'Ethereum', 'TRON', 'Solana', 'Polkadot'],
        url: 'https://www.coolwallet.io/',
        description: 'Credit-card form-factor Bluetooth hardware signer with EAL6+ secure element.'
    },
    {
        id: 'dcent',
        letter: 'D',
        name: "D'CENT Biometric Wallet",
        custody: 'Hardware',
        networks: ['Bitcoin', 'Ethereum', 'XRP Ledger', 'Hedera', 'Klaytn'],
        url: 'https://dcentwallet.com/',
        description: 'Fingerprint-authenticated cold hardware wallet with multi-chain dApp browser.'
    },
    {
        id: 'daedalus',
        letter: 'D',
        name: 'Daedalus Full Node',
        custody: 'Software',
        networks: ['Cardano'],
        url: 'https://daedaluswallet.io/',
        description: 'Full-node hierarchical deterministic desktop wallet for Cardano stake delegation.'
    },
    {
        id: 'electrum',
        letter: 'E',
        name: 'Electrum Bitcoin Wallet',
        custody: 'Software',
        networks: ['Bitcoin', 'Lightning Network'],
        url: 'https://electrum.org/',
        description: 'Battle-tested SPV Bitcoin wallet supporting PSBT hardware signing, multisig, and Lightning.'
    },
    {
        id: 'exodus',
        letter: 'E',
        name: 'Exodus Multi-Chain',
        custody: 'Software',
        networks: ['Bitcoin', 'Ethereum', 'Solana', 'Cardano', 'Algorand', 'Avalanche'],
        url: 'https://www.exodus.com/',
        description: 'Cross-platform desktop, mobile, and Web3 browser wallet with Trezor hardware pairing.'
    },
    {
        id: 'fireblocks',
        letter: 'F',
        name: 'Fireblocks Institutional MPC',
        custody: 'Institutional',
        networks: ['All Major L1/L2s', 'Bitcoin', 'Ethereum', 'Solana', 'SWIFT/Treasury'],
        url: 'https://www.fireblocks.com/',
        description: 'Enterprise MPC-CMP custody, settlement network, and treasury policy engine.'
    },
    {
        id: 'frame',
        letter: 'F',
        name: 'Frame OS Signer',
        custody: 'Software',
        networks: ['Ethereum', 'Arbitrum', 'Optimism', 'Polygon', 'Base', 'Gnosis'],
        url: 'https://frame.sh/',
        description: 'System-wide desktop EVM signer routing hardware keys cleanly across local dApps.'
    },
    {
        id: 'gnosis-safe',
        letter: 'G',
        name: 'Safe (Gnosis Safe)',
        custody: 'Multi-Sig',
        networks: ['Ethereum', 'Base', 'Arbitrum', 'Optimism', 'Polygon', 'Gnosis Chain'],
        url: 'https://safe.global/',
        description: 'Industry-standard programmable multi-signature smart account securing institutional treasuries.'
    },
    {
        id: 'gridplus',
        letter: 'G',
        name: 'GridPlus Lattice1',
        custody: 'Hardware',
        networks: ['Ethereum', 'Bitcoin', 'EVM L2s'],
        url: 'https://gridplus.io/',
        description: 'Large-screen tabletop hardware signer with removable SafeCard cold storage.'
    },
    {
        id: 'hashpack',
        letter: 'H',
        name: 'HashPack Wallet',
        custody: 'Software',
        networks: ['Hedera (HBAR)'],
        url: 'https://www.hashpack.app/',
        description: 'Primary non-custodial Hedera wallet supporting HTS tokens, NFTs, and native staking.'
    },
    {
        id: 'imtoken',
        letter: 'I',
        name: 'imToken Wallet',
        custody: 'Software',
        networks: ['Ethereum', 'Bitcoin', 'TRON', 'Cosmos', 'Arbitrum', 'Optimism'],
        url: 'https://token.im/',
        description: 'Multi-chain self-custody wallet with built-in Tokenlon DEX routing and imKey pairing.'
    },
    {
        id: 'jade',
        letter: 'J',
        name: 'Blockstream Jade',
        custody: 'Hardware',
        networks: ['Bitcoin', 'Liquid Network'],
        url: 'https://blockstream.com/jade/',
        description: 'Open-source air-gapped QR Bitcoin and Liquid hardware wallet.'
    },
    {
        id: 'keplr',
        letter: 'K',
        name: 'Keplr Interchain Wallet',
        custody: 'Software',
        networks: ['Cosmos Hub', 'Osmosis', 'Celestia', 'Injective', 'IBC Chains'],
        url: 'https://www.keplr.app/',
        description: 'Canonical IBC wallet for the Cosmos interchain ecosystem and cross-chain governance.'
    },
    {
        id: 'keystone',
        letter: 'K',
        name: 'Keystone 3 Pro',
        custody: 'Hardware',
        networks: ['Bitcoin', 'Ethereum', 'Solana', 'Cosmos', 'Sui'],
        url: 'https://keyst.one/',
        description: '100% air-gapped QR-code hardware wallet with triple secure element chips.'
    },
    {
        id: 'ledger',
        letter: 'L',
        name: 'Ledger Live & Stax / Nano X',
        custody: 'Hardware',
        networks: ['Bitcoin', 'Ethereum', 'Solana', 'XRP', 'Polygon', 'Cardano', '50+ Chains'],
        url: 'https://www.ledger.com/',
        description: 'EAL6+ certified hardware security module supporting 5,500+ digital assets and staking.'
    },
    {
        id: 'lobstr',
        letter: 'L',
        name: 'LOBSTR Stellar Wallet',
        custody: 'Software',
        networks: ['Stellar (XLM)'],
        url: 'https://lobstr.co/',
        description: 'High-speed Stellar Lumens and Soroban asset wallet with SDEX orderbook access.'
    },
    {
        id: 'metamask',
        letter: 'M',
        name: 'MetaMask',
        custody: 'Software',
        networks: ['Ethereum', 'Linea', 'Base', 'Arbitrum', 'Polygon', 'BNB Chain', 'Snaps'],
        url: 'https://metamask.io/',
        description: 'Universal Web3 EVM wallet with Snaps extensibility for Bitcoin, Solana, and Starknet.'
    },
    {
        id: 'myetherwallet',
        letter: 'M',
        name: 'MyEtherWallet (MEW)',
        custody: 'Software',
        networks: ['Ethereum', 'Polygon', 'BNB Chain', 'Optimism'],
        url: 'https://www.myetherwallet.com/',
        description: 'Open-source Ethereum client interface with Enkrypt browser extension and hardware support.'
    },
    {
        id: 'ngrave',
        letter: 'N',
        name: 'NGRAVE ZERO',
        custody: 'Hardware',
        networks: ['Bitcoin', 'Ethereum', 'Solana', 'MultiversX', 'XRP'],
        url: 'https://www.ngrave.io/',
        description: 'EAL7-certified completely air-gapped hardware wallet with GRAPHENE stainless backup.'
    },
    {
        id: 'okx-wallet',
        letter: 'O',
        name: 'OKX Web3 Wallet',
        custody: 'Software',
        networks: ['100+ Chains', 'Bitcoin', 'Ethereum', 'Solana', 'TON', 'Sui'],
        url: 'https://www.okx.com/web3',
        description: 'Multi-chain Web3 portal with cross-chain DEX aggregator and Ordinals/Runes indexer.'
    },
    {
        id: 'onekey',
        letter: 'O',
        name: 'OneKey Pro / Classic',
        custody: 'Hardware',
        networks: ['Bitcoin', 'Ethereum', 'Solana', 'TON', 'Sui', 'Aptos'],
        url: 'https://onekey.so/',
        description: 'Open-source hardware and software multi-chain wallet suite with biometric signing.'
    },
    {
        id: 'phantom',
        letter: 'P',
        name: 'Phantom Wallet',
        custody: 'Software',
        networks: ['Solana', 'Ethereum', 'Base', 'Polygon', 'Bitcoin', 'Sui'],
        url: 'https://phantom.app/',
        description: 'High-velocity multichain wallet unifying Solana, Bitcoin Taproot, Sui, and EVM chains.'
    },
    {
        id: 'petra',
        letter: 'P',
        name: 'Petra Aptos Wallet',
        custody: 'Software',
        networks: ['Aptos'],
        url: 'https://petra.app/',
        description: 'Official Aptos Labs Move-VM self-custody wallet with Ledger integration.'
    },
    {
        id: 'qredo',
        letter: 'Q',
        name: 'Qredo / Fusion dMPC',
        custody: 'Institutional',
        networks: ['Bitcoin', 'Ethereum', 'EVM L2s', 'Avalanche'],
        url: 'https://www.qredo.com/',
        description: 'Decentralized multi-party computation (dMPC) settlement network for institutional liquidity.'
    },
    {
        id: 'rabby',
        letter: 'R',
        name: 'Rabby Wallet',
        custody: 'Software',
        networks: ['Ethereum', '140+ EVM Chains & Rollups'],
        url: 'https://rabby.io/',
        description: 'Security-first EVM browser wallet featuring pre-sign transaction simulation and risk scanning.'
    },
    {
        id: 'rainbow',
        letter: 'R',
        name: 'Rainbow Wallet',
        custody: 'Software',
        networks: ['Ethereum', 'Base', 'Arbitrum', 'Optimism', 'Polygon', 'Zora'],
        url: 'https://rainbow.me/',
        description: 'Expressive Ethereum & L2 mobile/browser wallet with integrated cross-chain swaps.'
    },
    {
        id: 'safepal',
        letter: 'S',
        name: 'SafePal S1 / X1',
        custody: 'Hardware',
        networks: ['Bitcoin', 'Ethereum', 'BNB Chain', 'Solana', 'TRON', '100+ Chains'],
        url: 'https://www.safepal.com/',
        description: 'Air-gapped & Bluetooth hardware wallet suite paired with multi-chain swap routing.'
    },
    {
        id: 'sparrow',
        letter: 'S',
        name: 'Sparrow Bitcoin Wallet',
        custody: 'Software',
        networks: ['Bitcoin'],
        url: 'https://sparrowwallet.com/',
        description: 'Desktop Bitcoin wallet emphasizing coin control, PSBT multisig, and Electrum server privacy.'
    },
    {
        id: 'tangem',
        letter: 'T',
        name: 'Tangem NFC Cold Card',
        custody: 'Hardware',
        networks: ['Bitcoin', 'Ethereum', 'Solana', 'XRP', 'Kaspa', 'TON'],
        url: 'https://tangem.com/',
        description: 'Seedless or seeded NFC smartcard hardware wallet with instant tap-to-sign execution.'
    },
    {
        id: 'trezor',
        letter: 'T',
        name: 'Trezor Safe 3 / Safe 5',
        custody: 'Hardware',
        networks: ['Bitcoin', 'Ethereum', 'Cardano', 'Solana', 'Litecoin', 'Polygon'],
        url: 'https://trezor.io/',
        description: 'Original open-source hardware cold wallet with Shamir Backup and EAL6+ NDA-free silicon.'
    },
    {
        id: 'trust-wallet',
        letter: 'T',
        name: 'Trust Wallet',
        custody: 'Software',
        networks: ['100+ Blockchains', 'Bitcoin', 'Ethereum', 'BNB', 'Solana', 'TON'],
        url: 'https://trustwallet.com/',
        description: 'Multi-chain self-custody wallet supporting 10M+ assets across EVM, UTXO, and Move networks.'
    },
    {
        id: 'unisat',
        letter: 'U',
        name: 'UniSat Wallet',
        custody: 'Software',
        networks: ['Bitcoin', 'Fractal Bitcoin', 'Ordinals / BRC-20 / Runes'],
        url: 'https://unisat.io/',
        description: 'Specialized Bitcoin Taproot wallet for Ordinals inscriptions, Runes, and BRC-20 assets.'
    },
    {
        id: 'unstoppable',
        letter: 'U',
        name: 'Unstoppable Wallet',
        custody: 'Software',
        networks: ['Bitcoin', 'Ethereum', 'Zcash', 'Monero', 'BNB', 'Avalanche'],
        url: 'https://unstoppable.money/',
        description: 'Non-custodial open-source privacy wallet with SPV verification and Tor routing.'
    },
    {
        id: 'venly',
        letter: 'V',
        name: 'Venly Enterprise Wallet',
        custody: 'Institutional',
        networks: ['Polygon', 'Ethereum', 'Avalanche', 'BNB Chain', 'Hedera'],
        url: 'https://www.venly.io/',
        description: 'API-driven custodial and non-custodial wallet infrastructure for commerce and Web3 rails.'
    },
    {
        id: 'walletconnect',
        letter: 'W',
        name: 'WalletConnect / Reown',
        custody: 'Multi-Sig',
        networks: ['Universal Chain-Agnostic Protocol (EVM, Solana, Cosmos, Polkadot)'],
        url: 'https://walletconnect.network/',
        description: 'Encrypted relay network linking 600+ wallets with 40,000+ dApps and payment terminals.'
    },
    {
        id: 'wasabi',
        letter: 'W',
        name: 'Wasabi Privacy Wallet',
        custody: 'Software',
        networks: ['Bitcoin'],
        url: 'https://wasabiwallet.io/',
        description: 'Open-source non-custodial Bitcoin wallet featuring WabiSabi CoinJoin privacy coordination.'
    },
    {
        id: 'xaman',
        letter: 'X',
        name: 'Xaman (formerly XUMM)',
        custody: 'Software',
        networks: ['XRP Ledger', 'Xahau'],
        url: 'https://xaman.app/',
        description: 'Non-custodial XRP Ledger signing platform with Tangem NFC card support and DEX routing.'
    },
    {
        id: 'yoroi',
        letter: 'Y',
        name: 'Yoroi Cardano Wallet',
        custody: 'Software',
        networks: ['Cardano'],
        url: 'https://yoroi-wallet.com/',
        description: 'EMURGO lightweight Cardano wallet supporting Ledger/Trezor cold keys and dApp connector.'
    },
    {
        id: 'zengo',
        letter: 'Z',
        name: 'ZenGo MPC Wallet',
        custody: 'Software',
        networks: ['Bitcoin', 'Ethereum', 'Polygon', 'Base', 'Arbitrum', 'TRON'],
        url: 'https://zengo.com/',
        description: 'Seedless MPC threshold-signature wallet eliminating single-point-of-failure seed phrases.'
    },
    {
        id: 'zerion',
        letter: 'Z',
        name: 'Zerion Smart Wallet',
        custody: 'Software',
        networks: ['Ethereum', 'Arbitrum', 'Base', 'Optimism', 'Polygon', 'Solana', 'Zero Network'],
        url: 'https://zerion.io/',
        description: 'Multi-chain Web3 portfolio wallet with unified DeFi tracking and gasless routing.'
    }
];

// Comprehensive Blockchain Networks Coverage
export const ALL_NETWORKS: NetworkDirectoryEntry[] = [
    {
        id: 'bitcoin',
        name: 'Bitcoin Mainnet',
        symbol: 'BTC',
        category: 'Bitcoin & UTXO',
        chainId: 'bip122:000000000019d6689c085ae165831e93',
        consensus: 'Proof of Work (SHA-256)',
        rpcUrl: 'https://mempool.space/api',
        explorerUrl: 'https://mempool.space/',
        bridgeUrl: 'https://wbtc.network/'
    },
    {
        id: 'lightning',
        name: 'Bitcoin Lightning Network',
        symbol: 'BTC-LN',
        category: 'Layer 2',
        chainId: 'ln-mainnet',
        consensus: 'HTLC Payment Channels',
        rpcUrl: 'https://mempool.space/lightning',
        explorerUrl: 'https://amboss.space/',
        bridgeUrl: 'https://boltz.exchange/'
    },
    {
        id: 'ethereum',
        name: 'Ethereum Mainnet',
        symbol: 'ETH',
        category: 'Layer 1',
        chainId: '1',
        consensus: 'Proof of Stake (Gasper)',
        rpcUrl: 'https://ethereum-rpc.publicnode.com',
        explorerUrl: 'https://etherscan.io/',
        bridgeUrl: 'https://portal.arbitrum.io/bridge'
    },
    {
        id: 'solana',
        name: 'Solana Mainnet-Beta',
        symbol: 'SOL',
        category: 'Layer 1',
        chainId: 'solana-mainnet',
        consensus: 'Proof of History + Tower BFT',
        rpcUrl: 'https://api.mainnet-beta.solana.com',
        explorerUrl: 'https://solscan.io/',
        bridgeUrl: 'https://portalbridge.com/'
    },
    {
        id: 'bsc',
        name: 'BNB Smart Chain',
        symbol: 'BNB',
        category: 'Layer 1',
        chainId: '56',
        consensus: 'Proof of Staked Authority',
        rpcUrl: 'https://bsc-rpc.publicnode.com',
        explorerUrl: 'https://bscscan.com/',
        bridgeUrl: 'https://www.bnbchain.org/en/bnb-chain-bridge'
    },
    {
        id: 'polygon',
        name: 'Polygon PoS',
        symbol: 'MATIC',
        category: 'Layer 2',
        chainId: '137',
        consensus: 'PoS Commit Chain',
        rpcUrl: 'https://polygon-bor-rpc.publicnode.com',
        explorerUrl: 'https://polygonscan.com/',
        bridgeUrl: 'https://portal.polygon.technology/bridge'
    },
    {
        id: 'arbitrum',
        name: 'Arbitrum One',
        symbol: 'ETH',
        category: 'Layer 2',
        chainId: '42161',
        consensus: 'Optimistic Rollup (Nitro)',
        rpcUrl: 'https://arbitrum-one-rpc.publicnode.com',
        explorerUrl: 'https://arbiscan.io/',
        bridgeUrl: 'https://bridge.arbitrum.io/'
    },
    {
        id: 'optimism',
        name: 'OP Mainnet (Optimism)',
        symbol: 'ETH',
        category: 'Layer 2',
        chainId: '10',
        consensus: 'Optimistic Rollup (OP Stack)',
        rpcUrl: 'https://optimism-rpc.publicnode.com',
        explorerUrl: 'https://optimistic.etherscan.io/',
        bridgeUrl: 'https://app.optimism.io/bridge'
    },
    {
        id: 'base',
        name: 'Base Mainnet',
        symbol: 'ETH',
        category: 'Layer 2',
        chainId: '8453',
        consensus: 'Optimistic Rollup (OP Stack)',
        rpcUrl: 'https://base-rpc.publicnode.com',
        explorerUrl: 'https://basescan.org/',
        bridgeUrl: 'https://bridge.base.org/'
    },
    {
        id: 'avalanche',
        name: 'Avalanche C-Chain',
        symbol: 'AVAX',
        category: 'Layer 1',
        chainId: '43114',
        consensus: 'Snowman Consensus',
        rpcUrl: 'https://avalanche-c-chain-rpc.publicnode.com',
        explorerUrl: 'https://snowtrace.io/',
        bridgeUrl: 'https://core.app/bridge/'
    },
    {
        id: 'tron',
        name: 'TRON Mainnet',
        symbol: 'TRX',
        category: 'Layer 1',
        chainId: '728126428',
        consensus: 'Delegated Proof of Stake',
        rpcUrl: 'https://api.trongrid.io',
        explorerUrl: 'https://tronscan.org/',
        bridgeUrl: 'https://bt.io/'
    },
    {
        id: 'xrpl',
        name: 'XRP Ledger',
        symbol: 'XRP',
        category: 'Enterprise & Mesh',
        chainId: 'xrpl-mainnet',
        consensus: 'RPCA Federated Consensus',
        rpcUrl: 'https://xrplcluster.com/',
        explorerUrl: 'https://xrpscan.com/',
        bridgeUrl: 'https://xrpl.org/'
    },
    {
        id: 'cardano',
        name: 'Cardano Mainnet',
        symbol: 'ADA',
        category: 'Layer 1',
        chainId: 'cardano-mainnet',
        consensus: 'Ouroboros PoS',
        rpcUrl: 'https://cardano-mainnet.blockfrost.io',
        explorerUrl: 'https://cardanoscan.io/',
        bridgeUrl: 'https://rosen.tech/'
    },
    {
        id: 'polkadot',
        name: 'Polkadot Relay Chain',
        symbol: 'DOT',
        category: 'Layer 1',
        chainId: 'polkadot-0',
        consensus: 'Nominated PoS (GRANDPA)',
        rpcUrl: 'https://rpc.polkadot.io',
        explorerUrl: 'https://polkadot.subscan.io/',
        bridgeUrl: 'https://snowbridge.network/'
    },
    {
        id: 'cosmos',
        name: 'Cosmos Hub (IBC)',
        symbol: 'ATOM',
        category: 'Layer 1',
        chainId: 'cosmoshub-4',
        consensus: 'CometBFT PoS',
        rpcUrl: 'https://cosmos-rpc.publicnode.com',
        explorerUrl: 'https://www.mintscan.io/cosmos',
        bridgeUrl: 'https://go.skip.build/'
    },
    {
        id: 'ton',
        name: 'The Open Network (TON)',
        symbol: 'TON',
        category: 'Layer 1',
        chainId: 'ton-mainnet',
        consensus: 'Catchain BFT PoS',
        rpcUrl: 'https://toncenter.com/api/v2',
        explorerUrl: 'https://tonviewer.com/',
        bridgeUrl: 'https://bridge.ton.org/'
    },
    {
        id: 'sui',
        name: 'Sui Mainnet',
        symbol: 'SUI',
        category: 'Layer 1',
        chainId: 'sui-mainnet',
        consensus: 'Mysticeti DAG BFT',
        rpcUrl: 'https://fullnode.mainnet.sui.io:443',
        explorerUrl: 'https://suivision.xyz/',
        bridgeUrl: 'https://bridge.sui.io/'
    },
    {
        id: 'aptos',
        name: 'Aptos Mainnet',
        symbol: 'APT',
        category: 'Layer 1',
        chainId: '1-aptos',
        consensus: 'AptosBFTv4',
        rpcUrl: 'https://fullnode.mainnet.aptoslabs.com/v1',
        explorerUrl: 'https://aptoscan.com/',
        bridgeUrl: 'https://theaptosbridge.com/'
    },
    {
        id: 'near',
        name: 'NEAR Protocol',
        symbol: 'NEAR',
        category: 'Layer 1',
        chainId: 'near-mainnet',
        consensus: 'Nightshade Sharded PoS',
        rpcUrl: 'https://rpc.mainnet.near.org',
        explorerUrl: 'https://nearblocks.io/',
        bridgeUrl: 'https://rainbowbridge.app/'
    },
    {
        id: 'stellar',
        name: 'Stellar Network',
        symbol: 'XLM',
        category: 'Enterprise & Mesh',
        chainId: 'stellar-pubnet',
        consensus: 'Stellar Consensus Protocol',
        rpcUrl: 'https://horizon.stellar.org',
        explorerUrl: 'https://stellar.expert/',
        bridgeUrl: 'https://stellar.org/'
    },
    {
        id: 'algorand',
        name: 'Algorand Mainnet',
        symbol: 'ALGO',
        category: 'Layer 1',
        chainId: 'algorand-mainnet',
        consensus: 'Pure Proof of Stake',
        rpcUrl: 'https://mainnet-api.algonode.cloud',
        explorerUrl: 'https://allo.info/',
        bridgeUrl: 'https://portalbridge.com/'
    },
    {
        id: 'hedera',
        name: 'Hedera Hashgraph',
        symbol: 'HBAR',
        category: 'Enterprise & Mesh',
        chainId: '295',
        consensus: 'aBFT Hashgraph',
        rpcUrl: 'https://mainnet.hashio.io/api',
        explorerUrl: 'https://hashscan.io/',
        bridgeUrl: 'https://www.hashport.network/'
    },
    {
        id: 'litecoin',
        name: 'Litecoin Mainnet',
        symbol: 'LTC',
        category: 'Bitcoin & UTXO',
        chainId: 'ltc-mainnet',
        consensus: 'Scrypt PoW + MWEB',
        rpcUrl: 'https://litecoinspace.org/api',
        explorerUrl: 'https://litecoinspace.org/',
        bridgeUrl: 'https://thorchain.org/'
    },
    {
        id: 'dogecoin',
        name: 'Dogecoin Mainnet',
        symbol: 'DOGE',
        category: 'Bitcoin & UTXO',
        chainId: 'doge-mainnet',
        consensus: 'AuxPoW Scrypt',
        rpcUrl: 'https://dogechain.info/api',
        explorerUrl: 'https://dogechain.info/',
        bridgeUrl: 'https://thorchain.org/'
    },
    {
        id: 'zksync',
        name: 'ZKsync Era',
        symbol: 'ETH',
        category: 'Layer 2',
        chainId: '324',
        consensus: 'ZK-SNARK Rollup',
        rpcUrl: 'https://mainnet.era.zksync.io',
        explorerUrl: 'https://explorer.zksync.io/',
        bridgeUrl: 'https://portal.zksync.io/bridge/'
    },
    {
        id: 'starknet',
        name: 'Starknet Mainnet',
        symbol: 'STRK',
        category: 'Layer 2',
        chainId: 'SN_MAIN',
        consensus: 'ZK-STARK Validity Rollup',
        rpcUrl: 'https://starknet-mainnet.public.blastapi.io',
        explorerUrl: 'https://starkscan.co/',
        bridgeUrl: 'https://starkgate.starknet.io/'
    },
    {
        id: 'linea',
        name: 'Linea Mainnet',
        symbol: 'ETH',
        category: 'Layer 2',
        chainId: '59144',
        consensus: 'zkEVM Type-2 Rollup',
        rpcUrl: 'https://rpc.linea.build',
        explorerUrl: 'https://lineascan.build/',
        bridgeUrl: 'https://bridge.linea.build/'
    },
    {
        id: 'monero',
        name: 'Monero Privacy Mainnet',
        symbol: 'XMR',
        category: 'Privacy',
        chainId: 'xmr-mainnet',
        consensus: 'RandomX PoW (RingCT)',
        rpcUrl: 'https://xmrchain.net/',
        explorerUrl: 'https://xmrchain.net/',
        bridgeUrl: 'https://haveno.exchange/'
    },
    {
        id: 'zcash',
        name: 'Zcash Orchard Mainnet',
        symbol: 'ZEC',
        category: 'Privacy',
        chainId: 'zec-mainnet',
        consensus: 'Equihash PoW (Halo 2 ZK)',
        rpcUrl: 'https://zcashblockexplorer.com/',
        explorerUrl: 'https://zcashblockexplorer.com/',
        bridgeUrl: 'https://z.cash/'
    },
    {
        id: 'plexus-mesh',
        name: 'Plexus Decillion Sovereign Mesh',
        symbol: 'PDX',
        category: 'Enterprise & Mesh',
        chainId: '888888',
        consensus: 'Decillion Quantum-Resonant Quorum',
        rpcUrl: '/api/health',
        explorerUrl: '#archive',
        bridgeUrl: '#transfer'
    }
];

// Global Bank Accounts & Clearing Rails
export const BANK_RAILS: BankRailEntry[] = [
    {
        id: 'ach',
        name: 'ACH Network (NACHA)',
        type: 'Clearing Rail',
        region: 'United States',
        currencies: ['USD'],
        settlementSpeed: 'Same-Day / 1-2 Business Days',
        routingSchema: '9-Digit ABA Routing + Account Number',
        url: 'https://www.nacha.org/',
        description: 'Primary US domestic electronic bank-to-bank clearing rail for direct deposits and settlements.'
    },
    {
        id: 'fednow',
        name: 'FedNow & RTP Instant Clearing',
        type: 'Clearing Rail',
        region: 'United States',
        currencies: ['USD'],
        settlementSpeed: 'Instant (24/7/365 < 5s)',
        routingSchema: 'ABA Routing + Real-Time Account Token',
        url: 'https://www.frbservices.org/financial-services/fednow',
        description: 'Federal Reserve instant interbank settlement rail supporting round-the-clock liquidity.'
    },
    {
        id: 'fedwire',
        name: 'Fedwire Funds Service',
        type: 'Clearing Rail',
        region: 'United States',
        currencies: ['USD'],
        settlementSpeed: 'Same-Day Finality (< 1 hr)',
        routingSchema: 'ABA Wire Routing + Beneficiary Account',
        url: 'https://www.frbservices.org/financial-services/wires',
        description: 'High-value real-time gross settlement (RTGS) wire rail for institutional US dollar transfers.'
    },
    {
        id: 'swift',
        name: 'SWIFT / BIC International Wire',
        type: 'Clearing Rail',
        region: 'Global (200+ Countries)',
        currencies: ['USD', 'EUR', 'GBP', 'JPY', 'CAD', 'AUD', 'CHF', 'CNY', 'SGD', 'AED', 'ZAR'],
        settlementSpeed: '1-3 Business Days (gpi < 4 hrs)',
        routingSchema: '8/11-Char BIC/SWIFT + IBAN / Account',
        url: 'https://www.swift.com/',
        description: 'Universal cross-border correspondent banking messaging and settlement network.'
    },
    {
        id: 'sepa',
        name: 'SEPA Instant Credit Transfer',
        type: 'Clearing Rail',
        region: 'Eurozone / EEA (36 Countries)',
        currencies: ['EUR'],
        settlementSpeed: 'Instant (< 10 seconds, 24/7)',
        routingSchema: 'IBAN + BIC',
        url: 'https://www.europeanpaymentscouncil.eu/',
        description: 'Pan-European instant Euro clearing standard with zero cross-border friction.'
    },
    {
        id: 'fps-uk',
        name: 'UK Faster Payments & CHAPS',
        type: 'Clearing Rail',
        region: 'United Kingdom',
        currencies: ['GBP'],
        settlementSpeed: 'Instant (< 30 seconds)',
        routingSchema: '6-Digit Sort Code + 8-Digit Account',
        url: 'https://www.wearepay.uk/',
        description: 'Real-time sterling bank transfer network across all UK clearing institutions.'
    },
    {
        id: 'interac',
        name: 'Interac e-Transfer & EFT',
        type: 'Clearing Rail',
        region: 'Canada',
        currencies: ['CAD'],
        settlementSpeed: 'Instant (< 60 seconds)',
        routingSchema: 'Transit + Institution + Account / Email',
        url: 'https://www.interac.ca/',
        description: 'Canadian interbank instant transfer and EFT settlement rail.'
    },
    {
        id: 'pix',
        name: 'Pix Instant Payment (Banco Central)',
        type: 'Clearing Rail',
        region: 'Brazil',
        currencies: ['BRL'],
        settlementSpeed: 'Instant (24/7 < 3s)',
        routingSchema: 'Pix Key (CPF/CNPJ/Email/EVP)',
        url: 'https://www.bcb.gov.br/estabilidadefinanceira/pix',
        description: 'Central Bank of Brazil instant payment ecosystem with full QR & key routing.'
    },
    {
        id: 'upi',
        name: 'UPI (Unified Payments Interface)',
        type: 'Clearing Rail',
        region: 'India',
        currencies: ['INR'],
        settlementSpeed: 'Instant (24/7 < 3s)',
        routingSchema: 'UPI VPA (handle@bank) / IFSC',
        url: 'https://www.npci.org.in/',
        description: 'NPCI real-time mobile interbank clearing architecture connecting 500+ Indian banks.'
    },
    {
        id: 'paynow',
        name: 'PayNow / FAST Singapore',
        type: 'Clearing Rail',
        region: 'Singapore',
        currencies: ['SGD'],
        settlementSpeed: 'Instant (24/7)',
        routingSchema: 'UEN / Mobile / FAST Bank Code',
        url: 'https://www.abs.org.sg/',
        description: 'Singapore instant interbank liquidity network bridged to regional Asian rails.'
    },
    {
        id: 'npp-au',
        name: 'NPP / PayID Australia',
        type: 'Clearing Rail',
        region: 'Australia',
        currencies: ['AUD'],
        settlementSpeed: 'Instant (24/7 < 5s)',
        routingSchema: 'BSB + Account / PayID',
        url: 'https://nppa.com.au/',
        description: 'New Payments Platform providing real-time AUD clearing across Australian banks.'
    },
    {
        id: 'chase',
        name: 'JPMorgan Chase & Onyx Rail',
        type: 'Global Bank',
        region: 'United States / Global',
        currencies: ['USD', 'EUR', 'GBP', 'JPY'],
        settlementSpeed: 'Instant Internal / Fedwire / ACH',
        routingSchema: 'ABA 021000021 / CHIPS / SWIFT CHASUS33',
        url: 'https://www.chase.com/',
        description: 'Tier-1 US money-center bank with instant RTP, Fedwire, and institutional JPM Coin rails.'
    },
    {
        id: 'bofa',
        name: 'Bank of America Treasury',
        type: 'Global Bank',
        region: 'United States / Global',
        currencies: ['USD', 'EUR', 'GBP', 'CAD', 'MXN'],
        settlementSpeed: 'Same-Day ACH / Wire / Zelle',
        routingSchema: 'ABA Routing + Account / SWIFT BOFAUS3N',
        url: 'https://www.bankofamerica.com/',
        description: 'Full-service commercial & consumer clearing institution supporting global wires.'
    },
    {
        id: 'citi',
        name: 'Citibank Global Treasury',
        type: 'Global Bank',
        region: 'Global (95+ Markets)',
        currencies: ['USD', 'EUR', 'GBP', 'SGD', 'AED', 'INR', 'BRL', 'MXN', 'JPY'],
        settlementSpeed: '24/7 Citi Token & WorldLink',
        routingSchema: 'ABA / IBAN / SWIFT CITIUS33',
        url: 'https://www.citi.com/',
        description: 'Cross-border institutional clearing across 140+ local currencies.'
    },
    {
        id: 'wells-fargo',
        name: 'Wells Fargo Clearing',
        type: 'Global Bank',
        region: 'United States',
        currencies: ['USD'],
        settlementSpeed: 'Same-Day ACH / Fedwire',
        routingSchema: 'ABA Routing + Account / SWIFT WFBIUS6S',
        url: 'https://www.wellsfargo.com/',
        description: 'US domestic checking, savings, and commercial wire banking rail.'
    },
    {
        id: 'hsbc',
        name: 'HSBC Global Banking',
        type: 'Global Bank',
        region: 'UK / Hong Kong / Global',
        currencies: ['GBP', 'USD', 'EUR', 'CNY', 'SGD', 'AED', 'CAD'],
        settlementSpeed: 'FPS / CHAPS / Global Transfers',
        routingSchema: 'Sort Code / IBAN / SWIFT HSBCGB2L',
        url: 'https://www.hsbc.com/',
        description: 'Cross-corridor global bank with instant multi-currency Global Money accounts.'
    },
    {
        id: 'barclays',
        name: 'Barclays UK & Corporate',
        type: 'Global Bank',
        region: 'United Kingdom / Europe',
        currencies: ['GBP', 'EUR', 'USD'],
        settlementSpeed: 'Faster Payments / SEPA',
        routingSchema: 'Sort Code + Account / IBAN / BUKBGB22',
        url: 'https://www.barclays.co.uk/',
        description: 'Major UK clearing bank with Open Banking API and corporate liquidity sweeps.'
    },
    {
        id: 'ubs',
        name: 'UBS Switzerland AG',
        type: 'Global Bank',
        region: 'Switzerland / Global',
        currencies: ['CHF', 'EUR', 'USD', 'GBP'],
        settlementSpeed: 'SIC Instant / SEPA / SWIFT',
        routingSchema: 'Swiss IBAN / SWIFT UBSWCHZH80A',
        url: 'https://www.ubs.com/',
        description: 'Swiss private wealth & multi-currency clearing institution.'
    },
    {
        id: 'wise',
        name: 'Wise Multi-Currency Account',
        type: 'Neobank & Treasury',
        region: 'Global (160+ Countries)',
        currencies: ['USD', 'EUR', 'GBP', 'AUD', 'CAD', 'SGD', 'JPY', 'CHF', 'BRL', 'INR', 'MXN'],
        settlementSpeed: 'Instant to Mid-Market Local Rails',
        routingSchema: 'Local IBAN / ACH / Sort Code / BSB',
        url: 'https://wise.com/',
        description: 'Mid-market FX bank account providing local receiving details in 10+ major currencies.'
    },
    {
        id: 'revolut',
        name: 'Revolut Global Banking',
        type: 'Neobank & Treasury',
        region: 'UK / EEA / US / AU / SG / JP',
        currencies: ['USD', 'EUR', 'GBP', 'CHF', 'JPY', 'AUD', 'CAD', 'SGD'],
        settlementSpeed: 'Instant P2P & SEPA/FPS',
        routingSchema: 'IBAN / Sort Code / ACH / RevTag',
        url: 'https://www.revolut.com/',
        description: 'Unified super-app bridging multi-currency bank accounts, FX conversion, and crypto rails.'
    },
    {
        id: 'mercury',
        name: 'Mercury Business Treasury',
        type: 'Neobank & Treasury',
        region: 'United States',
        currencies: ['USD'],
        settlementSpeed: 'Same-Day ACH / Free Domestic & Intl Wires',
        routingSchema: 'ABA Routing + Checking / Treasury',
        url: 'https://mercury.com/',
        description: 'Startup & enterprise US banking portal with programmatic treasury and wire APIs.'
    },
    {
        id: 'schwab',
        name: 'Charles Schwab Investor Checking',
        type: 'Neobank & Treasury',
        region: 'United States',
        currencies: ['USD'],
        settlementSpeed: 'ACH / Wire / Global ATM',
        routingSchema: 'ABA 121202211 + Checking Account',
        url: 'https://www.schwab.com/',
        description: 'Brokerage-linked US checking with unlimited worldwide ATM fee rebates and zero FX markup.'
    },
    {
        id: 'chime',
        name: 'Chime & SoFi Checking',
        type: 'Neobank & Treasury',
        region: 'United States',
        currencies: ['USD'],
        settlementSpeed: 'Early Direct Deposit / ACH',
        routingSchema: 'ABA Routing + Account',
        url: 'https://www.chime.com/',
        description: 'Fee-free US mobile checking with instant peer transfers and ACH liquidity.'
    },
    {
        id: 'nubank',
        name: 'Nubank Digital Banking',
        type: 'Neobank & Treasury',
        region: 'Brazil / Mexico / Colombia',
        currencies: ['BRL', 'MXN'],
        settlementSpeed: 'Instant Pix / SPEI',
        routingSchema: 'Pix Key / CLABE',
        url: 'https://nubank.com.br/',
        description: 'Latin America largest digital bank with instant Pix, SPEI, and crypto integration.'
    }
];

// Prepaid Accounts & Card Networks
export const PREPAID_PROVIDERS: PrepaidProviderEntry[] = [
    {
        id: 'visa-direct',
        name: 'Visa Direct / Prepaid Push-to-Card',
        network: 'Visa',
        currencies: ['USD', 'EUR', 'GBP', 'CAD', 'AUD', 'SGD', 'BRL', 'AED'],
        settlementSpeed: 'Real-Time (< 30 seconds)',
        url: 'https://usa.visa.com/run-your-business/visa-direct.html',
        description: 'Instant push-to-card settlement directly to any eligible Visa debit or prepaid card globally.'
    },
    {
        id: 'mastercard-send',
        name: 'Mastercard Send / Prepaid',
        network: 'Mastercard',
        currencies: ['USD', 'EUR', 'GBP', 'CAD', 'AUD', 'MXN', 'NGN'],
        settlementSpeed: 'Real-Time (< 60 seconds)',
        url: 'https://www.mastercard.us/en-us/business/overview/start-accepting/mastercard-send.html',
        description: 'Near-instant global disbursement to Mastercard prepaid, debit, and mobile wallet accounts.'
    },
    {
        id: 'amex-serve',
        name: 'American Express Serve & Bluebird',
        network: 'Amex',
        currencies: ['USD'],
        settlementSpeed: 'Instant Reload / ACH',
        url: 'https://www.serve.com/',
        description: 'Reloadable American Express prepaid account with direct deposit and sub-account budgeting.'
    },
    {
        id: 'discover-prepaid',
        name: 'Discover Debit & Prepaid Rail',
        network: 'Discover',
        currencies: ['USD'],
        settlementSpeed: 'Same-Day Clearing',
        url: 'https://www.discover.com/',
        description: 'Cashback-enabled US checking debit and prepaid card network.'
    },
    {
        id: 'cash-app-card',
        name: 'Cash App Card & $Cashtag',
        network: 'Visa',
        currencies: ['USD', 'BTC'],
        settlementSpeed: 'Instant ($Cashtag / Lightning / Visa)',
        url: 'https://cash.app/',
        description: 'Customizable Visa prepaid debit card with native Bitcoin Lightning & instant USD settlement.'
    },
    {
        id: 'paypal-prepaid',
        name: 'PayPal Balance & Prepaid Mastercard',
        network: 'Mastercard',
        currencies: ['USD', 'EUR', 'GBP', 'CAD', 'AUD', 'JPY', 'PYUSD' as any],
        settlementSpeed: 'Instant Internal / Push-to-Card',
        url: 'https://www.paypal.com/us/digital-wallet/manage-money/paypal-debit-card',
        description: 'Global digital wallet & reloadable Mastercard seamlessly linked to bank, card, and crypto.'
    },
    {
        id: 'venmo-debit',
        name: 'Venmo Debit Mastercard',
        network: 'Mastercard',
        currencies: ['USD', 'BTC', 'ETH', 'USDC'],
        settlementSpeed: 'Instant P2P & Card Spend',
        url: 'https://venmo.com/about/debitcard/',
        description: 'US instant social payment balance backed by a reloadable Mastercard debit rail.'
    },
    {
        id: 'payoneer-prepaid',
        name: 'Payoneer Commercial Prepaid Card',
        network: 'Mastercard',
        currencies: ['USD', 'EUR', 'GBP', 'CAD', 'AUD', 'JPY'],
        settlementSpeed: 'Instant Card Top-Up',
        url: 'https://www.payoneer.com/',
        description: 'Global cross-border commercial payout & virtual/physical multi-currency Mastercard.'
    },
    {
        id: 'wise-card',
        name: 'Wise Multi-Currency Debit Card',
        network: 'Visa',
        currencies: ['USD', 'EUR', 'GBP', 'AUD', 'CAD', 'CHF', 'JPY', 'SGD'],
        settlementSpeed: 'Instant Real-Rate Auto-Convert',
        url: 'https://wise.com/us/card/',
        description: 'Spend and withdraw in 40+ currencies using real mid-market exchange rates.'
    },
    {
        id: 'revolut-card',
        name: 'Revolut Virtual & Metal Card',
        network: 'Visa',
        currencies: ['USD', 'EUR', 'GBP', 'CHF', 'AUD', 'CAD', 'JPY'],
        settlementSpeed: 'Instant Disposable & Physical Cards',
        url: 'https://www.revolut.com/cards/',
        description: 'Single-use disposable virtual cards and global multi-currency spending accounts.'
    },
    {
        id: 'crypto-com-visa',
        name: 'Crypto.com Obsidian / Visa Prepaid',
        network: 'Visa',
        currencies: ['USD', 'EUR', 'GBP', 'SGD', 'AUD', 'BTC', 'ETH', 'USDC'],
        settlementSpeed: 'Instant Crypto-to-Fiat Top-Up',
        url: 'https://crypto.com/cards',
        description: 'Flagship metal crypto-backed Visa prepaid card with CRO rewards and lounge access.'
    },
    {
        id: 'coinbase-card',
        name: 'Coinbase Visa Debit Card',
        network: 'Visa',
        currencies: ['USD', 'USDC', 'BTC', 'ETH'],
        settlementSpeed: 'Zero-Fee USDC Instant Settlement',
        url: 'https://www.coinbase.com/card',
        description: 'Spend USDC or crypto balances directly anywhere Visa is accepted.'
    },
    {
        id: 'bitpay-card',
        name: 'BitPay Prepaid Mastercard',
        network: 'Mastercard',
        currencies: ['USD', 'BTC', 'ETH', 'LTC', 'USDC'],
        settlementSpeed: 'Instant Crypto-to-USD Load',
        url: 'https://bitpay.com/card/',
        description: 'Convert Bitcoin and altcoins instantly to US dollars on a reloadable Mastercard.'
    },
    {
        id: 'wirex-card',
        name: 'Wirex Multi-Currency Crypto Card',
        network: 'Mastercard',
        currencies: ['USD', 'EUR', 'GBP', 'SGD', 'AUD', 'BTC', 'ETH', 'USDC'],
        settlementSpeed: 'Real-Time Point-of-Sale FX',
        url: 'https://wirexapp.com/',
        description: 'Dual fiat + crypto prepaid card supporting 150+ tokens and zero-fee FX conversion.'
    },
    {
        id: 'greendot',
        name: 'Green Dot & Walmart MoneyCard',
        network: 'Visa',
        currencies: ['USD'],
        settlementSpeed: 'Instant Cash Reload / ACH',
        url: 'https://www.greendot.com/',
        description: 'Nationwide US cash-reloadable prepaid Visa/Mastercard banking rail across 90,000+ retailers.'
    },
    {
        id: 'netspend',
        name: 'Netspend Prepaid Account',
        network: 'Visa',
        currencies: ['USD'],
        settlementSpeed: 'Instant Mobile Check / Direct Deposit',
        url: 'https://www.netspend.com/',
        description: 'Reloadable Visa & Mastercard prepaid account with optional high-yield savings.'
    },
    {
        id: 'skrill-neteller',
        name: 'Skrill & Neteller Net+ Prepaid',
        network: 'Mastercard',
        currencies: ['USD', 'EUR', 'GBP', 'CAD', 'AUD'],
        settlementSpeed: 'Instant Digital Wallet & Card',
        url: 'https://www.skrill.com/',
        description: 'International e-wallet and prepaid Mastercard rail for traders and global transfers.'
    },
    {
        id: 'paysafecard',
        name: 'PaysafeCard Voucher & Prepaid',
        network: 'Multi-Network',
        currencies: ['EUR', 'USD', 'GBP', 'CAD', 'AUD', 'CHF'],
        settlementSpeed: 'Instant 16-Digit PIN Voucher',
        url: 'https://www.paysafecard.com/',
        description: 'Cash-based 16-digit PIN prepaid settlement accepted across 50+ countries.'
    }
];

// Elemental Links & Crypto / Financial Service Providers Directory
export const ELEMENTAL_LINKS: ElementalLinkEntry[] = [
    // Crypto Exchanges
    {
        id: 'coinbase',
        name: 'Coinbase Exchange & Prime',
        category: 'Crypto Exchange',
        url: 'https://www.coinbase.com/',
        currencies: 'BTC, ETH, SOL, USDC, USD, EUR, GBP',
        description: 'Publicly traded regulated US crypto exchange, institutional Prime custody, and Base L2 hub.'
    },
    {
        id: 'kraken',
        name: 'Kraken Pro & Bank',
        category: 'Crypto Exchange',
        url: 'https://www.kraken.com/',
        currencies: 'BTC, ETH, XMR, SOL, USD, EUR, GBP, CAD, CHF, JPY, AUD',
        description: 'High-liquidity global spot, futures, and Kraken Financial crypto-fiat clearing platform.'
    },
    {
        id: 'binance',
        name: 'Binance Global Liquidity',
        category: 'Crypto Exchange',
        url: 'https://www.binance.com/',
        currencies: 'BTC, ETH, BNB, SOL, FDUSD, USDT, EUR, BRL',
        description: 'Deepest global digital asset spot/derivatives orderbook and BNB Chain bridge.'
    },
    {
        id: 'okx',
        name: 'OKX Exchange & Web3',
        category: 'Crypto Exchange',
        url: 'https://www.okx.com/',
        currencies: 'BTC, ETH, SOL, TON, USDT, USDC',
        description: 'Unified CEX orderbook and non-custodial Web3 cross-chain DEX routing.'
    },
    {
        id: 'bitstamp',
        name: 'Bitstamp Institutional',
        category: 'Crypto Exchange',
        url: 'https://www.bitstamp.net/',
        currencies: 'BTC, ETH, XRP, LTC, USD, EUR, GBP',
        description: 'Longest-running European & US licensed exchange with direct SEPA & Fedwire rails.'
    },
    {
        id: 'gemini',
        name: 'Gemini Trust & GUSD',
        category: 'Crypto Exchange',
        url: 'https://www.gemini.com/',
        currencies: 'BTC, ETH, SOL, GUSD, USD, GBP, EUR, SGD',
        description: 'NYDFS-regulated trust company, ActiveTrader matching engine, and institutional custody.'
    },
    {
        id: 'bybit',
        name: 'Bybit Spot & Derivatives',
        category: 'Crypto Exchange',
        url: 'https://www.bybit.com/',
        currencies: 'BTC, ETH, SOL, TON, USDT, USDC',
        description: 'High-frequency perpetuals, options, and unified margin liquidity venue.'
    },
    // DeFi & Liquidity
    {
        id: 'uniswap',
        name: 'Uniswap v4 Protocol',
        category: 'DeFi & Liquidity',
        url: 'https://app.uniswap.org/',
        currencies: 'ETH, USDC, WBTC, ARB, OP, BASE, MATIC',
        description: 'Canonical automated market maker across Ethereum, Base, Arbitrum, Optimism, and Polygon.'
    },
    {
        id: 'aave',
        name: 'Aave v3 Money Market',
        category: 'DeFi & Liquidity',
        url: 'https://app.aave.com/',
        currencies: 'ETH, WBTC, USDC, GHO, DAI, USDT',
        description: 'Decentralized multi-chain liquidity and overcollateralized credit protocol.'
    },
    {
        id: 'jupiter',
        name: 'Jupiter Solana Aggregator',
        category: 'DeFi & Liquidity',
        url: 'https://jup.ag/',
        currencies: 'SOL, USDC, JUP, WBTC, JLP',
        description: 'Primary Solana liquidity router, limit orders, DCA, and perpetuals terminal.'
    },
    {
        id: '1inch',
        name: '1inch Fusion+ Aggregator',
        category: 'DeFi & Liquidity',
        url: 'https://app.1inch.io/',
        currencies: 'Multi-Chain EVM & Cross-Chain Atomic Swaps',
        description: 'Intent-based zero-gas cross-chain DEX liquidity router spanning 12+ blockchains.'
    },
    {
        id: 'curve',
        name: 'Curve Finance crvUSD',
        category: 'DeFi & Liquidity',
        url: 'https://curve.fi/',
        currencies: 'USDC, USDT, DAI, crvUSD, ETH, WBTC',
        description: 'Ultra-low slippage stablecoin and pegged-asset decentralized liquidity pools.'
    },
    {
        id: 'lido',
        name: 'Lido Liquid Staking',
        category: 'DeFi & Liquidity',
        url: 'https://lido.fi/',
        currencies: 'ETH -> stETH / wstETH',
        description: 'Leading liquid staking protocol securing Ethereum consensus with composable yield tokens.'
    },
    // Fiat On-Ramps & Payment Processors
    {
        id: 'circle',
        name: 'Circle Mint (USDC / EURC)',
        category: 'Fiat On-Ramp',
        url: 'https://www.circle.com/',
        currencies: 'USDC, EURC, USD, EUR (CCTP Cross-Chain)',
        description: 'Regulated reserve issuer for USDC/EURC and Cross-Chain Transfer Protocol (CCTP).'
    },
    {
        id: 'stripe',
        name: 'Stripe Crypto & Global Payments',
        category: 'Fiat On-Ramp',
        url: 'https://stripe.com/',
        currencies: '135+ Fiat Currencies + USDC Instant Settlement',
        description: 'Global internet payment infrastructure supporting cards, ACH, SEPA, and USDC payouts.'
    },
    {
        id: 'moonpay',
        name: 'MoonPay Fiat-to-Web3 Rail',
        category: 'Fiat On-Ramp',
        url: 'https://www.moonpay.com/',
        currencies: 'Visa, Mastercard, Apple Pay, SEPA, ACH -> 100+ Tokens',
        description: 'Global fiat on/off-ramp connecting bank cards and wires directly to self-custody wallets.'
    },
    {
        id: 'ramp-network',
        name: 'Ramp Network SDK',
        category: 'Fiat On-Ramp',
        url: 'https://ramp.network/',
        currencies: 'USD, EUR, GBP, BRL -> 110+ Assets',
        description: 'Zero-friction open banking, Apple Pay, and card on/off-ramp in 150+ countries.'
    },
    {
        id: 'transak',
        name: 'Transak Global On/Off-Ramp',
        category: 'Fiat On-Ramp',
        url: 'https://transak.com/',
        currencies: '75+ Fiats (UPI, Pix, SEPA, ACH) -> 170+ Cryptos',
        description: 'Regulated payment gateway covering local bank transfers, cards, and prepaid rails.'
    },
    {
        id: 'plaid',
        name: 'Plaid Open Banking API',
        category: 'Fiat On-Ramp',
        url: 'https://plaid.com/',
        currencies: '12,000+ US/CA/UK/EU Bank Connections',
        description: 'Real-time account verification, balance checks, and ACH bank-account linking infrastructure.'
    },
    // Explorers & Live Data
    {
        id: 'mempool-space',
        name: 'Mempool.space Bitcoin Explorer',
        category: 'Explorer & Data',
        url: 'https://mempool.space/',
        currencies: 'BTC & Lightning Network',
        description: 'Real-time Bitcoin mempool visualizer, fee estimator, and Lightning channel explorer.'
    },
    {
        id: 'etherscan',
        name: 'Etherscan Block Explorer',
        category: 'Explorer & Data',
        url: 'https://etherscan.io/',
        currencies: 'ETH & ERC-20/ERC-721',
        description: 'Canonical Ethereum block explorer, contract verification portal, and gas tracker.'
    },
    {
        id: 'solscan',
        name: 'Solscan Explorer',
        category: 'Explorer & Data',
        url: 'https://solscan.io/',
        currencies: 'SOL & SPL Tokens',
        description: 'High-throughput Solana slot, account, and SPL token transaction explorer.'
    },
    {
        id: 'coingecko',
        name: 'CoinGecko Live Market Oracle',
        category: 'Explorer & Data',
        url: 'https://www.coingecko.com/',
        currencies: '15,000+ Crypto Assets & Global FX',
        description: 'Independent aggregate market pricing, liquidity depth, and cross-exchange volume feed.'
    },
    {
        id: 'defillama',
        name: 'DefiLlama TVL & Yields',
        category: 'Explorer & Data',
        url: 'https://defillama.com/',
        currencies: 'All Chains, Bridges & Yield Pools',
        description: 'Open-source cross-chain TVL, stablecoin flow, and protocol revenue aggregator.'
    },
    // Security & Oracles
    {
        id: 'chainlink',
        name: 'Chainlink CCIP & Data Feeds',
        category: 'Security & Oracle',
        url: 'https://chain.link/',
        currencies: 'Cross-Chain Interoperability & Proof of Reserve',
        description: 'Decentralized oracle network powering verifiable price feeds and bank-to-chain CCIP.'
    },
    {
        id: 'certik',
        name: 'CertiK Skynet Security',
        category: 'Security & Oracle',
        url: 'https://skynet.certik.com/',
        currencies: 'Smart Contract & Exchange Audits',
        description: 'Real-time Web3 protocol security scoring, formal verification, and threat monitoring.'
    },
    {
        id: 'revoke-cash',
        name: 'Revoke.cash Permission Guard',
        category: 'Security & Oracle',
        url: 'https://revoke.cash/',
        currencies: 'EVM Token Approvals & Signatures',
        description: 'Inspect and revoke active smart contract token allowances across 80+ EVM chains.'
    }
];
