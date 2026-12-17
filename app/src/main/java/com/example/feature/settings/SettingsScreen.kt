package com.example.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.core.theme.AllThemePresets
import com.example.core.theme.GridConfig
import com.example.core.theme.ThemePreset
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.parseHexColor

@Composable
fun SettingsScreen(
    currentTheme: ThemePreset,
    currentGrid: GridConfig,
    totalAppsCount: Int,
    unsortedAppsCount: Int,
    foldersCount: Int,
    onUpdateTheme: (String) -> Unit,
    onUpdateLayoutStyle: (String) -> Unit,
    onUpdateTexture: (String) -> Unit,
    onUpdateGrid: (GridConfig) -> Unit,
    onRescanApps: () -> Unit,
    onSeedStressApps: () -> Unit,
    onClearStressApps: () -> Unit,
    onClearIconCache: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    var grid by remember(currentGrid) { mutableStateOf(currentGrid) }

    val layoutStyle = currentTheme.settingsLayoutStyle

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("settings_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = GhostSkinWhite
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (layoutStyle == "RAW_TERMINAL") "root@s24fe:~/blackout-config#" else "BLACKOUT SETTINGS",
                        color = GhostSkinWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = if (layoutStyle == "RAW_TERMINAL") FontFamily.Monospace else FontFamily.Default,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Samsung S24 FE Edition • 1,000+ App Architecture",
                        color = AftermathAsh,
                        fontSize = 10.sp
                    )
                }
            }

            // Scrollable Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Section 1: Settings Layout Style
                SectionHeader(title = "SETTINGS UI LAYOUT PRESET", isTerminal = layoutStyle == "RAW_TERMINAL")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("RAW_TERMINAL" to "Terminal", "CARD_STACK" to "Card Stack", "MINIMAL_LIST" to "Minimal").forEach { (style, name) ->
                        val isSelected = layoutStyle == style
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CutCornerShape(6.dp))
                                .background(if (isSelected) BloodOathRed.copy(alpha = 0.3f) else DarkTitaniumSurface)
                                .border(1.dp, if (isSelected) BloodOathRed else GunmetalGray, CutCornerShape(6.dp))
                                .clickable { onUpdateLayoutStyle(style) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = name,
                                color = if (isSelected) GhostSkinWhite else AftermathAsh,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Section 2: Themes & Aesthetic
                SectionHeader(title = "TACTICAL THEME PRESET", isTerminal = layoutStyle == "RAW_TERMINAL")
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
                                        .border(1.dp, GhostSkinWhite, CutCornerShape(4.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = preset.name,
                                        color = GhostSkinWhite,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = if (layoutStyle == "RAW_TERMINAL") FontFamily.Monospace else FontFamily.Default
                                    )
                                    Text(
                                        text = "Base: ${preset.bgHex} • Accent: ${preset.accentHex}",
                                        color = AftermathAsh,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = BloodOathRed)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Section 3: Texture Overlays
                SectionHeader(title = "SURFACE TEXTURE GRAIN", isTerminal = layoutStyle == "RAW_TERMINAL")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("GRUNGE_METAL" to "Grunge Metal", "STATIC_GRAIN" to "Static Grain", "NONE" to "Clean / None").forEach { (texture, name) ->
                        val isSelected = currentTheme.textureOverlay == texture
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CutCornerShape(6.dp))
                                .background(if (isSelected) BloodOathRed.copy(alpha = 0.3f) else DarkTitaniumSurface)
                                .border(1.dp, if (isSelected) BloodOathRed else GunmetalGray, CutCornerShape(6.dp))
                                .clickable { onUpdateTexture(texture) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = name,
                                color = if (isSelected) GhostSkinWhite else AftermathAsh,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Section 4: Strict Grid Dimensions & Math
                SectionHeader(title = "STRICT GRID MATH & PADDING", isTerminal = layoutStyle == "RAW_TERMINAL")
                SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        SliderSetting(
                            title = "COLUMNS",
                            value = "${grid.columns} cols",
                            current = grid.columns.toFloat(),
                            range = 4f..7f,
                            steps = 2,
                            onValueChange = {
                                grid = grid.copy(columns = it.toInt())
                                onUpdateGrid(grid)
                            }
                        )

                        SliderSetting(
                            title = "ROWS",
                            value = "${grid.rows} rows",
                            current = grid.rows.toFloat(),
                            range = 4f..8f,
                            steps = 3,
                            onValueChange = {
                                grid = grid.copy(rows = it.toInt())
                                onUpdateGrid(grid)
                            }
                        )

                        SliderSetting(
                            title = "HORIZONTAL PADDING",
                            value = "${grid.horizontalPaddingDp.toInt()} dp",
                            current = grid.horizontalPaddingDp,
                            range = 0f..28f,
                            onValueChange = {
                                grid = grid.copy(horizontalPaddingDp = it)
                                onUpdateGrid(grid)
                            }
                        )

                        SliderSetting(
                            title = "VERTICAL PADDING",
                            value = "${grid.verticalPaddingDp.toInt()} dp",
                            current = grid.verticalPaddingDp,
                            range = 8f..36f,
                            onValueChange = {
                                grid = grid.copy(verticalPaddingDp = it)
                                onUpdateGrid(grid)
                            }
                        )

                        SliderSetting(
                            title = "CELL GAP",
                            value = "${grid.cellGapDp.toInt()} dp",
                            current = grid.cellGapDp,
                            range = 2f..16f,
                            onValueChange = {
                                grid = grid.copy(cellGapDp = it)
                                onUpdateGrid(grid)
                            }
                        )

                        SliderSetting(
                            title = "ICON SIZE",
                            value = "${grid.iconSizeDp.toInt()} dp",
                            current = grid.iconSizeDp,
                            range = 42f..64f,
                            onValueChange = {
                                grid = grid.copy(iconSizeDp = it)
                                onUpdateGrid(grid)
                            }
                        )

                        SliderSetting(
                            title = "LABEL SIZE",
                            value = "${grid.labelSizeSp.toInt()} sp",
                            current = grid.labelSizeSp,
                            range = 9f..14f,
                            onValueChange = {
                                grid = grid.copy(labelSizeSp = it)
                                onUpdateGrid(grid)
                            }
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("SHOW HOME LABELS", color = AftermathAsh, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Switch(
                                checked = grid.showHomeLabels,
                                onCheckedChange = {
                                    grid = grid.copy(showHomeLabels = it)
                                    onUpdateGrid(grid)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = GhostSkinWhite,
                                    checkedTrackColor = BloodOathRed,
                                    uncheckedThumbColor = AftermathAsh,
                                    uncheckedTrackColor = GunmetalGray
                                )
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("SHOW DOCK BAR", color = AftermathAsh, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Switch(
                                checked = grid.showDock,
                                onCheckedChange = {
                                    grid = grid.copy(showDock = it)
                                    onUpdateGrid(grid)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = GhostSkinWhite,
                                    checkedTrackColor = BloodOathRed,
                                    uncheckedThumbColor = AftermathAsh,
                                    uncheckedTrackColor = GunmetalGray
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Section 5: Clock Widget Slot Style
                SectionHeader(title = "PAGE 0 CLOCK SLOT STYLE", isTerminal = layoutStyle == "RAW_TERMINAL")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("DIGITAL_TACTICAL" to "Digital Tactical", "TYPEWRITER" to "Typewriter", "CYBER_NIXIE" to "Cyber Nixie").forEach { (style, name) ->
                        val isSelected = grid.clockWidgetStyle == style
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CutCornerShape(6.dp))
                                .background(if (isSelected) BloodOathRed.copy(alpha = 0.3f) else DarkTitaniumSurface)
                                .border(1.dp, if (isSelected) BloodOathRed else GunmetalGray, CutCornerShape(6.dp))
                                .clickable {
                                    grid = grid.copy(clockWidgetStyle = style)
                                    onUpdateGrid(grid)
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = name,
                                color = if (isSelected) GhostSkinWhite else AftermathAsh,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Section 6: Eviction Engine & Performance (Cass S24 FE Spec)
                SectionHeader(title = "EVICTION & PERFORMANCE (1,000+ ENGINE)", isTerminal = layoutStyle == "RAW_TERMINAL")
                SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Installed / PWAs:", color = AftermathAsh, fontSize = 12.sp)
                            Text("$totalAppsCount apps", color = GhostSkinWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Unsorted in Main Drawer:", color = AftermathAsh, fontSize = 12.sp)
                            Text("$unsortedAppsCount backlog", color = BloodOathRed, fontSize = 12.sp, fontWeight = FontWeight.Black)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Evicted into Folders:", color = AftermathAsh, fontSize = 12.sp)
                            Text("${totalAppsCount - unsortedAppsCount} sorted in $foldersCount folders", color = GhostSkinWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Stress test action buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onSeedStressApps,
                                colors = ButtonDefaults.buttonColors(containerColor = BloodOathRed),
                                shape = CutCornerShape(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(imageVector = Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("SEED 120+ APPS", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = onClearStressApps,
                                colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                                shape = CutCornerShape(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("CLEAR TEST APPS", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onRescanApps,
                                colors = ButtonDefaults.buttonColors(containerColor = DarkTitaniumSurface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, GunmetalGray),
                                shape = CutCornerShape(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp), tint = GhostSkinWhite)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("RESCAN APPS", color = GhostSkinWhite, fontSize = 10.sp)
                            }

                            Button(
                                onClick = onClearIconCache,
                                colors = ButtonDefaults.buttonColors(containerColor = DarkTitaniumSurface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, GunmetalGray),
                                shape = CutCornerShape(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("CLEAR ICON CACHE", color = GhostSkinWhite, fontSize = 10.sp)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, isTerminal: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (isTerminal) "// $title" else title,
            color = BloodOathRed,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            fontFamily = if (isTerminal) FontFamily.Monospace else FontFamily.Default,
            letterSpacing = 1.sp
        )
    }
}

@Composable
private fun SettingsCard(
    isSelected: Boolean,
    layoutStyle: String,
    content: @Composable () -> Unit
) {
    when (layoutStyle) {
        "RAW_TERMINAL" -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0C0E10))
                    .border(1.dp, if (isSelected) BloodOathRed else GunmetalGray.copy(alpha = 0.6f))
            ) {
                content()
            }
        }
        "CARD_STACK" -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CutCornerShape(8.dp))
                    .background(DarkTitaniumSurface)
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) BloodOathRed else GunmetalGray.copy(alpha = 0.5f),
                        shape = CutCornerShape(8.dp)
                    )
            ) {
                content()
            }
        }
        else -> { // MINIMAL_LIST
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F1113))
                    .border(0.5.dp, GunmetalGray.copy(alpha = 0.3f))
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SliderSetting(
    title: String,
    value: String,
    current: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, color = AftermathAsh, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(value, color = GhostSkinWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = current,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = BloodOathRed,
                activeTrackColor = BloodOathRed,
                inactiveTrackColor = GunmetalGray
            )
        )
    }
}
