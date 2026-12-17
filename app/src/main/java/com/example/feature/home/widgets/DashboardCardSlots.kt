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
import com.example.core.telemetry.DeviceTelemetryReader
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TelemetryDashboardCard(
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                    color = BloodOathRed,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Wifi,
                        contentDescription = "Network Status",
                        tint = if (snapshot.networkLabel == "OFFLINE") AftermathAsh else GhostSkinWhite,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = snapshot.networkLabel,
                        color = if (snapshot.networkLabel == "OFFLINE") AftermathAsh else GhostSkinWhite,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Tap card to refresh",
                        tint = AftermathAsh.copy(alpha = 0.7f),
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
                    color = BloodOathRed,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                )
                if (activeAlertCount > 0) {
                    Box(
                        modifier = Modifier
                            .background(BloodOathRed, CutCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "$activeAlertCount ALERTS",
                            color = GhostSkinWhite,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                } else {
                    Text(
                        text = "$sortedCount / $totalAppsCount FILED",
                        color = AftermathAsh,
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
                    .background(Color(0xFF0A0C0E))
                    .border(0.75.dp, GunmetalGray.copy(alpha = 0.6f), CutCornerShape(3.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(sortedRatio)
                        .background(BloodOathRed)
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
                        tint = BloodOathRed,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "HOME SHELF FEED (${shelfItems.size})",
                        color = BloodOathRed,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    )
                }
                Text(
                    text = "TAP TO OPEN",
                    color = AftermathAsh.copy(alpha = 0.7f),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (shelfItems.isEmpty()) {
                Text(
                    text = "No active notes or shared links. Tap card to capture.",
                    color = AftermathAsh,
                    fontSize = 11.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    shelfItems.take(2).forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CutCornerShape(5.dp))
                                .background(Color(0xFF0A0C0E))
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
                                color = GhostSkinWhite,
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
                                    color = BloodOathRed,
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DashboardCardShell(
    testTag: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .clip(CutCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        DarkTitaniumSurface.copy(alpha = 0.92f),
                        Color(0xFF0F1113).copy(alpha = 0.95f)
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
    Column(
        modifier = modifier
            .clip(CutCornerShape(6.dp))
            .background(Color(0xFF0A0C0E))
            .border(0.75.dp, if (accent) BloodOathRed else GunmetalGray.copy(alpha = 0.5f), CutCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (accent) BloodOathRed else AftermathAsh,
                modifier = Modifier.size(11.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label,
                color = AftermathAsh,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = if (accent) BloodOathRed else GhostSkinWhite,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            maxLines = 1
        )
        Text(
            text = sub,
            color = AftermathAsh.copy(alpha = 0.8f),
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
                        .background(BloodOathRed)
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
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CutCornerShape(6.dp))
            .background(if (isHighlighted) BloodOathRed.copy(alpha = 0.25f) else Color(0xFF0A0C0E))
            .border(
                1.dp,
                if (isHighlighted) BloodOathRed else GunmetalGray.copy(alpha = 0.6f),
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
                tint = GhostSkinWhite,
                modifier = Modifier.size(11.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
        }
        Text(
            text = label,
            color = GhostSkinWhite,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
