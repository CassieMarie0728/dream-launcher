package com.example.core.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "apps")
data class AppEntry(
    @PrimaryKey val componentKey: String, // "pkg/activity/userSerial" or "web://<uuid>"
    val packageName: String,
    val activityName: String,
    val userSerial: Long = 0L,
    val label: String,
    val labelLower: String, // pre-lowercased for instant search
    val isPwaOrShortcut: Boolean = false,
    val shortcutId: String? = null,
    val webUrl: String? = null, // non-null for named website links
    val customLabel: String? = null,
    val customIconUri: String? = null,
    val notes: String? = null, // personal description for remembering mystery apps
    val searchAliases: String? = null, // comma/space-separated extra search terms
    val folderId: String? = null,
    val isEvictedFromMainDrawer: Boolean = false, // true once placed in a folder
    val isHidden: Boolean = false,
    val lastInstalledAt: Long = 0L,
    val usageCount: Int = 0,
    val lastLaunchedAt: Long = 0L,
    val pinnedToDock: Boolean = false,
    val dockOrder: Int = -1,
    val customPackIconSpec: String? = null, // "packPackage::drawableName"
    val isFavorite: Boolean = false,
    val customTags: String? = null, // comma-separated tags
    val customBadgeColorHex: String? = null,
    val isLocked: Boolean = false,
    val preferFreeform: Boolean = false,
    val customIconShape: String? = null
)
