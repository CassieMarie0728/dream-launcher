package com.example.core.mcp

import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.util.UUID

enum class McpTransport(val id: String, val label: String) {
    STREAMABLE_HTTP("STREAMABLE_HTTP", "Streamable HTTP"),
    STDIO("STDIO", "stdio (Desktop only)");

    companion object {
        fun fromId(raw: String?): McpTransport = when (raw?.trim()?.uppercase()) {
            "STDIO" -> STDIO
            else -> STREAMABLE_HTTP
        }
    }
}

data class McpServerConfig(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val transport: McpTransport = McpTransport.STREAMABLE_HTTP,
    val url: String = "",
    val headers: Map<String, String> = emptyMap(),
    val command: String = "",
    val args: List<String> = emptyList(),
    val enabled: Boolean = true
) {
    val isRunnableOnAndroid: Boolean
        get() = transport == McpTransport.STREAMABLE_HTTP && url.isNotBlank()
}

data class McpToolInfo(
    val name: String,
    val description: String,
    val inputSchemaJson: String = "{}"
)

data class McpServerTestResult(
    val serverName: String,
    val protocolVersion: String,
    val sessionId: String?,
    val tools: List<McpToolInfo>
)

object McpConfigCodec {
    private val SENSITIVE_HEADER_TOKENS = listOf("auth", "token", "key", "secret", "cookie", "bearer")

    fun validateEndpointUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        return runCatching {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase().orEmpty()
            if ((scheme == "https" || scheme == "http") && !uri.host.isNullOrBlank()) {
                trimmed
            } else {
                null
            }
        }.getOrNull()
    }

    fun isSensitiveHeader(name: String): Boolean {
        val lower = name.trim().lowercase()
        return SENSITIVE_HEADER_TOKENS.any { it in lower }
    }

    fun formatHeaderSummary(headers: Map<String, String>): String {
        if (headers.isEmpty()) return "No custom headers"
        return headers.keys.joinToString(", ") { key ->
            if (isSensitiveHeader(key)) "$key (set)" else key
        }
    }

    fun parseHeadersBlock(raw: String): Map<String, String> {
        val result = linkedMapOf<String, String>()
        raw.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) return@forEach
            val idx = trimmed.indexOf(':')
            if (idx > 0) {
                val key = trimmed.substring(0, idx).trim()
                val value = trimmed.substring(idx + 1).trim()
                if (key.isNotEmpty() && value.isNotEmpty()) {
                    result[key] = value
                }
            }
        }
        return result
    }

    fun formatHeadersBlock(headers: Map<String, String>): String =
        headers.entries.joinToString("\n") { (k, v) -> "$k: $v" }

    fun encodeList(servers: List<McpServerConfig>): String {
        val arr = JSONArray()
        servers.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("transport", s.transport.id)
                    put("url", s.url)
                    put("headers", JSONObject().apply {
                        s.headers.forEach { (k, v) -> put(k, v) }
                    })
                    put("command", s.command)
                    put("args", JSONArray(s.args))
                    put("enabled", s.enabled)
                }
            )
        }
        return JSONObject().put("servers", arr).toString()
    }

    fun decodeList(raw: String?): List<McpServerConfig> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("servers") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("name").trim().ifBlank { continue }
                    val headersObj = o.optJSONObject("headers")
                    val headers = linkedMapOf<String, String>()
                    headersObj?.keys()?.forEach { key ->
                        val v = headersObj.optString(key).trim()
                        if (key.isNotBlank() && v.isNotEmpty()) headers[key] = v
                    }
                    val argsArr = o.optJSONArray("args")
                    val args = buildList {
                        if (argsArr != null) {
                            for (j in 0 until argsArr.length()) {
                                val a = argsArr.optString(j)
                                if (a.isNotEmpty()) add(a)
                            }
                        }
                    }
                    add(
                        McpServerConfig(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            name = name,
                            transport = McpTransport.fromId(o.optString("transport")),
                            url = o.optString("url").trim(),
                            headers = headers,
                            command = o.optString("command").trim(),
                            args = args,
                            enabled = o.optBoolean("enabled", true)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Imports standard desktop/Codex/Cursor/Claude mcpServers JSON,
     * detecting Streamable HTTP endpoints vs desktop-only stdio definitions.
     */
    fun importFromMcpJson(rawJson: String): Result<List<McpServerConfig>> = runCatching {
        val trimmed = rawJson.trim()
        require(trimmed.isNotEmpty()) { "Paste an MCP JSON configuration first." }
        val root = JSONObject(trimmed)

        val mapObj: JSONObject = when {
            root.optJSONObject("mcpServers") != null -> root.getJSONObject("mcpServers")
            root.optJSONObject("servers") != null -> root.getJSONObject("servers")
            root.has("url") || root.has("httpUrl") || root.has("serverUrl") || root.has("command") -> {
                val singleName = root.optString("name").trim().ifBlank { "imported-mcp" }
                JSONObject().put(singleName, root)
            }
            else -> throw IllegalArgumentException("Expected {\"mcpServers\": { ... }} or a server object with \"url\" / \"command\".")
        }

        val imported = mutableListOf<McpServerConfig>()
        val keys = mapObj.keys()
        while (keys.hasNext()) {
            val name = keys.next().trim()
            val entry = mapObj.optJSONObject(name) ?: continue
            val url = listOf("url", "httpUrl", "serverUrl")
                .map { entry.optString(it).trim() }
                .firstOrNull { it.isNotEmpty() }
                .orEmpty()
            val command = entry.optString("command").trim()

            val headers = linkedMapOf<String, String>()
            entry.optJSONObject("headers")?.let { hObj ->
                val hKeys = hObj.keys()
                while (hKeys.hasNext()) {
                    val hk = hKeys.next().trim()
                    val hv = hObj.optString(hk).trim()
                    if (hk.isNotEmpty() && hv.isNotEmpty()) {
                        headers[hk] = hv
                    }
                }
            }

            val args = mutableListOf<String>()
            entry.optJSONArray("args")?.let { aArr ->
                for (i in 0 until aArr.length()) {
                    val a = aArr.optString(i).trim()
                    if (a.isNotEmpty()) args.add(a)
                }
            }

            val transport = when {
                url.isNotEmpty() -> McpTransport.STREAMABLE_HTTP
                command.isNotEmpty() -> McpTransport.STDIO
                else -> continue
            }

            if (transport == McpTransport.STREAMABLE_HTTP) {
                require(validateEndpointUrl(url) != null) {
                    "Server \"$name\" has an invalid URL (must start with http:// or https://)."
                }
            }

            imported.add(
                McpServerConfig(
                    id = UUID.randomUUID().toString(),
                    name = name,
                    transport = transport,
                    url = url,
                    headers = headers,
                    command = command,
                    args = args,
                    enabled = transport == McpTransport.STREAMABLE_HTTP
                )
            )
        }

        require(imported.isNotEmpty()) { "No valid MCP server entries found in JSON." }
        imported
    }

    fun exportToMcpJson(servers: List<McpServerConfig>, includeSecrets: Boolean = false): String {
        val serversObj = JSONObject()
        servers.forEach { s ->
            val obj = JSONObject()
            if (s.transport == McpTransport.STREAMABLE_HTTP) {
                obj.put("type", "http")
                obj.put("url", s.url)
                if (s.headers.isNotEmpty()) {
                    val hObj = JSONObject()
                    s.headers.forEach { (k, v) ->
                        hObj.put(k, if (!includeSecrets && isSensitiveHeader(k)) "<REDACTED>" else v)
                    }
                    obj.put("headers", hObj)
                }
            } else {
                obj.put("command", s.command)
                if (s.args.isNotEmpty()) {
                    obj.put("args", JSONArray(s.args))
                }
            }
            serversObj.put(s.name, obj)
        }
        return JSONObject().put("mcpServers", serversObj).toString(2)
    }
}
