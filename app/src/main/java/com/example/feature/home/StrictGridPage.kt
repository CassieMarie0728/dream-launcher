package com.example.feature.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.core.data.local.AppEntry
import com.example.core.data.local.FolderEntity
import com.example.core.data.local.HomeItemEntity
import com.example.core.data.local.HomePageEntity
import com.example.core.data.local.ShelfItemEntity
import com.example.core.rss.RssArticle
import com.example.core.rss.RssFeedParser
import com.example.core.theme.BadgePlacement
import com.example.core.theme.DashboardCardType
import com.example.core.theme.GridConfig
import com.example.core.theme.NotificationBadgeMode
import com.example.core.theme.PageMood
import com.example.core.widgets.GridCollisionHelper
import com.example.core.widgets.WidgetStackHelper
import com.example.feature.home.components.AppIconItem
import com.example.feature.home.components.FolderIconItem
import com.example.feature.home.widgets.CalendarAgendaDashboardCard
import com.example.feature.home.widgets.ClockWidgetSlot
import com.example.feature.home.widgets.EvictionHudDashboardCard
import com.example.feature.home.widgets.FocusTimerDashboardCard
import com.example.feature.home.widgets.FrequentAppsDashboardCard
import com.example.feature.home.widgets.MediaDeckDashboardCard
import com.example.feature.home.widgets.QuickControlsDashboardCard
import com.example.feature.home.widgets.RssFeedDashboardCard
import com.example.feature.home.widgets.ShelfFeedDashboardCard
import com.example.feature.home.widgets.TelemetryDashboardCard
import com.example.feature.home.widgets.WeatherDashboardCard
import com.example.feature.home.widgets.WidgetHostCell
import com.example.feature.home.widgets.WidgetStackSlot
import com.example.ui.FocusTimerState
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import com.example.ui.theme.parseHexColor
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StrictGridPage(
    page: HomePageEntity,
    items: List<HomeItemEntity>,
    appsMap: Map<String, AppEntry>,
    foldersMap: Map<String, FolderEntity>,
    folderAppsMap: Map<String, List<AppEntry>>,
    config: GridConfig,
    appAlertCounts: Map<String, Int>,
    totalAppsCount: Int,
    unsortedAppsCount: Int,
    foldersCount: Int,
    shelfItems: List<ShelfItemEntity>,
    rssArticles: List<RssArticle> = emptyList(),
    isRefreshingRss: Boolean = false,
    isRearrangeMode: Boolean,
    onDraggingChanged: (Boolean) -> Unit,
    onMoveOrSwapItem: (HomeItemEntity, targetRow: Int, targetCol: Int) -> Boolean,
    onSwipeUpItem: (HomeItemEntity) -> Unit,
    onHomeSwipeUp: () -> Unit,
    onHomeSwipeDown: () -> Unit,
    onHomeDoubleTap: () -> Unit,
    onAppClick: (AppEntry) -> Unit,
    onAppHomeItemLongClick: (HomeItemEntity, AppEntry) -> Unit,
    onFolderClick: (FolderEntity) -> Unit,
    onFolderHomeItemLongClick: (HomeItemEntity, FolderEntity) -> Unit,
    onClockClick: () -> Unit,
    onWidgetLongClick: (HomeItemEntity) -> Unit,
    onRebindWidgetClick: (HomeItemEntity) -> Unit,
    onOpenDrawerUnsorted: () -> Unit,
    onOpenDrawerFolders: () -> Unit,
    onOpenShelf: () -> Unit,
    onOpenRssReader: () -> Unit = {},
    onRefreshRss: () -> Unit = {},
    onOpenUrl: (String) -> Unit,
    onOpenVault: () -> Unit,
    onEmptyCellLongClick: (row: Int, col: Int) -> Unit,
    modifier: Modifier = Modifier,
    allApps: List<AppEntry> = emptyList(),
    focusTimerState: FocusTimerState = FocusTimerState(),
    onSelectFocusMinutes: (Int) -> Unit = {},
    onToggleFocusTimer: () -> Unit = {},
    onResetFocusTimer: () -> Unit = {},
    onToggleLayoutLock: () -> Unit = {},
    onOpenCommandSearch: () -> Unit = {},
    onFrequentAppLongClick: (AppEntry) -> Unit = {},
    onSaveWeatherCity: (label: String, lat: Double, lon: Double) -> Unit = { _, _, _ -> },
    onToggleWeatherUnit: (Boolean) -> Unit = {},
    pageMood: PageMood? = null
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val blackoutStyle = LocalBlackoutStyle.current
    val canDragItems = isRearrangeMode && !config.isLayoutLocked
    val activeBadgeMode = remember(config.badgeMode) { NotificationBadgeMode.fromName(config.badgeMode) }
    val activeBadgePlacement = remember(config.badgePlacement) { BadgePlacement.fromId(config.badgePlacement) }

    var draggingItemId by remember(page.pageId, canDragItems) { mutableStateOf<String?>(null) }
    var dragOffset by remember(page.pageId, canDragItems) { mutableStateOf(Offset.Zero) }

    val homeSwipeThresholdPx = with(density) { 52.dp.toPx() }
    val itemSwipeUpThresholdPx = with(density) { 28.dp.toPx() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(isRearrangeMode, page.pageId, homeSwipeThresholdPx) {
                if (!isRearrangeMode) {
                    var accumDy = 0f
                    var fired = false
                    detectVerticalDragGestures(
                        onDragStart = {
                            accumDy = 0f
                            fired = false
                        },
                        onVerticalDrag = { change, dragAmount ->
                            if (!change.isConsumed && !fired) {
                                accumDy += dragAmount
                                if (accumDy < -homeSwipeThresholdPx) {
                                    fired = true
                                    change.consume()
                                    onHomeSwipeUp()
                                } else if (accumDy > homeSwipeThresholdPx) {
                                    fired = true
                                    change.consume()
                                    onHomeSwipeDown()
                                }
                            }
                        }
                    )
                }
            }
            .testTag("strict_grid_page_${page.pageId}")
    ) {
        val usableWidth = maxWidth - (config.horizontalPaddingDp.dp * 2)
        val usableHeight = maxHeight - (config.verticalPaddingDp.dp * 2)

        val cellWidth = if (config.columns > 0) {
            (usableWidth - config.cellGapDp.dp * (config.columns - 1)) / config.columns
        } else 60.dp

        val cellHeight = if (config.rows > 0) {
            (usableHeight - config.cellGapDp.dp * (config.rows - 1)) / config.rows
        } else 70.dp

        val hPadPx = with(density) { config.horizontalPaddingDp.dp.toPx() }
        val vPadPx = with(density) { config.verticalPaddingDp.dp.toPx() }
        val cellWidthPx = with(density) { cellWidth.toPx() }
        val cellHeightPx = with(density) { cellHeight.toPx() }
        val cellGapPx = with(density) { config.cellGapDp.dp.toPx() }
        val stepXPx = (cellWidthPx + cellGapPx).coerceAtLeast(1f)
        val stepYPx = (cellHeightPx + cellGapPx).coerceAtLeast(1f)

        val occupied = Array(config.rows) { BooleanArray(config.columns) { false } }

        items.forEach { item ->
            val startRow = item.gridRow.coerceIn(0, config.rows - 1)
            val startCol = item.gridCol.coerceIn(0, config.columns - 1)
            val rowSpan = item.rowSpan.coerceAtLeast(1).coerceAtMost(config.rows - startRow)
            val colSpan = item.colSpan.coerceAtLeast(1).coerceAtMost(config.columns - startCol)

            for (r in startRow until (startRow + rowSpan)) {
                for (c in startCol until (startCol + colSpan)) {
                    if (r < config.rows && c < config.columns) {
                        occupied[r][c] = true
                    }
                }
            }
        }

        // Empty cell touch targets + Rearrange Mode tactical grid guides
        for (r in 0 until config.rows) {
            for (c in 0 until config.columns) {
                val xOffset = config.horizontalPaddingDp.dp + (cellWidth + config.cellGapDp.dp) * c
                val yOffset = config.verticalPaddingDp.dp + (cellHeight + config.cellGapDp.dp) * r

                if (canDragItems) {
                    Box(
                        modifier = Modifier
                            .offset(x = xOffset, y = yOffset)
                            .size(width = cellWidth, height = cellHeight)
                            .border(
                                width = 0.75.dp,
                                color = GunmetalGray.copy(alpha = 0.28f),
                                shape = CutCornerShape(6.dp)
                            )
                    )
                }

                if (!occupied[r][c] && !isRearrangeMode) {
                    Box(
                        modifier = Modifier
                            .offset(x = xOffset, y = yOffset)
                            .size(width = cellWidth, height = cellHeight)
                            .pointerInput(page.pageId, r, c) {
                                detectTapGestures(
                                    onDoubleTap = { onHomeDoubleTap() },
                                    onLongPress = { onEmptyCellLongClick(r, c) }
                                )
                            }
                    )
                }
            }
        }

        // Target drop preview highlight during active drag
        val activeDragItem = draggingItemId?.let { id -> items.find { it.itemId == id } }
        if (canDragItems && activeDragItem != null) {
            val activeRowSpan = activeDragItem.rowSpan.coerceAtLeast(1).coerceAtMost(config.rows)
            val activeColSpan = activeDragItem.colSpan.coerceAtLeast(1).coerceAtMost(config.columns)
            val originX = hPadPx + stepXPx * activeDragItem.gridCol
            val originY = vPadPx + stepYPx * activeDragItem.gridRow
            val targetCol = ((originX + dragOffset.x - hPadPx) / stepXPx)
                .roundToInt()
                .coerceIn(0, (config.columns - activeColSpan).coerceAtLeast(0))
            val targetRow = ((originY + dragOffset.y - vPadPx) / stepYPx)
                .roundToInt()
                .coerceIn(0, (config.rows - activeRowSpan).coerceAtLeast(0))

            val canPlaceDirect = GridCollisionHelper.canPlaceOrResize(
                itemsOnPage = items,
                ignoreItemId = activeDragItem.itemId,
                gridRows = config.rows,
                gridCols = config.columns,
                targetRow = targetRow,
                targetCol = targetCol,
                rowSpan = activeRowSpan,
                colSpan = activeColSpan
            )
            val canSwap = !canPlaceDirect && activeRowSpan == 1 && activeColSpan == 1 &&
                items.any {
                    it.itemId != activeDragItem.itemId &&
                        it.rowSpan == 1 &&
                        it.colSpan == 1 &&
                        it.gridRow == targetRow &&
                        it.gridCol == targetCol
                }
            val validDrop = canPlaceDirect || canSwap
            val highlightColor = when {
                canSwap -> Color(0xFF4CAF50)
                canPlaceDirect -> blackoutStyle.textPrimaryColor
                else -> blackoutStyle.accentColor
            }

            val previewX = config.horizontalPaddingDp.dp + (cellWidth + config.cellGapDp.dp) * targetCol
            val previewY = config.verticalPaddingDp.dp + (cellHeight + config.cellGapDp.dp) * targetRow
            val previewW = cellWidth * activeColSpan + config.cellGapDp.dp * (activeColSpan - 1)
            val previewH = cellHeight * activeRowSpan + config.cellGapDp.dp * (activeRowSpan - 1)

            Box(
                modifier = Modifier
                    .offset(x = previewX, y = previewY)
                    .size(width = previewW, height = previewH)
                    .zIndex(5f)
                    .background(highlightColor.copy(alpha = if (validDrop) 0.16f else 0.22f), CutCornerShape(8.dp))
                    .border(2.dp, highlightColor, CutCornerShape(8.dp))
            )
        }

        // Render placed items
        items.forEach { item ->
            val startRow = item.gridRow.coerceIn(0, config.rows - 1)
            val startCol = item.gridCol.coerceIn(0, config.columns - 1)
            val rowSpan = item.rowSpan.coerceAtLeast(1).coerceAtMost(config.rows - startRow)
            val colSpan = item.colSpan.coerceAtLeast(1).coerceAtMost(config.columns - startCol)

            val xOffset = config.horizontalPaddingDp.dp + (cellWidth + config.cellGapDp.dp) * startCol
            val yOffset = config.verticalPaddingDp.dp + (cellHeight + config.cellGapDp.dp) * startRow
            val itemWidth = cellWidth * colSpan + config.cellGapDp.dp * (colSpan - 1)
            val itemHeight = cellHeight * rowSpan + config.cellGapDp.dp * (rowSpan - 1)

            val isDraggingThis = canDragItems && draggingItemId == item.itemId
            val isSwipeArmed = !item.swipeUpTargetKey.isNullOrBlank() &&
                (item.itemType == "APP" || item.itemType == "SHORTCUT" || item.itemType == "FOLDER")

            Box(
                modifier = Modifier
                    .offset(x = xOffset, y = yOffset)
                    .size(width = itemWidth, height = itemHeight)
                    .zIndex(if (isDraggingThis) 20f else 1f)
                    .offset {
                        if (isDraggingThis) IntOffset(dragOffset.x.roundToInt(), dragOffset.y.roundToInt())
                        else IntOffset.Zero
                    }
                    .graphicsLayer {
                        if (isDraggingThis) {
                            scaleX = 1.07f
                            scaleY = 1.07f
                            alpha = 0.92f
                        }
                    }
                    .then(
                        if (canDragItems) {
                            Modifier
                                .border(
                                    width = if (isDraggingThis) 1.5.dp else 1.dp,
                                    color = if (isDraggingThis) blackoutStyle.textPrimaryColor else blackoutStyle.accentColor.copy(alpha = 0.5f),
                                    shape = CutCornerShape(8.dp)
                                )
                                .pointerInput(item.itemId, items, config.rows, config.columns) {
                                    detectDragGestures(
                                        onDragStart = {
                                            draggingItemId = item.itemId
                                            dragOffset = Offset.Zero
                                            onDraggingChanged(true)
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                        onDragEnd = {
                                            val originX = hPadPx + stepXPx * startCol
                                            val originY = vPadPx + stepYPx * startRow
                                            val targetCol = ((originX + dragOffset.x - hPadPx) / stepXPx)
                                                .roundToInt()
                                                .coerceIn(0, (config.columns - colSpan).coerceAtLeast(0))
                                            val targetRow = ((originY + dragOffset.y - vPadPx) / stepYPx)
                                                .roundToInt()
                                                .coerceIn(0, (config.rows - rowSpan).coerceAtLeast(0))
                                            val moved = onMoveOrSwapItem(item, targetRow, targetCol)
                                            if (moved) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            draggingItemId = null
                                            dragOffset = Offset.Zero
                                            onDraggingChanged(false)
                                        },
                                        onDragCancel = {
                                            draggingItemId = null
                                            dragOffset = Offset.Zero
                                            onDraggingChanged(false)
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffset += dragAmount
                                        }
                                    )
                                }
                        } else {
                            Modifier.swipeUpActionDetector(
                                key = item.itemId to item.swipeUpTargetKey,
                                enabled = isSwipeArmed,
                                thresholdPx = itemSwipeUpThresholdPx,
                                onSwipeUp = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSwipeUpItem(item)
                                }
                            )
                        }
                    )
            ) {
                when (item.itemType) {
                    "CLOCK",
                    DashboardCardType.TELEMETRY.itemType,
                    DashboardCardType.EVICTION.itemType,
                    DashboardCardType.SHELF.itemType,
                    DashboardCardType.RSS.itemType,
                    DashboardCardType.MEDIA.itemType,
                    DashboardCardType.CONTROLS.itemType,
                    DashboardCardType.FOCUS.itemType,
                    DashboardCardType.FREQUENT.itemType,
                    DashboardCardType.CALENDAR.itemType,
                    DashboardCardType.WEATHER.itemType -> {
                        val stackTypes = remember(item.itemType, item.overrideBadgeStyle) {
                            WidgetStackHelper.decodeStack(item.itemType, item.overrideBadgeStyle)
                        }
                        val stackAccent = pageMood?.accentHex?.let {
                            parseHexColor(it, blackoutStyle.accentColor)
                        }
                        WidgetStackSlot(
                            itemId = item.itemId,
                            primaryItemType = item.itemType,
                            stackTypes = stackTypes,
                            stacksEnabled = pageMood?.enableWidgetStacks == true,
                            isRearrangeMode = isRearrangeMode,
                            accentColor = stackAccent
                        ) { cardType ->
                            when (cardType) {
                                "CLOCK" -> ClockWidgetSlot(
                                    style = config.clockWidgetStyle,
                                    use12Hour = config.use12HourClock,
                                    onClick = { if (!isRearrangeMode) onClockClick() },
                                    onLongClick = { if (!isRearrangeMode) onWidgetLongClick(item) }
                                )

                                DashboardCardType.TELEMETRY.itemType -> TelemetryDashboardCard(
                                    onLongClick = { if (!isRearrangeMode) onWidgetLongClick(item) }
                                )

                                DashboardCardType.EVICTION.itemType -> {
                                    val activeAlerts = appAlertCounts.values.sum()
                                    EvictionHudDashboardCard(
                                        totalAppsCount = totalAppsCount,
                                        unsortedAppsCount = unsortedAppsCount,
                                        foldersCount = foldersCount,
                                        activeAlertCount = activeAlerts,
                                        onOpenUnsorted = { if (!isRearrangeMode) onOpenDrawerUnsorted() },
                                        onOpenFolders = { if (!isRearrangeMode) onOpenDrawerFolders() },
                                        onOpenVault = { if (!isRearrangeMode) onOpenVault() },
                                        onLongClick = { if (!isRearrangeMode) onWidgetLongClick(item) }
                                    )
                                }

                                DashboardCardType.SHELF.itemType -> ShelfFeedDashboardCard(
                                    shelfItems = shelfItems,
                                    onOpenShelf = { if (!isRearrangeMode) onOpenShelf() },
                                    onOpenUrl = { url -> if (!isRearrangeMode) onOpenUrl(url) },
                                    onLongClick = { if (!isRearrangeMode) onWidgetLongClick(item) }
                                )

                                DashboardCardType.RSS.itemType -> {
                                    val hasFeeds = remember(config.rssFeedsRaw) {
                                        RssFeedParser.parseFeedSources(config.rssFeedsRaw).isNotEmpty()
                                    }
                                    RssFeedDashboardCard(
                                        articles = rssArticles,
                                        hasConfiguredFeeds = hasFeeds,
                                        isRefreshing = isRefreshingRss,
                                        onRefresh = { if (!isRearrangeMode) onRefreshRss() },
                                        onOpenRssManager = { if (!isRearrangeMode) onOpenRssReader() },
                                        onOpenUrl = { url -> if (!isRearrangeMode) onOpenUrl(url) },
                                        onLongClick = { if (!isRearrangeMode) onWidgetLongClick(item) }
                                    )
                                }

                                DashboardCardType.MEDIA.itemType -> MediaDeckDashboardCard(
                                    onLongClick = { if (!isRearrangeMode) onWidgetLongClick(item) }
                                )

                                DashboardCardType.CONTROLS.itemType -> QuickControlsDashboardCard(
                                    isLayoutLocked = config.isLayoutLocked,
                                    onToggleLayoutLock = { if (!isRearrangeMode) onToggleLayoutLock() },
                                    onOpenSearch = { if (!isRearrangeMode) onOpenCommandSearch() },
                                    onLongClick = { if (!isRearrangeMode) onWidgetLongClick(item) }
                                )

                                DashboardCardType.FOCUS.itemType -> FocusTimerDashboardCard(
                                    timerState = focusTimerState,
                                    onSelectMinutes = { mins -> if (!isRearrangeMode) onSelectFocusMinutes(mins) },
                                    onToggleRunning = { if (!isRearrangeMode) onToggleFocusTimer() },
                                    onReset = { if (!isRearrangeMode) onResetFocusTimer() },
                                    onLongClick = { if (!isRearrangeMode) onWidgetLongClick(item) }
                                )

                                DashboardCardType.FREQUENT.itemType -> FrequentAppsDashboardCard(
                                    allApps = allApps,
                                    appAlertCounts = appAlertCounts,
                                    badgeMode = activeBadgeMode,
                                    badgePlacement = activeBadgePlacement,
                                    globalBadgeColorHex = config.badgeColorHex,
                                    showProfileBadges = config.showProfileBadges,
                                    onAppClick = { app -> if (!isRearrangeMode) onAppClick(app) },
                                    onAppLongClick = { app -> if (!isRearrangeMode) onFrequentAppLongClick(app) },
                                    onLongClick = { if (!isRearrangeMode) onWidgetLongClick(item) }
                                )

                                DashboardCardType.CALENDAR.itemType -> CalendarAgendaDashboardCard(
                                    use12HourClock = config.use12HourClock,
                                    onLongClick = { if (!isRearrangeMode) onWidgetLongClick(item) }
                                )

                                DashboardCardType.WEATHER.itemType -> WeatherDashboardCard(
                                    cityLabel = config.weatherCityLabel,
                                    latitude = config.weatherLat,
                                    longitude = config.weatherLon,
                                    useFahrenheit = config.weatherUseFahrenheit,
                                    onSaveCity = { label, lat, lon ->
                                        if (!isRearrangeMode) onSaveWeatherCity(label, lat, lon)
                                    },
                                    onToggleUnit = { f ->
                                        if (!isRearrangeMode) onToggleWeatherUnit(f)
                                    },
                                    onLongClick = { if (!isRearrangeMode) onWidgetLongClick(item) }
                                )
                            }
                        }
                    }

                    "WIDGET" -> {
                        val widgetId = item.refId.toIntOrNull() ?: -1
                        WidgetHostCell(
                            appWidgetId = widgetId,
                            widthDp = itemWidth,
                            heightDp = itemHeight,
                            onLongClick = { if (!isRearrangeMode) onWidgetLongClick(item) },
                            onRebindClick = { if (!isRearrangeMode) onRebindWidgetClick(item) }
                        )
                        if (canDragItems) {
                            // Capture drag touches cleanly above AndroidView during Rearrange Mode
                            Box(modifier = Modifier.fillMaxSize())
                        }
                    }

                    "FOLDER" -> {
                        val folder = foldersMap[item.refId]
                        if (folder != null) {
                            val appsInFolder = folderAppsMap[folder.folderId] ?: emptyList()
                            val folderAlertCount = appsInFolder.sumOf { appAlertCounts[it.packageName] ?: 0 }
                            val subCount = foldersMap.values.count { it.parentFolderId == folder.folderId }
                            FolderIconItem(
                                folder = folder,
                                appsInside = appsInFolder,
                                subFoldersCount = subCount,
                                iconSizeDp = config.iconSizeDp,
                                labelSizeSp = config.labelSizeSp,
                                showLabel = config.showHomeLabels,
                                alertCount = folderAlertCount,
                                badgeMode = activeBadgeMode,
                                badgePlacement = activeBadgePlacement,
                                globalBadgeColorHex = config.badgeColorHex,
                                onClick = { if (!isRearrangeMode) onFolderClick(folder) },
                                onLongClick = { if (!isRearrangeMode) onFolderHomeItemLongClick(item, folder) }
                            )
                        }
                    }

                    "APP", "SHORTCUT" -> {
                        val app = appsMap[item.refId]
                        if (app != null) {
                            val pageAccentColor = pageMood?.accentHex?.let {
                                parseHexColor(it, blackoutStyle.accentColor)
                            }
                            AppIconItem(
                                app = app,
                                iconSizeDp = config.iconSizeDp,
                                labelSizeSp = config.labelSizeSp,
                                showLabel = config.showHomeLabels,
                                alertCount = appAlertCounts[app.packageName] ?: 0,
                                badgeMode = activeBadgeMode,
                                badgePlacement = activeBadgePlacement,
                                globalBadgeColorHex = config.badgeColorHex,
                                showProfileBadge = config.showProfileBadges,
                                labelVibe = pageMood?.labelVibe ?: "DEFAULT",
                                iconVibe = pageMood?.iconVibe ?: "DEFAULT",
                                pageAccentColor = pageAccentColor,
                                onClick = { if (!isRearrangeMode) onAppClick(app) },
                                onLongClick = { if (!isRearrangeMode) onAppHomeItemLongClick(item, app) }
                            )
                        }
                    }

                    else -> {
                        ClockWidgetSlot(
                            style = config.clockWidgetStyle,
                            use12Hour = config.use12HourClock,
                            onClick = { if (!isRearrangeMode) onClockClick() },
                            onLongClick = { if (!isRearrangeMode) onWidgetLongClick(item) }
                        )
                    }
                }

                // Subtle swipe-up indicator on icons armed with a custom swipe-up target
                if (isSwipeArmed && !isRearrangeMode) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = null,
                        tint = blackoutStyle.accentColor.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 1.dp)
                            .size(12.dp)
                    )
                }
            }
        }
    }
}

private fun Modifier.swipeUpActionDetector(
    key: Any?,
    enabled: Boolean,
    thresholdPx: Float,
    onSwipeUp: () -> Unit
): Modifier = if (!enabled) this else this.pointerInput(key, thresholdPx) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var totalDx = 0f
        var totalDy = 0f
        var triggered = false
        val pointerId = down.id
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
            if (!change.pressed) break
            val delta = change.positionChange()
            totalDx += delta.x
            totalDy += delta.y
            if (!triggered && totalDy < -thresholdPx && abs(totalDy) > abs(totalDx) * 1.15f) {
                triggered = true
                change.consume()
                onSwipeUp()
            } else if (triggered) {
                change.consume()
            }
        }
    }
}
