package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "relay_endpoints")
data class RelayEndpointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val chainName: String,
    val ticker: String,
    val protocolType: String, // "JSON_RPC", "REST_GET", "WEBHOOK"
    val endpointUrl: String,
    val probeMethod: String,
    val probeParamsJson: String,
    val routingTimeoutMs: Int = 8000,
    val retryCount: Int = 1,
    val authHeaderName: String = "",
    val authHeaderValue: String = "",
    val customHeadersText: String = "", // key: value lines
    val lastStatus: String = "Untested",
    val lastLatencyMs: Long? = null,
    val lastResponseSnippet: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "dispatch_messages")
data class DispatchMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val boxType: String, // "OUTBOX" or "INBOX"
    val subject: String,
    val senderDomain: String,
    val senderEmail: String,
    val recipientEmail: String,
    val targetWebhookUrl: String,
    val payloadBody: String,
    val status: String, // "DRAFT", "SENT_EMAIL", "DELIVERED_WEBHOOK", "WEBHOOK_RESPONSE", "ALGOFLOW_LOG", "FAILED"
    val httpStatusCode: Int? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "attached_sources")
data class AttachedSourceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val displayName: String,
    val uriString: String,
    val sourceType: String, // "DIRECTORY", "FILE", "MEDIA"
    val mimeType: String,
    val sizeBytes: Long,
    val previewText: String,
    val attachedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "inspection_history")
data class InspectionHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val toolType: String, // "BECH32", "BASE58", "TX_HEX"
    val inputValue: String,
    val summaryLabel: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "watch_addresses")
data class WatchAddressEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val chainName: String,
    val ticker: String,
    val address: String,
    val formatClassification: String,
    val isValidFormat: Boolean = true,
    val lastObservedBalanceDisplay: String = "Unqueried",
    val confirmedSatoshis: Long = 0L,
    val unconfirmedSatoshis: Long = 0L,
    val txCount: Int = 0,
    val notes: String = "",
    val lastSyncedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "market_quotes")
data class MarketQuoteEntity(
    @PrimaryKey val coinId: String,
    val symbol: String,
    val name: String,
    val priceUsd: Double,
    val change24hPct: Double,
    val marketCapUsd: Double,
    val volume24hUsd: Double,
    val sparklineCsv: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "algo_flows")
data class AlgoFlowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val category: String, // "ORACLE", "WATCHLIST", "RELAY", "HYBRID"
    val stepsCsv: String, // Comma-separated AlgoStepType names
    val mathFormula: String,
    val triggerMode: String = "MANUAL", // "MANUAL", "AUTO_60S", "AUTO_300S"
    val isEnabled: Boolean = true,
    val webhookTargetUrl: String = "",
    val dispatchToInbox: Boolean = true,
    val lastRunStatus: String = "Idle",
    val lastOutputSummary: String = "",
    val lastSha256Proof: String = "",
    val executionCount: Int = 0,
    val lastRunAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "algo_flow_runs")
data class AlgoFlowRunEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val flowId: Long,
    val flowName: String,
    val status: String, // "SUCCESS", "CONDITION_SKIPPED", "FAILED"
    val computedNumericResult: Double? = null,
    val stepTraceText: String,
    val digestSha256: String,
    val durationMs: Long,
    val executedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "wallet_accounts")
data class WalletAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val walletType: String, // "HD_MNEMONIC", "IMPORTED_KEY", "PLAID_LINKED"
    val networkId: String, // WalletNetwork.id
    val derivationPath: String,
    val receiveAddress: String,
    val changeAddress: String,
    val nextAddressIndex: Int = 0,
    val encryptedSecretCiphertext: String = "",
    val encryptedSecretIv: String = "",
    val xpubOrPublicKey: String = "",
    val confirmedBalanceRaw: String = "0", // Sats for BTC, Wei for EVM, Cents for Plaid USD
    val unconfirmedBalanceRaw: String = "0",
    val utxoJsonCache: String = "[]",
    val isBackedUp: Boolean = false,
    val notes: String = "",
    val lastSyncedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "wallet_transactions")
data class WalletTxRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val walletId: Long,
    val direction: String, // "SEND", "RECEIVE", "PLAID_DEPOSIT", "NODE_RPC", "SIGN_MSG"
    val txHash: String,
    val counterpartyAddress: String,
    val amountDisplay: String,
    val feeDisplay: String,
    val status: String, // "CONFIRMED", "BROADCAST", "PENDING", "SIGNED", "FAILED"
    val rawHex: String = "",
    val networkId: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_connectors")
data class CustomConnectorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val connectorType: String, // "WALLET", "WEBHOOK", "RPC_SERVER", "DAPP", "API_SERVICE"
    val endpointOrAddress: String,
    val authHeaderName: String = "",
    val authHeaderValue: String = "",
    val chainOrNetwork: String = "Multi-Chain",
    val statusLabel: String = "Linked",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
