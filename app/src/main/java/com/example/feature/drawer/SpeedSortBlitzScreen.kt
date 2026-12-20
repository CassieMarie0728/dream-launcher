package com.example.feature.drawer

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.core.ai.AiAppExplanation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.LauncherApp
import com.example.core.data.local.AppEntry
import com.example.core.data.local.FolderEntity
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BlitzFolderOption(
    val label: String,
    val folderId: String?, // null means create new folder with this label
    val isSmartSuggestion: Boolean = false
)

fun buildBlitzFolderSuggestions(
    app: AppEntry,
    folders: List<FolderEntity>,
    maxOptions: Int = 5
): List<BlitzFolderOption> {
    val result = mutableListOf<BlitzFolderOption>()
    val seenNames = mutableSetOf<String>()
    val suggested = CategorySuggestionHelper.suggestCategoryForApp(app)

    if (!suggested.isNullOrBlank()) {
        val matching = folders.firstOrNull { it.name.equals(suggested, ignoreCase = true) }
        result.add(
            BlitzFolderOption(
                label = matching?.name ?: suggested,
                folderId = matching?.folderId,
                isSmartSuggestion = true
            )
        )
        seenNames.add((matching?.name ?: suggested).lowercase())
    }

    val orderedFolders = folders.sortedWith(
        compareBy<FolderEntity> { if (it.parentFolderId == null) 0 else 1 }
            .thenBy { it.name.lowercase() }
    )
    for (folder in orderedFolders) {
        if (result.size >= maxOptions) break
        val lower = folder.name.lowercase()
        if (seenNames.add(lower)) {
            result.add(BlitzFolderOption(label = folder.name, folderId = folder.folderId))
        }
    }
    return result
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpeedSortBlitzScreen(
    unsortedApps: List<AppEntry>,
    folders: List<FolderEntity>,
    undoCount: Int,
    onMoveToFolder: (AppEntry, String) -> Unit,
    onCreateFolderAndMove: (AppEntry, String) -> Unit,
    onSaveNote: (AppEntry, String) -> Unit,
    onToggleFavorite: (AppEntry, Boolean) -> Unit,
    onHideToVault: (AppEntry) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onUndo: () -> Unit,
    onClose: () -> Unit,
    enableAiFeatures: Boolean = true,
    onExplainAppWithAi: ((AppEntry, (Result<AiAppExplanation>) -> Unit) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val context = LocalContext.current
    val iconCache = remember(context) {
        (context.applicationContext as? LauncherApp)?.container?.iconCache
    }
    val styleSig = iconCache?.styleSignature?.collectAsState()?.value ?: 0

    val skippedKeys = remember { mutableStateListOf<String>() }
    val initialTotal = remember { unsortedApps.size.coerceAtLeast(1) }
    var showFolderPicker by remember { mutableStateOf(false) }

    val queue = remember(unsortedApps, skippedKeys.size) {
        unsortedApps.filter { it.componentKey !in skippedKeys }
    }
    val currentApp = queue.firstOrNull()
    var noteDraft by remember(currentApp?.componentKey) {
        mutableStateOf(currentApp?.notes.orEmpty())
    }

    val sortedCount = (initialTotal - unsortedApps.size).coerceAtLeast(0)
    val progress = if (initialTotal > 0) (sortedCount.toFloat() / initialTotal.toFloat()).coerceIn(0f, 1f) else 1f

    BackHandler {
        if (showFolderPicker) showFolderPicker = false
        else onClose()
    }

    fun persistNoteIfChanged(app: AppEntry) {
        val trimmed = noteDraft.trim()
        if (trimmed != app.notes.orEmpty().trim()) {
            onSaveNote(app, trimmed)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(blackoutStyle.bgColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("speed_sort_blitz_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("blitz_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Exit Blitz Sort",
                            tint = blackoutStyle.textPrimaryColor
                        )
                    }
                    Column {
                        Text(
                            text = "SPEED-SORT BLITZ",
                            color = blackoutStyle.textPrimaryColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = blackoutStyle.titleFontFamily,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "${queue.size} left in queue • ${skippedKeys.size} skipped",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 10.sp
                        )
                    }
                }

                if (undoCount > 0) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(6.dp))
                            .background(blackoutStyle.surfaceColor)
                            .border(1.dp, blackoutStyle.accentColor.copy(alpha = 0.7f), CutCornerShape(6.dp))
                            .clickable { onUndo() }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("blitz_undo_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo last action",
                            tint = blackoutStyle.accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "UNDO",
                            color = blackoutStyle.textPrimaryColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = blackoutStyle.accentColor,
                trackColor = blackoutStyle.surfaceColor
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (currentApp == null) {
                // All caught up / skipped
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = blackoutStyle.accentColor,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (unsortedApps.isEmpty()) "INBOX OBLITERATED" else "QUEUE COMPLETE",
                        color = blackoutStyle.textPrimaryColor,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = blackoutStyle.titleFontFamily,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (unsortedApps.isEmpty()) {
                            "Every unsorted app has been sorted or tucked away. Zero chaos remaining."
                        } else {
                            "You skipped ${unsortedApps.size} app(s) for later."
                        },
                        color = blackoutStyle.textMutedColor,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    if (unsortedApps.isNotEmpty()) {
                        Button(
                            onClick = { skippedKeys.clear() },
                            colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                            shape = CutCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .testTag("blitz_review_skipped_button")
                        ) {
                            Text("REVIEW SKIPPED (${unsortedApps.size})", fontWeight = FontWeight.Black)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    OutlinedButton(
                        onClick = onClose,
                        shape = CutCornerShape(8.dp),
                        border = BorderStroke(1.dp, GunmetalGray),
                        modifier = Modifier.fillMaxWidth(0.75f)
                    ) {
                        Text("BACK TO DRAWER", color = blackoutStyle.textPrimaryColor, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                // Active mystery app card
                AnimatedContent(
                    targetState = currentApp,
                    transitionSpec = {
                        (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 3 } + fadeOut())
                    },
                    label = "blitz_app_card",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { app ->
                    var iconBitmap by remember(app.componentKey, styleSig) {
                        mutableStateOf<Bitmap?>(iconCache?.getFromMemory(app))
                    }
                    LaunchedEffect(app.componentKey, styleSig) {
                        if (iconBitmap == null && iconCache != null) {
                            iconBitmap = withContext(Dispatchers.IO) { iconCache.getOrLoadIcon(app) }
                        }
                    }

                    val installHint = remember(app.lastInstalledAt, app.webUrl, app.userSerial) {
                        when {
                            !app.webUrl.isNullOrBlank() -> "Saved Web Link"
                            app.userSerial != 0L -> "Work / Dual Profile"
                            app.lastInstalledAt > 0L -> {
                                val fmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
                                "Installed ${fmt.format(Date(app.lastInstalledAt))}"
                            }
                            else -> "Installed App"
                        }
                    }

                    val suggestions = remember(app.componentKey, folders) {
                        buildBlitzFolderSuggestions(app, folders, maxOptions = 5)
                    }

                    var isExplainingApp by remember(app.componentKey) { mutableStateOf(false) }
                    var aiExplanationResult by remember(app.componentKey) { mutableStateOf<AiAppExplanation?>(null) }
                    var aiExplanationError by remember(app.componentKey) { mutableStateOf<String?>(null) }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            color = blackoutStyle.surfaceColor,
                            shape = CutCornerShape(16.dp),
                            border = BorderStroke(1.dp, blackoutStyle.accentColor.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(blackoutStyle.bgColor)
                                        .border(1.dp, GunmetalGray.copy(alpha = 0.5f), RoundedCornerShape(18.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (iconBitmap != null) {
                                        Image(
                                            bitmap = iconBitmap!!.asImageBitmap(),
                                            contentDescription = app.customLabel ?: app.label,
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                        )
                                    } else {
                                        Text(
                                            text = (app.customLabel ?: app.label).take(1).uppercase(),
                                            color = blackoutStyle.accentColor,
                                            fontSize = 30.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = app.customLabel ?: app.label,
                                    color = blackoutStyle.textPrimaryColor,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = blackoutStyle.titleFontFamily,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = app.webUrl ?: app.packageName,
                                    color = blackoutStyle.textMutedColor,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(CutCornerShape(6.dp))
                                        .background(blackoutStyle.accentColor.copy(alpha = 0.16f))
                                        .border(1.dp, blackoutStyle.accentColor.copy(alpha = 0.4f), CutCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = installHint.uppercase(),
                                        color = blackoutStyle.accentColor,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "WHY DID I INSTALL THIS?",
                                        color = blackoutStyle.textMutedColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (enableAiFeatures && onExplainAppWithAi != null) {
                                        Row(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(CutCornerShape(6.dp))
                                                .background(blackoutStyle.accentColor.copy(alpha = if (isExplainingApp) 0.15f else 0.25f))
                                                .border(1.dp, blackoutStyle.accentColor, CutCornerShape(6.dp))
                                                .clickable(enabled = !isExplainingApp) {
                                                    isExplainingApp = true
                                                    aiExplanationError = null
                                                    onExplainAppWithAi(app) { result ->
                                                        isExplainingApp = false
                                                        result.onSuccess { expl ->
                                                            aiExplanationResult = expl
                                                            noteDraft = expl.explanation
                                                            onSaveNote(app, expl.explanation)
                                                        }.onFailure { err ->
                                                            aiExplanationError = err.localizedMessage ?: "AI explanation failed"
                                                        }
                                                    }
                                                }
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                                .testTag("blitz_ai_explain_button"),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (isExplainingApp) {
                                                CircularProgressIndicator(
                                                    color = blackoutStyle.accentColor,
                                                    modifier = Modifier.size(12.dp),
                                                    strokeWidth = 2.dp
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "EXPLAINING...",
                                                    color = blackoutStyle.accentColor,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Black
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.AutoAwesome,
                                                    contentDescription = "AI Explain",
                                                    tint = blackoutStyle.accentColor,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = if (noteDraft.isBlank()) "AI EXPLAIN" else "AI RE-EXPLAIN",
                                                    color = blackoutStyle.textPrimaryColor,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Black
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = noteDraft,
                                    onValueChange = { noteDraft = it },
                                    placeholder = { Text("Personal note or AI generated explanation...", fontSize = 11.sp) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = blackoutStyle.textPrimaryColor,
                                        unfocusedTextColor = blackoutStyle.textPrimaryColor,
                                        focusedBorderColor = blackoutStyle.accentColor,
                                        unfocusedBorderColor = GunmetalGray.copy(alpha = 0.6f),
                                        focusedContainerColor = blackoutStyle.bgColor,
                                        unfocusedContainerColor = blackoutStyle.bgColor
                                    ),
                                    shape = CutCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("blitz_note_input")
                                )

                                if (aiExplanationResult != null) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Explained ${aiExplanationResult!!.providerUsed}",
                                            color = blackoutStyle.accentColor,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (aiExplanationResult!!.suggestedTags.isNotEmpty()) {
                                            Text(
                                                text = "Tags: ${aiExplanationResult!!.suggestedTags.joinToString(", ")}",
                                                color = blackoutStyle.textMutedColor,
                                                fontSize = 9.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                if (aiExplanationError != null) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = aiExplanationError!!,
                                        color = Color(0xFFD32F2F),
                                        fontSize = 9.sp,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            persistNoteIfChanged(app)
                                            onLaunchApp(app)
                                        },
                                        shape = CutCornerShape(8.dp),
                                        border = BorderStroke(1.dp, GunmetalGray),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("blitz_launch_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = null,
                                            tint = blackoutStyle.textPrimaryColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("OPEN TO CHECK", color = blackoutStyle.textPrimaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            persistNoteIfChanged(app)
                                            onToggleFavorite(app, !app.isFavorite)
                                        },
                                        shape = CutCornerShape(8.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (app.isFavorite) Color(0xFFFFC107) else GunmetalGray
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("blitz_favorite_button")
                                    ) {
                                        Icon(
                                            imageVector = if (app.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = null,
                                            tint = if (app.isFavorite) Color(0xFFFFC107) else blackoutStyle.textPrimaryColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (app.isFavorite) "STARRED" else "FAVORITE",
                                            color = if (app.isFavorite) Color(0xFFFFC107) else blackoutStyle.textPrimaryColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Big One-Handed Folder Suggestions
                        Text(
                            text = "QUICK FILE INTO FOLDER",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            suggestions.forEach { option ->
                                Surface(
                                    color = if (option.isSmartSuggestion) {
                                        blackoutStyle.accentColor.copy(alpha = 0.22f)
                                    } else {
                                        blackoutStyle.surfaceColor
                                    },
                                    shape = CutCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (option.isSmartSuggestion) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.7f)
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            persistNoteIfChanged(app)
                                            if (option.folderId != null) {
                                                onMoveToFolder(app, option.folderId)
                                            } else {
                                                onCreateFolderAndMove(app, option.label)
                                            }
                                        }
                                        .testTag("blitz_suggest_${option.label.lowercase().replace(' ', '_')}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                option.isSmartSuggestion -> Icons.Default.AutoAwesome
                                                option.folderId == null -> Icons.Default.CreateNewFolder
                                                else -> Icons.Default.Folder
                                            },
                                            contentDescription = null,
                                            tint = if (option.isSmartSuggestion) blackoutStyle.accentColor else blackoutStyle.textPrimaryColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (option.folderId == null) "+ ${option.label}" else option.label,
                                            color = blackoutStyle.textPrimaryColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = { showFolderPicker = true },
                            colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                            shape = CutCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("blitz_all_folders_button")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("CHOOSE OR CREATE FOLDER", fontSize = 12.sp, fontWeight = FontWeight.Black)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Bottom Thumb Actions: Hide to Vault | Skip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    persistNoteIfChanged(app)
                                    onHideToVault(app)
                                },
                                shape = CutCornerShape(10.dp),
                                border = BorderStroke(1.dp, GunmetalGray),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("blitz_hide_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VisibilityOff,
                                    contentDescription = null,
                                    tint = blackoutStyle.textMutedColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("HIDE TO VAULT", color = blackoutStyle.textPrimaryColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    persistNoteIfChanged(app)
                                    skippedKeys.add(app.componentKey)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.surfaceColor),
                                border = BorderStroke(1.dp, GunmetalGray),
                                shape = CutCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("blitz_skip_button")
                            ) {
                                Text("SKIP", color = blackoutStyle.textPrimaryColor, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = null,
                                    tint = blackoutStyle.accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                    }
                }
            }
        }

        if (showFolderPicker && currentApp != null) {
            FolderPickerModal(
                folders = folders,
                targetKeys = listOf(currentApp.componentKey),
                onSelectFolder = { folderId ->
                    persistNoteIfChanged(currentApp)
                    onMoveToFolder(currentApp, folderId)
                    showFolderPicker = false
                },
                onCreateNewFolder = { folderName ->
                    persistNoteIfChanged(currentApp)
                    onCreateFolderAndMove(currentApp, folderName)
                    showFolderPicker = false
                },
                onDismiss = { showFolderPicker = false }
            )
        }
    }
}
