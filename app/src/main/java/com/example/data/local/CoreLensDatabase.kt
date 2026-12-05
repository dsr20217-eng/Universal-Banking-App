package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        RelayEndpointEntity::class,
        DispatchMessageEntity::class,
        AttachedSourceEntity::class,
        InspectionHistoryEntity::class,
        WatchAddressEntity::class,
        MarketQuoteEntity::class,
        AlgoFlowEntity::class,
        AlgoFlowRunEntity::class,
        WalletAccountEntity::class,
        WalletTxRecordEntity::class,
        CustomConnectorEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class CoreLensDatabase : RoomDatabase() {
    abstract fun relayEndpointDao(): RelayEndpointDao
    abstract fun dispatchMessageDao(): DispatchMessageDao
    abstract fun attachedSourceDao(): AttachedSourceDao
    abstract fun inspectionHistoryDao(): InspectionHistoryDao
    abstract fun watchAddressDao(): WatchAddressDao
    abstract fun marketQuoteDao(): MarketQuoteDao
    abstract fun algoFlowDao(): AlgoFlowDao
    abstract fun algoFlowRunDao(): AlgoFlowRunDao
    abstract fun walletAccountDao(): WalletAccountDao
    abstract fun walletTxRecordDao(): WalletTxRecordDao
    abstract fun customConnectorDao(): CustomConnectorDao

    companion object {
        @Volatile
        private var INSTANCE: CoreLensDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `watch_addresses` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `label` TEXT NOT NULL,
                        `chainName` TEXT NOT NULL,
                        `ticker` TEXT NOT NULL,
                        `address` TEXT NOT NULL,
                        `formatClassification` TEXT NOT NULL,
                        `isValidFormat` INTEGER NOT NULL,
                        `lastObservedBalanceDisplay` TEXT NOT NULL,
                        `confirmedSatoshis` INTEGER NOT NULL,
                        `unconfirmedSatoshis` INTEGER NOT NULL,
                        `txCount` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `lastSyncedAt` INTEGER,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `market_quotes` (
                        `coinId` TEXT NOT NULL,
                        `symbol` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `priceUsd` REAL NOT NULL,
                        `change24hPct` REAL NOT NULL,
                        `marketCapUsd` REAL NOT NULL,
                        `volume24hUsd` REAL NOT NULL,
                        `sparklineCsv` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`coinId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `algo_flows` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `stepsCsv` TEXT NOT NULL,
                        `mathFormula` TEXT NOT NULL,
                        `triggerMode` TEXT NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `webhookTargetUrl` TEXT NOT NULL,
                        `dispatchToInbox` INTEGER NOT NULL,
                        `lastRunStatus` TEXT NOT NULL,
                        `lastOutputSummary` TEXT NOT NULL,
                        `lastSha256Proof` TEXT NOT NULL,
                        `executionCount` INTEGER NOT NULL,
                        `lastRunAt` INTEGER,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `algo_flow_runs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `flowId` INTEGER NOT NULL,
                        `flowName` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `computedNumericResult` REAL,
                        `stepTraceText` TEXT NOT NULL,
                        `digestSha256` TEXT NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `executedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `wallet_accounts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `walletType` TEXT NOT NULL,
                        `networkId` TEXT NOT NULL,
                        `derivationPath` TEXT NOT NULL,
                        `receiveAddress` TEXT NOT NULL,
                        `changeAddress` TEXT NOT NULL,
                        `nextAddressIndex` INTEGER NOT NULL,
                        `encryptedSecretCiphertext` TEXT NOT NULL,
                        `encryptedSecretIv` TEXT NOT NULL,
                        `xpubOrPublicKey` TEXT NOT NULL,
                        `confirmedBalanceRaw` TEXT NOT NULL,
                        `unconfirmedBalanceRaw` TEXT NOT NULL,
                        `utxoJsonCache` TEXT NOT NULL,
                        `isBackedUp` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `lastSyncedAt` INTEGER,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `wallet_transactions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `walletId` INTEGER NOT NULL,
                        `direction` TEXT NOT NULL,
                        `txHash` TEXT NOT NULL,
                        `counterpartyAddress` TEXT NOT NULL,
                        `amountDisplay` TEXT NOT NULL,
                        `feeDisplay` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `rawHex` TEXT NOT NULL,
                        `networkId` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_connectors` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `connectorType` TEXT NOT NULL,
                        `endpointOrAddress` TEXT NOT NULL,
                        `authHeaderName` TEXT NOT NULL,
                        `authHeaderValue` TEXT NOT NULL,
                        `chainOrNetwork` TEXT NOT NULL,
                        `statusLabel` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): CoreLensDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CoreLensDatabase::class.java,
                    "corelens_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
