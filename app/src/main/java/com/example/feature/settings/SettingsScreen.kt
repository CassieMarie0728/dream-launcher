package com.example.feature.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.example.core.ai.AiDreamedTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.local.AppEntry
import com.example.core.data.repository.BackupPreviewReport
import com.example.core.icons.InstalledIconPack
import com.example.core.mcp.McpServerConfig
import com.example.core.mcp.McpServerTestResult
import com.example.core.theme.GridConfig
import com.example.core.theme.HomeGestureAction
import com.example.core.theme.ThemePreset
import com.example.ui.theme.AftermathAsh
import com.example.ui.theme.BloodOathRed
import com.example.ui.theme.DarkTitaniumSurface
import com.example.ui.theme.GhostSkinWhite
import com.example.ui.theme.GunmetalGray
import com.example.ui.theme.LocalBlackoutStyle
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    currentTheme: ThemePreset,
    hasCustomPalette: Boolean,
    currentGrid: GridConfig,
    installedIconPacks: List<InstalledIconPack>,
    totalAppsCount: Int,
    unsortedAppsCount: Int,
    foldersCount: Int,
    hiddenAppsCount: Int,
    hasVaultPin: Boolean,
    activeAlertsCount: Int,
    isNotificationAccessEnabled: Boolean,
    onOpenHiddenVault: () -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onClearAllAlerts: () -> Unit,
    onUpdateTheme: (String) -> Unit,
    onSetCustomPaletteOverrides: (String?, String?, String?, String?, String?) -> Unit,
    onResetCustomThemeColors: () -> Unit,
    onUpdateLayoutStyle: (String) -> Unit,
    onUpdateTexture: (String) -> Unit,
    onUpdateGrid: (GridConfig) -> Unit,
    onRefreshIconPacks: () -> Unit,
    onPickWallpaperUri: (Uri) -> Unit,
    onClearCustomWallpaper: () -> Unit,
    onRescanApps: () -> Unit,
    onSeedStressApps: () -> Unit,
    onClearStressApps: () -> Unit,
    onClearIconCache: () -> Unit,
    onGenerateBackupJson: suspend () -> String,
    onInspectBackupJson: suspend (String) -> BackupPreviewReport?,
    onApplyBackupJson: suspend (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    allApps: List<AppEntry> = emptyList(),
    savedProfilesCount: Int = 0,
    onOpenWorkspaceProfiles: () -> Unit = {},
    onImportCustomFont: (slot: String, uri: Uri, onResult: (Boolean) -> Unit) -> Unit = { _, _, cb -> cb(false) },
    onClearCustomFont: (slot: String) -> Unit = {},
    onApplyQuicktheme: ((Boolean) -> Unit) -> Unit = { cb -> cb(false) },
    onDreamTheme: (prompt: String, onResult: (Result<AiDreamedTheme>) -> Unit) -> Unit = { _, _ -> },
    onTestPersonality: (presetId: String, customInstructions: String, onResult: (Result<Pair<String, String>>) -> Unit) -> Unit = { _, _, _ -> },
    dustRadarCount: Int = 0,
    onOpenDustRadar: () -> Unit = {},
    mcpServers: List<McpServerConfig> = emptyList(),
    onSaveMcpServer: (McpServerConfig) -> Unit = {},
    onDeleteMcpServer: (String) -> Unit = {},
    onImportMcpServers: (List<McpServerConfig>) -> Unit = {},
    onTestMcpServer: (McpServerConfig, (Result<McpServerTestResult>) -> Unit) -> Unit = { _, _ -> },
    onCallMcpTool: (McpServerConfig, String, String, (Result<String>) -> Unit) -> Unit = { _, _, _, _ -> }
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val blackoutStyle = LocalBlackoutStyle.current

    var grid by remember(currentGrid) { mutableStateOf(currentGrid) }
    var pendingRestoreReport by remember { mutableStateOf<BackupPreviewReport?>(null) }
    var editingGestureSlot by remember { mutableStateOf<String?>(null) }
    var pickingAppForGestureSlot by remember { mutableStateOf<String?>(null) }
    var gestureAppSearch by remember { mutableStateOf("") }
    var pendingFontSlot by remember { mutableStateOf("TITLE") }
    var activeSidebarCategory by remember { mutableStateOf(SettingsCategory.APPEARANCE) }

    BackHandler(enabled = editingGestureSlot != null || pickingAppForGestureSlot != null) {
        when {
            pickingAppForGestureSlot != null -> pickingAppForGestureSlot = null
            editingGestureSlot != null -> editingGestureSlot = null
        }
    }

    val updateGridState: (GridConfig) -> Unit = { updated ->
        grid = updated
        onUpdateGrid(updated)
    }

    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickWallpaperUri(uri)
            Toast.makeText(context, "Custom wallpaper applied", Toast.LENGTH_SHORT).show()
        }
    }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportCustomFont(pendingFontSlot, uri) { success ->
                Toast.makeText(
                    context,
                    if (success) "Custom ${pendingFontSlot.lowercase()} font imported" else "Invalid or unsupported font file (.ttf/.otf)",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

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
            .background(blackoutStyle.bgColor)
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
                        tint = blackoutStyle.textPrimaryColor
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (layoutStyle == "RAW_TERMINAL") "root@s24fe:~/chaos-command#" else "CHAOS COMMAND SETTINGS",
                        color = blackoutStyle.textPrimaryColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = if (layoutStyle == "RAW_TERMINAL") FontFamily.Monospace else blackoutStyle.titleFontFamily,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Blackout Home • Private S24 FE Launcher",
                        color = blackoutStyle.textMutedColor,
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
                    colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor.copy(alpha = 0.25f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, blackoutStyle.accentColor),
                    shape = CutCornerShape(6.dp)
                ) {
                    Icon(imageVector = Icons.Default.Home, contentDescription = null, tint = blackoutStyle.textPrimaryColor, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("HOME APP", color = blackoutStyle.textPrimaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Live Home Screen Mini-Preview (updates instantaneously with theme/font/grid tweaks)
            SettingsLivePreviewCard(
                currentTheme = currentTheme,
                grid = grid,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )

            if (layoutStyle == "SIDEBAR") {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("settings_sidebar_layout_container")
                ) {
                    val isWide = maxWidth >= 600.dp
                    val railWidth = if (isWide) 154.dp else 86.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        // Sidebar Navigation Rail
                        Column(
                            modifier = Modifier
                                .width(railWidth)
                                .fillMaxHeight()
                                .background(blackoutStyle.surfaceColor.copy(alpha = 0.65f))
                                .border(0.75.dp, GunmetalGray.copy(alpha = 0.45f))
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SettingsCategory.entries.forEach { cat ->
                                val isSelected = activeSidebarCategory == cat
                                val bg = if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.28f) else Color(0xFF0E1012)
                                val borderColor = if (isSelected) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.4f)

                                if (isWide) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clip(CutCornerShape(6.dp))
                                            .background(bg)
                                            .border(1.dp, borderColor, CutCornerShape(6.dp))
                                            .clickable { activeSidebarCategory = cat }
                                            .padding(horizontal = 10.dp, vertical = 12.dp)
                                            .testTag("settings_sidebar_${cat.id}"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = cat.icon,
                                            contentDescription = cat.fullTitle,
                                            tint = if (isSelected) blackoutStyle.accentColor else blackoutStyle.textMutedColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = cat.shortLabel,
                                            color = if (isSelected) blackoutStyle.textPrimaryColor else blackoutStyle.textMutedColor,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clip(CutCornerShape(6.dp))
                                            .background(bg)
                                            .border(1.dp, borderColor, CutCornerShape(6.dp))
                                            .clickable { activeSidebarCategory = cat }
                                            .padding(horizontal = 4.dp, vertical = 10.dp)
                                            .testTag("settings_sidebar_${cat.id}"),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = cat.icon,
                                            contentDescription = cat.fullTitle,
                                            tint = if (isSelected) blackoutStyle.accentColor else blackoutStyle.textMutedColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = cat.shortLabel,
                                            color = if (isSelected) blackoutStyle.textPrimaryColor else blackoutStyle.textMutedColor,
                                            fontSize = 9.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Active Category Detail Pane
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            when (activeSidebarCategory) {
                                SettingsCategory.APPEARANCE -> SettingsAppearanceSection(
                                    currentTheme = currentTheme,
                                    hasCustomPalette = hasCustomPalette,
                                    layoutStyle = layoutStyle,
                                    onUpdateLayoutStyle = onUpdateLayoutStyle,
                                    onUpdateTheme = onUpdateTheme,
                                    onSetCustomPaletteOverrides = onSetCustomPaletteOverrides,
                                    onResetCustomThemeColors = onResetCustomThemeColors
                                )

                                SettingsCategory.TYPOGRAPHY -> SettingsTypographySection(
                                    grid = grid,
                                    layoutStyle = layoutStyle,
                                    onUpdateGrid = updateGridState,
                                    onImportCustomFont = { slot ->
                                        pendingFontSlot = slot
                                        fontPickerLauncher.launch(
                                            arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-opentype", "application/octet-stream", "*/*")
                                        )
                                    },
                                    onClearCustomFont = onClearCustomFont
                                )

                                SettingsCategory.ICONS_WALLPAPER -> SettingsIconsAndWallpaperSection(
                                    currentTheme = currentTheme,
                                    grid = grid,
                                    installedIconPacks = installedIconPacks,
                                    layoutStyle = layoutStyle,
                                    onUpdateGrid = updateGridState,
                                    onUpdateTexture = onUpdateTexture,
                                    onRefreshIconPacks = onRefreshIconPacks,
                                    onOpenWallpaperPicker = {
                                        wallpaperPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onClearCustomWallpaper = onClearCustomWallpaper,
                                    onApplyQuicktheme = {
                                        onApplyQuicktheme { ok ->
                                            Toast.makeText(
                                                context,
                                                if (ok) "Quicktheme palette extracted from wallpaper" else "Pick a custom wallpaper first",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )

                                SettingsCategory.DRAWER_BADGES -> SettingsDrawerAndBadgesSection(
                                    grid = grid,
                                    layoutStyle = layoutStyle,
                                    activeAlertsCount = activeAlertsCount,
                                    isNotificationAccessEnabled = isNotificationAccessEnabled,
                                    onUpdateGrid = updateGridState,
                                    onOpenNotificationAccessSettings = onOpenNotificationAccessSettings,
                                    onOpenWidgetPicker = onOpenWidgetPicker,
                                    onClearAllAlerts = onClearAllAlerts
                                )

                                SettingsCategory.HOME_GRID -> SettingsHomeGridSection(
                                    grid = grid,
                                    layoutStyle = layoutStyle,
                                    onUpdateGrid = updateGridState
                                )

                                SettingsCategory.GESTURES_VAULT -> SettingsGesturesAndVaultSection(
                                    grid = grid,
                                    hiddenAppsCount = hiddenAppsCount,
                                    hasVaultPin = hasVaultPin,
                                    layoutStyle = layoutStyle,
                                    onUpdateGrid = updateGridState,
                                    onEditGestureSlot = { editingGestureSlot = it },
                                    onOpenHiddenVault = onOpenHiddenVault,
                                    allApps = allApps
                                )

                                SettingsCategory.BACKUP_ENGINE -> SettingsBackupAndEngineSection(
                                    totalAppsCount = totalAppsCount,
                                    unsortedAppsCount = unsortedAppsCount,
                                    foldersCount = foldersCount,
                                    layoutStyle = layoutStyle,
                                    savedProfilesCount = savedProfilesCount,
                                    onOpenWorkspaceProfiles = onOpenWorkspaceProfiles,
                                    onExportClick = {
                                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                                        exportLauncher.launch("blackout_backup_$stamp.json")
                                    },
                                    onImportClick = {
                                        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    onSeedStressApps = onSeedStressApps,
                                    onClearStressApps = onClearStressApps,
                                    onRescanApps = onRescanApps,
                                    onClearIconCache = onClearIconCache
                                )

                                SettingsCategory.AI_ENGINE -> {
                                    SettingsAiEngineSection(
                                        grid = grid,
                                        layoutStyle = layoutStyle,
                                        onUpdateGrid = updateGridState,
                                        onDreamTheme = onDreamTheme,
                                        onTestPersonality = onTestPersonality
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    SettingsMcpSection(
                                        servers = mcpServers,
                                        layoutStyle = layoutStyle,
                                        onSaveServer = onSaveMcpServer,
                                        onDeleteServer = onDeleteMcpServer,
                                        onImportServers = onImportMcpServers,
                                        onTestServer = onTestMcpServer,
                                        onCallTool = onCallMcpTool
                                    )
                                }

                                SettingsCategory.LABS -> SettingsLabsSection(
                                    grid = grid,
                                    layoutStyle = layoutStyle,
                                    dustRadarCount = dustRadarCount,
                                    onUpdateGrid = updateGridState,
                                    onOpenDustRadar = onOpenDustRadar
                                )
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    SettingsAppearanceSection(
                        currentTheme = currentTheme,
                        hasCustomPalette = hasCustomPalette,
                        layoutStyle = layoutStyle,
                        onUpdateLayoutStyle = onUpdateLayoutStyle,
                        onUpdateTheme = onUpdateTheme,
                        onSetCustomPaletteOverrides = onSetCustomPaletteOverrides,
                        onResetCustomThemeColors = onResetCustomThemeColors
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    SettingsTypographySection(
                        grid = grid,
                        layoutStyle = layoutStyle,
                        onUpdateGrid = updateGridState,
                        onImportCustomFont = { slot ->
                            pendingFontSlot = slot
                            fontPickerLauncher.launch(
                                arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-opentype", "application/octet-stream", "*/*")
                            )
                        },
                        onClearCustomFont = onClearCustomFont
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    SettingsIconsAndWallpaperSection(
                        currentTheme = currentTheme,
                        grid = grid,
                        installedIconPacks = installedIconPacks,
                        layoutStyle = layoutStyle,
                        onUpdateGrid = updateGridState,
                        onUpdateTexture = onUpdateTexture,
                        onRefreshIconPacks = onRefreshIconPacks,
                        onOpenWallpaperPicker = {
                            wallpaperPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClearCustomWallpaper = onClearCustomWallpaper,
                        onApplyQuicktheme = {
                            onApplyQuicktheme { ok ->
                                Toast.makeText(
                                    context,
                                    if (ok) "Quicktheme palette extracted from wallpaper" else "Pick a custom wallpaper first",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    SettingsDrawerAndBadgesSection(
                        grid = grid,
                        layoutStyle = layoutStyle,
                        activeAlertsCount = activeAlertsCount,
                        isNotificationAccessEnabled = isNotificationAccessEnabled,
                        onUpdateGrid = updateGridState,
                        onOpenNotificationAccessSettings = onOpenNotificationAccessSettings,
                        onOpenWidgetPicker = onOpenWidgetPicker,
                        onClearAllAlerts = onClearAllAlerts
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    SettingsHomeGridSection(
                        grid = grid,
                        layoutStyle = layoutStyle,
                        onUpdateGrid = updateGridState
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    SettingsGesturesAndVaultSection(
                        grid = grid,
                        hiddenAppsCount = hiddenAppsCount,
                        hasVaultPin = hasVaultPin,
                        layoutStyle = layoutStyle,
                        onUpdateGrid = updateGridState,
                        onEditGestureSlot = { editingGestureSlot = it },
                        onOpenHiddenVault = onOpenHiddenVault,
                        allApps = allApps
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    SettingsAiEngineSection(
                        grid = grid,
                        layoutStyle = layoutStyle,
                        onUpdateGrid = updateGridState,
                        onDreamTheme = onDreamTheme,
                        onTestPersonality = onTestPersonality
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    SettingsMcpSection(
                        servers = mcpServers,
                        layoutStyle = layoutStyle,
                        onSaveServer = onSaveMcpServer,
                        onDeleteServer = onDeleteMcpServer,
                        onImportServers = onImportMcpServers,
                        onTestServer = onTestMcpServer,
                        onCallTool = onCallMcpTool
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    SettingsLabsSection(
                        grid = grid,
                        layoutStyle = layoutStyle,
                        dustRadarCount = dustRadarCount,
                        onUpdateGrid = updateGridState,
                        onOpenDustRadar = onOpenDustRadar
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    SettingsBackupAndEngineSection(
                        totalAppsCount = totalAppsCount,
                        unsortedAppsCount = unsortedAppsCount,
                        foldersCount = foldersCount,
                        layoutStyle = layoutStyle,
                        savedProfilesCount = savedProfilesCount,
                        onOpenWorkspaceProfiles = onOpenWorkspaceProfiles,
                        onExportClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                            exportLauncher.launch("blackout_backup_$stamp.json")
                        },
                        onImportClick = {
                            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        onSeedStressApps = onSeedStressApps,
                        onClearStressApps = onClearStressApps,
                        onRescanApps = onRescanApps,
                        onClearIconCache = onClearIconCache
                    )
                    Spacer(modifier = Modifier.height(30.dp))
                }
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
                    color = blackoutStyle.surfaceColor,
                    shape = CutCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, blackoutStyle.accentColor),
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .clickable(enabled = false) {}
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("BACKUP RECOVERY REPORT", color = blackoutStyle.textPrimaryColor, fontSize = 15.sp, fontWeight = FontWeight.Black)
                        Text("Version ${report.version} • Exported $dateText", color = blackoutStyle.textMutedColor, fontSize = 11.sp)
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
                                color = blackoutStyle.accentColor,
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
                                Text("Cancel", color = blackoutStyle.textMutedColor)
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
                                colors = ButtonDefaults.buttonColors(containerColor = blackoutStyle.accentColor),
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
                    color = blackoutStyle.surfaceColor,
                    shape = CutCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, blackoutStyle.accentColor),
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .clickable(enabled = false) {}
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(title, color = blackoutStyle.textPrimaryColor, fontSize = 15.sp, fontWeight = FontWeight.Black)
                        Text("Choose tactical action to execute:", color = blackoutStyle.textMutedColor, fontSize = 11.sp)
                        Spacer(modifier = Modifier.height(12.dp))

                        Column(
                            modifier = Modifier
                                .heightIn(max = 460.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            HomeGestureAction.entries.forEach { action ->
                                val isSelected = action.name == currentName
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .padding(vertical = 3.dp)
                                        .clip(CutCornerShape(6.dp))
                                        .background(if (isSelected) blackoutStyle.accentColor.copy(alpha = 0.25f) else blackoutStyle.bgColor)
                                        .border(
                                            1.dp,
                                            if (isSelected) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.45f),
                                            CutCornerShape(6.dp)
                                        )
                                        .clickable {
                                            if (action == HomeGestureAction.LAUNCH_APP) {
                                                pickingAppForGestureSlot = slot
                                                gestureAppSearch = ""
                                                editingGestureSlot = null
                                            } else {
                                                val updated = when (slot) {
                                                    "SWIPE_UP" -> grid.copy(swipeUpGesture = action.name)
                                                    "SWIPE_DOWN" -> grid.copy(swipeDownGesture = action.name)
                                                    else -> grid.copy(doubleTapGesture = action.name)
                                                }
                                                updateGridState(updated)
                                                editingGestureSlot = null
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = action.label,
                                        color = blackoutStyle.textPrimaryColor,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = blackoutStyle.accentColor,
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

        // Gesture Specific App Picker Modal
        if (pickingAppForGestureSlot != null) {
            val slot = pickingAppForGestureSlot!!
            val currentKey = when (slot) {
                "SWIPE_UP" -> grid.swipeUpAppKey
                "SWIPE_DOWN" -> grid.swipeDownAppKey
                else -> grid.doubleTapAppKey
            }
            val filteredApps by remember(allApps, gestureAppSearch) {
                derivedStateOf {
                    val q = gestureAppSearch.trim().lowercase()
                    val sorted = allApps.sortedBy { (it.customLabel ?: it.label).lowercase() }
                    if (q.isEmpty()) sorted
                    else sorted.filter {
                        (it.customLabel ?: it.label).lowercase().contains(q) ||
                            it.packageName.lowercase().contains(q) ||
                            (it.searchAliases?.lowercase()?.contains(q) == true)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.84f))
                    .clickable { pickingAppForGestureSlot = null },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = blackoutStyle.surfaceColor,
                    shape = CutCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, blackoutStyle.accentColor),
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .heightIn(max = 560.dp)
                        .clickable(enabled = false) {}
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "BIND APP TO GESTURE",
                            color = blackoutStyle.textPrimaryColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Pick an installed app or web shortcut to launch directly:",
                            color = blackoutStyle.textMutedColor,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = gestureAppSearch,
                            onValueChange = { gestureAppSearch = it },
                            placeholder = { Text("Search apps...", color = blackoutStyle.textMutedColor, fontSize = 12.sp) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search apps",
                                    tint = blackoutStyle.accentColor
                                )
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = blackoutStyle.textPrimaryColor,
                                unfocusedTextColor = blackoutStyle.textPrimaryColor,
                                focusedBorderColor = blackoutStyle.accentColor,
                                unfocusedBorderColor = GunmetalGray
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gesture_app_picker_search")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        if (filteredApps.isEmpty()) {
                            Text(
                                text = "No matching apps found.",
                                color = blackoutStyle.textMutedColor,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(vertical = 20.dp)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .heightIn(max = 360.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(filteredApps, key = { it.componentKey }) { app ->
                                    val isChosen = app.componentKey == currentKey
                                    val displayName = app.customLabel ?: app.label
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clip(CutCornerShape(6.dp))
                                            .background(if (isChosen) blackoutStyle.accentColor.copy(alpha = 0.25f) else blackoutStyle.bgColor)
                                            .border(
                                                1.dp,
                                                if (isChosen) blackoutStyle.accentColor else GunmetalGray.copy(alpha = 0.45f),
                                                CutCornerShape(6.dp)
                                            )
                                            .clickable {
                                                val updated = when (slot) {
                                                    "SWIPE_UP" -> grid.copy(
                                                        swipeUpGesture = HomeGestureAction.LAUNCH_APP.name,
                                                        swipeUpAppKey = app.componentKey
                                                    )
                                                    "SWIPE_DOWN" -> grid.copy(
                                                        swipeDownGesture = HomeGestureAction.LAUNCH_APP.name,
                                                        swipeDownAppKey = app.componentKey
                                                    )
                                                    else -> grid.copy(
                                                        doubleTapGesture = HomeGestureAction.LAUNCH_APP.name,
                                                        doubleTapAppKey = app.componentKey
                                                    )
                                                }
                                                updateGridState(updated)
                                                pickingAppForGestureSlot = null
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = displayName,
                                                color = blackoutStyle.textPrimaryColor,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (!app.webUrl.isNullOrBlank()) app.webUrl else app.packageName,
                                                color = blackoutStyle.textMutedColor,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (isChosen) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = blackoutStyle.accentColor,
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
    }
}
