package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.EndpointConfiguration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.coreLensDataStore: DataStore<Preferences> by preferencesDataStore(name = "corelens_prefs")

data class AutoSavedSettings(
    val lastRpcHost: String = "http://127.0.0.1",
    val lastRpcPort: Int = 8332,
    val lastChainId: String = "main",
    val lastRpcUsername: String = "",
    val lastRpcPassword: String = "",
    val lastRpcAuthHeaderName: String = "",
    val lastRpcAuthHeaderValue: String = "",
    val lastRpcCustomHeaders: String = "",
    val autopilotAutoAuth: Boolean = true,
    val rpcAuthMode: String = "AUTOPILOT",
    val selectedRpcUserId: String = "autopilot_node",
    val autopilotOverrideEnabled: Boolean = true,
    val superuserBypassEnabled: Boolean = false,
    val localhost8332OverrideEnabled: Boolean = true,
    val localhost8332OverrideTargetUrl: String = "",
    val localhost8332AutoFallbackHostBridge: Boolean = true,
    val localhost8332ForceSuperuserHeaders: Boolean = true,
    val modifiedServerAddress: String = "",
    val jumperServerUrl: String = "",
    val jumperOverrideEnabled: Boolean = false,
    val customAutopilotJson: String = "",
    val customDomain: String = "corelens.local",
    val senderEmail: String = "dispatch@corelens.local",
    val recipientEmail: String = EndpointConfiguration.DEFAULT_CONFIG_RECIPIENT_EMAIL,
    val customDeployWebhookUrl: String = "{{PUBLIC_ORIGIN}}/api/deploy",
    val autoSaveHistory: Boolean = true,
    val preferredFiatCurrency: String = "USD",
    val activeEnvironmentId: String = "mainnet_local",
    val algoEngineAutoEnabled: Boolean = true,
    val hasCompletedWalkthrough: Boolean = false,
    val activeWalletId: Long = 0L,
    val walletPinHash: String = "",
    val walletPinSalt: String = "",
    val requireBiometricOnLaunch: Boolean = true,
    val autoSaveMemoryEnabled: Boolean = true,
    val mainBalanceWalletId: Long = 0L,
    val useMainBalanceForAllTx: Boolean = true,
    val lastAutoSavedSnapshotJson: String = "",
    val ftpHost: String = "",
    val ftpPort: Int = 21,
    val ftpUsername: String = "anonymous",
    val ftpRemoteDir: String = "/corelens_state.json",
    val jumperFtpHost: String = "",
    val jumperFtpPort: Int = 21
) {
    val isWalletPinEnabled: Boolean get() = walletPinHash.isNotBlank() && walletPinSalt.isNotBlank()
}

class CoreLensPreferences(private val context: Context) {

    private object Keys {
        val LAST_RPC_HOST = stringPreferencesKey("last_rpc_host")
        val LAST_RPC_PORT = intPreferencesKey("last_rpc_port")
        val LAST_CHAIN_ID = stringPreferencesKey("last_chain_id")
        val LAST_RPC_USERNAME = stringPreferencesKey("last_rpc_username")
        val LAST_RPC_PASSWORD = stringPreferencesKey("last_rpc_password")
        val LAST_RPC_AUTH_HEADER_NAME = stringPreferencesKey("last_rpc_auth_header_name")
        val LAST_RPC_AUTH_HEADER_VALUE = stringPreferencesKey("last_rpc_auth_header_value")
        val LAST_RPC_CUSTOM_HEADERS = stringPreferencesKey("last_rpc_custom_headers")
        val AUTOPILOT_AUTO_AUTH = booleanPreferencesKey("autopilot_auto_auth")
        val RPC_AUTH_MODE = stringPreferencesKey("rpc_auth_mode")
        val SELECTED_RPC_USER_ID = stringPreferencesKey("selected_rpc_user_id")
        val AUTOPILOT_OVERRIDE_ENABLED = booleanPreferencesKey("autopilot_override_enabled")
        val SUPERUSER_BYPASS_ENABLED = booleanPreferencesKey("superuser_bypass_enabled")
        val LOCALHOST_8332_OVERRIDE_ENABLED = booleanPreferencesKey("localhost_8332_override_enabled")
        val LOCALHOST_8332_OVERRIDE_TARGET_URL = stringPreferencesKey("localhost_8332_override_target_url")
        val LOCALHOST_8332_AUTO_FALLBACK_HOST_BRIDGE = booleanPreferencesKey("localhost_8332_auto_fallback_host_bridge")
        val LOCALHOST_8332_FORCE_SUPERUSER_HEADERS = booleanPreferencesKey("localhost_8332_force_superuser_headers")
        val MODIFIED_SERVER_ADDRESS = stringPreferencesKey("modified_server_address")
        val JUMPER_SERVER_URL = stringPreferencesKey("jumper_server_url")
        val JUMPER_OVERRIDE_ENABLED = booleanPreferencesKey("jumper_override_enabled")
        val CUSTOM_AUTOPILOT_JSON = stringPreferencesKey("custom_autopilot_json")
        val CUSTOM_DOMAIN = stringPreferencesKey("custom_domain")
        val SENDER_EMAIL = stringPreferencesKey("sender_email")
        val RECIPIENT_EMAIL = stringPreferencesKey("recipient_email")
        val CUSTOM_DEPLOY_WEBHOOK_URL = stringPreferencesKey("custom_deploy_webhook_url")
        val AUTO_SAVE_HISTORY = booleanPreferencesKey("auto_save_history")
        val PREFERRED_FIAT = stringPreferencesKey("preferred_fiat_currency")
        val ACTIVE_ENVIRONMENT_ID = stringPreferencesKey("active_environment_id")
        val ALGO_ENGINE_AUTO_ENABLED = booleanPreferencesKey("algo_engine_auto_enabled")
        val HAS_COMPLETED_WALKTHROUGH = booleanPreferencesKey("has_completed_walkthrough")
        val ACTIVE_WALLET_ID = androidx.datastore.preferences.core.longPreferencesKey("active_wallet_id")
        val WALLET_PIN_HASH = stringPreferencesKey("wallet_pin_hash")
        val WALLET_PIN_SALT = stringPreferencesKey("wallet_pin_salt")
        val REQUIRE_BIOMETRIC_ON_LAUNCH = booleanPreferencesKey("require_biometric_on_launch")
        val AUTO_SAVE_MEMORY_ENABLED = booleanPreferencesKey("auto_save_memory_enabled")
        val MAIN_BALANCE_WALLET_ID = androidx.datastore.preferences.core.longPreferencesKey("main_balance_wallet_id")
        val USE_MAIN_BALANCE_FOR_ALL_TX = booleanPreferencesKey("use_main_balance_for_all_tx")
        val LAST_AUTOSAVED_SNAPSHOT_JSON = stringPreferencesKey("last_autosaved_snapshot_json")
        val FTP_HOST = stringPreferencesKey("ftp_host")
        val FTP_PORT = intPreferencesKey("ftp_port")
        val FTP_USERNAME = stringPreferencesKey("ftp_username")
        val FTP_REMOTE_DIR = stringPreferencesKey("ftp_remote_dir")
        val JUMPER_FTP_HOST = stringPreferencesKey("jumper_ftp_host")
        val JUMPER_FTP_PORT = intPreferencesKey("jumper_ftp_port")
    }

    val settingsFlow: Flow<AutoSavedSettings> = context.coreLensDataStore.data.map { prefs ->
        val (defaultUser, _) = EndpointConfiguration.defaultRpcCredentials()
        val storedRecipient = prefs[Keys.RECIPIENT_EMAIL]
        AutoSavedSettings(
            lastRpcHost = prefs[Keys.LAST_RPC_HOST] ?: "http://127.0.0.1",
            lastRpcPort = prefs[Keys.LAST_RPC_PORT] ?: 8332,
            lastChainId = prefs[Keys.LAST_CHAIN_ID] ?: "main",
            lastRpcUsername = prefs[Keys.LAST_RPC_USERNAME] ?: defaultUser,
            lastRpcPassword = prefs[Keys.LAST_RPC_PASSWORD] ?: "",
            lastRpcAuthHeaderName = prefs[Keys.LAST_RPC_AUTH_HEADER_NAME] ?: "",
            lastRpcAuthHeaderValue = prefs[Keys.LAST_RPC_AUTH_HEADER_VALUE] ?: "",
            lastRpcCustomHeaders = prefs[Keys.LAST_RPC_CUSTOM_HEADERS] ?: "",
            autopilotAutoAuth = prefs[Keys.AUTOPILOT_AUTO_AUTH] ?: true,
            rpcAuthMode = prefs[Keys.RPC_AUTH_MODE] ?: "AUTOPILOT",
            selectedRpcUserId = prefs[Keys.SELECTED_RPC_USER_ID] ?: "autopilot_node",
            autopilotOverrideEnabled = prefs[Keys.AUTOPILOT_OVERRIDE_ENABLED] ?: true,
            superuserBypassEnabled = prefs[Keys.SUPERUSER_BYPASS_ENABLED] ?: false,
            localhost8332OverrideEnabled = prefs[Keys.LOCALHOST_8332_OVERRIDE_ENABLED] ?: true,
            localhost8332OverrideTargetUrl = prefs[Keys.LOCALHOST_8332_OVERRIDE_TARGET_URL] ?: "",
            localhost8332AutoFallbackHostBridge = prefs[Keys.LOCALHOST_8332_AUTO_FALLBACK_HOST_BRIDGE] ?: true,
            localhost8332ForceSuperuserHeaders = prefs[Keys.LOCALHOST_8332_FORCE_SUPERUSER_HEADERS] ?: true,
            modifiedServerAddress = prefs[Keys.MODIFIED_SERVER_ADDRESS] ?: "",
            jumperServerUrl = prefs[Keys.JUMPER_SERVER_URL] ?: "",
            jumperOverrideEnabled = prefs[Keys.JUMPER_OVERRIDE_ENABLED] ?: false,
            customAutopilotJson = prefs[Keys.CUSTOM_AUTOPILOT_JSON] ?: "",
            customDomain = prefs[Keys.CUSTOM_DOMAIN] ?: "corelens.local",
            senderEmail = prefs[Keys.SENDER_EMAIL] ?: "dispatch@corelens.local",
            recipientEmail = if (storedRecipient.isNullOrBlank()) {
                EndpointConfiguration.DEFAULT_CONFIG_RECIPIENT_EMAIL
            } else {
                storedRecipient
            },
            customDeployWebhookUrl = prefs[Keys.CUSTOM_DEPLOY_WEBHOOK_URL] ?: "{{PUBLIC_ORIGIN}}/api/deploy",
            autoSaveHistory = prefs[Keys.AUTO_SAVE_HISTORY] ?: true,
            preferredFiatCurrency = prefs[Keys.PREFERRED_FIAT] ?: "USD",
            activeEnvironmentId = prefs[Keys.ACTIVE_ENVIRONMENT_ID] ?: "mainnet_local",
            algoEngineAutoEnabled = prefs[Keys.ALGO_ENGINE_AUTO_ENABLED] ?: true,
            hasCompletedWalkthrough = prefs[Keys.HAS_COMPLETED_WALKTHROUGH] ?: false,
            activeWalletId = prefs[Keys.ACTIVE_WALLET_ID] ?: 0L,
            walletPinHash = prefs[Keys.WALLET_PIN_HASH] ?: "",
            walletPinSalt = prefs[Keys.WALLET_PIN_SALT] ?: "",
            requireBiometricOnLaunch = prefs[Keys.REQUIRE_BIOMETRIC_ON_LAUNCH] ?: true,
            autoSaveMemoryEnabled = prefs[Keys.AUTO_SAVE_MEMORY_ENABLED] ?: true,
            mainBalanceWalletId = prefs[Keys.MAIN_BALANCE_WALLET_ID] ?: 0L,
            useMainBalanceForAllTx = prefs[Keys.USE_MAIN_BALANCE_FOR_ALL_TX] ?: true,
            lastAutoSavedSnapshotJson = prefs[Keys.LAST_AUTOSAVED_SNAPSHOT_JSON] ?: "",
            ftpHost = prefs[Keys.FTP_HOST] ?: "",
            ftpPort = prefs[Keys.FTP_PORT] ?: 21,
            ftpUsername = prefs[Keys.FTP_USERNAME] ?: "anonymous",
            ftpRemoteDir = prefs[Keys.FTP_REMOTE_DIR] ?: "/corelens_state.json",
            jumperFtpHost = prefs[Keys.JUMPER_FTP_HOST] ?: "",
            jumperFtpPort = prefs[Keys.JUMPER_FTP_PORT] ?: 21
        )
    }

    suspend fun saveRpcEndpoint(
        host: String,
        port: Int,
        chainId: String,
        username: String? = null,
        password: String? = null,
        autopilotAutoAuth: Boolean? = null,
        authHeaderName: String? = null,
        authHeaderValue: String? = null,
        customHeadersText: String? = null,
        rpcAuthMode: String? = null,
        selectedRpcUserId: String? = null,
        autopilotOverrideEnabled: Boolean? = null,
        superuserBypassEnabled: Boolean? = null,
        localhost8332OverrideEnabled: Boolean? = null,
        localhost8332OverrideTargetUrl: String? = null,
        localhost8332AutoFallbackHostBridge: Boolean? = null,
        localhost8332ForceSuperuserHeaders: Boolean? = null,
        modifiedServerAddress: String? = null,
        jumperServerUrl: String? = null,
        jumperOverrideEnabled: Boolean? = null
    ) {
        context.coreLensDataStore.edit { prefs ->
            prefs[Keys.LAST_RPC_HOST] = host
            prefs[Keys.LAST_RPC_PORT] = port
            prefs[Keys.LAST_CHAIN_ID] = chainId
            if (username != null) prefs[Keys.LAST_RPC_USERNAME] = username
            if (password != null) prefs[Keys.LAST_RPC_PASSWORD] = password
            if (autopilotAutoAuth != null) prefs[Keys.AUTOPILOT_AUTO_AUTH] = autopilotAutoAuth
            if (authHeaderName != null) prefs[Keys.LAST_RPC_AUTH_HEADER_NAME] = authHeaderName
            if (authHeaderValue != null) prefs[Keys.LAST_RPC_AUTH_HEADER_VALUE] = authHeaderValue
            if (customHeadersText != null) prefs[Keys.LAST_RPC_CUSTOM_HEADERS] = customHeadersText
            if (rpcAuthMode != null) prefs[Keys.RPC_AUTH_MODE] = rpcAuthMode
            if (selectedRpcUserId != null) prefs[Keys.SELECTED_RPC_USER_ID] = selectedRpcUserId
            if (autopilotOverrideEnabled != null) prefs[Keys.AUTOPILOT_OVERRIDE_ENABLED] = autopilotOverrideEnabled
            if (superuserBypassEnabled != null) prefs[Keys.SUPERUSER_BYPASS_ENABLED] = superuserBypassEnabled
            if (localhost8332OverrideEnabled != null) prefs[Keys.LOCALHOST_8332_OVERRIDE_ENABLED] = localhost8332OverrideEnabled
            if (localhost8332OverrideTargetUrl != null) prefs[Keys.LOCALHOST_8332_OVERRIDE_TARGET_URL] = localhost8332OverrideTargetUrl
            if (localhost8332AutoFallbackHostBridge != null) prefs[Keys.LOCALHOST_8332_AUTO_FALLBACK_HOST_BRIDGE] = localhost8332AutoFallbackHostBridge
            if (localhost8332ForceSuperuserHeaders != null) prefs[Keys.LOCALHOST_8332_FORCE_SUPERUSER_HEADERS] = localhost8332ForceSuperuserHeaders
            if (modifiedServerAddress != null) prefs[Keys.MODIFIED_SERVER_ADDRESS] = modifiedServerAddress
            if (jumperServerUrl != null) prefs[Keys.JUMPER_SERVER_URL] = jumperServerUrl
            if (jumperOverrideEnabled != null) prefs[Keys.JUMPER_OVERRIDE_ENABLED] = jumperOverrideEnabled
        }
    }

    suspend fun saveLocalhost8332Override(
        enabled: Boolean,
        targetUrl: String,
        autoFallbackHostBridge: Boolean,
        forceSuperuserHeaders: Boolean,
        modifiedServerAddress: String? = null,
        jumperServerUrl: String? = null,
        jumperOverrideEnabled: Boolean? = null
    ) {
        context.coreLensDataStore.edit { prefs ->
            prefs[Keys.LOCALHOST_8332_OVERRIDE_ENABLED] = enabled
            prefs[Keys.LOCALHOST_8332_OVERRIDE_TARGET_URL] = targetUrl
            prefs[Keys.LOCALHOST_8332_AUTO_FALLBACK_HOST_BRIDGE] = autoFallbackHostBridge
            prefs[Keys.LOCALHOST_8332_FORCE_SUPERUSER_HEADERS] = forceSuperuserHeaders
            if (modifiedServerAddress != null) prefs[Keys.MODIFIED_SERVER_ADDRESS] = modifiedServerAddress
            if (jumperServerUrl != null) prefs[Keys.JUMPER_SERVER_URL] = jumperServerUrl
            if (jumperOverrideEnabled != null) prefs[Keys.JUMPER_OVERRIDE_ENABLED] = jumperOverrideEnabled
        }
    }

    suspend fun saveCustomAutopilotJson(rawJson: String) {
        context.coreLensDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_AUTOPILOT_JSON] = rawJson
        }
    }

    suspend fun saveCustomDeployWebhookUrl(url: String) {
        context.coreLensDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_DEPLOY_WEBHOOK_URL] = url
        }
    }

    suspend fun saveDispatchRouting(domain: String, sender: String, recipient: String) {
        context.coreLensDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_DOMAIN] = domain
            prefs[Keys.SENDER_EMAIL] = sender
            prefs[Keys.RECIPIENT_EMAIL] = recipient
        }
    }

    suspend fun setAutoSaveHistory(enabled: Boolean) {
        context.coreLensDataStore.edit { prefs ->
            prefs[Keys.AUTO_SAVE_HISTORY] = enabled
        }
    }

    suspend fun setPreferredFiat(currencyCode: String) {
        context.coreLensDataStore.edit { prefs ->
            prefs[Keys.PREFERRED_FIAT] = currencyCode
        }
    }

    suspend fun setActiveEnvironment(environmentId: String, host: String, port: Int, chainId: String) {
        context.coreLensDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_ENVIRONMENT_ID] = environmentId
            prefs[Keys.LAST_RPC_HOST] = host
            prefs[Keys.LAST_RPC_PORT] = port
            prefs[Keys.LAST_CHAIN_ID] = chainId
        }
    }

    suspend fun setAlgoEngineAutoEnabled(enabled: Boolean) {
        context.coreLensDataStore.edit { prefs ->
            prefs[Keys.ALGO_ENGINE_AUTO_ENABLED] = enabled
        }
    }

    suspend fun setWalkthroughCompleted(completed: Boolean) {
        context.coreLensDataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_WALKTHROUGH] = completed
        }
    }

    suspend fun setActiveWalletId(walletId: Long) {
        context.coreLensDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_WALLET_ID] = walletId
        }
    }

    suspend fun setWalletPin(pinHash: String, pinSalt: String) {
        context.coreLensDataStore.edit { prefs ->
            prefs[Keys.WALLET_PIN_HASH] = pinHash
            prefs[Keys.WALLET_PIN_SALT] = pinSalt
        }
    }

    suspend fun clearWalletPin() {
        context.coreLensDataStore.edit { prefs ->
            prefs[Keys.WALLET_PIN_HASH] = ""
            prefs[Keys.WALLET_PIN_SALT] = ""
        }
    }

    suspend fun setRequireBiometricOnLaunch(enabled: Boolean) {
        context.coreLensDataStore.edit { prefs ->
            prefs[Keys.REQUIRE_BIOMETRIC_ON_LAUNCH] = enabled
        }
    }

    suspend fun setAutoSaveMemoryEnabled(enabled: Boolean) {
        context.coreLensDataStore.edit { prefs ->
            prefs[Keys.AUTO_SAVE_MEMORY_ENABLED] = enabled
        }
    }

    suspend fun setMainBalanceWallet(walletId: Long, useForAllTx: Boolean? = null) {
        context.coreLensDataStore.edit { prefs ->
            prefs[Keys.MAIN_BALANCE_WALLET_ID] = walletId
            if (useForAllTx != null) {
                prefs[Keys.USE_MAIN_BALANCE_FOR_ALL_TX] = useForAllTx
            }
        }
    }

    suspend fun setUseMainBalanceForAllTx(enabled: Boolean) {
        context.coreLensDataStore.edit { prefs ->
            prefs[Keys.USE_MAIN_BALANCE_FOR_ALL_TX] = enabled
        }
    }

    suspend fun saveAutoMemorySnapshotJson(snapshotJson: String) {
        context.coreLensDataStore.edit { prefs ->
            prefs[Keys.LAST_AUTOSAVED_SNAPSHOT_JSON] = snapshotJson
        }
    }

    suspend fun saveFtpSettings(
        host: String,
        port: Int,
        username: String,
        remoteDir: String,
        jumperFtpHost: String? = null,
        jumperFtpPort: Int? = null
    ) {
        context.coreLensDataStore.edit { prefs ->
            prefs[Keys.FTP_HOST] = host
            prefs[Keys.FTP_PORT] = port
            prefs[Keys.FTP_USERNAME] = username
            prefs[Keys.FTP_REMOTE_DIR] = remoteDir
            if (jumperFtpHost != null) prefs[Keys.JUMPER_FTP_HOST] = jumperFtpHost
            if (jumperFtpPort != null) prefs[Keys.JUMPER_FTP_PORT] = jumperFtpPort
        }
    }
}
