package com.example.core.theme

enum class HomeGestureAction(val label: String) {
    NONE("None"),
    OPEN_DRAWER("Open App Drawer"),
    OPEN_DRAWER_SEARCH("Open Drawer Search"),
    OPEN_SHELF("Open Home Shelf"),
    OPEN_QUICK_MENU("Open Quick Menu"),
    OPEN_PAGE_MANAGER("Open Page Manager"),
    OPEN_SETTINGS("Open Settings"),
    OPEN_HIDDEN_VAULT("Open Hidden Vault"),
    TOGGLE_LAYOUT_LOCK("Toggle Layout Lock"),
    EXPAND_NOTIFICATIONS("Expand Notification Shade"),
    TOGGLE_FLASHLIGHT("Toggle Flashlight"),
    LAUNCH_APP("Launch Assigned App");

    companion object {
        fun fromName(name: String?): HomeGestureAction {
            return entries.find { it.name == name } ?: NONE
        }
    }
}

enum class FontPreset(val label: String, val subtitle: String) {
    SYSTEM("System Default", "Clean Android sans-serif"),
    SPACE_GROTESK("Space Grotesk", "Sharp geometric tactical UI"),
    JETBRAINS_MONO("JetBrains Mono", "Terminal HUD monospace"),
    OSWALD("Oswald Condensed", "Heavy editorial impact"),
    RAJDHANI("Rajdhani HUD", "Angular cybernetic readout");

    companion object {
        fun fromName(name: String?): FontPreset = entries.find { it.name == name } ?: SYSTEM
    }
}

enum class IconStyleTreatment(val label: String, val subtitle: String) {
    ORIGINAL("Original / Pack", "Full color or active icon pack"),
    MONOCHROME_ASH("Monochrome Ash", "Desaturated tactical grayscale"),
    BLOOD_OATH_DUOTONE("Blood Oath Duotone", "Crimson & Obsidian duotone tint"),
    OBSIDIAN_BADGE("Obsidian Frame", "Dark encased stealth tile");

    companion object {
        fun fromName(name: String?): IconStyleTreatment = entries.find { it.name == name } ?: ORIGINAL
    }
}

enum class IconShapeMask(val label: String) {
    DEFAULT("Default"),
    CIRCLE("Circle"),
    FLOWER("Flower"),
    HEX("Hexagon"),
    PEBBLE("Pebble"),
    SQUARE("Square"),
    SQUARE_TAPERED("Square (tapered)"),
    SQUIRCLE("Squircle"),
    TEARDROP("Teardrop"),
    TOUCHWIZ("TouchWiz"),
    VESSEL("Vessel"),
    CUT_CORNER("Cut Corner");

    companion object {
        val suggestionOrder: List<IconShapeMask> = listOf(
            DEFAULT,
            CIRCLE,
            FLOWER,
            HEX,
            PEBBLE,
            SQUARE,
            SQUARE_TAPERED,
            SQUIRCLE,
            TEARDROP,
            TOUCHWIZ,
            VESSEL
        )

        fun fromName(name: String?): IconShapeMask = entries.find { it.name == name } ?: DEFAULT
    }
}

enum class WallpaperMode(val label: String, val subtitle: String) {
    SOLID("Theme Solid (OLED)", "Pure preset backdrop for battery & stealth"),
    SYSTEM("System / Live Wallpaper", "Android wallpaper behind scrim"),
    CUSTOM("Custom Image", "Pick from gallery with blur & effects");

    companion object {
        fun fromName(name: String?): WallpaperMode = entries.find { it.name == name } ?: SOLID
    }
}

enum class NotificationBadgeMode(val label: String, val subtitle: String) {
    OFF("Off", "Hide all numeric and dot badges"),
    DOT("Tactical Dot", "Minimal crimson dot on flagged apps, folders & dock"),
    COUNT("Count & Status", "Show unread counts, inbox backlog & folder alerts");

    companion object {
        fun fromName(name: String?): NotificationBadgeMode = entries.find { it.name == name } ?: COUNT
    }
}

enum class DrawerSortMode(val id: String, val label: String) {
    ALPHA("ALPHA", "A–Z"),
    MOST_USED("MOST_USED", "Most Used"),
    RECENT("RECENT", "Recent");

    companion object {
        fun fromId(id: String?): DrawerSortMode =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: ALPHA
    }
}

enum class BadgePlacement(val id: String, val label: String) {
    TOP_END("TOP_END", "Top Right"),
    TOP_START("TOP_START", "Top Left"),
    BOTTOM_END("BOTTOM_END", "Bottom Right"),
    BOTTOM_START("BOTTOM_START", "Bottom Left");

    companion object {
        fun fromId(id: String?): BadgePlacement =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: TOP_END
    }
}

enum class DashboardCardType(
    val itemType: String,
    val title: String,
    val subtitle: String,
    val defaultRowSpan: Int,
    val defaultColSpan: Int
) {
    TELEMETRY(
        itemType = "DASHBOARD_TELEMETRY",
        title = "System Telemetry Card",
        subtitle = "Live Battery, RAM, Storage & Link readout (5×2)",
        defaultRowSpan = 2,
        defaultColSpan = 5
    ),
    EVICTION(
        itemType = "DASHBOARD_EVICTION",
        title = "Eviction & Vault HUD Card",
        subtitle = "Live Unsorted Inbox backlog, sorted progress & Vault trigger (5×2)",
        defaultRowSpan = 2,
        defaultColSpan = 5
    ),
    SHELF(
        itemType = "DASHBOARD_SHELF",
        title = "Home Shelf Feed Card",
        subtitle = "Pinned notes, URLs & quick Shelf capture on Home (5×2)",
        defaultRowSpan = 2,
        defaultColSpan = 5
    ),
    RSS(
        itemType = "DASHBOARD_RSS",
        title = "RSS / Atom News Card",
        subtitle = "Live headlines from your custom RSS & Atom feeds (5×2)",
        defaultRowSpan = 2,
        defaultColSpan = 5
    ),
    MEDIA(
        itemType = "DASHBOARD_MEDIA",
        title = "Media & Audio Deck Card",
        subtitle = "Play/Pause, Skip, Audio Route & Stream Volume controls (5×2)",
        defaultRowSpan = 2,
        defaultColSpan = 5
    ),
    CONTROLS(
        itemType = "DASHBOARD_CONTROLS",
        title = "Hardware Switchboard Card",
        subtitle = "Flashlight, Ringer, Shade, Grid Lock & Quick OS Panels (5×2)",
        defaultRowSpan = 2,
        defaultColSpan = 5
    ),
    FOCUS(
        itemType = "DASHBOARD_FOCUS",
        title = "Chaos Focus Timer Card",
        subtitle = "Live persistent 5m / 15m / 25m / 45m sprint timer on Home (5×2)",
        defaultRowSpan = 2,
        defaultColSpan = 5
    ),
    FREQUENT(
        itemType = "DASHBOARD_FREQUENT",
        title = "Top Chaos Rotation Card",
        subtitle = "Auto-ranked Top 5 most-launched apps with launch counters (5×2)",
        defaultRowSpan = 2,
        defaultColSpan = 5
    ),
    CALENDAR(
        itemType = "DASHBOARD_CALENDAR",
        title = "Calendar Agenda Card",
        subtitle = "Next upcoming events from your Android Calendar (5×2)",
        defaultRowSpan = 2,
        defaultColSpan = 5
    ),
    WEATHER(
        itemType = "DASHBOARD_WEATHER",
        title = "Local Weather Card",
        subtitle = "Free Open-Meteo weather by city search — no GPS required (5×2)",
        defaultRowSpan = 2,
        defaultColSpan = 5
    );

    companion object {
        fun fromItemType(itemType: String?): DashboardCardType? =
            entries.find { it.itemType == itemType }
    }
}

enum class ClockStyle(val id: String, val label: String) {
    DIGITAL_TACTICAL("DIGITAL_TACTICAL", "Digital"),
    TYPEWRITER("TYPEWRITER", "Typewriter"),
    CYBER_NIXIE("CYBER_NIXIE", "Nixie"),
    MINIMAL_ZEN("MINIMAL_ZEN", "Minimal"),
    ANALOG_RADAR("ANALOG_RADAR", "Analog Radar"),
    BINARY_MATRIX("BINARY_MATRIX", "Binary HUD");

    companion object {
        fun fromId(id: String?): ClockStyle =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: DIGITAL_TACTICAL
    }
}

enum class HomePageTransition(val id: String, val label: String) {
    SLIDE("SLIDE", "Slide"),
    DEPTH_FADE("DEPTH_FADE", "Depth Fade"),
    CUBE_TILT("CUBE_TILT", "Cube Tilt"),
    STACK_ZOOM("STACK_ZOOM", "Stack Zoom");

    companion object {
        fun fromId(id: String?): HomePageTransition =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: SLIDE
    }
}

enum class PageIndicatorStyle(val id: String, val label: String) {
    DOTS("DOTS", "Dots"),
    NAMED_PILL("NAMED_PILL", "Named Pill"),
    SCRUB_BAR("SCRUB_BAR", "Scrub Bar");

    companion object {
        fun fromId(id: String?): PageIndicatorStyle =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: DOTS
    }
}

data class PageMood(
    val accentHex: String? = null,
    val dimAlpha: Float? = null,
    val moodTitle: String? = null,
    val labelVibe: String? = null, // DEFAULT, MONO, CAPS, SUBTLE, HIDDEN
    val iconVibe: String? = null,  // DEFAULT, MUTED, TACTICAL_FRAME, ACCENT_GLOW
    val summary: String? = null,
    val enableWidgetStacks: Boolean = false,
    val pageIndicatorStyle: String? = null // DOTS, NAMED_PILL, SCRUB_BAR
)

fun encodePageMoods(map: Map<String, PageMood>): String {
    val root = org.json.JSONObject()
    map.forEach { (pageId, mood) ->
        val normalizedIndicator = mood.pageIndicatorStyle?.takeIf {
            it.isNotBlank() && !it.equals(PageIndicatorStyle.DOTS.id, ignoreCase = true)
        }?.uppercase()
        val hasAny = !mood.accentHex.isNullOrBlank() ||
            mood.dimAlpha != null ||
            !mood.moodTitle.isNullOrBlank() ||
            (!mood.labelVibe.isNullOrBlank() && mood.labelVibe != "DEFAULT") ||
            (!mood.iconVibe.isNullOrBlank() && mood.iconVibe != "DEFAULT") ||
            !mood.summary.isNullOrBlank() ||
            mood.enableWidgetStacks ||
            normalizedIndicator != null
        if (hasAny) {
            val obj = org.json.JSONObject()
            if (!mood.accentHex.isNullOrBlank()) obj.put("accentHex", mood.accentHex)
            if (mood.dimAlpha != null) obj.put("dimAlpha", mood.dimAlpha.coerceIn(0f, 0.85f).toDouble())
            if (!mood.moodTitle.isNullOrBlank()) obj.put("moodTitle", mood.moodTitle)
            if (!mood.labelVibe.isNullOrBlank() && mood.labelVibe != "DEFAULT") obj.put("labelVibe", mood.labelVibe)
            if (!mood.iconVibe.isNullOrBlank() && mood.iconVibe != "DEFAULT") obj.put("iconVibe", mood.iconVibe)
            if (!mood.summary.isNullOrBlank()) obj.put("summary", mood.summary)
            if (mood.enableWidgetStacks) obj.put("enableWidgetStacks", true)
            if (normalizedIndicator != null) obj.put("pageIndicatorStyle", normalizedIndicator)
            root.put(pageId, obj)
        }
    }
    return root.toString()
}

fun decodePageMoods(raw: String?): Map<String, PageMood> {
    if (raw.isNullOrBlank()) return emptyMap()
    return runCatching {
        val root = org.json.JSONObject(raw)
        val out = mutableMapOf<String, PageMood>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val id = keys.next()
            val obj = root.optJSONObject(id) ?: continue
            val accent = obj.optString("accentHex").takeIf { it.isNotBlank() && it != "null" }
            val dim = if (obj.has("dimAlpha") && !obj.isNull("dimAlpha")) {
                obj.optDouble("dimAlpha").toFloat().takeIf { !it.isNaN() }?.coerceIn(0f, 0.85f)
            } else null
            val moodTitle = obj.optString("moodTitle").takeIf { it.isNotBlank() && it != "null" }
            val labelVibe = obj.optString("labelVibe").takeIf { it.isNotBlank() && it != "null" }
            val iconVibe = obj.optString("iconVibe").takeIf { it.isNotBlank() && it != "null" }
            val summary = obj.optString("summary").takeIf { it.isNotBlank() && it != "null" }
            val enableStacks = obj.optBoolean("enableWidgetStacks", false)
            val indicatorStyle = obj.optString("pageIndicatorStyle")
                .takeIf { it.isNotBlank() && it != "null" }
                ?.let { PageIndicatorStyle.fromId(it).id }
                ?.takeIf { it != PageIndicatorStyle.DOTS.id }
            if (
                accent != null ||
                dim != null ||
                moodTitle != null ||
                labelVibe != null ||
                iconVibe != null ||
                summary != null ||
                enableStacks ||
                indicatorStyle != null
            ) {
                out[id] = PageMood(
                    accentHex = accent,
                    dimAlpha = dim,
                    moodTitle = moodTitle,
                    labelVibe = labelVibe,
                    iconVibe = iconVibe,
                    summary = summary,
                    enableWidgetStacks = enableStacks,
                    pageIndicatorStyle = indicatorStyle
                )
            }
        }
        out
    }.getOrDefault(emptyMap())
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
    val doubleTapGesture: String = HomeGestureAction.OPEN_QUICK_MENU.name,
    val fontPreset: String = FontPreset.SYSTEM.name,
    val iconPackPackage: String? = null,
    val iconTreatment: String = IconStyleTreatment.ORIGINAL.name,
    val iconShapeMask: String = IconShapeMask.DEFAULT.name,
    val wallpaperMode: String = WallpaperMode.SOLID.name,
    val customWallpaperPath: String? = null,
    val wallpaperBlurDp: Float = 0f,
    val wallpaperGrayscale: Boolean = false,
    val wallpaperVignette: Float = 0.25f,
    val badgeMode: String = NotificationBadgeMode.COUNT.name,
    val showDockInboxBadge: Boolean = true,
    val drawerSortMode: String = DrawerSortMode.ALPHA.id,
    val showProfileBadges: Boolean = true,
    val badgePlacement: String = BadgePlacement.TOP_END.id,
    val badgeColorHex: String = "#981518",
    val titleFontPreset: String = FontPreset.SYSTEM.name,
    val labelShadowEnabled: Boolean = true,
    val labelColorHex: String? = null,
    val dockSlotsPerPage: Int = 4,
    val showDockLabels: Boolean = false,
    val showDockSearchBar: Boolean = false,
    val dockSearchPosition: String = "ABOVE", // ABOVE, BELOW
    val dockHeightDp: Float = 72f,
    val dockBgAlpha: Float = 0.92f,
    val dockBgColorHex: String? = null,
    val showDockActionButtons: Boolean = true,
    val rssFeedsRaw: String = "",
    val enableFreeformActions: Boolean = true,
    val swipeUpAppKey: String? = null,
    val swipeDownAppKey: String? = null,
    val doubleTapAppKey: String? = null,
    val use12HourClock: Boolean = false,
    val pageTransitionStyle: String = HomePageTransition.SLIDE.id,
    val autoFocusSearchKeyboard: Boolean = false,
    val customTitleFontPath: String? = null,
    val customLabelFontPath: String? = null,
    val weatherCityLabel: String? = null,
    val weatherLat: Double? = null,
    val weatherLon: Double? = null,
    val weatherUseFahrenheit: Boolean = true,
    val pageMoodsJson: String = "",
    val showDrawerFolderTabs: Boolean = true,
    val enableEdgePanels: Boolean = true,
    val enableAiFeatures: Boolean = true,
    val aiProviderMode: String = "AUTO", // AUTO, GEMINI_ONLY, OPENROUTER_ONLY
    val openRouterApiKey: String = "",
    val openRouterModelId: String = "openrouter/free",
    val aiPersonalityPreset: String = "TACTICAL",
    val aiCustomPersonality: String = "",
    val labsQuickNoteCaptureEnabled: Boolean = true,
    val labsExtraSearchToolsEnabled: Boolean = true,
    val labsDustRadarEnabled: Boolean = true,
    val labsDustRadarDaysThreshold: Int = 30,
    val labsDustRadarAiEnabled: Boolean = true
)

enum class SettingsLayoutStyle(val id: String, val label: String) {
    RAW_TERMINAL("RAW_TERMINAL", "Terminal"),
    CARD_STACK("CARD_STACK", "Card Stack"),
    MINIMAL_LIST("MINIMAL_LIST", "Minimal"),
    SIDEBAR("SIDEBAR", "Sidebar");

    companion object {
        fun fromId(id: String?): SettingsLayoutStyle =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: RAW_TERMINAL
    }
}

data class ThemePreset(
    val id: String,
    val name: String,
    val bgHex: String,
    val surfaceHex: String,
    val accentHex: String,
    val textPrimaryHex: String,
    val textMutedHex: String,
    val textureOverlay: String, // "NONE", "GRUNGE_METAL", "STATIC_GRAIN", "BURNT_PAPER"
    val settingsLayoutStyle: String // "RAW_TERMINAL", "CARD_STACK", "MINIMAL_LIST", "SIDEBAR"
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

val AmberTerminalPreset = ThemePreset(
    id = "amber_terminal",
    name = "Amber Terminal",
    bgHex = "#0A0906",
    surfaceHex = "#18150F",
    accentHex = "#FFB300",
    textPrimaryHex = "#FFF3D6",
    textMutedHex = "#A8946E",
    textureOverlay = "STATIC_GRAIN",
    settingsLayoutStyle = "RAW_TERMINAL"
)

val ScorchedParchmentPreset = ThemePreset(
    id = "scorched_parchment",
    name = "Scorched Manuscript",
    bgHex = "#130D0A",
    surfaceHex = "#241914",
    accentHex = "#E86A33",
    textPrimaryHex = "#F2E5D5",
    textMutedHex = "#A89282",
    textureOverlay = "BURNT_PAPER",
    settingsLayoutStyle = "SIDEBAR"
)

val AllThemePresets = listOf(
    VoidBlackPreset,
    GunmetalPreset,
    CleanStealthPreset,
    AmberTerminalPreset,
    ScorchedParchmentPreset
)
