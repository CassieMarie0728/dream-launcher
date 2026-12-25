package com.example.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.HomeGestureAction
import com.example.core.theme.ThemePreset
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import com.example.ui.theme.normalizeHexColor
import com.example.ui.theme.parseHexColor

enum class SettingsCategory(
    val id: String,
    val shortLabel: String,
    val fullTitle: String,
    val icon: ImageVector
) {
    APPEARANCE("appearance", "Theme", "THEME & PALETTE", Icons.Default.Palette),
    TYPOGRAPHY("typography", "Fonts", "FONTS & LABELS", Icons.Default.FontDownload),
    ICONS_WALLPAPER("icons_wallpaper", "Icons/BG", "ICONS & WALLPAPER", Icons.Default.Wallpaper),
    DRAWER_BADGES("drawer_badges", "Drawer", "DRAWER & BADGES", Icons.Default.Apps),
    HOME_GRID("home_grid", "Grid/Dock", "HOME GRID & DOCK", Icons.Default.GridView),
    GESTURES_VAULT("gestures_vault", "Vault", "GESTURES & VAULT", Icons.Default.Security),
    AI_ENGINE("ai_engine", "Chaos AI", "CHAOS AI & OPENROUTER", Icons.Default.AutoAwesome),
    LABS("labs", "Labs", "CHAOS LABS", Icons.Default.Science),
    BACKUP_ENGINE("backup_engine", "Backup", "BACKUP & ENGINE", Icons.Default.Backup)
}

@Composable
internal fun SectionHeader(title: String, isTerminal: Boolean) {
    val accent = LocalBlackoutStyle.current.accentColor
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (isTerminal) "// $title" else title,
            color = accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            fontFamily = if (isTerminal) FontFamily.Monospace else LocalBlackoutStyle.current.titleFontFamily,
            letterSpacing = 1.sp
        )
    }
}

@Composable
internal fun SettingsCard(
    isSelected: Boolean,
    layoutStyle: String,
    content: @Composable () -> Unit
) {
    val style = LocalBlackoutStyle.current
    when (layoutStyle) {
        "RAW_TERMINAL" -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0C0E10))
                    .border(1.dp, if (isSelected) style.accentColor else GunmetalGray.copy(alpha = 0.6f))
            ) {
                content()
            }
        }
        "CARD_STACK", "SIDEBAR" -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CutCornerShape(8.dp))
                    .background(style.surfaceColor)
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) style.accentColor else GunmetalGray.copy(alpha = 0.5f),
                        shape = CutCornerShape(8.dp)
                    )
            ) {
                content()
            }
        }
        else -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(style.bgColor)
                    .border(0.5.dp, if (isSelected) style.accentColor else GunmetalGray.copy(alpha = 0.3f))
            ) {
                content()
            }
        }
    }
}

@Composable
internal fun SliderSetting(
    title: String,
    value: String,
    current: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onValueChange: (Float) -> Unit
) {
    val style = LocalBlackoutStyle.current
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, color = style.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(value, color = style.textPrimaryColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = current,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = style.accentColor,
                activeTrackColor = style.accentColor,
                inactiveTrackColor = GunmetalGray
            )
        )
    }
}

@Composable
internal fun ToggleSetting(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val style = LocalBlackoutStyle.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = style.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = style.textPrimaryColor,
                checkedTrackColor = style.accentColor,
                uncheckedThumbColor = style.textMutedColor,
                uncheckedTrackColor = GunmetalGray
            )
        )
    }
}

@Composable
internal fun GestureActionRow(
    title: String,
    currentAction: HomeGestureAction,
    overrideLabel: String? = null,
    onClick: () -> Unit
) {
    val style = LocalBlackoutStyle.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(CutCornerShape(6.dp))
            .background(style.bgColor)
            .border(1.dp, GunmetalGray.copy(alpha = 0.45f), CutCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = style.textMutedColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(
            text = overrideLabel ?: currentAction.label,
            color = style.accentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
internal fun IconPackChoiceRow(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val style = LocalBlackoutStyle.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(CutCornerShape(6.dp))
            .background(if (isSelected) style.accentColor.copy(alpha = 0.25f) else style.bgColor)
            .border(
                1.dp,
                if (isSelected) style.accentColor else GunmetalGray.copy(alpha = 0.45f),
                CutCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = style.textPrimaryColor,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = style.textMutedColor,
                fontSize = 10.sp
            )
        }
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Selected",
                tint = style.accentColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
internal fun ReportRow(label: String, value: String) {
    val style = LocalBlackoutStyle.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = style.textMutedColor, fontSize = 12.sp)
        Text(value, color = style.textPrimaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun CustomPaletteEditorCard(
    currentTheme: ThemePreset,
    hasCustomPalette: Boolean,
    layoutStyle: String,
    onApplyPalette: (bgHex: String?, surfaceHex: String?, accentHex: String?, textPrimaryHex: String?, textMutedHex: String?) -> Unit,
    onResetPalette: () -> Unit
) {
    val style = LocalBlackoutStyle.current
    var activeSlot by remember { mutableStateOf("ACCENT") }
    var bgHex by remember(currentTheme.bgHex) { mutableStateOf(currentTheme.bgHex) }
    var surfaceHex by remember(currentTheme.surfaceHex) { mutableStateOf(currentTheme.surfaceHex) }
    var accentHex by remember(currentTheme.accentHex) { mutableStateOf(currentTheme.accentHex) }
    var textPrimaryHex by remember(currentTheme.textPrimaryHex) { mutableStateOf(currentTheme.textPrimaryHex) }
    var textMutedHex by remember(currentTheme.textMutedHex) { mutableStateOf(currentTheme.textMutedHex) }

    val slotValue = when (activeSlot) {
        "BG" -> bgHex
        "SURFACE" -> surfaceHex
        "ACCENT" -> accentHex
        "TEXT" -> textPrimaryHex
        else -> textMutedHex
    }
    var hexInput by remember(activeSlot, slotValue) { mutableStateOf(slotValue) }

    val swatches = remember(activeSlot) {
        when (activeSlot) {
            "BG" -> listOf("#0B0F0F", "#000000", "#121016", "#0D1518", "#16120E", "#1A1C1E")
            "SURFACE" -> listOf("#1A1C1E", "#121417", "#24191D", "#16202A", "#26211B", "#2A2B2E")
            "ACCENT" -> listOf("#981518", "#D32F2F", "#FF6D00", "#FFC107", "#10B981", "#00BCD4", "#7C4DFF", "#E0E0E0")
            "TEXT" -> listOf("#F5F5F5", "#FFFFFF", "#EAE0C8", "#D7F9FF", "#FFD7D7", "#A8A9AD")
            else -> listOf("#A8A9AD", "#7E828A", "#9E8C76", "#88A0B0", "#B08A8A", "#68707A")
        }
    }

    fun commitSlot(newHex: String) {
        val norm = normalizeHexColor(newHex) ?: return
        when (activeSlot) {
            "BG" -> bgHex = norm
            "SURFACE" -> surfaceHex = norm
            "ACCENT" -> accentHex = norm
            "TEXT" -> textPrimaryHex = norm
            else -> textMutedHex = norm
        }
        onApplyPalette(bgHex, surfaceHex, accentHex, textPrimaryHex, textMutedHex)
    }

    SettingsCard(isSelected = hasCustomPalette, layoutStyle = layoutStyle) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CUSTOM PALETTE OVERRIDES",
                        color = style.textPrimaryColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = if (hasCustomPalette) "Custom overrides active over preset" else "Pick swatches or type hex to customize",
                        color = style.textMutedColor,
                        fontSize = 10.sp
                    )
                }
                if (hasCustomPalette) {
                    Button(
                        onClick = onResetPalette,
                        colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                        shape = CutCornerShape(6.dp),
                        modifier = Modifier.testTag("reset_custom_palette_button")
                    ) {
                        Text("RESET", color = style.textPrimaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Triple("BG", "BG", bgHex),
                    Triple("SURFACE", "Card", surfaceHex),
                    Triple("ACCENT", "Accent", accentHex),
                    Triple("TEXT", "Text", textPrimaryHex),
                    Triple("MUTED", "Muted", textMutedHex)
                ).forEach { (slotId, label, currentHex) ->
                    val isSelected = activeSlot == slotId
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(CutCornerShape(6.dp))
                            .background(if (isSelected) parseHexColor(accentHex, style.accentColor).copy(alpha = 0.25f) else style.bgColor)
                            .border(
                                1.dp,
                                if (isSelected) parseHexColor(accentHex, style.accentColor) else GunmetalGray.copy(alpha = 0.5f),
                                CutCornerShape(6.dp)
                            )
                            .clickable { activeSlot = slotId }
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                            .testTag("palette_slot_$slotId"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(currentHex, style.surfaceColor))
                                .border(1.dp, style.textPrimaryColor.copy(alpha = 0.8f), CircleShape)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = label,
                            color = if (isSelected) style.textPrimaryColor else style.textMutedColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                swatches.forEach { hex ->
                    val isSelected = slotValue.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(hex, style.accentColor))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) style.textPrimaryColor else GunmetalGray,
                                shape = CircleShape
                            )
                            .clickable {
                                hexInput = hex
                                commitSlot(hex)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected $hex",
                                tint = if (hex.equals("#F5F5F5", true) || hex.equals("#FFFFFF", true) || hex.equals("#E0E0E0", true)) {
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

            Spacer(modifier = Modifier.height(10.dp))

            val normalizedPreview = normalizeHexColor(hexInput)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CutCornerShape(6.dp))
                        .background(
                            normalizedPreview?.let { parseHexColor(it) } ?: parseHexColor(slotValue)
                        )
                        .border(1.dp, style.textPrimaryColor.copy(alpha = 0.7f), CutCornerShape(6.dp))
                )
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { hexInput = it },
                    label = { Text("Hex (#RRGGBB)", fontSize = 10.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = style.textPrimaryColor,
                        unfocusedTextColor = style.textPrimaryColor,
                        focusedBorderColor = parseHexColor(accentHex, style.accentColor),
                        unfocusedBorderColor = GunmetalGray,
                        focusedLabelColor = style.textMutedColor,
                        unfocusedLabelColor = style.textMutedColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_palette_hex_input")
                )
                Button(
                    onClick = { if (normalizedPreview != null) commitSlot(normalizedPreview) },
                    enabled = normalizedPreview != null,
                    colors = ButtonDefaults.buttonColors(containerColor = parseHexColor(accentHex, style.accentColor)),
                    shape = CutCornerShape(6.dp),
                    modifier = Modifier.testTag("custom_palette_apply_button")
                ) {
                    Text("APPLY", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
