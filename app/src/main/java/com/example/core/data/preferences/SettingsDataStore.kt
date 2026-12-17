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
import com.example.core.security.VaultSecurity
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
            badgeColorHex = prefs[PreferencesKeys.BADGE_COLOR_HEX] ?: "#981518"
        )
    }

    val themePresetFlow: Flow<ThemePreset> = context.dataStore.data.map { prefs ->
        val presetId = prefs[PreferencesKeys.THEME_PRESET_ID] ?: VoidBlackPreset.id
        val basePreset = AllThemePresets.find { it.id == presetId } ?: VoidBlackPreset
        val layoutStyle = prefs[PreferencesKeys.SETTINGS_LAYOUT_STYLE] ?: basePreset.settingsLayoutStyle
        val texture = prefs[PreferencesKeys.TEXTURE_OVERLAY] ?: basePreset.textureOverlay
        basePreset.copy(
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
}
