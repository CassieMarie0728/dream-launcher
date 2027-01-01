package com.example.core.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.theme.AllThemePresets
import com.example.core.theme.BadgePlacement
import com.example.core.theme.DrawerSortMode
import com.example.core.theme.FontPreset
import com.example.core.theme.GridConfig
import com.example.core.theme.HomeGestureAction
import com.example.core.theme.IconShapeMask
import com.example.core.theme.IconStyleTreatment
import com.example.core.theme.ThemePreset
import com.example.core.theme.VoidBlackPreset
import com.example.core.theme.WallpaperMode
import com.example.core.theme.NotificationBadgeMode
import com.example.core.mcp.McpConfigCodec
import com.example.core.mcp.McpServerConfig
import com.example.core.security.VaultSecurity
import com.example.core.vault.VaultRepoConfig
import com.example.ui.theme.normalizeHexColor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "blackout_launcher_settings")

class SettingsDataStore(private val context: Context) {

    private object PreferencesKeys {
        val THEME_PRESET_ID = stringPreferencesKey("theme_preset_id")
        val COLUMNS = intPreferencesKey("columns")
        val ROWS = intPreferencesKey("rows")
        val HORIZONTAL_PADDING_DP = floatPreferencesKey("horizontal_padding_dp")
        val VERTICAL_PADDING_DP = floatPreferencesKey("vertical_padding_dp")
        val CELL_GAP_DP = floatPreferencesKey("cell_gap_dp")
        val ICON_SIZE_DP = floatPreferencesKey("icon_size_dp")
        val LABEL_SIZE_SP = floatPreferencesKey("label_size_sp")
        val SHOW_HOME_LABELS = booleanPreferencesKey("show_home_labels")
        val SHOW_DOCK = booleanPreferencesKey("show_dock")
        val CLOCK_WIDGET_STYLE = stringPreferencesKey("clock_widget_style")
        val SETTINGS_LAYOUT_STYLE = stringPreferencesKey("settings_layout_style")
        val TEXTURE_OVERLAY = stringPreferencesKey("texture_overlay")
        val DRAWER_VIEW_MODE = stringPreferencesKey("drawer_view_mode")
        val DRAWER_COLUMNS = intPreferencesKey("drawer_columns")
        val SHOW_DRAWER_LABELS = booleanPreferencesKey("show_drawer_labels")
        val SHOW_ALPHA_JUMP_RAIL = booleanPreferencesKey("show_alpha_jump_rail")
        val IS_LAYOUT_LOCKED = booleanPreferencesKey("is_layout_locked")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val WALLPAPER_DIM_ALPHA = floatPreferencesKey("wallpaper_dim_alpha")
        val SWIPE_UP_GESTURE = stringPreferencesKey("swipe_up_gesture")
        val SWIPE_DOWN_GESTURE = stringPreferencesKey("swipe_down_gesture")
        val DOUBLE_TAP_GESTURE = stringPreferencesKey("double_tap_gesture")
        val FONT_PRESET = stringPreferencesKey("font_preset")
        val ICON_PACK_PACKAGE = stringPreferencesKey("icon_pack_package")
        val ICON_TREATMENT = stringPreferencesKey("icon_treatment")
        val ICON_SHAPE_MASK = stringPreferencesKey("icon_shape_mask")
        val WALLPAPER_MODE = stringPreferencesKey("wallpaper_mode")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val WALLPAPER_BLUR_DP = floatPreferencesKey("wallpaper_blur_dp")
        val WALLPAPER_GRAYSCALE = booleanPreferencesKey("wallpaper_grayscale")
        val WALLPAPER_VIGNETTE = floatPreferencesKey("wallpaper_vignette")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val VAULT_PIN_SALT = stringPreferencesKey("vault_pin_salt")
        val BADGE_MODE = stringPreferencesKey("badge_mode")
        val SHOW_DOCK_INBOX_BADGE = booleanPreferencesKey("show_dock_inbox_badge")
        val APP_ALERT_COUNTS_JSON = stringPreferencesKey("app_alert_counts_json")
        val DRAWER_SORT_MODE = stringPreferencesKey("drawer_sort_mode")
        val SHOW_PROFILE_BADGES = booleanPreferencesKey("show_profile_badges")
        val BADGE_PLACEMENT = stringPreferencesKey("badge_placement")
        val BADGE_COLOR_HEX = stringPreferencesKey("badge_color_hex")
        val TITLE_FONT_PRESET = stringPreferencesKey("title_font_preset")
        val LABEL_SHADOW_ENABLED = booleanPreferencesKey("label_shadow_enabled")
        val LABEL_COLOR_HEX = stringPreferencesKey("label_color_hex")
        val CUSTOM_BG_HEX = stringPreferencesKey("custom_bg_hex")
        val CUSTOM_SURFACE_HEX = stringPreferencesKey("custom_surface_hex")
        val CUSTOM_ACCENT_HEX = stringPreferencesKey("custom_accent_hex")
        val CUSTOM_TEXT_PRIMARY_HEX = stringPreferencesKey("custom_text_primary_hex")
        val CUSTOM_TEXT_MUTED_HEX = stringPreferencesKey("custom_text_muted_hex")
        val DOCK_SLOTS_PER_PAGE = intPreferencesKey("dock_slots_per_page")
        val SHOW_DOCK_LABELS = booleanPreferencesKey("show_dock_labels")
        val SHOW_DOCK_SEARCH_BAR = booleanPreferencesKey("show_dock_search_bar")
        val DOCK_SEARCH_POSITION = stringPreferencesKey("dock_search_position")
        val DOCK_HEIGHT_DP = floatPreferencesKey("dock_height_dp")
        val DOCK_BG_ALPHA = floatPreferencesKey("dock_bg_alpha")
        val DOCK_BG_COLOR_HEX = stringPreferencesKey("dock_bg_color_hex")
        val SHOW_DOCK_ACTION_BUTTONS = booleanPreferencesKey("show_dock_action_buttons")
        val RSS_FEEDS_RAW = stringPreferencesKey("rss_feeds_raw")
        val ENABLE_FREEFORM_ACTIONS = booleanPreferencesKey("enable_freeform_actions")
        val SWIPE_UP_APP_KEY = stringPreferencesKey("swipe_up_app_key")
        val SWIPE_DOWN_APP_KEY = stringPreferencesKey("swipe_down_app_key")
        val DOUBLE_TAP_APP_KEY = stringPreferencesKey("double_tap_app_key")
        val USE_12_HOUR_CLOCK = booleanPreferencesKey("use_12_hour_clock")
        val PAGE_TRANSITION_STYLE = stringPreferencesKey("page_transition_style")
        val AUTO_FOCUS_SEARCH_KEYBOARD = booleanPreferencesKey("auto_focus_search_keyboard")
        val CUSTOM_TITLE_FONT_PATH = stringPreferencesKey("custom_title_font_path")
        val CUSTOM_LABEL_FONT_PATH = stringPreferencesKey("custom_label_font_path")
        val WEATHER_CITY_LABEL = stringPreferencesKey("weather_city_label")
        val WEATHER_LAT = stringPreferencesKey("weather_lat")
        val WEATHER_LON = stringPreferencesKey("weather_lon")
        val WEATHER_USE_FAHRENHEIT = booleanPreferencesKey("weather_use_fahrenheit")
        val PAGE_MOODS_JSON = stringPreferencesKey("page_moods_json")
        val SHOW_DRAWER_FOLDER_TABS = booleanPreferencesKey("show_drawer_folder_tabs")
        val ENABLE_EDGE_PANELS = booleanPreferencesKey("enable_edge_panels")
        val ENABLE_AI_FEATURES = booleanPreferencesKey("enable_ai_features")
        val AI_PROVIDER_MODE = stringPreferencesKey("ai_provider_mode")
        val OPENROUTER_API_KEY = stringPreferencesKey("openrouter_api_key")
        val OPENROUTER_MODEL_ID = stringPreferencesKey("openrouter_model_id")
        val AI_PERSONALITY_PRESET = stringPreferencesKey("ai_personality_preset")
        val AI_CUSTOM_PERSONALITY = stringPreferencesKey("ai_custom_personality")
        val LABS_QUICK_NOTE_CAPTURE = booleanPreferencesKey("labs_quick_note_capture")
        val LABS_EXTRA_SEARCH_TOOLS = booleanPreferencesKey("labs_extra_search_tools")
        val LABS_DUST_RADAR_ENABLED = booleanPreferencesKey("labs_dust_radar_enabled")
        val LABS_DUST_RADAR_DAYS = intPreferencesKey("labs_dust_radar_days")
        val LABS_DUST_RADAR_AI_ENABLED = booleanPreferencesKey("labs_dust_radar_ai_enabled")
        val CODE_REPO_OWNER = stringPreferencesKey("code_repo_owner")
        val CODE_REPO_NAME = stringPreferencesKey("code_repo_name")
        val CODE_REPO_BRANCH = stringPreferencesKey("code_repo_branch")
        val CODE_REPO_AUTO_SYNC = booleanPreferencesKey("code_repo_auto_sync")
        val CODE_REPO_TOKEN_OVERRIDE = stringPreferencesKey("code_repo_token_override")
        val PROMPT_REPO_OWNER = stringPreferencesKey("prompt_repo_owner")
        val PROMPT_REPO_NAME = stringPreferencesKey("prompt_repo_name")
        val PROMPT_REPO_BRANCH = stringPreferencesKey("prompt_repo_branch")
        val PROMPT_REPO_AUTO_SYNC = booleanPreferencesKey("prompt_repo_auto_sync")
        val PROMPT_REPO_TOKEN_OVERRIDE = stringPreferencesKey("prompt_repo_token_override")
        val SHELF_REPO_OWNER = stringPreferencesKey("shelf_repo_owner")
        val SHELF_REPO_NAME = stringPreferencesKey("shelf_repo_name")
        val SHELF_REPO_BRANCH = stringPreferencesKey("shelf_repo_branch")
        val SHELF_REPO_AUTO_SYNC = booleanPreferencesKey("shelf_repo_auto_sync")
        val SHELF_REPO_TOKEN_OVERRIDE = stringPreferencesKey("shelf_repo_token_override")
        val MCP_SERVERS_JSON = stringPreferencesKey("mcp_servers_json")
    }

    val mcpServersFlow: Flow<List<McpServerConfig>> = context.dataStore.data.map { prefs ->
        McpConfigCodec.decodeList(prefs[PreferencesKeys.MCP_SERVERS_JSON])
    }

    val codeRepoConfigFlow: Flow<VaultRepoConfig> = context.dataStore.data.map { prefs ->
        VaultRepoConfig(
            owner = prefs[PreferencesKeys.CODE_REPO_OWNER] ?: "",
            repo = prefs[PreferencesKeys.CODE_REPO_NAME] ?: "",
            branch = prefs[PreferencesKeys.CODE_REPO_BRANCH]?.ifBlank { "main" } ?: "main",
            autoSync = prefs[PreferencesKeys.CODE_REPO_AUTO_SYNC] ?: true,
            tokenOverride = prefs[PreferencesKeys.CODE_REPO_TOKEN_OVERRIDE] ?: ""
        )
    }

    val promptRepoConfigFlow: Flow<VaultRepoConfig> = context.dataStore.data.map { prefs ->
        VaultRepoConfig(
            owner = prefs[PreferencesKeys.PROMPT_REPO_OWNER] ?: "",
            repo = prefs[PreferencesKeys.PROMPT_REPO_NAME] ?: "",
            branch = prefs[PreferencesKeys.PROMPT_REPO_BRANCH]?.ifBlank { "main" } ?: "main",
            autoSync = prefs[PreferencesKeys.PROMPT_REPO_AUTO_SYNC] ?: true,
            tokenOverride = prefs[PreferencesKeys.PROMPT_REPO_TOKEN_OVERRIDE] ?: ""
        )
    }

    val shelfRepoConfigFlow: Flow<VaultRepoConfig> = context.dataStore.data.map { prefs ->
        VaultRepoConfig(
            owner = prefs[PreferencesKeys.SHELF_REPO_OWNER] ?: "",
            repo = prefs[PreferencesKeys.SHELF_REPO_NAME] ?: "",
            branch = prefs[PreferencesKeys.SHELF_REPO_BRANCH]?.ifBlank { "main" } ?: "main",
            autoSync = prefs[PreferencesKeys.SHELF_REPO_AUTO_SYNC] ?: true,
            tokenOverride = prefs[PreferencesKeys.SHELF_REPO_TOKEN_OVERRIDE] ?: ""
        )
    }

    val appAlertCountsFlow: Flow<Map<String, Int>> = context.dataStore.data.map { prefs ->
        parseAlertCounts(prefs[PreferencesKeys.APP_ALERT_COUNTS_JSON])
    }

    val hasVaultPinFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        !prefs[PreferencesKeys.VAULT_PIN_HASH].isNullOrBlank() &&
            !prefs[PreferencesKeys.VAULT_PIN_SALT].isNullOrBlank()
    }

    val gridConfigFlow: Flow<GridConfig> = context.dataStore.data.map { prefs ->
        GridConfig(
            columns = prefs[PreferencesKeys.COLUMNS] ?: 5,
            rows = prefs[PreferencesKeys.ROWS] ?: 6,
            horizontalPaddingDp = prefs[PreferencesKeys.HORIZONTAL_PADDING_DP] ?: 12f,
            verticalPaddingDp = prefs[PreferencesKeys.VERTICAL_PADDING_DP] ?: 16f,
            cellGapDp = prefs[PreferencesKeys.CELL_GAP_DP] ?: 6f,
            iconSizeDp = prefs[PreferencesKeys.ICON_SIZE_DP] ?: 52f,
            labelSizeSp = prefs[PreferencesKeys.LABEL_SIZE_SP] ?: 11f,
            showHomeLabels = prefs[PreferencesKeys.SHOW_HOME_LABELS] ?: true,
            showDock = prefs[PreferencesKeys.SHOW_DOCK] ?: true,
            clockWidgetStyle = prefs[PreferencesKeys.CLOCK_WIDGET_STYLE] ?: "DIGITAL_TACTICAL",
            drawerViewMode = prefs[PreferencesKeys.DRAWER_VIEW_MODE] ?: "GRID",
            drawerColumns = prefs[PreferencesKeys.DRAWER_COLUMNS] ?: 4,
            showDrawerLabels = prefs[PreferencesKeys.SHOW_DRAWER_LABELS] ?: true,
            showAlphaJumpRail = prefs[PreferencesKeys.SHOW_ALPHA_JUMP_RAIL] ?: true,
            isLayoutLocked = prefs[PreferencesKeys.IS_LAYOUT_LOCKED] ?: false,
            reducedMotion = prefs[PreferencesKeys.REDUCED_MOTION] ?: false,
            wallpaperDimAlpha = prefs[PreferencesKeys.WALLPAPER_DIM_ALPHA] ?: 0f,
            swipeUpGesture = prefs[PreferencesKeys.SWIPE_UP_GESTURE] ?: HomeGestureAction.OPEN_DRAWER.name,
            swipeDownGesture = prefs[PreferencesKeys.SWIPE_DOWN_GESTURE] ?: HomeGestureAction.OPEN_SHELF.name,
            doubleTapGesture = prefs[PreferencesKeys.DOUBLE_TAP_GESTURE] ?: HomeGestureAction.OPEN_QUICK_MENU.name,
            fontPreset = prefs[PreferencesKeys.FONT_PRESET] ?: FontPreset.SYSTEM.name,
            iconPackPackage = prefs[PreferencesKeys.ICON_PACK_PACKAGE]?.takeIf { it.isNotBlank() },
            iconTreatment = prefs[PreferencesKeys.ICON_TREATMENT] ?: IconStyleTreatment.ORIGINAL.name,
            iconShapeMask = prefs[PreferencesKeys.ICON_SHAPE_MASK] ?: IconShapeMask.DEFAULT.name,
            wallpaperMode = prefs[PreferencesKeys.WALLPAPER_MODE] ?: WallpaperMode.SOLID.name,
            customWallpaperPath = prefs[PreferencesKeys.CUSTOM_WALLPAPER_PATH]?.takeIf { it.isNotBlank() },
            wallpaperBlurDp = prefs[PreferencesKeys.WALLPAPER_BLUR_DP] ?: 0f,
            wallpaperGrayscale = prefs[PreferencesKeys.WALLPAPER_GRAYSCALE] ?: false,
            wallpaperVignette = prefs[PreferencesKeys.WALLPAPER_VIGNETTE] ?: 0.25f,
            badgeMode = prefs[PreferencesKeys.BADGE_MODE] ?: NotificationBadgeMode.COUNT.name,
            showDockInboxBadge = prefs[PreferencesKeys.SHOW_DOCK_INBOX_BADGE] ?: true,
            drawerSortMode = prefs[PreferencesKeys.DRAWER_SORT_MODE] ?: DrawerSortMode.ALPHA.id,
            showProfileBadges = prefs[PreferencesKeys.SHOW_PROFILE_BADGES] ?: true,
            badgePlacement = prefs[PreferencesKeys.BADGE_PLACEMENT] ?: BadgePlacement.TOP_END.id,
            badgeColorHex = prefs[PreferencesKeys.BADGE_COLOR_HEX] ?: "#981518",
            titleFontPreset = prefs[PreferencesKeys.TITLE_FONT_PRESET] ?: (prefs[PreferencesKeys.FONT_PRESET] ?: FontPreset.SYSTEM.name),
            labelShadowEnabled = prefs[PreferencesKeys.LABEL_SHADOW_ENABLED] ?: true,
            labelColorHex = prefs[PreferencesKeys.LABEL_COLOR_HEX]?.takeIf { it.isNotBlank() },
            dockSlotsPerPage = (prefs[PreferencesKeys.DOCK_SLOTS_PER_PAGE] ?: 4).coerceIn(3, 6),
            showDockLabels = prefs[PreferencesKeys.SHOW_DOCK_LABELS] ?: false,
            showDockSearchBar = prefs[PreferencesKeys.SHOW_DOCK_SEARCH_BAR] ?: false,
            dockSearchPosition = prefs[PreferencesKeys.DOCK_SEARCH_POSITION] ?: "ABOVE",
            dockHeightDp = (prefs[PreferencesKeys.DOCK_HEIGHT_DP] ?: 72f).coerceIn(56f, 112f),
            dockBgAlpha = (prefs[PreferencesKeys.DOCK_BG_ALPHA] ?: 0.92f).coerceIn(0f, 1f),
            dockBgColorHex = prefs[PreferencesKeys.DOCK_BG_COLOR_HEX]?.takeIf { it.isNotBlank() },
            showDockActionButtons = prefs[PreferencesKeys.SHOW_DOCK_ACTION_BUTTONS] ?: true,
            rssFeedsRaw = prefs[PreferencesKeys.RSS_FEEDS_RAW] ?: "",
            enableFreeformActions = prefs[PreferencesKeys.ENABLE_FREEFORM_ACTIONS] ?: true,
            swipeUpAppKey = prefs[PreferencesKeys.SWIPE_UP_APP_KEY]?.takeIf { it.isNotBlank() },
            swipeDownAppKey = prefs[PreferencesKeys.SWIPE_DOWN_APP_KEY]?.takeIf { it.isNotBlank() },
            doubleTapAppKey = prefs[PreferencesKeys.DOUBLE_TAP_APP_KEY]?.takeIf { it.isNotBlank() },
            use12HourClock = prefs[PreferencesKeys.USE_12_HOUR_CLOCK] ?: false,
            pageTransitionStyle = prefs[PreferencesKeys.PAGE_TRANSITION_STYLE] ?: com.example.core.theme.HomePageTransition.SLIDE.id,
            autoFocusSearchKeyboard = prefs[PreferencesKeys.AUTO_FOCUS_SEARCH_KEYBOARD] ?: false,
            customTitleFontPath = prefs[PreferencesKeys.CUSTOM_TITLE_FONT_PATH]?.takeIf { it.isNotBlank() },
            customLabelFontPath = prefs[PreferencesKeys.CUSTOM_LABEL_FONT_PATH]?.takeIf { it.isNotBlank() },
            weatherCityLabel = prefs[PreferencesKeys.WEATHER_CITY_LABEL]?.takeIf { it.isNotBlank() },
            weatherLat = prefs[PreferencesKeys.WEATHER_LAT]?.toDoubleOrNull(),
            weatherLon = prefs[PreferencesKeys.WEATHER_LON]?.toDoubleOrNull(),
            weatherUseFahrenheit = prefs[PreferencesKeys.WEATHER_USE_FAHRENHEIT] ?: true,
            pageMoodsJson = prefs[PreferencesKeys.PAGE_MOODS_JSON] ?: "",
            showDrawerFolderTabs = prefs[PreferencesKeys.SHOW_DRAWER_FOLDER_TABS] ?: true,
            enableEdgePanels = prefs[PreferencesKeys.ENABLE_EDGE_PANELS] ?: true,
            enableAiFeatures = prefs[PreferencesKeys.ENABLE_AI_FEATURES] ?: true,
            aiProviderMode = prefs[PreferencesKeys.AI_PROVIDER_MODE] ?: "AUTO",
            openRouterApiKey = prefs[PreferencesKeys.OPENROUTER_API_KEY] ?: "",
            openRouterModelId = com.example.core.ai.OpenRouterClient.normalizeModelId(prefs[PreferencesKeys.OPENROUTER_MODEL_ID]),
            aiPersonalityPreset = prefs[PreferencesKeys.AI_PERSONALITY_PRESET] ?: "TACTICAL",
            aiCustomPersonality = prefs[PreferencesKeys.AI_CUSTOM_PERSONALITY] ?: "",
            labsQuickNoteCaptureEnabled = prefs[PreferencesKeys.LABS_QUICK_NOTE_CAPTURE] ?: true,
            labsExtraSearchToolsEnabled = prefs[PreferencesKeys.LABS_EXTRA_SEARCH_TOOLS] ?: true,
            labsDustRadarEnabled = prefs[PreferencesKeys.LABS_DUST_RADAR_ENABLED] ?: true,
            labsDustRadarDaysThreshold = (prefs[PreferencesKeys.LABS_DUST_RADAR_DAYS] ?: 30).coerceIn(7, 365),
            labsDustRadarAiEnabled = prefs[PreferencesKeys.LABS_DUST_RADAR_AI_ENABLED] ?: true
        )
    }

    val hasCustomPaletteFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        listOf(
            prefs[PreferencesKeys.CUSTOM_BG_HEX],
            prefs[PreferencesKeys.CUSTOM_SURFACE_HEX],
            prefs[PreferencesKeys.CUSTOM_ACCENT_HEX],
            prefs[PreferencesKeys.CUSTOM_TEXT_PRIMARY_HEX],
            prefs[PreferencesKeys.CUSTOM_TEXT_MUTED_HEX]
        ).any { !it.isNullOrBlank() }
    }

    val themePresetFlow: Flow<ThemePreset> = context.dataStore.data.map { prefs ->
        val presetId = prefs[PreferencesKeys.THEME_PRESET_ID] ?: VoidBlackPreset.id
        val basePreset = AllThemePresets.find { it.id == presetId } ?: VoidBlackPreset
        val layoutStyle = prefs[PreferencesKeys.SETTINGS_LAYOUT_STYLE] ?: basePreset.settingsLayoutStyle
        val texture = prefs[PreferencesKeys.TEXTURE_OVERLAY] ?: basePreset.textureOverlay
        basePreset.copy(
            bgHex = prefs[PreferencesKeys.CUSTOM_BG_HEX]?.takeIf { it.isNotBlank() } ?: basePreset.bgHex,
            surfaceHex = prefs[PreferencesKeys.CUSTOM_SURFACE_HEX]?.takeIf { it.isNotBlank() } ?: basePreset.surfaceHex,
            accentHex = prefs[PreferencesKeys.CUSTOM_ACCENT_HEX]?.takeIf { it.isNotBlank() } ?: basePreset.accentHex,
            textPrimaryHex = prefs[PreferencesKeys.CUSTOM_TEXT_PRIMARY_HEX]?.takeIf { it.isNotBlank() } ?: basePreset.textPrimaryHex,
            textMutedHex = prefs[PreferencesKeys.CUSTOM_TEXT_MUTED_HEX]?.takeIf { it.isNotBlank() } ?: basePreset.textMutedHex,
            settingsLayoutStyle = layoutStyle,
            textureOverlay = texture
        )
    }

    suspend fun updateThemePreset(presetId: String) {
        context.dataStore.edit { prefs ->
            prefs[PreferencesKeys.THEME_PRESET_ID] = presetId
            val found = AllThemePresets.find { it.id == presetId }
            if (found != null) {
                prefs[PreferencesKeys.SETTINGS_LAYOUT_STYLE] = found.settingsLayoutStyle
                prefs[PreferencesKeys.TEXTURE_OVERLAY] = found.textureOverlay
            }
            prefs.remove(PreferencesKeys.CUSTOM_BG_HEX)
            prefs.remove(PreferencesKeys.CUSTOM_SURFACE_HEX)
            prefs.remove(PreferencesKeys.CUSTOM_ACCENT_HEX)
            prefs.remove(PreferencesKeys.CUSTOM_TEXT_PRIMARY_HEX)
            prefs.remove(PreferencesKeys.CUSTOM_TEXT_MUTED_HEX)
        }
    }

    suspend fun setCustomPaletteOverrides(
        bgHex: String? = null,
        surfaceHex: String? = null,
        accentHex: String? = null,
        textPrimaryHex: String? = null,
        textMutedHex: String? = null
    ) {
        context.dataStore.edit { prefs ->
            fun applySlot(key: Preferences.Key<String>, raw: String?) {
                val normalized = normalizeHexColor(raw)
                if (normalized != null) {
                    prefs[key] = normalized
                } else {
                    prefs.remove(key)
                }
            }
            applySlot(PreferencesKeys.CUSTOM_BG_HEX, bgHex)
            applySlot(PreferencesKeys.CUSTOM_SURFACE_HEX, surfaceHex)
            applySlot(PreferencesKeys.CUSTOM_ACCENT_HEX, accentHex)
            applySlot(PreferencesKeys.CUSTOM_TEXT_PRIMARY_HEX, textPrimaryHex)
            applySlot(PreferencesKeys.CUSTOM_TEXT_MUTED_HEX, textMutedHex)
        }
    }

    suspend fun resetCustomThemeColors() {
        context.dataStore.edit { prefs ->
            prefs.remove(PreferencesKeys.CUSTOM_BG_HEX)
            prefs.remove(PreferencesKeys.CUSTOM_SURFACE_HEX)
            prefs.remove(PreferencesKeys.CUSTOM_ACCENT_HEX)
            prefs.remove(PreferencesKeys.CUSTOM_TEXT_PRIMARY_HEX)
            prefs.remove(PreferencesKeys.CUSTOM_TEXT_MUTED_HEX)
        }
    }

    suspend fun updateSettingsLayoutStyle(style: String) {
        context.dataStore.edit { prefs ->
            prefs[PreferencesKeys.SETTINGS_LAYOUT_STYLE] = style
        }
    }

    suspend fun updateTextureOverlay(texture: String) {
        context.dataStore.edit { prefs ->
            prefs[PreferencesKeys.TEXTURE_OVERLAY] = texture
        }
    }

    suspend fun updateClockStyle(style: String) {
        context.dataStore.edit { prefs ->
            prefs[PreferencesKeys.CLOCK_WIDGET_STYLE] = style
        }
    }

    suspend fun updateDrawerViewMode(mode: String) {
        context.dataStore.edit { prefs ->
            prefs[PreferencesKeys.DRAWER_VIEW_MODE] = mode
        }
    }

    suspend fun updateDrawerColumns(cols: Int) {
        context.dataStore.edit { prefs ->
            prefs[PreferencesKeys.DRAWER_COLUMNS] = cols.coerceIn(3, 6)
        }
    }

    suspend fun toggleLayoutLocked() {
        context.dataStore.edit { prefs ->
            val current = prefs[PreferencesKeys.IS_LAYOUT_LOCKED] ?: false
            prefs[PreferencesKeys.IS_LAYOUT_LOCKED] = !current
        }
    }

    suspend fun updateGridConfig(config: GridConfig) {
        context.dataStore.edit { prefs ->
            prefs[PreferencesKeys.COLUMNS] = config.columns
            prefs[PreferencesKeys.ROWS] = config.rows
            prefs[PreferencesKeys.HORIZONTAL_PADDING_DP] = config.horizontalPaddingDp
            prefs[PreferencesKeys.VERTICAL_PADDING_DP] = config.verticalPaddingDp
            prefs[PreferencesKeys.CELL_GAP_DP] = config.cellGapDp
            prefs[PreferencesKeys.ICON_SIZE_DP] = config.iconSizeDp
            prefs[PreferencesKeys.LABEL_SIZE_SP] = config.labelSizeSp
            prefs[PreferencesKeys.SHOW_HOME_LABELS] = config.showHomeLabels
            prefs[PreferencesKeys.SHOW_DOCK] = config.showDock
            prefs[PreferencesKeys.CLOCK_WIDGET_STYLE] = config.clockWidgetStyle
            prefs[PreferencesKeys.DRAWER_VIEW_MODE] = config.drawerViewMode
            prefs[PreferencesKeys.DRAWER_COLUMNS] = config.drawerColumns
            prefs[PreferencesKeys.SHOW_DRAWER_LABELS] = config.showDrawerLabels
            prefs[PreferencesKeys.SHOW_ALPHA_JUMP_RAIL] = config.showAlphaJumpRail
            prefs[PreferencesKeys.IS_LAYOUT_LOCKED] = config.isLayoutLocked
            prefs[PreferencesKeys.REDUCED_MOTION] = config.reducedMotion
            prefs[PreferencesKeys.WALLPAPER_DIM_ALPHA] = config.wallpaperDimAlpha
            prefs[PreferencesKeys.SWIPE_UP_GESTURE] = config.swipeUpGesture
            prefs[PreferencesKeys.SWIPE_DOWN_GESTURE] = config.swipeDownGesture
            prefs[PreferencesKeys.DOUBLE_TAP_GESTURE] = config.doubleTapGesture
            prefs[PreferencesKeys.FONT_PRESET] = config.fontPreset
            prefs[PreferencesKeys.ICON_PACK_PACKAGE] = config.iconPackPackage ?: ""
            prefs[PreferencesKeys.ICON_TREATMENT] = config.iconTreatment
            prefs[PreferencesKeys.ICON_SHAPE_MASK] = config.iconShapeMask
            prefs[PreferencesKeys.WALLPAPER_MODE] = config.wallpaperMode
            prefs[PreferencesKeys.CUSTOM_WALLPAPER_PATH] = config.customWallpaperPath ?: ""
            prefs[PreferencesKeys.WALLPAPER_BLUR_DP] = config.wallpaperBlurDp
            prefs[PreferencesKeys.WALLPAPER_GRAYSCALE] = config.wallpaperGrayscale
            prefs[PreferencesKeys.WALLPAPER_VIGNETTE] = config.wallpaperVignette
            prefs[PreferencesKeys.BADGE_MODE] = config.badgeMode
            prefs[PreferencesKeys.SHOW_DOCK_INBOX_BADGE] = config.showDockInboxBadge
            prefs[PreferencesKeys.DRAWER_SORT_MODE] = config.drawerSortMode
            prefs[PreferencesKeys.SHOW_PROFILE_BADGES] = config.showProfileBadges
            prefs[PreferencesKeys.BADGE_PLACEMENT] = config.badgePlacement
            prefs[PreferencesKeys.BADGE_COLOR_HEX] = config.badgeColorHex
            prefs[PreferencesKeys.TITLE_FONT_PRESET] = config.titleFontPreset
            prefs[PreferencesKeys.LABEL_SHADOW_ENABLED] = config.labelShadowEnabled
            prefs[PreferencesKeys.LABEL_COLOR_HEX] = normalizeHexColor(config.labelColorHex) ?: ""
            prefs[PreferencesKeys.DOCK_SLOTS_PER_PAGE] = config.dockSlotsPerPage.coerceIn(3, 6)
            prefs[PreferencesKeys.SHOW_DOCK_LABELS] = config.showDockLabels
            prefs[PreferencesKeys.SHOW_DOCK_SEARCH_BAR] = config.showDockSearchBar
            prefs[PreferencesKeys.DOCK_SEARCH_POSITION] = config.dockSearchPosition
            prefs[PreferencesKeys.DOCK_HEIGHT_DP] = config.dockHeightDp.coerceIn(56f, 112f)
            prefs[PreferencesKeys.DOCK_BG_ALPHA] = config.dockBgAlpha.coerceIn(0f, 1f)
            prefs[PreferencesKeys.DOCK_BG_COLOR_HEX] = normalizeHexColor(config.dockBgColorHex) ?: ""
            prefs[PreferencesKeys.SHOW_DOCK_ACTION_BUTTONS] = config.showDockActionButtons
            prefs[PreferencesKeys.RSS_FEEDS_RAW] = config.rssFeedsRaw
            prefs[PreferencesKeys.ENABLE_FREEFORM_ACTIONS] = config.enableFreeformActions
            prefs[PreferencesKeys.SWIPE_UP_APP_KEY] = config.swipeUpAppKey ?: ""
            prefs[PreferencesKeys.SWIPE_DOWN_APP_KEY] = config.swipeDownAppKey ?: ""
            prefs[PreferencesKeys.DOUBLE_TAP_APP_KEY] = config.doubleTapAppKey ?: ""
            prefs[PreferencesKeys.USE_12_HOUR_CLOCK] = config.use12HourClock
            prefs[PreferencesKeys.PAGE_TRANSITION_STYLE] = config.pageTransitionStyle
            prefs[PreferencesKeys.AUTO_FOCUS_SEARCH_KEYBOARD] = config.autoFocusSearchKeyboard
            prefs[PreferencesKeys.CUSTOM_TITLE_FONT_PATH] = config.customTitleFontPath ?: ""
            prefs[PreferencesKeys.CUSTOM_LABEL_FONT_PATH] = config.customLabelFontPath ?: ""
            prefs[PreferencesKeys.WEATHER_CITY_LABEL] = config.weatherCityLabel ?: ""
            prefs[PreferencesKeys.WEATHER_LAT] = config.weatherLat?.toString() ?: ""
            prefs[PreferencesKeys.WEATHER_LON] = config.weatherLon?.toString() ?: ""
            prefs[PreferencesKeys.WEATHER_USE_FAHRENHEIT] = config.weatherUseFahrenheit
            prefs[PreferencesKeys.PAGE_MOODS_JSON] = config.pageMoodsJson
            prefs[PreferencesKeys.SHOW_DRAWER_FOLDER_TABS] = config.showDrawerFolderTabs
            prefs[PreferencesKeys.ENABLE_EDGE_PANELS] = config.enableEdgePanels
            prefs[PreferencesKeys.ENABLE_AI_FEATURES] = config.enableAiFeatures
            prefs[PreferencesKeys.AI_PROVIDER_MODE] = config.aiProviderMode
            prefs[PreferencesKeys.OPENROUTER_API_KEY] = config.openRouterApiKey
            prefs[PreferencesKeys.OPENROUTER_MODEL_ID] = config.openRouterModelId
            prefs[PreferencesKeys.AI_PERSONALITY_PRESET] = config.aiPersonalityPreset
            prefs[PreferencesKeys.AI_CUSTOM_PERSONALITY] = config.aiCustomPersonality
            prefs[PreferencesKeys.LABS_QUICK_NOTE_CAPTURE] = config.labsQuickNoteCaptureEnabled
            prefs[PreferencesKeys.LABS_EXTRA_SEARCH_TOOLS] = config.labsExtraSearchToolsEnabled
            prefs[PreferencesKeys.LABS_DUST_RADAR_ENABLED] = config.labsDustRadarEnabled
            prefs[PreferencesKeys.LABS_DUST_RADAR_DAYS] = config.labsDustRadarDaysThreshold.coerceIn(7, 365)
            prefs[PreferencesKeys.LABS_DUST_RADAR_AI_ENABLED] = config.labsDustRadarAiEnabled
        }
    }

    suspend fun updateRssFeedsRaw(raw: String) {
        context.dataStore.edit { prefs ->
            prefs[PreferencesKeys.RSS_FEEDS_RAW] = raw.trim()
        }
    }

    suspend fun updateDrawerSortMode(mode: String) {
        context.dataStore.edit { prefs ->
            prefs[PreferencesKeys.DRAWER_SORT_MODE] = mode
        }
    }

    suspend fun incrementAppAlert(packageName: String) {
        if (packageName.isBlank()) return
        context.dataStore.edit { prefs ->
            val map = parseAlertCounts(prefs[PreferencesKeys.APP_ALERT_COUNTS_JSON]).toMutableMap()
            map[packageName] = (map[packageName] ?: 0) + 1
            prefs[PreferencesKeys.APP_ALERT_COUNTS_JSON] = encodeAlertCounts(map)
        }
    }

    suspend fun setAppAlert(packageName: String, count: Int) {
        if (packageName.isBlank()) return
        context.dataStore.edit { prefs ->
            val map = parseAlertCounts(prefs[PreferencesKeys.APP_ALERT_COUNTS_JSON]).toMutableMap()
            if (count <= 0) map.remove(packageName) else map[packageName] = count
            prefs[PreferencesKeys.APP_ALERT_COUNTS_JSON] = encodeAlertCounts(map)
        }
    }

    suspend fun clearAppAlert(packageName: String) {
        if (packageName.isBlank()) return
        context.dataStore.edit { prefs ->
            val map = parseAlertCounts(prefs[PreferencesKeys.APP_ALERT_COUNTS_JSON]).toMutableMap()
            if (map.remove(packageName) != null) {
                prefs[PreferencesKeys.APP_ALERT_COUNTS_JSON] = encodeAlertCounts(map)
            }
        }
    }

    suspend fun clearAllAppAlerts() {
        context.dataStore.edit { prefs ->
            prefs.remove(PreferencesKeys.APP_ALERT_COUNTS_JSON)
        }
    }

    private fun parseAlertCounts(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val json = JSONObject(raw)
            val result = mutableMapOf<String, Int>()
            val keys = json.keys()
            while (keys.hasNext()) {
                val pkg = keys.next()
                val count = json.optInt(pkg, 0)
                if (count > 0) result[pkg] = count
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun encodeAlertCounts(map: Map<String, Int>): String {
        val json = JSONObject()
        map.forEach { (pkg, count) ->
            if (count > 0) json.put(pkg, count)
        }
        return json.toString()
    }

    suspend fun setVaultPin(pin: String?) {
        context.dataStore.edit { prefs ->
            if (pin.isNullOrBlank()) {
                prefs.remove(PreferencesKeys.VAULT_PIN_HASH)
                prefs.remove(PreferencesKeys.VAULT_PIN_SALT)
            } else {
                val salt = VaultSecurity.generateSalt()
                val hash = VaultSecurity.hashPin(pin, salt)
                prefs[PreferencesKeys.VAULT_PIN_SALT] = salt
                prefs[PreferencesKeys.VAULT_PIN_HASH] = hash
            }
        }
    }

    suspend fun verifyVaultPin(pin: String): Boolean {
        val prefs = context.dataStore.data.first()
        val salt = prefs[PreferencesKeys.VAULT_PIN_SALT] ?: return true
        val expectedHash = prefs[PreferencesKeys.VAULT_PIN_HASH] ?: return true
        return VaultSecurity.verifyPin(pin, salt, expectedHash)
    }

    suspend fun updateCodeRepoConfig(config: VaultRepoConfig) {
        context.dataStore.edit { prefs ->
            prefs[PreferencesKeys.CODE_REPO_OWNER] = config.owner.trim()
            prefs[PreferencesKeys.CODE_REPO_NAME] = config.repo.trim()
            prefs[PreferencesKeys.CODE_REPO_BRANCH] = config.branch.trim().ifBlank { "main" }
            prefs[PreferencesKeys.CODE_REPO_AUTO_SYNC] = config.autoSync
            prefs[PreferencesKeys.CODE_REPO_TOKEN_OVERRIDE] = config.tokenOverride.trim()
        }
    }

    suspend fun updatePromptRepoConfig(config: VaultRepoConfig) {
        context.dataStore.edit { prefs ->
            prefs[PreferencesKeys.PROMPT_REPO_OWNER] = config.owner.trim()
            prefs[PreferencesKeys.PROMPT_REPO_NAME] = config.repo.trim()
            prefs[PreferencesKeys.PROMPT_REPO_BRANCH] = config.branch.trim().ifBlank { "main" }
            prefs[PreferencesKeys.PROMPT_REPO_AUTO_SYNC] = config.autoSync
            prefs[PreferencesKeys.PROMPT_REPO_TOKEN_OVERRIDE] = config.tokenOverride.trim()
        }
    }

    suspend fun updateShelfRepoConfig(config: VaultRepoConfig) {
        context.dataStore.edit { prefs ->
            prefs[PreferencesKeys.SHELF_REPO_OWNER] = config.owner.trim()
            prefs[PreferencesKeys.SHELF_REPO_NAME] = config.repo.trim()
            prefs[PreferencesKeys.SHELF_REPO_BRANCH] = config.branch.trim().ifBlank { "main" }
            prefs[PreferencesKeys.SHELF_REPO_AUTO_SYNC] = config.autoSync
            prefs[PreferencesKeys.SHELF_REPO_TOKEN_OVERRIDE] = config.tokenOverride.trim()
        }
    }

    suspend fun updateMcpServers(servers: List<McpServerConfig>) {
        context.dataStore.edit { prefs ->
            prefs[PreferencesKeys.MCP_SERVERS_JSON] = McpConfigCodec.encodeList(servers)
        }
    }
}
