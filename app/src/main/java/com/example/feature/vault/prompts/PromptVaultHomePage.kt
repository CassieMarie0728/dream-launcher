package com.example.feature.vault.prompts

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.local.PromptEntryEntity
import com.example.core.vault.PromptVariableHelper
import com.example.core.vault.VaultRepoConfig
import com.example.feature.vault.code.VaultFilterChip
import com.example.feature.vault.code.editorFieldColors
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

internal fun promptTypeColor(type: String): Color = when (type.uppercase()) {
    "IMAGE" -> Color(0xFFF472B6)
    "CODE" -> Color(0xFF38BDF8)
    "SYSTEM" -> Color(0xFFFBBF24)
    else -> Color(0xFFA78BFA)
}

@Composable
internal fun rememberLocalThumbnail(path: String?): ImageBitmap? {
    var bitmap by remember(path) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(path) {
        bitmap = if (path.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(path)
                    if (!file.exists()) return@runCatching null
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(path, bounds)
                    val maxDim = 512
                    var sample = 1
                    while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                        sample *= 2
                    }
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
                }.getOrNull()
            }
        }
    }
    return bitmap
}

@Composable
fun PromptVaultHomePage(
    prompts: List<PromptEntryEntity>,
    repoConfig: VaultRepoConfig,
    isSyncing: Boolean,
    lastSyncMessage: String?,
    accentOverride: Color? = null,
    onCreatePrompt: () -> Unit,
    onEditPrompt: (PromptEntryEntity) -> Unit,
    onToggleFavorite: (PromptEntryEntity) -> Unit,
    onOpenRepoConfig: () -> Unit,
    onSyncNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalBlackoutStyle.current
    val accent = accentOverride ?: style.accentColor
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<String?>(null) }
    var selectedCollection by remember { mutableStateOf<String?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var fillPromptTarget by remember { mutableStateOf<PromptEntryEntity?>(null) }

    val collections = remember(prompts) {
        prompts.map { it.collectionName.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
    }

    val dirtyCount = remember(prompts) { prompts.count { it.syncDirty } }

    val filtered = remember(prompts, searchQuery, selectedType, selectedCollection, favoritesOnly) {
        val q = searchQuery.trim().lowercase()
        prompts.filter { p ->
            if (favoritesOnly && !p.isFavorite) return@filter false
            if (selectedType != null && !p.promptType.equals(selectedType, ignoreCase = true)) return@filter false
            if (selectedCollection != null && !p.collectionName.equals(selectedCollection, ignoreCase = true)) return@filter false
            if (q.isEmpty()) return@filter true
            p.title.lowercase().contains(q) ||
                p.description.lowercase().contains(q) ||
                p.body.lowercase().contains(q) ||
                p.tags.lowercase().contains(q) ||
                p.collectionName.lowercase().contains(q) ||
                p.promptType.lowercase().contains(q)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("prompt_vault_home_page")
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
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PROMPT VAULT",
                                color = style.textPrimaryColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = style.titleFontFamily,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "${prompts.size} prompt${if (prompts.size == 1) "" else "s"}" +
                                    if (dirtyCount > 0) " • $dirtyCount unsynced" else " • all synced",
                                color = style.textMutedColor,
                                fontSize = 10.sp
                            )
                        }
                        Button(
                            onClick = onCreatePrompt,
                            shape = CutCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = style.textPrimaryColor
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("prompt_vault_new_button")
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
                                .testTag("prompt_vault_repo_button"),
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
                                    .testTag("prompt_vault_sync_button"),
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
                    Text("Search prompts, tags, collections...", color = style.textMutedColor.copy(alpha = 0.7f), fontSize = 12.sp)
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
                    .testTag("prompt_vault_search_input")
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Filter Chips: ALL, FAVS, types, collections
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VaultFilterChip(
                    label = "ALL",
                    selected = selectedType == null && selectedCollection == null && !favoritesOnly,
                    accent = accent,
                    onClick = {
                        selectedType = null
                        selectedCollection = null
                        favoritesOnly = false
                    }
                )
                VaultFilterChip(
                    label = "FAVS",
                    selected = favoritesOnly,
                    accent = accent,
                    onClick = { favoritesOnly = !favoritesOnly }
                )
                listOf("TEXT", "IMAGE", "CODE", "SYSTEM").forEach { type ->
                    VaultFilterChip(
                        label = type,
                        selected = selectedType.equals(type, ignoreCase = true),
                        accent = promptTypeColor(type),
                        onClick = {
                            selectedType = if (selectedType.equals(type, ignoreCase = true)) null else type
                        }
                    )
                }
                collections.forEach { col ->
                    VaultFilterChip(
                        label = col.uppercase(),
                        selected = selectedCollection.equals(col, ignoreCase = true),
                        accent = accent,
                        onClick = {
                            selectedCollection = if (selectedCollection.equals(col, ignoreCase = true)) null else col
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
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = accent.copy(alpha = 0.65f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (prompts.isEmpty()) "YOUR PROMPT VAULT IS EMPTY" else "NO MATCHING PROMPTS",
                            color = style.textPrimaryColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (prompts.isEmpty()) {
                                "Store reusable text, image, JSON, and system prompts with {{variables}}, reference images, AI optimization, and private GitHub backup."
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
                    items(items = filtered, key = { it.id }) { prompt ->
                        PromptCard(
                            prompt = prompt,
                            accent = accent,
                            onOpen = { onEditPrompt(prompt) },
                            onToggleFavorite = { onToggleFavorite(prompt) },
                            onCopy = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText(prompt.title, prompt.body))
                                Toast.makeText(context, "Copied ${prompt.title}", Toast.LENGTH_SHORT).show()
                            },
                            onRunVariables = { fillPromptTarget = prompt }
                        )
                    }
                }
            }
        }

        // Fill & Copy Dialog for parameterized prompts
        fillPromptTarget?.let { target ->
            PromptFillRunnerOverlay(
                prompt = target,
                accent = accent,
                onDismiss = { fillPromptTarget = null },
                onCopyRendered = { rendered ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText(target.title, rendered))
                    Toast.makeText(context, "Filled prompt copied!", Toast.LENGTH_SHORT).show()
                    fillPromptTarget = null
                }
            )
        }
    }
}

@Composable
private fun PromptCard(
    prompt: PromptEntryEntity,
    accent: Color,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCopy: () -> Unit,
    onRunVariables: () -> Unit
) {
    val style = LocalBlackoutStyle.current
    val typeColor = remember(prompt.promptType) { promptTypeColor(prompt.promptType) }
    val vars = remember(prompt.variablesJson, prompt.body) {
        val stored = PromptVariableHelper.decodeVariablesJson(prompt.variablesJson)
        if (stored.isNotEmpty()) stored else PromptVariableHelper.scanVariables(prompt.body)
    }
    val thumb = rememberLocalThumbnail(prompt.imageUri)

    Surface(
        color = style.surfaceColor.copy(alpha = 0.92f),
        shape = CutCornerShape(10.dp),
        border = BorderStroke(1.dp, GunmetalGray.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("prompt_card_${prompt.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(typeColor.copy(alpha = 0.2f))
                        .border(1.dp, typeColor.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = prompt.promptType.uppercase(),
                        color = typeColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )
                }
                if (prompt.bodyFormat.equals("JSON", ignoreCase = true)) {
                    Spacer(modifier = Modifier.width(5.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(style.bgColor)
                            .border(1.dp, GunmetalGray.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text("JSON", color = style.textMutedColor, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = prompt.title,
                    color = style.textPrimaryColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (prompt.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite Prompt",
                        tint = if (prompt.isFavorite) Color(0xFFFF5252) else style.textMutedColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Prompt",
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (prompt.description.isNotBlank()) {
                Text(
                    text = prompt.description,
                    color = style.textMutedColor,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (thumb != null) {
                    Image(
                        bitmap = thumb,
                        contentDescription = "Prompt Reference Image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.dp, typeColor.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF0D1117))
                        .border(1.dp, GunmetalGray.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = prompt.body,
                        color = Color(0xFFD1D5DB),
                        fontFamily = if (prompt.bodyFormat.equals("JSON", ignoreCase = true)) FontFamily.Monospace else FontFamily.Default,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val metaParts = buildList {
                    if (prompt.collectionName.isNotBlank()) add(prompt.collectionName)
                    if (vars.isNotEmpty()) add("${vars.size} var${if (vars.size == 1) "" else "s"}")
                    if (prompt.tags.isNotBlank()) {
                        add(prompt.tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(2).joinToString(" #", prefix = "#"))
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
                if (vars.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 36.dp)
                            .clip(CutCornerShape(5.dp))
                            .background(accent.copy(alpha = 0.2f))
                            .border(1.dp, accent.copy(alpha = 0.65f), CutCornerShape(5.dp))
                            .clickable(onClick = onRunVariables)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("prompt_use_vars_${prompt.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Fill Variables", tint = accent, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("USE", color = style.textPrimaryColor, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Icon(
                    imageVector = if (prompt.syncDirty) Icons.Default.CloudUpload else Icons.Default.CloudDone,
                    contentDescription = if (prompt.syncDirty) "Pending sync" else "Synced to GitHub",
                    tint = if (prompt.syncDirty) Color(0xFFFFB74D) else Color(0xFF66BB6A),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun PromptFillRunnerOverlay(
    prompt: PromptEntryEntity,
    accent: Color,
    onDismiss: () -> Unit,
    onCopyRendered: (String) -> Unit
) {
    BackHandler { onDismiss() }
    val style = LocalBlackoutStyle.current
    val vars = remember(prompt.variablesJson, prompt.body) {
        val stored = PromptVariableHelper.decodeVariablesJson(prompt.variablesJson)
        val scanned = PromptVariableHelper.scanVariables(prompt.body)
        (stored + scanned).distinct()
    }
    val values = remember(prompt.id) { mutableStateMapOf<String, String>() }
    val rendered = PromptVariableHelper.renderPrompt(prompt.body, values.toMap())

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.82f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = style.surfaceColor,
            shape = CutCornerShape(topStart = 18.dp, topEnd = 18.dp),
            border = BorderStroke(1.dp, accent),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .testTag("prompt_fill_runner_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FILL & COPY • ${prompt.title.uppercase()}",
                        color = style.textPrimaryColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = style.textMutedColor)
                    }
                }

                vars.forEach { v ->
                    OutlinedTextField(
                        value = values[v].orEmpty(),
                        onValueChange = { values[v] = it },
                        singleLine = true,
                        label = { Text("{{$v}}", fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                        colors = editorFieldColors(accent, style.textPrimaryColor, style.bgColor),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text("LIVE PREVIEW", color = style.textMutedColor, fontSize = 10.sp, fontWeight = FontWeight.Black)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 180.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0D1117))
                        .border(1.dp, GunmetalGray.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(10.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = rendered,
                        color = Color(0xFFE2E8F0),
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                }

                Button(
                    onClick = { onCopyRendered(rendered) },
                    shape = CutCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("prompt_fill_copy_button")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("COPY RENDERED PROMPT", color = style.textPrimaryColor, fontWeight = FontWeight.Black, fontSize = 12.sp)
                }
            }
        }
    }
}
