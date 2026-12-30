package com.example.feature.vault.prompts

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ai.AiPromptIdentity
import com.example.core.ai.AiTextResult
import com.example.core.data.local.PromptEntryEntity
import com.example.core.vault.PromptImageStorage
import com.example.core.vault.PromptVariableHelper
import com.example.feature.vault.code.AiActionPill
import com.example.feature.vault.code.VaultFilterChip
import com.example.feature.vault.code.editorFieldColors
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun PromptEditorSheet(
    initial: PromptEntryEntity?,
    existingCollections: List<String>,
    enableAiFeatures: Boolean,
    onSave: (PromptEntryEntity) -> Unit,
    onDelete: ((PromptEntryEntity) -> Unit)? = null,
    onAiSuggestIdentity: ((body: String, bodyFormat: String, onResult: (Result<AiPromptIdentity>) -> Unit) -> Unit)? = null,
    onAiOptimizeBody: ((body: String, bodyFormat: String, promptType: String, onResult: (Result<AiTextResult>) -> Unit) -> Unit)? = null,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val style = LocalBlackoutStyle.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var body by remember { mutableStateOf(initial?.body ?: "") }
    var bodyFormat by remember { mutableStateOf(initial?.bodyFormat ?: "NORMAL") }
    var promptType by remember { mutableStateOf(initial?.promptType ?: "TEXT") }
    var imagePath by remember { mutableStateOf(initial?.imageUri) }
    var isFavorite by remember { mutableStateOf(initial?.isFavorite ?: false) }

    var variables by remember {
        mutableStateOf(PromptVariableHelper.decodeVariablesJson(initial?.variablesJson ?: "[]"))
    }
    var tagList by remember {
        mutableStateOf(
            initial?.tags
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.distinct()
                ?: emptyList()
        )
    }
    var tagInput by remember { mutableStateOf("") }
    var collectionName by remember { mutableStateOf(initial?.collectionName ?: "") }
    var collectionInput by remember { mutableStateOf(initial?.collectionName ?: "") }

    var showAddVarDialog by remember { mutableStateOf(false) }
    var newVarName by remember { mutableStateOf("") }
    var isAiBusy by remember { mutableStateOf(false) }
    var aiStatus by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val saved = PromptImageStorage.copyFromPickerUri(context, uri)
                if (saved != null) {
                    val previous = imagePath
                    imagePath = saved
                    if (previous != null && previous != initial?.imageUri) {
                        PromptImageStorage.deleteIfOwned(context, previous)
                    }
                } else {
                    Toast.makeText(context, "Could not attach image", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val previewBitmap = rememberLocalThumbnail(imagePath)
    val isJsonMode = bodyFormat.equals("JSON", ignoreCase = true)
    val isJsonValid = remember(body, isJsonMode) {
        if (!isJsonMode) true else PromptVariableHelper.isValidJsonBody(body)
    }
    val canSave = title.isNotBlank() && body.isNotBlank()

    fun triggerSave() {
        if (!canSave) {
            Toast.makeText(context, "Add a title and prompt body first.", Toast.LENGTH_SHORT).show()
            return
        }
        val mergedVars = (variables + PromptVariableHelper.scanVariables(body)).distinct()
        val now = System.currentTimeMillis()
        val cleanedCollection = collectionInput.trim().ifBlank { collectionName.trim() }
        val entity = PromptEntryEntity(
            id = initial?.id ?: UUID.randomUUID().toString(),
            title = title.trim(),
            description = description.trim(),
            body = body,
            bodyFormat = if (isJsonMode) "JSON" else "NORMAL",
            variablesJson = PromptVariableHelper.encodeVariablesJson(mergedVars),
            imageUri = imagePath,
            tags = tagList.joinToString(", "),
            collectionName = cleanedCollection,
            promptType = promptType.uppercase(),
            isFavorite = isFavorite,
            createdAt = initial?.createdAt ?: now,
            updatedAt = now,
            githubSha = initial?.githubSha,
            githubPath = initial?.githubPath,
            syncedAt = initial?.syncedAt ?: 0L,
            syncDirty = true
        )
        onSave(entity)
    }

    fun triggerIdentityAi() {
        if (!enableAiFeatures || onAiSuggestIdentity == null || isAiBusy) return
        if (body.isBlank()) {
            Toast.makeText(context, "Write your prompt body first so AI can name it.", Toast.LENGTH_SHORT).show()
            return
        }
        isAiBusy = true
        aiStatus = "Generating identity..."
        onAiSuggestIdentity(body, bodyFormat) { res ->
            isAiBusy = false
            res.onSuccess { id ->
                if (title.isBlank()) title = id.title
                description = id.description
                promptType = id.promptType
                if (tagList.isEmpty() && id.tags.isNotBlank()) {
                    tagList = id.tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                }
                if (collectionInput.isBlank() && id.collectionName.isNotBlank()) {
                    collectionName = id.collectionName
                    collectionInput = id.collectionName
                }
                aiStatus = "Identity filled via ${id.providerUsed}"
            }.onFailure {
                aiStatus = "AI error: ${it.message}"
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(style.bgColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("prompt_editor_sheet")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // PromptVault-style Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = style.textPrimaryColor
                    )
                }
                Text(
                    text = if (initial == null) "New Prompt" else "Edit Prompt",
                    color = style.textPrimaryColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = style.titleFontFamily,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { isFavorite = !isFavorite }) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Toggle Favorite",
                        tint = if (isFavorite) Color(0xFFFF5252) else style.textMutedColor
                    )
                }
                if (initial != null && onDelete != null) {
                    IconButton(onClick = { onDelete(initial) }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Prompt",
                            tint = Color(0xFFE57373)
                        )
                    }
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
                // AI actions status banner
                Surface(
                    color = style.surfaceColor.copy(alpha = 0.85f),
                    shape = CutCornerShape(10.dp),
                    border = BorderStroke(1.dp, GunmetalGray.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = if (enableAiFeatures) style.accentColor else style.textMutedColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AI actions", color = style.textPrimaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = aiStatus ?: if (enableAiFeatures) {
                                    "Cloud AI is active. Responses are generated through your Dual-Core engine."
                                } else {
                                    "AI features are paused in Settings. Editing and GitHub backup still work."
                                },
                                color = style.textMutedColor,
                                fontSize = 10.5.sp
                            )
                        }
                    }
                }

                // IDENTITY CARD
                Surface(
                    color = style.surfaceColor,
                    shape = CutCornerShape(12.dp),
                    border = BorderStroke(1.dp, GunmetalGray.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column {
                            Text("Identity", color = style.textPrimaryColor, fontSize = 15.sp, fontWeight = FontWeight.Black)
                            Text(
                                "Make the prompt recognizable before you work on the body.",
                                color = style.textMutedColor,
                                fontSize = 11.sp
                            )
                        }

                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            singleLine = true,
                            label = { Text("Title", fontSize = 12.sp) },
                            trailingIcon = {
                                if (enableAiFeatures && onAiSuggestIdentity != null) {
                                    IconButton(onClick = { triggerIdentityAi() }, enabled = !isAiBusy) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = "AI Title", tint = style.accentColor, modifier = Modifier.size(18.dp))
                                    }
                                }
                            },
                            colors = editorFieldColors(style.accentColor, style.textPrimaryColor, style.bgColor),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("prompt_title_input")
                        )

                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            minLines = 2,
                            label = { Text("Short description", fontSize = 12.sp) },
                            trailingIcon = {
                                if (enableAiFeatures && onAiSuggestIdentity != null) {
                                    IconButton(onClick = { triggerIdentityAi() }, enabled = !isAiBusy) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = "AI Description", tint = style.accentColor, modifier = Modifier.size(18.dp))
                                    }
                                }
                            },
                            colors = editorFieldColors(style.accentColor, style.textPrimaryColor, style.bgColor),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Prompt Type
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("TEXT", "IMAGE", "CODE", "SYSTEM").forEach { t ->
                                VaultFilterChip(
                                    label = t,
                                    selected = promptType.equals(t, ignoreCase = true),
                                    accent = promptTypeColor(t),
                                    onClick = { promptType = t }
                                )
                            }
                        }

                        // Prompt Image reference picker (zero-permission Photo Picker)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Prompt image", color = style.textPrimaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "Optional: attach a visual reference or style sample.",
                                    color = style.textMutedColor,
                                    fontSize = 10.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(style.bgColor)
                                    .border(1.dp, GunmetalGray.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = if (previewBitmap != null) "Attached" else "No image",
                                    color = if (previewBitmap != null) Color(0xFF66BB6A) else style.textMutedColor,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            color = style.bgColor.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, GunmetalGray.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (previewBitmap != null) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Image(
                                        bitmap = previewBitmap,
                                        contentDescription = "Prompt Reference Preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(150.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Replace", color = style.textPrimaryColor, fontSize = 11.sp)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val old = imagePath
                                                imagePath = null
                                                if (old != null && old != initial?.imageUri) {
                                                    PromptImageStorage.deleteIfOwned(context, old)
                                                }
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Remove", color = Color(0xFFE57373), fontSize = 11.sp)
                                        }
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "Add an image when the prompt depends on a visual reference or style sample.",
                                        color = style.textMutedColor,
                                        fontSize = 11.sp
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        shape = RoundedCornerShape(18.dp),
                                        border = BorderStroke(1.dp, GunmetalGray),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("prompt_add_image_button")
                                    ) {
                                        Text("Add image", color = style.textPrimaryColor, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // BODY CARD
                Surface(
                    color = style.surfaceColor,
                    shape = CutCornerShape(12.dp),
                    border = BorderStroke(1.dp, GunmetalGray.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column {
                            Text("Body", color = style.textPrimaryColor, fontSize = 15.sp, fontWeight = FontWeight.Black)
                            Text(
                                "Write the reusable instruction first, then insert {{variables}} where input should change.",
                                color = style.textMutedColor,
                                fontSize = 11.sp
                            )
                        }

                        // Body format toggle + validity pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Body format", color = style.textPrimaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    if (isJsonMode) "Structured JSON prompt template." else "Freeform editor with inline {{variable}} tokens.",
                                    color = style.textMutedColor,
                                    fontSize = 10.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(style.bgColor)
                                    .border(
                                        1.dp,
                                        when {
                                            !isJsonMode -> GunmetalGray.copy(alpha = 0.5f)
                                            isJsonValid -> Color(0xFF66BB6A).copy(alpha = 0.7f)
                                            else -> Color(0xFFE57373).copy(alpha = 0.7f)
                                        },
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = when {
                                        !isJsonMode -> "Freeform"
                                        body.isBlank() -> "JSON"
                                        isJsonValid -> "Valid JSON"
                                        else -> "Invalid JSON"
                                    },
                                    color = when {
                                        !isJsonMode -> style.textMutedColor
                                        body.isBlank() -> style.textMutedColor
                                        isJsonValid -> Color(0xFF66BB6A)
                                        else -> Color(0xFFE57373)
                                    },
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(style.bgColor)
                                .border(1.dp, GunmetalGray.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("NORMAL" to "Normal", "JSON" to "JSON").forEach { (fmt, label) ->
                                val selected = bodyFormat.equals(fmt, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) style.accentColor.copy(alpha = 0.28f) else Color.Transparent)
                                        .border(
                                            1.dp,
                                            if (selected) style.accentColor else Color.Transparent,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { bodyFormat = fmt },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) style.textPrimaryColor else style.textMutedColor,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Black else FontWeight.Medium
                                    )
                                }
                            }
                        }

                        // Variables Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Variables", color = style.textPrimaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(style.bgColor)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text("${variables.size}", color = style.textMutedColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            TextButton(
                                onClick = { showAddVarDialog = true },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("prompt_add_var_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = style.accentColor, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Add", color = style.accentColor, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    val scanned = PromptVariableHelper.scanVariables(body)
                                    variables = (variables + scanned).distinct()
                                    Toast.makeText(
                                        context,
                                        if (scanned.isEmpty()) "No {{vars}} found in body" else "Synced ${scanned.size} variable(s)",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, GunmetalGray),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("prompt_scan_vars_button")
                            ) {
                                Text("Scan", color = style.textPrimaryColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(style.bgColor)
                                    .border(1.dp, GunmetalGray.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                    .clickable { showAddVarDialog = true }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.Add, contentDescription = "New Variable", tint = style.textPrimaryColor, modifier = Modifier.size(16.dp))
                                    Text("New", color = style.textMutedColor, fontSize = 10.sp)
                                }
                            }
                            variables.forEach { v ->
                                Row(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(style.accentColor.copy(alpha = 0.16f))
                                        .border(1.dp, style.accentColor.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                        .clickable {
                                            val suffix = if (body.isEmpty() || body.endsWith(" ") || body.endsWith("\n")) "" else " "
                                            body = "$body$suffix{{$v}}"
                                        }
                                        .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "{{$v}}",
                                        color = style.textPrimaryColor,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(
                                        onClick = { variables = variables.filterNot { it == v } }
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove $v", tint = style.textMutedColor, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            minLines = 6,
                            label = { Text("Prompt body", fontSize = 12.sp) },
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontFamily = if (isJsonMode) FontFamily.Monospace else FontFamily.Default,
                                fontSize = 13.sp,
                                color = style.textPrimaryColor
                            ),
                            colors = editorFieldColors(style.accentColor, style.textPrimaryColor, style.bgColor),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("prompt_body_input")
                        )

                        if (enableAiFeatures && onAiOptimizeBody != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                AiActionPill(
                                    label = "Optimize",
                                    busy = isAiBusy,
                                    accent = style.accentColor,
                                    onClick = {
                                        if (!isAiBusy && body.isNotBlank()) {
                                            isAiBusy = true
                                            aiStatus = "Optimizing prompt..."
                                            onAiOptimizeBody(body, bodyFormat, promptType) { res ->
                                                isAiBusy = false
                                                res.onSuccess { r ->
                                                    body = r.text
                                                    val scanned = PromptVariableHelper.scanVariables(r.text)
                                                    if (scanned.isNotEmpty()) {
                                                        variables = (variables + scanned).distinct()
                                                    }
                                                    aiStatus = "Optimized via ${r.providerUsed}"
                                                }.onFailure {
                                                    aiStatus = "AI error: ${it.message}"
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // TAGS CARD
                Surface(
                    color = style.surfaceColor,
                    shape = CutCornerShape(12.dp),
                    border = BorderStroke(1.dp, GunmetalGray.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Tags", color = style.textPrimaryColor, fontSize = 15.sp, fontWeight = FontWeight.Black)
                        Text(
                            "Use tags for faster filtering and grouping once the prompt library grows.",
                            color = style.textMutedColor,
                            fontSize = 11.sp
                        )
                        if (tagList.isEmpty()) {
                            Text("No tags selected yet.", color = style.textMutedColor.copy(alpha = 0.75f), fontSize = 11.sp)
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                tagList.forEach { t ->
                                    Row(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .heightIn(min = 36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(style.bgColor)
                                            .border(1.dp, style.accentColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                            .padding(start = 10.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("#$t", color = style.textPrimaryColor, fontSize = 11.sp)
                                        IconButton(onClick = { tagList = tagList.filterNot { it == t } }) {
                                            Icon(Icons.Default.Close, contentDescription = "Remove tag $t", tint = style.textMutedColor, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = tagInput,
                            onValueChange = { tagInput = it },
                            singleLine = true,
                            placeholder = { Text("Search or create tag", color = style.textMutedColor.copy(alpha = 0.65f), fontSize = 12.sp) },
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        val clean = tagInput.trim().removePrefix("#")
                                        if (clean.isNotEmpty() && !tagList.any { it.equals(clean, ignoreCase = true) }) {
                                            tagList = tagList + clean
                                        }
                                        tagInput = ""
                                    }
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Add Tag", tint = style.accentColor)
                                }
                            },
                            colors = editorFieldColors(style.accentColor, style.textPrimaryColor, style.bgColor),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // COLLECTION CARD
                Surface(
                    color = style.surfaceColor,
                    shape = CutCornerShape(12.dp),
                    border = BorderStroke(1.dp, GunmetalGray.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Collection", color = style.textPrimaryColor, fontSize = 15.sp, fontWeight = FontWeight.Black)
                        Text(
                            "Place the prompt inside a collection (also becomes the folder in your private GitHub repo).",
                            color = style.textMutedColor,
                            fontSize = 11.sp
                        )
                        if (collectionName.isBlank()) {
                            Text("No collection selected.", color = style.textMutedColor.copy(alpha = 0.75f), fontSize = 11.sp)
                        }
                        if (existingCollections.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                existingCollections.forEach { col ->
                                    VaultFilterChip(
                                        label = col,
                                        selected = collectionInput.equals(col, ignoreCase = true),
                                        accent = style.accentColor,
                                        onClick = {
                                            collectionName = col
                                            collectionInput = col
                                        }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = collectionInput,
                            onValueChange = { collectionInput = it },
                            singleLine = true,
                            placeholder = { Text("Search or create collection", color = style.textMutedColor.copy(alpha = 0.65f), fontSize = 12.sp) },
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        collectionName = collectionInput.trim()
                                    }
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Set Collection", tint = style.accentColor)
                                }
                            },
                            colors = editorFieldColors(style.accentColor, style.textPrimaryColor, style.bgColor),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(84.dp))
            }
        }

        // Floating Save button (PromptVault-inspired)
        FloatingActionButton(
            onClick = { triggerSave() },
            containerColor = if (canSave) style.accentColor else GunmetalGray.copy(alpha = 0.65f),
            contentColor = style.textPrimaryColor,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
                .testTag("prompt_save_fab")
        ) {
            Icon(Icons.Default.Save, contentDescription = "Save Prompt")
        }

        if (showAddVarDialog) {
            AlertDialog(
                onDismissRequest = { showAddVarDialog = false },
                containerColor = style.surfaceColor,
                title = { Text("Add Variable", color = style.textPrimaryColor, fontWeight = FontWeight.Black) },
                text = {
                    OutlinedTextField(
                        value = newVarName,
                        onValueChange = { newVarName = it },
                        singleLine = true,
                        label = { Text("Variable name (e.g. subject, tone)") },
                        colors = editorFieldColors(style.accentColor, style.textPrimaryColor, style.bgColor),
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val clean = newVarName.trim().replace(Regex("[^a-zA-Z0-9_.-]"), "_")
                            if (clean.isNotEmpty() && !variables.contains(clean)) {
                                variables = variables + clean
                            }
                            newVarName = ""
                            showAddVarDialog = false
                        }
                    ) {
                        Text("Add", color = style.accentColor, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddVarDialog = false }) {
                        Text("Cancel", color = style.textMutedColor)
                    }
                }
            )
        }
    }
}
