package com.example.feature.settings

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.repository.BackupPreviewReport
import com.example.core.theme.AllThemePresets
import com.example.core.theme.GridConfig
import com.example.core.theme.HomeGestureAction
import com.example.core.theme.ThemePreset
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    onGenerateBackupJson: suspend () -> String,
    onInspectBackupJson: suspend (String) -> BackupPreviewReport?,
    onApplyBackupJson: suspend (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var grid by remember(currentGrid) { mutableStateOf(currentGrid) }
    var pendingRestoreReport by remember { mutableStateOf<BackupPreviewReport?>(null) }
    var editingGestureSlot by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = onGenerateBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray())
                    }
                    Toast.makeText(context, "Backup exported successfully", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Export failed: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    if (!json.isNullOrBlank()) {
                        val report = onInspectBackupJson(json)
                        if (report != null) {
                            pendingRestoreReport = report
                        } else {
                            Toast.makeText(context, "Invalid Blackout backup file", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    Toast.makeText(context, "Read failed: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (layoutStyle == "RAW_TERMINAL") "root@s24fe:~/chaos-command#" else "CHAOS COMMAND SETTINGS",
                        color = GhostSkinWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = if (layoutStyle == "RAW_TERMINAL") FontFamily.Monospace else FontFamily.Default,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Blackout Home • Private S24 FE Launcher",
                        color = AftermathAsh,
                        fontSize = 10.sp
                    )
                }
                Button(
                    onClick = {
                        try {
                            context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        } catch (_: Exception) {
                            Toast.makeText(context, "Open Android Default Apps in System Settings", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BloodOathRed.copy(alpha = 0.25f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BloodOathRed),
                    shape = CutCornerShape(6.dp)
                ) {
                    Icon(imageVector = Icons.Default.Home, contentDescription = null, tint = GhostSkinWhite, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("HOME APP", color = GhostSkinWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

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

                Spacer(modifier = Modifier.height(16.dp))

                // Section 3: Texture & Effects
                SectionHeader(title = "TEXTURE, DIMMING & MOTION", isTerminal = layoutStyle == "RAW_TERMINAL")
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

                Spacer(modifier = Modifier.height(10.dp))
                SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        SliderSetting(
                            title = "BACKGROUND DIMMING",
                            value = "${(grid.wallpaperDimAlpha * 100).toInt()}%",
                            current = grid.wallpaperDimAlpha,
                            range = 0f..0.75f,
                            onValueChange = {
                                grid = grid.copy(wallpaperDimAlpha = it)
                                onUpdateGrid(grid)
                            }
                        )
                        ToggleSetting(
                            title = "REDUCED MOTION MODE",
                            checked = grid.reducedMotion,
                            onCheckedChange = {
                                grid = grid.copy(reducedMotion = it)
                                onUpdateGrid(grid)
                            }
                        )
                        ToggleSetting(
                            title = "LOCK HOME LAYOUT",
                            checked = grid.isLayoutLocked,
                            onCheckedChange = {
                                grid = grid.copy(isLayoutLocked = it)
                                onUpdateGrid(grid)
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Section 4: App Drawer Controls
                SectionHeader(title = "APP LIBRARY DRAWER CONTROLS", isTerminal = layoutStyle == "RAW_TERMINAL")
                SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("GRID" to "Grid View", "LIST" to "List View").forEach { (mode, label) ->
                                val isSelected = grid.drawerViewMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CutCornerShape(6.dp))
                                        .background(if (isSelected) BloodOathRed.copy(alpha = 0.3f) else Color(0xFF0F1113))
                                        .border(1.dp, if (isSelected) BloodOathRed else GunmetalGray, CutCornerShape(6.dp))
                                        .clickable {
                                            grid = grid.copy(drawerViewMode = mode)
                                            onUpdateGrid(grid)
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(label, color = GhostSkinWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        SliderSetting(
                            title = "DRAWER GRID COLUMNS",
                            value = "${grid.drawerColumns} cols",
                            current = grid.drawerColumns.toFloat(),
                            range = 3f..6f,
                            steps = 2,
                            onValueChange = {
                                grid = grid.copy(drawerColumns = it.toInt())
                                onUpdateGrid(grid)
                            }
                        )

                        ToggleSetting(
                            title = "SHOW DRAWER GRID LABELS",
                            checked = grid.showDrawerLabels,
                            onCheckedChange = {
                                grid = grid.copy(showDrawerLabels = it)
                                onUpdateGrid(grid)
                            }
                        )

                        ToggleSetting(
                            title = "ALPHABETICAL JUMP RAIL",
                            checked = grid.showAlphaJumpRail,
                            onCheckedChange = {
                                grid = grid.copy(showAlphaJumpRail = it)
                                onUpdateGrid(grid)
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Section 5: Strict Grid Dimensions & Math
                SectionHeader(title = "HOME GRID MATH & PADDING", isTerminal = layoutStyle == "RAW_TERMINAL")
                SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        SliderSetting(
                            title = "HOME COLUMNS",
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
                            title = "HOME ROWS",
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
                        ToggleSetting(
                            title = "SHOW HOME LABELS",
                            checked = grid.showHomeLabels,
                            onCheckedChange = {
                                grid = grid.copy(showHomeLabels = it)
                                onUpdateGrid(grid)
                            }
                        )
                        ToggleSetting(
                            title = "SHOW DOCK BAR",
                            checked = grid.showDock,
                            onCheckedChange = {
                                grid = grid.copy(showDock = it)
                                onUpdateGrid(grid)
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Section 6: Home Gestures & Actions
                SectionHeader(title = "HOME GESTURES & ACTIONS", isTerminal = layoutStyle == "RAW_TERMINAL")
                SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        GestureActionRow(
                            title = "SWIPE UP ON HOME",
                            currentAction = HomeGestureAction.fromName(grid.swipeUpGesture),
                            onClick = { editingGestureSlot = "SWIPE_UP" }
                        )
                        GestureActionRow(
                            title = "SWIPE DOWN ON HOME",
                            currentAction = HomeGestureAction.fromName(grid.swipeDownGesture),
                            onClick = { editingGestureSlot = "SWIPE_DOWN" }
                        )
                        GestureActionRow(
                            title = "DOUBLE-TAP EMPTY SPACE",
                            currentAction = HomeGestureAction.fromName(grid.doubleTapGesture),
                            onClick = { editingGestureSlot = "DOUBLE_TAP" }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Section 7: JSON Organization Backup & Recovery
                SectionHeader(title = "ORGANIZATION BACKUP & RECOVERY", isTerminal = layoutStyle == "RAW_TERMINAL")
                SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Export folders, assignments, notes, aliases, web links, home pages, shelf notes, and theme settings as JSON. Restores preview a recovery report first.",
                            color = AftermathAsh,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                                    exportLauncher.launch("blackout_backup_$stamp.json")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BloodOathRed),
                                shape = CutCornerShape(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_backup_button")
                            ) {
                                Icon(imageVector = Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("EXPORT JSON", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GunmetalGray),
                                shape = CutCornerShape(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("import_backup_button")
                            ) {
                                Icon(imageVector = Icons.Default.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("RESTORE JSON", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Section 7: Eviction Engine & Performance
                SectionHeader(title = "EVICTION & PERFORMANCE (1,000+ ENGINE)", isTerminal = layoutStyle == "RAW_TERMINAL")
                SettingsCard(isSelected = false, layoutStyle = layoutStyle) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Entries & Links:", color = AftermathAsh, fontSize = 12.sp)
                            Text("$totalAppsCount items", color = GhostSkinWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Unsorted Inbox:", color = AftermathAsh, fontSize = 12.sp)
                            Text("$unsortedAppsCount backlog", color = BloodOathRed, fontSize = 12.sp, fontWeight = FontWeight.Black)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Filed into Folders:", color = AftermathAsh, fontSize = 12.sp)
                            Text("${totalAppsCount - unsortedAppsCount} sorted in $foldersCount folders", color = GhostSkinWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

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

        // Backup Preview & Recovery Report Modal
        if (pendingRestoreReport != null) {
            val report = pendingRestoreReport!!
            val dateText = if (report.exportedAt > 0L) {
                SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date(report.exportedAt))
            } else "Unknown date"

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.8f))
                    .clickable { pendingRestoreReport = null },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = DarkTitaniumSurface,
                    shape = CutCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BloodOathRed),
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .clickable(enabled = false) {}
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("BACKUP RECOVERY REPORT", color = GhostSkinWhite, fontSize = 15.sp, fontWeight = FontWeight.Black)
                        Text("Version ${report.version} • Exported $dateText", color = AftermathAsh, fontSize = 11.sp)
                        Spacer(modifier = Modifier.height(14.dp))

                        ReportRow("Folders", "${report.folderCount}")
                        ReportRow("App Records / Assignments", "${report.appAssignmentsCount}")
                        ReportRow("Website Shortcuts", "${report.webLinksCount}")
                        ReportRow("Home Pages", "${report.pageCount}")
                        ReportRow("Home Placements", "${report.homeItemCount}")
                        ReportRow("Home Shelf Items", "${report.shelfItemCount}")

                        if (report.missingAppsCount > 0) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Note: ${report.missingAppsCount} backed-up app(s) are not currently installed on this device and will be skipped safely.",
                                color = BloodOathRed,
                                fontSize = 11.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = { pendingRestoreReport = null },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
                            ) {
                                Text("Cancel", color = AftermathAsh)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    scope.launch {
                                        onApplyBackupJson(report.rawJson)
                                        pendingRestoreReport = null
                                        Toast.makeText(context, "Organization restored", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BloodOathRed),
                                shape = CutCornerShape(8.dp)
                            ) {
                                Text("APPLY RESTORE", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Home Gesture Action Picker Modal
        if (editingGestureSlot != null) {
            val slot = editingGestureSlot!!
            val title = when (slot) {
                "SWIPE_UP" -> "SWIPE UP ON HOME"
                "SWIPE_DOWN" -> "SWIPE DOWN ON HOME"
                else -> "DOUBLE-TAP EMPTY SPACE"
            }
            val currentName = when (slot) {
                "SWIPE_UP" -> grid.swipeUpGesture
                "SWIPE_DOWN" -> grid.swipeDownGesture
                else -> grid.doubleTapGesture
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.82f))
                    .clickable { editingGestureSlot = null },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = DarkTitaniumSurface,
                    shape = CutCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BloodOathRed),
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .clickable(enabled = false) {}
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(title, color = GhostSkinWhite, fontSize = 15.sp, fontWeight = FontWeight.Black)
                        Text("Choose tactical action to execute:", color = AftermathAsh, fontSize = 11.sp)
                        Spacer(modifier = Modifier.height(12.dp))

                        HomeGestureAction.entries.forEach { action ->
                            val isSelected = action.name == currentName
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clip(CutCornerShape(6.dp))
                                    .background(if (isSelected) BloodOathRed.copy(alpha = 0.25f) else Color(0xFF0F1113))
                                    .border(
                                        1.dp,
                                        if (isSelected) BloodOathRed else GunmetalGray.copy(alpha = 0.45f),
                                        CutCornerShape(6.dp)
                                    )
                                    .clickable {
                                        grid = when (slot) {
                                            "SWIPE_UP" -> grid.copy(swipeUpGesture = action.name)
                                            "SWIPE_DOWN" -> grid.copy(swipeDownGesture = action.name)
                                            else -> grid.copy(doubleTapGesture = action.name)
                                        }
                                        onUpdateGrid(grid)
                                        editingGestureSlot = null
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = action.label,
                                    color = GhostSkinWhite,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = BloodOathRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = AftermathAsh, fontSize = 12.sp)
        Text(value, color = GhostSkinWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
        else -> {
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

@Composable
private fun ToggleSetting(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = AftermathAsh, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = GhostSkinWhite,
                checkedTrackColor = BloodOathRed,
                uncheckedThumbColor = AftermathAsh,
                uncheckedTrackColor = GunmetalGray
            )
        )
    }
}

@Composable
private fun GestureActionRow(
    title: String,
    currentAction: HomeGestureAction,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(CutCornerShape(6.dp))
            .background(Color(0xFF0F1113))
            .border(1.dp, GunmetalGray.copy(alpha = 0.45f), CutCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = AftermathAsh, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(currentAction.label, color = BloodOathRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
