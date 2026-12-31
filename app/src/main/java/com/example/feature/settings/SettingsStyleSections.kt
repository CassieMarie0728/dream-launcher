package com.example.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.icons.InstalledIconPack
import com.example.core.theme.AllThemePresets
import com.example.core.theme.CustomFontStorage
import com.example.core.theme.FontPreset
import com.example.core.theme.GridConfig
import com.example.core.theme.IconShapeMask
import com.example.core.theme.IconStyleTreatment
import com.example.core.theme.SettingsLayoutStyle
import com.example.core.theme.ThemePreset
import com.example.core.theme.WallpaperMode
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import com.example.ui.theme.fontFamilyForPreset
import com.example.ui.theme.parseHexColor

@Composable
internal fun SettingsAppearanceSection(
    currentTheme: ThemePreset,
    hasCustomPalette: Boolean,
    layoutStyle: String,
    onUpdateLayoutStyle: (String) -> Unit,
    onUpdateTheme: (String) -> Unit,
    onSetCustomPaletteOverrides: (String?, String?, String?, String?, String?) -> Unit,
    onResetCustomThemeColors: () -> Unit
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val isTerminal = layoutStyle == "RAW_TERMINAL"

    SectionHeader(title = "SETTINGS UI LAYOUT PRESET", isTerminal = isTerminal)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        SettingsLayoutStyle.entries.forEach { preset ->
            val isSelected = layoutStyle == preset.id
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(CutCornerShape(6.dp))
                    .background(if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.3f) else blackoutStyle.surfaceColor)
                    .border(1.dp, if (isSelected) blackoutStyle.accentColor else GunmetalGray, CutCornerShape(6.dp))
                    .clickable { onUpdateLayoutStyle(preset.id) }
                    .padding(vertical = 10.dp, horizontal = 4.dp)
                    .testTag("layout_preset_${preset.id}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = preset.label,
                    color = if (isSelected) blackoutStyle.textPrimaryColor else blackoutStyle.textMutedColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(18.dp))

    SectionHeader(title = "TACTICAL THEME PRESET", isTerminal = isTerminal)
    AllThemePresets.forEach { preset ->
        val isSelected = currentTheme.id == preset.id
        SettingsCard(isSelected = isSelected, layoutStyle = layoutStyle) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onUpdateTheme(preset.id) }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CutCornerShape(4.dp))
                            .background(parseHexColor(preset.accentHex))
                            .border(1.dp, blackoutStyle.textPrimaryColor, CutCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = preset.name,
                            color = blackoutStyle.textPrimaryColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = if (isTerminal) FontFamily.Monospace else FontFamily.Default
                        )
                        Text(
                            text = "Base: ${preset.bgHex} • Accent: ${preset.accentHex}",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 10.sp
                        )
                    }
                }
                if (isSelected) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = blackoutStyle.accentColor)
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }

    Spacer(modifier = Modifier.height(12.dp))
    CustomPaletteEditorCard(
        currentTheme = currentTheme,
        hasCustomPalette = hasCustomPalette,
        layoutStyle = layoutStyle,
        onApplyPalette = onSetCustomPaletteOverrides,
        onResetPalette = onResetCustomThemeColors
    )
}

@Composable
internal fun SettingsTypographySection(
    grid: GridConfig,
    layoutStyle: String,
    onUpdateGrid: (GridConfig) -> Unit,
    onImportCustomFont: (slot: String) -> Unit = {},
    onClearCustomFont: (slot: String) -> Unit = {}
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val isTerminal = layoutStyle == "RAW_TERMINAL"
    var activeFontSlot by remember { mutableStateOf("TITLE") }

    SectionHeader(title = "DUAL FONTS & LABEL STYLING", isTerminal = isTerminal)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(
            "TITLE" to "Title / Clock Font",
            "LABEL" to "App / Folder Labels"
        ).forEach { (slot, label) ->
            val isSelected = activeFontSlot == slot
            val customName = CustomFontStorage.displayFontName(
                if (slot == "TITLE") grid.customTitleFontPath else grid.customLabelFontPath
            )
            val activeName = customName ?: if (slot == "TITLE") {
                FontPreset.fromName(grid.titleFontPreset).label
            } else {
                FontPreset.fromName(grid.fontPreset).label
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(CutCornerShape(6.dp))
                    .background(if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.25f) else blackoutStyle.surfaceColor)
                    .border(1.dp, if (isSelected) blackoutStyle.accentColor else GunmetalGray, CutCornerShape(6.dp))
                    .clickable { activeFontSlot = slot }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("font_slot_${slot.lowercase()}"),
                horizontalAlignment = Alignment.Start
            ) {
                Text(label, color = blackoutStyle.textMutedColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text(activeName, color = blackoutStyle.textPrimaryColor, fontSize = 11.sp, fontWeight = FontWeight.Black)
            }
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Custom .TTF / .OTF Font Import Card
    val slotCustomPath = if (activeFontSlot == "TITLE") grid.customTitleFontPath else grid.customLabelFontPath
    val slotCustomName = CustomFontStorage.displayFontName(slotCustomPath)
    SettingsCard(isSelected = slotCustomName != null, layoutStyle = layoutStyle) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.FontDownload,
                        contentDescription = null,
                        tint = blackoutStyle.accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (activeFontSlot == "TITLE") "IMPORT CUSTOM TITLE FONT" else "IMPORT CUSTOM LABEL FONT",
                            color = blackoutStyle.textPrimaryColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (slotCustomName != null) {
                                "Active file: $slotCustomName"
                            } else {
                                "Supports local .ttf & .otf font files"
                            },
                            color = blackoutStyle.textMutedColor,
                            fontSize = 10.sp
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onImportCustomFont(activeFontSlot) },
                    colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                    shape = CutCornerShape(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("import_custom_font_button")
                ) {
                    Text("IMPORT .TTF / .OTF", color = blackoutStyle.textPrimaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                if (slotCustomPath != null) {
                    Button(
                        onClick = { onClearCustomFont(activeFontSlot) },
                        colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.bgColor),
                        shape = CutCornerShape(6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_custom_font_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Remove custom font",
                            tint = blackoutStyle.textMutedColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("RESET", color = blackoutStyle.textMutedColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    FontPreset.entries.forEach { font ->
        val isSelected = slotCustomPath == null && if (activeFontSlot == "TITLE") {
            grid.titleFontPreset == font.name
        } else {
            grid.fontPreset == font.name
        }
        val previewFamily = fontFamilyForPreset(font)
        SettingsCard(isSelected = isSelected, layoutStyle = layoutStyle) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (slotCustomPath != null) {
                            onClearCustomFont(activeFontSlot)
                        }
                        val updated = if (activeFontSlot == "TITLE") {
                            grid.copy(titleFontPreset = font.name, customTitleFontPath = null)
                        } else {
                            grid.copy(fontPreset = font.name, customLabelFontPath = null)
                        }
                        onUpdateGrid(updated)
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("font_choice_${font.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = font.label,
                        color = blackoutStyle.textPrimaryColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = previewFamily
                    )
                    Text(
                        text = "${font.subtitle} • 12:45 BLACKOUT",
                        color = blackoutStyle.textMutedColor,
                        fontSize = 11.sp,
                        fontFamily = previewFamily
                    )
                }
                if (isSelected) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = "Selected", tint = blackoutStyle.accentColor)
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }

    Spacer(modifier = Modifier.height(10.dp))
    SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
        Column(modifier = Modifier.padding(14.dp)) {
            ToggleSetting(
                title = "ICON & FOLDER LABEL DROP SHADOW",
                checked = grid.labelShadowEnabled,
                onCheckedChange = { onUpdateGrid(grid.copy(labelShadowEnabled = it)) }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("LABEL TEXT COLOR", color = AftermathAsh, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                if (grid.labelColorHex != null) {
                    Text(
                        text = "USE THEME DEFAULT",
                        color = blackoutStyle.accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onUpdateGrid(grid.copy(labelColorHex = null)) }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    "#F5F5F5",
                    "#EAE0C8",
                    "#A8A9AD",
                    "#FFD7D7",
                    "#FFC107",
                    "#38BDF8",
                    "#4CAF50",
                    "#981518"
                ).forEach { hex ->
                    val isSelected = grid.labelColorHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(hex, GhostSkinWhite))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) blackoutStyle.accentColor else GunmetalGray,
                                shape = CircleShape
                            )
                            .clickable {
                                onUpdateGrid(grid.copy(labelColorHex = hex))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected label color",
                                tint = if (hex.equals("#F5F5F5", true) || hex.equals("#EAE0C8", true) || hex.equals("#FFD7D7", true)) {
                                    Color.Black
                                } else {
                                    GhostSkinWhite
                                },
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingsIconsAndWallpaperSection(
    currentTheme: ThemePreset,
    grid: GridConfig,
    installedIconPacks: List<InstalledIconPack>,
    layoutStyle: String,
    onUpdateGrid: (GridConfig) -> Unit,
    onUpdateTexture: (String) -> Unit,
    onRefreshIconPacks: () -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onClearCustomWallpaper: () -> Unit,
    onApplyQuicktheme: () -> Unit = {}
) {
    val blackoutStyle = LocalBlackoutStyle.current
    val isTerminal = layoutStyle == "RAW_TERMINAL"

    SectionHeader(title = "ICON PACKS & TACTICAL ICON STYLE", isTerminal = isTerminal)
    SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("INSTALLED ICON PACKS (${installedIconPacks.size})", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Button(
                    onClick = onRefreshIconPacks,
                    colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.bgColor),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GunmetalGray),
                    shape = CutCornerShape(6.dp)
                ) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp), tint = blackoutStyle.textPrimaryColor)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("SCAN", color = blackoutStyle.textPrimaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            val context = androidx.compose.ui.platform.LocalContext.current
            val isIpsInstalled = remember(installedIconPacks) {
                com.example.core.icons.IconPackManager(context).isIconPackStudioInstalled()
            }
            val hasIpsExport = installedIconPacks.any { it.isIconPackStudioExport }

            IconPackChoiceRow(
                title = "System Default Icons",
                subtitle = "Standard app & tactical web link icons",
                isSelected = grid.iconPackPackage == null,
                onClick = { onUpdateGrid(grid.copy(iconPackPackage = null)) }
            )
            installedIconPacks.forEach { pack ->
                val subtitleText = if (pack.isIconPackStudioExport) {
                    "Icon Pack Studio Export • ${pack.packageName}"
                } else {
                    pack.packageName
                }
                IconPackChoiceRow(
                    title = if (pack.isIconPackStudioExport) "${pack.label} [IPS]" else pack.label,
                    subtitle = subtitleText,
                    isSelected = grid.iconPackPackage == pack.packageName,
                    onClick = { onUpdateGrid(grid.copy(iconPackPackage = pack.packageName)) }
                )
            }

            if (isIpsInstalled || hasIpsExport) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CutCornerShape(6.dp))
                        .background(blackoutStyle.bgColor.copy(alpha = 0.72f))
                        .border(1.dp, blackoutStyle.accentColor.copy(alpha = 0.45f), CutCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = if (hasIpsExport) "ICON PACK STUDIO READY" else "EXPORT FROM ICON PACK STUDIO",
                            color = blackoutStyle.accentColor,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = if (hasIpsExport) {
                                "Re-export in IPS anytime — Blackout auto-refreshes your icons."
                            } else {
                                "In Icon Pack Studio, export your pack as an APK, then tap SCAN."
                            },
                            color = blackoutStyle.textMutedColor,
                            fontSize = 10.sp
                        )
                    }
                    if (isIpsInstalled) {
                        Button(
                            onClick = {
                                com.example.core.icons.IconPackManager(context).launchIconPackStudio()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                            shape = CutCornerShape(6.dp),
                            modifier = Modifier.testTag("open_icon_pack_studio_button")
                        ) {
                            Text("OPEN IPS", fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("ICON COLOR TREATMENT", color = AftermathAsh, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            IconStyleTreatment.entries.forEach { treatment ->
                IconPackChoiceRow(
                    title = treatment.label,
                    subtitle = treatment.subtitle,
                    isSelected = grid.iconTreatment == treatment.name,
                    onClick = { onUpdateGrid(grid.copy(iconTreatment = treatment.name)) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("ICON SHAPE MASK", color = AftermathAsh, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconShapeMask.entries.forEach { shapeMask ->
                    val isSelected = grid.iconShapeMask == shapeMask.name
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(6.dp))
                            .background(if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.3f) else Color(0xFF0F1113))
                            .border(1.dp, if (isSelected) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.5f), CutCornerShape(6.dp))
                            .clickable { onUpdateGrid(grid.copy(iconShapeMask = shapeMask.name)) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = shapeMask.label,
                            color = if (isSelected) GhostSkinWhite else AftermathAsh,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(18.dp))

    SectionHeader(title = "WALLPAPER, TEXTURE & EFFECTS", isTerminal = isTerminal)
    SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text("WALLPAPER SOURCE", color = AftermathAsh, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            WallpaperMode.entries.forEach { mode ->
                IconPackChoiceRow(
                    title = mode.label,
                    subtitle = mode.subtitle,
                    isSelected = grid.wallpaperMode == mode.name,
                    onClick = {
                        if (mode == WallpaperMode.CUSTOM && grid.customWallpaperPath.isNullOrBlank()) {
                            onOpenWallpaperPicker()
                        } else {
                            onUpdateGrid(grid.copy(wallpaperMode = mode.name))
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenWallpaperPicker,
                    colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
                    shape = CutCornerShape(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(imageVector = Icons.Default.Image, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PICK WALLPAPER", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                if (!grid.customWallpaperPath.isNullOrBlank()) {
                    Button(
                        onClick = onClearCustomWallpaper,
                        colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                        shape = CutCornerShape(6.dp)
                    ) {
                        Text("CLEAR", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onApplyQuicktheme,
                enabled = !grid.customWallpaperPath.isNullOrBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = blackoutStyle.bgColor,
                    disabledContainerColor = blackoutStyle.bgColor.copy(alpha = 0.4f)
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (!grid.customWallpaperPath.isNullOrBlank()) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.4f)
                ),
                shape = CutCornerShape(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("quicktheme_extract_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = null,
                    tint = if (!grid.customWallpaperPath.isNullOrBlank()) blackoutStyle.accentColor else blackoutStyle.textMutedColor,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (!grid.customWallpaperPath.isNullOrBlank()) {
                        "QUICKTHEME: AUTO-PALETTE FROM WALLPAPER"
                    } else {
                        "PICK A WALLPAPER FOR QUICKTHEME"
                    },
                    color = if (!grid.customWallpaperPath.isNullOrBlank()) blackoutStyle.textPrimaryColor else blackoutStyle.textMutedColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("TEXTURE OVERLAY", color = blackoutStyle.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "GRUNGE_METAL" to "Grunge",
                    "STATIC_GRAIN" to "Static",
                    "BURNT_PAPER" to "Burnt Paper",
                    "NONE" to "Clean"
                ).forEach { (texture, name) ->
                    val isSelected = currentTheme.textureOverlay == texture
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(6.dp))
                            .background(if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.3f) else blackoutStyle.bgColor)
                            .border(1.dp, if (isSelected) blackoutStyle.accentColor else GunmetalGray, CutCornerShape(6.dp))
                            .clickable { onUpdateTexture(texture) }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                            .testTag("texture_overlay_$texture"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = name,
                            color = if (isSelected) blackoutStyle.textPrimaryColor else blackoutStyle.textMutedColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            SliderSetting(
                title = "WALLPAPER BLUR",
                value = "${grid.wallpaperBlurDp.toInt()} dp",
                current = grid.wallpaperBlurDp,
                range = 0f..24f,
                onValueChange = { onUpdateGrid(grid.copy(wallpaperBlurDp = it)) }
            )
            SliderSetting(
                title = "BACKGROUND DIMMING",
                value = "${(grid.wallpaperDimAlpha * 100).toInt()}%",
                current = grid.wallpaperDimAlpha,
                range = 0f..0.85f,
                onValueChange = { onUpdateGrid(grid.copy(wallpaperDimAlpha = it)) }
            )
            SliderSetting(
                title = "EDGE VIGNETTE",
                value = "${(grid.wallpaperVignette * 100).toInt()}%",
                current = grid.wallpaperVignette,
                range = 0f..0.85f,
                onValueChange = { onUpdateGrid(grid.copy(wallpaperVignette = it)) }
            )
            ToggleSetting(
                title = "GRAYSCALE WALLPAPER",
                checked = grid.wallpaperGrayscale,
                onCheckedChange = { onUpdateGrid(grid.copy(wallpaperGrayscale = it)) }
            )
            ToggleSetting(
                title = "REDUCED MOTION MODE",
                checked = grid.reducedMotion,
                onCheckedChange = { onUpdateGrid(grid.copy(reducedMotion = it)) }
            )
            ToggleSetting(
                title = "LOCK HOME LAYOUT",
                checked = grid.isLayoutLocked,
                onCheckedChange = { onUpdateGrid(grid.copy(isLayoutLocked = it)) }
            )
        }
    }
}
