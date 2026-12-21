package com.example.mcp

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong

enum class McpBindMode(val label: String, val hostDesc: String) {
    LOOPBACK_ONLY("Localhost Only", "127.0.0.1"),
    WIFI_LAN("Wi-Fi LAN", "0.0.0.0")
}

data class McpServerState(
    val isRunning: Boolean = false,
    val port: Int = 8765,
    val bindMode: McpBindMode = McpBindMode.LOOPBACK_ONLY,
    val localEndpoint: String = "http://127.0.0.1:8765/mcp",
    val lanEndpoint: String? = null,
    val requireAuth: Boolean = true,
    val authToken: String = MonkMcpLocalServer.generateToken(),
    val error: String? = null,
    val requestCount: Int = 0
)

data class McpLogEntry(
    val id: Long,
    val timestampMs: Long,
    val httpMethod: String,
    val path: String,
    val rpcMethod: String,
    val detail: String,
    val statusCode: Int,
    val durationMs: Long
)

/**
 * Pure-Kotlin HTTP/1.1 + SSE MCP server over java.net.ServerSocket.
 * Requires zero external networking libraries and no public domain.
 */
class MonkMcpLocalServer(
    private val dispatcher: MonkMcpJsonRpc,
    private val scope: CoroutineScope
) {
    companion object {
        private const val MAX_BODY_BYTES = 2 * 1024 * 1024
        private val TOKEN_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"

        fun generateToken(length: Int = 18): String {
            val rnd = SecureRandom()
            return buildString(length) {
                repeat(length) { append(TOKEN_CHARS[rnd.nextInt(TOKEN_CHARS.length)]) }
            }
        }

        fun detectLocalIpv4Address(): String? {
            return runCatching {
                val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching null
                while (interfaces.hasMoreElements()) {
                    val nif = interfaces.nextElement()
                    if (!nif.isUp || nif.isLoopback || nif.isVirtual) continue
                    val addrs = nif.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                            return@runCatching addr.hostAddress
                        }
                    }
                }
                null
            }.getOrNull()
        }
    }

    private val _state = MutableStateFlow(McpServerState())
    val state: StateFlow<McpServerState> = _state.asStateFlow()

    private val _logs = MutableStateFlow<List<McpLogEntry>>(emptyList())
    val logs: StateFlow<List<McpLogEntry>> = _logs.asStateFlow()

    private val logSeq = AtomicLong(1L)
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    fun updateConfig(port: Int? = null, bindMode: McpBindMode? = null, requireAuth: Boolean? = null) {
        val current = _state.value
        val nextPort = (port ?: current.port).coerceIn(1024, 65535)
        val nextMode = bindMode ?: current.bindMode
        val nextAuth = requireAuth ?: current.requireAuth
        val lanIp = if (nextMode == McpBindMode.WIFI_LAN) detectLocalIpv4Address() else null
        _state.update {
            it.copy(
                port = nextPort,
                bindMode = nextMode,
                requireAuth = nextAuth,
                localEndpoint = "http://127.0.0.1:$nextPort/mcp",
                lanEndpoint = lanIp?.let { ip -> "http://$ip:$nextPort/mcp" },
                error = null
            )
        }
        if (current.isRunning && (port != null || bindMode != null)) {
            start()
        }
    }

    fun regenerateToken() {
        _state.update { it.copy(authToken = generateToken()) }
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }

    @Synchronized
    fun start(): Result<McpServerState> {
        stopInternal()
        val cfg = _state.value
        return try {
            val bindAddr = if (cfg.bindMode == McpBindMode.LOOPBACK_ONLY) {
                InetAddress.getByName("127.0.0.1")
            } else {
                InetAddress.getByName("0.0.0.0")
            }
            val ss = ServerSocket(cfg.port, 50, bindAddr).apply { reuseAddress = true }
            serverSocket = ss
            val actualPort = ss.localPort
            val lanIp = if (cfg.bindMode == McpBindMode.WIFI_LAN) detectLocalIpv4Address() else null

            _state.update {
                it.copy(
                    isRunning = true,
                    port = actualPort,
                    localEndpoint = "http://127.0.0.1:$actualPort/mcp",
                    lanEndpoint = lanIp?.let { ip -> "http://$ip:$actualPort/mcp" },
                    error = null
                )
            }

            acceptJob = scope.launch(Dispatchers.IO) {
                while (isActive && !ss.isClosed) {
                    val client = runCatching { ss.accept() }.getOrNull() ?: break
                    launch(Dispatchers.IO) {
                        handleClientSocket(client)
                    }
                }
            }
            Result.success(_state.value)
        } catch (e: Exception) {
            _state.update { it.copy(isRunning = false, error = e.message ?: "Could not bind port ${cfg.port}") }
            Result.failure(e)
        }
    }

    @Synchronized
    fun stop() {
        stopInternal()
        _state.update { it.copy(isRunning = false, error = null) }
    }

    private fun stopInternal() {
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private suspend fun handleClientSocket(socket: Socket) {
        val startedNs = System.nanoTime()
        socket.use { sock ->
            sock.soTimeout = 15000
            val input = BufferedInputStream(sock.getInputStream())
            val output = sock.getOutputStream()

            val headerBytes = readHeaderBlock(input) ?: return
            val headerText = headerBytes.toString(Charsets.ISO_8859_1)
            val lines = headerText.split("\r\n")
            if (lines.isEmpty()) return

            val requestParts = lines[0].split(" ")
            val httpMethod = requestParts.getOrNull(0)?.uppercase() ?: "GET"
            val rawPath = requestParts.getOrNull(1) ?: "/"
            val path = rawPath.substringBefore('?')

            val headers = mutableMapOf<String, String>()
            for (i in 1 until lines.size) {
                val line = lines[i]
                val colon = line.indexOf(':')
                if (colon > 0) {
                    val key = line.substring(0, colon).trim().lowercase()
                    val value = line.substring(colon + 1).trim()
                    headers[key] = value
                }
            }

            if (httpMethod == "OPTIONS") {
                writeHttpResponse(output, 204, "No Content", "text/plain", ByteArray(0))
                return
            }

            if (httpMethod == "GET" && path == "/health") {
                val cfg = _state.value
                val body = JSONObject().apply {
                    put("status", "ok")
                    put("app", "PDF Monk")
                    put("protocol", "mcp-jsonrpc-2.0")
                    put("toolsCount", dispatcher.toolSpecs.size)
                    put("authRequired", cfg.requireAuth)
                }.toString()
                writeHttpResponse(output, 200, "OK", "application/json; charset=utf-8", body.toByteArray(Charsets.UTF_8))
                recordLog(httpMethod, path, "health", "OK", 200, startedNs)
                return
            }

            val cfg = _state.value
            if (cfg.requireAuth) {
                val authHeader = headers["authorization"].orEmpty()
                val provided = if (authHeader.startsWith("Bearer ", ignoreCase = true)) {
                    authHeader.substring(7).trim()
                } else {
                    ""
                }
                if (provided != cfg.authToken) {
                    val err = JSONObject()
                        .put("jsonrpc", "2.0")
                        .put("id", JSONObject.NULL)
                        .put("error", JSONObject().put("code", -32001).put("message", "Unauthorized: missing or invalid Bearer token"))
                        .toString()
                    writeHttpResponse(output, 401, "Unauthorized", "application/json; charset=utf-8", err.toByteArray(Charsets.UTF_8))
                    recordLog(httpMethod, path, "auth", "Rejected token", 401, startedNs)
                    return
                }
            }

            if (httpMethod == "GET" && (path == "/mcp" || path == "/sse")) {
                handleSseStream(sock, output, path, startedNs)
                return
            }

            if (httpMethod == "POST" && (path == "/mcp" || path == "/")) {
                val contentLength = headers["content-length"]?.toIntOrNull() ?: 0
                if (contentLength <= 0 || contentLength > MAX_BODY_BYTES) {
                    val err = JSONObject()
                        .put("jsonrpc", "2.0")
                        .put("id", JSONObject.NULL)
                        .put("error", JSONObject().put("code", -32600).put("message", "Invalid or oversized Content-Length"))
                        .toString()
                    writeHttpResponse(output, 400, "Bad Request", "application/json; charset=utf-8", err.toByteArray(Charsets.UTF_8))
                    recordLog(httpMethod, path, "invalid", "Bad Content-Length", 400, startedNs)
                    return
                }

                val bodyBytes = readExactBytes(input, contentLength)
                val rawBody = bodyBytes.toString(Charsets.UTF_8)
                val sessionId = headers["mcp-session-id"]?.ifBlank { null } ?: UUID.randomUUID().toString()
                val result = dispatcher.handleRawPayload(rawBody)

                if (result.responseJson == null) {
                    writeHttpResponse(
                        output,
                        202,
                        "Accepted",
                        "application/json; charset=utf-8",
                        ByteArray(0),
                        sessionId = sessionId
                    )
                    recordLog(httpMethod, path, result.rpcMethod, result.detail, 202, startedNs)
                } else {
                    val respBytes = result.responseJson.toByteArray(Charsets.UTF_8)
                    writeHttpResponse(
                        output,
                        200,
                        "OK",
                        "application/json; charset=utf-8",
                        respBytes,
                        sessionId = sessionId
                    )
                    recordLog(httpMethod, path, result.rpcMethod, result.detail, 200, startedNs)
                }
                return
            }

            val notFound = JSONObject().put("error", "Unknown endpoint $httpMethod $path").toString()
            writeHttpResponse(output, 404, "Not Found", "application/json; charset=utf-8", notFound.toByteArray(Charsets.UTF_8))
            recordLog(httpMethod, path, "404", "Unknown path", 404, startedNs)
        }
    }

    private suspend fun handleSseStream(socket: Socket, output: OutputStream, path: String, startedNs: Long) {
        val header = buildString {
            append("HTTP/1.1 200 OK\r\n")
            append("Content-Type: text/event-stream; charset=utf-8\r\n")
            append("Cache-Control: no-cache\r\n")
            append("Connection: keep-alive\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("\r\n")
            append("event: endpoint\r\ndata: /mcp\r\n\r\n")
        }
        output.write(header.toByteArray(Charsets.UTF_8))
        output.flush()
        recordLog("GET", path, "sse/connect", "Stream opened", 200, startedNs)

        while (!socket.isClosed && _state.value.isRunning) {
            delay(8000)
            val ok = runCatching {
                output.write(": keepalive\n\n".toByteArray(Charsets.UTF_8))
                output.flush()
                true
            }.getOrDefault(false)
            if (!ok) break
        }
    }

    private fun readHeaderBlock(input: BufferedInputStream): ByteArray? {
        val out = ByteArrayOutputStream()
        var matched = 0
        while (out.size() < 16384) {
            val b = input.read()
            if (b == -1) return if (out.size() == 0) null else out.toByteArray()
            out.write(b)
            matched = when (matched) {
                0 -> if (b == '\r'.code) 1 else 0
                1 -> if (b == '\n'.code) 2 else if (b == '\r'.code) 1 else 0
                2 -> if (b == '\r'.code) 3 else 0
                3 -> if (b == '\n'.code) 4 else 0
                else -> 0
            }
            if (matched == 4) return out.toByteArray()
        }
        return out.toByteArray()
    }

    private fun readExactBytes(input: BufferedInputStream, length: Int): ByteArray {
        val buf = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val read = input.read(buf, offset, length - offset)
            if (read <= 0) break
            offset += read
        }
        return if (offset == length) buf else buf.copyOf(offset)
    }

    private fun writeHttpResponse(
        output: OutputStream,
        status: Int,
        reason: String,
        contentType: String,
        body: ByteArray,
        sessionId: String? = null
    ) {
        val header = buildString {
            append("HTTP/1.1 $status $reason\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${body.size}\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Access-Control-Allow-Headers: Content-Type, Authorization, Mcp-Session-Id\r\n")
            append("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n")
            if (sessionId != null) {
                append("Mcp-Session-Id: $sessionId\r\n")
            }
            append("Connection: close\r\n")
            append("\r\n")
        }
        output.write(header.toByteArray(Charsets.ISO_8859_1))
        if (body.isNotEmpty()) {
            output.write(body)
        }
        output.flush()
    }

    private fun recordLog(
        httpMethod: String,
        path: String,
        rpcMethod: String,
        detail: String,
        statusCode: Int,
        startedNs: Long
    ) {
        val durationMs = ((System.nanoTime() - startedNs) / 1_000_000L).coerceAtLeast(0L)
        val entry = McpLogEntry(
            id = logSeq.getAndIncrement(),
            timestampMs = System.currentTimeMillis(),
            httpMethod = httpMethod,
            path = path,
            rpcMethod = rpcMethod,
            detail = detail,
            statusCode = statusCode,
            durationMs = durationMs
        )
        _state.update { it.copy(requestCount = it.requestCount + 1) }
        _logs.update { current -> (listOf(entry) + current).take(40) }
    }
}
