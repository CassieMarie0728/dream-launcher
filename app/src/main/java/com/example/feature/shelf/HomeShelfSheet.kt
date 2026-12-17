package com.example.feature.shelf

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.core.data.local.ShelfItemEntity
import com.example.core.rss.RssArticle
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.VoidBlack
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeShelfScreen(
    items: List<ShelfItemEntity>,
    rssFeedsRaw: String = "",
    rssArticles: List<RssArticle> = emptyList(),
    isRefreshingRss: Boolean = false,
    rssErrorMessage: String? = null,
    initialTab: String = "NOTES",
    onAddShelfItem: (title: String, content: String, url: String?) -> Unit,
    onTogglePin: (ShelfItemEntity) -> Unit,
    onArchive: (String) -> Unit,
    onDelete: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onPromoteUrlToLink: (title: String, url: String) -> Unit,
    onUpdateRssFeedsRaw: (String) -> Unit = {},
    onRefreshRssFeeds: () -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddComposer by remember { mutableStateOf(false) }

    var newTitle by remember { mutableStateOf("") }
    var newContent by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }

    val filtered = remember(items, searchQuery) {
        if (searchQuery.isBlank()) items
        else {
            val q = searchQuery.trim().lowercase()
            items.filter {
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
            .background(VoidBlack)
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = GhostSkinWhite
                        )
                    }
                    Column {
                        Text(
                            text = "CHAOS HOME SHELF",
                            color = GhostSkinWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "${items.size} active notes & rabbit holes",
                            color = AftermathAsh,
                            fontSize = 10.sp
                        )
                    }
                }

                if (activeTab == "NOTES") {
                    Button(
                        onClick = { showAddComposer = !showAddComposer },
                        colors = ButtonDefaults.buttonColors(containerColor = BloodOathRed),
                        shape = CutCornerShape(6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (showAddComposer) "HIDE" else "CAPTURE", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Tab Switcher: Notes & Links vs RSS Feeds
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "NOTES" to "NOTES & LINKS (${items.size})",
                    "RSS" to "RSS FEEDS (${rssArticles.size})"
                ).forEach { (tabId, tabLabel) ->
                    val selected = activeTab == tabId
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CutCornerShape(6.dp))
                            .background(if (selected) BloodOathRed.copy(alpha = 0.28f) else DarkTitaniumSurface)
                            .border(1.dp, if (selected) BloodOathRed else GunmetalGray, CutCornerShape(6.dp))
                            .clickable { activeTab = tabId }
                            .padding(vertical = 10.dp)
                            .testTag("shelf_tab_${tabId.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tabLabel,
                            color = if (selected) GhostSkinWhite else AftermathAsh,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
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
            // Quick Capture Box
            if (showAddComposer) {
                Surface(
                    color = DarkTitaniumSurface,
                    shape = CutCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BloodOathRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        OutlinedTextField(
                            value = newTitle,
                            onValueChange = { newTitle = it },
                            placeholder = { Text("Title / Rabbit Hole...", color = AftermathAsh, fontSize = 12.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = GhostSkinWhite,
                                unfocusedTextColor = GhostSkinWhite,
                                focusedBorderColor = BloodOathRed,
                                unfocusedBorderColor = GunmetalGray
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = newContent,
                            onValueChange = { newContent = it },
                            placeholder = { Text("Note details...", color = AftermathAsh, fontSize = 12.sp) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = GhostSkinWhite,
                                unfocusedTextColor = GhostSkinWhite,
                                focusedBorderColor = BloodOathRed,
                                unfocusedBorderColor = GunmetalGray
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = newUrl,
                            onValueChange = { newUrl = it },
                            placeholder = { Text("Optional URL (https://...)", color = AftermathAsh, fontSize = 12.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = GhostSkinWhite,
                                unfocusedTextColor = GhostSkinWhite,
                                focusedBorderColor = BloodOathRed,
                                unfocusedBorderColor = GunmetalGray
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = {
                                    if (newTitle.isNotBlank() || newContent.isNotBlank() || newUrl.isNotBlank()) {
                                        onAddShelfItem(newTitle, newContent, newUrl.takeIf { it.isNotBlank() })
                                        newTitle = ""
                                        newContent = ""
                                        newUrl = ""
                                        showAddComposer = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BloodOathRed),
                                shape = CutCornerShape(6.dp)
                            ) {
                                Text("SAVE TO SHELF", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search shelf notes & URLs...", color = AftermathAsh, fontSize = 12.sp) },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = BloodOathRed) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = GhostSkinWhite,
                    unfocusedTextColor = GhostSkinWhite,
                    focusedBorderColor = BloodOathRed,
                    unfocusedBorderColor = GunmetalGray,
                    focusedContainerColor = DarkTitaniumSurface,
                    unfocusedContainerColor = DarkTitaniumSurface.copy(alpha = 0.7f)
                ),
                shape = CutCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .height(50.dp)
            )

            // List
            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Nothing on the shelf yet. Tap CAPTURE or share any link from Chrome.",
                        color = AftermathAsh,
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
                        Surface(
                            color = DarkTitaniumSurface,
                            shape = CutCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                width = 1.dp,
                                color = if (item.isPinned) BloodOathRed else GunmetalGray.copy(alpha = 0.5f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.title,
                                        color = GhostSkinWhite,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row {
                                        IconButton(onClick = { onTogglePin(item) }) {
                                            Icon(
                                                imageVector = if (item.isPinned) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                                contentDescription = "Pin",
                                                tint = if (item.isPinned) BloodOathRed else AftermathAsh,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(onClick = { onArchive(item.shelfId) }) {
                                            Icon(
                                                imageVector = Icons.Default.Archive,
                                                contentDescription = "Archive",
                                                tint = AftermathAsh,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(onClick = { onDelete(item.shelfId) }) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete",
                                                tint = BloodOathRed.copy(alpha = 0.8f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                if (item.content.isNotBlank()) {
                                    Text(
                                        text = item.content,
                                        color = AftermathAsh,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }

                                if (!item.url.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(CutCornerShape(6.dp))
                                                .background(Color(0xFF0F1113))
                                                .border(1.dp, BloodOathRed.copy(alpha = 0.5f), CutCornerShape(6.dp))
                                                .clickable { onOpenUrl(item.url) }
                                                .padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.OpenInNew,
                                                contentDescription = null,
                                                tint = BloodOathRed,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = item.url,
                                                color = GhostSkinWhite,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(CutCornerShape(6.dp))
                                                .background(BloodOathRed.copy(alpha = 0.25f))
                                                .border(1.dp, BloodOathRed, CutCornerShape(6.dp))
                                                .clickable { onPromoteUrlToLink(item.title, item.url) }
                                                .padding(horizontal = 10.dp, vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Language,
                                                    contentDescription = null,
                                                    tint = GhostSkinWhite,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("MAKE LINK", color = GhostSkinWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = dateFormatter.format(Date(item.createdAt)),
                                    color = GunmetalGray,
                                    fontSize = 9.sp,
                                    modifier = Modifier.padding(top = 8.dp)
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
