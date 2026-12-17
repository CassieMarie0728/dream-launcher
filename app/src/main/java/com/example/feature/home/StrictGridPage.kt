package com.example.feature.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.data.local.AppEntry
import com.example.core.data.local.FolderEntity
import com.example.core.data.local.HomePageEntity
import com.example.core.data.local.HomeItemEntity
import com.example.core.theme.GridConfig
import com.example.feature.home.components.AppIconItem
import com.example.feature.home.components.FolderIconItem
import com.example.feature.home.widgets.ClockWidgetSlot

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StrictGridPage(
    page: HomePageEntity,
    items: List<HomeItemEntity>,
    appsMap: Map<String, AppEntry>,
    foldersMap: Map<String, FolderEntity>,
    folderAppsMap: Map<String, List<AppEntry>>,
    config: GridConfig,
    onAppClick: (AppEntry) -> Unit,
    onAppLongClick: (AppEntry) -> Unit,
    onFolderClick: (FolderEntity) -> Unit,
    onFolderLongClick: (FolderEntity) -> Unit,
    onItemLongClick: (HomeItemEntity) -> Unit,
    onClockClick: () -> Unit,
    onEmptyCellLongClick: (row: Int, col: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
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

        // Detect occupied cells
        val occupied = Array(config.rows) { BooleanArray(config.columns) { false } }

        // Render placed items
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

            val xOffset = config.horizontalPaddingDp.dp + (cellWidth + config.cellGapDp.dp) * startCol
            val yOffset = config.verticalPaddingDp.dp + (cellHeight + config.cellGapDp.dp) * startRow
            val itemWidth = cellWidth * colSpan + config.cellGapDp.dp * (colSpan - 1)
            val itemHeight = cellHeight * rowSpan + config.cellGapDp.dp * (rowSpan - 1)

            Box(
                modifier = Modifier
                    .offset(x = xOffset, y = yOffset)
                    .size(width = itemWidth, height = itemHeight)
            ) {
                when (item.itemType) {
                    "CLOCK" -> {
                        ClockWidgetSlot(
                            style = config.clockWidgetStyle,
                            onClick = onClockClick
                        )
                    }

                    "FOLDER" -> {
                        val folder = foldersMap[item.refId]
                        if (folder != null) {
                            val appsInFolder = folderAppsMap[folder.folderId] ?: emptyList()
                            FolderIconItem(
                                folder = folder,
                                appsInside = appsInFolder,
                                iconSizeDp = config.iconSizeDp,
                                labelSizeSp = config.labelSizeSp,
                                showLabel = config.showHomeLabels,
                                onClick = { onFolderClick(folder) },
                                onLongClick = { onFolderLongClick(folder) }
                            )
                        }
                    }

                    "APP", "SHORTCUT" -> {
                        val app = appsMap[item.refId]
                        if (app != null) {
                            AppIconItem(
                                app = app,
                                iconSizeDp = config.iconSizeDp,
                                labelSizeSp = config.labelSizeSp,
                                showLabel = config.showHomeLabels,
                                onClick = { onAppClick(app) },
                                onLongClick = { onAppLongClick(app) }
                            )
                        }
                    }

                    else -> {
                        // Generic widget or placeholder
                        ClockWidgetSlot(
                            style = config.clockWidgetStyle,
                            onClick = onClockClick
                        )
                    }
                }
            }
        }

        // Invisible touch receptors for empty grid cells to handle long-press quick menu
        for (r in 0 until config.rows) {
            for (c in 0 until config.columns) {
                if (!occupied[r][c]) {
                    val xOffset = config.horizontalPaddingDp.dp + (cellWidth + config.cellGapDp.dp) * c
                    val yOffset = config.verticalPaddingDp.dp + (cellHeight + config.cellGapDp.dp) * r

                    Box(
                        modifier = Modifier
                            .offset(x = xOffset, y = yOffset)
                            .size(width = cellWidth, height = cellHeight)
                            .combinedClickable(
                                onClick = { /* empty click */ },
                                onLongClick = { onEmptyCellLongClick(r, c) }
                            )
                    )
                }
            }
        }
    }
}
