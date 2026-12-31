package com.example.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.mcp.McpConfigCodec
import com.example.core.mcp.McpServerConfig
import com.example.core.mcp.McpServerTestResult
import com.example.core.mcp.McpToolInfo
import com.example.core.mcp.McpTransport
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import java.util.UUID

@Composable
internal fun SettingsMcpSection(
    servers: List<McpServerConfig>,
    layoutStyle: String,
    onSaveServer: (McpServerConfig) -> Unit,
    onDeleteServer: (String) -> Unit,
    onImportServers: (List<McpServerConfig>) -> Unit,
    onTestServer: (McpServerConfig, (Result<McpServerTestResult>) -> Unit) -> Unit,
    onCallTool: (McpServerConfig, toolName: String, argsJson: String, (Result<String>) -> Unit) -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val context = LocalContext.current
    val isTerminal = layoutStyle == "RAW_TERMINAL"

    var editingServer by remember { mutableStateOf<McpServerConfig?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showJsonDialog by remember { mutableStateOf(false) }
    var runningToolTarget by remember { mutableStateOf<Pair<McpServerConfig, McpToolInfo>?>(null) }

    val testingIds = remember { mutableStateMapOf<String, Boolean>() }
    val testResults = remember { mutableStateMapOf<String, Result<McpServerTestResult>>() }

    SectionHeader(title = "MCP SERVERS (STREAMABLE HTTP)", isTerminal = isTerminal)
    SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Hub,
                    contentDescription = null,
                    tint = blackoutStyle.accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${servers.size} configured • ${servers.count { it.isRunnableOnAndroid && it.enabled }} active HTTP",
                    color = blackoutStyle.textPrimaryColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Connect remote HTTPS MCP servers, import mcpServers JSON, and test or run tools live. Local stdio entries (npx/uvx) are kept as desktop reference only.",
                color = blackoutStyle.textMutedColor,
                fontSize = 9.5.sp
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        editingServer = null
                        showAddDialog = true
                    },
                    shape = CutCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("mcp_add_server_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ADD SERVER", fontSize = 10.sp, fontWeight = FontWeight.Black)
                }
                OutlinedButton(
                    onClick = { showJsonDialog = true },
                    shape = CutCornerShape(6.dp),
                    border = BorderStroke(1.dp, GunmetalGray.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("mcp_import_json_button")
                ) {
                    Icon(Icons.Default.Code, contentDescription = null, tint = blackoutStyle.textPrimaryColor, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("IMPORT / EXPORT", color = blackoutStyle.textPrimaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (servers.isEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CutCornerShape(8.dp))
                        .background(blackoutStyle.bgColor)
                        .border(1.dp, GunmetalGray.copy(alpha = 0.4f), CutCornerShape(8.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "No MCP servers added yet. Tap ADD SERVER for a Streamable HTTP endpoint or paste a Codex/Cursor mcpServers JSON block.",
                        color = blackoutStyle.textMutedColor,
                        fontSize = 10.sp
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    servers.forEach { server ->
                        McpServerCard(
                            server = server,
                            isTesting = testingIds[server.id] == true,
                            testResult = testResults[server.id],
                            onToggleEnabled = { onSaveServer(server.copy(enabled = it)) },
                            onTest = {
                                testingIds[server.id] = true
                                onTestServer(server) { res ->
                                    testingIds[server.id] = false
                                    testResults[server.id] = res
                                }
                            },
                            onEdit = {
                                editingServer = server
                                showAddDialog = true
                            },
                            onDelete = {
                                testResults.remove(server.id)
                                onDeleteServer(server.id)
                            },
                            onRunTool = { tool -> runningToolTarget = server to tool }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        McpServerEditDialog(
            initial = editingServer,
            onDismiss = {
                showAddDialog = false
                editingServer = null
            },
            onSave = { updated ->
                onSaveServer(updated)
                showAddDialog = false
                editingServer = null
            }
        )
    }

    if (showJsonDialog) {
        McpJsonImportExportDialog(
            existingServers = servers,
            onCopyExport = { json ->
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Blackout MCP Config", json))
                Toast.makeText(context, "Redacted MCP JSON copied", Toast.LENGTH_SHORT).show()
            },
            onImport = { imported ->
                onImportServers(imported)
                showJsonDialog = false
                Toast.makeText(context, "Imported ${imported.size} MCP server(s)", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showJsonDialog = false }
        )
    }

    runningToolTarget?.let { (server, tool) ->
        McpRunToolDialog(
            server = server,
            tool = tool,
            onCallTool = { argsJson, cb -> onCallTool(server, tool.name, argsJson, cb) },
            onDismiss = { runningToolTarget = null }
        )
    }
}

@Composable
private fun McpServerCard(
    server: McpServerConfig,
    isTesting: Boolean,
    testResult: Result<McpServerTestResult>?,
    onToggleEnabled: (Boolean) -> Unit,
    onTest: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRunTool: (McpToolInfo) -> Unit
) {
    val style = LocalBlackoutStyle.current
    val isHttp = server.transport == McpTransport.STREAMABLE_HTTP
    val badgeColor = if (isHttp) Color(0xFF4CAF50) else Color(0xFFFFB300)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CutCornerShape(8.dp))
            .background(style.bgColor)
            .border(1.dp, GunmetalGray.copy(alpha = 0.55f), CutCornerShape(8.dp))
            .padding(10.dp)
            .testTag("mcp_server_card_${server.name}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = server.name,
                        color = style.textPrimaryColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .clip(CutCornerShape(4.dp))
                            .background(badgeColor.copy(alpha = 0.18f))
                            .border(1.dp, badgeColor.copy(alpha = 0.6f), CutCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = if (isHttp) "HTTP" else "STDIO • DESKTOP",
                            color = badgeColor,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                Text(
                    text = if (isHttp) server.url else "${server.command} ${server.args.joinToString(" ")}".trim(),
                    color = style.textMutedColor,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontFamily = FontFamily.Monospace
                )
                if (isHttp) {
                    Text(
                        text = McpConfigCodec.formatHeaderSummary(server.headers),
                        color = style.textMutedColor.copy(alpha = 0.8f),
                        fontSize = 8.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (isHttp) {
                Switch(
                    checked = server.enabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (isHttp) {
                OutlinedButton(
                    onClick = onTest,
                    enabled = !isTesting,
                    shape = CutCornerShape(6.dp),
                    border = BorderStroke(1.dp, style.accentColor.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("mcp_test_button_${server.name}")
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(color = style.accentColor, strokeWidth = 2.dp, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("TESTING...", color = style.textPrimaryColor, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = style.accentColor, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("TEST & LIST TOOLS", color = style.textPrimaryColor, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Text(
                    text = "Requires HTTPS bridge to run on Android",
                    color = Color(0xFFFFB300),
                    fontSize = 9.sp,
                    modifier = Modifier.weight(1f)
                )
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit MCP Server", tint = style.textMutedColor, modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete MCP Server", tint = Color(0xFFE57373), modifier = Modifier.size(17.dp))
                }
            }
        }

        testResult?.let { res ->
            Spacer(modifier = Modifier.height(6.dp))
            res.onSuccess { ok ->
                Text(
                    text = "Connected: ${ok.serverName} • ${ok.tools.size} tool(s) (${ok.protocolVersion})",
                    color = Color(0xFF66BB6A),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold
                )
                if (ok.tools.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ok.tools.take(12).forEach { tool ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CutCornerShape(5.dp))
                                    .background(style.surfaceColor)
                                    .border(1.dp, GunmetalGray.copy(alpha = 0.4f), CutCornerShape(5.dp))
                                    .clickable { onRunTool(tool) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .minimumInteractiveComponentSize(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tool.name, color = style.textPrimaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    if (tool.description.isNotBlank()) {
                                        Text(tool.description, color = style.textMutedColor, fontSize = 8.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Text("RUN", color = style.accentColor, fontSize = 9.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }.onFailure { err ->
                Text(
                    text = "Error: ${err.message ?: "Connection failed"}",
                    color = Color(0xFFE57373),
                    fontSize = 9.5.sp
                )
            }
        }
    }
}

@Composable
private fun McpServerEditDialog(
    initial: McpServerConfig?,
    onDismiss: () -> Unit,
    onSave: (McpServerConfig) -> Unit
) {
    val style = LocalBlackoutStyle.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var transport by remember { mutableStateOf(initial?.transport ?: McpTransport.STREAMABLE_HTTP) }
    var url by remember { mutableStateOf(initial?.url ?: "") }
    var headersText by remember { mutableStateOf(initial?.let { McpConfigCodec.formatHeadersBlock(it.headers) } ?: "") }
    var command by remember { mutableStateOf(initial?.command ?: "") }
    var argsText by remember { mutableStateOf(initial?.args?.joinToString(" ") ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = style.textPrimaryColor,
        unfocusedTextColor = style.textPrimaryColor,
        focusedBorderColor = style.accentColor,
        unfocusedBorderColor = GunmetalGray.copy(alpha = 0.6f),
        focusedContainerColor = style.bgColor,
        unfocusedContainerColor = style.bgColor
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = style.surfaceColor,
        title = {
            Text(
                text = if (initial == null) "Add MCP Server" else "Edit MCP Server",
                color = style.textPrimaryColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Server name", fontSize = 11.sp) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("mcp_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    McpTransport.entries.forEach { t ->
                        val selected = transport == t
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(CutCornerShape(6.dp))
                                .background(if (selected) style.accentColor.copy(alpha = 0.25f) else style.bgColor)
                                .border(1.dp, if (selected) style.accentColor else GunmetalGray.copy(alpha = 0.5f), CutCornerShape(6.dp))
                                .clickable { transport = t }
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(t.label, color = style.textPrimaryColor, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
                if (transport == McpTransport.STREAMABLE_HTTP) {
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("Endpoint URL (https://...)", fontSize = 11.sp) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("mcp_url_input")
                    )
                    OutlinedTextField(
                        value = headersText,
                        onValueChange = { headersText = it },
                        label = { Text("Headers (one per line)", fontSize = 11.sp) },
                        placeholder = { Text("Authorization: Bearer ...", fontSize = 10.sp) },
                        minLines = 2,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("mcp_headers_input")
                    )
                } else {
                    Text(
                        text = "Saved as reference only — Android cannot execute desktop stdio commands.",
                        color = Color(0xFFFFB300),
                        fontSize = 9.5.sp
                    )
                    OutlinedTextField(
                        value = command,
                        onValueChange = { command = it },
                        label = { Text("Command (e.g. npx)", fontSize = 11.sp) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = argsText,
                        onValueChange = { argsText = it },
                        label = { Text("Args (space separated)", fontSize = 11.sp) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                errorMsg?.let { Text(it, color = Color(0xFFE57373), fontSize = 10.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isEmpty()) {
                        errorMsg = "Enter a server name."
                        return@Button
                    }
                    if (transport == McpTransport.STREAMABLE_HTTP) {
                        if (McpConfigCodec.validateEndpointUrl(url) == null) {
                            errorMsg = "URL must start with http:// or https://."
                            return@Button
                        }
                    } else if (command.isBlank()) {
                        errorMsg = "Enter a command for stdio reference."
                        return@Button
                    }
                    onSave(
                        McpServerConfig(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            name = cleanName,
                            transport = transport,
                            url = url.trim(),
                            headers = if (transport == McpTransport.STREAMABLE_HTTP) McpConfigCodec.parseHeadersBlock(headersText) else emptyMap(),
                            command = command.trim(),
                            args = argsText.trim().split(Regex("\\s+")).filter { it.isNotEmpty() },
                            enabled = initial?.enabled ?: (transport == McpTransport.STREAMABLE_HTTP)
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = style.accentColor),
                modifier = Modifier.testTag("mcp_save_server_button")
            ) {
                Text("SAVE", fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = style.textMutedColor)
            }
        }
    )
}

@Composable
private fun McpJsonImportExportDialog(
    existingServers: List<McpServerConfig>,
    onCopyExport: (String) -> Unit,
    onImport: (List<McpServerConfig>) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalBlackoutStyle.current
    var jsonInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = style.surfaceColor,
        title = {
            Text("Import / Export MCP JSON", color = style.textPrimaryColor, fontSize = 15.sp, fontWeight = FontWeight.Black)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Paste standard {\"mcpServers\": { ... }} JSON. Remote HTTP servers become active; stdio entries are imported as reference only.",
                    color = style.textMutedColor,
                    fontSize = 10.sp
                )
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = {
                        jsonInput = it
                        errorMsg = null
                    },
                    placeholder = { Text("{\"mcpServers\":{\"my-api\":{\"url\":\"https://.../mcp\"}}}", fontSize = 9.5.sp, fontFamily = FontFamily.Monospace) },
                    minLines = 5,
                    maxLines = 9,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = style.textPrimaryColor,
                        unfocusedTextColor = style.textPrimaryColor,
                        focusedBorderColor = style.accentColor,
                        unfocusedBorderColor = GunmetalGray.copy(alpha = 0.6f),
                        focusedContainerColor = style.bgColor,
                        unfocusedContainerColor = style.bgColor
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("mcp_json_input")
                )
                if (existingServers.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { onCopyExport(McpConfigCodec.exportToMcpJson(existingServers, includeSecrets = false)) },
                        shape = CutCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("COPY EXPORTED JSON (SECRETS REDACTED)", color = style.textPrimaryColor, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                errorMsg?.let { Text(it, color = Color(0xFFE57373), fontSize = 10.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    McpConfigCodec.importFromMcpJson(jsonInput)
                        .onSuccess { onImport(it) }
                        .onFailure { errorMsg = it.message ?: "Invalid MCP JSON." }
                },
                colors = ButtonDefaults.buttonColors(containerColor = style.accentColor),
                modifier = Modifier.testTag("mcp_import_confirm_button")
            ) {
                Text("IMPORT", fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = style.textMutedColor)
            }
        }
    )
}

@Composable
private fun McpRunToolDialog(
    server: McpServerConfig,
    tool: McpToolInfo,
    onCallTool: (String, (Result<String>) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalBlackoutStyle.current
    var argsJson by remember { mutableStateOf("{}") }
    var isRunning by remember { mutableStateOf(false) }
    var output by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = style.surfaceColor,
        title = {
            Column {
                Text(tool.name, color = style.textPrimaryColor, fontSize = 14.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                Text("Server: ${server.name}", color = style.textMutedColor, fontSize = 10.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (tool.description.isNotBlank()) {
                    Text(tool.description, color = style.textMutedColor, fontSize = 10.5.sp)
                }
                OutlinedTextField(
                    value = argsJson,
                    onValueChange = { argsJson = it },
                    label = { Text("Arguments (JSON)", fontSize = 10.5.sp) },
                    minLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = style.textPrimaryColor,
                        unfocusedTextColor = style.textPrimaryColor,
                        focusedBorderColor = style.accentColor,
                        unfocusedBorderColor = GunmetalGray.copy(alpha = 0.6f),
                        focusedContainerColor = style.bgColor,
                        unfocusedContainerColor = style.bgColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                output?.let { text ->
                    Surface(
                        color = style.bgColor,
                        shape = CutCornerShape(6.dp),
                        border = BorderStroke(1.dp, if (isError) Color(0xFFE57373) else Color(0xFF4CAF50).copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = text,
                            color = if (isError) Color(0xFFE57373) else style.textPrimaryColor,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!isRunning) {
                        isRunning = true
                        onCallTool(argsJson) { res ->
                            isRunning = false
                            res.onSuccess {
                                isError = false
                                output = it
                            }.onFailure {
                                isError = true
                                output = it.message ?: "Tool call failed"
                            }
                        }
                    }
                },
                enabled = !isRunning,
                colors = ButtonDefaults.buttonColors(containerColor = style.accentColor)
            ) {
                Text(if (isRunning) "RUNNING..." else "CALL TOOL", fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = style.textMutedColor)
            }
        }
    )
}
