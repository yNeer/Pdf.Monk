package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mcp.McpBindMode
import com.example.mcp.McpClientResponse
import com.example.mcp.McpLogEntry
import com.example.mcp.McpServerState
import com.example.mcp.McpToolSpec
import com.example.mcp.MonkMcpClient
import com.example.pdf.MonkRole
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkBackgroundAura
import com.example.ui.components.MonkGlassButton
import com.example.ui.components.MonkIconBadge
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.MonkSquircleIconButton
import com.example.ui.components.MonkTagBadge
import com.example.ui.components.MonkUiIcons
import com.example.ui.components.PlayfulBabyMonkVector
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.InfoCobalt
import com.example.ui.theme.LocalMonkGlass
import com.example.ui.theme.MonkOrangePrimary
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun McpConnectorScreen(
    serverState: McpServerState,
    toolSpecs: List<McpToolSpec>,
    logs: List<McpLogEntry>,
    clientBusy: Boolean,
    clientResponse: McpClientResponse?,
    onBack: () -> Unit,
    onToggleServer: () -> Unit,
    onUpdateConfig: (port: Int?, bindMode: McpBindMode?, requireAuth: Boolean?) -> Unit,
    onRegenerateToken: () -> Unit,
    onClearLogs: () -> Unit,
    onRunSelfTest: () -> Unit,
    onRunClientAction: (endpoint: String, token: String, action: String, tool: String, argsJson: String) -> Unit,
    onNotify: (String) -> Unit
) {
    val glass = LocalMonkGlass.current
    val clipboard = LocalClipboardManager.current
    var portInput by remember(serverState.port) { mutableStateOf(serverState.port.toString()) }
    var clientEndpoint by remember { mutableStateOf(serverState.localEndpoint) }
    var clientToken by remember { mutableStateOf(if (serverState.requireAuth) serverState.authToken else "") }
    var selectedToolName by remember { mutableStateOf("list_vault_pdfs") }
    var argsInput by remember { mutableStateOf("{}") }

    LaunchedEffect(serverState.localEndpoint, serverState.authToken, serverState.requireAuth) {
        if (clientEndpoint.startsWith("http://127.0.0.1")) {
            clientEndpoint = serverState.localEndpoint
            clientToken = if (serverState.requireAuth) serverState.authToken else ""
        }
    }

    val activeUrl = serverState.lanEndpoint?.takeIf { serverState.bindMode == McpBindMode.WIFI_LAN }
        ?: serverState.localEndpoint

    MonkBackgroundAura {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            contentWindowInsets = WindowInsets.statusBars,
            topBar = {
                TopAppBar(
                    title = { Text("MCP Connector", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        MonkSquircleIconButton(
                            onClick = onBack,
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            modifier = Modifier.padding(start = 6.dp).testTag("mcp_back_button")
                        )
                    },
                    actions = {
                        MonkTagBadge(
                            text = if (serverState.isRunning) "LIVE" else "IDLE",
                            accent = if (serverState.isRunning) SuccessEmerald else MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPadding.calculateTopPadding() + 6.dp,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                PlayfulBabyMonkVector(role = MonkRole.CONVERT_JUGGLER, size = 76.dp)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    MonkTagBadge(
                                        text = "ZERO DEPS  •  NO DOMAIN",
                                        accent = InfoCobalt
                                    )
                                    Text(
                                        "Local MCP Bridge",
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                    Text(
                                        "Pure Kotlin JSON-RPC 2.0 + ServerSocket. Exposes ${toolSpecs.size} PDF tools on localhost or Wi-Fi IP.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (serverState.isRunning) SuccessEmerald.copy(alpha = 0.12f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    )
                                    .border(
                                        1.dp,
                                        if (serverState.isRunning) SuccessEmerald.copy(alpha = 0.45f)
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (serverState.isRunning) SuccessEmerald else WarningAmber)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (serverState.isRunning) "Listening on $activeUrl" else "Ready to bind $activeUrl",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${serverState.requestCount} requests handled  •  Auth ${if (serverState.requireAuth) "Bearer" else "Open"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            serverState.error?.let { err ->
                                Text(err, style = MaterialTheme.typography.bodySmall, color = glass.errorText)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MonkPrimaryButton(
                                    onClick = onToggleServer,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mcp_toggle_server_button")
                                ) {
                                    Icon(
                                        imageVector = if (serverState.isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (serverState.isRunning) "Stop Server" else "Start Server")
                                }
                                MonkGlassButton(
                                    onClick = onRunSelfTest,
                                    enabled = !clientBusy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mcp_self_test_button")
                                ) {
                                    if (clientBusy) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text("Self-Test")
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MonkGlassButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(activeUrl))
                                        onNotify("Copied endpoint URL")
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy URL")
                                }
                                MonkGlassButton(
                                    onClick = {
                                        val snippet = MonkMcpClient.buildClientConfigSnippet(
                                            activeUrl,
                                            serverState.authToken,
                                            serverState.requireAuth
                                        )
                                        clipboard.setText(AnnotatedString(snippet))
                                        onNotify("Copied mcpServers JSON config")
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy JSON")
                                }
                            }
                        }
                    }
                }

                item {
                    GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Binding & Security (No Domain Needed)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                McpBindMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = serverState.bindMode == mode,
                                        onClick = { onUpdateConfig(null, mode, null) },
                                        label = { Text("${mode.label} (${mode.hostDesc})") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = portInput,
                                    onValueChange = { portInput = it.filter { ch -> ch.isDigit() }.take(5) },
                                    label = { Text("Port (1024-65535)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                MonkGlassButton(
                                    onClick = {
                                        val parsed = portInput.toIntOrNull()
                                        if (parsed != null && parsed in 1024..65535) {
                                            onUpdateConfig(parsed, null, null)
                                            onNotify("Port set to $parsed")
                                        } else {
                                            onNotify("Enter a valid port (1024-65535)")
                                        }
                                    }
                                ) {
                                    Text("Apply Port")
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    MonkIconBadge(
                                        icon = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        size = 36.dp,
                                        iconSize = 18.dp
                                    )
                                    Column {
                                        Text("Require Bearer Token", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Protects Wi-Fi LAN / loopback endpoints",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = serverState.requireAuth,
                                    onCheckedChange = { onUpdateConfig(null, null, it) }
                                )
                            }

                            if (serverState.requireAuth) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = serverState.authToken,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    MonkSquircleIconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(serverState.authToken))
                                            onNotify("Copied Bearer token")
                                        },
                                        icon = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy token"
                                    )
                                    MonkSquircleIconButton(
                                        onClick = onRegenerateToken,
                                        icon = Icons.Rounded.Refresh,
                                        contentDescription = "Regenerate token"
                                    )
                                }
                            }
                            Text(
                                text = "USB laptop bridge: adb forward tcp:${serverState.port} tcp:${serverState.port}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    GlassBentoCard(elevated = false, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Built-In MCP Client Tester", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Connect directly to any local/LAN MCP URL (HttpURLConnection + org.json).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = clientEndpoint,
                                onValueChange = { clientEndpoint = it },
                                label = { Text("MCP Endpoint URL") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = clientToken,
                                onValueChange = { clientToken = it },
                                label = { Text("Bearer Token (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MonkGlassButton(
                                    onClick = { onRunClientAction(clientEndpoint, clientToken, "initialize", "", "{}") },
                                    enabled = !clientBusy,
                                    modifier = Modifier.weight(1f)
                                ) { Text("Initialize") }
                                MonkGlassButton(
                                    onClick = { onRunClientAction(clientEndpoint, clientToken, "tools/list", "", "{}") },
                                    enabled = !clientBusy,
                                    modifier = Modifier.weight(1f)
                                ) { Text("List Tools") }
                            }

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                toolSpecs.take(6).forEach { spec ->
                                    FilterChip(
                                        selected = selectedToolName == spec.name,
                                        onClick = {
                                            selectedToolName = spec.name
                                            argsInput = when (spec.name) {
                                                "list_vault_pdfs" -> "{}"
                                                "search_pdf_text" -> "{\"docId\":1,\"query\":\"PDF\"}"
                                                "extract_pdf_text" -> "{\"docId\":1,\"maxChars\":600}"
                                                "inspect_pdf_metadata" -> "{\"docId\":1}"
                                                "create_pdf_from_markdown" -> "{\"title\":\"MCP_Note\",\"markdown\":\"# Hello MCP\\nGenerated offline!\"}"
                                                else -> "{\"docId\":1}"
                                            }
                                        },
                                        label = { Text(spec.name, fontSize = 11.sp) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = argsInput,
                                onValueChange = { argsInput = it },
                                label = { Text("Tool Arguments (JSON)") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 4
                            )
                            MonkPrimaryButton(
                                onClick = {
                                    onRunClientAction(clientEndpoint, clientToken, "tools/call", selectedToolName, argsInput)
                                },
                                enabled = !clientBusy,
                                modifier = Modifier.fillMaxWidth().testTag("mcp_client_call_button")
                            ) {
                                Text("Invoke \"$selectedToolName\"")
                            }

                            clientResponse?.let { resp ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (resp.ok) SuccessEmerald.copy(alpha = 0.09f)
                                            else ErrorCrimson.copy(alpha = 0.09f)
                                        )
                                        .border(
                                            1.dp,
                                            if (resp.ok) SuccessEmerald.copy(alpha = 0.35f) else ErrorCrimson.copy(alpha = 0.35f),
                                            RoundedCornerShape(14.dp)
                                        )
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = resp.summary,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (resp.ok) glass.successText else glass.errorText
                                    )
                                    Text(
                                        text = resp.rawPrettyJson.take(2500),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.horizontalScroll(rememberScrollState())
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text("Exposed PDF Monk MCP Tools (${toolSpecs.size})", style = MaterialTheme.typography.titleLarge)
                }

                items(toolSpecs, key = { it.name }) { spec ->
                    GlassBentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MonkIconBadge(
                                icon = MonkUiIcons.BridgeLink,
                                contentDescription = null,
                                size = 38.dp,
                                iconSize = 18.dp
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(spec.name, style = MaterialTheme.typography.titleSmall, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                Text(spec.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Live Request Log (${logs.size})", style = MaterialTheme.typography.titleLarge)
                        if (logs.isNotEmpty()) {
                            TextButton(onClick = onClearLogs) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Clear")
                            }
                        }
                    }
                }

                if (logs.isEmpty()) {
                    item {
                        GlassBentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                            Text(
                                "No MCP requests yet. Tap Self-Test or connect an external MCP client.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(logs, key = { it.id }) { log ->
                        GlassBentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${log.httpMethod} ${log.path} • ${log.rpcMethod}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        "${log.detail} • ${log.durationMs} ms",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                MonkTagBadge(
                                    text = "${log.statusCode}",
                                    accent = if (log.statusCode in 200..299) SuccessEmerald else ErrorCrimson
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
