package com.example.feature.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.local.AppEntry
import com.example.core.theme.BadgePlacement
import com.example.core.theme.NotificationBadgeMode
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.parseHexColor

@Composable
fun DockBar(
    dockApps: List<AppEntry>,
    iconSizeDp: Float = 48f,
    shelfCount: Int = 0,
    unsortedCount: Int = 0,
    appAlertCounts: Map<String, Int> = emptyMap(),
    badgeMode: NotificationBadgeMode = NotificationBadgeMode.COUNT,
    showDockInboxBadge: Boolean = true,
    badgePlacement: BadgePlacement = BadgePlacement.TOP_END,
    globalBadgeColorHex: String = "#981518",
    showProfileBadges: Boolean = true,
    onAppClick: (AppEntry) -> Unit,
    onAppLongClick: (AppEntry) -> Unit,
    onOpenShelf: () -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeColor = remember(globalBadgeColorHex) {
        parseHexColor(globalBadgeColorHex, BloodOathRed)
    }
    val badgeAlign = remember(badgePlacement) {
        when (badgePlacement) {
            BadgePlacement.TOP_END -> Alignment.TopEnd
            BadgePlacement.TOP_START -> Alignment.TopStart
            BadgePlacement.BOTTOM_END -> Alignment.BottomEnd
            BadgePlacement.BOTTOM_START -> Alignment.BottomStart
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(CutCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        DarkTitaniumSurface.copy(alpha = 0.90f),
                        Color(0xFF0B0F0F).copy(alpha = 0.95f)
                    )
                )
            )
            .border(1.dp, GunmetalGray.copy(alpha = 0.6f), CutCornerShape(16.dp))
            .padding(vertical = 6.dp, horizontal = 8.dp)
            .testTag("home_dock_bar")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Shelf Quick Launch Button
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CutCornerShape(10.dp))
                    .background(GunmetalGray.copy(alpha = 0.25f))
                    .border(1.dp, GunmetalGray.copy(alpha = 0.7f), CutCornerShape(10.dp))
                    .clickable(onClick = onOpenShelf)
                    .testTag("dock_shelf_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Bookmarks,
                    contentDescription = "Open Home Shelf ($shelfCount)",
                    tint = if (shelfCount > 0) BloodOathRed else GhostSkinWhite,
                    modifier = Modifier.size(22.dp)
                )
                if (shelfCount > 0 && badgeMode != NotificationBadgeMode.OFF) {
                    DockCornerBadge(
                        count = shelfCount,
                        isDotOnly = badgeMode == NotificationBadgeMode.DOT,
                        badgeColor = badgeColor,
                        modifier = Modifier.align(badgeAlign)
                    )
                }
            }

            // Render up to 4 pinned dock apps
            dockApps.take(4).forEach { app ->
                Box(
                    modifier = Modifier.size(54.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AppIconItem(
                        app = app,
                        iconSizeDp = iconSizeDp,
                        showLabel = false,
                        alertCount = appAlertCounts[app.packageName] ?: 0,
                        badgeMode = badgeMode,
                        badgePlacement = badgePlacement,
                        globalBadgeColorHex = globalBadgeColorHex,
                        showProfileBadge = showProfileBadges,
                        onClick = { onAppClick(app) },
                        onLongClick = { onAppLongClick(app) }
                    )
                }
            }

            // Always present Drawer Button
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CutCornerShape(10.dp))
                    .background(BloodOathRed.copy(alpha = 0.22f))
                    .border(1.dp, BloodOathRed.copy(alpha = 0.8f), CutCornerShape(10.dp))
                    .clickable(onClick = onOpenDrawer)
                    .testTag("dock_drawer_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Apps,
                    contentDescription = "Open App Drawer",
                    tint = GhostSkinWhite,
                    modifier = Modifier.size(24.dp)
                )
                if (showDockInboxBadge && unsortedCount > 0 && badgeMode != NotificationBadgeMode.OFF) {
                    DockCornerBadge(
                        count = unsortedCount,
                        isDotOnly = badgeMode == NotificationBadgeMode.DOT,
                        badgeColor = badgeColor,
                        modifier = Modifier.align(badgeAlign)
                    )
                }
            }
        }
    }
}

@Composable
private fun DockCornerBadge(
    count: Int,
    isDotOnly: Boolean,
    badgeColor: Color,
    modifier: Modifier = Modifier
) {
    if (isDotOnly) {
        Box(
            modifier = modifier
                .padding(3.dp)
                .size(8.dp)
                .background(badgeColor, CircleShape)
                .border(1.dp, GhostSkinWhite, CircleShape)
        )
    } else {
        Box(
            modifier = modifier
                .padding(2.dp)
                .background(badgeColor, CutCornerShape(3.dp))
                .padding(horizontal = 3.dp, vertical = 0.5.dp)
        ) {
            Text(
                text = if (count > 99) "99+" else count.toString(),
                color = GhostSkinWhite,
                fontSize = 7.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}
