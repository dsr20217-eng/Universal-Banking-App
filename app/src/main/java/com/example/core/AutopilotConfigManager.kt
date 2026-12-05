package com.example.core

import android.content.Context
import com.example.data.local.RelayEndpointEntity

data class PreconfiguredRpcScript(
    val id: String,
    val title: String,
    val ecosystem: String,
    val protocolType: String,
    val method: String,
    val paramsJson: String,
    val description: String,
    val endpointUrl: String = "",
    val authHeaderName: String = "",
    val authHeaderValue: String = "",
    val customHeadersText: String = ""
)

data class RpcUserCredentialSpec(
    val id: String,
    val label: String,
    val role: RpcCredentialMode,
    val username: String = "",
    val passwordTemplate: String = "",
    val authHeaderName: String = "",
    val authHeaderValueTemplate: String = "",
    val allowBypass: Boolean = false
)

data class AutopilotNodeSpec(
    val environmentId: String,
    val hostUrl: String,
    val port: Int,
    val chainId: String,
    val useSecretsAuthFallback: Boolean,
    val authHeaderName: String = "",
    val authHeaderValue: String = "",
    val customHeadersText: String = "",
    val activeUserId: String = "autopilot_node",
    val authMode: RpcCredentialMode = RpcCredentialMode.AUTOPILOT,
    val autopilotOverride: Boolean = true,
    val superuserBypass: Boolean = false,
    val localhost8332OverrideEnabled: Boolean = true,
    val localhost8332OverrideTargetUrl: String = "",
    val localhost8332AutoFallbackHostBridge: Boolean = true,
    val localhost8332ForceSuperuserHeaders: Boolean = true,
    val modifiedServerAddress: String = "",
    val jumperServerUrl: String = "",
    val jumperOverrideEnabled: Boolean = false
)

data class AutopilotRpcConfig(
    val schemaVersion: String,
    val autopilotProfile: String,
    val description: String,
    val nodeRpc: AutopilotNodeSpec,
    val rpcUsers: List<RpcUserCredentialSpec> = AutopilotConfigManager.DEFAULT_RPC_USERS,
    val scripts: List<PreconfiguredRpcScript>,
    val connectors: List<RelayEndpointEntity>,
    val rawJson: String
)

/**
 * Loads, validates, and applies CoreLens JSON RPC configuration & preconfigured scripts
 * from assets/autopilot_rpc_config.json or user-supplied JSON payloads.
 * Uses a self-contained pure-Kotlin JSON parser so config validation also runs in JVM unit tests.
 */
object AutopilotConfigManager {

    const val ASSET_FILE_NAME = "autopilot_rpc_config.json"

    val DEFAULT_RPC_USERS: List<RpcUserCredentialSpec> = listOf(
        RpcUserCredentialSpec(
            id = "custom_operator",
            label = "Custom Operator Login",
            role = RpcCredentialMode.CUSTOM,
            username = "",
            passwordTemplate = "",
            authHeaderName = "",
            authHeaderValueTemplate = "",
            allowBypass = false
        ),
        RpcUserCredentialSpec(
            id = "autopilot_node",
            label = "Autopilot Override Node",
            role = RpcCredentialMode.AUTOPILOT,
            username = "{{RPC_USERNAME}}",
            passwordTemplate = "{{RPC_PASSWORD}}",
            authHeaderName = "X-API-Key",
            authHeaderValueTemplate = "{{RPC_ENDPOINT_API_KEY}}",
            allowBypass = false
        ),
        RpcUserCredentialSpec(
            id = "superuser_admin",
            label = "Superuser Admin Bypass",
            role = RpcCredentialMode.SUPERUSER,
            username = "{{RPC_SUPERUSER}}",
            passwordTemplate = "{{RPC_SUPERUSER_PASSWORD}}",
            authHeaderName = "Authorization",
            authHeaderValueTemplate = "Bearer {{API_SECRET}}",
            allowBypass = true
        )
    )

    fun loadFromAssets(context: Context): Result<AutopilotRpcConfig> = runCatching {
        val raw = context.assets.open(ASSET_FILE_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
        parseJson(raw).getOrThrow()
    }.recoverCatching {
        parseJson(FALLBACK_JSON).getOrThrow()
    }

    fun loadDefaultConfig(): AutopilotRpcConfig = parseJson(FALLBACK_JSON).getOrThrow()

    fun parseJson(rawJson: String): Result<AutopilotRpcConfig> = runCatching {
        val parsed = MiniJsonParser(rawJson).parseRootObject()
        val nodeObj = parsed.obj("nodeRpc")
        val nodeSpec = AutopilotNodeSpec(
            environmentId = nodeObj?.str("environmentId")?.ifBlank { null } ?: "mainnet_local",
            hostUrl = nodeObj?.str("hostUrl")?.ifBlank { null } ?: "http://127.0.0.1",
            port = (nodeObj?.int("port") ?: 8332).coerceIn(1, 65535),
            chainId = nodeObj?.str("chainId")?.ifBlank { null } ?: "main",
            useSecretsAuthFallback = nodeObj?.bool("useSecretsAuthFallback") ?: true,
            authHeaderName = nodeObj?.str("authHeaderName") ?: "",
            authHeaderValue = nodeObj?.str("authHeaderValue") ?: "",
            customHeadersText = nodeObj?.str("customHeadersText") ?: "",
            activeUserId = nodeObj?.str("activeUserId")?.ifBlank { null } ?: "autopilot_node",
            authMode = RpcCredentialMode.fromId(nodeObj?.str("authMode")),
            autopilotOverride = nodeObj?.bool("autopilotOverride") ?: true,
            superuserBypass = nodeObj?.bool("superuserBypass") ?: false,
            localhost8332OverrideEnabled = nodeObj?.bool("localhost8332OverrideEnabled") ?: true,
            localhost8332OverrideTargetUrl = nodeObj?.str("localhost8332OverrideTargetUrl") ?: "",
            localhost8332AutoFallbackHostBridge = nodeObj?.bool("localhost8332AutoFallbackHostBridge") ?: true,
            localhost8332ForceSuperuserHeaders = nodeObj?.bool("localhost8332ForceSuperuserHeaders") ?: true,
            modifiedServerAddress = nodeObj?.str("modifiedServerAddress") ?: "",
            jumperServerUrl = nodeObj?.str("jumperServerUrl") ?: "",
            jumperOverrideEnabled = nodeObj?.bool("jumperOverrideEnabled") ?: false
        )

        val parsedUsers = parsed.arr("rpcUsers").mapIndexedNotNull { i, item ->
            val obj = item as? JsonNode.Obj ?: return@mapIndexedNotNull null
            val role = RpcCredentialMode.fromId(obj.str("role"))
            RpcUserCredentialSpec(
                id = obj.str("id")?.ifBlank { null } ?: "rpc_user_$i",
                label = obj.str("label")?.ifBlank { null } ?: "RPC User ${i + 1}",
                role = role,
                username = obj.str("username") ?: "",
                passwordTemplate = obj.str("passwordTemplate") ?: obj.str("password") ?: "",
                authHeaderName = obj.str("authHeaderName") ?: "",
                authHeaderValueTemplate = obj.str("authHeaderValueTemplate") ?: obj.str("authHeaderValue") ?: "",
                allowBypass = obj.bool("allowBypass") ?: (role == RpcCredentialMode.SUPERUSER)
            )
        }.ifEmpty { DEFAULT_RPC_USERS }

        val scripts = parsed.arr("preconfiguredScripts").mapIndexedNotNull { i, item ->
            val obj = item as? JsonNode.Obj ?: return@mapIndexedNotNull null
            PreconfiguredRpcScript(
                id = obj.str("id") ?: "script_$i",
                title = obj.str("title") ?: "RPC Script ${i + 1}",
                ecosystem = obj.str("ecosystem") ?: "Bitcoin Core",
                protocolType = obj.str("protocolType") ?: "JSON_RPC",
                method = obj.str("method") ?: "getblockchaininfo",
                paramsJson = obj.str("paramsJson") ?: "[]",
                description = obj.str("description") ?: "",
                endpointUrl = obj.str("endpointUrl") ?: "",
                authHeaderName = obj.str("authHeaderName") ?: "",
                authHeaderValue = obj.str("authHeaderValue") ?: "",
                customHeadersText = obj.str("customHeadersText") ?: ""
            )
        }

        val connectors = parsed.arr("autopilotConnectors").mapIndexedNotNull { i, item ->
            val obj = item as? JsonNode.Obj ?: return@mapIndexedNotNull null
            val url = obj.str("endpointUrl")?.trim().orEmpty()
            if (url.isEmpty()) return@mapIndexedNotNull null
            RelayEndpointEntity(
                name = obj.str("name") ?: "Autopilot Connector ${i + 1}",
                chainName = obj.str("chainName") ?: "Bitcoin",
                ticker = obj.str("ticker") ?: "BTC",
                protocolType = obj.str("protocolType") ?: "JSON_RPC",
                endpointUrl = url,
                probeMethod = obj.str("probeMethod") ?: "getblockchaininfo",
                probeParamsJson = obj.str("probeParamsJson") ?: "[]",
                routingTimeoutMs = (obj.int("routingTimeoutMs") ?: 8000).coerceIn(1000, 60000),
                retryCount = (obj.int("retryCount") ?: 1).coerceIn(1, 3),
                authHeaderName = obj.str("authHeaderName") ?: "",
                authHeaderValue = obj.str("authHeaderValue") ?: "",
                customHeadersText = obj.str("customHeadersText") ?: ""
            )
        }

        AutopilotRpcConfig(
            schemaVersion = parsed.str("schemaVersion") ?: "1.0",
            autopilotProfile = parsed.str("autopilotProfile") ?: "CoreLens-Autopilot-Standard",
            description = parsed.str("description") ?: "Autopilot JSON-RPC configuration",
            nodeRpc = nodeSpec,
            rpcUsers = parsedUsers,
            scripts = scripts,
            connectors = connectors,
            rawJson = parsed.prettyPrint(0)
        )
    }

    fun withUpdatedNodeRpc(
        config: AutopilotRpcConfig,
        nodeRpc: AutopilotNodeSpec
    ): AutopilotRpcConfig = withUpdatedNodeRpcAndUsers(config, nodeRpc, config.rpcUsers)

    fun withUpdatedNodeRpcAndUsers(
        config: AutopilotRpcConfig,
        nodeRpc: AutopilotNodeSpec,
        rpcUsers: List<RpcUserCredentialSpec>
    ): AutopilotRpcConfig {
        val updatedRawJson = runCatching {
            val root = MiniJsonParser(config.rawJson).parseRootObject()
            val existingNode = root.obj("nodeRpc")?.fields ?: linkedMapOf()
            val newNodeFields = LinkedHashMap<String, JsonNode>(existingNode).apply {
                put("environmentId", JsonNode.Str(nodeRpc.environmentId))
                put("hostUrl", JsonNode.Str(nodeRpc.hostUrl))
                put("port", JsonNode.Num(nodeRpc.port.coerceIn(1, 65535).toString()))
                put("chainId", JsonNode.Str(nodeRpc.chainId))
                put("useSecretsAuthFallback", JsonNode.Bool(nodeRpc.useSecretsAuthFallback))
                put("activeUserId", JsonNode.Str(nodeRpc.activeUserId))
                put("authMode", JsonNode.Str(nodeRpc.authMode.id))
                put("autopilotOverride", JsonNode.Bool(nodeRpc.autopilotOverride))
                put("superuserBypass", JsonNode.Bool(nodeRpc.superuserBypass))
                put("localhost8332OverrideEnabled", JsonNode.Bool(nodeRpc.localhost8332OverrideEnabled))
                if (nodeRpc.localhost8332OverrideTargetUrl.isNotBlank()) {
                    put("localhost8332OverrideTargetUrl", JsonNode.Str(nodeRpc.localhost8332OverrideTargetUrl))
                } else {
                    remove("localhost8332OverrideTargetUrl")
                }
                put("localhost8332AutoFallbackHostBridge", JsonNode.Bool(nodeRpc.localhost8332AutoFallbackHostBridge))
                put("localhost8332ForceSuperuserHeaders", JsonNode.Bool(nodeRpc.localhost8332ForceSuperuserHeaders))
                if (nodeRpc.modifiedServerAddress.isNotBlank()) {
                    put("modifiedServerAddress", JsonNode.Str(nodeRpc.modifiedServerAddress))
                } else {
                    remove("modifiedServerAddress")
                }
                if (nodeRpc.jumperServerUrl.isNotBlank()) {
                    put("jumperServerUrl", JsonNode.Str(nodeRpc.jumperServerUrl))
                } else {
                    remove("jumperServerUrl")
                }
                put("jumperOverrideEnabled", JsonNode.Bool(nodeRpc.jumperOverrideEnabled))
                if (nodeRpc.authHeaderName.isNotBlank()) {
                    put("authHeaderName", JsonNode.Str(nodeRpc.authHeaderName))
                } else {
                    remove("authHeaderName")
                }
                if (nodeRpc.authHeaderValue.isNotBlank()) {
                    put("authHeaderValue", JsonNode.Str(nodeRpc.authHeaderValue))
                } else {
                    remove("authHeaderValue")
                }
                if (nodeRpc.customHeadersText.isNotBlank()) {
                    put("customHeadersText", JsonNode.Str(nodeRpc.customHeadersText))
                } else {
                    remove("customHeadersText")
                }
            }
            val usersArr = JsonNode.Arr(
                rpcUsers.map { u ->
                    JsonNode.Obj(
                        linkedMapOf(
                            "id" to JsonNode.Str(u.id),
                            "label" to JsonNode.Str(u.label),
                            "role" to JsonNode.Str(u.role.id),
                            "username" to JsonNode.Str(u.username),
                            "passwordTemplate" to JsonNode.Str(u.passwordTemplate),
                            "authHeaderName" to JsonNode.Str(u.authHeaderName),
                            "authHeaderValueTemplate" to JsonNode.Str(u.authHeaderValueTemplate),
                            "allowBypass" to JsonNode.Bool(u.allowBypass)
                        )
                    )
                }
            )
            val newRootFields = LinkedHashMap<String, JsonNode>(root.fields).apply {
                put("nodeRpc", JsonNode.Obj(newNodeFields))
                put("rpcUsers", usersArr)
            }
            JsonNode.Obj(newRootFields).prettyPrint(0)
        }.getOrElse { config.rawJson }

        return config.copy(
            nodeRpc = nodeRpc,
            rpcUsers = rpcUsers,
            rawJson = updatedRawJson
        )
    }

    fun redactSecretValueForExport(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val isTemplate = trimmed.contains("{{") || trimmed.contains("\${")
        return if (isTemplate) trimmed else "<REDACTED_LITERAL_TOKEN>"
    }

    private fun redactCustomHeadersBlockForExport(raw: String): String {
        if (raw.isBlank()) return ""
        return raw.lines().filter { it.isNotBlank() }.joinToString("\n") { line ->
            val idx = line.indexOf(':')
            if (idx > 0) {
                val k = line.substring(0, idx).trim()
                val v = line.substring(idx + 1).trim()
                "$k: ${redactSecretValueForExport(v)}"
            } else {
                redactSecretValueForExport(line)
            }
        }
    }

    private fun redactJsonNodeForExport(node: JsonNode): JsonNode = when (node) {
        is JsonNode.Obj -> {
            val out = LinkedHashMap<String, JsonNode>(node.fields.size)
            node.fields.forEach { (k, v) ->
                val sanitizedChild = when {
                    k.equals("customHeadersText", ignoreCase = true) && v is JsonNode.Str ->
                        JsonNode.Str(redactCustomHeadersBlockForExport(v.value))
                    (k.equals("authHeaderValue", ignoreCase = true) ||
                        k.equals("authHeaderValueTemplate", ignoreCase = true) ||
                        k.equals("password", ignoreCase = true) ||
                        k.equals("passwordTemplate", ignoreCase = true) ||
                        k.equals("secret", ignoreCase = true) ||
                        k.equals("secretKey", ignoreCase = true) ||
                        k.equals("publishableKey", ignoreCase = true) ||
                        k.equals("accessToken", ignoreCase = true) ||
                        k.equals("apiKey", ignoreCase = true)) && v is JsonNode.Str ->
                        JsonNode.Str(redactSecretValueForExport(v.value))
                    else -> redactJsonNodeForExport(v)
                }
                out[k] = sanitizedChild
            }
            JsonNode.Obj(out)
        }
        is JsonNode.Arr -> JsonNode.Arr(node.items.map { redactJsonNodeForExport(it) })
        else -> node
    }

    fun redactJsonForExport(rawJson: String): String = runCatching {
        val root = MiniJsonParser(rawJson).parseRootObject()
        redactJsonNodeForExport(root).prettyPrint(0)
    }.getOrElse { rawJson }

    fun buildSanitizedConfigExportReport(
        config: AutopilotRpcConfig,
        activeHostUrl: String,
        activePort: Int,
        activeChainId: String,
        activeEnvironmentId: String,
        autopilotAutoAuth: Boolean,
        customAuthHeaderName: String = "",
        customAuthHeaderValue: String = "",
        customHeadersText: String = "",
        customDomain: String = "corelens.local",
        senderEmail: String = "dispatch@corelens.local",
        recipientEmail: String = EndpointConfiguration.DEFAULT_CONFIG_RECIPIENT_EMAIL,
        savedRelays: List<RelayEndpointEntity> = emptyList(),
        provider: EndpointConfiguration.SecretProvider? = null
    ): String {
        val secretBindings = LiveIntegrationsBootstrap.inspectSecretBindings(provider)
        val allLinks = LiveIntegrationsBootstrap.allConfiguredLinks(
            includeWebhooksIfOriginSet = false,
            provider = provider
        )
        val magicStatus = MagicProductionConfig.inspectProductionReadiness(provider = provider)
        return buildString {
            appendLine("=== CoreLens Live Endpoint, API & Integration Config ===")
            appendLine("Profile: ${config.autopilotProfile} (schema ${config.schemaVersion})")
            appendLine("Environment: $activeEnvironmentId")
            appendLine("Magic Config: ${magicStatus.summaryLine}")
            appendLine("Routing: domain=$customDomain | sender=$senderEmail | recipient=$recipientEmail")
            appendLine()
            appendLine("--- Active JSON-RPC Node Endpoint ---")
            appendLine("Endpoint: ${EndpointConfiguration.normalizeRpcEndpointUrl(activeHostUrl, activePort, requireSecrets = false)}")
            appendLine("Chain ID: $activeChainId | Auth Mode: ${config.nodeRpc.authMode.id} | Autopilot Auth: $autopilotAutoAuth | Autopilot Override: ${config.nodeRpc.autopilotOverride} | Superuser Bypass: ${config.nodeRpc.superuserBypass}")
            appendLine("127.0.0.1:8332 Override: enabled=${config.nodeRpc.localhost8332OverrideEnabled} | autoBridge=${config.nodeRpc.localhost8332AutoFallbackHostBridge} | forceHeaders=${config.nodeRpc.localhost8332ForceSuperuserHeaders} | target=${config.nodeRpc.localhost8332OverrideTargetUrl.ifBlank { "<auto-cascade>" }}")
            if (config.nodeRpc.modifiedServerAddress.isNotBlank() || config.nodeRpc.jumperServerUrl.isNotBlank()) {
                appendLine("Modified/Jumper Routing: modified=${config.nodeRpc.modifiedServerAddress.ifBlank { "<none>" }} | jumperEnabled=${config.nodeRpc.jumperOverrideEnabled} | jumper=${config.nodeRpc.jumperServerUrl.ifBlank { "<none>" }}")
            }
            if (customAuthHeaderName.isNotBlank()) {
                appendLine("Custom Auth Header: $customAuthHeaderName: ${redactSecretValueForExport(customAuthHeaderValue)}")
            }
            if (customHeadersText.isNotBlank()) {
                appendLine("Custom Headers:")
                redactCustomHeadersBlockForExport(customHeadersText).lines().forEach { line ->
                    appendLine("  $line")
                }
            }
            appendLine()
            appendLine("--- RPC User Auth Profiles (${config.rpcUsers.size}, Secrets Redacted) ---")
            config.rpcUsers.forEach { u ->
                val activeTag = if (u.id == config.nodeRpc.activeUserId) " [ACTIVE]" else ""
                appendLine("• ${u.label}$activeTag (${u.role.id}) user=${u.username.ifBlank { "<manual>" }} pass=${redactSecretValueForExport(u.passwordTemplate)} bypass=${u.allowBypass}")
            }
            appendLine()
            appendLine("--- Secrets Panel Bindings Status (Values Never Exported) ---")
            secretBindings.forEach { b ->
                val stateLabel = if (b.isConfigured) "Configured" else "Secrets Panel Unset"
                appendLine("• ${b.envKey} -> ${b.buildConfigField} [$stateLabel] (${b.category}: ${b.injectionTarget})")
            }
            appendLine()
            appendLine("--- Configured APIs, Tokens, Bank Rails, Webhooks & Providers (${allLinks.size}) ---")
            allLinks.forEach { link ->
                appendLine("• [${link.category}] ${link.name} (${link.chainName}/${link.ticker}) -> ${link.protocolType} ${link.endpointUrl} [${link.probeMethod}]")
            }
            if (savedRelays.isNotEmpty()) {
                appendLine()
                appendLine("--- Active Room Relays (${savedRelays.size}) ---")
                savedRelays.forEach { r ->
                    appendLine("• ${r.name} (${r.chainName}) -> ${r.protocolType} ${r.endpointUrl} | Status: ${r.lastStatus}")
                }
            }
            appendLine()
            appendLine("--- Active autopilot_rpc_config.json (Sanitized) ---")
            appendLine(redactJsonForExport(config.rawJson))
        }
    }

    private sealed interface JsonNode {
        data class Obj(val fields: LinkedHashMap<String, JsonNode>) : JsonNode {
            fun obj(key: String): Obj? = fields[key] as? Obj
            fun arr(key: String): List<JsonNode> = (fields[key] as? Arr)?.items ?: emptyList()
            fun str(key: String): String? = (fields[key] as? Str)?.value
            fun int(key: String): Int? = (fields[key] as? Num)?.raw?.toDoubleOrNull()?.toInt()
            fun bool(key: String): Boolean? = (fields[key] as? Bool)?.value
        }

        data class Arr(val items: List<JsonNode>) : JsonNode
        data class Str(val value: String) : JsonNode
        data class Num(val raw: String) : JsonNode
        data class Bool(val value: Boolean) : JsonNode
        data object Null : JsonNode

        fun prettyPrint(indent: Int): String = when (this) {
            is Obj -> if (fields.isEmpty()) "{}" else buildString {
                val pad = "  ".repeat(indent + 1)
                val closePad = "  ".repeat(indent)
                append("{\n")
                fields.entries.forEachIndexed { idx, (k, v) ->
                    append(pad).append('"').append(escapeJson(k)).append("\": ").append(v.prettyPrint(indent + 1))
                    if (idx < fields.size - 1) append(',')
                    append('\n')
                }
                append(closePad).append('}')
            }
            is Arr -> if (items.isEmpty()) "[]" else buildString {
                val pad = "  ".repeat(indent + 1)
                val closePad = "  ".repeat(indent)
                append("[\n")
                items.forEachIndexed { idx, item ->
                    append(pad).append(item.prettyPrint(indent + 1))
                    if (idx < items.size - 1) append(',')
                    append('\n')
                }
                append(closePad).append(']')
            }
            is Str -> "\"${escapeJson(value)}\""
            is Num -> raw
            is Bool -> value.toString()
            Null -> "null"
        }
    }

    private fun escapeJson(s: String): String = buildString(s.length) {
        s.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    private class MiniJsonParser(private val src: String) {
        private var pos = 0

        fun parseRootObject(): JsonNode.Obj {
            skipWhitespace()
            val node = parseValue()
            skipWhitespace()
            if (pos < src.length) {
                throw IllegalArgumentException("Unexpected trailing characters at index $pos")
            }
            return node as? JsonNode.Obj
                ?: throw IllegalArgumentException("JSON configuration root must be an object { ... }")
        }

        private fun parseValue(): JsonNode {
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON input")
            return when (val ch = src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> JsonNode.Str(parseString())
                't', 'f' -> parseBool()
                'n' -> parseNull()
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected character '$ch' at index $pos")
            }
        }

        private fun parseObject(): JsonNode.Obj {
            pos++ // skip '{'
            skipWhitespace()
            val map = linkedMapOf<String, JsonNode>()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return JsonNode.Obj(map)
            }
            while (true) {
                skipWhitespace()
                if (pos >= src.length || src[pos] != '"') {
                    throw IllegalArgumentException("Expected string key at index $pos")
                }
                val key = parseString()
                skipWhitespace()
                if (pos >= src.length || src[pos] != ':') {
                    throw IllegalArgumentException("Expected ':' after key '$key' at index $pos")
                }
                pos++
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (pos >= src.length) throw IllegalArgumentException("Unterminated JSON object")
                when (src[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return JsonNode.Obj(map)
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at index $pos")
                }
            }
        }

        private fun parseArray(): JsonNode.Arr {
            pos++ // skip '['
            skipWhitespace()
            val list = mutableListOf<JsonNode>()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return JsonNode.Arr(list)
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                if (pos >= src.length) throw IllegalArgumentException("Unterminated JSON array")
                when (src[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return JsonNode.Arr(list)
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at index $pos")
                }
            }
        }

        private fun parseString(): String {
            pos++ // skip '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Unterminated escape sequence")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) throw IllegalArgumentException("Invalid unicode escape")
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Invalid escape '\\$esc'")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated JSON string")
        }

        private fun parseBool(): JsonNode.Bool {
            return if (src.startsWith("true", pos)) {
                pos += 4
                JsonNode.Bool(true)
            } else if (src.startsWith("false", pos)) {
                pos += 5
                JsonNode.Bool(false)
            } else {
                throw IllegalArgumentException("Invalid boolean literal at index $pos")
            }
        }

        private fun parseNull(): JsonNode.Null {
            if (src.startsWith("null", pos)) {
                pos += 4
                return JsonNode.Null
            }
            throw IllegalArgumentException("Invalid null literal at index $pos")
        }

        private fun parseNumber(): JsonNode.Num {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos] in '0'..'9') pos++
            if (pos < src.length && src[pos] == '.') {
                pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos] in '0'..'9') pos++
            }
            val raw = src.substring(start, pos)
            if (raw.isEmpty() || raw == "-") throw IllegalArgumentException("Invalid number at index $start")
            return JsonNode.Num(raw)
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }

    private const val FALLBACK_JSON = """
{
  "schemaVersion": "2.0",
  "autopilotProfile": "CoreLens-Live-Mainnet-Autopilot",
  "description": "Live production multi-chain JSON-RPC scripts, explorers, FX/Market oracles, and Plaid Production bank connectors for CoreLens.",
  "nodeRpc": {
    "environmentId": "mainnet_local",
    "hostUrl": "http://127.0.0.1",
    "port": 8332,
    "chainId": "main",
    "useSecretsAuthFallback": true,
    "activeUserId": "autopilot_node",
    "authMode": "AUTOPILOT",
    "autopilotOverride": true,
    "superuserBypass": false,
    "localhost8332OverrideEnabled": true,
    "localhost8332AutoFallbackHostBridge": true,
    "localhost8332ForceSuperuserHeaders": true
  },
  "rpcUsers": [
    {
      "id": "custom_operator",
      "label": "Custom Operator Login",
      "role": "CUSTOM",
      "username": "",
      "passwordTemplate": "",
      "authHeaderName": "",
      "authHeaderValueTemplate": "",
      "allowBypass": false
    },
    {
      "id": "autopilot_node",
      "label": "Autopilot Override Node",
      "role": "AUTOPILOT",
      "username": "{{RPC_USERNAME}}",
      "passwordTemplate": "{{RPC_PASSWORD}}",
      "authHeaderName": "X-API-Key",
      "authHeaderValueTemplate": "{{RPC_ENDPOINT_API_KEY}}",
      "allowBypass": false
    },
    {
      "id": "superuser_admin",
      "label": "Superuser Admin Bypass",
      "role": "SUPERUSER",
      "username": "{{RPC_SUPERUSER}}",
      "passwordTemplate": "{{RPC_SUPERUSER_PASSWORD}}",
      "authHeaderName": "Authorization",
      "authHeaderValueTemplate": "Bearer {{API_SECRET}}",
      "allowBypass": true
    }
  ],
  "preconfiguredScripts": [
    {
      "id": "btc_blockchain_info",
      "title": "Bitcoin Chain Info",
      "ecosystem": "Bitcoin Core",
      "protocolType": "JSON_RPC",
      "method": "getblockchaininfo",
      "paramsJson": "[]",
      "description": "Queries active mainnet chain, block/header height, verification progress, and softforks."
    },
    {
      "id": "btc_network_info",
      "title": "Network & Relay Fee (-getinfo)",
      "ecosystem": "Bitcoin Core",
      "protocolType": "JSON_RPC",
      "method": "getnetworkinfo",
      "paramsJson": "[]",
      "description": "Returns node version, connections, local addresses, and relay fee floor."
    },
    {
      "id": "btc_peer_telemetry",
      "title": "Peer Matrix (-netinfo)",
      "ecosystem": "Bitcoin Core",
      "protocolType": "JSON_RPC",
      "method": "getpeerinfo",
      "paramsJson": "[]",
      "description": "Inspects connected peers, BIP-324 v2 transport state, ping latency, and services."
    },
    {
      "id": "btc_mempool_info",
      "title": "Mempool Load",
      "ecosystem": "Bitcoin Core",
      "protocolType": "JSON_RPC",
      "method": "getmempoolinfo",
      "paramsJson": "[]",
      "description": "Checks unconfirmed tx count, mempool bytes, and memory usage."
    },
    {
      "id": "btc_smart_fee_6",
      "title": "Smart Fee (6 Blocks)",
      "ecosystem": "Bitcoin Core",
      "protocolType": "JSON_RPC",
      "method": "estimatesmartfee",
      "paramsJson": "[6]",
      "description": "Estimates fee rate in BTC/kvB for confirmation within 6 blocks."
    },
    {
      "id": "btc_node_addresses",
      "title": "Known Peer Addresses (-addrinfo)",
      "ecosystem": "Bitcoin Core",
      "protocolType": "JSON_RPC",
      "method": "getnodeaddresses",
      "paramsJson": "[8]",
      "description": "Samples known peer addresses across IPv4, IPv6, Tor, I2P, and CJDNS."
    },
    {
      "id": "evm_block_number",
      "title": "EVM Block Height",
      "ecosystem": "Ethereum / EVM",
      "protocolType": "JSON_RPC",
      "method": "eth_blockNumber",
      "paramsJson": "[]",
      "description": "Queries latest hex block number on any live EVM JSON-RPC endpoint."
    },
    {
      "id": "evm_gas_price",
      "title": "EVM Gas Price",
      "ecosystem": "Ethereum / EVM",
      "protocolType": "JSON_RPC",
      "method": "eth_gasPrice",
      "paramsJson": "[]",
      "description": "Queries current live gas price in wei from an EVM JSON-RPC node."
    },
    {
      "id": "sol_health",
      "title": "Solana Node Health",
      "ecosystem": "Solana",
      "protocolType": "JSON_RPC",
      "method": "getHealth",
      "paramsJson": "[]",
      "description": "Checks Solana Mainnet RPC node sync health."
    },
    {
      "id": "plaid_live_institutions",
      "title": "Plaid Production Institutions",
      "ecosystem": "Plaid Live",
      "protocolType": "REST_POST",
      "method": "POST /institutions/get",
      "paramsJson": "{\"client_id\":\"{{PLAID_CLIENT_ID}}\",\"secret\":\"{{PLAID_SECRET}}\",\"count\":10,\"offset\":0,\"country_codes\":[\"US\",\"GB\",\"CA\"]}",
      "description": "Queries live Plaid Production banking institutions using PLAID_CLIENT_ID & PLAID_SECRET."
    }
  ],
  "autopilotConnectors": [
    {
      "name": "Mempool.space Bitcoin Mainnet",
      "chainName": "Bitcoin",
      "ticker": "BTC",
      "protocolType": "REST_GET",
      "endpointUrl": "https://mempool.space/api",
      "probeMethod": "GET /v1/fees/recommended",
      "probeParamsJson": "[]",
      "routingTimeoutMs": 8000,
      "retryCount": 2
    },
    {
      "name": "Ethereum Mainnet Live RPC",
      "chainName": "Ethereum",
      "ticker": "ETH",
      "protocolType": "JSON_RPC",
      "endpointUrl": "https://ethereum-rpc.publicnode.com",
      "probeMethod": "eth_blockNumber",
      "probeParamsJson": "[]",
      "routingTimeoutMs": 8000,
      "retryCount": 2
    },
    {
      "name": "Polygon PoS Mainnet Live RPC",
      "chainName": "Polygon",
      "ticker": "MATIC",
      "protocolType": "JSON_RPC",
      "endpointUrl": "https://polygon-bor-rpc.publicnode.com",
      "probeMethod": "eth_blockNumber",
      "probeParamsJson": "[]",
      "routingTimeoutMs": 8000,
      "retryCount": 2
    },
    {
      "name": "Arbitrum One Mainnet Live RPC",
      "chainName": "Arbitrum",
      "ticker": "ETH",
      "protocolType": "JSON_RPC",
      "endpointUrl": "https://arbitrum-one-rpc.publicnode.com",
      "probeMethod": "eth_blockNumber",
      "probeParamsJson": "[]",
      "routingTimeoutMs": 8000,
      "retryCount": 2
    },
    {
      "name": "Base Mainnet Live RPC",
      "chainName": "Base",
      "ticker": "ETH",
      "protocolType": "JSON_RPC",
      "endpointUrl": "https://base-rpc.publicnode.com",
      "probeMethod": "eth_blockNumber",
      "probeParamsJson": "[]",
      "routingTimeoutMs": 8000,
      "retryCount": 2
    },
    {
      "name": "BNB Smart Chain Mainnet RPC",
      "chainName": "BNB Chain",
      "ticker": "BNB",
      "protocolType": "JSON_RPC",
      "endpointUrl": "https://bsc-rpc.publicnode.com",
      "probeMethod": "eth_blockNumber",
      "probeParamsJson": "[]",
      "routingTimeoutMs": 8000,
      "retryCount": 2
    },
    {
      "name": "Avalanche C-Chain Mainnet RPC",
      "chainName": "Avalanche",
      "ticker": "AVAX",
      "protocolType": "JSON_RPC",
      "endpointUrl": "https://avalanche-c-chain-rpc.publicnode.com",
      "probeMethod": "eth_blockNumber",
      "probeParamsJson": "[]",
      "routingTimeoutMs": 8000,
      "retryCount": 2
    },
    {
      "name": "Litecoin.space Mainnet Explorer",
      "chainName": "Litecoin",
      "ticker": "LTC",
      "protocolType": "REST_GET",
      "endpointUrl": "https://litecoinspace.org/api",
      "probeMethod": "GET /v1/fees/recommended",
      "probeParamsJson": "[]",
      "routingTimeoutMs": 8000,
      "retryCount": 2
    },
    {
      "name": "Dogecoin BlockCypher Mainnet",
      "chainName": "Dogecoin",
      "ticker": "DOGE",
      "protocolType": "REST_GET",
      "endpointUrl": "https://api.blockcypher.com/v1/doge/main",
      "probeMethod": "GET /",
      "probeParamsJson": "[]",
      "routingTimeoutMs": 8000,
      "retryCount": 1
    },
    {
      "name": "Solana Mainnet-Beta Live RPC",
      "chainName": "Solana",
      "ticker": "SOL",
      "protocolType": "JSON_RPC",
      "endpointUrl": "https://api.mainnet-beta.solana.com",
      "probeMethod": "getHealth",
      "probeParamsJson": "[]",
      "routingTimeoutMs": 8000,
      "retryCount": 2
    },
    {
      "name": "XRP Ledger Mainnet Cluster",
      "chainName": "XRP Ledger",
      "ticker": "XRP",
      "protocolType": "JSON_RPC",
      "endpointUrl": "https://xrplcluster.com",
      "probeMethod": "server_info",
      "probeParamsJson": "[{}]",
      "routingTimeoutMs": 8000,
      "retryCount": 1
    },
    {
      "name": "Coinbase Live Spot Oracle",
      "chainName": "Coinbase Exchange",
      "ticker": "FX",
      "protocolType": "REST_GET",
      "endpointUrl": "https://api.coinbase.com/v2/prices/BTC-USD/spot",
      "probeMethod": "GET /",
      "probeParamsJson": "[]",
      "routingTimeoutMs": 8000,
      "retryCount": 2
    },
    {
      "name": "Open Exchange Rates Live FX",
      "chainName": "Global Fiat FX",
      "ticker": "USD",
      "protocolType": "REST_GET",
      "endpointUrl": "https://open.er-api.com/v6/latest/USD",
      "probeMethod": "GET /",
      "probeParamsJson": "[]",
      "routingTimeoutMs": 8000,
      "retryCount": 2
    },
    {
      "name": "Plaid Production Banking API",
      "chainName": "Plaid Production",
      "ticker": "FIAT",
      "protocolType": "REST_POST",
      "endpointUrl": "https://production.plaid.com/institutions/get",
      "probeMethod": "POST /institutions/get",
      "probeParamsJson": "{\"client_id\":\"{{PLAID_CLIENT_ID}}\",\"secret\":\"{{PLAID_SECRET}}\",\"count\":10,\"offset\":0,\"country_codes\":[\"US\",\"GB\",\"CA\"]}",
      "routingTimeoutMs": 10000,
      "retryCount": 1
    },
    {
      "name": "Bitcoin Core Local Mainnet RPC",
      "chainName": "Bitcoin",
      "ticker": "BTC",
      "protocolType": "JSON_RPC",
      "endpointUrl": "http://127.0.0.1:8332",
      "probeMethod": "getblockchaininfo",
      "probeParamsJson": "[]",
      "routingTimeoutMs": 5000,
      "retryCount": 1
    }
  ]
}
"""
}
