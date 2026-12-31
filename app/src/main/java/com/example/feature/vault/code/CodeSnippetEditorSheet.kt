package com.example.feature.vault.code

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ai.AiCodeFormatResult
import com.example.core.ai.AiCodeMetadata
import com.example.core.ai.AiTextResult
import com.example.core.data.local.CodeSnippetEntity
import com.example.core.vault.CodeLanguage
import com.example.core.vault.SyntaxHighlighter
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import java.util.UUID

@Composable
fun CodeSnippetEditorSheet(
    initial: CodeSnippetEntity?,
    existingFolders: List<String>,
    enableAiFeatures: Boolean,
    onSave: (CodeSnippetEntity) -> Unit,
    onDelete: ((CodeSnippetEntity) -> Unit)? = null,
    onAiAutoFillMeta: ((code: String, language: String, onResult: (Result<AiCodeMetadata>) -> Unit) -> Unit)? = null,
    onAiCleanAndFormat: ((code: String, language: String, onResult: (Result<AiCodeFormatResult>) -> Unit) -> Unit)? = null,
    onAiTransformCode: ((code: String, language: String, instruction: String, onResult: (Result<AiTextResult>) -> Unit) -> Unit)? = null,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val style = LocalBlackoutStyle.current
    val context = LocalContext.current

    var title by remember { mutableStateOf(initial?.title ?: "") }
    var language by remember { mutableStateOf(CodeLanguage.fromId(initial?.language ?: "kotlin")) }
    var code by remember { mutableStateOf(initial?.code ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var tags by remember { mutableStateOf(initial?.tags ?: "") }
    var folderName by remember { mutableStateOf(initial?.folderName ?: "") }
    var isFavorite by remember { mutableStateOf(initial?.isFavorite ?: false) }

    var previewMode by remember { mutableStateOf(initial != null) }
    var showLanguageMenu by remember { mutableStateOf(false) }
    var isAiBusy by remember { mutableStateOf(false) }
    var aiStatus by remember { mutableStateOf<String?>(null) }

    val showAiMetaButtons = enableAiFeatures && onAiAutoFillMeta != null

    fun triggerAutoFillMeta(targetField: String? = null) {
        if (isAiBusy || onAiAutoFillMeta == null) return
        if (code.isBlank()) {
            val msg = "Paste some code first, then tap ✨"
            aiStatus = msg
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            return
        }
        isAiBusy = true
        aiStatus = when (targetField) {
            "title" -> "Generating title..."
            "description" -> "Generating description..."
            "tags" -> "Generating tags..."
            "folder" -> "Suggesting folder..."
            else -> "Analyzing snippet..."
        }
        val previousLang = language
        onAiAutoFillMeta(code, language.id) { res ->
            isAiBusy = false
            res.onSuccess { meta ->
                val detectedLang = CodeLanguage.fromId(meta.language)
                language = detectedLang
                if (targetField == "title" || title.isBlank()) title = meta.title
                if (targetField == "description" || targetField == null || description.isBlank()) {
                    if (meta.description.isNotBlank()) description = meta.description
                }
                if (targetField == "tags" || tags.isBlank()) {
                    if (meta.tags.isNotBlank()) tags = meta.tags
                }
                if (targetField == "folder" || folderName.isBlank()) {
                    if (meta.folderName.isNotBlank()) folderName = meta.folderName
                }
                val langNote = if (detectedLang != previousLang) " • ${detectedLang.displayName}" else ""
                val msg = when (targetField) {
                    "title" -> "Title filled$langNote via ${meta.providerUsed}"
                    "description" -> "Description filled$langNote via ${meta.providerUsed}"
                    "tags" -> "Tags filled$langNote via ${meta.providerUsed}"
                    "folder" -> "Folder set$langNote via ${meta.providerUsed}"
                    else -> "Metadata filled$langNote via ${meta.providerUsed}"
                }
                aiStatus = msg
                if (targetField != null) {
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }.onFailure { err ->
                val msg = "AI error: ${err.message}"
                aiStatus = msg
                if (targetField != null) {
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val (lineCount, charCount) = remember(code) { SyntaxHighlighter.countLinesAndChars(code) }
    val highlighted = remember(code, language) { SyntaxHighlighter.highlight(code, language) }

    val canSave = title.isNotBlank() && code.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(style.bgColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("code_snippet_editor")
    ) {
        // CodeKeeper-style Top Bar: Cancel | Add/Edit Snippet | Save
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onClose,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel", color = style.accentColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                text = if (initial == null) "Add Snippet" else "Edit Snippet",
                color = style.textPrimaryColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                fontFamily = style.titleFontFamily,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            )
            Button(
                onClick = {
                    val now = System.currentTimeMillis()
                    val entity = CodeSnippetEntity(
                        id = initial?.id ?: UUID.randomUUID().toString(),
                        title = title.trim(),
                        language = language.id,
                        code = code,
                        description = description.trim(),
                        tags = tags.trim(),
                        folderName = folderName.trim(),
                        isFavorite = isFavorite,
                        createdAt = initial?.createdAt ?: now,
                        updatedAt = now,
                        githubSha = initial?.githubSha,
                        githubPath = initial?.githubPath,
                        syncedAt = initial?.syncedAt ?: 0L,
                        syncDirty = true
                    )
                    onSave(entity)
                },
                enabled = canSave,
                shape = CutCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = style.accentColor,
                    contentColor = style.textPrimaryColor
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("snippet_save_button")
            ) {
                Text("Save", fontWeight = FontWeight.Black, fontSize = 12.sp)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Title Card
            EditorCard(label = "Title *") {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    singleLine = true,
                    placeholder = { Text("Enter snippet title", color = style.textMutedColor.copy(alpha = 0.65f), fontSize = 13.sp) },
                    trailingIcon = {
                        if (showAiMetaButtons) {
                            IconButton(
                                onClick = { triggerAutoFillMeta("title") },
                                enabled = !isAiBusy,
                                modifier = Modifier.testTag("snippet_ai_title_button")
                            ) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = "AI Fill Title",
                                    tint = style.accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    colors = editorFieldColors(style.accentColor, style.textPrimaryColor, style.bgColor),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("snippet_title_input")
                )
            }

            // Language Card with colored pill
            EditorCard(label = "Language *") {
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(style.bgColor)
                            .border(1.dp, GunmetalGray.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clickable { showLanguageMenu = true }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(language.badgeColor)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = language.badgeLabel,
                                color = Color.Black,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = language.displayName,
                            color = style.textPrimaryColor,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Select Language", tint = style.textMutedColor)
                    }

                    DropdownMenu(
                        expanded = showLanguageMenu,
                        onDismissRequest = { showLanguageMenu = false },
                        modifier = Modifier.background(style.surfaceColor)
                    ) {
                        CodeLanguage.entries.forEach { lang ->
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(lang.badgeColor.copy(alpha = 0.22f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(lang.badgeLabel, color = lang.badgeColor, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(lang.displayName, color = style.textPrimaryColor, fontSize = 13.sp)
                                    }
                                },
                                onClick = {
                                    language = lang
                                    showLanguageMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // Code Card with Line Numbers, Edit/Preview toggle, Copy/Paste & Counter
            Surface(
                color = style.surfaceColor,
                shape = CutCornerShape(10.dp),
                border = BorderStroke(1.dp, GunmetalGray.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Code *",
                            color = style.textPrimaryColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText(title.ifBlank { "Snippet" }, code))
                                Toast.makeText(context, "Code copied", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy Code", tint = style.textMutedColor, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val pasted = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                if (pasted.isNotEmpty()) {
                                    code = pasted
                                    previewMode = false
                                }
                            }
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = "Paste Code", tint = style.textMutedColor, modifier = Modifier.size(18.dp))
                        }
                    }

                    // Mode toggle & live line/char counter
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .background(Color(0xFF121822))
                            .border(1.dp, GunmetalGray.copy(alpha = 0.4f), RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 36.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (!previewMode) style.accentColor.copy(alpha = 0.25f) else Color.Transparent)
                                    .clickable { previewMode = false }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Edit Mode",
                                    tint = if (!previewMode) style.accentColor else style.textMutedColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 36.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (previewMode) style.accentColor.copy(alpha = 0.25f) else Color.Transparent)
                                    .clickable { previewMode = true }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Visibility,
                                    contentDescription = "Preview Syntax",
                                    tint = if (previewMode) style.accentColor else style.textMutedColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = "$lineCount lines  $charCount chars",
                            color = style.textMutedColor,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Line number gutter + code editor / highlighted preview
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp)
                            .clip(RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                            .background(Color(0xFF0D1117))
                            .border(1.dp, GunmetalGray.copy(alpha = 0.4f), RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .width(34.dp)
                                .background(Color(0xFF161B22))
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            for (ln in 1..lineCount.coerceAtMost(200)) {
                                Text(
                                    text = "$ln",
                                    color = style.textMutedColor.copy(alpha = 0.6f),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(10.dp)
                        ) {
                            if (previewMode) {
                                if (code.isBlank()) {
                                    Text(
                                        text = "Nothing to preview yet.",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        color = style.textMutedColor,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { previewMode = false }
                                    )
                                } else {
                                    Text(
                                        text = highlighted,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        color = style.textMutedColor,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { previewMode = false }
                                    )
                                }
                            } else {
                                BasicTextField(
                                    value = code,
                                    onValueChange = { code = it },
                                    textStyle = TextStyle(
                                        color = Color(0xFFE2E8F0),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp
                                    ),
                                    cursorBrush = SolidColor(style.accentColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 160.dp)
                                        .testTag("snippet_code_input"),
                                    decorationBox = { inner ->
                                        if (code.isEmpty()) {
                                            Text(
                                                "Enter your code here...",
                                                color = style.textMutedColor.copy(alpha = 0.55f),
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 12.sp
                                            )
                                        }
                                        inner()
                                    }
                                )
                            }
                        }
                    }

                    Text(
                        text = if (previewMode) "Syntax Preview • Tap to edit" else "Edit Mode • Switch eye icon for syntax highlight",
                        color = style.textMutedColor,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(top = 6.dp)
                    )

                    if (enableAiFeatures && (onAiAutoFillMeta != null || onAiTransformCode != null)) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onAiAutoFillMeta != null) {
                                AiActionPill(
                                    label = "AUTO-FILL",
                                    busy = isAiBusy,
                                    accent = style.accentColor,
                                    onClick = { triggerAutoFillMeta(null) }
                                )
                            }
                            if (onAiCleanAndFormat != null) {
                                AiActionPill(
                                    label = "CLEAN & FORMAT",
                                    busy = isAiBusy,
                                    accent = style.accentColor,
                                    onClick = {
                                        if (!isAiBusy && code.isNotBlank()) {
                                            isAiBusy = true
                                            aiStatus = "Detecting language & formatting..."
                                            val previousLang = language
                                            onAiCleanAndFormat(code, language.id) { res ->
                                                isAiBusy = false
                                                res.onSuccess { r ->
                                                    val detectedLang = CodeLanguage.fromId(r.detectedLanguage)
                                                    language = detectedLang
                                                    code = r.formattedCode
                                                    previewMode = true
                                                    aiStatus = if (detectedLang != previousLang) {
                                                        "Detected ${detectedLang.displayName} • Cleaned via ${r.providerUsed}"
                                                    } else {
                                                        "Cleaned ${detectedLang.displayName} via ${r.providerUsed}"
                                                    }
                                                }.onFailure { aiStatus = "AI error: ${it.message}" }
                                            }
                                        }
                                    }
                                )
                            } else if (onAiTransformCode != null) {
                                AiActionPill(
                                    label = "CLEAN & FORMAT",
                                    busy = isAiBusy,
                                    accent = style.accentColor,
                                    onClick = {
                                        if (!isAiBusy && code.isNotBlank()) {
                                            isAiBusy = true
                                            aiStatus = "Cleaning code..."
                                            onAiTransformCode(
                                                code,
                                                language.id,
                                                "Clean, format, and add brief helpful comments without changing behavior or language."
                                            ) { res ->
                                                isAiBusy = false
                                                res.onSuccess { r ->
                                                    code = r.text
                                                    previewMode = true
                                                    aiStatus = "Cleaned via ${r.providerUsed}"
                                                }.onFailure { aiStatus = "AI error: ${it.message}" }
                                            }
                                        }
                                    }
                                )
                            }
                            if (onAiTransformCode != null) {
                                AiActionPill(
                                    label = "EXPLAIN",
                                    busy = isAiBusy,
                                    accent = style.accentColor,
                                    onClick = {
                                        if (!isAiBusy && code.isNotBlank()) {
                                            isAiBusy = true
                                            aiStatus = "Explaining..."
                                            onAiTransformCode(
                                                code,
                                                language.id,
                                                "Explain concisely in 1-2 sentences what this snippet does."
                                            ) { res ->
                                                isAiBusy = false
                                                res.onSuccess { r ->
                                                    description = r.text.take(220)
                                                    aiStatus = "Explained via ${r.providerUsed}"
                                                }.onFailure { aiStatus = "AI error: ${it.message}" }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                        if (!aiStatus.isNullOrBlank()) {
                            Text(
                                text = aiStatus!!,
                                color = style.accentColor,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
            }

            // Description
            EditorCard(label = "Description") {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    placeholder = { Text("Enter snippet description (optional)", color = style.textMutedColor.copy(alpha = 0.65f), fontSize = 12.sp) },
                    trailingIcon = {
                        if (showAiMetaButtons) {
                            IconButton(
                                onClick = { triggerAutoFillMeta("description") },
                                enabled = !isAiBusy,
                                modifier = Modifier.testTag("snippet_ai_description_button")
                            ) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = "AI Fill Description",
                                    tint = style.accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    colors = editorFieldColors(style.accentColor, style.textPrimaryColor, style.bgColor),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Tags
            EditorCard(label = "Tags") {
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    singleLine = true,
                    placeholder = { Text("react, hooks, api", color = style.textMutedColor.copy(alpha = 0.65f), fontSize = 12.sp) },
                    trailingIcon = {
                        if (showAiMetaButtons) {
                            IconButton(
                                onClick = { triggerAutoFillMeta("tags") },
                                enabled = !isAiBusy,
                                modifier = Modifier.testTag("snippet_ai_tags_button")
                            ) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = "AI Fill Tags",
                                    tint = style.accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    colors = editorFieldColors(style.accentColor, style.textPrimaryColor, style.bgColor),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Separate tags with commas (also drives GitHub index metadata).",
                    color = style.textMutedColor,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Folder
            EditorCard(label = "Folder") {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    singleLine = true,
                    placeholder = { Text("No folder selected (maps to GitHub folder)", color = style.textMutedColor.copy(alpha = 0.65f), fontSize = 12.sp) },
                    trailingIcon = {
                        if (showAiMetaButtons) {
                            IconButton(
                                onClick = { triggerAutoFillMeta("folder") },
                                enabled = !isAiBusy,
                                modifier = Modifier.testTag("snippet_ai_folder_button")
                            ) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = "AI Suggest Folder",
                                    tint = style.accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    colors = editorFieldColors(style.accentColor, style.textPrimaryColor, style.bgColor),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (existingFolders.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        existingFolders.forEach { f ->
                            VaultFilterChip(
                                label = f,
                                selected = folderName.equals(f, ignoreCase = true),
                                accent = style.accentColor,
                                onClick = { folderName = f }
                            )
                        }
                    }
                }
            }

            // Favorite & Delete Row
            Surface(
                color = style.surfaceColor,
                shape = CutCornerShape(10.dp),
                border = BorderStroke(1.dp, GunmetalGray.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Favorite", color = style.textPrimaryColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { isFavorite = !isFavorite }) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Toggle Favorite",
                                tint = if (isFavorite) Color(0xFFFF5252) else style.textMutedColor
                            )
                        }
                        if (initial != null && onDelete != null) {
                            IconButton(onClick = { onDelete(initial) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Snippet", tint = Color(0xFFE57373))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
internal fun EditorCard(
    label: String,
    content: @Composable () -> Unit
) {
    val style = LocalBlackoutStyle.current
    Surface(
        color = style.surfaceColor,
        shape = CutCornerShape(10.dp),
        border = BorderStroke(1.dp, GunmetalGray.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                color = style.textPrimaryColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            content()
        }
    }
}

@Composable
internal fun AiActionPill(
    label: String,
    busy: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val style = LocalBlackoutStyle.current
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 38.dp)
            .clip(CutCornerShape(6.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.65f), CutCornerShape(6.dp))
            .clickable(enabled = !busy, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (busy) {
            CircularProgressIndicator(color = accent, strokeWidth = 2.dp, modifier = Modifier.size(13.dp))
        } else {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
        }
        Spacer(modifier = Modifier.width(5.dp))
        Text(label, color = style.textPrimaryColor, fontSize = 10.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
internal fun editorFieldColors(accent: Color, textColor: Color, bgColor: Color) =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = accent,
        unfocusedBorderColor = GunmetalGray.copy(alpha = 0.5f),
        focusedTextColor = textColor,
        unfocusedTextColor = textColor,
        focusedContainerColor = bgColor,
        unfocusedContainerColor = bgColor
    )
