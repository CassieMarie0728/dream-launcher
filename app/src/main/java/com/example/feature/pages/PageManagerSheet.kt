package com.example.feature.pages

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.core.ai.AiPageMoodPlan
import com.example.core.data.local.AppEntry
import com.example.core.data.local.CODE_VAULT_PAGE_ID
import com.example.core.data.local.HomeItemEntity
import com.example.core.data.local.HomePageEntity
import com.example.core.data.local.PROMPT_VAULT_PAGE_ID
import com.example.core.data.local.isSpecialVaultPage
import com.example.core.theme.PageIndicatorStyle
import com.example.core.theme.PageMood
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import com.example.ui.theme.parseHexColor

@Composable
fun PageManagerSheet(
    pages: List<HomePageEntity>,
    items: List<HomeItemEntity>,
    appsMap: Map<String, AppEntry> = emptyMap(),
    currentPageIndex: Int,
    pageMoods: Map<String, PageMood> = emptyMap(),
    enableAiFeatures: Boolean = true,
    onDreamPageMood: ((pageLabel: String, placedAppLabels: List<String>, prompt: String, onResult: (Result<AiPageMoodPlan>) -> Unit) -> Unit)? = null,
    onUpdatePageMood: (pageId: String, mood: PageMood?) -> Unit = { _, _ -> },
    onSelectPage: (Int) -> Unit,
    onAddPage: () -> Unit,
    onRenamePage: (pageId: String, newLabel: String) -> Unit = { _, _ -> },
    onMovePage: (pageId: String, delta: Int) -> Unit,
    onSetDefaultLanding: (pageId: String) -> Unit,
    onDeletePage: (pageId: String, migrateItemsToPage0: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    var pendingDeletePage by remember { mutableStateOf<HomePageEntity?>(null) }
    var editingLabelPage by remember { mutableStateOf<HomePageEntity?>(null) }
    var editingMoodPage by remember { mutableStateOf<HomePageEntity?>(null) }
    var draftLabel by remember { mutableStateOf("") }

    BackHandler {
        when {
            editingMoodPage != null -> editingMoodPage = null
            editingLabelPage != null -> editingLabelPage = null
            pendingDeletePage != null -> pendingDeletePage = null
            else -> onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable(onClick = onDismiss)
            .testTag("page_manager_sheet"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = blackoutStyle.surfaceColor,
            shape = CutCornerShape(topStart = 20.dp, topEnd = 20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, blackoutStyle.accentColor),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "HOME PAGE MANAGER",
                            color = blackoutStyle.textPrimaryColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = blackoutStyle.titleFontFamily
                        )
                        Text(
                            text = "${pages.size} pages • Rename, reorder, set landing, or delete",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = blackoutStyle.textMutedColor)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(pages, key = { _, p -> p.pageId }) { index, page ->
                        val pageItems = items.filter { it.pageId == page.pageId }
                        val isCurrent = index == currentPageIndex
                        val displayTitle = page.label?.takeIf { it.isNotBlank() } ?: "PAGE ${index + 1}"

                        Box(
                            modifier = Modifier
                                .width(172.dp)
                                .height(228.dp)
                                .clip(CutCornerShape(12.dp))
                                .background(blackoutStyle.bgColor)
                                .border(
                                    width = if (isCurrent) 2.dp else 1.dp,
                                    color = if (isCurrent) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.6f),
                                    shape = CutCornerShape(12.dp)
                                )
                                .clickable {
                                    onSelectPage(index)
                                    onDismiss()
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("page_card_${page.pageId}")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = displayTitle.uppercase(),
                                        color = if (isCurrent) blackoutStyle.accentColor else blackoutStyle.textPrimaryColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(start = 4.dp)
                                    )

                                    IconButton(
                                        onClick = { onSetDefaultLanding(page.pageId) },
                                        modifier = Modifier.testTag("page_default_button_${page.pageId}")
                                    ) {
                                        Icon(
                                            imageVector = if (page.isDefaultLanding) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = "Set Default Landing",
                                            tint = if (page.isDefaultLanding) blackoutStyle.accentColor else blackoutStyle.textMutedColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(92.dp)
                                        .clip(CutCornerShape(6.dp))
                                        .background(blackoutStyle.surfaceColor.copy(alpha = 0.8f))
                                        .border(1.dp, GunmetalGray.copy(alpha = 0.35f), CutCornerShape(6.dp))
                                        .padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        if (page.isDefaultLanding) {
                                            Icon(
                                                imageVector = Icons.Default.Home,
                                                contentDescription = null,
                                                tint = blackoutStyle.accentColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                        }
                                        val subtitle = when (page.pageId) {
                                            CODE_VAULT_PAGE_ID -> "Slot ${index + 1} • Code Vault"
                                            PROMPT_VAULT_PAGE_ID -> "Slot ${index + 1} • Prompt Vault"
                                            else -> "Slot ${index + 1} • ${pageItems.size} placed"
                                        }
                                        Text(
                                            text = subtitle,
                                            color = blackoutStyle.textMutedColor,
                                            fontSize = 10.sp
                                        )
                                        if (page.isSpecialVaultPage()) {
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = "PERMANENT",
                                                color = blackoutStyle.accentColor,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Black,
                                                modifier = Modifier
                                                    .clip(CutCornerShape(3.dp))
                                                    .background(blackoutStyle.accentColor.copy(alpha = 0.16f))
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                        val cardMood = pageMoods[page.pageId]
                                        if (!cardMood?.moodTitle.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            val pillColor = cardMood?.accentHex?.let { parseHexColor(it, blackoutStyle.accentColor) }
                                                ?: blackoutStyle.accentColor
                                            Text(
                                                text = cardMood!!.moodTitle!!.uppercase(),
                                                color = pillColor,
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Black,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        val indicatorStyle = PageIndicatorStyle.fromId(cardMood?.pageIndicatorStyle)
                                        val showBadges = cardMood?.enableWidgetStacks == true || indicatorStyle != PageIndicatorStyle.DOTS
                                        if (showBadges) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            val badgeAccent = cardMood?.accentHex?.let { parseHexColor(it, blackoutStyle.accentColor) }
                                                ?: blackoutStyle.accentColor
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (cardMood?.enableWidgetStacks == true) {
                                                    Text(
                                                        text = "STACKS",
                                                        color = badgeAccent,
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.Black,
                                                        modifier = Modifier
                                                            .clip(CutCornerShape(3.dp))
                                                            .background(badgeAccent.copy(alpha = 0.16f))
                                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                                if (indicatorStyle != PageIndicatorStyle.DOTS) {
                                                    Text(
                                                        text = if (indicatorStyle == PageIndicatorStyle.SCRUB_BAR) "SCRUB" else "PILL",
                                                        color = blackoutStyle.textPrimaryColor.copy(alpha = 0.85f),
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier
                                                            .clip(CutCornerShape(3.dp))
                                                            .background(GunmetalGray.copy(alpha = 0.4f))
                                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Reorder, Rename & Delete controls with full 48.dp touch targets
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                draftLabel = page.label?.takeIf { it.isNotBlank() } ?: "Page ${index + 1}"
                                                editingLabelPage = page
                                            },
                                            modifier = Modifier.testTag("page_rename_button_${page.pageId}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Rename Page",
                                                tint = blackoutStyle.textMutedColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        val pageMood = pageMoods[page.pageId]
                                        IconButton(
                                            onClick = { editingMoodPage = page },
                                            modifier = Modifier.testTag("page_mood_button_${page.pageId}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Palette,
                                                contentDescription = "Page Mood & Dimming",
                                                tint = pageMood?.accentHex?.let { parseHexColor(it, blackoutStyle.accentColor) }
                                                    ?: blackoutStyle.textMutedColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        if (index > 0) {
                                            IconButton(onClick = { onMovePage(page.pageId, -1) }) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                    contentDescription = "Move Left",
                                                    tint = blackoutStyle.textPrimaryColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        if (index < pages.size - 1) {
                                            IconButton(onClick = { onMovePage(page.pageId, 1) }) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                    contentDescription = "Move Right",
                                                    tint = blackoutStyle.textPrimaryColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (pages.size > 1 && !page.isSpecialVaultPage()) {
                                        IconButton(onClick = { pendingDeletePage = page }) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete Page",
                                                tint = blackoutStyle.accentColor.copy(alpha = 0.85f),
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Box(
                            modifier = Modifier
                                .width(114.dp)
                                .height(228.dp)
                                .clip(CutCornerShape(12.dp))
                                .background(blackoutStyle.surfaceColor.copy(alpha = 0.6f))
                                .border(1.dp, blackoutStyle.accentColor.copy(alpha = 0.5f), CutCornerShape(12.dp))
                                .clickable(onClick = onAddPage)
                                .testTag("add_home_page_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add Page",
                                    tint = blackoutStyle.accentColor,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "+ ADD PAGE",
                                    color = blackoutStyle.textPrimaryColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // Rename Page dialog
        if (editingLabelPage != null) {
            val target = editingLabelPage!!
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable { editingLabelPage = null },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = blackoutStyle.surfaceColor,
                    shape = CutCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, blackoutStyle.accentColor),
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .clickable(enabled = false) {}
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "RENAME HOME PAGE",
                            color = blackoutStyle.textPrimaryColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = blackoutStyle.titleFontFamily
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = draftLabel,
                            onValueChange = { if (it.length <= 24) draftLabel = it },
                            placeholder = { Text("e.g., HUD, Work, Media...", color = blackoutStyle.textMutedColor) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = blackoutStyle.textPrimaryColor,
                                unfocusedTextColor = blackoutStyle.textPrimaryColor,
                                focusedBorderColor = blackoutStyle.accentColor,
                                unfocusedBorderColor = GunmetalGray
                            ),
                            shape = CutCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("page_rename_input")
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                        ) {
                            Button(
                                onClick = { editingLabelPage = null },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
                            ) {
                                Text("Cancel", color = blackoutStyle.textMutedColor)
                            }
                            Button(
                                onClick = {
                                    onRenamePage(target.pageId, draftLabel)
                                    editingLabelPage = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                                shape = CutCornerShape(8.dp),
                                modifier = Modifier.testTag("page_rename_save_button")
                            ) {
                                Text("SAVE NAME", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Delete explanation & content handling dialog
        if (pendingDeletePage != null) {
            val target = pendingDeletePage!!
            val count = items.count { it.pageId == target.pageId }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.7f))
                    .clickable { pendingDeletePage = null },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = blackoutStyle.surfaceColor,
                    shape = CutCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, blackoutStyle.accentColor),
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .clickable(enabled = false) {}
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "DELETE PAGE?",
                            color = blackoutStyle.textPrimaryColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = blackoutStyle.titleFontFamily
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "This page has $count placed item(s). Apps and folders are never uninstalled or deleted from your library when removing a page.",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        if (count > 0) {
                            Button(
                                onClick = {
                                    onDeletePage(target.pageId, true)
                                    pendingDeletePage = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                                shape = CutCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("MOVE ITEMS TO PAGE 1 & DELETE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Button(
                            onClick = {
                                onDeletePage(target.pageId, false)
                                pendingDeletePage = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                            shape = CutCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("CLEAR PLACEMENTS & DELETE PAGE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = { pendingDeletePage = null },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Cancel", color = blackoutStyle.textMutedColor)
                        }
                    }
                }
            }
        }

        // Per-Page Mood Editor dialog with AI Mood-to-Page Setup
        if (editingMoodPage != null) {
            val target = editingMoodPage!!
            val pageLabel = target.label?.takeIf { it.isNotBlank() } ?: "Page ${pages.indexOf(target) + 1}"
            val placedLabels = remember(target.pageId, items, appsMap) {
                items.filter { it.pageId == target.pageId }
                    .mapNotNull { appsMap[it.refId]?.let { app -> app.customLabel ?: app.label } }
                    .distinct()
            }
            PageMoodEditorDialog(
                targetPage = target,
                existingMood = pageMoods[target.pageId],
                enableAiFeatures = enableAiFeatures,
                onDreamPageMood = onDreamPageMood?.let { cb ->
                    { prompt, onResult -> cb(pageLabel, placedLabels, prompt, onResult) }
                },
                onSaveMood = { newMood ->
                    onUpdatePageMood(target.pageId, newMood)
                    editingMoodPage = null
                },
                onDismiss = { editingMoodPage = null }
            )
        }
    }
}
