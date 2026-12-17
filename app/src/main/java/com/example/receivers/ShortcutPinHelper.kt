package com.example.receivers

import com.example.core.data.local.AppEntry
import com.example.core.data.local.HomeItemEntity
import com.example.core.data.local.HomePageEntity
import com.example.core.theme.GridConfig
import com.example.core.widgets.GridCollisionHelper
import java.util.UUID

enum class ShortcutPinTarget(val label: String) {
    HOME_GRID("Home Screen"),
    DOCK("Dock"),
    LIBRARY_ONLY("Drawer Only")
}

object ShortcutPinHelper {

    fun componentKeyFor(packageName: String, shortcutId: String, userSerial: Long): String {
        return if (userSerial == 0L) {
            "$packageName/$shortcutId/shortcut"
        } else {
            "$packageName/$shortcutId/$userSerial/shortcut"
        }
    }

    fun buildPinnedShortcutEntry(
        packageName: String,
        shortcutId: String,
        originalLabel: String,
        customLabel: String?,
        userSerial: Long,
        customIconUri: String?,
        pinToDock: Boolean,
        dockOrder: Int
    ): AppEntry {
        val cleanOrig = originalLabel.trim().ifBlank { "Shortcut" }
        val cleanCustom = customLabel?.trim()?.takeIf { it.isNotEmpty() && it != cleanOrig }
        return AppEntry(
            componentKey = componentKeyFor(packageName, shortcutId, userSerial),
            packageName = packageName,
            activityName = shortcutId,
            userSerial = userSerial,
            label = cleanOrig,
            labelLower = cleanOrig.lowercase(),
            isPwaOrShortcut = true,
            shortcutId = shortcutId,
            customLabel = cleanCustom,
            customIconUri = customIconUri,
            pinnedToDock = pinToDock,
            dockOrder = if (pinToDock) dockOrder else -1,
            lastInstalledAt = System.currentTimeMillis()
        )
    }

    fun findPlacementForPinnedShortcut(
        componentKey: String,
        preferredPageId: String?,
        pages: List<HomePageEntity>,
        allItems: List<HomeItemEntity>,
        gridConfig: GridConfig
    ): HomeItemEntity? {
        if (pages.isEmpty()) return null

        val orderedCandidates = buildList {
            preferredPageId?.let { id -> pages.find { it.pageId == id } }?.let { add(it) }
            pages.find { it.isDefaultLanding && it.pageId != preferredPageId }?.let { add(it) }
            pages.sortedBy { it.pageOrder }.forEach { page ->
                if (none { it.pageId == page.pageId }) add(page)
            }
        }

        for (page in orderedCandidates) {
            val pageItems = allItems.filter { it.pageId == page.pageId }
            val slot = GridCollisionHelper.findBestSlotForSpan(
                itemsOnPage = pageItems,
                gridRows = gridConfig.rows,
                gridCols = gridConfig.columns,
                preferredRow = 2.coerceAtMost((gridConfig.rows - 1).coerceAtLeast(0)),
                preferredCol = 0,
                desiredRowSpan = 1,
                desiredColSpan = 1
            )
            if (slot != null) {
                return HomeItemEntity(
                    itemId = UUID.randomUUID().toString(),
                    pageId = page.pageId,
                    itemType = "SHORTCUT",
                    refId = componentKey,
                    gridRow = slot.row,
                    gridCol = slot.col,
                    rowSpan = 1,
                    colSpan = 1
                )
            }
        }

        return null
    }
}
