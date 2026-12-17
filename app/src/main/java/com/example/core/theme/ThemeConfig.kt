package com.example.core.theme

enum class HomeGestureAction(val label: String) {
    NONE("None"),
    OPEN_DRAWER("Open App Drawer"),
    OPEN_DRAWER_SEARCH("Open Drawer Search"),
    OPEN_SHELF("Open Home Shelf"),
    OPEN_QUICK_MENU("Open Quick Menu"),
    OPEN_PAGE_MANAGER("Open Page Manager"),
    OPEN_SETTINGS("Open Settings"),
    TOGGLE_LAYOUT_LOCK("Toggle Layout Lock");

    companion object {
        fun fromName(name: String?): HomeGestureAction {
            return entries.find { it.name == name } ?: NONE
        }
    }
}

data class GridConfig(
    val columns: Int = 5,
    val rows: Int = 6,
    val horizontalPaddingDp: Float = 12f,
    val verticalPaddingDp: Float = 16f,
    val cellGapDp: Float = 6f,
    val iconSizeDp: Float = 52f,
    val labelSizeSp: Float = 11f,
    val showHomeLabels: Boolean = true,
    val showDock: Boolean = true,
    val clockWidgetStyle: String = "DIGITAL_TACTICAL", // DIGITAL_TACTICAL, TYPEWRITER, CYBER_NIXIE, NONE
    val drawerViewMode: String = "GRID", // GRID, LIST
    val drawerColumns: Int = 4, // 3..6
    val showDrawerLabels: Boolean = true,
    val showAlphaJumpRail: Boolean = true,
    val isLayoutLocked: Boolean = false,
    val reducedMotion: Boolean = false,
    val wallpaperDimAlpha: Float = 0f,
    val swipeUpGesture: String = HomeGestureAction.OPEN_DRAWER.name,
    val swipeDownGesture: String = HomeGestureAction.OPEN_SHELF.name,
    val doubleTapGesture: String = HomeGestureAction.OPEN_QUICK_MENU.name
)

data class ThemePreset(
    val id: String,
    val name: String,
    val bgHex: String,
    val surfaceHex: String,
    val accentHex: String,
    val textPrimaryHex: String,
    val textMutedHex: String,
    val textureOverlay: String, // "NONE", "GRUNGE_METAL", "STATIC_GRAIN", "BURNT_PAPER"
    val settingsLayoutStyle: String // "RAW_TERMINAL", "CARD_STACK", "MINIMAL_LIST"
)

// Default Cass Theme — dark, tactile, zero corporate sheen
val VoidBlackPreset = ThemePreset(
    id = "void_black",
    name = "Void Black / Blood Oath",
    bgHex = "#0B0F0F",
    surfaceHex = "#1A1C1E",
    accentHex = "#981518",
    textPrimaryHex = "#F5F5F5",
    textMutedHex = "#A8A9AD",
    textureOverlay = "GRUNGE_METAL",
    settingsLayoutStyle = "RAW_TERMINAL"
)

val GunmetalPreset = ThemePreset(
    id = "gunmetal_ash",
    name = "Gunmetal & Ash",
    bgHex = "#141517",
    surfaceHex = "#2A2B2E",
    accentHex = "#4E4B51",
    textPrimaryHex = "#F5F5F5",
    textMutedHex = "#A8A9AD",
    textureOverlay = "STATIC_GRAIN",
    settingsLayoutStyle = "CARD_STACK"
)

val CleanStealthPreset = ThemePreset(
    id = "clean_stealth",
    name = "Stealth Clean",
    bgHex = "#0F1115",
    surfaceHex = "#181B22",
    accentHex = "#A8A9AD",
    textPrimaryHex = "#F5F5F5",
    textMutedHex = "#7E828A",
    textureOverlay = "NONE",
    settingsLayoutStyle = "MINIMAL_LIST"
)

val AllThemePresets = listOf(VoidBlackPreset, GunmetalPreset, CleanStealthPreset)
