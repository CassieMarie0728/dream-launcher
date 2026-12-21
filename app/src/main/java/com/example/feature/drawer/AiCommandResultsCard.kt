package com.example.feature.drawer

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ai.AiCommandResult
import com.example.core.ai.AiLauncherAction
import com.example.core.data.local.AppEntry
import com.example.core.data.local.FolderEntity
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle

@Composable
fun AiCommandResultsCard(
    query: String,
    isLoading: Boolean,
    result: AiCommandResult?,
    errorMessage: String?,
    allAppsByKey: Map<String, AppEntry>,
    foldersById: Map<String, FolderEntity>,
    onTriggerSearch: () -> Unit,
    onDismiss: () -> Unit,
    onOpenApp: (AppEntry, preferFreeform: Boolean) -> Unit,
    onOpenFolder: (FolderEntity) -> Unit,
    onRunAction: (AiLauncherAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current

    Surface(
        color = blackoutStyle.bgColor.copy(alpha = 0.92f),
        shape = CutCornerShape(8.dp),
        border = BorderStroke(1.dp, blackoutStyle.accentColor.copy(alpha = if (result != null || isLoading) 0.9f else 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ai_command_results_card")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            if (result == null && !isLoading && errorMessage == null) {
                // Compact trigger bar (zero quota burned until tapped)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onTriggerSearch)
                        .testTag("ai_command_trigger_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = blackoutStyle.accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "ASK AI COMMAND BAR",
                                color = blackoutStyle.textPrimaryColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                text = "Search notes, tags, aliases & actions for \"$query\"",
                                color = blackoutStyle.textMutedColor,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(CutCornerShape(4.dp))
                            .background(blackoutStyle.accentColor)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "ASK",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                return@Column
            }

            if (isLoading) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        color = blackoutStyle.accentColor,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "PARSING CHAOS QUERY...",
                            color = blackoutStyle.accentColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Checking notes, aliases, tags & launcher actions",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 9.sp
                        )
                    }
                }
                return@Column
            }

            if (errorMessage != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI COMMAND FAILED",
                            color = Color(0xFFEF5350),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = errorMessage,
                            color = blackoutStyle.textMutedColor,
                            fontSize = 9.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onTriggerSearch) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Retry AI Search",
                            tint = blackoutStyle.accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                return@Column
            }

            if (result != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = blackoutStyle.accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = result.summary,
                                color = blackoutStyle.textPrimaryColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "via ${result.providerUsed}",
                                color = blackoutStyle.accentColor,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("ai_command_dismiss_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss AI Result",
                            tint = blackoutStyle.textMutedColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Matched Apps
                val resolvedApps = result.matchedApps.mapNotNull { m ->
                    allAppsByKey[m.componentKey]?.let { app -> app to m }
                }
                if (resolvedApps.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        resolvedApps.forEach { (app, match) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(CutCornerShape(6.dp))
                                    .background(blackoutStyle.surfaceColor)
                                    .border(
                                        1.dp,
                                        if (match.preferFreeform) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.55f),
                                        CutCornerShape(6.dp)
                                    )
                                    .clickable { onOpenApp(app, match.preferFreeform) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("ai_command_app_${app.packageName}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.customLabel ?: app.label,
                                        color = blackoutStyle.textPrimaryColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = match.reason,
                                        color = blackoutStyle.textMutedColor,
                                        fontSize = 9.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(CutCornerShape(4.dp))
                                        .background(blackoutStyle.accentColor.copy(alpha = if (match.preferFreeform) 0.9f else 0.2f))
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = if (match.preferFreeform) Icons.Default.OpenInFull else Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = null,
                                        tint = if (match.preferFreeform) Color.White else blackoutStyle.accentColor,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = if (match.preferFreeform) "SPLIT / FLOAT" else "OPEN",
                                        color = if (match.preferFreeform) Color.White else blackoutStyle.textPrimaryColor,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }
                    }
                }

                // Matched Folders
                val resolvedFolders = result.matchedFolders.mapNotNull { m ->
                    foldersById[m.folderId]?.let { folder -> folder to m }
                }
                if (resolvedFolders.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        resolvedFolders.forEach { (folder, match) ->
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CutCornerShape(6.dp))
                                    .background(blackoutStyle.surfaceColor)
                                    .border(1.dp, GunmetalGray.copy(alpha = 0.65f), CutCornerShape(6.dp))
                                    .clickable { onOpenFolder(folder) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = blackoutStyle.accentColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Column {
                                    Text(
                                        text = folder.name,
                                        color = blackoutStyle.textPrimaryColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (match.reason.isNotBlank()) {
                                        Text(
                                            text = match.reason,
                                            color = blackoutStyle.textMutedColor,
                                            fontSize = 8.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Suggested Executable Launcher Actions
                if (result.suggestedActions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        result.suggestedActions.forEach { action ->
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CutCornerShape(6.dp))
                                    .background(blackoutStyle.accentColor.copy(alpha = 0.22f))
                                    .border(1.dp, blackoutStyle.accentColor, CutCornerShape(6.dp))
                                    .clickable { onRunAction(action) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("ai_command_action_${action.actionId.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = blackoutStyle.accentColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = action.label,
                                    color = blackoutStyle.textPrimaryColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }

                if (resolvedApps.isEmpty() && resolvedFolders.isEmpty() && result.suggestedActions.isEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "No matching apps, folders, or actions found — try rephrasing or checking your web search links below.",
                        color = blackoutStyle.textMutedColor,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}
