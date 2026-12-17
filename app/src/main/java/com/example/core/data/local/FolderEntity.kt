package com.example.core.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val folderId: String, // UUID string
    val name: String,
    val sortOrder: Int = 0,
    val shapeStyle: String = "CUT_CORNER", // CIRCLE, SQUIRCLE, CUT_CORNER, HEX
    val coverIconUri: String? = null,
    val badgeStyle: String = "DOT", // NONE, DOT, COUNT
    val accentColorHex: String = "#981518",
    val backgroundColorHex: String = "#0B0F0F",
    val bgOpacity: Float = 0.88f,
    val blurEnabled: Boolean = true,
    val innerColumns: Int = 4,
    val showLabelsInside: Boolean = true
)
