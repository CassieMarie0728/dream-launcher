package com.example.feature.drawer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import com.example.core.data.local.FolderEntity
import com.example.core.data.local.ShelfItemEntity
import com.example.core.rss.RssArticle
import com.example.core.search.CommandResultKind
import com.example.core.search.CommandSearchHelper
import com.example.core.search.InstantCommandResult
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle

@Composable
fun CommandHudPanel(
    searchQuery: String,
    instantResult: InstantCommandResult?,
    matchedFolders: List<FolderEntity>,
    matchedShelfItems: List<ShelfItemEntity>,
    matchedRssArticles: List<RssArticle>,
    onOpenFolder: (FolderEntity) -> Unit,
    onOpenShelf: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSaveQuickNote: ((title: String, content: String, url: String?) -> Unit)? = null,
    onRerollRandom: (() -> Unit)? = null,
    aiCommandSlot: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val blackoutStyle = LocalBlackoutStyle.current
    val trimmed = searchQuery.trim()
    if (trimmed.isEmpty()) return

    val showWebSearchRow = trimmed.length >= 2 &&
        instantResult?.kind != CommandResultKind.DIRECT_URL &&
        instantResult?.kind != CommandResultKind.QUICK_NOTE
    if (
        instantResult == null &&
        matchedFolders.isEmpty() &&
        matchedShelfItems.isEmpty() &&
        matchedRssArticles.isEmpty() &&
        aiCommandSlot == null &&
        !showWebSearchRow
    ) {
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(CutCornerShape(10.dp))
            .background(blackoutStyle.surfaceColor.copy(alpha = 0.94f))
            .border(1.dp, GunmetalGray.copy(alpha = 0.65f), CutCornerShape(10.dp))
            .padding(10.dp)
            .testTag("drawer_command_hud"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        aiCommandSlot?.invoke()
        if (instantResult != null) {
            val isDirectUrl = instantResult.kind == CommandResultKind.DIRECT_URL
            val isQuickNote = instantResult.kind == CommandResultKind.QUICK_NOTE
            val isRandom = instantResult.kind == CommandResultKind.RANDOM
            val canPinResult = !isDirectUrl && !isQuickNote && onSaveQuickNote != null
            val leadIcon = when (instantResult.kind) {
                CommandResultKind.DIRECT_URL -> Icons.Default.Language
                CommandResultKind.QUICK_NOTE -> Icons.Default.StickyNote2
                CommandResultKind.RANDOM -> Icons.Default.Casino
                else -> Icons.Default.Calculate
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CutCornerShape(8.dp))
                    .background(blackoutStyle.accentColor.copy(alpha = 0.12f))
                    .border(1.dp, blackoutStyle.accentColor, CutCornerShape(8.dp))
                    .clickable {
                        when {
                            isDirectUrl -> onOpenUrl(instantResult.copyValue)
                            isQuickNote -> onSaveQuickNote?.invoke(
                                instantResult.answerText.take(48),
                                instantResult.answerText,
                                instantResult.extractedUrl
                            )
                            else -> {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cb?.setPrimaryClip(ClipData.newPlainText("Blackout Command Result", instantResult.copyValue))
                                Toast.makeText(context, "Copied: ${instantResult.copyValue}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("command_hud_instant_result"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = leadIcon,
                            contentDescription = null,
                            tint = blackoutStyle.accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = instantResult.title,
                                color = AftermathAsh,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = instantResult.answerText,
                                color = GhostSkinWhite,
                                fontSize = if (isDirectUrl || isQuickNote) 12.sp else 15.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = if (isQuickNote) FontFamily.Default else FontFamily.Monospace,
                                maxLines = if (isQuickNote) 2 else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isQuickNote && !instantResult.extractedUrl.isNullOrBlank()) {
                                Text(
                                    text = instantResult.extractedUrl,
                                    color = blackoutStyle.accentColor,
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CutCornerShape(4.dp))
                            .background(blackoutStyle.accentColor)
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                isDirectUrl -> Icons.AutoMirrored.Filled.OpenInNew
                                isQuickNote -> Icons.Default.StickyNote2
                                else -> Icons.Default.ContentCopy
                            },
                            contentDescription = null,
                            tint = GhostSkinWhite,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when {
                                isDirectUrl -> "OPEN"
                                isQuickNote -> "SAVE"
                                else -> "COPY"
                            },
                            color = GhostSkinWhite,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                if (canPinResult || (isRandom && onRerollRandom != null)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isRandom && onRerollRandom != null) {
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CutCornerShape(4.dp))
                                    .background(blackoutStyle.bgColor.copy(alpha = 0.85f))
                                    .border(0.75.dp, GunmetalGray.copy(alpha = 0.65f), CutCornerShape(4.dp))
                                    .clickable { onRerollRandom() }
                                    .testTag("command_hud_reroll_button")
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Reroll",
                                    tint = blackoutStyle.accentColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("REROLL", color = GhostSkinWhite, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (canPinResult) {
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CutCornerShape(4.dp))
                                    .background(blackoutStyle.bgColor.copy(alpha = 0.85f))
                                    .border(0.75.dp, GunmetalGray.copy(alpha = 0.65f), CutCornerShape(4.dp))
                                    .clickable {
                                        onSaveQuickNote?.invoke(
                                            "${searchQuery.trim().take(36)} = ${instantResult.answerText.take(28)}",
                                            "${searchQuery.trim()} → ${instantResult.answerText}",
                                            null
                                        )
                                    }
                                    .testTag("command_hud_pin_button")
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PushPin,
                                    contentDescription = "Pin result to Shelf",
                                    tint = blackoutStyle.accentColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("PIN TO SHELF", color = GhostSkinWhite, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (matchedFolders.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                matchedFolders.take(4).forEach { folder ->
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(6.dp))
                            .background(Color(0xFF101316))
                            .border(1.dp, GunmetalGray.copy(alpha = 0.7f), CutCornerShape(6.dp))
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
                        Text(
                            text = folder.name,
                            color = GhostSkinWhite,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (matchedShelfItems.isNotEmpty() || matchedRssArticles.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                matchedShelfItems.take(2).forEach { note ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(6.dp))
                            .background(Color(0xFF0E1012))
                            .border(0.75.dp, GunmetalGray.copy(alpha = 0.45f), CutCornerShape(6.dp))
                            .clickable {
                                if (!note.url.isNullOrBlank()) {
                                    onOpenUrl(note.url)
                                } else {
                                    onOpenShelf()
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.StickyNote2,
                            contentDescription = null,
                            tint = blackoutStyle.accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = note.title.ifBlank { note.content },
                            color = GhostSkinWhite,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (!note.url.isNullOrBlank()) "URL" else "SHELF",
                            color = AftermathAsh,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                matchedRssArticles.take(2).forEach { article ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(6.dp))
                            .background(Color(0xFF0E1012))
                            .border(0.75.dp, GunmetalGray.copy(alpha = 0.45f), CutCornerShape(6.dp))
                            .clickable { onOpenUrl(article.link) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.RssFeed,
                            contentDescription = null,
                            tint = blackoutStyle.accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = article.title,
                                color = GhostSkinWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = article.source,
                                color = AftermathAsh,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (showWebSearchRow) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    "GOOGLE" to "Google",
                    "DUCKDUCKGO" to "DuckDuckGo",
                    "GITHUB" to "GitHub"
                ).forEach { (engineId, label) ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(6.dp))
                            .background(Color(0xFF101215))
                            .border(0.75.dp, GunmetalGray.copy(alpha = 0.65f), CutCornerShape(6.dp))
                            .clickable {
                                onOpenUrl(CommandSearchHelper.buildSearchUrl(engineId, trimmed))
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = blackoutStyle.accentColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$label: \"$trimmed\"",
                                color = AftermathAsh,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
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
