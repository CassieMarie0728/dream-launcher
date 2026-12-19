package com.example.feature.home.widgets

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.local.ShelfItemEntity
import com.example.core.rss.RssArticle
import com.example.core.telemetry.DeviceTelemetryReader
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TelemetryDashboardCard(
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    var snapshot by remember { mutableStateOf(DeviceTelemetryReader.readSnapshot(context)) }

    LaunchedEffect(refreshTick) {
        snapshot = DeviceTelemetryReader.readSnapshot(context)
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            snapshot = DeviceTelemetryReader.readSnapshot(context)
        }
    }

    DashboardCardShell(
        testTag = "dashboard_telemetry_card",
        onClick = { refreshTick++ },
        onLongClick = onLongClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SYSTEM TELEMETRY",
                    color = blackoutStyle.accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = blackoutStyle.titleFontFamily,
                    letterSpacing = 1.sp
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Wifi,
                        contentDescription = "Network Status",
                        tint = if (snapshot.networkLabel == "OFFLINE") blackoutStyle.textMutedColor else blackoutStyle.textPrimaryColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = snapshot.networkLabel,
                        color = if (snapshot.networkLabel == "OFFLINE") blackoutStyle.textMutedColor else blackoutStyle.textPrimaryColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Tap card to refresh",
                        tint = blackoutStyle.textMutedColor.copy(alpha = 0.7f),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryMetricTile(
                    icon = if (snapshot.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                    label = "POWER",
                    value = "${snapshot.batteryPercent}%",
                    sub = when {
                        snapshot.isCharging -> "CHARGING"
                        snapshot.batteryTempC != null -> "${snapshot.batteryTempC?.toInt()}°C"
                        else -> "BATTERY"
                    },
                    accent = snapshot.batteryPercent <= 20,
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricTile(
                    icon = Icons.Default.Memory,
                    label = "MEMORY",
                    value = "${DeviceTelemetryReader.formatGb(snapshot.ramUsedGb)}G",
                    sub = "OF ${DeviceTelemetryReader.formatGb(snapshot.ramTotalGb)}G",
                    progress = snapshot.ramUsedFraction,
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricTile(
                    icon = Icons.Default.Storage,
                    label = "DISK FREE",
                    value = "${DeviceTelemetryReader.formatGb(snapshot.storageFreeGb)}G",
                    sub = "OF ${DeviceTelemetryReader.formatGb(snapshot.storageTotalGb)}G",
                    progress = snapshot.storageUsedFraction,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EvictionHudDashboardCard(
    totalAppsCount: Int,
    unsortedAppsCount: Int,
    foldersCount: Int,
    activeAlertCount: Int,
    onOpenUnsorted: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenVault: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val sortedCount = (totalAppsCount - unsortedAppsCount).coerceAtLeast(0)
    val sortedRatio = if (totalAppsCount > 0) (sortedCount.toFloat() / totalAppsCount.toFloat()).coerceIn(0f, 1f) else 1f
    val pct = (sortedRatio * 100).toInt()

    DashboardCardShell(
        testTag = "dashboard_eviction_card",
        onClick = onOpenUnsorted,
        onLongClick = onLongClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "EVICTION HUD // $pct% ORGANIZED",
                    color = blackoutStyle.accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = blackoutStyle.titleFontFamily,
                    letterSpacing = 0.8.sp
                )
                if (activeAlertCount > 0) {
                    Box(
                        modifier = Modifier
                            .background(blackoutStyle.accentColor, CutCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "$activeAlertCount ALERTS",
                            color = blackoutStyle.textPrimaryColor,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                } else {
                    Text(
                        text = "$sortedCount / $totalAppsCount FILED",
                        color = blackoutStyle.textMutedColor,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CutCornerShape(3.dp))
                    .background(blackoutStyle.bgColor)
                    .border(0.75.dp, GunmetalGray.copy(alpha = 0.6f), CutCornerShape(3.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(sortedRatio)
                        .background(blackoutStyle.accentColor)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CardActionChip(
                    label = "INBOX ($unsortedAppsCount)",
                    isHighlighted = unsortedAppsCount > 0,
                    onClick = onOpenUnsorted,
                    modifier = Modifier.weight(1.2f)
                )
                CardActionChip(
                    icon = Icons.Default.Folder,
                    label = "$foldersCount FOLDERS",
                    onClick = onOpenFolders,
                    modifier = Modifier.weight(1f)
                )
                CardActionChip(
                    icon = Icons.Default.VisibilityOff,
                    label = "VAULT",
                    onClick = onOpenVault,
                    modifier = Modifier.weight(0.8f)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ShelfFeedDashboardCard(
    shelfItems: List<ShelfItemEntity>,
    onOpenShelf: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    DashboardCardShell(
        testTag = "dashboard_shelf_card",
        onClick = onOpenShelf,
        onLongClick = onLongClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Bookmarks,
                        contentDescription = null,
                        tint = blackoutStyle.accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "HOME SHELF FEED (${shelfItems.size})",
                        color = blackoutStyle.accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = blackoutStyle.titleFontFamily,
                        letterSpacing = 0.8.sp
                    )
                }
                Text(
                    text = "TAP TO OPEN",
                    color = blackoutStyle.textMutedColor.copy(alpha = 0.7f),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (shelfItems.isEmpty()) {
                Text(
                    text = "No active notes or shared links. Tap card to capture.",
                    color = blackoutStyle.textMutedColor,
                    fontSize = 11.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    shelfItems.take(2).forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CutCornerShape(5.dp))
                                .background(blackoutStyle.bgColor)
                                .border(0.75.dp, GunmetalGray.copy(alpha = 0.4f), CutCornerShape(5.dp))
                                .clickable {
                                    if (!item.url.isNullOrBlank()) onOpenUrl(item.url) else onOpenShelf()
                                }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = (if (item.isPinned) "★ " else "") + item.title,
                                color = blackoutStyle.textPrimaryColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (!item.url.isNullOrBlank()) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "URL",
                                    color = blackoutStyle.accentColor,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RssFeedDashboardCard(
    articles: List<RssArticle>,
    hasConfiguredFeeds: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenRssManager: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    DashboardCardShell(
        testTag = "dashboard_rss_card",
        onClick = onOpenRssManager,
        onLongClick = onLongClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.RssFeed,
                        contentDescription = null,
                        tint = blackoutStyle.accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "RSS / ATOM FEED (${articles.size})",
                        color = blackoutStyle.accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = blackoutStyle.titleFontFamily,
                        letterSpacing = 0.8.sp
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(enabled = hasConfiguredFeeds && !isRefreshing) { onRefresh() }
                        .padding(horizontal = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh RSS Feeds",
                        tint = if (isRefreshing) blackoutStyle.accentColor else blackoutStyle.textMutedColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isRefreshing) "SYNCING..." else "SYNC",
                        color = blackoutStyle.textMutedColor,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (!hasConfiguredFeeds) {
                Text(
                    text = "No RSS feeds configured. Tap card to add custom RSS/Atom URLs.",
                    color = blackoutStyle.textMutedColor,
                    fontSize = 11.sp
                )
            } else if (articles.isEmpty()) {
                Text(
                    text = if (isRefreshing) "Pulling latest headlines..." else "No cached articles yet. Tap SYNC or tap card to open reader.",
                    color = blackoutStyle.textMutedColor,
                    fontSize = 11.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    articles.take(2).forEach { article ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CutCornerShape(5.dp))
                                .background(blackoutStyle.bgColor)
                                .border(0.75.dp, GunmetalGray.copy(alpha = 0.4f), CutCornerShape(5.dp))
                                .clickable { onOpenUrl(article.link) }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = article.title,
                                color = blackoutStyle.textPrimaryColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = article.source.take(10).uppercase(),
                                color = blackoutStyle.accentColor,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DashboardCardShell(
    testTag: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .clip(CutCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        blackoutStyle.surfaceColor.copy(alpha = 0.92f),
                        blackoutStyle.bgColor.copy(alpha = 0.95f)
                    )
                )
            )
            .border(1.dp, GunmetalGray.copy(alpha = 0.6f), CutCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag(testTag)
    ) {
        content()
    }
}

@Composable
private fun TelemetryMetricTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    sub: String,
    progress: Float? = null,
    accent: Boolean = false,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    Column(
        modifier = modifier
            .clip(CutCornerShape(6.dp))
            .background(blackoutStyle.bgColor)
            .border(0.75.dp, if (accent) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.5f), CutCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (accent) blackoutStyle.accentColor else blackoutStyle.textMutedColor,
                modifier = Modifier.size(11.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label,
                color = blackoutStyle.textMutedColor,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = if (accent) blackoutStyle.accentColor else blackoutStyle.textPrimaryColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            fontFamily = if (blackoutStyle.titleFontFamily == FontFamily.Default) FontFamily.Monospace else blackoutStyle.titleFontFamily,
            maxLines = 1
        )
        Text(
            text = sub,
            color = blackoutStyle.textMutedColor.copy(alpha = 0.8f),
            fontSize = 8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (progress != null) {
            Spacer(modifier = Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(GunmetalGray.copy(alpha = 0.35f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress)
                        .background(blackoutStyle.accentColor)
                )
            }
        }
    }
}

@Composable
private fun CardActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    isHighlighted: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CutCornerShape(6.dp))
            .background(if (isHighlighted) blackoutStyle.accentColor.copy(alpha = 0.25f) else blackoutStyle.bgColor)
            .border(
                1.dp,
                if (isHighlighted) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.6f),
                CutCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = blackoutStyle.textPrimaryColor,
                modifier = Modifier.size(11.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
        }
        Text(
            text = label,
            color = blackoutStyle.textPrimaryColor,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
