# CoreLens (Android)

CoreLens is an all-in-one Kotlin + Jetpack Compose Android workstation combining Bitcoin Core read-only node telemetry, multi-chain connectors, watch-only public address watchlists, a live market & mempool oracle, the AlgoFlows AppEngine, protocol codecs, raw transaction inspection, SAF dispatch, and real-time domain WHOIS/RDAP inspection.

## Features
- **Node Telemetry, Relays & Environments (`Node` Hub)**:
  - Connects over HTTP/HTTPS JSON-RPC to `bitcoind` (`getblockchaininfo`, `getnetworkinfo`, `getpeerinfo`, `getmempoolinfo`, `getnodeaddresses`), renders `-netinfo` levels 0–4 and a read-only JSON-RPC console.
  - Multi-Chain Relays & Connectors A–Z: 21+ blockchain specs, 10+ token specs, custom JSON-RPC / REST / Webhook endpoints with routing timeouts, retries, auth/custom headers, and live `OkHttp` health probes.
  - README Environment Profiles & Runtime Diagnostics: One-tap switching for Mainnet, Testnet4, Signet, Regtest, and Android Emulator loopback (`10.0.2.2`), plus live diagnostics for Room v2, DataStore, OkHttp, Cryptographic providers, and Android SAF/Photo Picker.
- **Watchlists & Live Market Oracle (`Market` Hub)**:
  - Watch-Only Address Portfolio: Cryptographically validates public addresses (`Bech32`/`Bech32m`, `Base58Check`, EVM `0x`), blocks accidental private key/WIF/mnemonic/xprv inputs, and queries read-only explorer/RPC balances (`mempool.space` / EVM JSON-RPC `eth_getBalance`).
  - Live Market & Mempool Oracle: Fetches real-time crypto quotes and 7-day sparklines (CoinGecko), fiat FX rates (`open.er-api.com`), and Bitcoin mempool recommended fees (`sat/vB`), cached locally in Room with a custom `Canvas` sparkline chart and fee/fiat valuation calculator.
- **AlgoFlows AppEngine (`Flows` Hub)**:
  - Deterministic workflow automation engine chaining `MARKET_ORACLE_SYNC`, `MEMPOOL_FEE_PROBE`, `WATCHLIST_AUDIT`, `RELAY_FLEET_PROBE`, safe recursive-descent `MATH_EVALUATE`, `CRYPTO_ATTEST_SHA256`, `INBOX_LOG`, and `WEBHOOK_POST` with auto-interval scheduling and immutable SHA-256 execution proofs.
- **Codec Lab, Raw Tx Inspector & Chain Specs (`Codec` Hub)**:
  - Exact Kotlin ports of `bech32.cpp` (BIP-173 / BIP-350 + GF(1024) error localization), `base58.cpp` (Base58Check), and cryptographic digests (`SHA-256`, `Double-SHA256`, `HASH160`, `SHA3-256`, `SHA-512`), plus SegWit/Legacy Raw Tx Hex parsing, consensus calculators, and Room-persisted inspection history.
- **Inbox / Outbox, SAF Drives & Domain WHOIS/RDAP (`Dispatch` Hub)**:
  - Custom domain/email routing (`mailto:` & HTTP webhooks), zero-permission Android SAF (`OpenDocumentTree`, `OpenDocument`) and `PickVisualMedia`, plus live OkHttp RDAP/WHOIS domain lookup (`https://rdap.org/domain/...`) for registration, expiration, status flags, and nameservers.

## Compliance Scope
To remain eligible for the Google Play Creator Program, custodial cryptocurrency wallets, private key/seed storage or signing, transaction broadcasting, token exchanges/swaps, live bank card/fiat transfer execution, and on-device proof-of-work mining are omitted by default.

## License
Released under the MIT license. See [COPYING](COPYING).
