package com.example.feature.drawer

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.core.ai.AiCategoryProposal
import com.example.core.data.local.AppEntry
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.local.FolderEntity
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategorySuggestionDialog(
    suggestions: List<CategorySuggestionGroup>,
    existingFolders: List<FolderEntity>,
    unsortedApps: List<AppEntry> = emptyList(),
    enableAiFeatures: Boolean = true,
    onAutoCategorizeWithAi: (((Result<List<AiCategoryProposal>>) -> Unit) -> Unit)? = null,
    onApplySuggestions: (Map<String, List<String>>) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val blackoutStyle = LocalBlackoutStyle.current
    val existingNamesLower = remember(existingFolders) {
        existingFolders.map { it.name.trim().lowercase() }.toSet()
    }

    var activeSuggestions by remember(suggestions) { mutableStateOf(suggestions) }
    var isAiCategorizing by remember { mutableStateOf(false) }
    var aiCategorizeError by remember { mutableStateOf<String?>(null) }

    var selectedMap by remember(activeSuggestions) {
        mutableStateOf(
            activeSuggestions.associate { group ->
                group.categoryName to group.apps.map { it.componentKey }.toSet()
            }
        )
    }

    val totalSelected = selectedMap.values.sumOf { it.size }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable(onClick = onDismiss)
            .testTag("category_suggestion_dialog"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = blackoutStyle.surfaceColor,
            shape = CutCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, blackoutStyle.accentColor),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .navigationBarsPadding()
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = blackoutStyle.accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "REVIEWABLE FOLDER SUGGESTIONS",
                                color = blackoutStyle.textPrimaryColor,
                                fontFamily = blackoutStyle.titleFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "Nothing moves automatically — tap items to approve or skip.",
                                color = blackoutStyle.textMutedColor,
                                fontSize = 10.sp
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = blackoutStyle.textMutedColor)
                    }
                }

                if (enableAiFeatures && onAutoCategorizeWithAi != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CutCornerShape(8.dp))
                            .background(blackoutStyle.accentColor.copy(alpha = if (isAiCategorizing) 0.12f else 0.22f))
                            .border(1.dp, blackoutStyle.accentColor, CutCornerShape(8.dp))
                            .clickable(enabled = !isAiCategorizing && unsortedApps.isNotEmpty()) {
                                isAiCategorizing = true
                                aiCategorizeError = null
                                onAutoCategorizeWithAi { result ->
                                    isAiCategorizing = false
                                    result.onSuccess { proposals ->
                                        val appsByKey = unsortedApps.associateBy { it.componentKey }
                                        val newGroups = proposals.mapNotNull { prop ->
                                            val matchedApps = prop.componentKeys.mapNotNull { appsByKey[it] }
                                            if (matchedApps.isNotEmpty()) {
                                                CategorySuggestionGroup(
                                                    categoryName = prop.folderName,
                                                    apps = matchedApps
                                                )
                                            } else null
                                        }
                                        if (newGroups.isNotEmpty()) {
                                            activeSuggestions = newGroups
                                        }
                                    }.onFailure { err ->
                                        aiCategorizeError = err.localizedMessage ?: "AI auto-categorization failed"
                                    }
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("ai_auto_categorize_button"),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isAiCategorizing) {
                                CircularProgressIndicator(
                                    color = blackoutStyle.accentColor,
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "AI ORGANIZING BACKLOG...",
                                        color = blackoutStyle.accentColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = "Analyzing apps via Gemini Free & OpenRouter...",
                                        color = blackoutStyle.textMutedColor,
                                        fontSize = 9.sp
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = blackoutStyle.accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "AI SMART ORGANIZE (GEMINI + OPENROUTER)",
                                        color = blackoutStyle.textPrimaryColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = "Group ${unsortedApps.size} backlog apps into smart folders with 1 tap",
                                        color = blackoutStyle.textMutedColor,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                    }
                    if (aiCategorizeError != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = aiCategorizeError!!,
                            color = Color(0xFFD32F2F),
                            fontSize = 10.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (activeSuggestions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No obvious unsorted category matches found.",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 12.sp
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                    ) {
                        items(activeSuggestions, key = { it.categoryName }) { group ->
                            val selectedKeys = selectedMap[group.categoryName].orEmpty()
                            val allSelected = selectedKeys.size == group.apps.size
                            val matchesExisting = existingNamesLower.contains(group.categoryName.lowercase())

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CutCornerShape(10.dp))
                                    .background(blackoutStyle.bgColor)
                                    .border(
                                        1.dp,
                                        if (selectedKeys.isNotEmpty()) blackoutStyle.accentColor.copy(alpha = 0.65f) else GunmetalGray.copy(alpha = 0.45f),
                                        CutCornerShape(10.dp)
                                    )
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            val next = selectedMap.toMutableMap()
                                            next[group.categoryName] = if (allSelected) {
                                                emptySet()
                                            } else {
                                                group.apps.map { it.componentKey }.toSet()
                                            }
                                            selectedMap = next
                                        },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(
                                            imageVector = Icons.Default.Folder,
                                            contentDescription = null,
                                            tint = if (selectedKeys.isNotEmpty()) blackoutStyle.accentColor else blackoutStyle.textMutedColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "${group.categoryName} (${selectedKeys.size}/${group.apps.size})",
                                            color = blackoutStyle.textPrimaryColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(CutCornerShape(4.dp))
                                            .background(if (matchesExisting) Color(0xFF1A2A1E) else blackoutStyle.accentColor.copy(alpha = 0.2f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (matchesExisting) "EXISTING" else "NEW FOLDER",
                                            color = if (matchesExisting) Color(0xFF81C784) else blackoutStyle.accentColor,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    group.apps.forEach { app ->
                                        val isChecked = selectedKeys.contains(app.componentKey)
                                        Row(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(CutCornerShape(6.dp))
                                                .background(if (isChecked) blackoutStyle.accentColor.copy(alpha = 0.25f) else blackoutStyle.surfaceColor)
                                                .border(
                                                    1.dp,
                                                    if (isChecked) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.5f),
                                                    CutCornerShape(6.dp)
                                                )
                                                .clickable {
                                                    val next = selectedMap.toMutableMap()
                                                    val updatedSet = selectedKeys.toMutableSet()
                                                    if (isChecked) updatedSet.remove(app.componentKey)
                                                    else updatedSet.add(app.componentKey)
                                                    next[group.categoryName] = updatedSet
                                                    selectedMap = next
                                                }
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (isChecked) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = blackoutStyle.accentColor,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                            }
                                            Text(
                                                text = app.customLabel ?: app.label,
                                                color = if (isChecked) blackoutStyle.textPrimaryColor else blackoutStyle.textMutedColor,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
                    ) {
                        Text("Cancel", color = blackoutStyle.textMutedColor)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = totalSelected > 0,
                        onClick = {
                            val approved = selectedMap
                                .filterValues { it.isNotEmpty() }
                                .mapValues { it.value.toList() }
                            onApplySuggestions(approved)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                        shape = CutCornerShape(8.dp),
                        modifier = Modifier.testTag("apply_suggestions_button")
                    ) {
                        Text("APPLY SELECTED ($totalSelected)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
