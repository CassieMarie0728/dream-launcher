package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import com.example.core.theme.FontPreset
import com.example.core.theme.ThemePreset
import com.example.core.theme.VoidBlackPreset

@Composable
fun BlackoutHomeTheme(
    preset: ThemePreset = VoidBlackPreset,
    fontPreset: FontPreset = FontPreset.SYSTEM,
    content: @Composable () -> Unit
) {
    val bgColor = parseHexColor(preset.bgHex, VoidBlack)
    val surfaceColor = parseHexColor(preset.surfaceHex, DarkTitaniumSurface)
    val accentColor = parseHexColor(preset.accentHex, BloodOathRed)
    val textPrimary = parseHexColor(preset.textPrimaryHex, GhostSkinWhite)
    val textMuted = parseHexColor(preset.textMutedHex, AftermathAsh)

    val colorScheme = darkColorScheme(
        primary = accentColor,
        onPrimary = GhostSkinWhite,
        primaryContainer = accentColor.copy(alpha = 0.25f),
        onPrimaryContainer = GhostSkinWhite,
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildBlackoutTypography(fontPreset),
        content = content
    )
}
