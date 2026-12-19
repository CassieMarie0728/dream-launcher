package com.example.feature.shelf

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RssFeed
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.rss.RssArticle
import com.example.core.rss.RssFeedParser
import com.example.core.rss.RssFeedSource
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle

@Composable
fun RssReaderPanel(
    rssFeedsRaw: String,
    articles: List<RssArticle>,
    isRefreshing: Boolean,
    errorMessage: String?,
    onUpdateFeedsRaw: (String) -> Unit,
    onRefreshFeeds: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSaveArticleToShelf: (title: String, source: String, url: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val sources = remember(rssFeedsRaw) { RssFeedParser.parseFeedSources(rssFeedsRaw) }
    var newFeedUrl by remember { mutableStateOf("") }
    var newFeedLabel by remember { mutableStateOf("") }
    var showAddForm by remember { mutableStateOf(sources.isEmpty()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("rss_reader_panel")
    ) {
        // Feed Source Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${sources.size} FEED${if (sources.size == 1) "" else "S"} • ${articles.size} HEADLINES",
                color = blackoutStyle.textMutedColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CutCornerShape(6.dp))
                        .background(blackoutStyle.surfaceColor)
                        .border(1.dp, GunmetalGray, CutCornerShape(6.dp))
                        .clickable { showAddForm = !showAddForm }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (showAddForm) "HIDE URL" else "+ FEED URL",
                        color = blackoutStyle.textPrimaryColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CutCornerShape(6.dp))
                        .background(blackoutStyle.accentColor.copy(alpha = 0.25f))
                        .border(1.dp, blackoutStyle.accentColor, CutCornerShape(6.dp))
                        .clickable(enabled = !isRefreshing && sources.isNotEmpty()) { onRefreshFeeds() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("rss_refresh_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                color = blackoutStyle.accentColor,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(12.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh Feeds",
                                tint = blackoutStyle.textPrimaryColor,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("SYNC", color = blackoutStyle.textPrimaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Source chips
        if (sources.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                sources.forEach { src ->
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(6.dp))
                            .background(blackoutStyle.surfaceColor)
                            .border(1.dp, GunmetalGray.copy(alpha = 0.6f), CutCornerShape(6.dp))
                            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.RssFeed,
                            contentDescription = null,
                            tint = blackoutStyle.accentColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = src.label,
                            color = blackoutStyle.textPrimaryColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        IconButton(
                            onClick = {
                                val next = sources.filterNot { it.url.equals(src.url, ignoreCase = true) }
                                onUpdateFeedsRaw(RssFeedParser.encodeFeedSources(next))
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove ${src.label}",
                                tint = blackoutStyle.textMutedColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        if (showAddForm) {
            Surface(
                color = blackoutStyle.surfaceColor,
                shape = CutCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, blackoutStyle.accentColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    OutlinedTextField(
                        value = newFeedUrl,
                        onValueChange = { newFeedUrl = it },
                        placeholder = { Text("RSS or Atom URL (e.g., https://hnrss.org/frontpage)", color = blackoutStyle.textMutedColor, fontSize = 11.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = blackoutStyle.textPrimaryColor,
                            unfocusedTextColor = blackoutStyle.textPrimaryColor,
                            focusedBorderColor = blackoutStyle.accentColor,
                            unfocusedBorderColor = GunmetalGray
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rss_url_input")
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = newFeedLabel,
                        onValueChange = { newFeedLabel = it },
                        placeholder = { Text("Optional source label (e.g., Hacker News)", color = blackoutStyle.textMutedColor, fontSize = 11.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = blackoutStyle.textPrimaryColor,
                            unfocusedTextColor = blackoutStyle.textPrimaryColor,
                            focusedBorderColor = blackoutStyle.accentColor,
                            unfocusedBorderColor = GunmetalGray
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (sources.isEmpty()) {
                            Button(
                                onClick = {
                                    onUpdateFeedsRaw(RssFeedParser.DEFAULT_STARTER_FEEDS)
                                    showAddForm = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                                shape = CutCornerShape(6.dp)
                            ) {
                                Text("LOAD STARTER TECH FEEDS", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }

                        Button(
                            onClick = {
                                val normalized = RssFeedParser.normalizeUrl(newFeedUrl)
                                if (normalized.isNotBlank()) {
                                    val updated = (sources + RssFeedSource(
                                        url = normalized,
                                        label = newFeedLabel.trim().ifBlank { normalized }
                                    )).distinctBy { it.url.lowercase() }
                                    onUpdateFeedsRaw(RssFeedParser.encodeFeedSources(updated))
                                    newFeedUrl = ""
                                    newFeedLabel = ""
                                    showAddForm = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                            shape = CutCornerShape(6.dp),
                            modifier = Modifier.testTag("rss_add_feed_button")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ADD FEED", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage,
                color = blackoutStyle.accentColor,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        if (sources.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Add any RSS or Atom URL above (or load starter tech feeds) to pull live headlines here and onto your Home Dashboard card.",
                    color = AftermathAsh,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(24.dp)
                )
            }
        } else if (articles.isEmpty() && !isRefreshing) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Tap SYNC to pull latest headlines from ${sources.size} configured feed(s).",
                    color = AftermathAsh,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(24.dp)
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                items(articles, key = { it.link }) { article ->
                    Surface(
                        color = blackoutStyle.surfaceColor,
                        shape = CutCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GunmetalGray.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenUrl(article.link) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CutCornerShape(4.dp))
                                        .background(blackoutStyle.accentColor.copy(alpha = 0.22f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = article.source.uppercase(),
                                        color = blackoutStyle.accentColor,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onSaveArticleToShelf(article.title, article.source, article.link) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.BookmarkAdd,
                                            contentDescription = "Save article to Shelf",
                                            tint = blackoutStyle.textMutedColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(onClick = { onOpenUrl(article.link) }) {
                                        Icon(
                                            imageVector = Icons.Default.OpenInNew,
                                            contentDescription = "Open article",
                                            tint = blackoutStyle.textPrimaryColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = article.title,
                                color = blackoutStyle.textPrimaryColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (article.pubDate.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = article.pubDate,
                                    color = blackoutStyle.textMutedColor.copy(alpha = 0.78f),
                                    fontSize = 9.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
