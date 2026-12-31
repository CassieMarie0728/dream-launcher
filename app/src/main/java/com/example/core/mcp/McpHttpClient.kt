package com.example.core.mcp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Lightweight Streamable HTTP MCP (Model Context Protocol) JSON-RPC 2.0 client.
 * Supports both plain JSON and SSE (text/event-stream) server responses.
 */
class McpHttpClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
        private const val MCP_PROTOCOL_VERSION = "2025-03-26"
        private const val SESSION_HEADER = "Mcp-Session-Id"

        internal fun extractJsonRpcPayload(contentType: String?, rawBody: String): JSONObject {
            val trimmed = rawBody.trim()
            if (trimmed.isEmpty()) {
                throw IOException("Empty response from MCP server.")
            }
            val isSse = contentType?.contains("text/event-stream", ignoreCase = true) == true ||
                trimmed.startsWith("event:") ||
                trimmed.startsWith("data:")
            if (!isSse) {
                return JSONObject(trimmed)
            }

            // Collect SSE data lines; return the last valid JSON-RPC payload with result or error
            var lastValid: JSONObject? = null
            val currentData = StringBuilder()

            fun flushEvent() {
                val payload = currentData.toString().trim()
                currentData.clear()
                if (payload.isEmpty() || payload == "[DONE]") return
                val obj = runCatching { JSONObject(payload) }.getOrNull() ?: return
                lastValid = obj
            }

            trimmed.lineSequence().forEach { line ->
                when {
                    line.isBlank() -> flushEvent()
                    line.startsWith("data:") -> {
                        if (currentData.isNotEmpty()) currentData.append('\n')
                        currentData.append(line.removePrefix("data:").trimStart())
                    }
                }
            }
            flushEvent()

            return lastValid ?: throw IOException("No valid JSON-RPC payload found in SSE stream.")
        }

        internal fun formatToolCallResult(resultObj: JSONObject): String {
            val contentArr = resultObj.optJSONArray("content")
            if (contentArr != null && contentArr.length() > 0) {
                val parts = buildList {
                    for (i in 0 until contentArr.length()) {
                        val item = contentArr.optJSONObject(i) ?: continue
                        val type = item.optString("type", "text")
                        when (type) {
                            "text" -> item.optString("text").takeIf { it.isNotBlank() }?.let { add(it) }
                            else -> add(item.toString(2))
                        }
                    }
                }
                if (parts.isNotEmpty()) return parts.joinToString("\n\n")
            }
            return resultObj.toString(2)
        }
    }

    private fun buildPostRequest(
        server: McpServerConfig,
        payloadJson: String,
        sessionId: String?
    ): Request {
        val builder = Request.Builder()
            .url(server.url.trim())
            .header("Content-Type", "application/json")
            .header("Accept", "application/json, text/event-stream")
        if (!sessionId.isNullOrBlank()) {
            builder.header(SESSION_HEADER, sessionId)
        }
        server.headers.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) {
                builder.header(k.trim(), v.trim())
            }
        }
        return builder.post(payloadJson.toRequestBody(JSON_MEDIA)).build()
    }

    private fun initializeSession(server: McpServerConfig): Triple<String, String, String?> {
        val initPayload = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", "initialize")
            put(
                "params",
                JSONObject().apply {
                    put("protocolVersion", MCP_PROTOCOL_VERSION)
                    put("capabilities", JSONObject())
                    put(
                        "clientInfo",
                        JSONObject().apply {
                            put("name", "Blackout Home")
                            put("version", "1.0")
                        }
                    )
                }
            )
        }.toString()

        val (sessionId, json) = client.newCall(buildPostRequest(server, initPayload, null)).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IOException("HTTP ${resp.code}: ${bodyStr.take(180).ifBlank { resp.message }}")
            }
            val sid = resp.header(SESSION_HEADER)
            sid to extractJsonRpcPayload(resp.header("Content-Type"), bodyStr)
        }

        json.optJSONObject("error")?.let { err ->
            throw IOException("MCP initialize error: ${err.optString("message", err.toString())}")
        }

        val result = json.optJSONObject("result") ?: JSONObject()
        val protocolVersion = result.optString("protocolVersion", MCP_PROTOCOL_VERSION)
        val serverName = result.optJSONObject("serverInfo")?.optString("name").orEmpty().ifBlank { server.name }

        // Best-effort notifications/initialized per Streamable HTTP spec
        runCatching {
            val notifyPayload = JSONObject().apply {
                put("jsonrpc", "2.0")
                put("method", "notifications/initialized")
            }.toString()
            client.newCall(buildPostRequest(server, notifyPayload, sessionId)).execute().close()
        }

        return Triple(serverName, protocolVersion, sessionId)
    }

    suspend fun connectAndListTools(server: McpServerConfig): Result<McpServerTestResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(server.isRunnableOnAndroid) {
                    "Local stdio MCP servers cannot run on Android. Connect via a Streamable HTTP bridge URL."
                }
                require(McpConfigCodec.validateEndpointUrl(server.url) != null) {
                    "Invalid MCP URL (must start with http:// or https://)."
                }

                val (serverName, protocolVersion, sessionId) = initializeSession(server)

                val listPayload = JSONObject().apply {
                    put("jsonrpc", "2.0")
                    put("id", 2)
                    put("method", "tools/list")
                    put("params", JSONObject())
                }.toString()

                val json = client.newCall(buildPostRequest(server, listPayload, sessionId)).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IOException("tools/list HTTP ${resp.code}: ${bodyStr.take(180).ifBlank { resp.message }}")
                    }
                    extractJsonRpcPayload(resp.header("Content-Type"), bodyStr)
                }

                json.optJSONObject("error")?.let { err ->
                    throw IOException("tools/list error: ${err.optString("message", err.toString())}")
                }

                val toolsArr = json.optJSONObject("result")?.optJSONArray("tools") ?: JSONArray()
                val tools = buildList {
                    for (i in 0 until toolsArr.length()) {
                        val t = toolsArr.optJSONObject(i) ?: continue
                        val name = t.optString("name").trim()
                        if (name.isEmpty()) continue
                        add(
                            McpToolInfo(
                                name = name,
                                description = t.optString("description", "").trim(),
                                inputSchemaJson = t.optJSONObject("inputSchema")?.toString(2) ?: "{}"
                            )
                        )
                    }
                }

                McpServerTestResult(
                    serverName = serverName,
                    protocolVersion = protocolVersion,
                    sessionId = sessionId,
                    tools = tools
                )
            }
        }

    suspend fun callTool(
        server: McpServerConfig,
        toolName: String,
        argumentsJson: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(server.isRunnableOnAndroid) {
                "Local stdio MCP servers cannot run on Android."
            }
            require(McpConfigCodec.validateEndpointUrl(server.url) != null) {
                "Invalid MCP URL."
            }
            val argsObj = if (argumentsJson.isBlank()) {
                JSONObject()
            } else {
                JSONObject(argumentsJson.trim())
            }

            val (_, _, sessionId) = initializeSession(server)

            val callPayload = JSONObject().apply {
                put("jsonrpc", "2.0")
                put("id", 2)
                put("method", "tools/call")
                put(
                    "params",
                    JSONObject().apply {
                        put("name", toolName)
                        put("arguments", argsObj)
                    }
                )
            }.toString()

            val json = client.newCall(buildPostRequest(server, callPayload, sessionId)).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IOException("tools/call HTTP ${resp.code}: ${bodyStr.take(180).ifBlank { resp.message }}")
                }
                extractJsonRpcPayload(resp.header("Content-Type"), bodyStr)
            }

            json.optJSONObject("error")?.let { err ->
                throw IOException("tools/call error: ${err.optString("message", err.toString())}")
            }

            val resultObj = json.optJSONObject("result") ?: JSONObject()
            formatToolCallResult(resultObj)
        }
    }
}
