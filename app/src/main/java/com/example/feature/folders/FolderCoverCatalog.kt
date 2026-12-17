package com.example.feature.folders

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.core.data.local.FolderEntity

enum class FolderCoverMode(val id: String, val label: String) {
    GRID_2X2("GRID_2X2", "2×2 Grid"),
    STACKED("STACKED", "Stacked"),
    SINGLE_APP("SINGLE_APP", "Single Icon"),
    SYMBOL("SYMBOL", "Symbol"),
    CUSTOM_IMAGE("CUSTOM_IMAGE", "Artwork"),
    ICON_PACK("ICON_PACK", "Icon Pack");

    companion object {
        fun fromId(id: String?): FolderCoverMode =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: GRID_2X2
    }
}

enum class FolderOpeningStyle(val id: String, val label: String) {
    COMPACT_POPUP("COMPACT_POPUP", "Compact"),
    CARD("CARD", "Card"),
    FULL_PAGE("FULL_PAGE", "Full Page");

    companion object {
        fun fromId(id: String?): FolderOpeningStyle =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: CARD
    }
}

enum class FolderSortMode(val id: String, val label: String) {
    ALPHABETICAL("ALPHABETICAL", "A–Z"),
    MANUAL("MANUAL", "Manual");

    companion object {
        fun fromId(id: String?): FolderSortMode =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: ALPHABETICAL
    }
}

data class FolderSymbolOption(
    val id: String,
    val label: String,
    val icon: ImageVector
)

object FolderCoverCatalog {
    val symbols: List<FolderSymbolOption> = listOf(
        FolderSymbolOption("FOLDER", "Folder", Icons.Default.Folder),
        FolderSymbolOption("TERMINAL", "Terminal", Icons.Default.Terminal),
        FolderSymbolOption("SHIELD", "Shield", Icons.Default.Shield),
        FolderSymbolOption("BOLT", "Bolt", Icons.Default.Bolt),
        FolderSymbolOption("CODE", "Code", Icons.Default.Code),
        FolderSymbolOption("WEB", "Web", Icons.Default.Language),
        FolderSymbolOption("LOCK", "Lock", Icons.Default.Lock),
        FolderSymbolOption("KEY", "Key", Icons.Default.Key),
        FolderSymbolOption("STAR", "Star", Icons.Default.Star),
        FolderSymbolOption("GAME", "Games", Icons.Default.SportsEsports),
        FolderSymbolOption("MUSIC", "Audio", Icons.Default.MusicNote),
        FolderSymbolOption("CAMERA", "Media", Icons.Default.CameraAlt),
        FolderSymbolOption("STORAGE", "Vault", Icons.Default.Storage),
        FolderSymbolOption("RADAR", "Scan", Icons.Default.Radar),
        FolderSymbolOption("FLAME", "Hot", Icons.Default.LocalFireDepartment),
        FolderSymbolOption("BOOKMARK", "Pin", Icons.Default.Bookmark)
    )

    fun symbolFor(id: String?): FolderSymbolOption {
        return symbols.find { it.id.equals(id, ignoreCase = true) } ?: symbols.first()
    }

    val accentSwatches = listOf(
        "#981518", // Blood Oath Red
        "#4E4B51", // Gunmetal
        "#E53935", // Crimson
        "#FB8C00", // Amber
        "#43A047", // Tactical Green
        "#1E88E5", // Deep Blue
        "#8E24AA", // Cyber Violet
        "#F5F5F5"  // Ghost Skin
    )

    val backgroundSwatches = listOf(
        "#0B0F0F", // Void Black
        "#141517", // Obsidian
        "#1A1C1E", // Dark Titanium
        "#1D0B0D", // Dried Blood
        "#101720", // Night Navy
        "#121A14", // Bunker Olive
        "#191420", // Dark Plum
        "#25282C"  // Steel Matte
    )

    fun wouldCreateCycle(
        folderId: String,
        candidateParentId: String?,
        allFolders: List<FolderEntity>
    ): Boolean {
        if (candidateParentId == null) return false
        if (candidateParentId == folderId) return true
        val folderMap = allFolders.associateBy { it.folderId }
        val visited = mutableSetOf(folderId)
        var cursor: String? = candidateParentId
        while (cursor != null) {
            if (!visited.add(cursor)) return true
            cursor = folderMap[cursor]?.parentFolderId
        }
        return false
    }
}
