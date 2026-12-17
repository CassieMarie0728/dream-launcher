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
import com.example.core.theme.GridConfig
import com.example.core.theme.ThemePreset
import com.example.core.theme.VoidBlackPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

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
            clockWidgetStyle = prefs[PreferencesKeys.CLOCK_WIDGET_STYLE] ?: "DIGITAL_TACTICAL"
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
        }
    }
}
