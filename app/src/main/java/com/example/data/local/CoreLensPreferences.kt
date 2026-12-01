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
    val requireBiometricOnLaunch: Boolean = true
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
            requireBiometricOnLaunch = prefs[Keys.REQUIRE_BIOMETRIC_ON_LAUNCH] ?: true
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
        superuserBypassEnabled: Boolean? = null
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
}
