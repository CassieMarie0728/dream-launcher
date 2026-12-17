package com.example.core.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "home_items")
data class HomeItemEntity(
    @PrimaryKey val itemId: String, // UUID string
    val pageId: String,
    val itemType: String, // "APP", "FOLDER", "SHORTCUT", "WIDGET", "CLOCK"
    val refId: String, // componentKey, folderId, or appWidgetId string
    val gridRow: Int, // strict row index (0-based)
    val gridCol: Int, // strict col index (0-based)
    val rowSpan: Int = 1,
    val colSpan: Int = 1,
    val customLabel: String? = null,
    val overrideBadgeStyle: String? = null,
    val swipeUpTargetKey: String? = null // optional componentKey or "OPEN_FIRST_IN_FOLDER"
)
