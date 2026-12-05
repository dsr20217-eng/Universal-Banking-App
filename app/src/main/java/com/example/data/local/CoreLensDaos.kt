package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RelayEndpointDao {
    @Query("SELECT * FROM relay_endpoints ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<RelayEndpointEntity>>

    @Query("SELECT * FROM relay_endpoints ORDER BY updatedAt DESC")
    suspend fun getAllSnapshot(): List<RelayEndpointEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: RelayEndpointEntity): Long

    @Update
    suspend fun update(entity: RelayEndpointEntity)

    @Query("DELETE FROM relay_endpoints WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface DispatchMessageDao {
    @Query("SELECT * FROM dispatch_messages ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DispatchMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DispatchMessageEntity): Long

    @Update
    suspend fun update(entity: DispatchMessageEntity)

    @Query("DELETE FROM dispatch_messages WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AttachedSourceDao {
    @Query("SELECT * FROM attached_sources ORDER BY attachedAt DESC")
    fun observeAll(): Flow<List<AttachedSourceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: AttachedSourceEntity): Long

    @Query("DELETE FROM attached_sources WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface InspectionHistoryDao {
    @Query("SELECT * FROM inspection_history ORDER BY createdAt DESC LIMIT 30")
    fun observeRecent(): Flow<List<InspectionHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: InspectionHistoryEntity): Long

    @Query("DELETE FROM inspection_history")
    suspend fun clearAll()
}

@Dao
interface WatchAddressDao {
    @Query("SELECT * FROM watch_addresses ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<WatchAddressEntity>>

    @Query("SELECT * FROM watch_addresses ORDER BY updatedAt DESC")
    suspend fun getAllSnapshot(): List<WatchAddressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: WatchAddressEntity): Long

    @Update
    suspend fun update(entity: WatchAddressEntity)

    @Query("DELETE FROM watch_addresses WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface MarketQuoteDao {
    @Query("SELECT * FROM market_quotes ORDER BY marketCapUsd DESC")
    fun observeAll(): Flow<List<MarketQuoteEntity>>

    @Query("SELECT * FROM market_quotes ORDER BY marketCapUsd DESC")
    suspend fun getAllSnapshot(): List<MarketQuoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<MarketQuoteEntity>)

    @Query("DELETE FROM market_quotes")
    suspend fun clearAll()
}

@Dao
interface AlgoFlowDao {
    @Query("SELECT * FROM algo_flows ORDER BY id ASC")
    fun observeAll(): Flow<List<AlgoFlowEntity>>

    @Query("SELECT * FROM algo_flows ORDER BY id ASC")
    suspend fun getAllSnapshot(): List<AlgoFlowEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: AlgoFlowEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<AlgoFlowEntity>)

    @Update
    suspend fun update(entity: AlgoFlowEntity)

    @Query("DELETE FROM algo_flows WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AlgoFlowRunDao {
    @Query("SELECT * FROM algo_flow_runs ORDER BY executedAt DESC LIMIT 60")
    fun observeRecent(): Flow<List<AlgoFlowRunEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: AlgoFlowRunEntity): Long

    @Query("DELETE FROM algo_flow_runs")
    suspend fun clearAll()
}

@Dao
interface WalletAccountDao {
    @Query("SELECT * FROM wallet_accounts ORDER BY updatedAt DESC, id DESC")
    fun observeAll(): Flow<List<WalletAccountEntity>>

    @Query("SELECT * FROM wallet_accounts ORDER BY updatedAt DESC, id DESC")
    suspend fun getAllSnapshot(): List<WalletAccountEntity>

    @Query("SELECT * FROM wallet_accounts WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): WalletAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: WalletAccountEntity): Long

    @Update
    suspend fun update(entity: WalletAccountEntity)

    @Query("DELETE FROM wallet_accounts WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface WalletTxRecordDao {
    @Query("SELECT * FROM wallet_transactions ORDER BY createdAt DESC LIMIT 120")
    fun observeAll(): Flow<List<WalletTxRecordEntity>>

    @Query("SELECT * FROM wallet_transactions WHERE walletId = :walletId ORDER BY createdAt DESC LIMIT 100")
    fun observeForWallet(walletId: Long): Flow<List<WalletTxRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: WalletTxRecordEntity): Long

    @Query("DELETE FROM wallet_transactions WHERE walletId = :walletId")
    suspend fun deleteForWallet(walletId: Long)
}

@Dao
interface CustomConnectorDao {
    @Query("SELECT * FROM custom_connectors ORDER BY updatedAt DESC, id DESC")
    fun observeAll(): Flow<List<CustomConnectorEntity>>

    @Query("SELECT * FROM custom_connectors ORDER BY updatedAt DESC, id DESC")
    suspend fun getAllSnapshot(): List<CustomConnectorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CustomConnectorEntity): Long

    @Update
    suspend fun update(entity: CustomConnectorEntity)

    @Query("DELETE FROM custom_connectors WHERE id = :id")
    suspend fun deleteById(id: Long)
}
