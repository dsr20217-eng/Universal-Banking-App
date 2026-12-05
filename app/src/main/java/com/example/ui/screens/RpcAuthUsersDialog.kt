package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.BitcoinChain
import com.example.core.EndpointConfiguration
import com.example.core.RpcCredentialMode
import com.example.core.RpcUserCredentialSpec
import com.example.data.rpc.RpcConnectionConfig
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoreLensTheme
import com.example.ui.theme.MonoTextStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RpcConnectionAndAuthDialog(
    initialConfig: RpcConnectionConfig,
    onDismiss: () -> Unit,
    onAddOrUpdateUser: (RpcUserCredentialSpec) -> Unit,
    onDeleteUser: (String) -> Unit,
    onMoveToModifiedAddress: (String) -> Unit = {},
    onMirrorAllToJumper: (String) -> Unit = {},
    onSaveAndConnect: (
        hostUrl: String,
        portText: String,
        username: String,
        password: String,
        chain: BitcoinChain,
        autopilotAutoAuth: Boolean,
        authHeaderName: String,
        authHeaderValue: String,
        customHeadersText: String,
        authMode: RpcCredentialMode,
        selectedUserId: String,
        autopilotOverride: Boolean,
        superuserBypass: Boolean,
        localhost8332OverrideEnabled: Boolean,
        localhost8332OverrideTargetUrl: String,
        localhost8332AutoFallbackHostBridge: Boolean,
        localhost8332ForceSuperuserHeaders: Boolean,
        modifiedServerAddress: String,
        jumperServerUrl: String,
        jumperOverrideEnabled: Boolean
    ) -> Unit
) {
    var hostUrl by remember { mutableStateOf(initialConfig.hostUrl) }
    var portText by remember { mutableStateOf(initialConfig.port.toString()) }
    var username by remember { mutableStateOf(initialConfig.username) }
    var password by remember { mutableStateOf(initialConfig.password) }
    var selectedChain by remember { mutableStateOf(initialConfig.chain) }
    var autopilotAutoAuth by remember { mutableStateOf(initialConfig.autopilotAutoAuth) }
    var authHeaderName by remember { mutableStateOf(initialConfig.authHeaderName) }
    var authHeaderValue by remember { mutableStateOf(initialConfig.authHeaderValue) }
    var customHeadersText by remember { mutableStateOf(initialConfig.customHeadersText) }
    var authMode by remember { mutableStateOf(initialConfig.authMode) }
    var selectedUserId by remember { mutableStateOf(initialConfig.selectedUserId) }
    var autopilotOverride by remember { mutableStateOf(initialConfig.autopilotOverride) }
    var superuserBypass by remember { mutableStateOf(initialConfig.superuserBypass) }
    var localhost8332OverrideEnabled by remember { mutableStateOf(initialConfig.localhost8332OverrideEnabled) }
    var localhost8332OverrideTargetUrl by remember { mutableStateOf(initialConfig.localhost8332OverrideTargetUrl) }
    var localhost8332AutoFallbackHostBridge by remember { mutableStateOf(initialConfig.localhost8332AutoFallbackHostBridge) }
    var localhost8332ForceSuperuserHeaders by remember { mutableStateOf(initialConfig.localhost8332ForceSuperuserHeaders) }
    var modifiedServerAddress by remember { mutableStateOf(initialConfig.modifiedServerAddress) }
    var jumperServerUrl by remember { mutableStateOf(initialConfig.jumperServerUrl) }
    var jumperOverrideEnabled by remember { mutableStateOf(initialConfig.jumperOverrideEnabled) }

    // Inline add/edit RPC user form
    var showAddUserForm by remember { mutableStateOf(false) }
    var newUserLabel by remember { mutableStateOf("") }
    var newUserRole by remember { mutableStateOf(RpcCredentialMode.CUSTOM) }
    var newUserLogin by remember { mutableStateOf("") }
    var newUserPass by remember { mutableStateOf("") }
    var newUserHeaderName by remember { mutableStateOf("") }
    var newUserHeaderValue by remember { mutableStateOf("") }
    var newUserAllowBypass by remember { mutableStateOf(false) }

    val secrets = remember { EndpointConfiguration.currentSecrets() }
    val activeUser = initialConfig.rpcUsers.firstOrNull { it.id == selectedUserId }
    val liveResolution = remember(
        authMode,
        username,
        password,
        authHeaderName,
        authHeaderValue,
        activeUser,
        autopilotAutoAuth,
        autopilotOverride,
        superuserBypass
    ) {
        EndpointConfiguration.resolveRpcCredentials(
            mode = authMode,
            customUsername = username,
            customPassword = password,
            customAuthHeaderName = authHeaderName,
            customAuthHeaderValue = authHeaderValue,
            profileUsername = activeUser?.username.orEmpty(),
            profilePassword = activeUser?.passwordTemplate.orEmpty(),
            profileAuthHeaderName = activeUser?.authHeaderName.orEmpty(),
            profileAuthHeaderValue = activeUser?.authHeaderValueTemplate.orEmpty(),
            profileAllowBypass = activeUser?.allowBypass ?: false,
            autopilotAutoAuth = autopilotAutoAuth,
            autopilotOverrideEnabled = autopilotOverride,
            superuserBypassEnabled = superuserBypass
        )
    }
    val overrideRoutePreview = remember(
        hostUrl,
        portText,
        localhost8332OverrideEnabled,
        localhost8332OverrideTargetUrl,
        localhost8332AutoFallbackHostBridge,
        modifiedServerAddress,
        jumperServerUrl,
        jumperOverrideEnabled
    ) {
        val normalizedPrimary = EndpointConfiguration.normalizeRpcEndpointUrl(
            hostUrl = hostUrl.ifBlank { "http://127.0.0.1" },
            port = portText.toIntOrNull()?.coerceIn(1, 65535) ?: 8332,
            requireSecrets = false
        )
        EndpointConfiguration.resolveOverrideAndJumperCandidates(
            primaryUrl = normalizedPrimary,
            overrideEnabled = localhost8332OverrideEnabled,
            overrideTargetUrl = localhost8332OverrideTargetUrl,
            modifiedAddress = modifiedServerAddress,
            jumperServerUrl = jumperServerUrl,
            jumperOverrideEnabled = jumperOverrideEnabled,
            autoFallbackHostBridge = localhost8332AutoFallbackHostBridge
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("JSON-RPC Endpoint & Users")
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close dialog")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BitcoinChain.entries.forEach { chain ->
                        FilterChip(
                            selected = selectedChain == chain,
                            onClick = {
                                selectedChain = chain
                                portText = chain.rpcPort.toString()
                            },
                            label = { Text(chain.displayName) },
                            modifier = Modifier.testTag("rpc_chain_${chain.id}")
                        )
                    }
                }

                OutlinedTextField(
                    value = hostUrl,
                    onValueChange = { hostUrl = it },
                    label = { Text("Host / URL (supports {{RPC_ENDPOINT_API_KEY}})") },
                    singleLine = true,
                    textStyle = MonoTextStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rpc_host_input")
                )
                OutlinedTextField(
                    value = portText,
                    onValueChange = { portText = it },
                    label = { Text("RPC Port") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MonoTextStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rpc_port_input")
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("RPC Credential Mode", style = MaterialTheme.typography.titleSmall)
                    StatusPill(
                        label = liveResolution.summary,
                        color = if (liveResolution.appliedMode == RpcCredentialMode.SUPERUSER) {
                            CoreLensTheme.extendedColors.valid
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                }

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rpc_auth_mode_selector")
                ) {
                    RpcCredentialMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = authMode == mode,
                            onClick = {
                                authMode = mode
                                val matched = initialConfig.rpcUsers.firstOrNull { it.role == mode }
                                if (matched != null) {
                                    selectedUserId = matched.id
                                }
                                if (mode == RpcCredentialMode.AUTOPILOT) {
                                    autopilotOverride = true
                                } else if (mode == RpcCredentialMode.SUPERUSER) {
                                    superuserBypass = true
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(idx, RpcCredentialMode.entries.size),
                            modifier = Modifier.testTag("rpc_mode_${mode.id.lowercase()}")
                        ) {
                            Text(
                                text = when (mode) {
                                    RpcCredentialMode.CUSTOM -> "Custom"
                                    RpcCredentialMode.AUTOPILOT -> "Autopilot"
                                    RpcCredentialMode.SUPERUSER -> "Superuser"
                                },
                                maxLines = 1
                            )
                        }
                    }
                }

                // RPC Users selector + Add user button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RPC Users (${initialConfig.rpcUsers.size})",
                        style = MaterialTheme.typography.labelLarge
                    )
                    TextButton(
                        onClick = { showAddUserForm = !showAddUserForm },
                        modifier = Modifier.testTag("rpc_toggle_add_user_button")
                    ) {
                        Icon(
                            Icons.Outlined.PersonAdd,
                            contentDescription = "Add custom RPC user",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (showAddUserForm) "Hide User Form" else "Add RPC User")
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    initialConfig.rpcUsers.forEach { user ->
                        val selected = selectedUserId == user.id
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedUserId = user.id
                                authMode = user.role
                                if (user.role == RpcCredentialMode.CUSTOM) {
                                    if (user.username.isNotBlank()) username = user.username
                                    if (user.passwordTemplate.isNotBlank()) password = user.passwordTemplate
                                }
                                if (user.authHeaderName.isNotBlank()) authHeaderName = user.authHeaderName
                                if (user.authHeaderValueTemplate.isNotBlank()) authHeaderValue = user.authHeaderValueTemplate
                            },
                            label = { Text("${user.label} [${user.role.id}]") },
                            trailingIcon = if (initialConfig.rpcUsers.size > 1 && user.id !in setOf("custom_operator", "autopilot_node", "superuser_admin")) {
                                {
                                    IconButton(
                                        onClick = { onDeleteUser(user.id) },
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Remove RPC user ${user.label}",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            } else null,
                            modifier = Modifier.testTag("rpc_user_chip_${user.id}")
                        )
                    }
                }

                if (showAddUserForm) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Create / Update RPC User Profile", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                RpcCredentialMode.entries.forEach { role ->
                                    FilterChip(
                                        selected = newUserRole == role,
                                        onClick = {
                                            newUserRole = role
                                            newUserAllowBypass = (role == RpcCredentialMode.SUPERUSER)
                                        },
                                        label = { Text(role.id) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = newUserLabel,
                                onValueChange = { newUserLabel = it },
                                label = { Text("Profile Label (e.g.Ops Admin)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("new_rpc_user_label")
                            )
                            OutlinedTextField(
                                value = newUserLogin,
                                onValueChange = { newUserLogin = it },
                                label = { Text("RPC Login / Username") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("new_rpc_user_login")
                            )
                            OutlinedTextField(
                                value = newUserPass,
                                onValueChange = { newUserPass = it },
                                label = { Text("RPC Password (or {{RPC_SUPERUSER_PASSWORD}})") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth().testTag("new_rpc_user_password")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = newUserHeaderName,
                                    onValueChange = { newUserHeaderName = it },
                                    label = { Text("Auth Header") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = newUserHeaderValue,
                                    onValueChange = { newUserHeaderValue = it },
                                    label = { Text("Header Value") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Allow Superuser Bypass", style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = newUserAllowBypass,
                                    onCheckedChange = { newUserAllowBypass = it }
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val cleanLabel = newUserLabel.trim().ifBlank { "${newUserRole.label} User" }
                                    val cleanId = cleanLabel.lowercase().replace("[^a-z0-9]+".toRegex(), "_").trim('_')
                                        .ifBlank { "user_${System.currentTimeMillis() % 10000}" }
                                    val spec = RpcUserCredentialSpec(
                                        id = cleanId,
                                        label = cleanLabel,
                                        role = newUserRole,
                                        username = newUserLogin.trim(),
                                        passwordTemplate = newUserPass,
                                        authHeaderName = newUserHeaderName.trim(),
                                        authHeaderValueTemplate = newUserHeaderValue.trim(),
                                        allowBypass = newUserAllowBypass
                                    )
                                    onAddOrUpdateUser(spec)
                                    selectedUserId = spec.id
                                    authMode = spec.role
                                    username = spec.username
                                    password = spec.passwordTemplate
                                    showAddUserForm = false
                                    newUserLabel = ""
                                    newUserLogin = ""
                                    newUserPass = ""
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("save_new_rpc_user_button")
                            ) {
                                Text("Save User Profile to Config")
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Custom RPC Login / Username") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rpc_user_input")
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Custom RPC Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rpc_password_input")
                )
                OutlinedTextField(
                    value = authHeaderName,
                    onValueChange = { authHeaderName = it },
                    label = { Text("Custom Auth Header Name (e.g. Authorization, X-API-Key)") },
                    singleLine = true,
                    textStyle = MonoTextStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rpc_auth_header_name_input")
                )
                OutlinedTextField(
                    value = authHeaderValue,
                    onValueChange = { authHeaderValue = it },
                    label = { Text("Custom Header Value (e.g. Bearer {{API_SECRET}})") },
                    singleLine = true,
                    textStyle = MonoTextStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rpc_auth_header_value_input")
                )
                OutlinedTextField(
                    value = customHeadersText,
                    onValueChange = { customHeadersText = it },
                    label = { Text("Extra Headers (Key: Value per line)") },
                    minLines = 2,
                    maxLines = 4,
                    textStyle = MonoTextStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rpc_custom_headers_input")
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Autopilot RPC Credentials", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (secrets.rpcUsername != null || secrets.rpcPassword != null || secrets.apiSecret != null) {
                                "Secrets RPC_USERNAME/RPC_PASSWORD/API_SECRET ready."
                            } else {
                                "Fallback to Secrets RPC_USERNAME/RPC_PASSWORD when blank."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autopilotAutoAuth,
                        onCheckedChange = { autopilotAutoAuth = it },
                        modifier = Modifier.testTag("rpc_autopilot_auth_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Autopilot Override", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Force-apply Secrets RPC_USERNAME, RPC_PASSWORD & RPC_ENDPOINT_API_KEY over custom fields.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autopilotOverride,
                        onCheckedChange = { autopilotOverride = it },
                        modifier = Modifier.testTag("rpc_autopilot_override_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Outlined.AdminPanelSettings,
                                contentDescription = "Superuser Credential Bypass",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("Superuser Credential Bypass", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            text = if (secrets.rpcSuperuser != null || secrets.rpcSuperuserPassword != null || secrets.apiSecret != null) {
                                "Armed: RPC_SUPERUSER / RPC_SUPERUSER_PASSWORD & API_SECRET Bearer bypass active."
                            } else {
                                "Prioritizes Superuser login/password + API_SECRET bypass header over Autopilot/Custom."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = superuserBypass,
                        onCheckedChange = { superuserBypass = it },
                        modifier = Modifier.testTag("rpc_superuser_bypass_switch")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "127.0.0.1:8332 Server Access Override",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable 127.0.0.1:8332 Override", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Bypasses loopback isolation with host bridge failover, tunnel target rewrite & forced auth headers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = localhost8332OverrideEnabled,
                        onCheckedChange = { localhost8332OverrideEnabled = it },
                        modifier = Modifier.testTag("rpc_8332_override_switch")
                    )
                }

                if (localhost8332OverrideEnabled) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = localhost8332OverrideTargetUrl.isBlank(),
                            onClick = {
                                localhost8332OverrideTargetUrl = ""
                                localhost8332AutoFallbackHostBridge = true
                            },
                            label = { Text("Auto Cascade") },
                            modifier = Modifier.testTag("rpc_8332_chip_auto")
                        )
                        FilterChip(
                            selected = localhost8332OverrideTargetUrl == "http://10.0.2.2:8332",
                            onClick = { localhost8332OverrideTargetUrl = "http://10.0.2.2:8332" },
                            label = { Text("10.0.2.2:8332 Bridge") },
                            modifier = Modifier.testTag("rpc_8332_chip_bridge")
                        )
                        FilterChip(
                            selected = localhost8332OverrideTargetUrl == "{{PUBLIC_ORIGIN}}",
                            onClick = { localhost8332OverrideTargetUrl = "{{PUBLIC_ORIGIN}}" },
                            label = { Text("{{PUBLIC_ORIGIN}}") },
                            modifier = Modifier.testTag("rpc_8332_chip_origin")
                        )
                    }
                    OutlinedTextField(
                        value = localhost8332OverrideTargetUrl,
                        onValueChange = { localhost8332OverrideTargetUrl = it },
                        label = { Text("Override Target URL (blank = 127.0.0.1:8332 -> 10.0.2.2:8332)") },
                        singleLine = true,
                        textStyle = MonoTextStyle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rpc_8332_override_target_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Fallback to Host Bridge", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Automatically fail over from 127.0.0.1:8332 to 10.0.2.2:8332 & PUBLIC_ORIGIN.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = localhost8332AutoFallbackHostBridge,
                            onCheckedChange = { localhost8332AutoFallbackHostBridge = it },
                            modifier = Modifier.testTag("rpc_8332_fallback_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Force Loopback Auth & Headers", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Inject X-RPC-Override, X-Forwarded-Host, Origin & Superuser credentials for 127.0.0.1:8332.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = localhost8332ForceSuperuserHeaders,
                            onCheckedChange = { localhost8332ForceSuperuserHeaders = it },
                            modifier = Modifier.testTag("rpc_8332_headers_switch")
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Modified Address & Jumper Server",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = modifiedServerAddress,
                    onValueChange = { modifiedServerAddress = it },
                    label = { Text("Modified Server Address (e.g. 10.0.2.2:8332 or https://rpc.example.com)") },
                    singleLine = true,
                    textStyle = MonoTextStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rpc_modified_address_input")
                )
                OutlinedButton(
                    onClick = { onMoveToModifiedAddress(modifiedServerAddress) },
                    enabled = modifiedServerAddress.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("rpc_move_to_modified_button")
                ) {
                    Text("Move Endpoint to Modified Address")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable Jumper Server Routing", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Route JSON-RPC & Relays via Jumper Server with X-Jumper-Server & X-Target-Address headers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = jumperOverrideEnabled,
                        onCheckedChange = { jumperOverrideEnabled = it },
                        modifier = Modifier.testTag("rpc_jumper_switch")
                    )
                }
                OutlinedTextField(
                    value = jumperServerUrl,
                    onValueChange = { jumperServerUrl = it },
                    label = { Text("Jumper Server URL (e.g. https://jumper.example.com or 10.0.2.2:8332)") },
                    singleLine = true,
                    textStyle = MonoTextStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rpc_jumper_server_input")
                )
                OutlinedButton(
                    onClick = { onMirrorAllToJumper(jumperServerUrl) },
                    enabled = jumperServerUrl.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("rpc_mirror_jumper_button")
                ) {
                    Text("Add All Same Connections to Jumper")
                }
                if (localhost8332OverrideEnabled || modifiedServerAddress.isNotBlank() || (jumperOverrideEnabled && jumperServerUrl.isNotBlank())) {
                    Text(
                        text = "Resolved route: ${overrideRoutePreview.joinToString(" -> ")}",
                        style = MonoTextStyle,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveAndConnect(
                        hostUrl,
                        portText,
                        username,
                        password,
                        selectedChain,
                        autopilotAutoAuth,
                        authHeaderName,
                        authHeaderValue,
                        customHeadersText,
                        authMode,
                        selectedUserId,
                        autopilotOverride,
                        superuserBypass,
                        localhost8332OverrideEnabled,
                        localhost8332OverrideTargetUrl,
                        localhost8332AutoFallbackHostBridge,
                        localhost8332ForceSuperuserHeaders,
                        modifiedServerAddress,
                        jumperServerUrl,
                        jumperOverrideEnabled
                    )
                },
                modifier = Modifier.testTag("rpc_save_connect_button")
            ) {
                Text("Save & Connect")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
