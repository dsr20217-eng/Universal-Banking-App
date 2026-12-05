package com.example.data.local

import kotlinx.coroutines.flow.Flow

class CoreLensRepository(
    private val db: CoreLensDatabase,
    val preferences: CoreLensPreferences
) {
    val relays: Flow<List<RelayEndpointEntity>> = db.relayEndpointDao().observeAll()
    val dispatchMessages: Flow<List<DispatchMessageEntity>> = db.dispatchMessageDao().observeAll()
    val attachedSources: Flow<List<AttachedSourceEntity>> = db.attachedSourceDao().observeAll()
    val inspectionHistory: Flow<List<InspectionHistoryEntity>> = db.inspectionHistoryDao().observeRecent()
    val watchAddresses: Flow<List<WatchAddressEntity>> = db.watchAddressDao().observeAll()
    val marketQuotes: Flow<List<MarketQuoteEntity>> = db.marketQuoteDao().observeAll()
    val algoFlows: Flow<List<AlgoFlowEntity>> = db.algoFlowDao().observeAll()
    val algoFlowRuns: Flow<List<AlgoFlowRunEntity>> = db.algoFlowRunDao().observeRecent()
    val walletAccounts: Flow<List<WalletAccountEntity>> = db.walletAccountDao().observeAll()
    val walletTransactions: Flow<List<WalletTxRecordEntity>> = db.walletTxRecordDao().observeAll()
    val customConnectors: Flow<List<CustomConnectorEntity>> = db.customConnectorDao().observeAll()

    suspend fun saveRelay(entity: RelayEndpointEntity): Long {
        return if (entity.id == 0L) {
            db.relayEndpointDao().insert(entity)
        } else {
            db.relayEndpointDao().update(entity)
            entity.id
        }
    }

    suspend fun getRelaysSnapshot(): List<RelayEndpointEntity> = db.relayEndpointDao().getAllSnapshot()

    suspend fun deleteRelay(id: Long) = db.relayEndpointDao().deleteById(id)

    suspend fun saveDispatchMessage(entity: DispatchMessageEntity): Long =
        db.dispatchMessageDao().insert(entity)

    suspend fun updateDispatchMessage(entity: DispatchMessageEntity) =
        db.dispatchMessageDao().update(entity)

    suspend fun deleteDispatchMessage(id: Long) =
        db.dispatchMessageDao().deleteById(id)

    suspend fun saveAttachedSource(entity: AttachedSourceEntity): Long =
        db.attachedSourceDao().insert(entity)

    suspend fun deleteAttachedSource(id: Long) =
        db.attachedSourceDao().deleteById(id)

    suspend fun recordInspection(toolType: String, inputValue: String, summaryLabel: String) {
        if (inputValue.isBlank()) return
        db.inspectionHistoryDao().insert(
            InspectionHistoryEntity(
                toolType = toolType,
                inputValue = inputValue.trim(),
                summaryLabel = summaryLabel
            )
        )
    }

    suspend fun clearInspectionHistory() = db.inspectionHistoryDao().clearAll()

    suspend fun saveWatchAddress(entity: WatchAddressEntity): Long {
        return if (entity.id == 0L) {
            db.watchAddressDao().insert(entity)
        } else {
            db.watchAddressDao().update(entity)
            entity.id
        }
    }

    suspend fun getWatchAddressesSnapshot(): List<WatchAddressEntity> = db.watchAddressDao().getAllSnapshot()

    suspend fun deleteWatchAddress(id: Long) = db.watchAddressDao().deleteById(id)

    suspend fun replaceMarketQuotes(quotes: List<MarketQuoteEntity>) {
        if (quotes.isNotEmpty()) {
            db.marketQuoteDao().upsertAll(quotes)
        }
    }

    suspend fun getMarketQuotesSnapshot(): List<MarketQuoteEntity> = db.marketQuoteDao().getAllSnapshot()

    suspend fun getAlgoFlowsSnapshot(): List<AlgoFlowEntity> = db.algoFlowDao().getAllSnapshot()

    suspend fun saveAlgoFlow(entity: AlgoFlowEntity): Long {
        return if (entity.id == 0L) {
            db.algoFlowDao().insert(entity)
        } else {
            db.algoFlowDao().update(entity)
            entity.id
        }
    }

    suspend fun seedAlgoFlowsIfEmpty(defaults: List<AlgoFlowEntity>) {
        if (db.algoFlowDao().getAllSnapshot().isEmpty() && defaults.isNotEmpty()) {
            db.algoFlowDao().insertAll(defaults)
        }
    }

    suspend fun deleteAlgoFlow(id: Long) = db.algoFlowDao().deleteById(id)

    suspend fun recordAlgoFlowRun(run: AlgoFlowRunEntity): Long = db.algoFlowRunDao().insert(run)

    suspend fun clearAlgoFlowRuns() = db.algoFlowRunDao().clearAll()

    suspend fun saveWalletAccount(entity: WalletAccountEntity): Long {
        return if (entity.id == 0L) {
            db.walletAccountDao().insert(entity)
        } else {
            db.walletAccountDao().update(entity.copy(updatedAt = System.currentTimeMillis()))
            entity.id
        }
    }

    suspend fun getWalletAccountById(id: Long): WalletAccountEntity? = db.walletAccountDao().getById(id)

    suspend fun getWalletAccountsSnapshot(): List<WalletAccountEntity> = db.walletAccountDao().getAllSnapshot()

    suspend fun deleteWalletAccount(id: Long) {
        db.walletTxRecordDao().deleteForWallet(id)
        db.walletAccountDao().deleteById(id)
    }

    suspend fun recordWalletTx(record: WalletTxRecordEntity): Long =
        db.walletTxRecordDao().insert(record)

    suspend fun saveCustomConnector(entity: CustomConnectorEntity): Long {
        return if (entity.id == 0L) {
            db.customConnectorDao().insert(entity)
        } else {
            db.customConnectorDao().update(entity.copy(updatedAt = System.currentTimeMillis()))
            entity.id
        }
    }

    suspend fun getCustomConnectorsSnapshot(): List<CustomConnectorEntity> =
        db.customConnectorDao().getAllSnapshot()

    suspend fun deleteCustomConnector(id: Long) =
        db.customConnectorDao().deleteById(id)
}
