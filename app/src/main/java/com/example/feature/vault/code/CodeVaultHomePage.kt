package com.example.feature.vault.code

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.local.CodeSnippetEntity
import com.example.core.vault.CodeLanguage
import com.example.core.vault.SyntaxHighlighter
import com.example.core.vault.VaultRepoConfig
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle

@Composable
fun CodeVaultHomePage(
    snippets: List<CodeSnippetEntity>,
    repoConfig: VaultRepoConfig,
    isSyncing: Boolean,
    lastSyncMessage: String?,
    accentOverride: Color? = null,
    onCreateSnippet: () -> Unit,
    onEditSnippet: (CodeSnippetEntity) -> Unit,
    onToggleFavorite: (CodeSnippetEntity) -> Unit,
    onOpenRepoConfig: () -> Unit,
    onSyncNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalBlackoutStyle.current
    val accent = accentOverride ?: style.accentColor
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }

    val folders = remember(snippets) {
        snippets.map { it.folderName.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
    }

    val dirtyCount = remember(snippets) { snippets.count { it.syncDirty } }

    val filtered = remember(snippets, searchQuery, selectedFolder, favoritesOnly) {
        val q = searchQuery.trim().lowercase()
        snippets.filter { s ->
            if (favoritesOnly && !s.isFavorite) return@filter false
            if (selectedFolder != null && !s.folderName.equals(selectedFolder, ignoreCase = true)) return@filter false
            if (q.isEmpty()) return@filter true
            s.title.lowercase().contains(q) ||
                s.language.lowercase().contains(q) ||
                s.tags.lowercase().contains(q) ||
                s.description.lowercase().contains(q) ||
                s.folderName.lowercase().contains(q) ||
                s.code.lowercase().contains(q)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("code_vault_home_page")
    ) {
        // Header + Repo Sync Status
        Surface(
            color = style.surfaceColor.copy(alpha = 0.88f),
            shape = CutCornerShape(10.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Code,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CODE VAULT",
                            color = style.textPrimaryColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = style.titleFontFamily,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "${snippets.size} snippet${if (snippets.size == 1) "" else "s"}" +
                                if (dirtyCount > 0) " • $dirtyCount unsynced" else " • all synced",
                            color = style.textMutedColor,
                            fontSize = 10.sp
                        )
                    }
                    Button(
                        onClick = onCreateSnippet,
                        shape = CutCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = style.textPrimaryColor
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("code_vault_new_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("NEW", fontSize = 11.sp, fontWeight = FontWeight.Black)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 40.dp)
                            .clip(CutCornerShape(6.dp))
                            .background(style.bgColor.copy(alpha = 0.85f))
                            .border(
                                1.dp,
                                if (repoConfig.isConnected) Color(0xFF4CAF50).copy(alpha = 0.5f) else GunmetalGray.copy(alpha = 0.45f),
                                CutCornerShape(6.dp)
                            )
                            .clickable(onClick = onOpenRepoConfig)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("code_vault_repo_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when {
                                !repoConfig.isConnected -> Icons.Default.CloudOff
                                dirtyCount > 0 -> Icons.Default.CloudUpload
                                else -> Icons.Default.CloudDone
                            },
                            contentDescription = "GitHub Repo Config",
                            tint = when {
                                !repoConfig.isConnected -> style.textMutedColor
                                dirtyCount > 0 -> Color(0xFFFFB74D)
                                else -> Color(0xFF66BB6A)
                            },
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (repoConfig.isConnected) repoConfig.slug else "Connect private GitHub repo",
                            color = style.textPrimaryColor.copy(alpha = 0.9f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (repoConfig.isConnected) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 40.dp)
                                .clip(CutCornerShape(6.dp))
                                .background(style.bgColor)
                                .border(1.dp, accent.copy(alpha = 0.5f), CutCornerShape(6.dp))
                                .clickable(enabled = !isSyncing, onClick = onSyncNow)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("code_vault_sync_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    color = accent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Sync, contentDescription = "Sync Now", tint = accent, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("SYNC", color = style.textPrimaryColor, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }
                if (!lastSyncMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = lastSyncMessage,
                        color = style.textMutedColor,
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null, tint = style.textMutedColor, modifier = Modifier.size(18.dp))
            },
            placeholder = {
                Text("Search title, language, tags, code...", color = style.textMutedColor.copy(alpha = 0.7f), fontSize = 12.sp)
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accent,
                unfocusedBorderColor = GunmetalGray.copy(alpha = 0.5f),
                focusedTextColor = style.textPrimaryColor,
                unfocusedTextColor = style.textPrimaryColor,
                focusedContainerColor = style.surfaceColor.copy(alpha = 0.85f),
                unfocusedContainerColor = style.surfaceColor.copy(alpha = 0.7f)
            ),
            shape = CutCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("code_vault_search_input")
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VaultFilterChip(
                label = "ALL",
                selected = selectedFolder == null && !favoritesOnly,
                accent = accent,
                onClick = {
                    selectedFolder = null
                    favoritesOnly = false
                }
            )
            VaultFilterChip(
                label = "FAVS",
                selected = favoritesOnly,
                accent = accent,
                onClick = { favoritesOnly = !favoritesOnly }
            )
            folders.forEach { folder ->
                VaultFilterChip(
                    label = folder.uppercase(),
                    selected = selectedFolder.equals(folder, ignoreCase = true),
                    accent = accent,
                    onClick = {
                        selectedFolder = if (selectedFolder.equals(folder, ignoreCase = true)) null else folder
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Code,
                        contentDescription = null,
                        tint = accent.copy(alpha = 0.65f),
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (snippets.isEmpty()) "YOUR CODE VAULT IS EMPTY" else "NO MATCHING SNIPPETS",
                        color = style.textPrimaryColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (snippets.isEmpty()) {
                            "Save snippets with syntax highlighting, line numbers, AI cleanup, and automatic private GitHub backup."
                        } else {
                            "Try clearing filters or searching another keyword."
                        },
                        color = style.textMutedColor,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items = filtered, key = { it.id }) { snippet ->
                    SnippetCard(
                        snippet = snippet,
                        accent = accent,
                        onOpen = { onEditSnippet(snippet) },
                        onToggleFavorite = { onToggleFavorite(snippet) },
                        onCopy = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText(snippet.title, snippet.code))
                            Toast.makeText(context, "Copied ${snippet.title}", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SnippetCard(
    snippet: CodeSnippetEntity,
    accent: Color,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCopy: () -> Unit
) {
    val style = LocalBlackoutStyle.current
    val lang = remember(snippet.language) { CodeLanguage.fromId(snippet.language) }
    val previewCode = remember(snippet.code) {
        snippet.code.lines().take(5).joinToString("\n")
    }
    val highlighted = remember(previewCode, lang) {
        SyntaxHighlighter.highlight(previewCode, lang)
    }
    val (lineCount, charCount) = remember(snippet.code) {
        SyntaxHighlighter.countLinesAndChars(snippet.code)
    }

    Surface(
        color = style.surfaceColor.copy(alpha = 0.92f),
        shape = CutCornerShape(10.dp),
        border = BorderStroke(1.dp, GunmetalGray.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("snippet_card_${snippet.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(lang.badgeColor.copy(alpha = 0.22f))
                        .border(1.dp, lang.badgeColor.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = lang.badgeLabel,
                        color = lang.badgeColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = snippet.title,
                    color = style.textPrimaryColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (snippet.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite Snippet",
                        tint = if (snippet.isFavorite) Color(0xFFFF5252) else style.textMutedColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Code",
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (snippet.description.isNotBlank()) {
                Text(
                    text = snippet.description,
                    color = style.textMutedColor,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            // Syntax-highlighted preview block
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF0D1117))
                    .border(1.dp, GunmetalGray.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = highlighted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val metaParts = buildList {
                    if (snippet.folderName.isNotBlank()) add(snippet.folderName)
                    add("$lineCount ln • $charCount ch")
                    if (snippet.tags.isNotBlank()) {
                        add(snippet.tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(2).joinToString(" #", prefix = "#"))
                    }
                }
                Text(
                    text = metaParts.joinToString(" • "),
                    color = style.textMutedColor,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (snippet.syncDirty) Icons.Default.CloudUpload else Icons.Default.CloudDone,
                    contentDescription = if (snippet.syncDirty) "Pending sync" else "Synced to GitHub",
                    tint = if (snippet.syncDirty) Color(0xFFFFB74D) else Color(0xFF66BB6A),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
internal fun VaultFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val style = LocalBlackoutStyle.current
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 36.dp)
            .clip(CutCornerShape(6.dp))
            .background(if (selected) accent.copy(alpha = 0.25f) else style.surfaceColor.copy(alpha = 0.75f))
            .border(
                1.dp,
                if (selected) accent else GunmetalGray.copy(alpha = 0.45f),
                CutCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) style.textPrimaryColor else style.textMutedColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1
        )
    }
}
