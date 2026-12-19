package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.font.FontFamily
import com.example.core.theme.CustomFontStorage
import com.example.core.theme.FontPreset
import com.example.core.theme.ThemePreset
import com.example.core.theme.VoidBlackPreset

@Immutable
data class BlackoutVisualStyle(
    val bgColor: Color = VoidBlack,
    val surfaceColor: Color = DarkTitaniumSurface,
    val accentColor: Color = BloodOathRed,
    val textPrimaryColor: Color = GhostSkinWhite,
    val textMutedColor: Color = AftermathAsh,
    val labelColor: Color = GhostSkinWhite,
    val labelShadowEnabled: Boolean = true,
    val titleFontFamily: FontFamily = FontFamily.Default,
    val labelFontFamily: FontFamily = FontFamily.Default
) {
    val labelShadow: Shadow?
        get() = if (labelShadowEnabled) {
            Shadow(
                color = Color.Black.copy(alpha = 0.88f),
                offset = Offset(1.2f, 2f),
                blurRadius = 4f
            )
        } else null
}

val LocalBlackoutStyle = staticCompositionLocalOf { BlackoutVisualStyle() }

@Composable
fun BlackoutHomeTheme(
    preset: ThemePreset = VoidBlackPreset,
    titleFontPreset: FontPreset = FontPreset.SYSTEM,
    fontPreset: FontPreset = FontPreset.SYSTEM,
    customTitleFontPath: String? = null,
    customLabelFontPath: String? = null,
    labelColorHex: String? = null,
    labelShadowEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val bgColor = parseHexColor(preset.bgHex, VoidBlack)
    val surfaceColor = parseHexColor(preset.surfaceHex, DarkTitaniumSurface)
    val accentColor = parseHexColor(preset.accentHex, BloodOathRed)
    val textPrimary = parseHexColor(preset.textPrimaryHex, GhostSkinWhite)
    val textMuted = parseHexColor(preset.textMutedHex, AftermathAsh)
    val resolvedLabelColor = labelColorHex?.let { parseHexColor(it, textPrimary) } ?: textPrimary
    val onAccent = if ((0.299f * accentColor.red + 0.587f * accentColor.green + 0.114f * accentColor.blue) > 0.72f) {
        Color.Black
    } else {
        GhostSkinWhite
    }

    val colorScheme = darkColorScheme(
        primary = accentColor,
        onPrimary = onAccent,
        primaryContainer = accentColor.copy(alpha = 0.25f),
        onPrimaryContainer = textPrimary,
        secondary = GunmetalGray,
        onSecondary = GhostSkinWhite,
        background = bgColor,
        onBackground = textPrimary,
        surface = surfaceColor,
        onSurface = textPrimary,
        surfaceVariant = surfaceColor.copy(alpha = 0.8f),
        onSurfaceVariant = textMuted,
        outline = GunmetalGray,
        outlineVariant = GunmetalGray.copy(alpha = 0.5f)
    )

    val customTitleFamily = remember(customTitleFontPath) {
        CustomFontStorage.loadCustomFontFamily(customTitleFontPath)
    }
    val customLabelFamily = remember(customLabelFontPath) {
        CustomFontStorage.loadCustomFontFamily(customLabelFontPath)
    }
    val resolvedTitleFamily = customTitleFamily ?: fontFamilyForPreset(titleFontPreset)
    val resolvedLabelFamily = customLabelFamily ?: fontFamilyForPreset(fontPreset)

    val visualStyle = BlackoutVisualStyle(
        bgColor = bgColor,
        surfaceColor = surfaceColor,
        accentColor = accentColor,
        textPrimaryColor = textPrimary,
        textMutedColor = textMuted,
        labelColor = resolvedLabelColor,
        labelShadowEnabled = labelShadowEnabled,
        titleFontFamily = resolvedTitleFamily,
        labelFontFamily = resolvedLabelFamily
    )

    CompositionLocalProvider(LocalBlackoutStyle provides visualStyle) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildBlackoutTypography(
                titlePreset = titleFontPreset,
                labelPreset = fontPreset,
                customTitleFamily = customTitleFamily,
                customLabelFamily = customLabelFamily
            ),
            content = content
        )
    }
}
