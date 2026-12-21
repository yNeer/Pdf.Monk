package com.example.mcp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicInteger

data class McpRemoteTool(
    val name: String,
    val description: String,
    val inputSchemaPretty: String
)

data class McpClientResponse(
    val ok: Boolean,
    val statusCode: Int,
    val summary: String,
    val rawPrettyJson: String,
    val tools: List<McpRemoteTool> = emptyList(),
    val latencyMs: Long = 0L
)

/**
 * Pure-Kotlin MCP HTTP/JSON-RPC 2.0 client built solely on java.net.HttpURLConnection + org.json.
 */
object MonkMcpClient {

    private val reqSeq = AtomicInteger(1)

    suspend fun checkHealth(endpointUrl: String): McpClientResponse = withContext(Dispatchers.IO) {
        val started = System.nanoTime()
        runCatching {
            val base = endpointUrl.trim().removeSuffix("/mcp").removeSuffix("/")
            val url = URL("$base/health")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4000
                readTimeout = 4000
            }
            val code = conn.responseCode
            val body = readBody(conn)
            conn.disconnect()
            val ms = ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(0L)
            val pretty = runCatching { JSONObject(body).toString(2) }.getOrDefault(body)
            McpClientResponse(
                ok = code in 200..299,
                statusCode = code,
                summary = if (code in 200..299) "Health OK ($ms ms)" else "HTTP $code",
                rawPrettyJson = pretty,
                latencyMs = ms
            )
        }.getOrElse { err ->
            McpClientResponse(
                ok = false,
                statusCode = 0,
                summary = err.message ?: "Connection failed",
                rawPrettyJson = err.stackTraceToString().take(800)
            )
        }
    }

    suspend fun initialize(endpointUrl: String, bearerToken: String?): McpClientResponse {
        val params = JSONObject().apply {
            put("protocolVersion", MonkMcpJsonRpc.PROTOCOL_VERSION)
            put("capabilities", JSONObject())
            put("clientInfo", JSONObject().apply {
                put("name", "pdf-monk-app-client")
                put("version", "1.0.0")
            })
        }
        return postRpc(endpointUrl, bearerToken, "initialize", params)
    }

    suspend fun listTools(endpointUrl: String, bearerToken: String?): McpClientResponse {
        val res = postRpc(endpointUrl, bearerToken, "tools/list", JSONObject())
        if (!res.ok) return res
        val parsedTools = runCatching {
            val root = JSONObject(res.rawPrettyJson)
            val arr = root.optJSONObject("result")?.optJSONArray("tools") ?: JSONArray()
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                McpRemoteTool(
                    name = obj.optString("name"),
                    description = obj.optString("description"),
                    inputSchemaPretty = obj.optJSONObject("inputSchema")?.toString(2) ?: "{}"
                )
            }
        }.getOrDefault(emptyList())
        return res.copy(
            summary = "Discovered ${parsedTools.size} MCP tool(s) (${res.latencyMs} ms)",
            tools = parsedTools
        )
    }

    suspend fun callTool(
        endpointUrl: String,
        bearerToken: String?,
        toolName: String,
        argumentsJson: String
    ): McpClientResponse {
        val parsedArgs = runCatching {
            if (argumentsJson.isBlank()) JSONObject() else JSONObject(argumentsJson)
        }.getOrElse {
            return McpClientResponse(
                ok = false,
                statusCode = 0,
                summary = "Arguments must be valid JSON object",
                rawPrettyJson = it.message ?: "Invalid JSON"
            )
        }
        val params = JSONObject().apply {
            put("name", toolName)
            put("arguments", parsedArgs)
        }
        return postRpc(endpointUrl, bearerToken, "tools/call", params)
    }

    suspend fun runSelfTest(endpointUrl: String, bearerToken: String?): McpClientResponse {
        val initRes = initialize(endpointUrl, bearerToken)
        if (!initRes.ok) return initRes.copy(summary = "Self-test initialize failed: ${initRes.summary}")

        val toolsRes = listTools(endpointUrl, bearerToken)
        if (!toolsRes.ok) return toolsRes.copy(summary = "Self-test tools/list failed: ${toolsRes.summary}")

        val callRes = callTool(endpointUrl, bearerToken, "list_vault_pdfs", "{}")
        val totalMs = initRes.latencyMs + toolsRes.latencyMs + callRes.latencyMs
        return callRes.copy(
            tools = toolsRes.tools,
            latencyMs = totalMs,
            summary = if (callRes.ok) {
                "Self-test passed: handshake + ${toolsRes.tools.size} tools + live vault query (${totalMs} ms)"
            } else {
                "Self-test tool call failed: ${callRes.summary}"
            }
        )
    }

    fun buildClientConfigSnippet(endpointUrl: String, bearerToken: String?, includeAuth: Boolean): String {
        val serverObj = JSONObject().apply {
            put("url", endpointUrl)
            if (includeAuth && !bearerToken.isNullOrBlank()) {
                put("headers", JSONObject().put("Authorization", "Bearer $bearerToken"))
            }
        }
        val root = JSONObject().put(
            "mcpServers",
            JSONObject().put("pdf-monk", serverObj)
        )
        return root.toString(2)
    }

    private suspend fun postRpc(
        endpointUrl: String,
        bearerToken: String?,
        method: String,
        params: JSONObject
    ): McpClientResponse = withContext(Dispatchers.IO) {
        val started = System.nanoTime()
        runCatching {
            val url = URL(endpointUrl.trim())
            val payload = JSONObject().apply {
                put("jsonrpc", "2.0")
                put("id", reqSeq.getAndIncrement())
                put("method", method)
                put("params", params)
            }.toString()

            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 5000
                readTimeout = 15000
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json, text/event-stream")
                if (!bearerToken.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer ${bearerToken.trim()}")
                }
            }
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val body = readBody(conn)
            conn.disconnect()
            val ms = ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(0L)
            val pretty = runCatching { JSONObject(body).toString(2) }.getOrDefault(body)
            val hasRpcError = runCatching { JSONObject(body).has("error") }.getOrDefault(false)
            McpClientResponse(
                ok = (code in 200..299) && !hasRpcError,
                statusCode = code,
                summary = if (code in 200..299 && !hasRpcError) "$method OK ($ms ms)" else "$method failed (HTTP $code)",
                rawPrettyJson = pretty,
                latencyMs = ms
            )
        }.getOrElse { err ->
            McpClientResponse(
                ok = false,
                statusCode = 0,
                summary = err.message ?: "Request failed",
                rawPrettyJson = err.stackTraceToString().take(800)
            )
        }
    }

    private fun readBody(conn: HttpURLConnection): String {
        val stream: InputStream? = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        return stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
    }
}
