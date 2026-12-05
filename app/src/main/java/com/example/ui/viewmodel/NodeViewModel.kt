package com.example.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.AutopilotConfigManager
import com.example.core.AutopilotNodeSpec
import com.example.core.AutopilotRpcConfig
import com.example.core.BitcoinChain
import com.example.core.CoreLensEnvironmentPreset
import com.example.core.EndpointConfiguration
import com.example.core.LiveIntegrationsBootstrap
import com.example.core.PreconfiguredRpcScript
import com.example.core.RpcCredentialMode
import com.example.core.RpcUserCredentialSpec
import com.example.data.local.CoreLensPreferences
import com.example.data.local.CoreLensRepository
import com.example.data.local.DispatchMessageEntity
import com.example.data.local.RelayEndpointEntity
import com.example.data.rpc.BitcoinRpcClient
import com.example.data.rpc.NodeTelemetryBundle
import com.example.data.rpc.RelayNetworkClient
import com.example.data.rpc.RpcConnectionConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface TelemetryLoadState {
    data object Idle : TelemetryLoadState
    data object Loading : TelemetryLoadState
    data class Success(val bundle: NodeTelemetryBundle) : TelemetryLoadState
    data class Error(val message: String) : TelemetryLoadState
}

sealed interface RpcConsoleState {
    data object Idle : RpcConsoleState
    data object Executing : RpcConsoleState
    data class Result(val outputJson: String) : RpcConsoleState
    data class Error(val message: String) : RpcConsoleState
}

data class NodeUiState(
    val config: RpcConnectionConfig = RpcConnectionConfig(),
    val activeEnvironmentId: String = "mainnet_local",
    val telemetryState: TelemetryLoadState = TelemetryLoadState.Idle,
    val netinfoLevel: Int = 4,
    val outboundOnly: Boolean = false,
    val activeSubTab: Int = 0,
    val rpcMethodInput: String = "getblockchaininfo",
    val rpcParamsInput: String = "",
    val rpcConsoleState: RpcConsoleState = RpcConsoleState.Idle,
    val showConnectionDialog: Boolean = false,
    val autopilotConfig: AutopilotRpcConfig = AutopilotConfigManager.loadDefaultConfig(),
    val isAutopilotRunning: Boolean = false,
    val autopilotStatusMessage: String? = null,
    val showJsonConfigDialog: Boolean = false,
    val jsonConfigDraft: String = "",
    val jsonConfigError: String? = null,
    val activeScriptId: String? = null
)

class NodeViewModel(
    private val repository: CoreLensRepository? = null,
    private val preferences: CoreLensPreferences? = repository?.preferences,
    private val appContext: Context? = null,
    private val rpcClient: BitcoinRpcClient = BitcoinRpcClient(),
    private val relayClient: RelayNetworkClient = RelayNetworkClient()
) : ViewModel() {

    private val _uiState = MutableStateFlow(NodeUiState())
    val uiState: StateFlow<NodeUiState> = _uiState.asStateFlow()

    init {
        val assetConfig = if (appContext != null) {
            AutopilotConfigManager.loadFromAssets(appContext).getOrElse { AutopilotConfigManager.loadDefaultConfig() }
        } else {
            AutopilotConfigManager.loadDefaultConfig()
        }
        _uiState.update {
            it.copy(
                autopilotConfig = assetConfig,
                jsonConfigDraft = assetConfig.rawJson
            )
        }
        viewModelScope.launch {
            if (preferences != null) {
                val saved = preferences.settingsFlow.first()
                val baseConfig = if (saved.customAutopilotJson.isNotBlank()) {
                    AutopilotConfigManager.parseJson(saved.customAutopilotJson).getOrElse { assetConfig }
                } else {
                    assetConfig
                }
                val chain = BitcoinChain.entries.find { it.id == saved.lastChainId } ?: BitcoinChain.MAINNET
                val (secretUser, secretPass) = if (saved.autopilotAutoAuth) {
                    EndpointConfiguration.defaultRpcCredentials()
                } else {
                    "" to ""
                }
                val effectiveAuthHeaderName = saved.lastRpcAuthHeaderName.ifBlank { baseConfig.nodeRpc.authHeaderName }
                val effectiveAuthHeaderValue = saved.lastRpcAuthHeaderValue.ifBlank { baseConfig.nodeRpc.authHeaderValue }
                val effectiveCustomHeaders = saved.lastRpcCustomHeaders.ifBlank { baseConfig.nodeRpc.customHeadersText }
                val effectiveMode = RpcCredentialMode.fromId(saved.rpcAuthMode)
                val syncedConfig = AutopilotConfigManager.withUpdatedNodeRpc(
                    baseConfig,
                    AutopilotNodeSpec(
                        environmentId = saved.activeEnvironmentId,
                        hostUrl = saved.lastRpcHost,
                        port = saved.lastRpcPort,
                        chainId = chain.id,
                        useSecretsAuthFallback = saved.autopilotAutoAuth,
                        authHeaderName = effectiveAuthHeaderName,
                        authHeaderValue = effectiveAuthHeaderValue,
                        customHeadersText = effectiveCustomHeaders,
                        activeUserId = saved.selectedRpcUserId,
                        authMode = effectiveMode,
                        autopilotOverride = saved.autopilotOverrideEnabled,
                        superuserBypass = saved.superuserBypassEnabled,
                        localhost8332OverrideEnabled = saved.localhost8332OverrideEnabled,
                        localhost8332OverrideTargetUrl = saved.localhost8332OverrideTargetUrl,
                        localhost8332AutoFallbackHostBridge = saved.localhost8332AutoFallbackHostBridge,
                        localhost8332ForceSuperuserHeaders = saved.localhost8332ForceSuperuserHeaders,
                        modifiedServerAddress = saved.modifiedServerAddress,
                        jumperServerUrl = saved.jumperServerUrl,
                        jumperOverrideEnabled = saved.jumperOverrideEnabled
                    )
                )
                _uiState.update {
                    it.copy(
                        activeEnvironmentId = saved.activeEnvironmentId,
                        autopilotConfig = syncedConfig,
                        jsonConfigDraft = syncedConfig.rawJson,
                        config = it.config.copy(
                            hostUrl = saved.lastRpcHost,
                            port = saved.lastRpcPort,
                            username = saved.lastRpcUsername.ifBlank { secretUser },
                            password = saved.lastRpcPassword.ifBlank { secretPass },
                            chain = chain,
                            autopilotAutoAuth = saved.autopilotAutoAuth,
                            authHeaderName = effectiveAuthHeaderName,
                            authHeaderValue = effectiveAuthHeaderValue,
                            customHeadersText = effectiveCustomHeaders,
                            authMode = effectiveMode,
                            selectedUserId = saved.selectedRpcUserId,
                            autopilotOverride = saved.autopilotOverrideEnabled,
                            superuserBypass = saved.superuserBypassEnabled,
                            rpcUsers = syncedConfig.rpcUsers,
                            localhost8332OverrideEnabled = saved.localhost8332OverrideEnabled,
                            localhost8332OverrideTargetUrl = saved.localhost8332OverrideTargetUrl,
                            localhost8332AutoFallbackHostBridge = saved.localhost8332AutoFallbackHostBridge,
                            localhost8332ForceSuperuserHeaders = saved.localhost8332ForceSuperuserHeaders,
                            modifiedServerAddress = saved.modifiedServerAddress,
                            jumperServerUrl = saved.jumperServerUrl,
                            jumperOverrideEnabled = saved.jumperOverrideEnabled
                        )
                    )
                }
            }
            autopilotAllConnections(applyNodeSpecFromJson = false)
        }
    }

    fun setSubTab(index: Int) {
        _uiState.update { it.copy(activeSubTab = index) }
    }

    fun setNetinfoLevel(level: Int) {
        _uiState.update { it.copy(netinfoLevel = level.coerceIn(0, 4)) }
    }

    fun setOutboundOnly(outboundOnly: Boolean) {
        _uiState.update { it.copy(outboundOnly = outboundOnly) }
    }

    fun openConnectionDialog(open: Boolean) {
        _uiState.update { it.copy(showConnectionDialog = open) }
    }

    fun openJsonConfigDialog(open: Boolean) {
        _uiState.update { state ->
            state.copy(
                showJsonConfigDialog = open,
                jsonConfigDraft = if (open) state.autopilotConfig.rawJson else state.jsonConfigDraft,
                jsonConfigError = null
            )
        }
    }

    fun updateJsonConfigDraft(raw: String) {
        _uiState.update { it.copy(jsonConfigDraft = raw, jsonConfigError = null) }
    }

    fun resetJsonConfigToAssetDefault() {
        val loaded = if (appContext != null) {
            AutopilotConfigManager.loadFromAssets(appContext).getOrElse { AutopilotConfigManager.loadDefaultConfig() }
        } else {
            AutopilotConfigManager.loadDefaultConfig()
        }
        val spec = loaded.nodeRpc
        val targetChain = BitcoinChain.entries.find { it.id == spec.chainId } ?: BitcoinChain.MAINNET
        val (secretUser, secretPass) = if (spec.useSecretsAuthFallback) {
            EndpointConfiguration.defaultRpcCredentials()
        } else {
            "" to ""
        }
        _uiState.update {
            it.copy(
                autopilotConfig = loaded,
                activeEnvironmentId = spec.environmentId,
                config = RpcConnectionConfig(
                    hostUrl = spec.hostUrl,
                    port = spec.port,
                    username = secretUser,
                    password = secretPass,
                    chain = targetChain,
                    autopilotAutoAuth = spec.useSecretsAuthFallback,
                    authHeaderName = spec.authHeaderName,
                    authHeaderValue = spec.authHeaderValue,
                    customHeadersText = spec.customHeadersText,
                    authMode = spec.authMode,
                    selectedUserId = spec.activeUserId,
                    autopilotOverride = spec.autopilotOverride,
                    superuserBypass = spec.superuserBypass,
                    rpcUsers = loaded.rpcUsers,
                    localhost8332OverrideEnabled = spec.localhost8332OverrideEnabled,
                    localhost8332OverrideTargetUrl = spec.localhost8332OverrideTargetUrl,
                    localhost8332AutoFallbackHostBridge = spec.localhost8332AutoFallbackHostBridge,
                    localhost8332ForceSuperuserHeaders = spec.localhost8332ForceSuperuserHeaders,
                    modifiedServerAddress = spec.modifiedServerAddress,
                    jumperServerUrl = spec.jumperServerUrl,
                    jumperOverrideEnabled = spec.jumperOverrideEnabled
                ),
                jsonConfigDraft = loaded.rawJson,
                jsonConfigError = null,
                autopilotStatusMessage = "Reset to default ${AutopilotConfigManager.ASSET_FILE_NAME} (${loaded.scripts.size} scripts, ${loaded.connectors.size} connectors)."
            )
        }
        viewModelScope.launch {
            preferences?.saveCustomAutopilotJson("")
            preferences?.setActiveEnvironment(spec.environmentId, spec.hostUrl, spec.port, targetChain.id)
            preferences?.saveRpcEndpoint(
                host = spec.hostUrl,
                port = spec.port,
                chainId = targetChain.id,
                username = secretUser,
                password = secretPass,
                autopilotAutoAuth = spec.useSecretsAuthFallback,
                authHeaderName = spec.authHeaderName,
                authHeaderValue = spec.authHeaderValue,
                customHeadersText = spec.customHeadersText,
                rpcAuthMode = spec.authMode.id,
                selectedRpcUserId = spec.activeUserId,
                autopilotOverrideEnabled = spec.autopilotOverride,
                superuserBypassEnabled = spec.superuserBypass,
                localhost8332OverrideEnabled = spec.localhost8332OverrideEnabled,
                localhost8332OverrideTargetUrl = spec.localhost8332OverrideTargetUrl,
                localhost8332AutoFallbackHostBridge = spec.localhost8332AutoFallbackHostBridge,
                localhost8332ForceSuperuserHeaders = spec.localhost8332ForceSuperuserHeaders,
                modifiedServerAddress = spec.modifiedServerAddress,
                jumperServerUrl = spec.jumperServerUrl,
                jumperOverrideEnabled = spec.jumperOverrideEnabled
            )
        }
    }

    fun applyCustomJsonConfig(andRunAutopilot: Boolean = false) {
        val draft = _uiState.value.jsonConfigDraft
        importJsonConfigString(draft, runAutopilot = andRunAutopilot)
    }

    fun importJsonConfigString(raw: String, runAutopilot: Boolean = true): Result<AutopilotRpcConfig> {
        val parsedResult = AutopilotConfigManager.parseJson(raw)
        parsedResult
            .onSuccess { parsed ->
                val nodeSpec = parsed.nodeRpc
                val targetChain = BitcoinChain.entries.find { it.id == nodeSpec.chainId } ?: _uiState.value.config.chain
                val (secretUser, secretPass) = if (nodeSpec.useSecretsAuthFallback) {
                    EndpointConfiguration.defaultRpcCredentials()
                } else {
                    "" to ""
                }
                val currentConfig = _uiState.value.config
                val resolvedUser = currentConfig.username.ifBlank { secretUser }
                val resolvedPass = currentConfig.password.ifBlank { secretPass }
                val updatedConfig = RpcConnectionConfig(
                    hostUrl = nodeSpec.hostUrl,
                    port = nodeSpec.port,
                    username = resolvedUser,
                    password = resolvedPass,
                    chain = targetChain,
                    autopilotAutoAuth = nodeSpec.useSecretsAuthFallback,
                    authHeaderName = nodeSpec.authHeaderName,
                    authHeaderValue = nodeSpec.authHeaderValue,
                    customHeadersText = nodeSpec.customHeadersText,
                    authMode = nodeSpec.authMode,
                    selectedUserId = nodeSpec.activeUserId,
                    autopilotOverride = nodeSpec.autopilotOverride,
                    superuserBypass = nodeSpec.superuserBypass,
                    rpcUsers = parsed.rpcUsers,
                    localhost8332OverrideEnabled = nodeSpec.localhost8332OverrideEnabled,
                    localhost8332OverrideTargetUrl = nodeSpec.localhost8332OverrideTargetUrl,
                    localhost8332AutoFallbackHostBridge = nodeSpec.localhost8332AutoFallbackHostBridge,
                    localhost8332ForceSuperuserHeaders = nodeSpec.localhost8332ForceSuperuserHeaders,
                    modifiedServerAddress = nodeSpec.modifiedServerAddress,
                    jumperServerUrl = nodeSpec.jumperServerUrl,
                    jumperOverrideEnabled = nodeSpec.jumperOverrideEnabled
                )
                _uiState.update {
                    it.copy(
                        autopilotConfig = parsed,
                        activeEnvironmentId = nodeSpec.environmentId,
                        config = updatedConfig,
                        jsonConfigDraft = parsed.rawJson,
                        jsonConfigError = null,
                        showJsonConfigDialog = false,
                        autopilotStatusMessage = "Applied & saved JSON config '${parsed.autopilotProfile}' (${parsed.rpcUsers.size} users, ${parsed.scripts.size} scripts, ${parsed.connectors.size} connectors)."
                    )
                }
                viewModelScope.launch {
                    preferences?.saveCustomAutopilotJson(parsed.rawJson)
                    preferences?.setActiveEnvironment(
                        environmentId = nodeSpec.environmentId,
                        host = nodeSpec.hostUrl,
                        port = nodeSpec.port,
                        chainId = targetChain.id
                    )
                    preferences?.saveRpcEndpoint(
                        host = nodeSpec.hostUrl,
                        port = nodeSpec.port,
                        chainId = targetChain.id,
                        username = resolvedUser,
                        password = resolvedPass,
                        autopilotAutoAuth = nodeSpec.useSecretsAuthFallback,
                        authHeaderName = nodeSpec.authHeaderName,
                        authHeaderValue = nodeSpec.authHeaderValue,
                        customHeadersText = nodeSpec.customHeadersText,
                        rpcAuthMode = nodeSpec.authMode.id,
                        selectedRpcUserId = nodeSpec.activeUserId,
                        autopilotOverrideEnabled = nodeSpec.autopilotOverride,
                        superuserBypassEnabled = nodeSpec.superuserBypass,
                        localhost8332OverrideEnabled = nodeSpec.localhost8332OverrideEnabled,
                        localhost8332OverrideTargetUrl = nodeSpec.localhost8332OverrideTargetUrl,
                        localhost8332AutoFallbackHostBridge = nodeSpec.localhost8332AutoFallbackHostBridge,
                        localhost8332ForceSuperuserHeaders = nodeSpec.localhost8332ForceSuperuserHeaders,
                        modifiedServerAddress = nodeSpec.modifiedServerAddress,
                        jumperServerUrl = nodeSpec.jumperServerUrl,
                        jumperOverrideEnabled = nodeSpec.jumperOverrideEnabled
                    )
                    if (runAutopilot) {
                        autopilotAllConnections(applyNodeSpecFromJson = true)
                    } else {
                        refreshTelemetry()
                    }
                }
            }
            .onFailure { err ->
                _uiState.update {
                    it.copy(jsonConfigError = err.message ?: "Invalid JSON configuration syntax")
                }
            }
        return parsedResult
    }

    fun applyEnvironmentPreset(preset: CoreLensEnvironmentPreset) {
        val current = _uiState.value
        val updatedSpec = current.autopilotConfig.nodeRpc.copy(
            environmentId = preset.id,
            hostUrl = preset.rpcHost,
            port = preset.rpcPort,
            chainId = preset.bitcoinChain.id
        )
        val syncedAutopilot = AutopilotConfigManager.withUpdatedNodeRpc(current.autopilotConfig, updatedSpec)
        _uiState.update {
            it.copy(
                activeEnvironmentId = preset.id,
                autopilotConfig = syncedAutopilot,
                jsonConfigDraft = syncedAutopilot.rawJson,
                config = it.config.copy(
                    hostUrl = preset.rpcHost,
                    port = preset.rpcPort,
                    chain = preset.bitcoinChain
                )
            )
        }
        viewModelScope.launch {
            preferences?.setActiveEnvironment(
                environmentId = preset.id,
                host = preset.rpcHost,
                port = preset.rpcPort,
                chainId = preset.bitcoinChain.id
            )
            preferences?.saveCustomAutopilotJson(syncedAutopilot.rawJson)
        }
    }

    fun addOrUpdateRpcUser(user: RpcUserCredentialSpec) {
        val current = _uiState.value
        val existingList = current.autopilotConfig.rpcUsers
        val updatedList = if (existingList.any { it.id == user.id }) {
            existingList.map { if (it.id == user.id) user else it }
        } else {
            existingList + user
        }
        val updatedSpec = current.autopilotConfig.nodeRpc.copy(
            activeUserId = user.id,
            authMode = user.role
        )
        val syncedAutopilot = AutopilotConfigManager.withUpdatedNodeRpcAndUsers(
            current.autopilotConfig,
            updatedSpec,
            updatedList
        )
        _uiState.update {
            it.copy(
                autopilotConfig = syncedAutopilot,
                jsonConfigDraft = syncedAutopilot.rawJson,
                config = it.config.copy(
                    rpcUsers = updatedList,
                    selectedUserId = user.id,
                    authMode = user.role
                ),
                autopilotStatusMessage = "Saved RPC user profile '${user.label}' (${user.role.id})."
            )
        }
        viewModelScope.launch {
            preferences?.saveCustomAutopilotJson(syncedAutopilot.rawJson)
        }
    }

    fun deleteRpcUser(userId: String) {
        val current = _uiState.value
        val updatedList = current.autopilotConfig.rpcUsers.filterNot { it.id == userId }
        if (updatedList.isEmpty()) return
        val nextActive = if (current.config.selectedUserId == userId) {
            updatedList.first()
        } else {
            updatedList.firstOrNull { it.id == current.config.selectedUserId } ?: updatedList.first()
        }
        val updatedSpec = current.autopilotConfig.nodeRpc.copy(
            activeUserId = nextActive.id,
            authMode = nextActive.role
        )
        val syncedAutopilot = AutopilotConfigManager.withUpdatedNodeRpcAndUsers(
            current.autopilotConfig,
            updatedSpec,
            updatedList
        )
        _uiState.update {
            it.copy(
                autopilotConfig = syncedAutopilot,
                jsonConfigDraft = syncedAutopilot.rawJson,
                config = it.config.copy(
                    rpcUsers = updatedList,
                    selectedUserId = nextActive.id,
                    authMode = nextActive.role
                )
            )
        }
        viewModelScope.launch {
            preferences?.saveCustomAutopilotJson(syncedAutopilot.rawJson)
        }
    }

    fun updateConnectionConfig(
        hostUrl: String,
        portText: String,
        username: String,
        password: String,
        chain: BitcoinChain,
        autopilotAutoAuth: Boolean = _uiState.value.config.autopilotAutoAuth,
        authHeaderName: String = _uiState.value.config.authHeaderName,
        authHeaderValue: String = _uiState.value.config.authHeaderValue,
        customHeadersText: String = _uiState.value.config.customHeadersText,
        authMode: RpcCredentialMode = _uiState.value.config.authMode,
        selectedUserId: String = _uiState.value.config.selectedUserId,
        autopilotOverride: Boolean = _uiState.value.config.autopilotOverride,
        superuserBypass: Boolean = _uiState.value.config.superuserBypass,
        localhost8332OverrideEnabled: Boolean = _uiState.value.config.localhost8332OverrideEnabled,
        localhost8332OverrideTargetUrl: String = _uiState.value.config.localhost8332OverrideTargetUrl,
        localhost8332AutoFallbackHostBridge: Boolean = _uiState.value.config.localhost8332AutoFallbackHostBridge,
        localhost8332ForceSuperuserHeaders: Boolean = _uiState.value.config.localhost8332ForceSuperuserHeaders,
        modifiedServerAddress: String = _uiState.value.config.modifiedServerAddress,
        jumperServerUrl: String = _uiState.value.config.jumperServerUrl,
        jumperOverrideEnabled: Boolean = _uiState.value.config.jumperOverrideEnabled
    ) {
        val cleanHost = hostUrl.trim()
        val port = portText.toIntOrNull()?.coerceIn(1, 65535) ?: chain.rpcPort
        val cleanUser = username.trim()
        val cleanHeaderName = authHeaderName.trim()
        val cleanHeaderVal = authHeaderValue.trim()
        val cleanCustomHeaders = customHeadersText.trim()
        val cleanOverrideTarget = localhost8332OverrideTargetUrl.trim()
        val cleanModifiedAddr = modifiedServerAddress.trim()
        val cleanJumperUrl = jumperServerUrl.trim()

        val current = _uiState.value
        val updatedUsers = if (authMode == RpcCredentialMode.CUSTOM && cleanUser.isNotBlank()) {
            current.autopilotConfig.rpcUsers.map { u ->
                if (u.id == selectedUserId && u.role == RpcCredentialMode.CUSTOM) {
                    u.copy(
                        username = cleanUser,
                        passwordTemplate = password,
                        authHeaderName = cleanHeaderName,
                        authHeaderValueTemplate = cleanHeaderVal
                    )
                } else {
                    u
                }
            }
        } else {
            current.autopilotConfig.rpcUsers
        }

        val updatedSpec = current.autopilotConfig.nodeRpc.copy(
            hostUrl = cleanHost,
            port = port,
            chainId = chain.id,
            useSecretsAuthFallback = autopilotAutoAuth,
            authHeaderName = cleanHeaderName,
            authHeaderValue = cleanHeaderVal,
            customHeadersText = cleanCustomHeaders,
            activeUserId = selectedUserId,
            authMode = authMode,
            autopilotOverride = autopilotOverride,
            superuserBypass = superuserBypass,
            localhost8332OverrideEnabled = localhost8332OverrideEnabled,
            localhost8332OverrideTargetUrl = cleanOverrideTarget,
            localhost8332AutoFallbackHostBridge = localhost8332AutoFallbackHostBridge,
            localhost8332ForceSuperuserHeaders = localhost8332ForceSuperuserHeaders,
            modifiedServerAddress = cleanModifiedAddr,
            jumperServerUrl = cleanJumperUrl,
            jumperOverrideEnabled = jumperOverrideEnabled
        )
        val syncedAutopilot = AutopilotConfigManager.withUpdatedNodeRpcAndUsers(
            current.autopilotConfig,
            updatedSpec,
            updatedUsers
        )

        _uiState.update {
            it.copy(
                autopilotConfig = syncedAutopilot,
                jsonConfigDraft = syncedAutopilot.rawJson,
                config = RpcConnectionConfig(
                    hostUrl = cleanHost,
                    port = port,
                    username = cleanUser,
                    password = password,
                    chain = chain,
                    autopilotAutoAuth = autopilotAutoAuth,
                    authHeaderName = cleanHeaderName,
                    authHeaderValue = cleanHeaderVal,
                    customHeadersText = cleanCustomHeaders,
                    authMode = authMode,
                    selectedUserId = selectedUserId,
                    autopilotOverride = autopilotOverride,
                    superuserBypass = superuserBypass,
                    rpcUsers = updatedUsers,
                    localhost8332OverrideEnabled = localhost8332OverrideEnabled,
                    localhost8332OverrideTargetUrl = cleanOverrideTarget,
                    localhost8332AutoFallbackHostBridge = localhost8332AutoFallbackHostBridge,
                    localhost8332ForceSuperuserHeaders = localhost8332ForceSuperuserHeaders,
                    modifiedServerAddress = cleanModifiedAddr,
                    jumperServerUrl = cleanJumperUrl,
                    jumperOverrideEnabled = jumperOverrideEnabled
                ),
                showConnectionDialog = false,
                autopilotStatusMessage = "Saved ${authMode.label} RPC endpoint $cleanHost:$port (${chain.displayName})."
            )
        }
        viewModelScope.launch {
            preferences?.saveRpcEndpoint(
                host = cleanHost,
                port = port,
                chainId = chain.id,
                username = cleanUser,
                password = password,
                autopilotAutoAuth = autopilotAutoAuth,
                authHeaderName = cleanHeaderName,
                authHeaderValue = cleanHeaderVal,
                customHeadersText = cleanCustomHeaders,
                rpcAuthMode = authMode.id,
                selectedRpcUserId = selectedUserId,
                autopilotOverrideEnabled = autopilotOverride,
                superuserBypassEnabled = superuserBypass,
                localhost8332OverrideEnabled = localhost8332OverrideEnabled,
                localhost8332OverrideTargetUrl = cleanOverrideTarget,
                localhost8332AutoFallbackHostBridge = localhost8332AutoFallbackHostBridge,
                localhost8332ForceSuperuserHeaders = localhost8332ForceSuperuserHeaders,
                modifiedServerAddress = cleanModifiedAddr,
                jumperServerUrl = cleanJumperUrl,
                jumperOverrideEnabled = jumperOverrideEnabled
            )
            preferences?.saveCustomAutopilotJson(syncedAutopilot.rawJson)
        }
        refreshTelemetry()
    }

    fun activateLocalhost8332Override(
        targetUrl: String? = null,
        forceSuperuser: Boolean = true
    ) {
        val current = _uiState.value
        val cfg = current.config
        val resolvedTarget = targetUrl?.trim() ?: cfg.localhost8332OverrideTargetUrl
        val secrets = EndpointConfiguration.currentSecrets()
        val hasSuperuser = forceSuperuser && (secrets.rpcSuperuser != null || secrets.rpcSuperuserPassword != null || secrets.apiSecret != null)
        val nextHost = if (EndpointConfiguration.isLoopback8332Url(cfg.fullEndpointUrl())) cfg.hostUrl else "http://127.0.0.1"
        val nextPort = if (EndpointConfiguration.isLoopback8332Url(cfg.fullEndpointUrl())) cfg.port else 8332

        updateConnectionConfig(
            hostUrl = nextHost,
            portText = nextPort.toString(),
            username = cfg.username,
            password = cfg.password,
            chain = BitcoinChain.MAINNET,
            autopilotAutoAuth = true,
            authHeaderName = cfg.authHeaderName,
            authHeaderValue = cfg.authHeaderValue,
            customHeadersText = cfg.customHeadersText,
            authMode = if (hasSuperuser) RpcCredentialMode.SUPERUSER else RpcCredentialMode.AUTOPILOT,
            selectedUserId = if (hasSuperuser) "superuser_admin" else cfg.selectedUserId,
            autopilotOverride = true,
            superuserBypass = hasSuperuser || cfg.superuserBypass,
            localhost8332OverrideEnabled = true,
            localhost8332OverrideTargetUrl = resolvedTarget,
            localhost8332AutoFallbackHostBridge = true,
            localhost8332ForceSuperuserHeaders = true,
            modifiedServerAddress = cfg.modifiedServerAddress,
            jumperServerUrl = cfg.jumperServerUrl,
            jumperOverrideEnabled = cfg.jumperOverrideEnabled
        )
        _uiState.update { state ->
            val route = state.config.resolvedEndpointCandidates().joinToString(" -> ")
            state.copy(autopilotStatusMessage = "Full Override Armed ($route)")
        }
    }

    fun moveToModifiedAddress(rawModifiedAddress: String) {
        val cleanInput = rawModifiedAddress.trim()
        if (cleanInput.isEmpty()) {
            _uiState.update {
                it.copy(autopilotStatusMessage = "Enter a Modified Server Address (e.g. 10.0.2.2:8332 or https://rpc.example.com) first.")
            }
            return
        }
        val interpolated = EndpointConfiguration.interpolateTemplate(cleanInput, requireSecrets = false)
        val (parsedHost, parsedPort) = EndpointConfiguration.parseAuthorityAndPort(interpolated, defaultPort = _uiState.value.config.port)
        val cfg = _uiState.value.config
        val secrets = EndpointConfiguration.currentSecrets()
        val hasSuperuser = secrets.rpcSuperuser != null || secrets.rpcSuperuserPassword != null || secrets.apiSecret != null

        updateConnectionConfig(
            hostUrl = parsedHost,
            portText = parsedPort.toString(),
            username = cfg.username,
            password = cfg.password,
            chain = cfg.chain,
            autopilotAutoAuth = true,
            authHeaderName = cfg.authHeaderName,
            authHeaderValue = cfg.authHeaderValue,
            customHeadersText = cfg.customHeadersText,
            authMode = if (hasSuperuser) RpcCredentialMode.SUPERUSER else RpcCredentialMode.AUTOPILOT,
            selectedUserId = if (hasSuperuser) "superuser_admin" else cfg.selectedUserId,
            autopilotOverride = true,
            superuserBypass = hasSuperuser || cfg.superuserBypass,
            localhost8332OverrideEnabled = true,
            localhost8332OverrideTargetUrl = interpolated,
            localhost8332AutoFallbackHostBridge = true,
            localhost8332ForceSuperuserHeaders = true,
            modifiedServerAddress = interpolated,
            jumperServerUrl = cfg.jumperServerUrl,
            jumperOverrideEnabled = cfg.jumperOverrideEnabled
        )
        _uiState.update { state ->
            state.copy(autopilotStatusMessage = "Moved active RPC to Modified Address: $parsedHost:$parsedPort")
        }
    }

    fun mirrorAllConnectionsToJumperServer(
        rawJumperUrl: String,
        alsoEnableJumperRouting: Boolean = true
    ) {
        val cleanInput = rawJumperUrl.trim()
        val cfg = _uiState.value.config
        val effectiveJumper = EndpointConfiguration.normalizeCustomTargetUrl(
            cleanInput.ifBlank { cfg.jumperServerUrl }
        )
        if (effectiveJumper.isNullOrBlank()) {
            _uiState.update {
                it.copy(autopilotStatusMessage = "Enter a Jumper Server URL (e.g. https://jumper.example.com or 10.0.2.2:8332).")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAutopilotRunning = true,
                    autopilotStatusMessage = "Cloning all relay, API, wallet & webhook connections to Jumper Server $effectiveJumper…"
                )
            }
            if (alsoEnableJumperRouting) {
                updateConnectionConfig(
                    hostUrl = cfg.hostUrl,
                    portText = cfg.port.toString(),
                    username = cfg.username,
                    password = cfg.password,
                    chain = cfg.chain,
                    autopilotAutoAuth = true,
                    authHeaderName = cfg.authHeaderName,
                    authHeaderValue = cfg.authHeaderValue,
                    customHeadersText = cfg.customHeadersText,
                    authMode = cfg.authMode,
                    selectedUserId = cfg.selectedUserId,
                    autopilotOverride = true,
                    superuserBypass = cfg.superuserBypass,
                    localhost8332OverrideEnabled = true,
                    localhost8332OverrideTargetUrl = cfg.localhost8332OverrideTargetUrl,
                    localhost8332AutoFallbackHostBridge = true,
                    localhost8332ForceSuperuserHeaders = true,
                    modifiedServerAddress = cfg.modifiedServerAddress,
                    jumperServerUrl = effectiveJumper,
                    jumperOverrideEnabled = true
                )
            }

            val repo = repository
            if (repo == null) {
                _uiState.update {
                    it.copy(
                        isAutopilotRunning = false,
                        autopilotStatusMessage = "Jumper Server route $effectiveJumper armed for Node RPC."
                    )
                }
                return@launch
            }

            runCatching {
                LiveIntegrationsBootstrap.mirrorConnectionsToJumperServer(
                    repository = repo,
                    jumperBaseUrl = effectiveJumper,
                    context = appContext
                )
            }.onSuccess { result ->
                _uiState.update {
                    it.copy(
                        isAutopilotRunning = false,
                        autopilotStatusMessage = "Mirrored ${result.totalMirrored} connections to Jumper ${result.jumperBaseUrl} (+${result.addedRelays} relays, ${result.updatedRelays} updated, +${result.addedCustomConnectors} custom)."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isAutopilotRunning = false,
                        autopilotStatusMessage = "Jumper mirror failed: ${err.message}"
                    )
                }
            }
        }
    }

    fun autopilotAllConnections(applyNodeSpecFromJson: Boolean = false) {
        val currentState = _uiState.value
        val apConfig = currentState.autopilotConfig
        val nodeSpec = apConfig.nodeRpc

        val effectiveRpcConfig = if (applyNodeSpecFromJson) {
            val targetChain = BitcoinChain.entries.find { it.id == nodeSpec.chainId } ?: currentState.config.chain
            val (secretUser, secretPass) = if (nodeSpec.useSecretsAuthFallback) {
                EndpointConfiguration.defaultRpcCredentials()
            } else {
                "" to ""
            }
            RpcConnectionConfig(
                hostUrl = nodeSpec.hostUrl,
                port = nodeSpec.port,
                username = currentState.config.username.ifBlank { secretUser },
                password = currentState.config.password.ifBlank { secretPass },
                chain = targetChain,
                autopilotAutoAuth = nodeSpec.useSecretsAuthFallback,
                authHeaderName = nodeSpec.authHeaderName,
                authHeaderValue = nodeSpec.authHeaderValue,
                customHeadersText = nodeSpec.customHeadersText,
                authMode = nodeSpec.authMode,
                selectedUserId = nodeSpec.activeUserId,
                autopilotOverride = nodeSpec.autopilotOverride,
                superuserBypass = nodeSpec.superuserBypass,
                rpcUsers = apConfig.rpcUsers,
                localhost8332OverrideEnabled = nodeSpec.localhost8332OverrideEnabled,
                localhost8332OverrideTargetUrl = nodeSpec.localhost8332OverrideTargetUrl,
                localhost8332AutoFallbackHostBridge = nodeSpec.localhost8332AutoFallbackHostBridge,
                localhost8332ForceSuperuserHeaders = nodeSpec.localhost8332ForceSuperuserHeaders,
                modifiedServerAddress = nodeSpec.modifiedServerAddress,
                jumperServerUrl = nodeSpec.jumperServerUrl,
                jumperOverrideEnabled = nodeSpec.jumperOverrideEnabled
            )
        } else {
            val (secretUser, secretPass) = if (currentState.config.autopilotAutoAuth) {
                EndpointConfiguration.defaultRpcCredentials()
            } else {
                "" to ""
            }
            currentState.config.copy(
                username = currentState.config.username.ifBlank { secretUser },
                password = currentState.config.password.ifBlank { secretPass },
                rpcUsers = apConfig.rpcUsers
            )
        }
        val activeEnvId = if (applyNodeSpecFromJson) nodeSpec.environmentId else currentState.activeEnvironmentId

        _uiState.update {
            it.copy(
                isAutopilotRunning = true,
                activeEnvironmentId = activeEnvId,
                config = effectiveRpcConfig,
                autopilotStatusMessage = "Autopiloting RPC auth (${effectiveRpcConfig.authMode.label}), seeding ${apConfig.connectors.size} connectors & probing…"
            )
        }

        viewModelScope.launch {
            if (applyNodeSpecFromJson) {
                preferences?.setActiveEnvironment(
                    environmentId = activeEnvId,
                    host = effectiveRpcConfig.hostUrl,
                    port = effectiveRpcConfig.port,
                    chainId = effectiveRpcConfig.chain.id
                )
                preferences?.saveRpcEndpoint(
                    host = effectiveRpcConfig.hostUrl,
                    port = effectiveRpcConfig.port,
                    chainId = effectiveRpcConfig.chain.id,
                    username = effectiveRpcConfig.username,
                    password = effectiveRpcConfig.password,
                    autopilotAutoAuth = effectiveRpcConfig.autopilotAutoAuth,
                    authHeaderName = effectiveRpcConfig.authHeaderName,
                    authHeaderValue = effectiveRpcConfig.authHeaderValue,
                    customHeadersText = effectiveRpcConfig.customHeadersText,
                    rpcAuthMode = effectiveRpcConfig.authMode.id,
                    selectedRpcUserId = effectiveRpcConfig.selectedUserId,
                    autopilotOverrideEnabled = effectiveRpcConfig.autopilotOverride,
                    superuserBypassEnabled = effectiveRpcConfig.superuserBypass,
                    localhost8332OverrideEnabled = effectiveRpcConfig.localhost8332OverrideEnabled,
                    localhost8332OverrideTargetUrl = effectiveRpcConfig.localhost8332OverrideTargetUrl,
                    localhost8332AutoFallbackHostBridge = effectiveRpcConfig.localhost8332AutoFallbackHostBridge,
                    localhost8332ForceSuperuserHeaders = effectiveRpcConfig.localhost8332ForceSuperuserHeaders,
                    modifiedServerAddress = effectiveRpcConfig.modifiedServerAddress,
                    jumperServerUrl = effectiveRpcConfig.jumperServerUrl,
                    jumperOverrideEnabled = effectiveRpcConfig.jumperOverrideEnabled
                )
            }

            var seededCount = 0
            var okCount = 0
            var totalProbed = 0

            val repo = repository
            if (repo != null) {
                val bootstrap = LiveIntegrationsBootstrap.bootstrapIntoRepository(repo, appContext)
                seededCount += bootstrap.addedConnectors
                val existing = repo.getRelaysSnapshot()
                apConfig.connectors.forEach { spec ->
                    if (!LiveIntegrationsBootstrap.isLegacyTestConnector(spec)) {
                        val alreadySaved = existing.any {
                            it.endpointUrl.equals(spec.endpointUrl, ignoreCase = true) &&
                                it.probeMethod.equals(spec.probeMethod, ignoreCase = true)
                        }
                        if (!alreadySaved) {
                            repo.saveRelay(spec.copy(updatedAt = System.currentTimeMillis()))
                            seededCount++
                        }
                    }
                }
                val allRelays = repo.getRelaysSnapshot()
                for (relay in allRelays) {
                    totalProbed++
                    val probe = relayClient.probeEndpoint(relay)
                    if (probe.success) okCount++
                    repo.saveRelay(
                        relay.copy(
                            lastStatus = probe.statusLabel,
                            lastLatencyMs = probe.latencyMs,
                            lastResponseSnippet = probe.responseSnippet,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            }

            _uiState.update { it.copy(telemetryState = TelemetryLoadState.Loading) }
            val nodeResult = rpcClient.fetchTelemetry(effectiveRpcConfig)
            nodeResult
                .onSuccess { bundle ->
                    _uiState.update { it.copy(telemetryState = TelemetryLoadState.Success(bundle)) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            telemetryState = TelemetryLoadState.Error(
                                err.message ?: "Unable to connect to ${effectiveRpcConfig.fullEndpointUrl()}"
                            )
                        )
                    }
                }

            val authSummary = if (effectiveRpcConfig.username.isNotBlank() || effectiveRpcConfig.password.isNotBlank()) {
                "RPC BasicAuth armed"
            } else if (effectiveRpcConfig.authHeaderName.isNotBlank()) {
                "Custom Header (${effectiveRpcConfig.authHeaderName})"
            } else {
                "RPC open/unauthenticated"
            }
            val nodeLabel = if (nodeResult.isSuccess) "Node online" else "Node standby"
            _uiState.update {
                it.copy(
                    isAutopilotRunning = false,
                    autopilotStatusMessage = "Autopilot complete: $authSummary · $nodeLabel · $okCount/$totalProbed connectors HTTP 2xx ($seededCount newly added)"
                )
            }
        }
    }

    fun applyPreconfiguredScript(script: PreconfiguredRpcScript, executeNow: Boolean = false) {
        _uiState.update {
            it.copy(
                activeSubTab = 1,
                activeScriptId = script.id,
                rpcMethodInput = script.method,
                rpcParamsInput = script.paramsJson
            )
        }
        if (executeNow) {
            executeScript(script)
        }
    }

    private fun executeScript(script: PreconfiguredRpcScript) {
        val state = _uiState.value
        val isBitcoinCore = script.ecosystem.contains("Bitcoin", ignoreCase = true) &&
            script.protocolType == "JSON_RPC" &&
            script.endpointUrl.isBlank()
        if (isBitcoinCore) {
            executeRpcCommand()
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(rpcConsoleState = RpcConsoleState.Executing) }
            val probeEntity = if (script.endpointUrl.isNotBlank()) {
                RelayEndpointEntity(
                    name = script.title,
                    chainName = script.ecosystem,
                    ticker = "RPC",
                    protocolType = script.protocolType,
                    endpointUrl = script.endpointUrl.trim(),
                    probeMethod = script.method,
                    probeParamsJson = script.paramsJson,
                    authHeaderName = script.authHeaderName,
                    authHeaderValue = script.authHeaderValue,
                    customHeadersText = script.customHeadersText
                )
            } else {
                val matchingRelay = repository?.getRelaysSnapshot()?.firstOrNull { relay ->
                    relay.probeMethod.equals(script.method, ignoreCase = true) ||
                        relay.chainName.contains(script.ecosystem.substringBefore(" "), ignoreCase = true)
                } ?: state.autopilotConfig.connectors.firstOrNull { conn ->
                    conn.probeMethod.equals(script.method, ignoreCase = true) ||
                        conn.chainName.contains(script.ecosystem.substringBefore(" "), ignoreCase = true) ||
                        (script.protocolType == "REST_POST" && conn.protocolType == "REST_POST")
                }

                if (matchingRelay == null) {
                    _uiState.update {
                        it.copy(
                            rpcConsoleState = RpcConsoleState.Error(
                                "No connector endpoint matched '${script.title}'. Specify endpointUrl in JSON or tap Re-Run Autopilot."
                            )
                        )
                    }
                    return@launch
                }

                matchingRelay.copy(
                    protocolType = script.protocolType,
                    probeMethod = script.method,
                    probeParamsJson = script.paramsJson,
                    authHeaderName = script.authHeaderName.ifBlank { matchingRelay.authHeaderName },
                    authHeaderValue = script.authHeaderValue.ifBlank { matchingRelay.authHeaderValue },
                    customHeadersText = script.customHeadersText.ifBlank { matchingRelay.customHeadersText }
                )
            }

            val result = relayClient.probeEndpoint(probeEntity)
            if (result.success) {
                _uiState.update {
                    it.copy(
                        rpcConsoleState = RpcConsoleState.Result(
                            "// ${script.title} (${probeEntity.endpointUrl} · ${result.statusLabel} · ${result.latencyMs}ms)\n${result.responseSnippet}"
                        )
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        rpcConsoleState = RpcConsoleState.Error(
                            "${script.title} (${result.statusLabel}): ${result.responseSnippet}"
                        )
                    )
                }
            }
        }
    }

    fun launchEmailAllConfig(onReady: (Intent) -> Unit) {
        viewModelScope.launch {
            val state = _uiState.value
            val savedPrefs = preferences?.settingsFlow?.first()
            val relays = repository?.getRelaysSnapshot().orEmpty()
            val recipient = savedPrefs?.recipientEmail?.ifBlank { null }
                ?: EndpointConfiguration.DEFAULT_CONFIG_RECIPIENT_EMAIL
            val customDomain = savedPrefs?.customDomain ?: "corelens.local"
            val sender = savedPrefs?.senderEmail ?: "dispatch@corelens.local"

            val report = AutopilotConfigManager.buildSanitizedConfigExportReport(
                config = state.autopilotConfig,
                activeHostUrl = state.config.hostUrl,
                activePort = state.config.port,
                activeChainId = state.config.chain.id,
                activeEnvironmentId = state.activeEnvironmentId,
                autopilotAutoAuth = state.config.autopilotAutoAuth,
                customAuthHeaderName = state.config.authHeaderName,
                customAuthHeaderValue = state.config.authHeaderValue,
                customHeadersText = state.config.customHeadersText,
                customDomain = customDomain,
                senderEmail = sender,
                recipientEmail = recipient,
                savedRelays = relays
            )
            val subject = "CoreLens JSON-RPC, API & Integration Config (${state.autopilotConfig.autopilotProfile})"

            repository?.saveDispatchMessage(
                DispatchMessageEntity(
                    boxType = "OUTBOX",
                    subject = subject,
                    senderDomain = customDomain,
                    senderEmail = sender,
                    recipientEmail = recipient,
                    targetWebhookUrl = "",
                    payloadBody = report,
                    status = "SENT_EMAIL"
                )
            )
            _uiState.update {
                it.copy(autopilotStatusMessage = "Prepared sanitized config export email to $recipient & logged to Outbox.")
            }

            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:${Uri.encode(recipient)}")
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, report)
            }
            onReady(intent)
        }
    }

    fun refreshTelemetry() {
        val currentConfig = _uiState.value.config
        viewModelScope.launch {
            _uiState.update { it.copy(telemetryState = TelemetryLoadState.Loading) }
            rpcClient.fetchTelemetry(currentConfig)
                .onSuccess { bundle ->
                    _uiState.update { it.copy(telemetryState = TelemetryLoadState.Success(bundle)) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            telemetryState = TelemetryLoadState.Error(
                                err.message ?: "Unable to connect to ${currentConfig.fullEndpointUrl()}"
                            )
                        )
                    }
                }
        }
    }

    fun updateRpcMethod(method: String) {
        _uiState.update { it.copy(rpcMethodInput = method, activeScriptId = null) }
    }

    fun updateRpcParams(params: String) {
        _uiState.update { it.copy(rpcParamsInput = params) }
    }

    fun executeRpcCommand() {
        val state = _uiState.value
        val activeScript = state.autopilotConfig.scripts.find { it.id == state.activeScriptId }
        if (activeScript != null &&
            !(activeScript.ecosystem.contains("Bitcoin", ignoreCase = true) &&
                activeScript.protocolType == "JSON_RPC" &&
                activeScript.endpointUrl.isBlank())
        ) {
            executeScript(
                activeScript.copy(
                    method = state.rpcMethodInput,
                    paramsJson = state.rpcParamsInput
                )
            )
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(rpcConsoleState = RpcConsoleState.Executing) }
            rpcClient.executeFullRpc(state.config, state.rpcMethodInput, state.rpcParamsInput)
                .onSuccess { json ->
                    _uiState.update { it.copy(rpcConsoleState = RpcConsoleState.Result(json)) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(rpcConsoleState = RpcConsoleState.Error(err.message ?: "RPC execution failed"))
                    }
                }
        }
    }

    class Factory(
        private val repository: CoreLensRepository,
        private val appContext: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NodeViewModel(
                repository = repository,
                preferences = repository.preferences,
                appContext = appContext
            ) as T
        }
    }
}

