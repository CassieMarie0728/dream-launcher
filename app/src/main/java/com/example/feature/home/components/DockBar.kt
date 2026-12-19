package com.example.feature.home.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.local.AppEntry
import com.example.core.theme.BadgePlacement
import com.example.core.theme.GridConfig
import com.example.core.theme.NotificationBadgeMode
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import com.example.ui.theme.parseHexColor

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DockBar(
    dockApps: List<AppEntry>,
    gridConfig: GridConfig,
    shelfCount: Int = 0,
    unsortedCount: Int = 0,
    appAlertCounts: Map<String, Int> = emptyMap(),
    onAppClick: (AppEntry) -> Unit,
    onAppLongClick: (AppEntry) -> Unit,
    onOpenShelf: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val badgeMode = remember(gridConfig.badgeMode) { NotificationBadgeMode.fromName(gridConfig.badgeMode) }
    val badgePlacement = remember(gridConfig.badgePlacement) { BadgePlacement.fromId(gridConfig.badgePlacement) }
    val badgeColor = remember(gridConfig.badgeColorHex, blackoutStyle.accentColor) {
        parseHexColor(gridConfig.badgeColorHex, blackoutStyle.accentColor)
    }
    val badgeAlign = remember(badgePlacement) {
        when (badgePlacement) {
            BadgePlacement.TOP_END -> Alignment.TopEnd
            BadgePlacement.TOP_START -> Alignment.TopStart
            BadgePlacement.BOTTOM_END -> Alignment.BottomEnd
            BadgePlacement.BOTTOM_START -> Alignment.BottomStart
        }
    }

    val slotsPerPage = gridConfig.dockSlotsPerPage.coerceIn(3, 6)
    val dockPages = remember(dockApps, slotsPerPage) {
        val chunked = dockApps.chunked(slotsPerPage)
        if (chunked.isEmpty()) listOf(emptyList()) else chunked
    }
    val dockPagerState = rememberPagerState(pageCount = { dockPages.size })

    val effectiveIconSize = remember(gridConfig.iconSizeDp, slotsPerPage, gridConfig.showDockActionButtons) {
        val maxBySlots = when {
            slotsPerPage >= 6 && gridConfig.showDockActionButtons -> 38f
            slotsPerPage >= 5 -> 42f
            else -> 48f
        }
        gridConfig.iconSizeDp.coerceAtMost(maxBySlots)
    }
    val dockLabelSize = (gridConfig.labelSizeSp - 0.5f).coerceIn(8.5f, 12.5f)
    val rowHeight = if (gridConfig.showDockLabels) {
        maxOf(gridConfig.dockHeightDp, effectiveIconSize + 24f)
    } else {
        gridConfig.dockHeightDp.coerceIn(56f, 112f)
    }

    val dockAlpha = gridConfig.dockBgAlpha.coerceIn(0f, 1f)
    val dockTint = remember(gridConfig.dockBgColorHex, blackoutStyle.surfaceColor) {
        gridConfig.dockBgColorHex?.let { parseHexColor(it, blackoutStyle.surfaceColor) }
            ?: blackoutStyle.surfaceColor
    }
    val showDockContainerBorder = dockAlpha > 0.05f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("home_dock_bar"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (gridConfig.showDockSearchBar && gridConfig.dockSearchPosition != "BELOW") {
            DockSearchPill(
                unsortedCount = unsortedCount,
                dockAlpha = dockAlpha,
                dockTint = dockTint,
                onClick = onOpenSearch
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CutCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            dockTint.copy(alpha = dockAlpha),
                            blackoutStyle.bgColor.copy(alpha = (dockAlpha + 0.05f).coerceAtMost(1f) * if (dockAlpha <= 0.02f) 0f else 1f)
                        )
                    )
                )
                .then(
                    if (showDockContainerBorder) {
                        Modifier.border(
                            1.dp,
                            GunmetalGray.copy(alpha = (0.6f * dockAlpha).coerceAtLeast(0.15f)),
                            CutCornerShape(16.dp)
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(vertical = 6.dp, horizontal = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(rowHeight.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (gridConfig.showDockActionButtons) {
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
                            tint = if (shelfCount > 0) blackoutStyle.accentColor else blackoutStyle.textPrimaryColor,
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
                    Spacer(modifier = Modifier.width(6.dp))
                }

                HorizontalPager(
                    state = dockPagerState,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dock_horizontal_pager")
                ) { pageIdx ->
                    val pageApps = dockPages.getOrNull(pageIdx).orEmpty()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        pageApps.forEach { app ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(rowHeight.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                AppIconItem(
                                    app = app,
                                    iconSizeDp = effectiveIconSize,
                                    labelSizeSp = dockLabelSize,
                                    showLabel = gridConfig.showDockLabels,
                                    alertCount = appAlertCounts[app.packageName] ?: 0,
                                    badgeMode = badgeMode,
                                    badgePlacement = badgePlacement,
                                    globalBadgeColorHex = gridConfig.badgeColorHex,
                                    showProfileBadge = gridConfig.showProfileBadges,
                                    onClick = { onAppClick(app) },
                                    onLongClick = { onAppLongClick(app) }
                                )
                            }
                        }

                        // Fill remaining slots cleanly on last partial page so spacing matches first page
                        val emptySlots = (slotsPerPage - pageApps.size).coerceAtLeast(0)
                        repeat(emptySlots) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                if (gridConfig.showDockActionButtons) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CutCornerShape(10.dp))
                            .background(blackoutStyle.accentColor.copy(alpha = 0.22f))
                            .border(1.dp, blackoutStyle.accentColor.copy(alpha = 0.8f), CutCornerShape(10.dp))
                            .clickable(onClick = onOpenDrawer)
                            .testTag("dock_drawer_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = "Open App Drawer",
                            tint = blackoutStyle.textPrimaryColor,
                            modifier = Modifier.size(24.dp)
                        )
                        if (gridConfig.showDockInboxBadge && unsortedCount > 0 && badgeMode != NotificationBadgeMode.OFF) {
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

            if (dockPages.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dockPages.indices.forEach { idx ->
                        val isSelected = dockPagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(width = if (isSelected) 14.dp else 5.dp, height = 3.dp)
                                .clip(CutCornerShape(2.dp))
                                .background(
                                    if (isSelected) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.65f)
                                )
                        )
                    }
                }
            }
        }

        if (gridConfig.showDockSearchBar && gridConfig.dockSearchPosition == "BELOW") {
            DockSearchPill(
                unsortedCount = unsortedCount,
                dockAlpha = dockAlpha,
                dockTint = dockTint,
                onClick = onOpenSearch
            )
        }
    }
}

@Composable
private fun DockSearchPill(
    unsortedCount: Int,
    dockAlpha: Float,
    dockTint: Color,
    onClick: () -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val fillAlpha = dockAlpha.coerceAtLeast(0.55f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(CutCornerShape(12.dp))
            .background(dockTint.copy(alpha = fillAlpha))
            .border(1.dp, GunmetalGray.copy(alpha = 0.65f), CutCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("dock_search_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search apps",
                tint = blackoutStyle.accentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Search Chaos Command...",
                color = blackoutStyle.textMutedColor,
                fontSize = 12.sp,
                fontFamily = blackoutStyle.labelFontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (unsortedCount > 0) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .background(blackoutStyle.accentColor.copy(alpha = 0.25f), CutCornerShape(4.dp))
                    .border(0.75.dp, blackoutStyle.accentColor.copy(alpha = 0.7f), CutCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "$unsortedCount NEW",
                    color = blackoutStyle.textPrimaryColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black
                )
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
