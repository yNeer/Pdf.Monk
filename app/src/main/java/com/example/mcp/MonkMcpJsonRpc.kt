package com.example.mcp

import com.example.data.repository.PdfVaultRepository
import com.example.pdf.DocumentFormatConverter
import com.example.pdf.PdfMonkEngine
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class McpToolSpec(
    val name: String,
    val title: String,
    val description: String,
    val inputSchema: JSONObject
)

data class McpRpcDispatchResult(
    val responseJson: String?,
    val rpcMethod: String,
    val detail: String,
    val isError: Boolean = false
)

class MonkMcpJsonRpc(
    private val repository: PdfVaultRepository,
    private val engine: PdfMonkEngine
) {
    companion object {
        const val PROTOCOL_VERSION = "2024-11-05"
        const val SERVER_NAME = "pdf-monk-mcp"
        const val SERVER_VERSION = "1.0.0"
    }

    val toolSpecs: List<McpToolSpec> by lazy { buildToolSpecs() }

    suspend fun handleRawPayload(rawBody: String): McpRpcDispatchResult {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) {
            val err = errorObject(JSONObject.NULL, -32700, "Empty JSON-RPC payload")
            return McpRpcDispatchResult(err.toString(), "parse_error", "Empty body", isError = true)
        }

        if (trimmed.startsWith("[")) {
            val batch = runCatching { JSONArray(trimmed) }.getOrNull()
                ?: return McpRpcDispatchResult(
                    errorObject(JSONObject.NULL, -32700, "Invalid JSON batch").toString(),
                    "parse_error",
                    "Malformed JSONArray",
                    isError = true
                )
            val responses = JSONArray()
            val methods = mutableListOf<String>()
            var anyErr = false
            for (i in 0 until batch.length()) {
                val obj = batch.optJSONObject(i)
                if (obj == null) {
                    responses.put(errorObject(JSONObject.NULL, -32600, "Invalid batch item"))
                    anyErr = true
                } else {
                    val res = handleSingleObject(obj)
                    methods.add(res.rpcMethod)
                    if (res.isError) anyErr = true
                    if (res.responseJson != null) {
                        responses.put(JSONObject(res.responseJson))
                    }
                }
            }
            return McpRpcDispatchResult(
                responseJson = if (responses.length() == 0) null else responses.toString(),
                rpcMethod = methods.joinToString(",").ifBlank { "batch" },
                detail = "Batch (${batch.length()})",
                isError = anyErr
            )
        }

        val req = runCatching { JSONObject(trimmed) }.getOrNull()
            ?: return McpRpcDispatchResult(
                errorObject(JSONObject.NULL, -32700, "Invalid JSON payload").toString(),
                "parse_error",
                "Malformed JSON",
                isError = true
            )

        return handleSingleObject(req)
    }

    private suspend fun handleSingleObject(req: JSONObject): McpRpcDispatchResult {
        val hasId = req.has("id") && !req.isNull("id")
        val idValue: Any = if (hasId) req.get("id") else JSONObject.NULL
        val method = req.optString("method", "").trim()

        if (req.optString("jsonrpc") != "2.0" || method.isEmpty()) {
            val err = errorObject(idValue, -32600, "Invalid JSON-RPC 2.0 request")
            return McpRpcDispatchResult(err.toString(), method.ifBlank { "invalid" }, "Invalid request", isError = true)
        }

        val params = req.optJSONObject("params") ?: JSONObject()

        if (!hasId) {
            // Notification (e.g., notifications/initialized) - no response body required
            return McpRpcDispatchResult(null, method, "Notification acknowledged", isError = false)
        }

        return try {
            when (method) {
                "initialize" -> {
                    val requestedVersion = params.optString("protocolVersion", PROTOCOL_VERSION)
                    val result = JSONObject().apply {
                        put("protocolVersion", requestedVersion.ifBlank { PROTOCOL_VERSION })
                        put("capabilities", JSONObject().apply {
                            put("tools", JSONObject().apply { put("listChanged", false) })
                            put("resources", JSONObject().apply { put("listChanged", false) })
                        })
                        put("serverInfo", JSONObject().apply {
                            put("name", SERVER_NAME)
                            put("version", SERVER_VERSION)
                            put("description", "PDF Monk offline local MCP connector (zero external dependencies)")
                        })
                    }
                    McpRpcDispatchResult(successObject(idValue, result).toString(), method, "Handshake OK")
                }

                "ping" -> McpRpcDispatchResult(successObject(idValue, JSONObject()).toString(), method, "Pong")

                "tools/list" -> {
                    val arr = JSONArray()
                    toolSpecs.forEach { spec ->
                        arr.put(JSONObject().apply {
                            put("name", spec.name)
                            put("description", spec.description)
                            put("inputSchema", spec.inputSchema)
                        })
                    }
                    val result = JSONObject().put("tools", arr)
                    McpRpcDispatchResult(
                        successObject(idValue, result).toString(),
                        method,
                        "Listed ${toolSpecs.size} PDF tools"
                    )
                }

                "tools/call" -> {
                    val toolName = params.optString("name", "").trim()
                    val args = params.optJSONObject("arguments") ?: JSONObject()
                    if (toolName.isEmpty()) {
                        return McpRpcDispatchResult(
                            errorObject(idValue, -32602, "Missing required param 'name'").toString(),
                            method,
                            "Missing tool name",
                            isError = true
                        )
                    }
                    val callResult = executeTool(toolName, args)
                    val isToolErr = callResult.optBoolean("isError", false)
                    McpRpcDispatchResult(
                        successObject(idValue, callResult).toString(),
                        "tools/call",
                        toolName,
                        isError = isToolErr
                    )
                }

                "resources/list" -> {
                    val docs = repository.getAllDocuments()
                    val arr = JSONArray()
                    docs.forEach { doc ->
                        arr.put(JSONObject().apply {
                            put("uri", "pdfmonk://vault/${doc.id}")
                            put("name", doc.fileName)
                            put("description", "Folder: ${doc.folderName} • ${doc.pageCount} pages • ${doc.actionTag}")
                            put("mimeType", "application/pdf")
                        })
                    }
                    val result = JSONObject().put("resources", arr)
                    McpRpcDispatchResult(
                        successObject(idValue, result).toString(),
                        method,
                        "Listed ${docs.size} PDFs"
                    )
                }

                "resources/read" -> {
                    val uri = params.optString("uri", "")
                    val id = uri.removePrefix("pdfmonk://vault/").toLongOrNull()
                        ?: return McpRpcDispatchResult(
                            errorObject(idValue, -32602, "Invalid resource URI: $uri").toString(),
                            method,
                            "Invalid URI",
                            isError = true
                        )
                    val doc = repository.getById(id)
                        ?: return McpRpcDispatchResult(
                            errorObject(idValue, -32602, "Document $id not found").toString(),
                            method,
                            "Not found",
                            isError = true
                        )
                    val file = File(doc.filePath)
                    val text = if (doc.isEncrypted) {
                        "Document ${doc.fileName} is encrypted."
                    } else {
                        engine.extractText(file).take(12000)
                    }
                    val contents = JSONArray().put(JSONObject().apply {
                        put("uri", uri)
                        put("mimeType", "text/plain")
                        put("text", text)
                    })
                    McpRpcDispatchResult(
                        successObject(idValue, JSONObject().put("contents", contents)).toString(),
                        method,
                        doc.fileName
                    )
                }

                else -> McpRpcDispatchResult(
                    errorObject(idValue, -32601, "Method not found: $method").toString(),
                    method,
                    "Unsupported method",
                    isError = true
                )
            }
        } catch (e: Exception) {
            McpRpcDispatchResult(
                errorObject(idValue, -32603, e.message ?: "Internal server error").toString(),
                method,
                e.message ?: "Error",
                isError = true
            )
        }
    }

    private suspend fun executeTool(name: String, args: JSONObject): JSONObject {
        return try {
            when (name) {
                "list_vault_pdfs" -> {
                    val folderFilter = args.optString("folder", "").trim()
                    val query = args.optString("query", "").trim().lowercase()
                    val docs = repository.getAllDocuments().filter { doc ->
                        val okFolder = folderFilter.isEmpty() || doc.folderName.equals(folderFilter, ignoreCase = true)
                        val okQuery = query.isEmpty() ||
                            doc.fileName.lowercase().contains(query) ||
                            doc.folderName.lowercase().contains(query) ||
                            doc.actionTag.lowercase().contains(query)
                        okFolder && okQuery
                    }
                    val arr = JSONArray()
                    docs.forEach { d ->
                        arr.put(JSONObject().apply {
                            put("docId", d.id)
                            put("fileName", d.fileName)
                            put("folderName", d.folderName)
                            put("pageCount", d.pageCount)
                            put("sizeBytes", d.sizeBytes)
                            put("actionTag", d.actionTag)
                            put("isFavorite", d.isFavorite)
                            put("isEncrypted", d.isEncrypted)
                        })
                    }
                    toolSuccess(JSONObject().put("count", docs.size).put("documents", arr).toString(2))
                }

                "search_pdf_text" -> {
                    val docId = args.optLong("docId", -1L)
                    val query = args.optString("query", "").trim()
                    require(docId > 0 && query.isNotEmpty()) { "Provide valid 'docId' and non-empty 'query'." }
                    val doc = repository.getById(docId) ?: error("Document $docId not found.")
                    val zeroBased = engine.searchPagesForText(File(doc.filePath), query)
                    val oneBased = JSONArray(zeroBased.map { it + 1 })
                    val payload = JSONObject()
                        .put("docId", doc.id)
                        .put("fileName", doc.fileName)
                        .put("query", query)
                        .put("matchingPages", oneBased)
                        .put("matchCount", zeroBased.size)
                    toolSuccess(payload.toString(2))
                }

                "extract_pdf_text" -> {
                    val docId = args.optLong("docId", -1L)
                    val maxChars = args.optInt("maxChars", 16000).coerceIn(200, 100000)
                    require(docId > 0) { "Provide valid 'docId'." }
                    val doc = repository.getById(docId) ?: error("Document $docId not found.")
                    val full = engine.extractText(File(doc.filePath))
                    val truncated = full.length > maxChars
                    val payload = JSONObject()
                        .put("docId", doc.id)
                        .put("fileName", doc.fileName)
                        .put("totalChars", full.length)
                        .put("truncated", truncated)
                        .put("text", full.take(maxChars))
                    toolSuccess(payload.toString(2))
                }

                "inspect_pdf_metadata" -> {
                    val docId = args.optLong("docId", -1L)
                    require(docId > 0) { "Provide valid 'docId'." }
                    val doc = repository.getById(docId) ?: error("Document $docId not found.")
                    val info = engine.inspectMetadata(File(doc.filePath))
                    val payload = JSONObject()
                        .put("docId", doc.id)
                        .put("fileName", doc.fileName)
                        .put("folderName", doc.folderName)
                        .put("pageCount", info.pageCount)
                        .put("isEncrypted", info.isEncrypted)
                        .put("pdfVersion", info.pdfVersion)
                        .put("title", info.title)
                        .put("author", info.author)
                        .put("subject", info.subject)
                        .put("keywords", info.keywords)
                        .put("creator", info.creator)
                        .put("fileSizeBytes", info.fileSizeBytes)
                        .put("pageWidthPt", info.pageWidthPt)
                        .put("pageHeightPt", info.pageHeightPt)
                    toolSuccess(payload.toString(2))
                }

                "merge_pdfs" -> {
                    val idsArr = args.optJSONArray("docIds") ?: error("Provide 'docIds' array with >= 2 IDs.")
                    val docIds = (0 until idsArr.length()).mapNotNull { idsArr.optLong(it, -1L).takeIf { id -> id > 0 } }
                    require(docIds.size >= 2) { "Provide at least 2 valid document IDs to merge." }
                    val docs = docIds.map { id -> repository.getById(id) ?: error("Document $id not found.") }
                    val folder = repository.normalizeFolderName(args.optString("folderName", "General"))
                    val outName = args.optString("outputName", "MCP_Merged").ifBlank { "MCP_Merged" }
                    val outFile = repository.createVaultFile(outName, "pdf", folder)
                    val pages = engine.mergePdfs(docs.map { File(it.filePath) }, outFile)
                    val saved = repository.registerOutputPdf(outFile, "Merged", folderName = folder)
                    val payload = JSONObject()
                        .put("docId", saved.id)
                        .put("fileName", saved.fileName)
                        .put("folderName", saved.folderName)
                        .put("pageCount", pages)
                        .put("sizeBytes", saved.sizeBytes)
                    toolSuccess(payload.toString(2))
                }

                "split_pdf" -> {
                    val docId = args.optLong("docId", -1L)
                    val rangeSpec = args.optString("rangeSpec", "").trim()
                    require(docId > 0 && rangeSpec.isNotEmpty()) { "Provide 'docId' and 'rangeSpec' (e.g. '1-2, 3')." }
                    val doc = repository.getById(docId) ?: error("Document $docId not found.")
                    val folder = repository.normalizeFolderName(args.optString("folderName", doc.folderName))
                    val outDir = repository.resolveFolderDir(folder)
                    val base = "${doc.fileName.substringBeforeLast('.')}_mcp"
                    val files = engine.splitByRanges(File(doc.filePath), rangeSpec, outDir, base)
                    val createdArr = JSONArray()
                    files.forEach { f ->
                        val saved = repository.registerOutputPdf(f, "Split", folderName = folder)
                        createdArr.put(JSONObject().put("docId", saved.id).put("fileName", saved.fileName).put("pageCount", saved.pageCount))
                    }
                    toolSuccess(JSONObject().put("createdCount", files.size).put("files", createdArr).toString(2))
                }

                "compare_pdfs" -> {
                    val leftId = args.optLong("leftDocId", -1L)
                    val rightId = args.optLong("rightDocId", -1L)
                    require(leftId > 0 && rightId > 0) { "Provide 'leftDocId' and 'rightDocId'." }
                    val left = repository.getById(leftId) ?: error("Left document $leftId not found.")
                    val right = repository.getById(rightId) ?: error("Right document $rightId not found.")
                    val diff = engine.comparePdfs(File(left.filePath), File(right.filePath))
                    val payload = JSONObject()
                        .put("leftName", diff.leftName)
                        .put("rightName", diff.rightName)
                        .put("leftPages", diff.leftPages)
                        .put("rightPages", diff.rightPages)
                        .put("unchangedCount", diff.unchangedCount)
                        .put("addedLines", JSONArray(diff.addedLines))
                        .put("removedLines", JSONArray(diff.removedLines))
                    toolSuccess(payload.toString(2))
                }

                "watermark_pdf" -> {
                    val docId = args.optLong("docId", -1L)
                    val text = args.optString("text", "").trim()
                    val opacity = args.optDouble("opacity", 0.28).toFloat().coerceIn(0.08f, 0.90f)
                    require(docId > 0 && text.isNotEmpty()) { "Provide 'docId' and non-empty watermark 'text'." }
                    val doc = repository.getById(docId) ?: error("Document $docId not found.")
                    val folder = repository.normalizeFolderName(args.optString("folderName", doc.folderName))
                    val outFile = repository.createVaultFile("${doc.fileName.substringBeforeLast('.')}_wm", "pdf", folder)
                    val pages = engine.stampWatermark(File(doc.filePath), outFile, text, opacity, 35f, 44f)
                    val saved = repository.registerOutputPdf(outFile, "Watermarked", folderName = folder)
                    toolSuccess(JSONObject().put("docId", saved.id).put("fileName", saved.fileName).put("pageCount", pages).toString(2))
                }

                "create_pdf_from_markdown" -> {
                    val title = args.optString("title", "MCP_Document").ifBlank { "MCP_Document" }
                    val markdown = args.optString("markdown", "")
                    require(markdown.isNotBlank()) { "Provide non-empty 'markdown' content." }
                    val folder = repository.normalizeFolderName(args.optString("folderName", "General"))
                    val outFile = repository.createVaultFile(title, "pdf", folder)
                    val blocks = DocumentFormatConverter.parseToBlocks(markdown.toByteArray(Charsets.UTF_8), "$title.md")
                    val pages = DocumentFormatConverter.renderBlocksToPdf(blocks, outFile, title)
                    val saved = repository.registerOutputPdf(outFile, "Converted", folderName = folder)
                    toolSuccess(
                        JSONObject()
                            .put("docId", saved.id)
                            .put("fileName", saved.fileName)
                            .put("folderName", saved.folderName)
                            .put("pageCount", pages)
                            .toString(2)
                    )
                }

                else -> toolError("Unknown PDF Monk tool: $name")
            }
        } catch (e: Exception) {
            toolError(e.message ?: "Tool execution failed")
        }
    }

    private fun toolSuccess(text: String): JSONObject = JSONObject().apply {
        put("content", JSONArray().put(JSONObject().apply {
            put("type", "text")
            put("text", text)
        }))
        put("isError", false)
    }

    private fun toolError(message: String): JSONObject = JSONObject().apply {
        put("content", JSONArray().put(JSONObject().apply {
            put("type", "text")
            put("text", message)
        }))
        put("isError", true)
    }

    private fun successObject(id: Any, result: JSONObject): JSONObject = JSONObject().apply {
        put("jsonrpc", "2.0")
        put("id", id)
        put("result", result)
    }

    private fun errorObject(id: Any, code: Int, message: String): JSONObject = JSONObject().apply {
        put("jsonrpc", "2.0")
        put("id", id)
        put("error", JSONObject().apply {
            put("code", code)
            put("message", message)
        })
    }

    private fun buildToolSpecs(): List<McpToolSpec> {
        fun schema(props: Map<String, Pair<String, String>>, required: List<String> = emptyList()): JSONObject {
            val propsObj = JSONObject()
            props.forEach { (k, pair) ->
                propsObj.put(k, JSONObject().put("type", pair.first).put("description", pair.second))
            }
            return JSONObject().apply {
                put("type", "object")
                put("properties", propsObj)
                if (required.isNotEmpty()) put("required", JSONArray(required))
            }
        }

        return listOf(
            McpToolSpec(
                name = "list_vault_pdfs",
                title = "List Vault PDFs",
                description = "List saved PDFs in PDF Monk Vault & App Folders, with optional folder or text filter.",
                inputSchema = schema(
                    mapOf(
                        "folder" to ("string" to "Optional App Folder filter (e.g. Quick Access, Work, General)"),
                        "query" to ("string" to "Optional search text matching filename, folder, or tag")
                    )
                )
            ),
            McpToolSpec(
                name = "search_pdf_text",
                title = "Search Inside PDF",
                description = "Find 1-based page numbers containing a search query inside a Vault PDF.",
                inputSchema = schema(
                    mapOf(
                        "docId" to ("integer" to "Vault document ID"),
                        "query" to ("string" to "Case-insensitive text query")
                    ),
                    required = listOf("docId", "query")
                )
            ),
            McpToolSpec(
                name = "extract_pdf_text",
                title = "Extract PDF Text",
                description = "Extract plain text from a Vault PDF cleanly offline.",
                inputSchema = schema(
                    mapOf(
                        "docId" to ("integer" to "Vault document ID"),
                        "maxChars" to ("integer" to "Optional max characters to return (default 16000)")
                    ),
                    required = listOf("docId")
                )
            ),
            McpToolSpec(
                name = "inspect_pdf_metadata",
                title = "Inspect Metadata",
                description = "Read PDF version, page count, dimensions, title, author, and encryption status.",
                inputSchema = schema(
                    mapOf("docId" to ("integer" to "Vault document ID")),
                    required = listOf("docId")
                )
            ),
            McpToolSpec(
                name = "merge_pdfs",
                title = "Merge PDFs",
                description = "Combine 2 or more Vault PDFs into a single new document saved to an App Folder.",
                inputSchema = JSONObject().apply {
                    put("type", "object")
                    put("properties", JSONObject().apply {
                        put("docIds", JSONObject().apply {
                            put("type", "array")
                            put("items", JSONObject().put("type", "integer"))
                            put("description", "Ordered list of Vault document IDs to merge")
                        })
                        put("outputName", JSONObject().put("type", "string").put("description", "Base filename for merged PDF"))
                        put("folderName", JSONObject().put("type", "string").put("description", "Target App Folder"))
                    })
                    put("required", JSONArray(listOf("docIds")))
                }
            ),
            McpToolSpec(
                name = "split_pdf",
                title = "Split PDF by Range",
                description = "Split a Vault PDF by page range spec (e.g. '1-2, 3') into new Vault PDFs.",
                inputSchema = schema(
                    mapOf(
                        "docId" to ("integer" to "Vault document ID"),
                        "rangeSpec" to ("string" to "Page ranges like '1-2, 3'"),
                        "folderName" to ("string" to "Target App Folder")
                    ),
                    required = listOf("docId", "rangeSpec")
                )
            ),
            McpToolSpec(
                name = "compare_pdfs",
                title = "Compare Two PDFs",
                description = "Run a line-by-line text diff between two Vault PDFs offline.",
                inputSchema = schema(
                    mapOf(
                        "leftDocId" to ("integer" to "Baseline Vault document ID"),
                        "rightDocId" to ("integer" to "Updated Vault document ID")
                    ),
                    required = listOf("leftDocId", "rightDocId")
                )
            ),
            McpToolSpec(
                name = "watermark_pdf",
                title = "Watermark PDF",
                description = "Stamp a diagonal translucent text watermark across all pages of a Vault PDF.",
                inputSchema = schema(
                    mapOf(
                        "docId" to ("integer" to "Vault document ID"),
                        "text" to ("string" to "Watermark stamp text"),
                        "opacity" to ("number" to "Opacity between 0.08 and 0.90"),
                        "folderName" to ("string" to "Target App Folder")
                    ),
                    required = listOf("docId", "text")
                )
            ),
            McpToolSpec(
                name = "create_pdf_from_markdown",
                title = "Markdown to PDF",
                description = "Generate a formatted PDF directly from Markdown or plain text and save to an App Folder.",
                inputSchema = schema(
                    mapOf(
                        "title" to ("string" to "Document title and base filename"),
                        "markdown" to ("string" to "Markdown body content"),
                        "folderName" to ("string" to "Target App Folder")
                    ),
                    required = listOf("markdown")
                )
            )
        )
    }
}
