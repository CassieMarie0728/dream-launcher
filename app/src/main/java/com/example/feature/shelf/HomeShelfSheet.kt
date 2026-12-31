package com.example.feature.shelf

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Unarchive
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ai.AiShelfDigest
import com.example.core.data.local.ShelfItemEntity
import com.example.core.rss.RssArticle
import com.example.core.vault.VaultRepoConfig
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeShelfScreen(
    items: List<ShelfItemEntity>,
    archivedItems: List<ShelfItemEntity> = emptyList(),
    rssFeedsRaw: String = "",
    rssArticles: List<RssArticle> = emptyList(),
    isRefreshingRss: Boolean = false,
    rssErrorMessage: String? = null,
    initialTab: String = "NOTES",
    onAddShelfItem: (title: String, content: String, url: String?) -> Unit,
    onUpdateShelfItem: (item: ShelfItemEntity, title: String, content: String, url: String?) -> Unit = { _, _, _, _ -> },
    onTogglePin: (ShelfItemEntity) -> Unit,
    onArchive: (String) -> Unit,
    onUnarchive: (String) -> Unit = {},
    onDelete: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onPromoteUrlToLink: (title: String, url: String) -> Unit,
    onUpdateRssFeedsRaw: (String) -> Unit = {},
    onRefreshRssFeeds: () -> Unit = {},
    enableAiFeatures: Boolean = true,
    onExplainShelfWithAi: ((List<ShelfItemEntity>, (Result<AiShelfDigest>) -> Unit) -> Unit)? = null,
    repoConfig: VaultRepoConfig = VaultRepoConfig(),
    isSyncing: Boolean = false,
    syncMessage: String? = null,
    onOpenRepoConfig: (() -> Unit)? = null,
    onSyncNow: (() -> Unit)? = null,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val blackoutStyle = LocalBlackoutStyle.current

    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddComposer by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ShelfItemEntity?>(null) }

    var newTitle by remember { mutableStateOf("") }
    var newContent by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }
    var isExplainingShelf by remember { mutableStateOf(false) }
    var shelfDigest by remember { mutableStateOf<AiShelfDigest?>(null) }
    var shelfDigestError by remember { mutableStateOf<String?>(null) }

    BackHandler {
        when {
            editingItem != null || showAddComposer -> {
                editingItem = null
                showAddComposer = false
                newTitle = ""
                newContent = ""
                newUrl = ""
            }
            searchQuery.isNotEmpty() -> searchQuery = ""
            else -> onClose()
        }
    }

    val activeList = if (activeTab == "ARCHIVE") archivedItems else items
    val filtered = remember(activeList, searchQuery) {
        if (searchQuery.isBlank()) activeList
        else {
            val q = searchQuery.trim().lowercase()
            activeList.filter {
                it.title.lowercase().contains(q) ||
                    it.content.lowercase().contains(q) ||
                    (it.url?.lowercase()?.contains(q) == true)
            }
        }
    }

    val dateFormatter = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(blackoutStyle.bgColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("home_shelf_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = blackoutStyle.textPrimaryColor
                        )
                    }
                    Column {
                        Text(
                            text = "CHAOS HOME SHELF",
                            color = blackoutStyle.textPrimaryColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = blackoutStyle.titleFontFamily,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "${items.size} active • ${archivedItems.size} archived",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 10.sp,
                            fontFamily = blackoutStyle.labelFontFamily
                        )
                    }
                }

                if (activeTab == "NOTES") {
                    Button(
                        onClick = {
                            if (showAddComposer) {
                                showAddComposer = false
                                editingItem = null
                                newTitle = ""
                                newContent = ""
                                newUrl = ""
                            } else {
                                editingItem = null
                                newTitle = ""
                                newContent = ""
                                newUrl = ""
                                showAddComposer = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                        shape = CutCornerShape(6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("shelf_capture_toggle_button")
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (showAddComposer) "HIDE" else "CAPTURE", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (onOpenRepoConfig != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                ) {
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
                                .background(blackoutStyle.surfaceColor.copy(alpha = 0.85f))
                                .border(
                                    1.dp,
                                    if (repoConfig.isConnected) Color(0xFF4CAF50).copy(alpha = 0.5f) else GunmetalGray.copy(alpha = 0.5f),
                                    CutCornerShape(6.dp)
                                )
                                .clickable(onClick = onOpenRepoConfig)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("shelf_repo_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (repoConfig.isConnected) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                contentDescription = "Shelf GitHub Repo Config",
                                tint = if (repoConfig.isConnected) Color(0xFF66BB6A) else blackoutStyle.textMutedColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (repoConfig.isConnected) repoConfig.slug else "Connect private GitHub repo",
                                color = blackoutStyle.textPrimaryColor.copy(alpha = 0.9f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (repoConfig.isConnected && onSyncNow != null) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 40.dp)
                                    .clip(CutCornerShape(6.dp))
                                    .background(blackoutStyle.surfaceColor)
                                    .border(1.dp, blackoutStyle.accentColor.copy(alpha = 0.5f), CutCornerShape(6.dp))
                                    .clickable(enabled = !isSyncing, onClick = onSyncNow)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("shelf_sync_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        color = blackoutStyle.accentColor,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(14.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Sync,
                                        contentDescription = "Sync Shelf Now",
                                        tint = blackoutStyle.accentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (!syncMessage.isNullOrBlank()) {
                        Text(
                            text = syncMessage,
                            color = blackoutStyle.textMutedColor,
                            fontSize = 9.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 3.dp, start = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            // Tab Switcher: Notes & Links, RSS Feeds, Archive
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "NOTES" to "NOTES (${items.size})",
                    "RSS" to "RSS (${rssArticles.size})",
                    "ARCHIVE" to "ARCHIVE (${archivedItems.size})"
                ).forEach { (tabId, tabLabel) ->
                    val selected = activeTab == tabId
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(6.dp))
                            .background(if (selected) blackoutStyle.accentColor.copy(alpha = 0.28f) else blackoutStyle.surfaceColor)
                            .border(
                                1.dp,
                                if (selected) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.7f),
                                CutCornerShape(6.dp)
                            )
                            .clickable {
                                activeTab = tabId
                                if (tabId != "NOTES") {
                                    showAddComposer = false
                                    editingItem = null
                                }
                            }
                            .padding(vertical = 10.dp, horizontal = 4.dp)
                            .testTag("shelf_tab_${tabId.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tabLabel,
                            color = if (selected) blackoutStyle.textPrimaryColor else blackoutStyle.textMutedColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (activeTab == "RSS") {
                RssReaderPanel(
                    rssFeedsRaw = rssFeedsRaw,
                    articles = rssArticles,
                    isRefreshing = isRefreshingRss,
                    errorMessage = rssErrorMessage,
                    onUpdateFeedsRaw = onUpdateRssFeedsRaw,
                    onRefreshFeeds = onRefreshRssFeeds,
                    onOpenUrl = onOpenUrl,
                    onSaveArticleToShelf = { title, source, url ->
                        onAddShelfItem(title, "Saved from $source", url)
                        activeTab = "NOTES"
                    },
                    modifier = Modifier.weight(1f)
                )
            } else {
                // Quick Capture / Inline Edit Box (active tab only)
                if (activeTab == "NOTES" && showAddComposer) {
                    val isEditing = editingItem != null
                    Surface(
                        color = blackoutStyle.surfaceColor,
                        shape = CutCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, blackoutStyle.accentColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("shelf_composer_card")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = if (isEditing) "EDIT SHELF ENTRY" else "NEW SHELF CAPTURE",
                                color = blackoutStyle.accentColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            OutlinedTextField(
                                value = newTitle,
                                onValueChange = { newTitle = it },
                                placeholder = { Text("Title / Rabbit Hole...", color = blackoutStyle.textMutedColor, fontSize = 12.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = blackoutStyle.textPrimaryColor,
                                    unfocusedTextColor = blackoutStyle.textPrimaryColor,
                                    focusedBorderColor = blackoutStyle.accentColor,
                                    unfocusedBorderColor = GunmetalGray
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("shelf_title_input")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = newContent,
                                onValueChange = { newContent = it },
                                placeholder = { Text("Note details...", color = blackoutStyle.textMutedColor, fontSize = 12.sp) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = blackoutStyle.textPrimaryColor,
                                    unfocusedTextColor = blackoutStyle.textPrimaryColor,
                                    focusedBorderColor = blackoutStyle.accentColor,
                                    unfocusedBorderColor = GunmetalGray
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("shelf_content_input")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = newUrl,
                                onValueChange = { newUrl = it },
                                placeholder = { Text("Optional URL (https://...)", color = blackoutStyle.textMutedColor, fontSize = 12.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = blackoutStyle.textPrimaryColor,
                                    unfocusedTextColor = blackoutStyle.textPrimaryColor,
                                    focusedBorderColor = blackoutStyle.accentColor,
                                    unfocusedBorderColor = GunmetalGray
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("shelf_url_input")
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                            ) {
                                if (isEditing) {
                                    Button(
                                        onClick = {
                                            editingItem = null
                                            showAddComposer = false
                                            newTitle = ""
                                            newContent = ""
                                            newUrl = ""
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                                        shape = CutCornerShape(6.dp)
                                    ) {
                                        Text("CANCEL", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Button(
                                    onClick = {
                                        if (newTitle.isNotBlank() || newContent.isNotBlank() || newUrl.isNotBlank()) {
                                            val target = editingItem
                                            if (target != null) {
                                                onUpdateShelfItem(target, newTitle, newContent, newUrl.takeIf { it.isNotBlank() })
                                                Toast.makeText(context, "Updated shelf note", Toast.LENGTH_SHORT).show()
                                            } else {
                                                onAddShelfItem(newTitle, newContent, newUrl.takeIf { it.isNotBlank() })
                                            }
                                            editingItem = null
                                            newTitle = ""
                                            newContent = ""
                                            newUrl = ""
                                            showAddComposer = false
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                                    shape = CutCornerShape(6.dp),
                                    modifier = Modifier.testTag("shelf_save_button")
                                ) {
                                    Text(if (isEditing) "UPDATE NOTE" else "SAVE TO SHELF", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Search bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = if (activeTab == "ARCHIVE") "Search archived notes..." else "Search shelf notes & URLs...",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 12.sp
                        )
                    },
                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = blackoutStyle.accentColor) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = blackoutStyle.textPrimaryColor,
                        unfocusedTextColor = blackoutStyle.textPrimaryColor,
                        focusedBorderColor = blackoutStyle.accentColor,
                        unfocusedBorderColor = GunmetalGray,
                        focusedContainerColor = blackoutStyle.surfaceColor,
                        unfocusedContainerColor = blackoutStyle.surfaceColor.copy(alpha = 0.72f)
                    ),
                    shape = CutCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .height(50.dp)
                        .testTag("shelf_search_input")
                )

                if (activeTab == "NOTES" && enableAiFeatures && onExplainShelfWithAi != null && items.isNotEmpty()) {
                    AiShelfDigestCard(
                        itemCount = items.size,
                        isLoading = isExplainingShelf,
                        digest = shelfDigest,
                        errorMessage = shelfDigestError,
                        onGenerateDigest = {
                            if (!isExplainingShelf) {
                                isExplainingShelf = true
                                shelfDigestError = null
                                onExplainShelfWithAi(items) { res ->
                                    isExplainingShelf = false
                                    res.onSuccess { d ->
                                        shelfDigest = d
                                    }.onFailure { err ->
                                        shelfDigestError = err.localizedMessage ?: "Unable to summarize shelf"
                                    }
                                }
                            }
                        },
                        onDismissDigest = {
                            shelfDigest = null
                            shelfDigestError = null
                        },
                        onPromoteUrlToLink = onPromoteUrlToLink,
                        onSaveDigestAsNote = { title, content ->
                            onAddShelfItem(title, content, null)
                        }
                    )
                }

                // List
                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (activeTab == "ARCHIVE") {
                                "Archive is empty. Archived notes appear here so you can restore or delete them anytime."
                            } else {
                                "Nothing on the shelf yet. Tap CAPTURE or share any link from Chrome."
                            },
                            color = blackoutStyle.textMutedColor,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f)
                    ) {
                        items(filtered, key = { it.shelfId }) { item ->
                            val isArchivedView = activeTab == "ARCHIVE"
                            Surface(
                                color = blackoutStyle.surfaceColor,
                                shape = CutCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    width = 1.dp,
                                    color = if (!isArchivedView && item.isPinned) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.testTag("shelf_item_card_${item.shelfId}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = item.title,
                                            color = blackoutStyle.textPrimaryColor,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = blackoutStyle.titleFontFamily,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (!isArchivedView) {
                                                IconButton(
                                                    onClick = {
                                                        editingItem = item
                                                        newTitle = item.title
                                                        newContent = item.content
                                                        newUrl = item.url.orEmpty()
                                                        showAddComposer = true
                                                    },
                                                    modifier = Modifier.testTag("shelf_edit_button_${item.shelfId}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Edit,
                                                        contentDescription = "Edit ${item.title}",
                                                        tint = blackoutStyle.textMutedColor,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(onClick = { onTogglePin(item) }) {
                                                    Icon(
                                                        imageVector = if (item.isPinned) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                                        contentDescription = if (item.isPinned) "Unpin" else "Pin",
                                                        tint = if (item.isPinned) blackoutStyle.accentColor else blackoutStyle.textMutedColor,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        onArchive(item.shelfId)
                                                        Toast.makeText(context, "Archived note", Toast.LENGTH_SHORT).show()
                                                    },
                                                    modifier = Modifier.testTag("shelf_archive_button_${item.shelfId}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Archive,
                                                        contentDescription = "Archive",
                                                        tint = blackoutStyle.textMutedColor,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            } else {
                                                IconButton(
                                                    onClick = {
                                                        onUnarchive(item.shelfId)
                                                        Toast.makeText(context, "Restored to Shelf", Toast.LENGTH_SHORT).show()
                                                    },
                                                    modifier = Modifier.testTag("shelf_restore_button_${item.shelfId}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Unarchive,
                                                        contentDescription = "Restore",
                                                        tint = blackoutStyle.accentColor,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            IconButton(onClick = { onDelete(item.shelfId) }) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete",
                                                    tint = blackoutStyle.accentColor.copy(alpha = 0.85f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (item.content.isNotBlank()) {
                                        Text(
                                            text = item.content,
                                            color = blackoutStyle.textMutedColor,
                                            fontSize = 12.sp,
                                            fontFamily = blackoutStyle.labelFontFamily,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }

                                    if (!item.url.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .clip(CutCornerShape(6.dp))
                                                    .background(blackoutStyle.bgColor)
                                                    .border(1.dp, blackoutStyle.accentColor.copy(alpha = 0.55f), CutCornerShape(6.dp))
                                                    .clickable { onOpenUrl(item.url) }
                                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.OpenInNew,
                                                    contentDescription = null,
                                                    tint = blackoutStyle.accentColor,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = item.url,
                                                    color = blackoutStyle.textPrimaryColor,
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(CutCornerShape(6.dp))
                                                    .background(blackoutStyle.accentColor.copy(alpha = 0.25f))
                                                    .border(1.dp, blackoutStyle.accentColor, CutCornerShape(6.dp))
                                                    .clickable { onPromoteUrlToLink(item.title, item.url) }
                                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Default.Language,
                                                        contentDescription = null,
                                                        tint = blackoutStyle.textPrimaryColor,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("MAKE LINK", color = blackoutStyle.textPrimaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = dateFormatter.format(Date(item.createdAt)),
                                            color = GunmetalGray,
                                            fontSize = 9.sp
                                        )
                                        val copyPayload = buildString {
                                            if (item.content.isNotBlank()) append(item.content)
                                            if (!item.url.isNullOrBlank()) {
                                                if (isNotEmpty()) append("\n")
                                                append(item.url)
                                            }
                                        }.ifBlank { item.title }
                                        Row(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(CutCornerShape(4.dp))
                                                .clickable {
                                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                    cb?.setPrimaryClip(ClipData.newPlainText(item.title, copyPayload))
                                                    Toast.makeText(context, "Copied snippet", Toast.LENGTH_SHORT).show()
                                                }
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = "Copy ${item.title}",
                                                tint = blackoutStyle.textMutedColor,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "COPY",
                                                color = blackoutStyle.textMutedColor,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
