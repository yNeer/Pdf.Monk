package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MonkDatabase
import com.example.data.repository.PdfVaultRepository
import com.example.mcp.McpBindMode
import com.example.mcp.MonkMcpClient
import com.example.mcp.MonkMcpJsonRpc
import com.example.mcp.MonkMcpLocalServer
import com.example.pdf.PdfMonkEngine
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.ServerSocket

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MonkMcpConnectorTest {

    private lateinit var context: Context
    private lateinit var db: MonkDatabase
    private lateinit var repository: PdfVaultRepository
    private lateinit var engine: PdfMonkEngine
    private lateinit var serverScope: CoroutineScope
    private lateinit var server: MonkMcpLocalServer

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        PDFBoxResourceLoader.init(context)
        db = Room.inMemoryDatabaseBuilder(context, MonkDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        engine = PdfMonkEngine(context)
        repository = PdfVaultRepository(context, db.vaultDao(), engine)
        serverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val dispatcher = MonkMcpJsonRpc(repository, engine)
        server = MonkMcpLocalServer(dispatcher, serverScope)
    }

    @After
    fun teardown() {
        server.stop()
        serverScope.cancel()
        db.close()
    }

    @Test
    fun `zero dependency MCP server enforces token and runs initialize tools and pdf creation`() = runBlocking {
        val freePort = ServerSocket(0).use { it.localPort }
        server.updateConfig(port = freePort, bindMode = McpBindMode.LOOPBACK_ONLY, requireAuth = true)
        val startResult = server.start()
        assertTrue(startResult.isSuccess)
        val state = startResult.getOrThrow()

        // 1. Health endpoint responds without domain or external libs
        val health = MonkMcpClient.checkHealth(state.localEndpoint)
        assertTrue(health.ok)
        assertEquals(200, health.statusCode)

        // 2. Rejects unauthorized POST /mcp when Bearer token is missing
        val unauthorized = MonkMcpClient.initialize(state.localEndpoint, bearerToken = "wrong-token")
        assertFalse(unauthorized.ok)
        assertEquals(401, unauthorized.statusCode)

        // 3. Valid Bearer token completes full self-test handshake & tools discovery
        val selfTest = MonkMcpClient.runSelfTest(state.localEndpoint, state.authToken)
        assertTrue(selfTest.summary, selfTest.ok)
        assertEquals(9, selfTest.tools.size)
        assertTrue(selfTest.tools.any { it.name == "search_pdf_text" })

        // 4. Create a real PDF via MCP tools/call, then search inside it via MCP
        val createArgs = JSONObject()
            .put("title", "MCP_Test_Scroll")
            .put("markdown", "# Temple Notes\nSaffron ink and offline PDF synthesis.")
            .put("folderName", "Work")
            .toString()
        val createdRes = MonkMcpClient.callTool(
            state.localEndpoint,
            state.authToken,
            "create_pdf_from_markdown",
            createArgs
        )
        assertTrue(createdRes.summary, createdRes.ok)

        val docs = repository.getAllDocuments()
        assertEquals(1, docs.size)
        assertEquals("Work", docs.first().folderName)

        val searchArgs = JSONObject()
            .put("docId", docs.first().id)
            .put("query", "Saffron")
            .toString()
        val searchRes = MonkMcpClient.callTool(
            state.localEndpoint,
            state.authToken,
            "search_pdf_text",
            searchArgs
        )
        assertTrue(searchRes.ok)
        assertTrue(searchRes.rawPrettyJson.contains("matchingPages"))
        assertTrue(searchRes.rawPrettyJson.contains("1"))
    }
}
